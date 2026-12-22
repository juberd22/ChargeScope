package com.chargescope.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.chargescope.app.ChargeScopeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Handles system power connection and disconnection broadcasts.
 *
 * Does not launch activities from the background, does not start a foreground service, and
 * does not request runtime permissions.
 */
class ChargingStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_POWER_CONNECTED && action != Intent.ACTION_POWER_DISCONNECTED) {
            return
        }

        val app = context.applicationContext as? ChargeScopeApplication ?: return
        val container = app.appContainer
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val snapshot = container.batteryRepository.readSnapshotNow()
                val prefs = container.preferencesRepository.getCurrentPreferences()

                when (action) {
                    Intent.ACTION_POWER_CONNECTED -> {
                        container.historyRepository.onPowerConnected(snapshot)
                        container.notificationManager.showOrUpdateChargingNotification(
                            snapshot = snapshot,
                            enabled = prefs.notificationsEnabled
                        )
                    }
                    Intent.ACTION_POWER_DISCONNECTED -> {
                        container.historyRepository.onPowerDisconnected(snapshot)
                        container.notificationManager.dismiss()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
