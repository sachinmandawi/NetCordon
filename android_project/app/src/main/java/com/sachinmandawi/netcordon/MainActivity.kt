package com.sachinmandawi.netcordon

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import com.sachinmandawi.updater.UpdateAvailableDialog
import com.sachinmandawi.updater.UpdateCardInfo
import com.sachinmandawi.updater.UpdateDialogColors
import com.sachinmandawi.updater.UpdateDialogState
import com.sachinmandawi.updater.UpdateDownloadDialog
import com.sachinmandawi.updater.WhatsNewDialog
import com.sachinmandawi.updater.extractReleaseBullets
import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import com.sachinmandawi.netcordon.themes.AppThemeHost
import com.sachinmandawi.netcordon.themes.AppThemeMeta
import com.sachinmandawi.netcordon.themes.AppThemePalette
import com.sachinmandawi.netcordon.themes.ThemeCatalog
import com.sachinmandawi.netcordon.themes.ThemeMode
import com.sachinmandawi.netcordon.themes.ThemePreferences
import com.sachinmandawi.netcordon.themes.ThemeSelection
import com.sachinmandawi.donate.DonatePalette
import com.sachinmandawi.netcordon.themes.ThemesGalleryContent
import com.sachinmandawi.netcordon.themes.themeScreenWallpaper

/* ─── Material Design 3 Dynamic Theme System (Light & Dark) ─── */
data class NetCordonThemeColors(
    val bg: Color,
    val surf: Color,
    val surf2: Color,
    val div: Color,
    val onBg: Color,
    val dim: Color,
    val green: Color,
    val onGreen: Color,
    val red: Color,
    val yellow: Color,
    val blue: Color,
    val tBg: Color,
    val switchTrack: Color,
    val cardBorder: Color,
    val isDark: Boolean
)

val LightColors = NetCordonThemeColors(
    bg         = Color(0xFFF1F5F2),
    surf       = Color(0xFFFFFFFF),
    surf2      = Color(0xFFE5EDE7),
    div        = Color(0xFFD2DFD6),
    onBg       = Color(0xFF101713),
    dim        = Color(0xFF485A51),   // crisp WCAG-safe secondary text in light mode
    green      = Color(0xFF00875A),
    onGreen    = Color(0xFFFFFFFF),
    red        = Color(0xFFCF2020),
    yellow     = Color(0xFFB45309),   // rich amber with strong contrast on white/light surfaces
    blue       = Color(0xFF0369A1),
    tBg        = Color(0xFFFFFFFF),
    switchTrack= Color(0xFFCBD8CF),
    cardBorder = Color(0xFFC2D1C7),   // clean, subtle box border in light mode
    isDark     = false
)

val DarkColors = NetCordonThemeColors(
    bg         = Color(0xFF050806),   // deep AMOLED near-black
    surf       = Color(0xFF0F1612),   // rich dark slate surface
    surf2      = Color(0xFF18221C),   // clearly elevated box surface
    div        = Color(0xFF233028),   // crisp dark divider
    onBg       = Color(0xFFF0F5F2),   // crisp near-white text
    dim        = Color(0xFF8EA396),   // readable muted sage (6.7:1 contrast on cards)
    green      = Color(0xFF00E676),   // vivid neon green
    onGreen    = Color(0xFF003314),   // deep dark green contrast on neon green
    red        = Color(0xFFFF5370),   // vivid coral red
    yellow     = Color(0xFFFFD740),   // vivid amber
    blue       = Color(0xFF40C4FF),   // vivid cyan-blue
    tBg        = Color(0xFF090F0B),   // toolbar slightly elevated from bg
    switchTrack= Color(0xFF26332B),   // clear inactive switch track
    cardBorder = Color(0xFF2B3B31),   // crisp card outline in dark mode
    isDark     = true
)

val AmoledColors = DarkColors.copy(
    bg         = Color(0xFF000000),
    surf       = Color(0xFF080B09),
    surf2      = Color(0xFF111613),
    div        = Color(0xFF1D2420),
    tBg        = Color(0xFF000000),
    cardBorder = Color(0xFF242D28)
)

val LocalThemeColors = staticCompositionLocalOf { LightColors }

/* Reactive Composable Accessors */
private val BG: Color @Composable get() = LocalThemeColors.current.bg
private val Surf: Color @Composable get() = LocalThemeColors.current.surf
private val Surf2: Color @Composable get() = LocalThemeColors.current.surf2
private val Div: Color @Composable get() = LocalThemeColors.current.div
private val OnBg: Color @Composable get() = LocalThemeColors.current.onBg
private val Dim: Color @Composable get() = LocalThemeColors.current.dim
private val Green: Color @Composable get() = LocalThemeColors.current.green
private val OnGreen: Color @Composable get() = LocalThemeColors.current.onGreen
private val Red: Color @Composable get() = LocalThemeColors.current.red
private val Yellow: Color @Composable get() = LocalThemeColors.current.yellow
private val Blue: Color @Composable get() = LocalThemeColors.current.blue
private val CardBorder: Color @Composable get() = LocalThemeColors.current.cardBorder
private val TBg: Color @Composable get() = LocalThemeColors.current.tBg

fun getNetCordonColorScheme(
    isDark: Boolean,
    isAmoled: Boolean = false,
    useDynamic: Boolean = false,
    context: Context? = null
): ColorScheme {
    if (useDynamic && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dyn = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (isDark && isAmoled) dyn.copy(background = Color.Black, surface = Color(0xFF080B09)) else dyn
    }
    val d = if (isAmoled) AmoledColors else DarkColors
    return if (isDark) {
        darkColorScheme(
            primary = d.green,
            onPrimary = Color(0xFF002D14),
            primaryContainer = Color(0xFF003820),
            onPrimaryContainer = Color(0xFF00E676),
            secondary = d.green,
            onSecondary = Color(0xFF002D14),
            secondaryContainer = d.surf,
            onSecondaryContainer = d.onBg,
            tertiary = d.blue,
            background = d.bg,
            onBackground = d.onBg,
            surface = d.surf,
            onSurface = d.onBg,
            surfaceVariant = d.surf2,
            onSurfaceVariant = d.dim,
            outline = d.cardBorder,
            outlineVariant = d.div,
            surfaceTint = Color.Transparent, // PREVENTS DIALOG MUDDY GREEN TINTING
            scrim = Color(0xFF000000)
        )
    } else {
        lightColorScheme(
            primary = LightColors.green,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFD1F2D9),
            onPrimaryContainer = Color(0xFF002114),
            secondary = Color(0xFF4D6356),
            onSecondary = Color.White,
            secondaryContainer = LightColors.surf2,
            onSecondaryContainer = LightColors.onBg,
            tertiary = Color(0xFF3D6373),
            background = LightColors.bg,
            onBackground = LightColors.onBg,
            surface = LightColors.surf,
            onSurface = LightColors.onBg,
            surfaceVariant = LightColors.surf2,
            onSurfaceVariant = LightColors.dim,
            outline = LightColors.cardBorder,
            outlineVariant = LightColors.div,
            surfaceTint = Color.Transparent
        )
    }
}

/* ─── Custom Clean Minimalist Switch (M3 Reactive Theme Style) ─── */
@Composable
fun NetCordonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentColors = LocalThemeColors.current
    val trackColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (checked) currentColors.green else currentColors.switchTrack,
        label = "switchTrack"
    )
    val thumbOffset by androidx.compose.animation.core.animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(42.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(trackColor)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) {
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/* ─── Animated Splash Screen (Native Jetpack Compose) ─── */
@Composable
fun AnimatedSplashScreen(onFinish: () -> Unit) {
    val logoScale = remember { Animatable(0.7f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(18f) }
    val subAlpha = remember { Animatable(0f) }
    val progressBar = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }
    val containerScale = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. Spring scale logo immediately
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        // 2. Title fade and slide up
        launch {
            delay(120)
            titleAlpha.animateTo(1f, tween(600))
        }
        launch {
            delay(120)
            titleOffsetY.animateTo(0f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow))
        }

        // 3. Subtitle fade
        launch {
            delay(240)
            subAlpha.animateTo(1f, tween(600))
        }

        // 4. Progress bar fill smoothly across 2.4s
        launch {
            delay(80)
            progressBar.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2400, easing = LinearEasing)
            )
        }

        // Hold on screen for full 2.8s
        delay(2800)

        // 5. Exit fade & scale transition
        launch {
            containerAlpha.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
        }
        launch {
            containerScale.animateTo(1.03f, tween(450, easing = FastOutSlowInEasing))
        }
        delay(450)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .graphicsLayer {
                alpha = containerAlpha.value
                scaleX = containerScale.value
                scaleY = containerScale.value
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Flat App Logo (Spring Scale)
            Image(
                painter = painterResource(id = R.drawable.ic_app_logo),
                contentDescription = "NetCordon",
                modifier = Modifier
                    .size(88.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                    .clip(RoundedCornerShape(24.dp))
            )

            Spacer(Modifier.height(20.dp))

            // App Title (Slide Up & Fade)
            Text(
                text = "NetCordon",
                color = OnBg,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                }
            )

            Spacer(Modifier.height(6.dp))

            // Subtitle (Staggered Fade)
            Text(
                text = "Intelligent App Firewall & Shield",
                color = Dim,
                fontSize = 13.sp,
                letterSpacing = 0.2.sp,
                modifier = Modifier.graphicsLayer {
                    alpha = subAlpha.value
                }
            )

            Spacer(Modifier.height(28.dp))

            // Smooth Progress Bar
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Div)
                    .graphicsLayer { alpha = subAlpha.value }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width((140 * progressBar.value).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Green)
                )
            }
        }
    }
}
class MainActivity : FragmentActivity() {

    var onShizukuPermissionResult: ((Boolean) -> Unit)? = null
    private val shizukuPermListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == 1001) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            runOnUiThread {
                onShizukuPermissionResult?.invoke(granted)
            }
        }
    }
    private val isUnlocked = mutableStateOf(true)
    private val pendingInstallUpdatePath = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handleUpdateInstallIntent(intent)
        isUnlocked.value = !PrefsManager.isAppLockEnabled(this)
        Shizuku.addRequestPermissionResultListener(shizukuPermListener)

        val isAmoledState = mutableStateOf(PrefsManager.isAmoledMode(this))
        val themePrefs = ThemePreferences(this, legacyDarkDefault = PrefsManager.isDarkMode(this))

        setContent {
            val themeSelection by themePrefs.selection.collectAsState()
            val isAmoled = isAmoledState.value
            val effectiveMode = themeSelection.mode

            AppThemeHost(
                themeMode = effectiveMode,
                lightThemeId = themeSelection.lightThemeId,
                darkThemeId = themeSelection.darkThemeId,
                isAmoled = isAmoled
            ) {
                val p = AppThemePalette
                val meta = AppThemeMeta
                val isDark = meta.isDark
                val hasArt = meta.hasArt
                val useDynamic = (effectiveMode == ThemeMode.MATERIAL)
                val themeColors = NetCordonThemeColors(
                    bg          = p.bg,
                    surf        = if (hasArt) p.surface.copy(alpha = 0.86f) else p.surface,
                    surf2       = if (hasArt) p.surface2.copy(alpha = 0.84f) else p.surface2,
                    div         = if (hasArt) p.lineSoft.copy(alpha = 0.55f) else p.lineSoft,
                    onBg        = p.text,
                    dim         = p.muted,
                    green       = p.accent,
                    onGreen     = p.onAccent,
                    red         = p.coral,
                    yellow      = p.amber,
                    blue        = p.cyan,
                    tBg         = when {
                        hasArt -> p.bar.copy(alpha = 0.82f)
                        meta.themeId == "netcordon_light" -> Color.White
                        else -> p.bar
                    },
                    switchTrack = if (isDark) p.surface2 else p.line,
                    cardBorder  = if (hasArt) p.line.copy(alpha = 0.62f) else p.line,
                    isDark      = isDark
                )

                val view = androidx.compose.ui.platform.LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? android.app.Activity)?.window
                        if (window != null) {
                            androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                                isAppearanceLightStatusBars = !isDark
                                isAppearanceLightNavigationBars = !isDark
                            }
                        }
                    }
                }

                CompositionLocalProvider(LocalThemeColors provides themeColors) {
                    val showSplash = androidx.compose.runtime.saveable.rememberSaveable {
                        mutableStateOf(pendingInstallUpdatePath.value == null)
                    }
                    LaunchedEffect(pendingInstallUpdatePath.value) {
                        if (pendingInstallUpdatePath.value != null) {
                            showSplash.value = false
                        }
                    }

                    LaunchedEffect(showSplash.value, isUnlocked.value) {
                        if (!showSplash.value && !isUnlocked.value) {
                            try {
                                if (BiometricLockManager.canAuthenticate(this@MainActivity)) {
                                    BiometricLockManager.authenticate(
                                        activity = this@MainActivity,
                                        onSuccess = { isUnlocked.value = true },
                                        onError = { /* Keep lock screen visible for retry */ }
                                    )
                                } else {
                                    isUnlocked.value = true
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("MainActivity", "Biometric launch error", e)
                                isUnlocked.value = true
                            }
                        }
                    }

                    val wallpaperMod = if (hasArt) {
                        Modifier.themeScreenWallpaper(meta.themeId, p.bg)
                    } else {
                        Modifier
                    }

                    Box(modifier = Modifier.fillMaxSize().background(BG).then(wallpaperMod)) {
                        if (!showSplash.value) {
                            if (!isUnlocked.value) {
                                LockScreen(
                                    onUnlockTap = {
                                        try {
                                            BiometricLockManager.authenticate(
                                                activity = this@MainActivity,
                                                onSuccess = { isUnlocked.value = true },
                                                onError = { /* Keep lock screen visible for retry */ }
                                            )
                                        } catch (e: Exception) {
                                            android.util.Log.e("MainActivity", "Manual unlock tap error", e)
                                        }
                                    }
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    NetCordonApp(
                                        isDarkMode = isDark,
                                        isAmoledMode = isAmoled,
                                        useDynamicColor = useDynamic,
                                        themeSelection = themeSelection,
                                        activeThemeName = meta.displayName,
                                        onDarkModeChange = { newMode ->
                                            val target = if (newMode) ThemeMode.DARK else ThemeMode.LIGHT
                                            themePrefs.setMode(target)
                                            PrefsManager.setDarkMode(this@MainActivity, newMode)
                                            PrefsManager.setDynamicColorEnabled(this@MainActivity, false)
                                        },
                                        onAmoledModeChange = { enabled ->
                                            isAmoledState.value = enabled
                                            PrefsManager.setAmoledMode(this@MainActivity, enabled)
                                        },
                                        onDynamicColorChange = { enabled ->
                                            PrefsManager.setDynamicColorEnabled(this@MainActivity, enabled)
                                            themePrefs.setMode(if (enabled) ThemeMode.MATERIAL else if (isDark) ThemeMode.DARK else ThemeMode.LIGHT)
                                        },
                                        onSetThemeMode = { mode ->
                                            themePrefs.setMode(mode)
                                            PrefsManager.setDynamicColorEnabled(this@MainActivity, mode == ThemeMode.MATERIAL)
                                            if (mode == ThemeMode.DARK || mode == ThemeMode.LIGHT) {
                                                PrefsManager.setDarkMode(this@MainActivity, mode == ThemeMode.DARK)
                                            }
                                        },
                                        onSelectTheme = { spec ->
                                            themePrefs.selectTheme(spec)
                                            PrefsManager.setDynamicColorEnabled(this@MainActivity, false)
                                            PrefsManager.setDarkMode(this@MainActivity, spec.dark)
                                        },
                                        onReloadThemePrefs = {
                                            themePrefs.refresh()
                                            isAmoledState.value = PrefsManager.isAmoledMode(this@MainActivity)
                                        },
                                        pendingInstallUpdatePath = pendingInstallUpdatePath.value,
                                        onConsumeInstallUpdatePath = { pendingInstallUpdatePath.value = null }
                                    )
                                }
                            }
                        }
                        if (showSplash.value) {
                            AnimatedSplashScreen(onFinish = { showSplash.value = false })
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateInstallIntent(intent)
    }

    private fun handleUpdateInstallIntent(intent: Intent?) {
        val path = intent?.getStringExtra(UpdateNotifier.EXTRA_INSTALL_UPDATE_PATH)
            ?.takeIf { it.isNotBlank() }
            ?: return
        intent.removeExtra(UpdateNotifier.EXTRA_INSTALL_UPDATE_PATH)
        pendingInstallUpdatePath.value = path
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && PrefsManager.isAppLockEnabled(this)) {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm?.isInteractive == false) {
                isUnlocked.value = false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuPermListener)
    }
}

/* ─── Helper: Usage Access check ─── */
fun hasUsageAccess(ctx: Context): Boolean = try {
    val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
        ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
    else
        @Suppress("DEPRECATION")
        ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName)
    mode == AppOpsManager.MODE_ALLOWED
} catch (e: Exception) { false }

/* ─── Helper: safely unwrap Context to find Activity ─── */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/* ─── Helper: Notification permission ─── */
fun hasNotificationPerm(ctx: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    else true

/* ─── Helper: Battery Optimization check ─── */
fun hasBatteryOptimizationIgnored(ctx: Context): Boolean = try {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
    pm?.isIgnoringBatteryOptimizations(ctx.packageName) == true
} catch (e: Exception) {
    false
}

/* ─── Helper: Exact Alarm permission check (Android 12+) ─── */
fun hasExactAlarmPerm(ctx: Context): Boolean = try {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) true
    else (ctx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)?.canScheduleExactAlarms() == true
} catch (_: Exception) {
    false
}

/* ─── Helper: Overlay permission check (for Floating Speedometer) ─── */
fun hasOverlayPerm(ctx: Context): Boolean = try {
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(ctx)
} catch (_: Exception) {
    false
}

/* ─── Helper: fetch installed user apps (72x72 icons for lower RAM/PSS) ─── */
fun fetchInstalledApps(ctx: Context): List<AppInfo> {
    val pm = ctx.packageManager
    val savedSmart = PrefsManager.getSmartShieldPackages(ctx)
    val savedWifi = PrefsManager.getWifiBlockedPackages(ctx)
    val savedData = PrefsManager.getDataBlockedPackages(ctx)
    val savedBlackout = PrefsManager.getBlackoutPackages(ctx)
    val savedStrictBg = PrefsManager.getStrictBackgroundPackages(ctx)
    val savedQuotas = PrefsManager.getAllDailyQuotas(ctx)
    val quotaBlocked = PrefsManager.getQuotaBlockedPackages(ctx)
    val installedList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getInstalledApplications(0)
    }
    return installedList
        .filter { (it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) == 0 }
        .map { ai ->
            val iconBmp = try {
                pm.getApplicationIcon(ai).toBitmap(width = 72, height = 72).asImageBitmap()
            } catch (e: Exception) {
                null
            }
            val isSmart = savedSmart.contains(ai.packageName)
            val isBlack = savedBlackout.contains(ai.packageName) || quotaBlocked.contains(ai.packageName)
            AppInfo(
                appName          = pm.getApplicationLabel(ai).toString(),
                packageName      = ai.packageName,
                uid              = ai.uid,
                iconBitmap       = iconBmp,
                wifiBlocked      = savedWifi.contains(ai.packageName),
                dataBlocked      = savedData.contains(ai.packageName),
                isBlackout       = isBlack,
                isSmartShield    = isSmart,
                dailyQuotaBytes  = savedQuotas[ai.packageName] ?: 0L,
                strictBackground = savedStrictBg.contains(ai.packageName)
            )
        }
        .sortedBy { it.appName.lowercase() }
}

internal fun filterAndSortApps(
    apps: List<AppInfo>,
    filterMode: String,
    sortMode: String,
    leakCounts: Map<String, Int> = emptyMap(),
    highDataThresholdBytes: Long = 50L * 1024L * 1024L
): List<AppInfo> {
    val filtered = when (filterMode) {
        "blocked" -> apps.filter { it.isShielded }
        "active" -> apps.filter { !it.isShielded }
        "high_data" -> apps.filter { it.todayBytes >= highDataThresholdBytes }
        else -> apps
    }
    return when (sortMode) {
        "data" -> filtered.sortedWith(compareByDescending<AppInfo> { it.todayBytes }.thenBy { it.appName.lowercase() })
        "leaks" -> filtered.sortedWith(compareByDescending<AppInfo> { leakCounts[it.packageName] ?: 0 }.thenBy { it.appName.lowercase() })
        else -> filtered.sortedBy { it.appName.lowercase() }
    }
}

fun isShizukuPackageInstalled(ctx: Context): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        }
        true
    } catch (_: Exception) {
        false
    }
}

