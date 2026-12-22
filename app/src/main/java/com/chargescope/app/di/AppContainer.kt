package com.chargescope.app.di

import android.content.Context
import com.chargescope.app.data.battery.BatteryReader
import com.chargescope.app.data.battery.BatteryRepository
import com.chargescope.app.data.database.ChargeScopeDatabase
import com.chargescope.app.data.database.ChargingHistoryRepository
import com.chargescope.app.data.preferences.PreferencesRepository
import com.chargescope.app.notification.ChargingNotificationManager

/**
 * Simple manual dependency injection container scoped to the application lifecycle.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val batteryReader = BatteryReader(appContext)
    val batteryRepository = BatteryRepository(appContext, batteryReader)

    private val database = ChargeScopeDatabase.create(appContext)
    val historyRepository = ChargingHistoryRepository(database.chargingSessionDao())

    val preferencesRepository = PreferencesRepository(appContext)
    val notificationManager = ChargingNotificationManager(appContext)
}
