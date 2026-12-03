package io.github.muzafferus.alwayshear

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes

enum class Permission(@StringRes val title: Int, @StringRes val desc: Int) {
    LISTENER(R.string.perm_listener, R.string.perm_listener_desc),
    DND(R.string.perm_dnd, R.string.perm_dnd_desc),
    PHONE(R.string.perm_phone, R.string.perm_phone_desc),
    NOTIFICATIONS(R.string.perm_notifications, R.string.perm_notifications_desc),
    BATTERY(R.string.perm_battery, R.string.perm_battery_desc);

    fun granted(c: Context): Boolean = when (this) {
        LISTENER -> Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")
            ?.contains(c.packageName) == true
        DND -> c.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted
        PHONE -> has(c, Manifest.permission.READ_PHONE_STATE) && has(c, Manifest.permission.READ_CALL_LOG)
        NOTIFICATIONS -> Build.VERSION.SDK_INT < 33 || has(c, Manifest.permission.POST_NOTIFICATIONS)
        BATTERY -> c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)
    }

    /** Runtime permissions that go through the system dialog; null means a settings screen. */
    fun runtime(): Array<String>? = when (this) {
        PHONE -> arrayOf(Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG)
        NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else null
        else -> null
    }

    @SuppressLint("BatteryLife")
    fun openSettings(c: Context) {
        val intent = when (this) {
            LISTENER -> if (Build.VERSION.SDK_INT >= 30) {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(c, WatchService::class.java).flattenToString()
                )
            } else {
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            }
            DND -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            BATTERY -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${c.packageName}"))
            else -> appInfo(c)
        }
        try {
            c.startActivity(intent)
        } catch (_: Exception) {
            if (this == LISTENER) c.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            else c.startActivity(appInfo(c))
        }
    }

    companion object {
        fun appInfo(c: Context) =
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))

        private fun has(c: Context, p: String) =
            c.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED
    }
}
