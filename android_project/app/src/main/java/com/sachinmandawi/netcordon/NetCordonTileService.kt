package com.sachinmandawi.netcordon

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class NetCordonTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTileUi()
    }

    override fun onClick() {
        super.onClick()
        val currentlyOn = PrefsManager.isServiceEnabled(this)
        val newState = !currentlyOn
        PrefsManager.setServiceEnabled(this, newState)

        if (newState) {
            val shielded = PrefsManager.getShieldedPackages(this).toList()
            val uidMap = PrefsManager.getPackageUidMap(this)
            val pkgs = ArrayList<String>()
            val uids = ArrayList<Int>()
            for (pkg in shielded) {
                val uid = uidMap[pkg] ?: continue
                pkgs.add(pkg)
                uids.add(uid)
            }
            val intent = Intent(this, AppShieldService::class.java).apply {
                action = AppShieldService.ACTION_START
                putStringArrayListExtra(AppShieldService.EXTRA_PACKAGES, pkgs)
                putIntegerArrayListExtra(AppShieldService.EXTRA_UIDS, uids)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(intent)
                else startService(intent)
            } catch (_: Exception) {
            }
            PersistentLogManager.append(this, "I", "QS Tile: Firewall resumed")
        } else {
            val intent = Intent(this, AppShieldService::class.java).apply {
                action = AppShieldService.ACTION_STOP
            }
            try {
                startService(intent)
            } catch (_: Exception) {
            }
            PersistentLogManager.append(this, "W", "QS Tile: Firewall paused")
        }

        refreshTileUi()
    }

    private fun refreshTileUi() {
        val tile = qsTile ?: return
        val enabled = PrefsManager.isServiceEnabled(this)
        val shizukuReady = ShizukuManager.isShizukuAvailable() && ShizukuManager.hasShizukuPermission()
        tile.label = "NetCordon"
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                !shizukuReady -> "No Shizuku"
                enabled -> "Active"
                else -> "Paused"
            }
        }
        tile.updateTile()
    }

    companion object {
        fun requestTileRefresh(context: Context) {
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, NetCordonTileService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }
}