/* ═══════════════════════════════════════════════════
   ROOT COMPOSABLE
═══════════════════════════════════════════════════ */
@Composable
fun NetCordonApp(
    isDarkMode: Boolean = false,
    isAmoledMode: Boolean = false,
    useDynamicColor: Boolean = false,
    themeSelection: ThemeSelection = ThemeSelection(),
    activeThemeName: String = "NetCordon",
    onDarkModeChange: (Boolean) -> Unit = {},
    onAmoledModeChange: (Boolean) -> Unit = {},
    onDynamicColorChange: (Boolean) -> Unit = {},
    onSetThemeMode: (ThemeMode) -> Unit = {},
    onSelectTheme: (com.sachinmandawi.netcordon.themes.ThemeSpec) -> Unit = {},
    onReloadThemePrefs: () -> Unit = {},
    pendingInstallUpdatePath: String? = null,
    onConsumeInstallUpdatePath: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    /* ── Permission live state ── */
    var shizukuOk     by remember { mutableStateOf(ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()) }
    var chain3Enabled by remember { mutableStateOf<Boolean?>(null) }
    var usageOk       by remember { mutableStateOf(hasUsageAccess(ctx)) }
    var notifOk       by remember { mutableStateOf(hasNotificationPerm(ctx)) }
    var batteryOk     by remember { mutableStateOf(hasBatteryOptimizationIgnored(ctx)) }
    var exactAlarmOk  by remember { mutableStateOf(hasExactAlarmPerm(ctx)) }
    var overlayOk     by remember { mutableStateOf(hasOverlayPerm(ctx)) }
    var seasonalEvent by remember { mutableStateOf(currentSeasonalEvent()) }

    /* ── Live Lifecycle & Tab Refresh: Keep permissions up-to-date in real time ── */
    val act = ctx.findActivity() as? MainActivity
    var toastMessage by remember { mutableStateOf<String?>(null) }
    val showModernToast: (String) -> Unit = { msg ->
        toastMessage = msg
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            kotlinx.coroutines.delay(2000)
            toastMessage = null
        }
    }

    LaunchedEffect(pendingInstallUpdatePath) {
        val path = pendingInstallUpdatePath ?: return@LaunchedEffect
        onConsumeInstallUpdatePath()
        UpdateNotifier.cancelNotification(ctx)
        val apkFile = java.io.File(path)
        val cacheCanonical = runCatching { ctx.cacheDir.canonicalPath }.getOrNull()
        val fileCanonical = runCatching { apkFile.canonicalPath }.getOrNull()
        if (apkFile.exists() && cacheCanonical != null && fileCanonical != null &&
            fileCanonical.startsWith(cacheCanonical + java.io.File.separator)
        ) {
            val err = AppUpdateManager.installApk(ctx, apkFile)
            if (err != null) {
                showModernToast(err)
            }
        } else {
            showModernToast("Update file not found — please download again")
        }
    }

    // Auto update check (12h cooldown) + background notification scheduler
    val tc = LocalThemeColors.current
    val updateColors = UpdateDialogColors(
        isDark = tc.isDark,
        background = tc.bg,
        surface = tc.surf,
        surfaceVariant = tc.surf2,
        border = tc.cardBorder,
        text = tc.onBg,
        muted = tc.dim,
        accent = tc.green,
        onAccent = tc.onGreen,
        success = tc.green,
        onSuccess = tc.onGreen,
        error = tc.red
    )
    val currentVerForUpdater = remember { AppUpdateManager.getCurrentVersion(ctx) }
    var autoUpdateState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Hidden) }
    var autoUpdateJob by remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(Unit) {
        UpdateNotifier.syncSchedule(ctx)
        val res = UpdateNotifier.checkAndNotify(ctx, notifyIfAvailable = false) ?: return@LaunchedEffect
        if (res.isUpdateAvailable) {
            autoUpdateState = UpdateDialogState.Available(
                UpdateCardInfo(
                    latestVersion = res.latestVersion,
                    downloadUrl = res.downloadUrl,
                    releaseNotes = res.releaseNotes,
                    htmlUrl = res.htmlUrl
                )
            )
        }
    }

    // What's new after install (first open on a new version)
    var whatsNewBullets by remember { mutableStateOf<List<String>?>(null) }
    LaunchedEffect(Unit) {
        val prefs = ctx.getSharedPreferences("netcordon_prefs", android.content.Context.MODE_PRIVATE)
        val current = AppUpdateManager.getCurrentVersion(ctx)
        val seen = prefs.getString("last_seen_whats_new_version", null)
        if (seen == current) return@LaunchedEffect
        val rawNotes = AppUpdateManager.getReleaseNotesForVersion(current).getOrNull().orEmpty().trim()
        val bullets = extractReleaseBullets(rawNotes)
        prefs.edit().putString("last_seen_whats_new_version", current).apply()
        if (bullets.isNotEmpty()) {
            whatsNewBullets = bullets
        }
    }

    fun startAutoUpdateDownload(card: UpdateCardInfo) {
        if (!card.downloadUrl.endsWith(".apk", ignoreCase = true)) {
            try {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(card.htmlUrl.ifBlank { "https://github.com/sachinmandawi/NetCordon/releases" })))
            } catch (_: Exception) {
            }
            autoUpdateState = UpdateDialogState.Hidden
            return
        }
        autoUpdateJob?.cancel()
        autoUpdateState = UpdateDialogState.Downloading(card)
        autoUpdateJob = coroutineScope.launch {
            val res = AppUpdateManager.downloadApkWithProgress(ctx, card.downloadUrl) { done, total ->
                autoUpdateState = UpdateDialogState.Downloading(card, done, total)
            }
            res.onSuccess { file ->
                autoUpdateState = UpdateDialogState.Ready(card, file)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    autoUpdateState = UpdateDialogState.Failed(
                        update = card,
                        message = err.localizedMessage ?: "Download failed"
                    )
                }
            }
        }
    }

    when (val st = autoUpdateState) {
        is UpdateDialogState.Available -> UpdateAvailableDialog(
            currentVersion = currentVerForUpdater,
            update = st.update,
            appName = "NetCordon",
            colors = updateColors,
            onDismiss = { autoUpdateState = UpdateDialogState.Hidden },
            onDownload = { startAutoUpdateDownload(st.update) }
        )
        is UpdateDialogState.Downloading,
        is UpdateDialogState.Ready,
        is UpdateDialogState.Failed -> UpdateDownloadDialog(
            currentVersion = currentVerForUpdater,
            state = st,
            appName = "NetCordon",
            colors = updateColors,
            onCancel = {
                autoUpdateJob?.cancel()
                autoUpdateState = UpdateDialogState.Hidden
            },
            onInstall = { apk ->
                val err = AppUpdateManager.installApk(ctx, apk)
                if (err != null) {
                    val card = (st as? UpdateDialogState.Ready)?.update ?: return@UpdateDownloadDialog
                    autoUpdateState = UpdateDialogState.Failed(card, err)
                }
            },
            onRetry = {
                val card = (st as? UpdateDialogState.Failed)?.update ?: return@UpdateDownloadDialog
                startAutoUpdateDownload(card)
            },
            onOpenBrowser = { url ->
                autoUpdateState = UpdateDialogState.Hidden
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                }
            },
            onDismiss = { autoUpdateState = UpdateDialogState.Hidden }
        )
        UpdateDialogState.Hidden -> Unit
    }

    whatsNewBullets?.let { bullets ->
        WhatsNewDialog(
            version = currentVerForUpdater,
            notes = bullets,
            colors = updateColors,
            onDismiss = { whatsNewBullets = null }
        )
    }

    DisposableEffect(act) {
        act?.onShizukuPermissionResult = { granted ->
            shizukuOk = granted
        }
        onDispose {
            act?.onShizukuPermissionResult = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                shizukuOk = ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()
                usageOk = hasUsageAccess(ctx)
                notifOk = hasNotificationPerm(ctx)
                batteryOk = hasBatteryOptimizationIgnored(ctx)
                exactAlarmOk = hasExactAlarmPerm(ctx)
                overlayOk = hasOverlayPerm(ctx)
                seasonalEvent = currentSeasonalEvent()
                if (shizukuOk) {
                    coroutineScope.launch(Dispatchers.IO) {
                        val c3 = ShizukuManager.isChain3Enabled()
                        withContext(Dispatchers.Main) { chain3Enabled = c3 }
                    }
                } else {
                    chain3Enabled = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allRequired = shizukuOk && usageOk && notifOk
    var setupDone by remember { mutableStateOf(PrefsManager.isSetupCompleted(ctx) && allRequired) }
    var showWalkthrough by remember { mutableStateOf(!PrefsManager.isOnboardingCompleted(ctx)) }

    /* ── Launchers ── */
    val usageLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        usageOk = hasUsageAccess(ctx)
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notifOk = it
    }
    val batteryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        PrefsManager.setBatteryIgnored(ctx, true)
        batteryOk = true
        if (shizukuOk) {
            coroutineScope.launch(Dispatchers.IO) {
                ShizukuManager.executeCommand("cmd appops set ${ctx.packageName} RUN_IN_BACKGROUND allow; cmd appops set ${ctx.packageName} RUN_ANY_IN_BACKGROUND allow; cmd deviceidle whitelist +${ctx.packageName}")
            }
        }
    }

    val triggerBatteryGrant: () -> Unit = {
        if (shizukuOk) {
            coroutineScope.launch(Dispatchers.IO) {
                ShizukuManager.executeCommand("cmd appops set ${ctx.packageName} RUN_IN_BACKGROUND allow; cmd appops set ${ctx.packageName} RUN_ANY_IN_BACKGROUND allow; cmd deviceidle whitelist +${ctx.packageName}")
            }
        }
        PrefsManager.setBatteryIgnored(ctx, true)
        batteryOk = true
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${ctx.packageName}")
            }
            batteryLauncher.launch(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                batteryLauncher.launch(intent)
            } catch (e2: Exception) {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${ctx.packageName}")
                }
                batteryLauncher.launch(intent)
            }
        }
    }

    /* ── Navigation ── */
    val mainTabs    = remember { listOf("home", "schedules", "analytics", "settings") }
    var screen      by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("home") } // home | schedules | analytics | settings | logs | themes | set_*
    var logsOrigin  by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("settings") }
    val isMainTab   = screen in mainTabs
    val pagerState  = rememberPagerState(
        initialPage = mainTabs.indexOf(screen).coerceAtLeast(0),
        pageCount = { mainTabs.size }
    )
    var programmaticScrollTarget by remember { mutableStateOf<Int?>(null) }
    val settingsListState = rememberLazyListState()
    var searching   by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedAppForPolicy by remember { mutableStateOf<AppInfo?>(null) }

    val navigateToTab: (String) -> Unit = { newTab ->
        val targetIdx = mainTabs.indexOf(newTab)
        if (targetIdx >= 0) {
            val wasMainTab = screen in mainTabs
            if (searching) {
                searching = false
                searchQuery = ""
            }
            if (screen != newTab) {
                screen = newTab
            }
            if (pagerState.currentPage != targetIdx) {
                coroutineScope.launch {
                    programmaticScrollTarget = targetIdx
                    try {
                        if (wasMainTab) {
                            pagerState.animateScrollToPage(targetIdx)
                        } else {
                            pagerState.scrollToPage(targetIdx)
                        }
                    } finally {
                        if (programmaticScrollTarget == targetIdx) {
                            programmaticScrollTarget = null
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { Triple(pagerState.currentPage, pagerState.settledPage, pagerState.isScrollInProgress) }
            .collect { (current, settled, scrolling) ->
                if (screen in mainTabs && programmaticScrollTarget == null && !scrolling && current == settled) {
                    val tab = mainTabs[settled]
                    if (screen != tab) {
                        if (searching) {
                            searching = false
                            searchQuery = ""
                        }
                        screen = tab
                    }
                }
            }
    }

    /* ── App list (Loaded asynchronously on IO thread) ── */
    var apps by remember { mutableStateOf(listOf<AppInfo>()) }
    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) { fetchInstalledApps(ctx) }
        apps = loaded
        val uidMap = loaded.associate { it.packageName to it.uid }
        PrefsManager.savePackageUidMap(ctx, uidMap)
        if (PrefsManager.isFloatingSpeedometerEnabled(ctx) &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(ctx))) {
            FloatingSpeedometerService.start(ctx)
        }
        val c3State = withContext(Dispatchers.IO) {
            ShizukuManager.initFirewallFramework(ctx.packageName)
            ShizukuManager.isChain3Enabled()
        }
        chain3Enabled = c3State
        if (hasUsageAccess(ctx)) {
            val withUsage = withContext(Dispatchers.IO) {
                val stats = DataUsageManager.getOverallStats(ctx, loaded, "today")
                val bytesByPkg = stats.appStats.associate { it.packageName to it.totalBytes }
                loaded.map { it.copy(todayBytes = bytesByPkg[it.packageName] ?: 0L) }
            }
            apps = withUsage
        }
    }

    /* ── Settings (loaded from persistent PrefsManager) ── */
    var bootStart           by remember { mutableStateOf(PrefsManager.isStartOnBoot(ctx)) }
    var serviceOn           by remember { mutableStateOf(PrefsManager.isServiceEnabled(ctx)) }
    var showPkg             by remember { mutableStateOf(PrefsManager.isShowPkg(ctx)) }
    var blockNotifs         by remember { mutableStateOf(PrefsManager.isBlockNotifications(ctx)) }
    var screenOffShield     by remember { mutableStateOf(PrefsManager.isScreenOffShield(ctx)) }
    var appLockEnabled      by remember { mutableStateOf(PrefsManager.isAppLockEnabled(ctx)) }
    var leakAlertsEnabled   by remember { mutableStateOf(PrefsManager.isLeakAlertsEnabled(ctx)) }
    var newAppAlertsEnabled by remember { mutableStateOf(PrefsManager.isNewAppAlertsEnabled(ctx)) }
    var updateNotifsEnabled by remember { mutableStateOf(PrefsManager.isUpdateNotificationsEnabled(ctx)) }

    /* ── Service sync helper ── */
    fun syncService(updatedApps: List<AppInfo>) {
        val smartPkgs    = updatedApps.filter { it.isSmartShield }.map { it.packageName }.toSet()
        val wifiPkgs     = updatedApps.filter { it.wifiBlocked }.map { it.packageName }.toSet()
        val dataPkgs     = updatedApps.filter { it.dataBlocked }.map { it.packageName }.toSet()
        val blackoutPkgs = updatedApps.filter { it.isBlackout }.map { it.packageName }.toSet()
        val strictPkgs   = updatedApps.filter { it.strictBackground }.map { it.packageName }.toSet()
        val uidMap       = updatedApps.associate { it.packageName to it.uid }

        PrefsManager.saveSmartShieldPackages(ctx, smartPkgs)
        PrefsManager.saveWifiBlockedPackages(ctx, wifiPkgs)
        PrefsManager.saveDataBlockedPackages(ctx, dataPkgs)
        PrefsManager.saveBlackoutPackages(ctx, blackoutPkgs)
        PrefsManager.saveStrictBackgroundPackages(ctx, strictPkgs)
        PrefsManager.savePackageUidMap(ctx, uidMap)
        PrefsManager.saveAutoBackupAsync(ctx)

        val shielded = updatedApps.filter { it.isSmartShield || it.wifiBlocked || it.dataBlocked || it.isBlackout }
        if (!serviceOn) return
        val intent = Intent(ctx, AppShieldService::class.java).apply {
            action = AppShieldService.ACTION_UPDATE
            putStringArrayListExtra(AppShieldService.EXTRA_PACKAGES, ArrayList(shielded.map { it.packageName }))
            putIntegerArrayListExtra(AppShieldService.EXTRA_UIDS, ArrayList(shielded.map { it.uid }))
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent)
            else ctx.startService(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /* ── Persistent Rotating Logs ── */
    val logs = remember {
        val shizukuStatus = when {
            !ShizukuManager.isShizukuAvailable() -> "${timestamp()}  W  Shizuku: Service not running"
            !ShizukuManager.hasShizukuPermission() -> "${timestamp()}  W  Shizuku: Permission not granted"
            else -> "${timestamp()}  I  Shizuku: Binder connected & authorized"
        }
        val svcStatus = if (serviceOn) {
            "${timestamp()}  I  Service: NetCordon monitoring active"
        } else {
            "${timestamp()}  W  Service: Firewall paused"
        }
        val persisted = PersistentLogManager.load(ctx)
        val initial = (listOf(svcStatus, shizukuStatus) + persisted).take(PersistentLogManager.MAX_ENTRIES)
        mutableStateListOf<String>().apply { addAll(initial) }
    }
    fun pushLog(line: String) {
        coroutineScope.launch(Dispatchers.IO) {
            PersistentLogManager.appendRaw(ctx, line)
        }
        if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            logs.add(0, line)
            if (logs.size > PersistentLogManager.MAX_ENTRIES) logs.removeAt(logs.lastIndex)
        } else {
            coroutineScope.launch(Dispatchers.Main) {
                logs.add(0, line)
                if (logs.size > PersistentLogManager.MAX_ENTRIES) logs.removeAt(logs.lastIndex)
            }
        }
    }

    val repairChain3: () -> Unit = {
        coroutineScope.launch(Dispatchers.IO) {
            val ok = ShizukuManager.ensureChain3Enabled()
            val c3 = ShizukuManager.isChain3Enabled()
            withContext(Dispatchers.Main) {
                chain3Enabled = c3
                showModernToast(if (ok) "Chain-3 firewall enabled" else "Unable to enable Chain-3")
                pushLog("${timestamp()}  ${if (ok) "I" else "E"}  Engine: Chain-3 ${if (ok) "enabled" else "enable failed"}")
            }
        }
    }

    /* ════════════════════════════════
       ONBOARDING / WALKTHROUGH SCREEN
       (FIRST LAUNCH USER GUIDE)
    ════════════════════════════════ */
    if (showWalkthrough) {
        OnboardingWalkthroughScreen(
            onComplete = {
                PrefsManager.setOnboardingCompleted(ctx, true)
                showWalkthrough = false
            }
        )
        return
    }

    /* ════════════════════════════════
       SETUP / PERMISSION SCREEN
       (NO-SCROLL, ZERO CLUTTER)
    ════════════════════════════════ */
    if (!setupDone) {
        CompactSetupScreen(
            shizukuOk = shizukuOk, usageOk = usageOk, notifOk = notifOk, batteryOk = batteryOk,
            onGrantShizuku = {
                Shizuku.requestPermission(1001)
                shizukuOk = ShizukuManager.hasShizukuPermission()
            },
            onGrantUsage   = { usageLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
            onGrantNotif   = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else notifOk = true
            },
            onGrantBattery = triggerBatteryGrant,
            onContinue = {
                PrefsManager.setSetupCompleted(ctx, true)
                setupDone = true
                val shielded = apps.filter { it.isShielded }
                val intent = Intent(ctx, AppShieldService::class.java).apply {
                    action = AppShieldService.ACTION_START
                    putStringArrayListExtra(AppShieldService.EXTRA_PACKAGES, ArrayList(shielded.map { it.packageName }))
                    putIntegerArrayListExtra(AppShieldService.EXTRA_UIDS, ArrayList(shielded.map { it.uid }))
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent)
                    else ctx.startService(intent)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        )
        return
    }

    /* ════════════════════════════════
       MAIN APP (AFTER SETUP)
    ════════════════════════════════ */
    /* ── App list (User-installed apps only) ── */
    val filtered = apps.filter {
        it.appName.contains(searchQuery, true) || it.packageName.contains(searchQuery, true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {

        /* ── Toolbar ── */
        when (screen) {
            "home" -> {
                Column(modifier = Modifier.background(TBg).statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(60.dp).padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (searching) {
                            IconButton(onClick = { searching = false; searchQuery = "" }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = OnBg)
                            }
                            TextField(
                                value = searchQuery, onValueChange = { searchQuery = it },
                                placeholder = { Text("Search applications…", color = Dim, fontSize = 16.sp) },
                                modifier = Modifier.weight(1f),
                                colors = TextFieldDefaults.colors(
                                    focusedTextColor = OnBg, unfocusedTextColor = OnBg,
                                    focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent
                                ),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.copy(fontSize = 16.sp)
                            )
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, null, tint = Dim)
                                }
                            }
                        } else {
                            Spacer(Modifier.width(16.dp))
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    Text(
                                        "NetCordon",
                                        color = OnBg,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                    when (seasonalEvent) {
                                        SeasonalEvent.CHRISTMAS -> SantaHatOverlay(
                                            modifier = Modifier.offset(x = (-6).dp, y = (-7).dp)
                                        )
                                        SeasonalEvent.NEW_YEAR -> NewYearSparkleOverlay(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .offset(x = 10.dp, y = (-3).dp)
                                        )
                                        SeasonalEvent.REPUBLIC_DAY, SeasonalEvent.NONE -> Unit
                                    }
                                }
                                if (seasonalEvent == SeasonalEvent.REPUBLIC_DAY) {
                                    Spacer(Modifier.width(6.dp))
                                    WavingFlagOverlay()
                                }
                                if (seasonalEvent != SeasonalEvent.NONE) {
                                    Spacer(Modifier.width(if (seasonalEvent == SeasonalEvent.NEW_YEAR) 14.dp else 8.dp))
                                    SeasonalHeaderPill(event = seasonalEvent, isDark = tc.isDark)
                                }
                            }

                            // ── Master ON/OFF Switch ──
                            NetCordonSwitch(
                                checked = serviceOn,
                                onCheckedChange = { newState ->
                                    serviceOn = newState
                                    PrefsManager.setServiceEnabled(ctx, newState)
                                    if (newState) {
                                        val shielded = apps.filter { it.isShielded }
                                        val intent = Intent(ctx, AppShieldService::class.java).apply {
                                            action = AppShieldService.ACTION_START
                                            putStringArrayListExtra(AppShieldService.EXTRA_PACKAGES, ArrayList(shielded.map { it.packageName }))
                                            putIntegerArrayListExtra(AppShieldService.EXTRA_UIDS, ArrayList(shielded.map { it.uid }))
                                        }
                                        try {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ctx.startForegroundService(intent)
                                            else ctx.startService(intent)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                        pushLog("${timestamp()}  I  Service: Master switch ON — Firewall active")
                                        coroutineScope.launch(Dispatchers.IO) {
                                            val c3 = ShizukuManager.isChain3Enabled()
                                            withContext(Dispatchers.Main) { chain3Enabled = c3 }
                                        }
                                    } else {
                                        val intent = Intent(ctx, AppShieldService::class.java).apply {
                                            action = AppShieldService.ACTION_STOP
                                        }
                                        try {
                                            ctx.startService(intent)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                        pushLog("${timestamp()}  W  Service: Master switch OFF — Restrictions paused")
                                        chain3Enabled = false
                                    }
                                    NetCordonTileService.requestTileRefresh(ctx)
                                },
                                modifier = Modifier.padding(end = 4.dp)
                            )

                            IconButton(onClick = { searching = true }) {
                                Icon(Icons.Default.Search, null, tint = OnBg.copy(alpha = 0.7f))
                            }
                        }
                    }
                    HorizontalDivider(color = CardBorder)
                }
            }
            "schedules" -> SubToolbar("Firewall Schedules", onBack = { navigateToTab("home") })
            "analytics" -> SubToolbar("Network Analytics", onBack = { navigateToTab("home") })
            "logs" -> SubToolbar("Logs", onBack = { screen = logsOrigin }) {
                IconButton(onClick = {
                    if (logs.isEmpty()) {
                        showModernToast("No logs to copy")
                    } else {
                        try {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                            cm?.setPrimaryClip(android.content.ClipData.newPlainText("NetCordon Logs", logs.joinToString("\n")))
                            showModernToast("Logs copied")
                        } catch (_: Exception) {
                            showModernToast("Unable to copy logs")
                        }
                    }
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy logs", tint = OnBg.copy(alpha = 0.8f))
                }
                IconButton(onClick = {
                    logs.clear()
                    coroutineScope.launch(Dispatchers.IO) { PersistentLogManager.clear(ctx) }
                    showModernToast("Logs cleared")
                }) {
                    Icon(Icons.Default.Delete, null, tint = OnBg.copy(alpha = 0.8f))
                }
            }
            "settings" -> SubToolbar("Settings", onBack = { navigateToTab("home") })
            "set_engine" -> SubToolbar("Permissions", onBack = { screen = "settings" })
            "set_protection" -> SubToolbar("Protection", onBack = { screen = "settings" })
            "set_tools" -> SubToolbar("Tools & Security", onBack = { screen = "settings" })
            "set_backup" -> SubToolbar("Backup", onBack = { screen = "settings" })
            "set_about" -> SubToolbar("About", onBack = { screen = "settings" })
            "themes" -> SubToolbar("Themes", onBack = { screen = "settings" })
        }

        /* ── Native Android System Back Navigation ── */
        BackHandler(enabled = searching || screen != "home") {
            when {
                searching -> {
                    searching = false
                    searchQuery = ""
                }
                screen == "logs" -> screen = logsOrigin
                screen == "themes" -> screen = "settings"
                screen.startsWith("set_") -> screen = "settings"
                screen != "home" -> navigateToTab("home")
            }
        }

        /* ── Shared Settings Screen renderer ── */
        val renderSettings: @Composable (String) -> Unit = { settingsPageKey ->
            SettingsScreen(
                onOpenThemesGallery = { screen = "themes" },
                onOpenLogs = { origin ->
                    logsOrigin = origin
                    screen = "logs"
                },
                logs = logs,
                logsCount = logs.size,
                onClearLogs = {
                    logs.clear()
                    coroutineScope.launch(Dispatchers.IO) { PersistentLogManager.clear(ctx) }
                },
                settingsPage = settingsPageKey,
                onOpenCategory = { screen = it },
                settingsListState = settingsListState,
                bootStart = bootStart, blockNotifs = blockNotifs, screenOffShield = screenOffShield,
                appLockEnabled = appLockEnabled, serviceOn = serviceOn,
                chain3Enabled = chain3Enabled, onRepairChain3 = repairChain3,
                newAppAlertsEnabled = newAppAlertsEnabled,
                onNewAppAlertsChange = { v ->
                    newAppAlertsEnabled = v
                    PrefsManager.setNewAppAlertsEnabled(ctx, v)
                    PrefsManager.saveAutoBackupAsync(ctx)
                    pushLog("${timestamp()}  I  Alerts: New App Shield ${if (v) "Enabled" else "Disabled"}")
                },
                updateNotifsEnabled = updateNotifsEnabled,
                onUpdateNotifsChange = { v ->
                    updateNotifsEnabled = v
                    PrefsManager.setUpdateNotificationsEnabled(ctx, v)
                    UpdateNotifier.syncSchedule(ctx)
                    if (v && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPerm(ctx)) {
                        notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                shizukuOk = shizukuOk, usageOk = usageOk, notifOk = notifOk, batteryOk = batteryOk,
                exactAlarmOk = exactAlarmOk, overlayOk = overlayOk,
                onBoot = { bootStart = it; PrefsManager.setStartOnBoot(ctx, it); PrefsManager.saveAutoBackupAsync(ctx) },
                onBlockNotifs = { v ->
                    blockNotifs = v
                    PrefsManager.setBlockNotifications(ctx, v)
                    syncService(apps)
                },
                onScreenOffShield = { v ->
                    screenOffShield = v
                    PrefsManager.setScreenOffShield(ctx, v)
                    pushLog("${timestamp()}  I  Rule: Screen Lock Auto-Shield ${if (v) "Enabled" else "Disabled"}")
                },
                onAppLockChange = { enabled ->
                    val lockAct = ctx.findActivity() as? FragmentActivity
                    if (lockAct != null && BiometricLockManager.canAuthenticate(ctx)) {
                        BiometricLockManager.authenticate(
                            activity = lockAct,
                            title = if (enabled) "Enable App Lock" else "Disable App Lock",
                            subtitle = "Authenticate to update NetCordon lock settings",
                            onSuccess = {
                                appLockEnabled = enabled
                                PrefsManager.setAppLockEnabled(ctx, enabled)
                                pushLog("${timestamp()}  I  Security: Biometric & PIN Lock ${if (enabled) "Enabled" else "Disabled"}")
                            },
                            onError = {
                                pushLog("${timestamp()}  W  Security: Biometric authentication cancelled")
                            }
                        )
                    } else {
                        appLockEnabled = enabled
                        PrefsManager.setAppLockEnabled(ctx, enabled)
                    }
                },
                leakAlertsEnabled = leakAlertsEnabled,
                onLeakAlertsChange = { v ->
                    leakAlertsEnabled = v
                    PrefsManager.setLeakAlertsEnabled(ctx, v)
                    pushLog("${timestamp()}  I  Radar: Background Leak Alerts ${if (v) "Enabled" else "Disabled"}")
                },
                onGrantUsage   = { usageLauncher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                onGrantNotif   = { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS) else notifOk = true },
                onGrantBattery = triggerBatteryGrant,
                onGrantShizuku = { Shizuku.requestPermission(1001) },
                onGrantExactAlarm = {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        exactAlarmOk = true
                        showModernToast("Always allowed on this Android version")
                    } else {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${ctx.packageName}")
                            })
                        } catch (_: Exception) {
                            try {
                                ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                    data = Uri.parse("package:${ctx.packageName}")
                                })
                            } catch (_: Exception) {
                                showModernToast("Could not open alarm settings")
                            }
                        }
                    }
                },
                onGrantOverlay = {
                    if (hasOverlayPerm(ctx)) {
                        overlayOk = true
                        try {
                            ctx.startActivity(Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${ctx.packageName}")
                            ))
                        } catch (_: Exception) {
                            showModernToast("Unable to open overlay settings")
                        }
                    } else if (ShizukuManager.hasShizukuPermission()) {
                        coroutineScope.launch(Dispatchers.IO) {
                            ShizukuManager.executeCommand("cmd appops set ${ctx.packageName} SYSTEM_ALERT_WINDOW allow")
                            withContext(Dispatchers.Main) {
                                overlayOk = hasOverlayPerm(ctx)
                                if (!overlayOk) {
                                    try {
                                        ctx.startActivity(Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${ctx.packageName}")
                                        ))
                                    } catch (_: Exception) {
                                        showModernToast("Unable to open overlay settings")
                                    }
                                }
                            }
                        }
                    } else {
                        try {
                            ctx.startActivity(Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${ctx.packageName}")
                            ))
                        } catch (_: Exception) {
                            showModernToast("Unable to open overlay settings")
                        }
                    }
                },
                onRestoreDefaults = {
                    val prevSchedules = PrefsManager.getSchedules(ctx)
                    val prevShielded = apps.filter { it.isShielded }
                    prevSchedules.forEach { ScheduleReceiver.cancel(ctx, it.id) }
                    FloatingSpeedometerService.stop(ctx)
                    PrefsManager.resetAllSettings(ctx)
                    UpdateNotifier.syncSchedule(ctx)
                    ctx.getSharedPreferences("netcordon_theme_prefs", Context.MODE_PRIVATE).edit().clear().apply()
                    coroutineScope.launch(Dispatchers.IO) {
                        PersistentLogManager.clear(ctx)
                        if (ShizukuManager.hasShizukuPermission() && prevShielded.isNotEmpty()) {
                            val resetRules = prevShielded.map {
                                ShizukuManager.BatchAppRule(
                                    packageName = it.packageName,
                                    uid = it.uid,
                                    mode = AppIsolationMode.ALLOWED,
                                    isForeground = true,
                                    strictBackground = false
                                )
                            }
                            ShizukuManager.applyBatchIsolationRules(
                                resetRules,
                                blockNotifications = false,
                                enableChain3 = false
                            )
                        }
                        val reloaded = fetchInstalledApps(ctx)
                        withContext(Dispatchers.Main) {
                            logs.clear()
                            apps = reloaded
                            bootStart = PrefsManager.isStartOnBoot(ctx)
                            serviceOn = PrefsManager.isServiceEnabled(ctx)
                            showPkg = PrefsManager.isShowPkg(ctx)
                            blockNotifs = PrefsManager.isBlockNotifications(ctx)
                            screenOffShield = PrefsManager.isScreenOffShield(ctx)
                            appLockEnabled = PrefsManager.isAppLockEnabled(ctx)
                            leakAlertsEnabled = PrefsManager.isLeakAlertsEnabled(ctx)
                            newAppAlertsEnabled = PrefsManager.isNewAppAlertsEnabled(ctx)
                            updateNotifsEnabled = PrefsManager.isUpdateNotificationsEnabled(ctx)
                            if (serviceOn) {
                                syncService(reloaded)
                            } else {
                                try {
                                    ctx.startService(Intent(ctx, AppShieldService::class.java).apply {
                                        action = AppShieldService.ACTION_STOP
                                    })
                                } catch (_: Exception) {
                                }
                            }
                            NetCordonTileService.requestTileRefresh(ctx)
                            onReloadThemePrefs()
                            showModernToast("All defaults restored")
                        }
                    }
                },
                onProfileRestored = {
                    coroutineScope.launch(Dispatchers.IO) {
                        val reloaded = fetchInstalledApps(ctx)
                        withContext(Dispatchers.Main) {
                            apps = reloaded
                            syncService(reloaded)
                            screenOffShield = PrefsManager.isScreenOffShield(ctx)
                            blockNotifs = PrefsManager.isBlockNotifications(ctx)
                            leakAlertsEnabled = PrefsManager.isLeakAlertsEnabled(ctx)
                            newAppAlertsEnabled = PrefsManager.isNewAppAlertsEnabled(ctx)
                            updateNotifsEnabled = PrefsManager.isUpdateNotificationsEnabled(ctx)
                            bootStart = PrefsManager.isStartOnBoot(ctx)
                            showPkg = PrefsManager.isShowPkg(ctx)
                            onReloadThemePrefs()
                            FloatingSpeedometerService.refresh(ctx)
                        }
                    }
                },
                onShowToast = showModernToast
            )
        }

        /* ── Screen Content ── */
        Box(modifier = Modifier.weight(1f)) {
            if (isMainTab) {
                HorizontalPager(
                    state = pagerState,
                    key = { mainTabs[it] },
                    userScrollEnabled = !searching,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (mainTabs[page]) {
                        "home" -> HomeContent(
                            apps            = filtered,
                            showPkg         = showPkg,
                            shizukuOk       = shizukuOk,
                            chain3Enabled   = chain3Enabled,
                            serviceOn       = serviceOn,
                            allowBackOverride = (screen == "home" && !searching),
                            onShizukuRetry  = {
                                shizukuOk = ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()
                                if (shizukuOk) {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val c3 = ShizukuManager.isChain3Enabled()
                                        withContext(Dispatchers.Main) { chain3Enabled = c3 }
                                    }
                                }
                            },
                            onGrantShizuku  = { Shizuku.requestPermission(1001) },
                            onRepairChain3  = repairChain3,
                            onOpenPolicy    = { app -> selectedAppForPolicy = app },
                            onBulkApply     = { selectedPkgs, mode ->
                                if (selectedPkgs.isEmpty()) return@HomeContent
                                coroutineScope.launch(Dispatchers.IO) {
                                    val wifiBlocked = (mode == AppIsolationMode.TOTAL_BLACKOUT)
                                    val dataBlocked = (mode == AppIsolationMode.TOTAL_BLACKOUT)
                                    val isSmart = (mode == AppIsolationMode.SMART_SHIELD)
                                    val isBlack = (mode == AppIsolationMode.TOTAL_BLACKOUT)
                                    val targetApps = apps.filter { selectedPkgs.contains(it.packageName) }
                                    val batchRules = mutableListOf<ShizukuManager.BatchAppRule>()
                                    for (a in targetApps) {
                                        PrefsManager.setAppIsolationMode(ctx, a.packageName, mode)
                                        if (mode == AppIsolationMode.ALLOWED) {
                                            PrefsManager.setAppWifiBlocked(ctx, a.packageName, false)
                                            PrefsManager.setAppDataBlocked(ctx, a.packageName, false)
                                        } else if (mode == AppIsolationMode.TOTAL_BLACKOUT) {
                                            PrefsManager.setAppWifiBlocked(ctx, a.packageName, true)
                                            PrefsManager.setAppDataBlocked(ctx, a.packageName, true)
                                        }
                                        batchRules.add(
                                            ShizukuManager.BatchAppRule(
                                                packageName = a.packageName,
                                                uid = a.uid,
                                                mode = mode,
                                                isForeground = (mode == AppIsolationMode.ALLOWED),
                                                strictBackground = a.strictBackground
                                            )
                                        )
                                    }
                                    withContext(Dispatchers.Main) {
                                        val nextApps = apps.map { a ->
                                            if (!selectedPkgs.contains(a.packageName)) a
                                            else a.copy(
                                                isSmartShield = isSmart,
                                                isBlackout = isBlack,
                                                wifiBlocked = if (mode == AppIsolationMode.SMART_SHIELD) a.wifiBlocked else wifiBlocked,
                                                dataBlocked = if (mode == AppIsolationMode.SMART_SHIELD) a.dataBlocked else dataBlocked
                                            )
                                        }
                                        apps = nextApps
                                        syncService(nextApps)
                                    }
                                    val ok = if (serviceOn && batchRules.isNotEmpty()) {
                                        ShizukuManager.applyBatchIsolationRules(
                                            batchRules,
                                            blockNotifications = if (mode == AppIsolationMode.ALLOWED) false else blockNotifs,
                                            enableChain3 = (mode != AppIsolationMode.ALLOWED)
                                        )
                                    } else true
                                    val label = when (mode) {
                                        AppIsolationMode.ALLOWED -> "Allowed"
                                        AppIsolationMode.SMART_SHIELD -> "Smart Shield"
                                        AppIsolationMode.TOTAL_BLACKOUT -> "Total Blackout"
                                    }
                                    withContext(Dispatchers.Main) {
                                        showModernToast("${targetApps.size} app(s) → $label")
                                        pushLog("${timestamp()}  ${if (ok) "I" else "W"}  Bulk: ${targetApps.size} app(s) -> $label")
                                    }
                                }
                            }
                        )
                        "schedules" -> SchedulesScreen(apps = apps)
                        "analytics" -> AnalyticsScreen(apps = apps)
                        "settings" -> renderSettings("home")
                    }
                }
            } else {
                when (screen) {
                    "logs" -> LogsScreen(logs)
                    "set_donate" -> com.sachinmandawi.donate.DonateScreen(
                        config = com.sachinmandawi.donate.DonateConfig(
                            appName = "NetCordon",
                            buyMeACoffeeUrl = "https://buymeacoffee.com/smandavi202",
                            githubRepoUrl = "https://github.com/sachinmandawi/NetCordon",
                            description = "Free, open-source & ad-free. If NetCordon helps you, your support keeps updates coming.",
                            otherMethods = listOf(
                                com.sachinmandawi.donate.DonateMethodPresets.upi("darkcaptain@ybl", com.sachinmandawi.netcordon.R.drawable.ic_upi),
                                com.sachinmandawi.donate.DonateMethodPresets.binancePay("1138545342", com.sachinmandawi.netcordon.R.drawable.ic_binance)
                            )
                        ),
                        coffeeIconRes = com.sachinmandawi.netcordon.R.drawable.ic_buymeacoffee,
                        onBack = { screen = "settings" },
                        onOpenUrl = { url -> try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) } catch (_: Exception) {} },
                        onCopyLink = { url ->
                            try {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText("Link", url))
                                showModernToast("Link copied: $url")
                            } catch (_: Exception) { showModernToast("Unable to copy Link") }
                        },
                        onCopyMethod = { label, value ->
                            try {
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                cm?.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
                                showModernToast("$label copied: $value")
                            } catch (_: Exception) { showModernToast("Unable to copy $label") }
                        },
                        onShareApp = {
                            try {
                                val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(android.content.Intent.EXTRA_TEXT, "https://github.com/sachinmandawi/NetCordon")
                                }
                                ctx.startActivity(android.content.Intent.createChooser(sendIntent, "Share NetCordon"))
                            } catch (_: Exception) {}
                        },
                        onReportBug = {
                            try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/sachinmandawi/NetCordon/issues"))) } catch (_: Exception) {}
                        },
                        palette = com.sachinmandawi.donate.DonatePalette.fromColorScheme(MaterialTheme.colorScheme, isDark = isDarkMode)
                    )
                    "set_engine", "set_protection", "set_tools", "set_backup", "set_about" -> renderSettings(
                        when (screen) {
                            "set_engine" -> "engine"
                            "set_protection" -> "protection"
                            "set_tools" -> "tools"
                            "set_backup" -> "backup"
                            else -> "about"
                        }
                    )
                    "themes" -> ThemesGalleryContent(
                        themeMode = themeSelection.mode,
                        lightThemeId = themeSelection.lightThemeId,
                        darkThemeId = themeSelection.darkThemeId,
                        onSetThemeMode = onSetThemeMode,
                        onSelectTheme = onSelectTheme,
                        modifier = Modifier.fillMaxSize(),
                        extraControls = if (isDarkMode) {
                            {
                                NCGroupCard {
                                    NCSwitchRow(
                                        icon = Icons.Default.Contrast,
                                        iconBg = ncIconTintBg(OnBg, tc.isDark),
                                        iconTint = OnBg,
                                        title = "Pure AMOLED Black",
                                        subtitle = "True #000000 background",
                                        checked = isAmoledMode,
                                        onCheckedChange = onAmoledModeChange
                                    )
                                }
                            }
                        } else null
                    )
                }
            }
        }

        /* ── Bottom Navigation Bar ── */
        val bottomBarTab = when {
            !isMainTab -> "settings"
            programmaticScrollTarget != null -> screen
            else -> mainTabs.getOrElse(pagerState.currentPage) { "home" }
        }
        NetCordonBottomBar(selectedTab = bottomBarTab, onSelectTab = navigateToTab)

        /* ── 3-Tier App Isolation Policy Bottom Sheet ── */
        val curPolicyApp = selectedAppForPolicy
        if (curPolicyApp != null) {
            AppPolicyBottomSheet(
                app = curPolicyApp,
                onDismiss = { selectedAppForPolicy = null },
                onApply = { mode, quotaBytes, wifiBlocked, dataBlocked, strictBackground ->
                    val pkg = curPolicyApp.packageName
                    val uid = curPolicyApp.uid

                    // 1. Save separate Wi-Fi, Mobile Data, and Strict Background rules
                    PrefsManager.setAppWifiBlocked(ctx, pkg, wifiBlocked)
                    PrefsManager.setAppDataBlocked(ctx, pkg, dataBlocked)
                    PrefsManager.setAppStrictBackground(ctx, pkg, strictBackground)

                    // 2. Save explicit base mode to PrefsManager (never overwrite base mode with temporary quota blackout)
                    PrefsManager.setAppIsolationMode(ctx, pkg, mode)
                    PrefsManager.setAppDailyQuota(ctx, pkg, quotaBytes)
                    selectedAppForPolicy = null

                    // 3. Evaluate quota & enforce real network isolation via Shizuku on IO thread
                    coroutineScope.launch(Dispatchers.IO) {
                        val (todayStart, todayEnd) = DataUsageManager.getTimeRange("today")
                        val todayStats = DataUsageManager.getUidStats(ctx, uid, todayStart, todayEnd)
                        val todayUsedBytes = todayStats.first + todayStats.second + todayStats.third + todayStats.fourth
                        val isQuotaExceeded = (quotaBytes > 0L && todayUsedBytes >= quotaBytes)
                        PrefsManager.setAppQuotaBlocked(ctx, pkg, isQuotaExceeded)

                        val isBlack = (mode == AppIsolationMode.TOTAL_BLACKOUT) || isQuotaExceeded
                        val isSmart = (mode == AppIsolationMode.SMART_SHIELD)

                        val isWifiActiveNow = try {
                            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
                            val net = cm?.activeNetwork
                            val caps = if (net != null) cm.getNetworkCapabilities(net) else null
                            caps?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) == true
                        } catch (_: Exception) {
                            false
                        }
                        val effectiveMode = PrefsManager.computeEffectiveIsolationMode(
                            isBlackout = isBlack,
                            isSmartShield = isSmart,
                            isWifiBlocked = wifiBlocked,
                            isDataBlocked = dataBlocked,
                            isWifiActive = isWifiActiveNow,
                            isForeground = false
                        )

                        withContext(Dispatchers.Main) {
                            val nextApps = apps.map {
                                if (it.packageName != pkg) it
                                else it.copy(
                                    wifiBlocked = wifiBlocked,
                                    dataBlocked = dataBlocked,
                                    isBlackout = isBlack,
                                    isSmartShield = isSmart,
                                    dailyQuotaBytes = quotaBytes,
                                    strictBackground = strictBackground,
                                    todayBytes = todayUsedBytes
                                )
                            }
                            apps = nextApps
                            syncService(nextApps)
                        }

                        if (serviceOn) {
                            val ok = ShizukuManager.setAppIsolation(
                                packageName = pkg,
                                uid = uid,
                                mode = effectiveMode,
                                isForeground = false,
                                blockNotifications = if (effectiveMode == AppIsolationMode.ALLOWED) false else blockNotifs,
                                strictBackgroundChain3 = strictBackground
                            )
                            val modeLabel = when (effectiveMode) {
                                AppIsolationMode.ALLOWED -> "Allowed (Internet Active)"
                                AppIsolationMode.SMART_SHIELD -> if (strictBackground) "Smart Shield + Strict Chain-3" else "Smart Shield (Cut on close • Resume when open)"
                                AppIsolationMode.TOTAL_BLACKOUT -> "Total Blackout (0 KB/s offline)"
                            }
                            pushLog("${timestamp()}  ${if (ok) "I" else "W"}  Policy: ${curPolicyApp.appName} -> $modeLabel ${if (ok) "✓" else "(Check Shizuku)"}")
                        } else {
                            pushLog("${timestamp()}  I  Policy saved: ${curPolicyApp.appName} (Firewall paused)")
                        }
                    }
                }
            )
        }
        }

        // Non-interactive seasonal particles (completely unmounted when NONE = 0% CPU)
        if (seasonalEvent != SeasonalEvent.NONE) {
            SeasonalParticlesOverlay(
                event = seasonalEvent,
                isDark = tc.isDark,
                accentColor = tc.green
            )
        }

        // Modern Floating In-App Toast Pill (Centered above bottom bar)
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(tween(160)) + slideInVertically(tween(200), initialOffsetY = { 30 }),
            exit = fadeOut(tween(160)) + slideOutVertically(tween(200), targetOffsetY = { 30 }),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp)
        ) {
            toastMessage?.let { ModernToastPill(it) }
        }
    }
}

