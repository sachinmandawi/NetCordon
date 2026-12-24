package com.sachinmandawi.netcordon

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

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
                        UpdateNotifier.checkAndNotify(appCtx, notifyIfAvailable = true)
                    } catch (_: Exception) {
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            UpdateNotifier.ACTION_DOWNLOAD -> {
                val versionTag = intent.getStringExtra(UpdateNotifier.EXTRA_VERSION_TAG).orEmpty()
                val downloadUrl = intent.getStringExtra(UpdateNotifier.EXTRA_DOWNLOAD_URL).orEmpty()
                if (downloadUrl.isBlank()) {
                    UpdateNotifier.showErrorNotification(appCtx)
                    return
                }

                UpdateNotifier.cancelActiveDownload(appCtx)
                val pendingResult = goAsync()
                var currentJob: kotlinx.coroutines.Job? = null
                val job = scope.launch {
                    try {
                        UpdateNotifier.downloadFromNotification(appCtx, versionTag, downloadUrl)
                    } catch (_: CancellationException) {
                        UpdateNotifier.cancelNotification(appCtx)
                    } catch (_: Exception) {
                        UpdateNotifier.showErrorNotification(appCtx)
                    } finally {
                        currentJob?.let { UpdateNotifier.clearActiveDownloadJob(it) }
                        pendingResult.finish()
                    }
                }
                currentJob = job
                UpdateNotifier.setActiveDownloadJob(job)
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
