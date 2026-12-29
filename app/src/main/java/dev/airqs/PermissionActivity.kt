package dev.airqs

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import dev.airqs.permissions.Permissions

class PermissionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState) }
    override fun onResume() { super.onResume(); handle() }
    private fun handle() {
        val missing = Permissions.missingRuntimePermissions(this)
        if (missing.isEmpty()) { startForegroundService(Intent(this, ScanService::class.java)); finish(); return }
        val prefs = getSharedPreferences("airqs", MODE_PRIVATE)
        if (prefs.getBoolean("permission_requested", false) && missing.none(::shouldShowRequestPermissionRationale)) { openSettings(); return }
        prefs.edit().putBoolean("permission_requested", true).apply()
        requestPermissions(missing.toTypedArray(), 1)
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val missing = Permissions.missingRuntimePermissions(this)
        if (missing.isNotEmpty() && missing.none(::shouldShowRequestPermissionRationale)) openSettings() else if (missing.isNotEmpty()) finish()
    }
    private fun openSettings() { runCatching { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) }; finish() }
}