/* ─── Helper: build pre-filled GitHub bug report URL ─── */
internal fun buildGitHubBugReportUrl(
    title: String,
    description: String,
    diagnostics: String = ""
): String {
    fun encode(value: String): String =
        java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    val cleanTitle = title.trim().ifEmpty { "Bug report" }
    val body = buildString {
        appendLine("### Description")
        appendLine(description.trim().ifEmpty { "_Describe what happened and steps to reproduce._" })
        if (diagnostics.isNotBlank()) {
            appendLine()
            appendLine(diagnostics.trim())
        }
    }.trim()

    return "https://github.com/sachinmandawi/NetCordon/issues/new?labels=bug&title=${encode(cleanTitle)}&body=${encode(body)}"
}

/* ─── Timestamp helper ─── */
fun timestamp(): String {
    return java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault()).format(java.util.Date())
}

/* ─── Log Parser helper ─── */
internal data class ParsedLogEntry(
    val timestamp: String,
    val level: String,
    val message: String
)

internal fun parseLogEntry(raw: String): ParsedLogEntry {
    val match = Regex("""^(\S+)\s+([VDIWE])\s{2}(.+)$""").find(raw.trim())
    return if (match != null) {
        ParsedLogEntry(
            timestamp = match.groupValues[1].substringBefore("."),
            level = match.groupValues[2],
            message = match.groupValues[3].trim()
        )
    } else {
        ParsedLogEntry(timestamp = "", level = "I", message = raw.trim())
    }
}

/* ─── Sub-screen Toolbar ─── */
@Composable
fun SubToolbar(title: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Column(modifier = Modifier.background(TBg).statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(60.dp).padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = OnBg)
            }
            Text(title, color = OnBg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        HorizontalDivider(color = CardBorder)
    }
}

/* ═══════════════════════════════════════════════════
   ONBOARDING / APP WALKTHROUGH (FIRST LAUNCH GUIDE)
═══════════════════════════════════════════════════ */

data class WalkthroughSlide(
    val badge: String,
    val badgeColor: Color,
    val title: String,
    val subtitle: String,
    val iconVector: androidx.compose.ui.graphics.vector.ImageVector? = null,
    val useAppLogo: Boolean = false,
    val bullets: List<Pair<String, Color>>
)

