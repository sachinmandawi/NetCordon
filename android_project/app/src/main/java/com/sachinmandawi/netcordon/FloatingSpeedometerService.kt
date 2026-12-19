package com.sachinmandawi.netcordon

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class FloatingSpeedometerService : Service() {

    private var windowManager: WindowManager? = null
    private var floatingView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var lastRxBytes = 0L
    private var lastTxBytes = 0L
    private var lastTimestamp = 0L

    private val handler = Handler(Looper.getMainLooper())
    private var isRunning = false

    private lateinit var speedTextView: TextView
    private lateinit var leakerBadgeView: TextView
    private lateinit var badgeDrawable: GradientDrawable
    private lateinit var containerLayout: LinearLayout
    private val appNameCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private var leakerRefreshTicks = 0
    private var isCompact = false
    private var autoHideLandscape = true

    private fun getAppName(packageName: String): String {
        return appNameCache.getOrPut(packageName) {
            try {
                val pm = packageManager
                val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getApplicationInfo(packageName, android.content.pm.PackageManager.ApplicationInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getApplicationInfo(packageName, 0)
                }
                val label = pm.getApplicationLabel(ai).toString()
                if (label.length > 10) label.take(9) + "…" else label
            } catch (_: Exception) {
                packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
            }
        }
    }

    private val updateRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            updateSpeed()
            handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        isCompact = PrefsManager.isSpeedometerCompact(this)
        autoHideLandscape = PrefsManager.isSpeedometerAutoHideLandscape(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        initFloatingView()
        applyOrientationVisibility(resources.configuration.orientation)
        startSpeedMonitoring()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_REFRESH && ::leakerBadgeView.isInitialized) {
            isCompact = PrefsManager.isSpeedometerCompact(this)
            autoHideLandscape = PrefsManager.isSpeedometerAutoHideLandscape(this)
            leakerBadgeView.visibility = if (isCompact) View.GONE else View.VISIBLE
            leakerRefreshTicks = 0
            applyOrientationVisibility(resources.configuration.orientation)
            updateSpeed()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyOrientationVisibility(newConfig.orientation)
        val params = layoutParams ?: return
        val view = floatingView ?: return
        if (view.visibility == View.VISIBLE) {
            val dm = resources.displayMetrics
            val margin = (8 * dm.density).toInt()
            val viewW = if (view.width > 0) view.width else (120 * dm.density).toInt()
            val maxY = (dm.heightPixels - (64 * dm.density).toInt()).coerceAtLeast(margin)
            params.x = computeSnappedX(params.x, viewW, dm.widthPixels, margin)
            params.y = params.y.coerceIn(margin, maxY)
            try {
                windowManager?.updateViewLayout(view, params)
            } catch (_: Exception) {
            }
        }
    }

    private fun applyOrientationVisibility(orientation: Int) {
        val view = floatingView ?: return
        val shouldHide = autoHideLandscape && orientation == Configuration.ORIENTATION_LANDSCAPE
        view.visibility = if (shouldHide) View.GONE else View.VISIBLE
    }

    private fun initFloatingView() {
        val density = resources.displayMetrics.density
        val dpToPx = { dp: Int -> (dp * density).toInt() }
        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        containerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dpToPx(11), dpToPx(5), dpToPx(11), dpToPx(5))

            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E60B110D"))
                cornerRadius = dpToPx(18).toFloat()
                setStroke(dpToPx(1), Color.parseColor("#2E3E34"))
            }
            background = bg
        }

        // Live dot indicator
        val dotView = View(this).apply {
            val dotBg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#00E676"))
            }
            background = dotBg
            layoutParams = LinearLayout.LayoutParams(dpToPx(6), dpToPx(6)).apply {
                marginEnd = dpToPx(7)
            }
        }
        containerLayout.addView(dotView)

        // Speed Text View (Download / Upload)
        speedTextView = TextView(this).apply {
            text = "↓ 0 B/s  ↑ 0 B/s"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        containerLayout.addView(speedTextView)

        // Leaker Badge (background + border dynamically matched to state!)
        badgeDrawable = GradientDrawable().apply {
            setColor(Color.parseColor("#2600E676"))
            cornerRadius = dpToPx(6).toFloat()
            setStroke(dpToPx(1), Color.parseColor("#4D00E676"))
        }
        leakerBadgeView = TextView(this).apply {
            text = "SHIELD"
            setTextColor(Color.parseColor("#00E676"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2))
            background = badgeDrawable
            visibility = if (isCompact) View.GONE else View.VISIBLE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dpToPx(7)
            }
        }
        containerLayout.addView(leakerBadgeView)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val savedPos = PrefsManager.getSpeedometerPosition(this)
        val margin = dpToPx(8)
        val defaultX = (screenW - dpToPx(190)).coerceAtLeast(margin)
        val defaultY = dpToPx(42)
        val startX = (savedPos?.first ?: defaultX).coerceIn(margin, (screenW - dpToPx(90)).coerceAtLeast(margin))
        val startY = (savedPos?.second ?: defaultY).coerceIn(margin, (screenH - dpToPx(70)).coerceAtLeast(margin))

        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = startX
            y = startY
        }

        setupDragTouchListener()

        try {
            windowManager?.addView(containerLayout, layoutParams)
            floatingView = containerLayout
        } catch (e: Exception) {
            e.printStackTrace()
            stopSelf()
        }
    }

    private fun setupDragTouchListener() {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isClick = false

        containerLayout.setOnTouchListener { view, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            val dm = resources.displayMetrics
            val margin = (8 * dm.density).toInt()
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isClick = true
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 10 || kotlin.math.abs(dy) > 10) {
                        isClick = false
                    }
                    val maxX = (dm.widthPixels - view.width - margin).coerceAtLeast(margin)
                    val maxY = (dm.heightPixels - view.height - margin).coerceAtLeast(margin)
                    params.x = (initialX + dx).coerceIn(margin, maxX)
                    params.y = (initialY + dy).coerceIn(margin, maxY)
                    try {
                        windowManager?.updateViewLayout(containerLayout, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (isClick) {
                        try {
                            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            if (launchIntent != null) startActivity(launchIntent)
                        } catch (_: Exception) {
                        }
                    } else {
                        // Snap horizontally to nearest edge and persist position
                        params.x = computeSnappedX(params.x, view.width, dm.widthPixels, margin)
                        val maxY = (dm.heightPixels - view.height - margin).coerceAtLeast(margin)
                        params.y = params.y.coerceIn(margin, maxY)
                        PrefsManager.saveSpeedometerPosition(this@FloatingSpeedometerService, params.x, params.y)
                        try {
                            windowManager?.updateViewLayout(containerLayout, params)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    private fun startSpeedMonitoring() {
        lastRxBytes = TrafficStats.getTotalRxBytes()
        lastTxBytes = TrafficStats.getTotalTxBytes()
        lastTimestamp = System.currentTimeMillis()
        isRunning = true
        handler.post(updateRunnable)
    }

    private fun updateSpeed() {
        if (floatingView?.visibility == View.GONE) return

        val currentRx = TrafficStats.getTotalRxBytes()
        val currentTx = TrafficStats.getTotalTxBytes()
        val currentTimestamp = System.currentTimeMillis()

        val timeDiff = (currentTimestamp - lastTimestamp) / 1000f
        if (timeDiff <= 0f) return

        val rxDiff = if (currentRx >= 0L && lastRxBytes >= 0L && currentRx >= lastRxBytes) currentRx - lastRxBytes else 0L
        val txDiff = if (currentTx >= 0L && lastTxBytes >= 0L && currentTx >= lastTxBytes) currentTx - lastTxBytes else 0L

        val rxSpeed = (rxDiff / timeDiff).toLong()
        val txSpeed = (txDiff / timeDiff).toLong()

        lastRxBytes = currentRx
        lastTxBytes = currentTx
        lastTimestamp = currentTimestamp

        speedTextView.text = "↓ ${formatSpeed(rxSpeed)}  ↑ ${formatSpeed(txSpeed)}"

        if (!isCompact && leakerRefreshTicks % 5 == 0) {
            val density = resources.displayMetrics.density
            val strokePx = (1 * density).toInt().coerceAtLeast(1)
            val topLeakers = PrefsManager.getTodayBlockedAttempts(this)
            val topApp = topLeakers.maxByOrNull { it.value }
            if (topApp != null && topApp.value > 0) {
                val appLabel = getAppName(topApp.key)
                leakerBadgeView.text = "$appLabel · ${topApp.value}"
                leakerBadgeView.setTextColor(Color.parseColor("#FF6B6B"))
                badgeDrawable.setColor(Color.parseColor("#2BFF5252"))
                badgeDrawable.setStroke(strokePx, Color.parseColor("#66FF5252"))
            } else {
                leakerBadgeView.text = "SHIELD"
                leakerBadgeView.setTextColor(Color.parseColor("#00E676"))
                badgeDrawable.setColor(Color.parseColor("#2600E676"))
                badgeDrawable.setStroke(strokePx, Color.parseColor("#4D00E676"))
            }
        }
        leakerRefreshTicks++
    }

    private fun formatSpeed(bytesPerSec: Long): String {
        return when {
            bytesPerSec < 1024 -> "$bytesPerSec B/s"
            bytesPerSec < 1024 * 1024 -> "${bytesPerSec / 1024} KB/s"
            else -> String.format(java.util.Locale.US, "%.1f MB/s", bytesPerSec / (1024f * 1024f))
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        handler.removeCallbacks(updateRunnable)
        if (floatingView != null) {
            try {
                windowManager?.removeView(floatingView)
            } catch (_: Exception) {
            }
            floatingView = null
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.sachinmandawi.netcordon.SPEEDOMETER_REFRESH"

        internal fun computeSnappedX(currentX: Int, viewWidth: Int, screenWidth: Int, marginPx: Int): Int {
            val center = currentX + (viewWidth / 2)
            return if (center < screenWidth / 2) {
                marginPx
            } else {
                (screenWidth - viewWidth - marginPx).coerceAtLeast(marginPx)
            }
        }

        fun start(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
                return
            }
            try {
                val intent = Intent(context, FloatingSpeedometerService::class.java)
                context.startService(intent)
            } catch (e: Exception) {
                android.util.Log.w("FloatingSpeedometer", "Unable to start overlay service from current state", e)
            }
        }

        fun refresh(context: Context) {
            if (!PrefsManager.isFloatingSpeedometerEnabled(context)) return
            try {
                val intent = Intent(context, FloatingSpeedometerService::class.java).apply {
                    action = ACTION_REFRESH
                }
                context.startService(intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, FloatingSpeedometerService::class.java)
                context.stopService(intent)
            } catch (_: Exception) {
            }
        }
    }
}
