package com.user.nothingisland

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (!Prefs.bool(c, "service_on", false) || (!Settings.canDrawOverlays(c) && !a11yEnabled(c))) return
        val s = Intent(c, IslandService::class.java)
            .putExtra("app_updated", i.action == Intent.ACTION_MY_PACKAGE_REPLACED)
        runCatching { ContextCompat.startForegroundService(c, s) }
    }
}
