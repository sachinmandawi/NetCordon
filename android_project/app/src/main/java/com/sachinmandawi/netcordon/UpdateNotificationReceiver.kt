package com.sachinmandawi.netcordon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

class UpdateNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appCtx = context.applicationContext

        when (action) {
            UpdateNotifier.ACTION_LATER -> {
                UpdateNotifier.cancelNotification(appCtx)
            }

            UpdateNotifier.ACTION_CANCEL -> {
                UpdateNotifier.cancelActiveDownload(appCtx)
            }

            UpdateNotifier.ACTION_CHECK -> {
                val pendingResult = goAsync()
                scope.launch {
                    try {
                        withTimeoutOrNull(GO_ASYNC_TIMEOUT_MS) {
                            UpdateNotifier.checkAndNotify(appCtx, notifyIfAvailable = true)
                        }
                    } catch (_: Exception) {
                    } finally {
                        runCatching { pendingResult.finish() }
                    }
                }
            }

            UpdateNotifier.ACTION_DOWNLOAD -> {
                val versionTag = intent.getStringExtra(UpdateNotifier.EXTRA_VERSION_TAG).orEmpty()
                val downloadUrl = intent.getStringExtra(UpdateNotifier.EXTRA_DOWNLOAD_URL).orEmpty()
                if (!AppUpdateManager.isValidApkDownloadUrl(downloadUrl)) {
                    UpdateNotifier.showErrorNotification(appCtx)
                    return
                }

                val pendingResult = goAsync()
                val finished = AtomicBoolean(false)
                fun finishPending() {
                    if (finished.compareAndSet(false, true)) {
                        runCatching { pendingResult.finish() }
                    }
                }

                val token = UpdateNotifier.nextDownloadToken()
                val guardJob = scope.launch {
                    delay(GO_ASYNC_TIMEOUT_MS)
                    finishPending()
                }
                val job = scope.launch(start = CoroutineStart.LAZY) {
                    try {
                        UpdateNotifier.downloadFromNotification(appCtx, versionTag, downloadUrl, token)
                    } catch (_: CancellationException) {
                        UpdateNotifier.cancelNotificationIfTokenMatches(appCtx, token)
                    } catch (_: Exception) {
                        UpdateNotifier.showErrorNotificationIfTokenMatches(appCtx, token)
                    } finally {
                        guardJob.cancel()
                        UpdateNotifier.clearActiveDownloadJob(token)
                        finishPending()
                    }
                }
                UpdateNotifier.registerActiveDownloadJob(token, job)
                job.start()
            }
        }
    }

    companion object {
        private const val GO_ASYNC_TIMEOUT_MS = 8_500L
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
