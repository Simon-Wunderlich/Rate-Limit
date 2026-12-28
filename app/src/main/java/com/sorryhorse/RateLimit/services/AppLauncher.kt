package com.sorryhorse.RateLimit.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

class AppLauncher(private val context: Context) {
    fun checkPermissions(): Boolean {
        return Settings.canDrawOverlays(context)
    }

    fun requestPermission(): Boolean {
        if (checkPermissions())
            return true
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
        return checkPermissions()
    }

    fun launchApp() {
        if (!requestPermission())
            return
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return

        context.startActivity(intent)
    }
}
