package com.chargescope.app

import android.app.Application
import com.chargescope.app.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ChargeScopeApplication : Application() {
    lateinit var appContainer: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
        appContainer.notificationManager.createNotificationChannel()

        // Startup reconciliation recovers an active charging session and notification after
        // process death or device reboot without needing RECEIVE_BOOT_COMPLETED or a service.
        appScope.launch {
            val snapshot = appContainer.batteryRepository.readSnapshotNow()
            val prefs = appContainer.preferencesRepository.getCurrentPreferences()
            appContainer.historyRepository.reconcileOnStartup(snapshot)
            if (snapshot.isPluggedIn) {
                appContainer.notificationManager.showOrUpdateChargingNotification(
                    snapshot = snapshot,
                    enabled = prefs.notificationsEnabled
                )
            } else {
                appContainer.notificationManager.dismiss()
            }
        }
    }
}