@Composable
fun OnboardingWalkthroughScreen(
    onComplete: () -> Unit
) {
    val greenColor = Green
    val yellowColor = Yellow
    val redColor = Red
    val blueColor = Blue
    val slides = remember(greenColor, yellowColor, redColor, blueColor) {
        listOf(
            WalkthroughSlide(
                badge = "ROOTLESS • FREE",
                badgeColor = greenColor,
                title = "No-VPN Firewall",
                subtitle = "Direct Shizuku control. Zero battery drain.",
                useAppLogo = true,
                bullets = listOf(
                    Pair("⚡ Works alongside your real VPN", greenColor),
                    Pair("🛡️ Open-source · Zero ads", blueColor)
                )
            ),
            WalkthroughSlide(
                badge = "3 MODES",
                badgeColor = yellowColor,
                title = "Tap to Control",
                subtitle = "Choose a rule for any app:",
                iconVector = Icons.Default.Shield,
                bullets = listOf(
                    Pair("🟢 Allowed · Full access", greenColor),
                    Pair("🟡 Smart Shield · Background cut", yellowColor),
                    Pair("🔴 Blackout · Offline", redColor)
                )
            ),
            WalkthroughSlide(
                badge = "TIMERS",
                badgeColor = blueColor,
                title = "Auto Schedules",
                subtitle = "Set focus & sleep rules:",
                iconVector = Icons.Default.Schedule,
                bullets = listOf(
                    Pair("🌙 Bedtime auto-blackout", yellowColor),
                    Pair("📚 Work focus timers", blueColor)
                )
            ),
            WalkthroughSlide(
                badge = "PRIVACY",
                badgeColor = blueColor,
                title = "Radar & Lock",
                subtitle = "Spot leaks & protect settings:",
                iconVector = Icons.Default.Security,
                bullets = listOf(
                    Pair("🚨 Background activity alerts", redColor),
                    Pair("🔐 Biometric & PIN lock", greenColor)
                )
            )
        )
    }

    var currentIndex by remember { mutableIntStateOf(0) }
    val slide = slides[currentIndex]

    BackHandler(enabled = currentIndex > 0) {
        currentIndex--
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Top Bar: Step & Skip ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Surf,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Text(
                    text = "Guide ${currentIndex + 1} of ${slides.size}",
                    color = Dim,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }

            if (currentIndex < slides.size - 1) {
                TextButton(
                    onClick = onComplete,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Skip Guide", color = Dim.copy(alpha = 0.8f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Spacer(modifier = Modifier.size(1.dp))
            }
        }

        // ── Middle: Slide Card ──
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hero Icon
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(slide.badgeColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                if (slide.useAppLogo) {
                    Image(
                        painter = painterResource(R.drawable.ic_app_logo),
                        contentDescription = "NetCordon Logo",
                        modifier = Modifier.size(52.dp)
                    )
                } else if (slide.iconVector != null) {
                    Icon(
                        imageVector = slide.iconVector,
                        contentDescription = null,
                        tint = slide.badgeColor,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Badge
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = slide.badgeColor.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, slide.badgeColor.copy(alpha = 0.35f))
            ) {
                Text(
                    text = slide.badge,
                    color = slide.badgeColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = slide.title,
                color = OnBg,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = slide.subtitle,
                color = Dim,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(Modifier.height(20.dp))

            // Highlight Bullets
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                slide.bullets.forEach { (text, color) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Surf,
                        border = BorderStroke(1.2.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = text,
                                color = OnBg,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // ── Bottom: Indicators & Controls ──
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Dots indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.indices.forEach { index ->
                    val isSelected = index == currentIndex
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (isSelected) 24.dp else 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isSelected) Green else Dim.copy(alpha = 0.3f))
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentIndex > 0) {
                    OutlinedButton(
                        onClick = { currentIndex-- },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = OnBg),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Back", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Button(
                    onClick = {
                        if (currentIndex < slides.size - 1) {
                            currentIndex++
                        } else {
                            onComplete()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green),
                    modifier = Modifier
                        .weight(if (currentIndex > 0) 2f else 1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = if (currentIndex < slides.size - 1) "Continue" else "Get Started",
                        color = OnGreen,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = if (currentIndex < slides.size - 1) Icons.Default.ChevronRight else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = OnGreen,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/* ═══════════════════════════════════════════════════
   ULTRA-SLEEK ZERO-SCROLL SETUP SCREEN (NO CLUTTER)
═══════════════════════════════════════════════════ */
@Composable
fun CompactSetupScreen(
    shizukuOk: Boolean, usageOk: Boolean, notifOk: Boolean, batteryOk: Boolean,
    onGrantShizuku: () -> Unit, onGrantUsage: () -> Unit, onGrantNotif: () -> Unit, onGrantBattery: () -> Unit,
    onContinue: () -> Unit
) {
    val allRequired = shizukuOk && usageOk && notifOk

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // ── Top: Minimal Hero ──
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_app_logo),
                contentDescription = "NetCordon",
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "App Permissions",
                color = OnBg,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Grant permissions to start",
                color = Dim,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }

        // ── Center: 4 Compact Rows ──
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MinimalPermRow(
                title = "Shizuku Service",
                desc = "ADB policy execution",
                granted = shizukuOk,
                required = true,
                btnText = "Authorize",
                onGrant = onGrantShizuku
            )

            MinimalPermRow(
                title = "Usage Access",
                desc = "Foreground app detection",
                granted = usageOk,
                required = true,
                btnText = "Grant",
                onGrant = onGrantUsage
            )

            MinimalPermRow(
                title = "Notifications",
                desc = "Background service status",
                granted = notifOk,
                required = true,
                btnText = "Grant",
                onGrant = onGrantNotif
            )

            MinimalPermRow(
                title = "Battery Optimization",
                desc = "Keep service alive in background",
                granted = batteryOk,
                required = false,
                btnText = "Ignore",
                onGrant = onGrantBattery
            )
        }

        // ── Bottom: Continue Button ──
        Button(
            onClick = onContinue,
            enabled = allRequired,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Green,
                disabledContainerColor = Surf2
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (allRequired) "Continue to App" else "Grant required permissions",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (allRequired) OnGreen else Dim
            )
        }
    }
}

/* ─── Compact Minimal Permission Row (Single Line Clean Design) ─── */
@Composable
fun MinimalPermRow(
    title: String,
    desc: String,
    granted: Boolean,
    required: Boolean,
    btnText: String,
    onGrant: () -> Unit
) {
    Surface(
        color = Surf,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, if (granted) Green.copy(alpha = 0.35f) else CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status Icon
            Icon(
                if (granted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                null,
                tint = if (granted) Green else Dim,
                modifier = Modifier.size(20.dp)
            )

            // Text Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        color = OnBg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (!granted && required) {
                        Surface(
                            color = Red.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "REQUIRED",
                                color = Red,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = desc,
                    color = Dim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Grant Action Button (Fixed Width 76.dp & Height 32.dp)
            if (granted) {
                Surface(
                    color = Green.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, Green.copy(alpha = 0.35f)),
                    modifier = Modifier.width(76.dp).height(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "DONE",
                            color = Green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Button(
                    onClick = onGrant,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (required) Green.copy(alpha = 0.15f) else Surf2,
                        contentColor = if (required) Green else OnBg
                    ),
                    border = BorderStroke(1.2.dp, if (required) Green.copy(alpha = 0.5f) else CardBorder),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.width(76.dp).height(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(btnText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/* ─── 3-Step Live Shizuku Setup Card ─── */
@Composable
fun ShizukuSetupCard(
    shizukuOk: Boolean,
    onGrantShizuku: () -> Unit,
    onRetry: () -> Unit
) {
    val ctx = LocalContext.current
    val installed = remember(shizukuOk) { isShizukuPackageInstalled(ctx) }
    val running = remember(shizukuOk) { ShizukuManager.isShizukuAvailable() }

    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = Surf,
        border = BorderStroke(1.2.dp, Red.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Bolt, null, tint = Red, modifier = Modifier.size(18.dp))
                Text("Shizuku Setup", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                    Text("RETRY", color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            listOf(
                Triple("1. Install Shizuku", installed, if (installed) "Installed" else "Tap Get Shizuku"),
                Triple("2. Start Service", running, if (running) "Running" else "Wireless Debugging / ADB"),
                Triple("3. Authorize NetCordon", shizukuOk, if (shizukuOk) "Granted" else "Grant permission")
            ).forEach { (title, done, hint) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (done) Green else Dim,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(title, color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(hint, color = if (done) Green else Dim, fontSize = 11.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        when {
                            !installed -> {
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                                } catch (_: Exception) {
                                }
                            }
                            !running -> {
                                try {
                                    val launch = ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                    if (launch != null) ctx.startActivity(launch)
                                } catch (_: Exception) {
                                }
                            }
                            else -> onGrantShizuku()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (running) Green else Red),
                    modifier = Modifier.weight(1f).height(38.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when {
                            !installed -> "Get Shizuku"
                            !running -> "Open Shizuku"
                            else -> "Authorize"
                        },
                        color = if (running) OnGreen else Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/* ─── Home Screen ─── */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeContent(
    apps: List<AppInfo>,
    showPkg: Boolean,
    shizukuOk: Boolean,
    chain3Enabled: Boolean? = null,
    serviceOn: Boolean,
    onShizukuRetry: () -> Unit,
    onGrantShizuku: () -> Unit = {},
    onRepairChain3: () -> Unit = {},
    onOpenPolicy: (AppInfo) -> Unit,
    onBulkApply: (Set<String>, AppIsolationMode) -> Unit = { _, _ -> },
    allowBackOverride: Boolean = true
) {
    val ctx = LocalContext.current
    var filterMode by remember { mutableStateOf("all") } // all | blocked | high_data | active
    var sortMode by remember { mutableStateOf("name") }  // name | data | leaks
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedPackages by remember { mutableStateOf(setOf<String>()) }
    val quotaBlockedSet = remember(apps) { PrefsManager.getBlackoutPackages(ctx) }
    val leakCounts = remember(apps, sortMode) { PrefsManager.getTodayBlockedAttempts(ctx) }
    val displayedApps = remember(apps, filterMode, sortMode, leakCounts) {
        filterAndSortApps(apps, filterMode, sortMode, leakCounts)
    }
    val blockedCount = apps.count { it.isShielded }
    val highDataCount = apps.count { it.todayBytes >= 50L * 1024L * 1024L }

    BackHandler(enabled = allowBackOverride && multiSelectMode) {
        multiSelectMode = false
        selectedPackages = emptySet()
    }

    Box(modifier = Modifier.fillMaxSize().background(if (AppThemeMeta.hasArt) BG.copy(alpha = 0.36f) else Color.Transparent)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (multiSelectMode) 82.dp else 12.dp)
        ) {
            // 3-step live Shizuku setup card / status banners
            if (!shizukuOk) item {
                ShizukuSetupCard(
                    shizukuOk = shizukuOk,
                    onGrantShizuku = onGrantShizuku,
                    onRetry = onShizukuRetry
                )
            } else if (!serviceOn) item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Yellow.copy(alpha = 0.1f),
                    border = BorderStroke(1.2.dp, Yellow.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PauseCircle, null, tint = Yellow, modifier = Modifier.size(16.dp))
                        Text("Firewall paused · Tap switch to resume", color = OnBg, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    }
                }
            } else if (chain3Enabled == false) item {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Yellow.copy(alpha = 0.1f),
                    border = BorderStroke(1.2.dp, Yellow.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Security, null, tint = Yellow, modifier = Modifier.size(16.dp))
                        Text("Chain-3 engine disabled", color = OnBg, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = onRepairChain3, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)) {
                            Text("ENABLE", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Smart filter + sort chip bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val chips = listOf(
                        Triple("all", "All (${apps.size})", Green),
                        Triple("blocked", "Restricted ($blockedCount)", Red),
                        Triple("high_data", "50MB+ ($highDataCount)", Blue),
                        Triple("active", "Active (${apps.size - blockedCount})", Green)
                    )
                    chips.forEach { (key, label, accent) ->
                        val active = (filterMode == key)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (active) accent.copy(alpha = 0.12f) else Surf2,
                            border = BorderStroke(1.2.dp, if (active) accent else CardBorder),
                            modifier = Modifier.clickable { filterMode = if (active && key != "all") "all" else key }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (active) Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent))
                                Text(label, color = if (active) accent else Dim, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }

                    // Sort toggle chip
                    val sortLabel = when (sortMode) {
                        "data" -> "Sort: Data"
                        "leaks" -> "Sort: Leaks"
                        else -> "Sort: A–Z"
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Surf2,
                        border = BorderStroke(1.2.dp, if (sortMode != "name") Green else CardBorder),
                        modifier = Modifier.clickable {
                            sortMode = when (sortMode) {
                                "name" -> "data"
                                "data" -> "leaks"
                                else -> "name"
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, null, tint = if (sortMode != "name") Green else Dim, modifier = Modifier.size(13.dp))
                            Text(sortLabel, color = if (sortMode != "name") Green else Dim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                HorizontalDivider(color = Div, modifier = Modifier.padding(horizontal = 14.dp))
            }

            items(displayedApps, key = { it.packageName }) { app ->
                val isSelected = selectedPackages.contains(app.packageName)
                AppRow(
                    app = app,
                    showPkg = showPkg,
                    isPermBlackout = quotaBlockedSet.contains(app.packageName),
                    multiSelectMode = multiSelectMode,
                    isSelected = isSelected,
                    onLongPress = {
                        if (!multiSelectMode) {
                            multiSelectMode = true
                            selectedPackages = setOf(app.packageName)
                        }
                    },
                    onOpenPolicy = {
                        if (multiSelectMode) {
                            selectedPackages = if (isSelected) selectedPackages - app.packageName else selectedPackages + app.packageName
                            if (selectedPackages.isEmpty()) multiSelectMode = false
                        } else {
                            onOpenPolicy(app)
                        }
                    }
                )
                HorizontalDivider(color = Div, modifier = Modifier.padding(start = 76.dp, end = 14.dp))
            }
        }

        // Bulk Multi-Select Bottom Bar
        AnimatedVisibility(
            visible = multiSelectMode,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Surf,
                border = BorderStroke(1.2.dp, Green.copy(alpha = 0.45f)),
                shadowElevation = 6.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("${selectedPackages.size} selected", color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        TextButton(
                            onClick = {
                                val visiblePkgs = displayedApps.map { it.packageName }.toSet()
                                selectedPackages = if (selectedPackages.containsAll(visiblePkgs)) emptySet() else visiblePkgs
                                if (selectedPackages.isEmpty()) multiSelectMode = false
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("All", color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { multiSelectMode = false; selectedPackages = emptySet() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, null, tint = Dim, modifier = Modifier.size(16.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            Triple("Allow", Green, AppIsolationMode.ALLOWED),
                            Triple("Shield", Yellow, AppIsolationMode.SMART_SHIELD),
                            Triple("Blackout", Red, AppIsolationMode.TOTAL_BLACKOUT)
                        ).forEach { (label, accent, mode) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        val targets = selectedPackages
                                        multiSelectMode = false
                                        selectedPackages = emptySet()
                                        onBulkApply(targets, mode)
                                    }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ─── App Row ─── */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    app: AppInfo,
    showPkg: Boolean,
    isPermBlackout: Boolean = false,
    multiSelectMode: Boolean = false,
    isSelected: Boolean = false,
    onLongPress: () -> Unit = {},
    onOpenPolicy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) Green.copy(alpha = 0.08f) else Color.Transparent)
            .combinedClickable(
                onClick = onOpenPolicy,
                onLongClick = onLongPress
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (multiSelectMode) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onOpenPolicy() },
                colors = CheckboxDefaults.colors(checkedColor = Green, uncheckedColor = Dim, checkmarkColor = OnGreen),
                modifier = Modifier.padding(end = 4.dp)
            )
        }
        // App icon — bordered and clear
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Surf2)
                .border(1.dp, CardBorder, RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (app.iconBitmap != null) {
                Image(
                    bitmap = app.iconBitmap,
                    contentDescription = app.appName,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = app.appName.take(1).uppercase(),
                    color = Green,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 13.dp, end = 10.dp)
        ) {
            Text(
                text = app.appName,
                color = OnBg,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 1.dp)
            ) {
                if (showPkg) {
                    Text(
                        text = app.packageName,
                        color = Dim,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (app.todayBytes >= 100L * 1024L) {
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Blue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = DataUsageManager.formatBytes(app.todayBytes),
                            color = Blue,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                val quota = app.dailyQuotaBytes
                if (quota > 0L) {
                    val isQuotaBlocked = app.isBlackout && !isPermBlackout
                    Spacer(Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isQuotaBlocked) Red.copy(alpha = 0.15f) else Green.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (isQuotaBlocked) "Limit Hit" else "Quota ${DataUsageManager.formatBytes(quota)}",
                            color = if (isQuotaBlocked) Red else Green,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }

        // Right side: Mode pill with colored dot + chevron
        val modeColor = when {
            app.isBlackout || (app.wifiBlocked && app.dataBlocked) -> Red
            app.isSmartShield || app.wifiBlocked || app.dataBlocked -> Yellow
            else -> Green
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = modeColor.copy(alpha = 0.12f),
                border = BorderStroke(1.2.dp, modeColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(modeColor))
                    Text(
                        text = when {
                            app.isBlackout || (app.wifiBlocked && app.dataBlocked) -> "Blackout"
                            app.isSmartShield && app.strictBackground -> "Strict"
                            app.isSmartShield -> "Shield"
                            app.wifiBlocked -> "Wi-Fi Cut"
                            app.dataBlocked -> "Data Cut"
                            else -> "Active"
                        },
                        color = modeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (!multiSelectMode) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Dim.copy(alpha = 0.4f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/* ─── Modern In-App Floating Toast Pill (Ultra-Slim & Sleek) ─── */
@Composable
fun ModernToastPill(
    message: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalThemeColors.current.isDark
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xF218221C) else Color(0xF2101713),
        border = BorderStroke(1.dp, Green.copy(alpha = 0.5f)),
        shadowElevation = 4.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(Green)
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/* ─── 3-Tier App Isolation Policy Bottom Sheet ─── */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPolicyBottomSheet(
    app: AppInfo,
    onDismiss: () -> Unit,
    onApply: (mode: AppIsolationMode, quotaBytes: Long, wifiBlocked: Boolean, dataBlocked: Boolean, strictBackground: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ctx = LocalContext.current
    var wifiAllowed by remember(app.packageName) {
        mutableStateOf(!app.wifiBlocked)
    }
    var dataAllowed by remember(app.packageName) {
        mutableStateOf(!app.dataBlocked)
    }
    var currentMode by remember(app.packageName, app.baseIsolationMode) { mutableStateOf(app.baseIsolationMode) }
    var dailyQuota by remember(app.packageName) { mutableStateOf(app.dailyQuotaBytes) }
    var strictBackground by remember(app.packageName, app.strictBackground) { mutableStateOf(app.strictBackground) }
    var showCustomQuotaDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Surf,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(34.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Div)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 22.dp)
        ) {
            // App Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Surf2),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.iconBitmap != null) {
                        Image(
                            bitmap = app.iconBitmap,
                            contentDescription = app.appName,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = app.appName.take(1).uppercase(),
                            color = Green,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appName,
                        color = OnBg,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        color = Dim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Selected Mode Chip — with colored dot
                val modeChipColor = when (currentMode) {
                    AppIsolationMode.ALLOWED -> Green
                    AppIsolationMode.SMART_SHIELD -> Yellow
                    AppIsolationMode.TOTAL_BLACKOUT -> Red
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = modeChipColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, modeChipColor.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(modeChipColor))
                        Text(
                            text = when (currentMode) {
                                AppIsolationMode.ALLOWED -> "Active"
                                AppIsolationMode.SMART_SHIELD -> "Shielded"
                                AppIsolationMode.TOTAL_BLACKOUT -> "Blackout"
                            },
                            color = modeChipColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // 3 Mode Selection Cards (Clicks only select locally, nothing is saved until Apply is clicked)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Mode 1: Always Allowed
                PolicyModeCard(
                    title = "Always Allowed",
                    subtitle = "Normal internet access",
                    icon = Icons.Default.CheckCircle,
                    accentColor = Green,
                    isSelected = currentMode == AppIsolationMode.ALLOWED,
                    onClick = {
                        currentMode = AppIsolationMode.ALLOWED
                        wifiAllowed = true
                        dataAllowed = true
                    }
                )

                // Mode 2: Smart Shield
                PolicyModeCard(
                    title = "Smart Shield",
                    subtitle = "Cut on close · Auto-resume",
                    icon = Icons.Default.Shield,
                    accentColor = Yellow,
                    isSelected = currentMode == AppIsolationMode.SMART_SHIELD,
                    onClick = {
                        currentMode = AppIsolationMode.SMART_SHIELD
                        if (!wifiAllowed && !dataAllowed) {
                            wifiAllowed = true
                            dataAllowed = true
                        }
                    }
                )

                if (currentMode == AppIsolationMode.SMART_SHIELD) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (strictBackground) Yellow.copy(alpha = 0.1f) else Surf2,
                        border = BorderStroke(1.dp, if (strictBackground) Yellow.copy(alpha = 0.45f) else CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Security, null, tint = if (strictBackground) Yellow else Dim, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Strict Push Block", color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text("Drop even FCM wake-ups via Chain-3", color = Dim, fontSize = 10.sp)
                            }
                            NetCordonSwitch(checked = strictBackground, onCheckedChange = { strictBackground = it })
                        }
                    }
                }

                // Mode 3: Total Blackout
                PolicyModeCard(
                    title = "Total Blackout",
                    subtitle = "100% offline · Zero traffic",
                    icon = Icons.Default.Block,
                    accentColor = Red,
                    isSelected = currentMode == AppIsolationMode.TOTAL_BLACKOUT,
                    onClick = {
                        currentMode = AppIsolationMode.TOTAL_BLACKOUT
                        wifiAllowed = false
                        dataAllowed = false
                    }
                )
            }

            Spacer(Modifier.height(14.dp))

            // ── Network Interface Access Controls (Wi-Fi & Mobile Data) ──
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Surf2,
                border = BorderStroke(1.2.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "NETWORK INTERFACE ACCESS",
                            color = Dim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (wifiAllowed && dataAllowed) "Both Networks Active"
                            else if (!wifiAllowed && !dataAllowed) "All Networks Blocked"
                            else if (wifiAllowed) "Wi-Fi Only"
                            else "Mobile Data Only",
                            color = if (wifiAllowed || dataAllowed) Green else Red,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Wi-Fi Switch Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (wifiAllowed) Green.copy(alpha = 0.12f) else Red.copy(alpha = 0.12f),
                            border = BorderStroke(1.4.dp, if (wifiAllowed) Green.copy(alpha = 0.6f) else Red.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val next = !wifiAllowed
                                    wifiAllowed = next
                                    if (!next && !dataAllowed) {
                                        currentMode = AppIsolationMode.TOTAL_BLACKOUT
                                    } else if (currentMode == AppIsolationMode.TOTAL_BLACKOUT) {
                                        currentMode = AppIsolationMode.SMART_SHIELD
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (wifiAllowed) Icons.Default.Wifi else Icons.Default.WifiOff,
                                        contentDescription = null,
                                        tint = if (wifiAllowed) Green else Red,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text("Wi-Fi", color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (wifiAllowed) "Allowed" else "Blocked",
                                            color = if (wifiAllowed) Green else Red,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (wifiAllowed) Green else Red)
                                )
                            }
                        }

                        // Mobile Data Switch Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (dataAllowed) Green.copy(alpha = 0.12f) else Red.copy(alpha = 0.12f),
                            border = BorderStroke(1.4.dp, if (dataAllowed) Green.copy(alpha = 0.6f) else Red.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    val next = !dataAllowed
                                    dataAllowed = next
                                    if (!wifiAllowed && !next) {
                                        currentMode = AppIsolationMode.TOTAL_BLACKOUT
                                    } else if (currentMode == AppIsolationMode.TOTAL_BLACKOUT) {
                                        currentMode = AppIsolationMode.SMART_SHIELD
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (dataAllowed) Icons.Default.SignalCellularAlt else Icons.Default.SignalCellularOff,
                                        contentDescription = null,
                                        tint = if (dataAllowed) Green else Red,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text("Mobile", color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = if (dataAllowed) "Allowed" else "Blocked",
                                            color = if (dataAllowed) Green else Red,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (dataAllowed) Green else Red)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Daily Data Quota Card
            var todayUsedBytes by remember(app.uid) { mutableStateOf(0L) }
            LaunchedEffect(app.uid) {
                val used = withContext(Dispatchers.IO) {
                    val (todayStart, todayEnd) = DataUsageManager.getTimeRange("today")
                    val s = DataUsageManager.getUidStats(ctx, app.uid, todayStart, todayEnd)
                    s.first + s.second + s.third + s.fourth
                }
                todayUsedBytes = used
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Surf2,
                border = BorderStroke(1.2.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.DataUsage, null, tint = Green, modifier = Modifier.size(18.dp))
                            Text("Daily Data Limit", color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        if (dailyQuota > 0L) {
                            Text(
                                text = "${DataUsageManager.formatBytes(todayUsedBytes)} / ${DataUsageManager.formatBytes(dailyQuota)}",
                                color = if (todayUsedBytes >= dailyQuota) Red else Green,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (dailyQuota > 0L) {
                        Spacer(Modifier.height(8.dp))
                        val progress = (todayUsedBytes.toFloat() / dailyQuota.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (todayUsedBytes >= dailyQuota) Red else Green,
                            trackColor = Surf
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (todayUsedBytes >= dailyQuota) "Limit hit · Blocked until midnight" else "80% warning · Auto-blocks at limit",
                            color = if (todayUsedBytes >= dailyQuota) Red else Dim,
                            fontSize = 10.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    // Preset Chips (2 clean rows so nothing crowds on narrow phones)
                    val presetsRow1 = listOf(
                        0L to "Off",
                        100L * 1024L * 1024L to "100M",
                        250L * 1024L * 1024L to "250M",
                        500L * 1024L * 1024L to "500M"
                    )
                    val presetsRow2 = listOf(
                        1024L * 1024L * 1024L to "1GB",
                        2048L * 1024L * 1024L to "2GB"
                    )
                    val allPresetValues = (presetsRow1 + presetsRow2).map { it.first }.toSet()
                    val isCustomSelected = dailyQuota > 0L && !allPresetValues.contains(dailyQuota)

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presetsRow1.forEach { (bytes, label) ->
                                val selected = (dailyQuota == bytes)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Green.copy(alpha = 0.15f) else Surf,
                                    border = BorderStroke(1.dp, if (selected) Green else CardBorder),
                                    modifier = Modifier.weight(1f).clickable { dailyQuota = bytes }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = if (selected) Green else Dim, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            presetsRow2.forEach { (bytes, label) ->
                                val selected = (dailyQuota == bytes)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) Green.copy(alpha = 0.15f) else Surf,
                                    border = BorderStroke(1.dp, if (selected) Green else CardBorder),
                                    modifier = Modifier.weight(1f).clickable { dailyQuota = bytes }
                                ) {
                                    Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                        Text(label, color = if (selected) Green else Dim, fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                    }
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isCustomSelected) Green.copy(alpha = 0.15f) else Surf,
                                border = BorderStroke(1.dp, if (isCustomSelected) Green else CardBorder),
                                modifier = Modifier.weight(2f).clickable { showCustomQuotaDialog = true }
                            ) {
                                Box(modifier = Modifier.padding(vertical = 7.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isCustomSelected) "Custom (${DataUsageManager.formatBytes(dailyQuota)})" else "Custom…",
                                        color = if (isCustomSelected) Green else Dim,
                                        fontSize = 11.sp,
                                        fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    if (showCustomQuotaDialog) {
                        var quotaInput by remember { mutableStateOf(if (dailyQuota > 0L) (dailyQuota / (1024L * 1024L)).toString() else "") }
                        var unitGb by remember { mutableStateOf(false) }
                        var inputErr by remember { mutableStateOf(false) }
                        val tcQuota = LocalThemeColors.current
                        Dialog(
                            onDismissRequest = { showCustomQuotaDialog = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 24.dp)
                                    .widthIn(max = 240.dp)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Surf)
                                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                                    .padding(14.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(ncIconTintBg(Green, tcQuota.isDark))
                                            .border(1.dp, Green.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DataUsage,
                                            contentDescription = null,
                                            tint = Green,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Spacer(Modifier.height(8.dp))

                                    Text(
                                        text = "Custom Daily Limit",
                                        color = OnBg,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = quotaInput,
                                        onValueChange = { quotaInput = it; inputErr = false },
                                        placeholder = { Text(if (unitGb) "Limit in GB" else "Limit in MB", color = Dim, fontSize = 11.5.sp) },
                                        singleLine = true,
                                        textStyle = TextStyle(color = OnBg, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                                        shape = RoundedCornerShape(10.dp),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        isError = inputErr,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Green,
                                            unfocusedBorderColor = CardBorder,
                                            focusedContainerColor = Surf2,
                                            unfocusedContainerColor = Surf2,
                                            focusedTextColor = OnBg,
                                            unfocusedTextColor = OnBg
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Spacer(Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(false to "MB", true to "GB").forEach { (isGbOption, label) ->
                                            val sel = unitGb == isGbOption
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) ncIconTintBg(Green, tcQuota.isDark) else Surf2)
                                                    .border(1.dp, if (sel) Green.copy(alpha = 0.55f) else CardBorder, RoundedCornerShape(8.dp))
                                                    .clickable { unitGb = isGbOption },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    color = if (sel) Green else Dim,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }

                                    if (inputErr) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Enter a valid limit (1 MB – 100 GB)",
                                            color = Red,
                                            fontSize = 10.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    Spacer(Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Button(
                                            onClick = { showCustomQuotaDialog = false },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Surf2,
                                                contentColor = Dim
                                            ),
                                            border = BorderStroke(1.dp, CardBorder),
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1f).height(32.dp)
                                        ) {
                                            Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                val parsed = PrefsManager.parseCustomQuotaBytes(quotaInput, unitGb)
                                                if (parsed != null) {
                                                    dailyQuota = parsed
                                                    showCustomQuotaDialog = false
                                                } else {
                                                    inputErr = true
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Green,
                                                contentColor = OnGreen
                                            ),
                                            shape = RoundedCornerShape(9.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                            modifier = Modifier.weight(1.15f).height(32.dp)
                                        ) {
                                            Text("Set Limit", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Action Buttons: Cancel and Apply
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                    border = BorderStroke(1.dp, CardBorder),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text("Cancel", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }

                Button(
                    onClick = {
                        onApply(currentMode, dailyQuota, !wifiAllowed, !dataAllowed, strictBackground)
                    },
                    modifier = Modifier
                        .weight(1.35f)
                        .height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = OnGreen, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Apply", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun PolicyModeCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) accentColor.copy(alpha = 0.12f) else Surf2,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.2.dp,
            if (isSelected) accentColor else CardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) accentColor.copy(alpha = 0.18f) else Surf2),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else Dim,
                    modifier = Modifier.size(21.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = if (isSelected) accentColor else OnBg,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = if (isSelected) accentColor.copy(alpha = 0.85f) else Dim,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = accentColor,
                    unselectedColor = Dim.copy(alpha = 0.5f)
                )
            )
        }
    }
}

/* ─── NetGuard icon button ─── */
@Composable
fun NetBtn(blocked: Boolean, onClick: () -> Unit, isWifi: Boolean) {
    val strikeColor = Red
    val activeColor = Green
    Box(modifier = Modifier.size(52.dp).clickable { onClick() }, contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(11.dp),
            color = if (blocked) strikeColor.copy(alpha = 0.18f) else activeColor.copy(alpha = 0.12f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isWifi) Icons.Default.Wifi else Icons.Default.SignalCellularAlt,
                    null,
                    tint = if (blocked) strikeColor else activeColor,
                    modifier = Modifier.size(20.dp)
                )
                if (blocked) {
                    androidx.compose.foundation.Canvas(modifier = Modifier.size(38.dp)) {
                        drawLine(
                            color = strikeColor,
                            start = Offset(size.width * 0.22f, size.height * 0.22f),
                            end   = Offset(size.width * 0.78f, size.height * 0.78f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}

/* ─── Lock Screen (#2 Frosted Bottom Sheet + Trace-Draw Fingerprint) ─── */
@Composable
private fun TraceFingerprintBadge(
    tint: Color,
    bgTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val timeSec = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                timeSec.floatValue = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }
    val ridges = remember {
        val paths = listOf(
            Path().apply {
                moveTo(12f, 10f)
                cubicTo(10.9f, 10f, 10f, 10.9f, 10f, 12f)
                cubicTo(10f, 13.02f, 9.9f, 14.51f, 9.74f, 16f)
            },
            Path().apply {
                moveTo(14f, 13.12f)
                cubicTo(14f, 15.5f, 14f, 19.5f, 13f, 22f)
            },
            Path().apply {
                moveTo(17.29f, 21.02f)
                cubicTo(17.41f, 20.42f, 17.72f, 18.72f, 17.79f, 18f)
            },
            Path().apply {
                arcTo(Rect(2f, 2f, 22f, 22f), 180f, 143.13f, forceMoveTo = true)
            },
            Path().apply {
                moveTo(21.8f, 16f)
                cubicTo(22f, 14f, 21.931f, 10.646f, 21.8f, 10f)
            },
            Path().apply {
                moveTo(5f, 19.5f)
                cubicTo(5.5f, 18f, 6f, 15f, 6f, 12f)
                cubicTo(6f, 11.3f, 6.12f, 10.6f, 6.34f, 10f)
            },
            Path().apply {
                moveTo(8.65f, 22f)
                cubicTo(8.86f, 21.34f, 9.1f, 20.68f, 9.22f, 20f)
            },
            Path().apply {
                arcTo(Rect(6f, 6f, 18f, 18f), 240f, 120f, forceMoveTo = true)
                lineTo(18f, 14f)
            }
        )
        paths.map { p ->
            val m = PathMeasure().apply { setPath(p, false) }
            Triple(p, m, m.length)
        }
    }
    val segmentPath = remember { Path() }

    Box(
        modifier = modifier
            .size(68.dp)
            .clip(CircleShape)
            .background(bgTint)
            .border(1.dp, tint.copy(alpha = 0.24f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.size(36.dp)) {
            val scaleFactor = size.minDimension / 24f
            val period = 2.2f
            val tBase = timeSec.floatValue
            val strokeBase = Stroke(width = 1.95f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            withTransform({
                scale(scaleFactor, scaleFactor, pivot = Offset.Zero)
            }) {
                ridges.forEachIndexed { idx, (fullPath, measure, len) ->
                    if (len <= 0f) return@forEachIndexed
                    val stagger = (idx % 3) * 0.12f
                    val phase = ((tBase - stagger) % period + period) % period / period
                    val startFrac: Float
                    val endFrac: Float
                    val alpha: Float
                    when {
                        phase < 0.45f -> {
                            val u = phase / 0.45f
                            startFrac = 0f
                            endFrac = u * u * (3f - 2f * u)
                            alpha = 0.4f + 0.6f * endFrac
                        }
                        phase < 0.72f -> {
                            startFrac = 0f
                            endFrac = 1f
                            alpha = 1f
                        }
                        else -> {
                            val u = (phase - 0.72f) / 0.28f
                            startFrac = u * u * (3f - 2f * u)
                            endFrac = 1f
                            alpha = 1f - 0.6f * startFrac
                        }
                    }
                    drawPath(
                        path = fullPath,
                        color = tint.copy(alpha = 0.20f),
                        style = strokeBase
                    )
                    segmentPath.reset()
                    if (endFrac > startFrac && measure.getSegment(len * startFrac, len * endFrac, segmentPath, true)) {
                        drawPath(
                            path = segmentPath,
                            color = tint.copy(alpha = alpha),
                            style = strokeBase
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LockScreen(onUnlockTap: () -> Unit) {
    val isDark = BG.luminance() < 0.5f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BG)
            .clickable(onClick = onUnlockTap)
    ) {
        // Privacy-safe abstract backdrop placeholder cards
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(120.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Dim.copy(alpha = 0.14f))
            )
            repeat(4) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Surf.copy(alpha = 0.45f))
                        .border(1.dp, CardBorder.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                )
            }
        }

        // Frosted dimmed scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDark) Color.Black.copy(alpha = 0.36f) else Color.White.copy(alpha = 0.52f))
        )

        // Bottom floating sheet (#2 Frosted Bottom Sheet)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            shape = RoundedCornerShape(24.dp),
            color = Surf,
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(32.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Dim.copy(alpha = 0.28f))
                )

                Spacer(Modifier.height(16.dp))

                TraceFingerprintBadge(
                    tint = Green,
                    bgTint = Green.copy(alpha = 0.14f),
                    onClick = onUnlockTap
                )

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Unlock NetCordon",
                    color = OnBg,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Firewall & rules are locked",
                    color = Dim,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(18.dp))

                Button(
                    onClick = onUnlockTap,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        text = "Unlock with Biometrics",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = OnGreen
                    )
                }
            }
        }
    }
}

/* ─── Bottom Navigation Bar ─── */
@Composable
fun NetCordonBottomBar(selectedTab: String, onSelectTab: (String) -> Unit) {
    Column(modifier = Modifier.background(TBg).navigationBarsPadding()) {
        HorizontalDivider(color = CardBorder)
        NavigationBar(
            containerColor = Color.Transparent,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0),
            modifier = Modifier.height(66.dp)
        ) {
            listOf(
                Triple("home", "Firewall", Icons.Default.Shield),
                Triple("schedules", "Schedules", Icons.Default.Schedule),
                Triple("analytics", "Analytics", Icons.Default.Analytics),
                Triple("settings", "Settings", Icons.Default.Settings)
            ).forEach { (key, label, icon) ->
                val isSelected = selectedTab == key
                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onSelectTab(key) },
                    icon = {
                        Icon(
                            icon,
                            contentDescription = label,
                            tint = if (isSelected) Green else Dim,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    label = {
                        Text(
                            label,
                            color = if (isSelected) Green else Dim,
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = Green.copy(alpha = 0.18f),
                        selectedIconColor = Green,
                        selectedTextColor = Green,
                        unselectedIconColor = Dim,
                        unselectedTextColor = Dim
                    )
                )
            }
        }
    }
}

/* ═══════════════════════════════════════════════════
   SCHEDULES SCREEN (BEDTIME & FOCUS AUTOMATION)
═══════════════════════════════════════════════════ */
@Composable
fun SchedulesScreen(apps: List<AppInfo>) {
    val ctx = LocalContext.current
    var schedules by remember { mutableStateOf(PrefsManager.getSchedules(ctx)) }
    var selectedScheduleForApps by remember { mutableStateOf<FirewallSchedule?>(null) }
    var showAddCustomDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(if (AppThemeMeta.hasArt) Color.Transparent else BG)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(Modifier.height(8.dp)) }

        // Hero Info Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Green.copy(alpha = 0.05f),
                border = BorderStroke(1.dp, Green.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Green.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Schedule, null, tint = Green, modifier = Modifier.size(24.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Firewall Timers", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Auto-isolate apps on a schedule",
                            color = Dim,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // Add button & section header only when timers exist (no triple CTA on empty state)
        if (schedules.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Surf,
                    border = BorderStroke(1.5.dp, Green.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showAddCustomDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Green.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Add, null, tint = Green, modifier = Modifier.size(18.dp))
                        }
                        Text("Add Schedule", color = Green, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ChevronRight, null, tint = Green.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                    }
                }
            }

            item {
                val enabledCount = schedules.count { it.isEnabled }
                Row(
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "MY SCHEDULES",
                        color = Dim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = (if (enabledCount > 0) Green else Dim).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, (if (enabledCount > 0) Green else Dim).copy(alpha = 0.3f))
                    ) {
                        Text(
                            "$enabledCount active",
                            color = if (enabledCount > 0) Green else Dim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (schedules.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Surf,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Green.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Schedule, null, tint = Green, modifier = Modifier.size(26.dp))
                        }
                        Text("No Timers Yet", color = OnBg, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Create a timer to auto-block apps.",
                            color = Dim,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { showAddCustomDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Green),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, null, tint = OnGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Create Schedule", color = OnGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            items(schedules, key = { it.id }) { schedule ->
                ScheduleCard(
                    schedule = schedule,
                    onToggle = { isEnabled ->
                        val updated = schedule.copy(isEnabled = isEnabled)
                        val nextList = schedules.map { if (it.id == schedule.id) updated else it }
                        schedules = nextList
                        PrefsManager.saveSchedules(ctx, nextList)
                        if (isEnabled) {
                            ScheduleReceiver.schedule(ctx, updated)
                        } else {
                            ScheduleReceiver.cancel(ctx, schedule.id)
                        }
                    },
                    onSelectApps = {
                        selectedScheduleForApps = schedule
                    },
                    onDelete = {
                        ScheduleReceiver.cancel(ctx, schedule.id)
                        val nextList = schedules.filter { it.id != schedule.id }
                        schedules = nextList
                        PrefsManager.saveSchedules(ctx, nextList)
                    }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    // Modal to configure apps for this schedule (interactive selection)
    val curSched = selectedScheduleForApps
    if (curSched != null) {
        ScheduleAppSelectorDialog(
            allApps = apps,
            initialSelected = curSched.targetPackages,
            scheduleTitle = curSched.title,
            mode = curSched.mode,
            onDismiss = { selectedScheduleForApps = null },
            onConfirm = { updatedPkgs ->
                val updated = curSched.copy(targetPackages = updatedPkgs)
                val nextList = schedules.map { if (it.id == curSched.id) updated else it }
                schedules = nextList
                PrefsManager.saveSchedules(ctx, nextList)
                if (updated.isEnabled) {
                    ScheduleReceiver.schedule(ctx, updated)
                }
                selectedScheduleForApps = null
            }
        )
    }

    // Modal to create a new custom schedule with modern time picker
    if (showAddCustomDialog) {
        AddCustomScheduleDialog(
            allApps = apps,
            onDismiss = { showAddCustomDialog = false },
            onSave = { newSched ->
                val nextList = schedules + newSched
                schedules = nextList
                PrefsManager.saveSchedules(ctx, nextList)
                ScheduleReceiver.schedule(ctx, newSched)
                showAddCustomDialog = false
            }
        )
    }
}

@Composable
fun ScheduleCard(
    schedule: FirewallSchedule,
    onToggle: (Boolean) -> Unit,
    onSelectApps: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    fun format12Hour(hour24: Int, min: Int): String {
        val h = hour24 % 12
        val displayH = if (h == 0) 12 else h
        val amPm = if (hour24 < 12) "AM" else "PM"
        return String.format(java.util.Locale.US, "%02d:%02d %s", displayH, min, amPm)
    }
    val startStr = format12Hour(schedule.startHour, schedule.startMinute)
    val endStr = format12Hour(schedule.endHour, schedule.endMinute)
    val daysLabel = if (schedule.daysOfWeek.size == 7) "Every Day" else if (schedule.daysOfWeek.size == 5 && !schedule.daysOfWeek.contains(1) && !schedule.daysOfWeek.contains(7)) "Mon - Fri" else "${schedule.daysOfWeek.size} Days"
    val modeColor = when (schedule.mode) {
        AppIsolationMode.ALLOWED -> Green
        AppIsolationMode.SMART_SHIELD -> Yellow
        AppIsolationMode.TOTAL_BLACKOUT -> Red
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Surf,
        border = BorderStroke(1.2.dp, if (schedule.isEnabled) modeColor.copy(alpha = 0.5f) else CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Left accent bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        if (schedule.isEnabled) modeColor else Dim.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                    )
            )

            Column(modifier = Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 14.dp)) {
                // Top row: title + delete + switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val isLiveActive = schedule.isCurrentlyActive()
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = schedule.title,
                                color = OnBg,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (isLiveActive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Green.copy(alpha = 0.15f))
                                        .border(0.8.dp, Green.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("● LIVE", color = Green, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        // Time range in monospace for readability
                        Text(
                            text = "$startStr – $endStr",
                            color = if (schedule.isEnabled) modeColor else Dim,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (onDelete != null) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Delete, null, tint = Dim.copy(alpha = 0.5f), modifier = Modifier.size(17.dp))
                            }
                        }

                        NetCordonSwitch(checked = schedule.isEnabled, onCheckedChange = onToggle)
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Div)
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: mode + days pills
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = modeColor.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, modeColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(modeColor))
                                Text(
                                    text = when (schedule.mode) {
                                        AppIsolationMode.ALLOWED -> "Allow"
                                        AppIsolationMode.SMART_SHIELD -> "Smart Shield"
                                        AppIsolationMode.TOTAL_BLACKOUT -> "Blackout"
                                    },
                                    color = modeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        // Days badge
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Surf2,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(
                                text = daysLabel,
                                color = Dim,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Right: apps configured
                    val appCount = schedule.targetPackages.size
                    TextButton(
                        onClick = onSelectApps,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        val label = when (appCount) {
                            0 -> "⚠️ 0 Apps ›"
                            1 -> "1 App ›"
                            else -> "$appCount Apps ›"
                        }
                        Text(
                            text = label,
                            color = if (appCount == 0) Yellow else Green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleAppSelectorDialog(
    allApps: List<AppInfo>,
    initialSelected: Set<String>,
    scheduleTitle: String,
    mode: AppIsolationMode,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var selectedPkgs by remember { mutableStateOf(initialSelected.toMutableSet()) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(searchQuery, allApps) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter {
            it.appName.contains(searchQuery, ignoreCase = true) ||
            it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    val isBlackout = mode == AppIsolationMode.TOTAL_BLACKOUT
    val modeColor = if (isBlackout) Red else Yellow
    val tcSel = LocalThemeColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 268.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Surf)
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(ncIconTintBg(modeColor, tcSel.isDark))
                            .border(1.dp, modeColor.copy(alpha = 0.35f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isBlackout) Icons.Default.Block else Icons.Default.Shield,
                            null,
                            tint = modeColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Apps",
                            color = OnBg,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "${selectedPkgs.size} of ${allApps.size} selected",
                            color = modeColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Dim, modifier = Modifier.size(16.dp))
                    }
                }

                // Compact search input
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Surf2,
                    border = BorderStroke(1.dp, if (searchQuery.isNotEmpty()) Green.copy(alpha = 0.5f) else CardBorder),
                    modifier = Modifier.fillMaxWidth().height(36.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = if (searchQuery.isNotEmpty()) Green else Dim,
                            modifier = Modifier.size(15.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps...",
                                    color = Dim,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = OnBg,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(Green),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Close, null, tint = Dim, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }

                // Quick Selection Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (searchQuery.isNotEmpty()) "${filteredApps.size} matching" else "${allApps.size} apps",
                        color = Dim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = ncIconTintBg(Green, tcSel.isDark),
                            modifier = Modifier.clickable {
                                val next = selectedPkgs.toMutableSet()
                                filteredApps.forEach { next.add(it.packageName) }
                                selectedPkgs = next
                            }
                        ) {
                            Text(
                                text = "All",
                                color = Green,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = ncIconTintBg(Red, tcSel.isDark),
                            modifier = Modifier.clickable {
                                val next = selectedPkgs.toMutableSet()
                                filteredApps.forEach { next.remove(it.packageName) }
                                selectedPkgs = next
                            }
                        ) {
                            Text(
                                text = "Clear",
                                color = Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }

                // Scrollable App List
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 230.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BG)
                        .border(1.dp, Div, RoundedCornerShape(10.dp))
                ) {
                    if (filteredApps.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No matching apps", color = Dim, fontSize = 11.sp)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(filteredApps, key = { it.packageName }) { app ->
                                val isSelected = selectedPkgs.contains(app.packageName)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Green.copy(alpha = 0.11f) else Color.Transparent)
                                        .clickable {
                                            val next = selectedPkgs.toMutableSet()
                                            if (isSelected) next.remove(app.packageName) else next.add(app.packageName)
                                            selectedPkgs = next
                                        }
                                        .padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (app.iconBitmap != null) {
                                        Image(
                                            bitmap = app.iconBitmap,
                                            contentDescription = null,
                                            modifier = Modifier.size(22.dp).clip(CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Surf2),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(app.appName.take(1), color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.appName,
                                            color = OnBg,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = app.packageName,
                                            color = Dim,
                                            fontSize = 8.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            val next = selectedPkgs.toMutableSet()
                                            if (checked) next.add(app.packageName) else next.remove(app.packageName)
                                            selectedPkgs = next
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = Green,
                                            uncheckedColor = CardBorder,
                                            checkmarkColor = OnGreen
                                        ),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) {
                        Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            onConfirm(selectedPkgs)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1.25f).height(32.dp)
                    ) {
                        Text(
                            text = "Done (${selectedPkgs.size})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddCustomScheduleDialog(
    allApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onSave: (FirewallSchedule) -> Unit
) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var startHourStr by remember { mutableStateOf("10") }
    var startMinStr by remember { mutableStateOf("00") }
    var startAmPm by remember { mutableStateOf("PM") }
    var endHourStr by remember { mutableStateOf("07") }
    var endMinStr by remember { mutableStateOf("00") }
    var endAmPm by remember { mutableStateOf("AM") }
    var selectedDays by remember { mutableStateOf(setOf(1, 2, 3, 4, 5, 6, 7)) } // All 7 days by default
    var isolationMode by remember { mutableStateOf(AppIsolationMode.TOTAL_BLACKOUT) }
    var selectedPkgs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAppSelector by remember { mutableStateOf(false) }

    val tcSched = LocalThemeColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 248.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Surf)
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ncIconTintBg(Green, tcSched.isDark))
                        .border(1.dp, Green.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Schedule, null, tint = Green, modifier = Modifier.size(16.dp))
                }

                Spacer(Modifier.height(7.dp))

                Text("New Schedule", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold)

                Spacer(Modifier.height(9.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Schedule Title Input
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("Timer name (e.g. Sleep)", color = Dim, fontSize = 11.sp) },
                        singleLine = true,
                        textStyle = TextStyle(color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        shape = RoundedCornerShape(9.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Green,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = Surf2,
                            unfocusedContainerColor = Surf2,
                            focusedTextColor = OnBg,
                            unfocusedTextColor = OnBg
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Quick Name Suggestion Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val presets = listOf("Game", "Study", "Work", "Night")
                        presets.forEach { suggestion ->
                            val isSelected = title == suggestion
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (isSelected) ncIconTintBg(Green, tcSched.isDark) else Surf2)
                                    .border(1.dp, if (isSelected) Green.copy(alpha = 0.55f) else CardBorder, RoundedCornerShape(7.dp))
                                    .clickable { title = suggestion },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = suggestion,
                                    color = if (isSelected) Green else OnBg,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Text("TIME RANGE", color = Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)

                    // Compact 12-Hour Time Range Card
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BG,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // START TIME ROW
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Green))
                                    Text("START", color = Green, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Surf,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BasicTextField(
                                                value = startHourStr,
                                                onValueChange = { startHourStr = it.filter { c -> c.isDigit() }.take(2) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                                cursorBrush = SolidColor(Green),
                                                modifier = Modifier.width(22.dp)
                                            )
                                            Text(":", color = Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            BasicTextField(
                                                value = startMinStr,
                                                onValueChange = { startMinStr = it.filter { c -> c.isDigit() }.take(2) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                                cursorBrush = SolidColor(Green),
                                                modifier = Modifier.width(22.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Surf,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Row(modifier = Modifier.padding(2.dp)) {
                                            listOf("AM", "PM").forEach { period ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(if (startAmPm == period) Green else Color.Transparent)
                                                        .clickable { startAmPm = period }
                                                        .padding(horizontal = 5.5.dp, vertical = 2.5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(period, color = if (startAmPm == period) OnGreen else Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Div, thickness = 0.8.dp)

                            // END TIME ROW
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Yellow))
                                    Text("END", color = Yellow, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Surf,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BasicTextField(
                                                value = endHourStr,
                                                onValueChange = { endHourStr = it.filter { c -> c.isDigit() }.take(2) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                                                cursorBrush = SolidColor(Yellow),
                                                modifier = Modifier.width(22.dp)
                                            )
                                            Text(":", color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            BasicTextField(
                                                value = endMinStr,
                                                onValueChange = { endMinStr = it.filter { c -> c.isDigit() }.take(2) },
                                                singleLine = true,
                                                textStyle = TextStyle(color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                                                cursorBrush = SolidColor(Yellow),
                                                modifier = Modifier.width(22.dp)
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = Surf,
                                        border = BorderStroke(1.dp, CardBorder)
                                    ) {
                                        val onYellow = ncReadableOn(Yellow)
                                        Row(modifier = Modifier.padding(2.dp)) {
                                            listOf("AM", "PM").forEach { period ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(if (endAmPm == period) Yellow else Color.Transparent)
                                                        .clickable { endAmPm = period }
                                                        .padding(horizontal = 5.5.dp, vertical = 2.5.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(period, color = if (endAmPm == period) onYellow else Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Repeat Days (Compact 24.dp circles)
                    Text("REPEAT DAYS", color = Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val days = listOf(
                            "M" to java.util.Calendar.MONDAY,
                            "T" to java.util.Calendar.TUESDAY,
                            "W" to java.util.Calendar.WEDNESDAY,
                            "T" to java.util.Calendar.THURSDAY,
                            "F" to java.util.Calendar.FRIDAY,
                            "S" to java.util.Calendar.SATURDAY,
                            "S" to java.util.Calendar.SUNDAY
                        )
                        days.forEach { (label, calDay) ->
                            val isSel = selectedDays.contains(calDay)
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) Green else Surf2)
                                    .border(1.dp, if (isSel) Green else CardBorder, CircleShape)
                                    .clickable {
                                        val next = selectedDays.toMutableSet()
                                        if (isSel) {
                                            if (next.size > 1) next.remove(calDay)
                                        } else {
                                            next.add(calDay)
                                        }
                                        selectedDays = next
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) OnGreen else Dim,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Firewall Mode Selection
                    Text("MODE", color = Dim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isolationMode == AppIsolationMode.TOTAL_BLACKOUT) ncIconTintBg(Red, tcSched.isDark) else Surf2)
                                .border(1.dp, if (isolationMode == AppIsolationMode.TOTAL_BLACKOUT) Red else CardBorder, RoundedCornerShape(8.dp))
                                .clickable { isolationMode = AppIsolationMode.TOTAL_BLACKOUT },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Block, null, tint = if (isolationMode == AppIsolationMode.TOTAL_BLACKOUT) Red else Dim, modifier = Modifier.size(12.dp))
                                Text("Blackout", color = if (isolationMode == AppIsolationMode.TOTAL_BLACKOUT) Red else OnBg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isolationMode == AppIsolationMode.SMART_SHIELD) ncIconTintBg(Yellow, tcSched.isDark) else Surf2)
                                .border(1.dp, if (isolationMode == AppIsolationMode.SMART_SHIELD) Yellow else CardBorder, RoundedCornerShape(8.dp))
                                .clickable { isolationMode = AppIsolationMode.SMART_SHIELD },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Default.Shield, null, tint = if (isolationMode == AppIsolationMode.SMART_SHIELD) Yellow else Dim, modifier = Modifier.size(12.dp))
                                Text("Shield", color = if (isolationMode == AppIsolationMode.SMART_SHIELD) Yellow else OnBg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }

                    // Target Apps Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Surf2)
                            .border(1.dp, if (selectedPkgs.isNotEmpty()) Green.copy(alpha = 0.45f) else CardBorder, RoundedCornerShape(10.dp))
                            .clickable { showAppSelector = true }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Default.Apps,
                                null,
                                tint = if (selectedPkgs.isNotEmpty()) Green else Dim,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (selectedPkgs.isEmpty()) "Target Apps" else "${selectedPkgs.size} Apps",
                                color = OnBg,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (selectedPkgs.isEmpty()) "Select" else "Edit",
                            color = Green,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(9.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(32.dp)
                    ) {
                        Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            val finalTitle = if (title.isNotBlank()) title.trim() else "Custom Schedule"
                            val sh = (startHourStr.toIntOrNull() ?: 10).coerceIn(1, 12)
                            val sm = (startMinStr.toIntOrNull() ?: 0).coerceIn(0, 59)
                            val eh = (endHourStr.toIntOrNull() ?: 7).coerceIn(1, 12)
                            val em = (endMinStr.toIntOrNull() ?: 0).coerceIn(0, 59)

                            val finalStartHour = when {
                                startAmPm == "AM" && sh == 12 -> 0
                                startAmPm == "AM" -> sh
                                startAmPm == "PM" && sh == 12 -> 12
                                else -> sh + 12
                            }
                            val finalEndHour = when {
                                endAmPm == "AM" && eh == 12 -> 0
                                endAmPm == "AM" -> eh
                                endAmPm == "PM" && eh == 12 -> 12
                                else -> eh + 12
                            }

                            val newSched = FirewallSchedule(
                                id = "sched_" + System.currentTimeMillis(),
                                title = finalTitle,
                                startHour = finalStartHour,
                                startMinute = sm,
                                endHour = finalEndHour,
                                endMinute = em,
                                daysOfWeek = selectedDays,
                                mode = isolationMode,
                                targetPackages = selectedPkgs,
                                isEnabled = true
                            )
                            onSave(newSched)
                        },
                        shape = RoundedCornerShape(9.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1.15f).height(32.dp)
                    ) {
                        Text("Save", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }

    if (showAppSelector) {
        ScheduleAppSelectorDialog(
            allApps = allApps,
            initialSelected = selectedPkgs,
            scheduleTitle = if (title.isNotBlank()) title.trim() else "Custom Schedule",
            mode = isolationMode,
            onDismiss = { showAppSelector = false },
            onConfirm = { chosen ->
                selectedPkgs = chosen
                showAppSelector = false
            }
        )
    }
}

/* ─── Analytics Screen (Real-Time Data Usage Dashboard) ─── */
@Composable
fun AnalyticsScreen(apps: List<AppInfo>) {
    val ctx = LocalContext.current
    var period by remember { mutableStateOf("today") } // today | week | month
    var stats by remember { mutableStateOf<OverallNetworkStats?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()
    fun refreshStats() {
        isLoading = true
        coroutineScope.launch {
            val result = withContext(Dispatchers.IO) {
                DataUsageManager.getOverallStats(ctx, apps, period)
            }
            stats = result
            isLoading = false
        }
    }

    var usageGranted by remember { mutableStateOf(hasUsageAccess(ctx)) }

    // Re-check and attempt auto-grant on entry
    LaunchedEffect(Unit) {
        if (!usageGranted) {
            withContext(Dispatchers.IO) {
                if (ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()) {
                    ShizukuManager.executeCommand("cmd appops set ${ctx.packageName} GET_USAGE_STATS allow")
                    ShizukuManager.executeCommand("pm grant ${ctx.packageName} android.permission.PACKAGE_USAGE_STATS")
                }
            }
            usageGranted = hasUsageAccess(ctx)
            if (usageGranted) refreshStats()
        }
    }

    LaunchedEffect(period, apps) {
        refreshStats()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (AppThemeMeta.hasArt) Color.Transparent else BG)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { Spacer(Modifier.height(8.dp)) }

            // Usage Access Banner (if missing, provides 1-tap grant or Shizuku auto-grant)
            if (!usageGranted) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = Yellow.copy(alpha = 0.08f),
                        border = BorderStroke(1.2.dp, Yellow.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(Yellow.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Security, null, tint = Yellow, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Usage Access Required", color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text("Grant Usage Access for live stats.", color = Dim, fontSize = 11.5.sp)
                            }
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        withContext(Dispatchers.IO) {
                                            if (ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()) {
                                                ShizukuManager.executeCommand("cmd appops set ${ctx.packageName} GET_USAGE_STATS allow")
                                                ShizukuManager.executeCommand("pm grant ${ctx.packageName} android.permission.PACKAGE_USAGE_STATS")
                                            }
                                        }
                                        usageGranted = hasUsageAccess(ctx)
                                        if (!usageGranted) {
                                            try {
                                                ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                            } catch (e: Exception) {
                                                e.printStackTrace()
                                            }
                                        } else {
                                            refreshStats()
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Yellow),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                val onYellow = if (LocalThemeColors.current.isDark) Color(0xFF261800) else Color.White
                                Text("Grant", color = onYellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Time Period Selector Chips — pill style with dot indicator
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("today" to "Today", "week" to "Last 7 Days", "month" to "Last 30 Days").forEach { (key, label) ->
                        val selected = period == key
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) Green.copy(alpha = 0.12f) else Surf,
                            border = BorderStroke(1.dp, if (selected) Green.copy(alpha = 0.5f) else CardBorder),
                            modifier = Modifier.clickable { period = key }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (selected) Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Green))
                                Text(
                                    text = label,
                                    color = if (selected) Green else Dim,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Leak Radar Card
            item {
                val blockedAttemptsMap = remember(period, stats) { PrefsManager.getTodayBlockedAttempts(ctx) }
                val totalAttempts = remember(period, stats) { PrefsManager.getTodayTotalBlockedAttempts(ctx) }
                val isLeakAlertsOn = remember(stats) { PrefsManager.isLeakAlertsEnabled(ctx) }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Red.copy(alpha = 0.05f),
                    border = BorderStroke(1.2.dp, Red.copy(alpha = if (LocalThemeColors.current.isDark) 0.35f else 0.25f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Red.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Security, null, tint = Red, modifier = Modifier.size(18.dp))
                                }
                                Column {
                                    Text(if (period == "today") "Leak Radar" else "Leak Radar · Today", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Background activity monitor", color = Dim, fontSize = 11.sp)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isLeakAlertsOn) Green.copy(alpha = 0.15f) else Red.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = if (isLeakAlertsOn) "● Active" else "Paused",
                                    color = if (isLeakAlertsOn) Green else Red,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Blocked Pings card — red tinted
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Red.copy(alpha = if (LocalThemeColors.current.isDark) 0.12f else 0.07f),
                                border = BorderStroke(1.dp, Red.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Default.Block, null, tint = Red, modifier = Modifier.size(13.dp))
                                        Text("Blocked Pings", color = Dim, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "$totalAttempts",
                                        color = OnBg,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text("prevented leaks", color = Dim, fontSize = 10.sp)
                                }
                            }

                            // Active Leakers card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = Surf,
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Icon(Icons.Default.Shield, null, tint = Green, modifier = Modifier.size(13.dp))
                                        Text("Active Leakers", color = Dim, fontSize = 11.sp)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${blockedAttemptsMap.size}",
                                        color = OnBg,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text("apps caught leaking", color = Dim, fontSize = 10.sp)
                                }
                            }
                        }

                        // Top offender chips if any
                        if (blockedAttemptsMap.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = Div)
                            Spacer(Modifier.height(8.dp))
                            Text("TOP ATTEMPTS TODAY", color = Dim, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                            Spacer(Modifier.height(6.dp))
                            blockedAttemptsMap.entries.sortedByDescending { it.value }.take(3).forEach { (pkg, attempts) ->
                                val appInfo = apps.firstOrNull { it.packageName == pkg }
                                val appName = appInfo?.appName ?: pkg.substringAfterLast('.')
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(Red))
                                        Text(appName, color = OnBg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Red.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, Red.copy(alpha = 0.25f))
                                    ) {
                                        Text(
                                            "$attempts blocked",
                                            color = Red,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Top Hero Metric Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Estimated Saved Card
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Green.copy(alpha = if (LocalThemeColors.current.isDark) 0.10f else 0.07f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, Green.copy(alpha = if (LocalThemeColors.current.isDark) 0.35f else 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier.size(28.dp).clip(CircleShape).background(Green.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.Shield, null, tint = Green, modifier = Modifier.size(15.dp)) }
                                Text("Est. Data Saved", color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = DataUsageManager.formatBytes(stats?.totalSavedBytes ?: 0L),
                                color = OnBg,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(text = "background freeze", color = Dim, fontSize = 10.sp)
                        }
                    }

                    // Shielded Apps Card (avoids duplicating Blocked Pings from Leak Radar)
                    val shieldedCount = remember(apps) { apps.count { it.isShielded } }
                    Surface(
                        modifier = Modifier.weight(1f),
                        color = Yellow.copy(alpha = if (LocalThemeColors.current.isDark) 0.10f else 0.07f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, Yellow.copy(alpha = if (LocalThemeColors.current.isDark) 0.35f else 0.25f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier.size(28.dp).clip(CircleShape).background(Yellow.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Default.Lock, null, tint = Yellow, modifier = Modifier.size(15.dp)) }
                                Text("Shielded Apps", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "$shieldedCount",
                                color = OnBg,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(text = "of ${apps.size} monitored", color = Dim, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Total Monitored Card & Visual Ratio Bar
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Surf,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Total Network Traffic", color = Dim, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    DataUsageManager.formatBytes(stats?.totalBytes ?: 0L),
                                    color = OnBg,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier.size(36.dp).clip(CircleShape).background(Blue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) { Icon(Icons.Default.DataUsage, null, tint = Blue, modifier = Modifier.size(20.dp)) }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Ratio Bar
                        val totalB = stats?.totalBytes ?: 1L
                        val safeTotal = if (totalB <= 0L) 1L else totalB
                        val wifiFrac = ((stats?.totalWifi ?: 0L).toFloat() / safeTotal).coerceIn(0f, 1f)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(Surf2)
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(if (wifiFrac > 0f) wifiFrac else 0.001f)
                                        .fillMaxHeight()
                                        .background(Blue)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(if ((1f - wifiFrac) > 0f) (1f - wifiFrac) else 0.001f)
                                        .fillMaxHeight()
                                        .background(Yellow)
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Blue))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "WiFi: ${DataUsageManager.formatBytes(stats?.totalWifi ?: 0L)}",
                                    color = OnBg,
                                    fontSize = 12.sp
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Yellow))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Mobile: ${DataUsageManager.formatBytes(stats?.totalMobile ?: 0L)}",
                                    color = OnBg,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // Header for App Breakdown
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "App Data Breakdown",
                        color = OnBg,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = { refreshStats() }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Refresh, null, tint = Dim, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // App list items
            val appUsageList = stats?.appStats ?: emptyList()
            if (isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Green, modifier = Modifier.size(28.dp))
                    }
                }
            } else if (appUsageList.isEmpty()) {
                item {
                    Text(
                        "No usage records found for selected period.",
                        color = Dim,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(appUsageList, key = { it.packageName }) { item ->
                    val maxUsage = stats?.appStats?.firstOrNull()?.totalBytes ?: 1L
                    val safeMax = if (maxUsage <= 0L) 1L else maxUsage
                    val progress = (item.totalBytes.toFloat() / safeMax).coerceIn(0f, 1f)
                    val appInfo = apps.firstOrNull { it.packageName == item.packageName }

                    Surface(
                        color = Surf,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Surf2),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (appInfo?.iconBitmap != null) {
                                        Image(
                                            bitmap = appInfo.iconBitmap,
                                            contentDescription = item.appName,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = item.appName.take(1).uppercase(),
                                            color = Green,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.appName,
                                            color = OnBg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (item.isWifiBlocked || item.isDataBlocked) {
                                            Surface(
                                                color = Red.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(4.dp),
                                                border = BorderStroke(1.dp, Red.copy(alpha = 0.25f))
                                            ) {
                                                Text(
                                                    text = "BLOCKED",
                                                    color = Red,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Default.Wifi, null, tint = Blue, modifier = Modifier.size(10.dp))
                                            Text(DataUsageManager.formatBytes(item.totalWifi), color = Dim, fontSize = 10.sp)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Icon(Icons.Default.SignalCellularAlt, null, tint = Dim.copy(alpha = 0.7f), modifier = Modifier.size(10.dp))
                                            Text(DataUsageManager.formatBytes(item.totalMobile), color = Dim, fontSize = 10.sp)
                                        }
                                    }
                                }

                                Text(
                                    text = DataUsageManager.formatBytes(item.totalBytes),
                                    color = if (item.totalBytes > 0) OnBg else Dim,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (item.isWifiBlocked || item.isDataBlocked) Red else Blue,
                                trackColor = Surf2,
                            )
                        }
                }
            } // end items
            } // end else

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/* ─── Logs Screen ─── */
@Composable
fun LogsScreen(logs: List<String>) {
    var activeFilter by remember { mutableStateOf("ALL") }
    val parsedLogs = remember(logs.toList()) { logs.map { parseLogEntry(it) } }
    val filteredLogs = remember(parsedLogs, activeFilter) {
        if (activeFilter == "ALL") parsedLogs else parsedLogs.filter { it.level == activeFilter }
    }

    Column(modifier = Modifier.fillMaxSize().background(if (AppThemeMeta.hasArt) Color.Transparent else BG)) {
        // Interactive level filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (AppThemeMeta.hasArt) TBg else Surf)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                Triple("ALL", OnBg, "All"),
                Triple("I", Green, "Info"),
                Triple("W", Yellow, "Warn"),
                Triple("E", Red, "Error"),
                Triple("D", Blue, "Debug")
            ).forEach { (code, color, label) ->
                val selected = activeFilter == code
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) color.copy(alpha = 0.14f) else Surf2,
                    border = BorderStroke(1.dp, if (selected) color.copy(alpha = 0.55f) else CardBorder),
                    modifier = Modifier.clickable { activeFilter = code }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(if (selected) color else color.copy(alpha = 0.5f)))
                        Text(
                            label,
                            color = if (selected) color else Dim,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = CardBorder)
        if (filteredLogs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Terminal, null, tint = Dim.copy(alpha = 0.4f), modifier = Modifier.size(36.dp))
                    Text(if (logs.isEmpty()) "No log entries yet" else "No matching entries", color = Dim, fontSize = 13.sp)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredLogs) { entry ->
                    val logColor = when (entry.level) {
                        "W" -> Yellow
                        "E" -> Red
                        "D" -> Blue
                        "I" -> Green
                        else -> Dim
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Surf,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = logColor.copy(alpha = 0.14f),
                                border = BorderStroke(0.8.dp, logColor.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    entry.level,
                                    color = logColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    entry.message,
                                    color = OnBg,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                if (entry.timestamp.isNotEmpty()) {
                                    Text(
                                        entry.timestamp,
                                        color = Dim,
                                        fontSize = 10.5.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ─── Settings Screen (Minimal CleanBar Style) ─── */
private const val NC_GITHUB_REPO_URL = "https://github.com/sachinmandawi/NetCordon"
private const val NC_GITHUB_ISSUES_URL = "https://github.com/sachinmandawi/NetCordon/issues"
private const val NC_CLEANBAR_REPO_URL = "https://github.com/sachinmandawi/CleanBar"
private const val NC_NOTISPOOL_REPO_URL = "https://github.com/sachinmandawi/Notispool"

@Composable
fun SettingsScreen(
    onOpenThemesGallery: () -> Unit = {},
    onOpenLogs: (String) -> Unit = {},
    logs: List<String> = emptyList(),
    logsCount: Int = 0,
    onClearLogs: () -> Unit = {},
    settingsPage: String = "home",
    onOpenCategory: (String) -> Unit = {},
    settingsListState: LazyListState? = null,
    bootStart: Boolean,
    blockNotifs: Boolean,
    screenOffShield: Boolean,
    appLockEnabled: Boolean,
    serviceOn: Boolean,
    chain3Enabled: Boolean? = null,
    onRepairChain3: () -> Unit = {},
    newAppAlertsEnabled: Boolean = false,
    onNewAppAlertsChange: (Boolean) -> Unit = {},
    updateNotifsEnabled: Boolean = true,
    onUpdateNotifsChange: (Boolean) -> Unit = {},
    shizukuOk: Boolean,
    usageOk: Boolean,
    notifOk: Boolean,
    batteryOk: Boolean,
    exactAlarmOk: Boolean = true,
    overlayOk: Boolean = true,
    onBoot: (Boolean) -> Unit,
    onBlockNotifs: (Boolean) -> Unit,
    onScreenOffShield: (Boolean) -> Unit,
    onAppLockChange: (Boolean) -> Unit,
    leakAlertsEnabled: Boolean,
    onLeakAlertsChange: (Boolean) -> Unit,
    onGrantUsage: () -> Unit,
    onGrantNotif: () -> Unit,
    onGrantBattery: () -> Unit,
    onGrantShizuku: () -> Unit,
    onGrantExactAlarm: () -> Unit = {},
    onGrantOverlay: () -> Unit = {},
    onRestoreDefaults: () -> Unit = {},
    onProfileRestored: () -> Unit = {},
    onShowToast: (String) -> Unit = {}
) {
    val ctx = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val tc = LocalThemeColors.current
    val p = AppThemePalette

    var floatingOn by remember { mutableStateOf(PrefsManager.isFloatingSpeedometerEnabled(ctx)) }
    var speedCompact by remember { mutableStateOf(PrefsManager.isSpeedometerCompact(ctx)) }
    var speedAutoHide by remember { mutableStateOf(PrefsManager.isSpeedometerAutoHideLandscape(ctx)) }
    var overlayGranted by remember { mutableStateOf(hasOverlayPerm(ctx)) }
    var exactAlarmGranted by remember { mutableStateOf(hasExactAlarmPerm(ctx)) }
    var autoBackupTs by remember { mutableStateOf(PrefsManager.getAutoBackupTimestamp(ctx)) }

    var showKeepAliveDialog by remember { mutableStateOf(false) }
    var showShizukuTestDialog by remember { mutableStateOf(false) }
    var shizukuTestMessage by remember { mutableStateOf("") }
    var shizukuTestSuccess by remember { mutableStateOf(false) }
    var isTestingShizuku by remember { mutableStateOf(false) }

    var showRestoreDefaultsDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }
    var showBugReportDialog by remember { mutableStateOf(false) }
    var bugTitle by remember { mutableStateOf("") }
    var bugDescription by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }

    var isCheckingUpdate by remember { mutableStateOf(false) }
    var updateDialogState by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Hidden) }
    var updateDownloadJob by remember { mutableStateOf<Job?>(null) }

    val settingsUpdateColors = UpdateDialogColors(
        isDark = tc.isDark,
        background = tc.bg,
        surface = tc.surf,
        surfaceVariant = tc.surf2,
        border = tc.cardBorder,
        text = tc.onBg,
        muted = tc.dim,
        accent = tc.green,
        onAccent = tc.onGreen,
        success = p.mint,
        onSuccess = ncReadableOn(p.mint),
        error = tc.red
    )
    val currentAppVersion = remember { BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V") }

    val settingsLifecycle = LocalLifecycleOwner.current
    DisposableEffect(settingsLifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                floatingOn = PrefsManager.isFloatingSpeedometerEnabled(ctx)
                speedCompact = PrefsManager.isSpeedometerCompact(ctx)
                speedAutoHide = PrefsManager.isSpeedometerAutoHideLandscape(ctx)
                overlayGranted = hasOverlayPerm(ctx)
                exactAlarmGranted = hasExactAlarmPerm(ctx)
                autoBackupTs = PrefsManager.getAutoBackupTimestamp(ctx)
            }
        }
        settingsLifecycle.lifecycle.addObserver(observer)
        onDispose { settingsLifecycle.lifecycle.removeObserver(observer) }
    }

    val liveOverlayOk = overlayOk || overlayGranted
    val liveExactAlarmOk = exactAlarmOk || exactAlarmGranted
    val grantedPermCount = listOf(shizukuOk, usageOk, notifOk, batteryOk, liveExactAlarmOk, liveOverlayOk).count { it }
    val allPermsGranted = grantedPermCount == 6

    val runUpdateCheck: () -> Unit = {
        if (!isCheckingUpdate && updateDialogState !is UpdateDialogState.Downloading) {
            isCheckingUpdate = true
            coroutineScope.launch {
                val res = AppUpdateManager.checkForUpdate(ctx)
                isCheckingUpdate = false
                when {
                    res.isUpdateAvailable -> updateDialogState = UpdateDialogState.Available(
                        UpdateCardInfo(
                            latestVersion = res.latestVersion,
                            downloadUrl = res.downloadUrl,
                            releaseNotes = res.releaseNotes,
                            htmlUrl = res.htmlUrl
                        )
                    )
                    res.noReleasePublished -> onShowToast("No GitHub release published yet (v$currentAppVersion)")
                    res.errorMessage != null -> onShowToast("Update check failed: ${res.errorMessage}")
                    else -> onShowToast("NetCordon is up to date")
                }
            }
        }
    }

    fun startSettingsUpdateDownload(card: UpdateCardInfo) {
        if (!card.downloadUrl.endsWith(".apk", ignoreCase = true)) {
            ncOpenUrl(ctx, card.htmlUrl.ifBlank { "https://github.com/sachinmandawi/NetCordon/releases" }, onShowToast)
            updateDialogState = UpdateDialogState.Hidden
            return
        }
        updateDownloadJob?.cancel()
        updateDialogState = UpdateDialogState.Downloading(card)
        updateDownloadJob = coroutineScope.launch {
            val res = AppUpdateManager.downloadApkWithProgress(ctx, card.downloadUrl) { done, total ->
                updateDialogState = UpdateDialogState.Downloading(card, done, total)
            }
            res.onSuccess { file ->
                updateDialogState = UpdateDialogState.Ready(card, file)
            }.onFailure { err ->
                if (err !is CancellationException) {
                    updateDialogState = UpdateDialogState.Failed(
                        card,
                        err.localizedMessage ?: "Download failed"
                    )
                }
            }
        }
    }

    val shareAppAction: () -> Unit = {
        try {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "NetCordon")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "NetCordon — Free, open-source, rootless Android Firewall powered by Shizuku.\n\n$NC_GITHUB_REPO_URL"
                )
            }
            ctx.startActivity(Intent.createChooser(shareIntent, "Share NetCordon"))
        } catch (_: Exception) {
            onShowToast("Unable to share")
        }
    }

    // ── Shared Dialogs (rendered outside LazyColumn) ──
    when (val st = updateDialogState) {
        is UpdateDialogState.Available -> UpdateAvailableDialog(
            currentVersion = currentAppVersion,
            update = st.update,
            appName = "NetCordon",
            colors = settingsUpdateColors,
            onDismiss = { updateDialogState = UpdateDialogState.Hidden },
            onDownload = { startSettingsUpdateDownload(st.update) }
        )
        is UpdateDialogState.Downloading,
        is UpdateDialogState.Ready,
        is UpdateDialogState.Failed -> UpdateDownloadDialog(
            currentVersion = currentAppVersion,
            state = st,
            appName = "NetCordon",
            colors = settingsUpdateColors,
            onCancel = {
                updateDownloadJob?.cancel()
                updateDialogState = UpdateDialogState.Hidden
            },
            onInstall = { apk ->
                val err = AppUpdateManager.installApk(ctx, apk)
                if (err != null) {
                    val card = (st as? UpdateDialogState.Ready)?.update ?: return@UpdateDownloadDialog
                    updateDialogState = UpdateDialogState.Failed(card, err)
                }
            },
            onRetry = {
                val card = (st as? UpdateDialogState.Failed)?.update ?: return@UpdateDownloadDialog
                startSettingsUpdateDownload(card)
            },
            onOpenBrowser = { url ->
                updateDialogState = UpdateDialogState.Hidden
                ncOpenUrl(ctx, url, onShowToast)
            },
            onDismiss = { updateDialogState = UpdateDialogState.Hidden }
        )
        UpdateDialogState.Hidden -> Unit
    }

    if (showRestoreDefaultsDialog) {
        Dialog(
            onDismissRequest = { showRestoreDefaultsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surf)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ncIconTintBg(p.coral, tc.isDark))
                            .border(1.dp, p.coral.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Restore,
                            contentDescription = null,
                            tint = p.coral,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = "Restore All Defaults?",
                        color = OnBg,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = "Resets firewall rules, schedules, quotas, speedometer, alerts, themes, and logs back to defaults.",
                        color = Dim,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Button(
                            onClick = { showRestoreDefaultsDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                showRestoreDefaultsDialog = false
                                onRestoreDefaults()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.coral,
                                contentColor = ncReadableOn(p.coral)
                            ),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1.15f).height(32.dp)
                        ) {
                            Text("Restore", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showLogsDialog) {
        val reportText = remember(logs.size, logs.firstOrNull(), shizukuOk, usageOk, notifOk, batteryOk, liveExactAlarmOk, liveOverlayOk, serviceOn) {
            ncBuildDiagnosticReport(
                versionName = currentAppVersion,
                shizukuOk = shizukuOk,
                usageOk = usageOk,
                notifOk = notifOk,
                batteryOk = batteryOk,
                exactAlarmOk = liveExactAlarmOk,
                overlayOk = liveOverlayOk,
                serviceOn = serviceOn,
                logs = logs
            )
        }
        Dialog(
            onDismissRequest = { showLogsDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 268.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surf)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ncIconTintBg(Green, tc.isDark)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BugReport,
                                    contentDescription = null,
                                    tint = Green,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Diagnostic Logs",
                                color = OnBg,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(ncIconTintBg(Green, tc.isDark))
                                    .clickable {
                                        showLogsDialog = false
                                        onOpenLogs("set_tools")
                                    }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Full",
                                    color = Green,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = { showLogsDialog = false },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Dim,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BG)
                            .border(1.dp, Div, RoundedCornerShape(10.dp))
                            .padding(9.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = reportText,
                            color = OnBg,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onClearLogs()
                                onShowToast("Event logs cleared")
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = p.coral),
                            border = BorderStroke(1.dp, p.coral.copy(alpha = 0.35f)),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).height(32.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = p.coral, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Clear", fontSize = 11.sp, color = p.coral, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                try {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("NetCordon Diagnostics", reportText))
                                    onShowToast("Diagnostic logs copied")
                                } catch (_: Exception) {
                                    onShowToast("Unable to copy logs")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).height(32.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Copy", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "NetCordon Diagnostic Report")
                                        putExtra(Intent.EXTRA_TEXT, reportText)
                                    }
                                    ctx.startActivity(Intent.createChooser(shareIntent, "Share Diagnostic Logs"))
                                } catch (_: Throwable) {
                                    onShowToast("Could not open share menu")
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = OnBg),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).height(32.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Share", fontSize = 11.sp, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showBugReportDialog) {
        Dialog(
            onDismissRequest = { showBugReportDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 248.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surf)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ncIconTintBg(p.coral, tc.isDark))
                            .border(1.dp, p.coral.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null, tint = p.coral, modifier = Modifier.size(16.dp))
                    }

                    Spacer(Modifier.height(8.dp))

                    Text("Report a Bug", color = OnBg, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                    Spacer(Modifier.height(3.dp))

                    Text(
                        text = "Pre-fills a GitHub issue. No token in app.",
                        color = Dim,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 13.5.sp
                    )

                    Spacer(Modifier.height(9.dp))

                    OutlinedTextField(
                        value = bugTitle,
                        onValueChange = { bugTitle = it },
                        placeholder = { Text("Issue title", color = Dim, fontSize = 11.sp) },
                        singleLine = true,
                        textStyle = TextStyle(color = OnBg, fontSize = 11.5.sp),
                        shape = RoundedCornerShape(9.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Green,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = Surf2,
                            unfocusedContainerColor = Surf2
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(7.dp))

                    OutlinedTextField(
                        value = bugDescription,
                        onValueChange = { bugDescription = it },
                        placeholder = { Text("Steps to reproduce...", color = Dim, fontSize = 11.sp) },
                        minLines = 2,
                        maxLines = 4,
                        textStyle = TextStyle(color = OnBg, fontSize = 11.5.sp),
                        shape = RoundedCornerShape(9.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Green,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = Surf2,
                            unfocusedContainerColor = Surf2
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { includeDeviceInfo = !includeDeviceInfo }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = includeDeviceInfo,
                            onCheckedChange = { includeDeviceInfo = it },
                            colors = CheckboxDefaults.colors(checkedColor = Green, checkmarkColor = OnGreen),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            "Include device & permission info",
                            color = OnBg,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.height(11.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Button(
                            onClick = { showBugReportDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val diagnostics = if (includeDeviceInfo) {
                                    buildString {
                                        appendLine("### Device & App Info")
                                        appendLine("- **App**: NetCordon v$currentAppVersion (vc${BuildConfig.VERSION_CODE})")
                                        appendLine("- **Android**: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                                        appendLine("- **Device**: ${Build.MANUFACTURER} ${Build.MODEL}")
                                        appendLine("- **Shizuku**: ${if (shizukuOk) "Connected" else if (ShizukuManager.isShizukuAvailable()) "Permission missing" else "Not running"}")
                                        appendLine("- **Usage Access**: ${if (usageOk) "Granted" else "Missing"}")
                                        appendLine("- **Notifications**: ${if (notifOk) "Granted" else "Missing"}")
                                        appendLine("- **Battery Unrestricted**: ${if (batteryOk) "Yes" else "No"}")
                                        appendLine("- **Exact Alarms**: ${if (liveExactAlarmOk) "Allowed" else "Missing"}")
                                        appendLine("- **Overlay Permission**: ${if (liveOverlayOk) "Granted" else "Missing"}")
                                        appendLine("- **Firewall Service**: ${if (serviceOn) "Active" else "Paused"}")
                                    }.trim()
                                } else ""
                                val issueUrl = buildGitHubBugReportUrl(
                                    title = bugTitle,
                                    description = bugDescription,
                                    diagnostics = diagnostics
                                )
                                showBugReportDialog = false
                                ncOpenUrl(ctx, issueUrl, onShowToast)
                            },
                            enabled = bugTitle.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Green,
                                contentColor = OnGreen,
                                disabledContainerColor = Surf2,
                                disabledContentColor = Dim
                            ),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1.15f).height(32.dp)
                        ) {
                            Text("GitHub", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showShizukuTestDialog) {
        val isAvail = ShizukuManager.isShizukuAvailable()
        val hasP = ShizukuManager.hasShizukuPermission()
        val badgeColor = if (shizukuTestSuccess) Green else if (isAvail) Yellow else Red
        Dialog(
            onDismissRequest = { showShizukuTestDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 268.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surf)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ncIconTintBg(badgeColor, tc.isDark))
                            .border(1.dp, badgeColor.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (shizukuTestSuccess) Icons.Default.CheckCircle else if (isAvail) Icons.Default.Security else Icons.Default.Warning,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (shizukuTestSuccess) "Shizuku Verified" else if (isAvail) "Permission Required" else "Shizuku Not Running",
                            color = OnBg,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (shizukuTestSuccess)
                                "Network policy engine operational"
                            else if (isAvail)
                                "Shizuku detected; grant permission"
                            else
                                "Start Shizuku via Wireless Debugging",
                            color = Dim,
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 13.5.sp
                        )
                    }

                    if (shizukuTestSuccess) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            DiagnosticMetricCard(
                                icon = Icons.Default.Bolt,
                                label = "Binder IPC",
                                detail = "Active (<1ms)",
                                status = "PASS",
                                statusColor = Green
                            )
                            DiagnosticMetricCard(
                                icon = Icons.Default.Security,
                                label = "ADB Shell",
                                detail = "UID 2000 granted",
                                status = "OK",
                                statusColor = Green
                            )
                            DiagnosticMetricCard(
                                icon = Icons.Default.SignalCellularAlt,
                                label = "Chain-3 Filter",
                                detail = shizukuTestMessage.ifBlank { "Ready" },
                                status = "ACTIVE",
                                statusColor = Green
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(BG)
                                .border(1.dp, Div, RoundedCornerShape(10.dp))
                                .padding(9.dp)
                        ) {
                            Text(
                                text = if (isAvail && !hasP) {
                                    "1. NetCordon needs ADB shell permission.\n2. Tap Authorize below to prompt Shizuku."
                                } else {
                                    "1. Enable Wireless Debugging in Developer Options.\n2. Open Shizuku and start the service.\n3. Return and tap Test Connection."
                                },
                                color = Dim,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (!shizukuTestSuccess) {
                            Button(
                                onClick = { showShizukuTestDialog = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                                border = BorderStroke(1.dp, CardBorder),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(32.dp)
                            ) {
                                Text("Close", fontSize = 11.5.sp, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                showShizukuTestDialog = false
                                if (!shizukuTestSuccess) {
                                    if (isAvail && !hasP) {
                                        onGrantShizuku()
                                    } else {
                                        val launchIntent = ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                        if (launchIntent != null) {
                                            try {
                                                ctx.startActivity(launchIntent)
                                            } catch (_: Exception) {
                                                onShowToast("Unable to open Shizuku")
                                            }
                                        } else {
                                            ncOpenUrl(ctx, "https://shizuku.rikka.app", onShowToast)
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(9.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shizukuTestSuccess) Green else if (isAvail) Yellow else Green,
                                contentColor = if (shizukuTestSuccess) OnGreen else if (isAvail) ncReadableOn(Yellow) else OnGreen
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1.15f).height(32.dp)
                        ) {
                            Text(
                                text = if (shizukuTestSuccess) "Got it" else if (isAvail) "Authorize" else "Open Shizuku",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (showKeepAliveDialog) {
        Dialog(
            onDismissRequest = { showKeepAliveDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 240.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Surf)
                    .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ncIconTintBg(Blue, tc.isDark))
                            .border(1.dp, Blue.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.HealthAndSafety, null, tint = Blue, modifier = Modifier.size(17.dp))
                    }

                    Spacer(Modifier.height(8.dp))

                    Text("Keep NetCordon Alive", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

                    Spacer(Modifier.height(6.dp))

                    Text(
                        text = "1. Recents → Long-press NetCordon → Lock.\n2. App Info → Autostart → ON.\n3. Battery Saver → No restrictions.",
                        color = Dim,
                        fontSize = 10.5.sp,
                        lineHeight = 15.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Button(
                            onClick = { showKeepAliveDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1f).height(32.dp)
                        ) {
                            Text("Close", fontSize = 11.5.sp, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                showKeepAliveDialog = false
                                try {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                                    )
                                } catch (_: Exception) {
                                    onShowToast("Unable to open app info")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.weight(1.15f).height(32.dp)
                        ) {
                            Text("App Info", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    val effectiveListState = settingsListState ?: rememberLazyListState()
    val backdrop = if (AppThemeMeta.hasArt) Color.Transparent else ncInsetBg()

    LazyColumn(
        state = effectiveListState,
        modifier = Modifier
            .fillMaxSize()
            .background(backdrop),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ── Minimal CleanBar-style Settings Home ──
        if (settingsPage == "home") {
            // 1. Permissions summary row with live x/6 green/amber pill
            item {
                val permColor = if (allPermsGranted) p.mint else p.amber
                val permBg = ncIconTintBg(permColor, tc.isDark)
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.Shield,
                        iconBg = permBg,
                        iconTint = permColor,
                        title = "Permissions",
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(permBg)
                                        .padding(horizontal = 8.5.dp, vertical = 3.5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(permColor)
                                    )
                                    Text(
                                        text = "$grantedPermCount/6",
                                        color = permColor,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Dim,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        onClick = { onOpenCategory("set_engine") }
                    )
                }
            }

            // 2. Firewall Protection & Tools
            item {
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.Security,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "Protection",
                        showChevron = true,
                        onClick = { onOpenCategory("set_protection") }
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Tune,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "Tools & Security",
                        showChevron = true,
                        onClick = { onOpenCategory("set_tools") }
                    )
                }
            }

            // 3. Themes & Backup
            item {
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.Palette,
                        iconBg = ncIconTintBg(Green, tc.isDark),
                        iconTint = Green,
                        title = "Themes",
                        showChevron = true,
                        onClick = onOpenThemesGallery
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Backup,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "Backup",
                        showChevron = true,
                        onClick = { onOpenCategory("set_backup") }
                    )
                }
            }

            // 4. Restore All Defaults
            item {
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.Restore,
                        iconBg = ncIconTintBg(p.coral, tc.isDark),
                        iconTint = p.coral,
                        title = "Restore All Defaults",
                        showChevron = true,
                        onClick = { showRestoreDefaultsDialog = true }
                    )
                }
            }

            // 5. Donate (subtle warm BMC yellow tint matching CleanBar)
            item {
                val donateCardBg = ncCardBg()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    DonatePalette.BmcYellow.copy(alpha = if (tc.isDark) 0.11f else 0.16f),
                                    donateCardBg
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            color = DonatePalette.BmcYellow.copy(alpha = if (tc.isDark) 0.24f else 0.38f),
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    NCActionRow(
                        drawableId = R.drawable.ic_buymeacoffee,
                        useRawDrawable = true,
                        iconBg = DonatePalette.BmcYellow,
                        title = "Donate",
                        showChevron = true,
                        onClick = { onOpenCategory("set_donate") }
                    )
                }
            }

            // 6. More apps (CleanBar & Notispool with raw 36.dp icons)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    NCSectionTitle("More apps")
                    NCGroupCard {
                        NCActionRow(
                            drawableId = R.drawable.ic_cleanbar_promo,
                            useRawDrawable = true,
                            rawDrawableSize = 36.dp,
                            iconBg = Color.Transparent,
                            title = "CleanBar",
                            subtitle = "1-tap status bar hider via Shizuku",
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = Dim,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = { ncOpenUrl(ctx, NC_CLEANBAR_REPO_URL, onShowToast) }
                        )
                        NCGroupDivider()
                        NCActionRow(
                            drawableId = R.drawable.ic_notispool_promo,
                            useRawDrawable = true,
                            rawDrawableSize = 36.dp,
                            iconBg = Color.Transparent,
                            title = "Notispool",
                            subtitle = "Notification history & recovery",
                            trailingContent = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    tint = Dim,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            onClick = { ncOpenUrl(ctx, NC_NOTISPOOL_REPO_URL, onShowToast) }
                        )
                    }
                }
            }

            // 7. About (Check for Updates w/ version pill, Share App, GitHub, Report Bug)
            item {
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.SystemUpdate,
                        iconBg = ncIconTintBg(Green, tc.isDark),
                        iconTint = Green,
                        title = "Check for Updates",
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Surf2)
                                        .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.5.dp, vertical = 2.5.dp)
                                ) {
                                    Text(
                                        text = "v$currentAppVersion",
                                        color = Dim,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        color = Green,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = Dim,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        onClick = runUpdateCheck
                    )
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.NotificationsActive,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "Update Notifications",
                        subtitle = "Auto-check every 12h",
                        checked = updateNotifsEnabled,
                        onCheckedChange = onUpdateNotifsChange
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Share,
                        iconBg = ncIconTintBg(p.violet, tc.isDark),
                        iconTint = p.violet,
                        title = "Share App",
                        showChevron = true,
                        onClick = shareAppAction
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Code,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "GitHub",
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Dim,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { ncOpenUrl(ctx, NC_GITHUB_REPO_URL, onShowToast) }
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.BugReport,
                        iconBg = ncIconTintBg(p.amber, tc.isDark),
                        iconTint = p.amber,
                        title = "Report Bug",
                        trailingContent = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = null,
                                tint = Dim,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        onClick = { showBugReportDialog = true }
                    )
                }
            }
        }

        // ── 1. Permissions & Engine Subpage (CleanBar Toggle Style) ──
        if (settingsPage == "engine") {
            item {
                NCGroupCard {
                    val shizukuColor = if (shizukuOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.Terminal,
                        iconBg = ncIconTintBg(shizukuColor, tc.isDark),
                        iconTint = shizukuColor,
                        title = "Shizuku Permission",
                        subtitle = "Required for rootless firewall",
                        checked = shizukuOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = {
                            val activeNow = ShizukuManager.isShizukuAvailable()
                            val grantedNow = ShizukuManager.hasShizukuPermission()
                            if (!activeNow) {
                                val launchIntent = ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                if (launchIntent != null) {
                                    onShowToast("Start Shizuku service. Opening Shizuku...")
                                    try { ctx.startActivity(launchIntent) } catch (_: Exception) { onShowToast("Unable to open Shizuku") }
                                } else {
                                    ncOpenUrl(ctx, "https://shizuku.rikka.app", onShowToast)
                                }
                            } else if (!grantedNow) {
                                onGrantShizuku()
                                onShowToast("Please allow Shizuku permission")
                            } else {
                                val launchIntent = ctx.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                                if (launchIntent != null) {
                                    try { ctx.startActivity(launchIntent) } catch (_: Exception) {}
                                }
                                onShowToast("To revoke, toggle NetCordon off in Shizuku")
                            }
                        }
                    )
                    NCGroupDivider()
                    val usageColor = if (usageOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.DataUsage,
                        iconBg = ncIconTintBg(usageColor, tc.isDark),
                        iconTint = usageColor,
                        title = "Usage Access",
                        subtitle = "Foreground app & data stats",
                        checked = usageOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = { onGrantUsage() }
                    )
                    NCGroupDivider()
                    val notifColor = if (notifOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.Notifications,
                        iconBg = ncIconTintBg(notifColor, tc.isDark),
                        iconTint = notifColor,
                        title = "Notifications",
                        subtitle = "Shield status & leak alerts",
                        checked = notifOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = {
                            if (!notifOk) onGrantNotif()
                            else {
                                try {
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))
                                    )
                                } catch (_: Exception) {
                                    onShowToast("Change notification access in system settings")
                                }
                            }
                        }
                    )
                    NCGroupDivider()
                    val batteryColor = if (batteryOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.Bolt,
                        iconBg = ncIconTintBg(batteryColor, tc.isDark),
                        iconTint = batteryColor,
                        title = "Battery Optimization",
                        subtitle = "Keep firewall alive in background",
                        checked = batteryOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = { onGrantBattery() }
                    )
                    NCGroupDivider()
                    val alarmColor = if (liveExactAlarmOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.Timer,
                        iconBg = ncIconTintBg(alarmColor, tc.isDark),
                        iconTint = alarmColor,
                        title = "Exact Alarms",
                        subtitle = "Run schedules on time",
                        checked = liveExactAlarmOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = { onGrantExactAlarm() }
                    )
                    NCGroupDivider()
                    val ovColor = if (liveOverlayOk) p.mint else p.amber
                    NCSwitchRow(
                        icon = Icons.Default.Layers,
                        iconBg = ncIconTintBg(ovColor, tc.isDark),
                        iconTint = ovColor,
                        title = "Overlay Permission",
                        subtitle = "Live floating speedometer bubble",
                        checked = liveOverlayOk,
                        activeTrackColor = p.mint,
                        onCheckedChange = { onGrantOverlay() }
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    NCSectionTitle("Engine")
                    NCGroupCard {
                        NCActionRow(
                            icon = Icons.Default.Bolt,
                            iconBg = ncIconTintBg(if (shizukuOk) p.mint else p.coral, tc.isDark),
                            iconTint = if (shizukuOk) p.mint else p.coral,
                            title = "Test Shizuku Connection",
                            subtitle = if (shizukuOk) "UID 2000 ADB shell ready" else "Check service & permission",
                            badgeText = if (isTestingShizuku) "..." else if (shizukuOk) "OK" else "Check",
                            badgeTint = if (shizukuOk) p.mint else p.amber,
                            onClick = {
                                if (isTestingShizuku) return@NCActionRow
                                val isAvailable = ShizukuManager.isShizukuAvailable()
                                val hasPerm = ShizukuManager.hasShizukuPermission()
                                if (isAvailable && hasPerm) {
                                    isTestingShizuku = true
                                    coroutineScope.launch {
                                        var shellOk = false
                                        var shellOut = ""
                                        withContext(Dispatchers.IO) {
                                            shellOk = ShizukuManager.executeCommand(
                                                "id -u; cmd connectivity get-chain3-enabled",
                                                callback = { _, out -> shellOut = out }
                                            )
                                        }
                                        isTestingShizuku = false
                                        shizukuTestSuccess = shellOk
                                        shizukuTestMessage = if (shellOk) shellOut else "Failed: $shellOut"
                                        showShizukuTestDialog = true
                                    }
                                } else if (isAvailable) {
                                    shizukuTestSuccess = false
                                    shizukuTestMessage = "Permission missing"
                                    showShizukuTestDialog = true
                                } else {
                                    shizukuTestSuccess = false
                                    shizukuTestMessage = "Shizuku not running"
                                    showShizukuTestDialog = true
                                }
                            }
                        )
                        NCGroupDivider()
                        NCActionRow(
                            icon = Icons.Default.Security,
                            iconBg = ncIconTintBg(
                                when (chain3Enabled) {
                                    true -> p.mint
                                    false -> p.coral
                                    null -> Dim
                                },
                                tc.isDark
                            ),
                            iconTint = when (chain3Enabled) {
                                true -> p.mint
                                false -> p.coral
                                null -> Dim
                            },
                            title = "Chain-3 Firewall Engine",
                            subtitle = when (chain3Enabled) {
                                true -> "Kernel UID deny active"
                                false -> "Tap to re-enable"
                                null -> "Connect Shizuku to check"
                            },
                            badgeText = when (chain3Enabled) {
                                true -> "ON"
                                false -> "Enable"
                                null -> null
                            },
                            badgeTint = if (chain3Enabled == true) p.mint else p.coral,
                            onClick = {
                                if (chain3Enabled == false) onRepairChain3()
                            }
                        )
                        NCGroupDivider()
                        NCSwitchRow(
                            icon = Icons.Default.PowerSettingsNew,
                            iconBg = ncIconTintBg(Blue, tc.isDark),
                            iconTint = Blue,
                            title = "Start on Boot",
                            subtitle = "Auto-start after reboot",
                            checked = bootStart,
                            onCheckedChange = onBoot
                        )
                        NCGroupDivider()
                        NCActionRow(
                            icon = Icons.Default.HealthAndSafety,
                            iconBg = ncIconTintBg(Blue, tc.isDark),
                            iconTint = Blue,
                            title = "Keep-Alive Guide",
                            subtitle = "HyperOS / OEM autostart & lock",
                            showChevron = true,
                            onClick = { showKeepAliveDialog = true }
                        )
                    }
                }
            }
        }

        // ── 2. Protection Subpage ──
        if (settingsPage == "protection") {
            item {
                NCGroupCard {
                    NCSwitchRow(
                        icon = Icons.Default.Warning,
                        iconBg = ncIconTintBg(p.coral, tc.isDark),
                        iconTint = p.coral,
                        title = "Leak Alerts",
                        subtitle = "Warn on background activity",
                        checked = leakAlertsEnabled,
                        onCheckedChange = onLeakAlertsChange
                    )
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.Lock,
                        iconBg = ncIconTintBg(p.amber, tc.isDark),
                        iconTint = p.amber,
                        title = "Screen-Off Shield",
                        subtitle = "Strict lock while screen off",
                        checked = screenOffShield,
                        onCheckedChange = onScreenOffShield
                    )
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.NotificationsOff,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "Mute Notifications",
                        subtitle = "Silence blocked apps",
                        checked = blockNotifs,
                        onCheckedChange = onBlockNotifs
                    )
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.NewReleases,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "New App Shield Alerts",
                        subtitle = "Prompt Allow / Shield / Blackout",
                        checked = newAppAlertsEnabled,
                        onCheckedChange = onNewAppAlertsChange
                    )
                }
            }
        }

        // ── 3. Tools & Security Subpage ──
        if (settingsPage == "tools") {
            item {
                NCGroupCard {
                    NCSwitchRow(
                        icon = Icons.Default.Speed,
                        iconBg = ncIconTintBg(Green, tc.isDark),
                        iconTint = Green,
                        title = "Speedometer Overlay",
                        subtitle = if (floatingOn && !liveOverlayOk) "Overlay permission needed" else "Live speed bubble",
                        checked = floatingOn,
                        onCheckedChange = { v ->
                            floatingOn = v
                            PrefsManager.setFloatingSpeedometerEnabled(ctx, v)
                            if (v) {
                                if (hasOverlayPerm(ctx)) {
                                    overlayGranted = true
                                    FloatingSpeedometerService.start(ctx)
                                } else {
                                    onGrantOverlay()
                                }
                            } else {
                                FloatingSpeedometerService.stop(ctx)
                            }
                        }
                    )
                    if (floatingOn) {
                        NCGroupDivider()
                        NCSwitchRow(
                            icon = Icons.Default.Tune,
                            iconBg = ncIconTintBg(Blue, tc.isDark),
                            iconTint = Blue,
                            title = "Compact Speedometer",
                            subtitle = "Speed only · Hide leak badge",
                            checked = speedCompact,
                            onCheckedChange = { v ->
                                speedCompact = v
                                PrefsManager.setSpeedometerCompact(ctx, v)
                                FloatingSpeedometerService.refresh(ctx)
                            }
                        )
                        NCGroupDivider()
                        NCSwitchRow(
                            icon = Icons.Default.ScreenRotation,
                            iconBg = ncIconTintBg(p.amber, tc.isDark),
                            iconTint = p.amber,
                            title = "Auto-Hide in Landscape",
                            subtitle = "Hide bubble in games & videos",
                            checked = speedAutoHide,
                            onCheckedChange = { v ->
                                speedAutoHide = v
                                PrefsManager.setSpeedometerAutoHideLandscape(ctx, v)
                                FloatingSpeedometerService.refresh(ctx)
                            }
                        )
                    }
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.Fingerprint,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "App Lock",
                        subtitle = "Biometric / PIN · Auto-lock",
                        checked = appLockEnabled,
                        onCheckedChange = onAppLockChange
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Terminal,
                        iconBg = ncIconTintBg(p.amber, tc.isDark),
                        iconTint = p.amber,
                        title = "Firewall Logs",
                        subtitle = if (logsCount == 1) "1 entry · Filter & clear" else "$logsCount entries · Filter & clear",
                        showChevron = true,
                        onClick = { onOpenLogs("set_tools") }
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.BugReport,
                        iconBg = ncIconTintBg(Green, tc.isDark),
                        iconTint = Green,
                        title = "Diagnostic Logs",
                        subtitle = "App status & shareable report",
                        showChevron = true,
                        onClick = { showLogsDialog = true }
                    )
                }
            }
        }

        // ── 4. Backup Subpage (CleanBar Style, Full SAF Flow Intact) ──
        if (settingsPage == "backup") {
            item {
                var showImportConfirmDialog by remember { mutableStateOf(false) }
                var importSummary by remember { mutableStateOf<ProfileImportSummary?>(null) }
                var pendingJsonContent by remember { mutableStateOf("") }
                var backupDialogMessage by remember { mutableStateOf("") }
                var showBackupDialog by remember { mutableStateOf(false) }

                val exportFileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    if (uri != null) {
                        try {
                            val json = PrefsManager.exportProfileToJson(ctx)
                            ctx.contentResolver.openOutputStream(uri)?.use { os ->
                                os.write(json.toByteArray(Charsets.UTF_8))
                            }
                            backupDialogMessage = "Profile exported successfully as a .json file."
                            showBackupDialog = true
                        } catch (e: Exception) {
                            backupDialogMessage = "Export failed: ${e.localizedMessage}"
                            showBackupDialog = true
                        }
                    }
                }

                val importFileLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        try {
                            val inputStream = ctx.contentResolver.openInputStream(uri)
                            val content = inputStream?.bufferedReader()?.use { it.readText() } ?: ""
                            if (content.isNotEmpty()) {
                                val summary = PrefsManager.parseProfileSummary(content)
                                if (summary != null) {
                                    importSummary = summary
                                    pendingJsonContent = content
                                    showImportConfirmDialog = true
                                } else {
                                    backupDialogMessage = "Invalid backup file: JSON format does not match NetCordon profile structure."
                                    showBackupDialog = true
                                }
                            }
                        } catch (e: Exception) {
                            backupDialogMessage = "Failed reading backup file: ${e.localizedMessage}"
                            showBackupDialog = true
                        }
                    }
                }

                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.Upload,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "Export Settings",
                        subtitle = "Save rules & settings to JSON",
                        showChevron = true,
                        onClick = {
                            runCatching {
                                exportFileLauncher.launch("NetCordon_Backup_${System.currentTimeMillis()}.json")
                            }.onFailure { e ->
                                backupDialogMessage = "Unable to open file creator: ${e.localizedMessage}"
                                showBackupDialog = true
                            }
                        }
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Download,
                        iconBg = ncIconTintBg(p.amber, tc.isDark),
                        iconTint = p.amber,
                        title = "Import Settings",
                        subtitle = "Restore rules & settings from JSON",
                        showChevron = true,
                        onClick = {
                            runCatching {
                                importFileLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            }.onFailure { e ->
                                backupDialogMessage = "Unable to open file picker: ${e.localizedMessage}"
                                showBackupDialog = true
                            }
                        }
                    )
                    NCGroupDivider()
                    val autoLabel = remember(autoBackupTs) {
                        if (autoBackupTs > 0L) {
                            val fmt = java.text.SimpleDateFormat("dd MMM, HH:mm", java.util.Locale.getDefault())
                            "Last saved: ${fmt.format(java.util.Date(autoBackupTs))}"
                        } else {
                            "No snapshot yet"
                        }
                    }
                    NCActionRow(
                        icon = Icons.Default.Restore,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "Restore Auto-Backup",
                        subtitle = autoLabel,
                        showChevron = true,
                        onClick = {
                            val snapshot = PrefsManager.getAutoBackupJson(ctx)
                            val summary = if (snapshot != null) PrefsManager.parseProfileSummary(snapshot) else null
                            if (snapshot != null && summary != null) {
                                importSummary = summary
                                pendingJsonContent = snapshot
                                showImportConfirmDialog = true
                            } else {
                                onShowToast("No auto-backup available yet")
                            }
                        }
                    )
                }

                if (showImportConfirmDialog && importSummary != null) {
                    val s = importSummary!!
                    Dialog(
                        onDismissRequest = { showImportConfirmDialog = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .widthIn(max = 240.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Surf)
                                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ncIconTintBg(Green, tc.isDark))
                                        .border(1.dp, Green.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = Green, modifier = Modifier.size(17.dp))
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Restore Profile?", color = OnBg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text("Replaces current firewall rules", color = Dim, fontSize = 10.sp)
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(BG)
                                        .border(1.dp, Div, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(
                                        Triple("Blackout", "${s.blackoutCount}", Red),
                                        Triple("Smart Shield", "${s.smartShieldCount}", Yellow),
                                        Triple("Schedules", "${s.schedulesCount}", Green),
                                        Triple("Quotas", "${s.quotasCount}", Blue)
                                    ).forEach { (label, value, color) ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, color = Dim, fontSize = 10.5.sp)
                                            Text(value, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Button(
                                        onClick = { showImportConfirmDialog = false },
                                        colors = ButtonDefaults.buttonColors(containerColor = Surf2, contentColor = Dim),
                                        border = BorderStroke(1.dp, CardBorder),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1f).height(32.dp)
                                    ) {
                                        Text("Cancel", fontSize = 11.5.sp, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            showImportConfirmDialog = false
                                            val success = PrefsManager.importProfileFromJson(ctx, pendingJsonContent)
                                            if (success) {
                                                ScheduleReceiver.rescheduleAll(ctx)
                                                floatingOn = PrefsManager.isFloatingSpeedometerEnabled(ctx)
                                                if (floatingOn) FloatingSpeedometerService.start(ctx)
                                                else FloatingSpeedometerService.stop(ctx)
                                                onProfileRestored()
                                                backupDialogMessage = "Profile restored successfully. Rules, schedules, and quotas updated."
                                            } else {
                                                backupDialogMessage = "Failed restoring profile. Check JSON validity."
                                            }
                                            showBackupDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = OnGreen),
                                        shape = RoundedCornerShape(9.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.weight(1.15f).height(32.dp)
                                    ) {
                                        Text("Restore", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                if (showBackupDialog) {
                    val isSuccess = backupDialogMessage.contains("successfully", ignoreCase = true)
                    val tint = if (isSuccess) p.mint else p.coral
                    Dialog(
                        onDismissRequest = { showBackupDialog = false },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 24.dp)
                                .widthIn(max = 240.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Surf)
                                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                                .padding(14.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ncIconTintBg(tint, tc.isDark))
                                        .border(1.dp, tint.copy(alpha = 0.45f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    text = if (isSuccess) "Backup Updated" else "Notice",
                                    color = OnBg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = backupDialogMessage,
                                    color = Dim,
                                    fontSize = 10.5.sp,
                                    lineHeight = 14.sp,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(12.dp))

                                Button(
                                    onClick = { showBackupDialog = false },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isSuccess) Green else Surf2,
                                        contentColor = if (isSuccess) OnGreen else OnBg
                                    ),
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.fillMaxWidth().height(32.dp)
                                ) {
                                    Text(if (isSuccess) "Got it" else "Dismiss", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── 5. About Subpage fallback (same compact CleanBar card) ──
        if (settingsPage == "about") {
            item {
                NCGroupCard {
                    NCActionRow(
                        icon = Icons.Default.SystemUpdate,
                        iconBg = ncIconTintBg(Green, tc.isDark),
                        iconTint = Green,
                        title = "Check for Updates",
                        trailingContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Surf2)
                                        .border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 7.5.dp, vertical = 2.5.dp)
                                ) {
                                    Text(
                                        text = "v$currentAppVersion",
                                        color = Dim,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                if (isCheckingUpdate) {
                                    CircularProgressIndicator(
                                        color = Green,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(Icons.Default.ChevronRight, null, tint = Dim, modifier = Modifier.size(18.dp))
                                }
                            }
                        },
                        onClick = runUpdateCheck
                    )
                    NCGroupDivider()
                    NCSwitchRow(
                        icon = Icons.Default.NotificationsActive,
                        iconBg = ncIconTintBg(Blue, tc.isDark),
                        iconTint = Blue,
                        title = "Update Notifications",
                        subtitle = "Auto-check every 12h",
                        checked = updateNotifsEnabled,
                        onCheckedChange = onUpdateNotifsChange
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Share,
                        iconBg = ncIconTintBg(p.violet, tc.isDark),
                        iconTint = p.violet,
                        title = "Share App",
                        showChevron = true,
                        onClick = shareAppAction
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.Code,
                        iconBg = ncIconTintBg(p.mint, tc.isDark),
                        iconTint = p.mint,
                        title = "GitHub",
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Dim, modifier = Modifier.size(16.dp))
                        },
                        onClick = { ncOpenUrl(ctx, NC_GITHUB_REPO_URL, onShowToast) }
                    )
                    NCGroupDivider()
                    NCActionRow(
                        icon = Icons.Default.BugReport,
                        iconBg = ncIconTintBg(p.amber, tc.isDark),
                        iconTint = p.amber,
                        title = "Report Bug",
                        trailingContent = {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Dim, modifier = Modifier.size(16.dp))
                        },
                        onClick = { showBugReportDialog = true }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(20.dp)) }
    }
}

/* ─── CleanBar-style UI Primitives for NetCordon Settings ─── */
@Composable
private fun ncCardBg(): Color {
    val tc = LocalThemeColors.current
    return if (AppThemeMeta.hasArt) tc.surf.copy(alpha = 0.90f) else tc.surf
}

@Composable
private fun ncInsetBg(): Color {
    val tc = LocalThemeColors.current
    return if (tc.isDark) {
        lerp(tc.bg, Color.Black, 0.28f)
    } else {
        lerp(tc.bg, tc.cardBorder, 0.42f)
    }
}

private fun ncIconTintBg(color: Color, isDark: Boolean): Color =
    color.copy(alpha = if (isDark) 0.16f else 0.13f)

private fun ncReadableOn(color: Color): Color =
    if (color.luminance() > 0.45f) Color(0xFF191919) else Color.White

@Composable
private fun NCSectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        color = Dim,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
private fun NCGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(ncCardBg()),
        content = content
    )
}

@Composable
private fun NCGroupDivider(
    startPadding: androidx.compose.ui.unit.Dp = 62.dp,
    endPadding: androidx.compose.ui.unit.Dp = 14.dp
) {
    HorizontalDivider(
        color = AppThemePalette.lineSoft,
        thickness = 0.8.dp,
        modifier = Modifier.padding(start = startPadding, end = endPadding)
    )
}

@Composable
private fun NCSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    activeTrackColor: Color = AppThemePalette.accent,
    onCheckedChange: (Boolean) -> Unit
) {
    val tc = LocalThemeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = OnBg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Dim,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (activeTrackColor == tc.green) tc.onGreen else ncReadableOn(activeTrackColor),
                checkedTrackColor = activeTrackColor,
                uncheckedThumbColor = tc.dim,
                uncheckedTrackColor = tc.surf2,
                uncheckedBorderColor = tc.cardBorder
            )
        )
    }
}

@Composable
private fun NCActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    drawableId: Int? = null,
    iconBg: Color,
    iconTint: Color = Color.Unspecified,
    useRawDrawable: Boolean = false,
    rawDrawableSize: androidx.compose.ui.unit.Dp = 20.dp,
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    badgeTint: Color = Green,
    showChevron: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val tc = LocalThemeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                if (drawableId != null) {
                    if (useRawDrawable) {
                        Image(
                            painter = painterResource(id = drawableId),
                            contentDescription = null,
                            modifier = Modifier.size(rawDrawableSize)
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = drawableId),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else if (icon != null) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = OnBg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = Dim,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!badgeText.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(ncIconTintBg(badgeTint, tc.isDark))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = badgeTint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            if (trailingContent != null) {
                trailingContent()
            } else if (showChevron) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Dim, modifier = Modifier.size(18.dp))
            }
        }
    }
}

private fun ncOpenUrl(ctx: Context, url: String, onShowToast: (String) -> Unit) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        onShowToast("Cannot open link")
    }
}

private fun ncBuildDiagnosticReport(
    versionName: String,
    shizukuOk: Boolean,
    usageOk: Boolean,
    notifOk: Boolean,
    batteryOk: Boolean,
    exactAlarmOk: Boolean,
    overlayOk: Boolean,
    serviceOn: Boolean,
    logs: List<String>
): String = buildString {
    appendLine("NetCordon v$versionName (vc${BuildConfig.VERSION_CODE})")
    appendLine("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}")
    appendLine("Firewall: ${if (serviceOn) "Active" else "Paused"}")
    appendLine("Shizuku: ${if (shizukuOk) "OK" else if (ShizukuManager.isShizukuAvailable()) "No Perm" else "Stopped"}")
    appendLine("Usage: ${if (usageOk) "OK" else "Missing"} · Notif: ${if (notifOk) "OK" else "Missing"} · Battery: ${if (batteryOk) "OK" else "Missing"}")
    appendLine("Exact Alarms: ${if (exactAlarmOk) "OK" else "Missing"} · Overlay: ${if (overlayOk) "OK" else "Missing"}")
    appendLine("────────────────────────────────")
    if (logs.isEmpty()) {
        appendLine("No log entries yet.")
    } else {
        logs.take(120).forEach { appendLine(it) }
    }
}.trimEnd()

@Composable
private fun DiagnosticMetricCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    detail: String,
    status: String,
    statusColor: Color
) {
    Surface(
        color = Surf2,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(statusColor.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = statusColor, modifier = Modifier.size(13.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = OnBg, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                Text(detail, color = Dim, fontSize = 9.5.sp, lineHeight = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColor.copy(alpha = 0.15f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = status,
                    color = statusColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
