package com.chargescope.app.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chargescope.app.MainActivity
import com.chargescope.app.R
import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargingState

/**
 * Manages the low-priority charging status notification without using a foreground service.
 */
class ChargingNotificationManager(context: Context) {
    private val appContext = context.applicationContext
    private val notificationManager = NotificationManagerCompat.from(appContext)

    fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            appContext.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = appContext.getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        val sysManager =
            appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        sysManager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showOrUpdateChargingNotification(snapshot: BatterySnapshot, enabled: Boolean) {
        if (!enabled || !snapshot.isPluggedIn || !hasNotificationPermission()) {
            dismiss()
            return
        }

        val percentText = snapshot.levelPercent?.let { "$it%" } ?: "—"
        val title = when (snapshot.chargingState) {
            ChargingState.FULL -> "Battery full · $percentText"
            else -> "Charging · $percentText"
        }
        val contentText = when (snapshot.chargingState) {
            ChargingState.FULL -> "Connected via ${snapshot.chargerSource.label}. Tap to view ChargeScope."
            ChargingState.NOT_CHARGING -> "Connected (${snapshot.chargerSource.label}), not actively charging."
            else -> "Charging via ${snapshot.chargerSource.label}. Tap to monitor live stats."
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            REQUEST_CODE_OPEN_APP,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_charging)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            notificationManager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify.
        }
    }

    fun dismiss() {
        notificationManager.cancel(NOTIFICATION_ID)
    }

    companion object {
        const val CHANNEL_ID = "charging_status"
        const val NOTIFICATION_ID = 1001
        private const val REQUEST_CODE_OPEN_APP = 2001
    }
}
