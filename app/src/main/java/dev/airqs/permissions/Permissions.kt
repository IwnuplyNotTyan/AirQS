package dev.airqs.permissions

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

object Permissions {
    private const val SCAN = "android.permission.BLUETOOTH_SCAN"
    private const val CONNECT = "android.permission.BLUETOOTH_CONNECT"
    private const val LOCATION = "android.permission.ACCESS_FINE_LOCATION"
    fun requiredRuntimePermissions(sdkInt: Int) = if (sdkInt >= 31) listOf(SCAN, CONNECT) else listOf(LOCATION)
    fun missingRuntimePermissions(context: Context) = requiredRuntimePermissions(Build.VERSION.SDK_INT).filter { context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
    fun hasScanPermission(context: Context) = context.checkSelfPermission(if (Build.VERSION.SDK_INT >= 31) SCAN else LOCATION) == PackageManager.PERMISSION_GRANTED
    fun hasConnectPermission(context: Context) = Build.VERSION.SDK_INT < 31 || context.checkSelfPermission(CONNECT) == PackageManager.PERMISSION_GRANTED
}
