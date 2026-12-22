package com.chargescope.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.chargescope.app.domain.model.UserPreferences
import com.chargescope.app.ui.theme.ChargeScopeTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val appContainer = (application as ChargeScopeApplication).appContainer
        if (granted) {
            lifecycleScope.launch {
                val prefs = appContainer.preferencesRepository.getCurrentPreferences()
                val snapshot = appContainer.batteryRepository.readSnapshotNow()
                appContainer.notificationManager.showOrUpdateChargingNotification(
                    snapshot = snapshot,
                    enabled = prefs.notificationsEnabled
                )
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as ChargeScopeApplication).appContainer

        setContent {
            val prefs by appContainer.preferencesRepository.userPreferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            ChargeScopeTheme(themeMode = prefs.themeMode) {
                ChargeScopeApp(
                    appContainer = appContainer,
                    onRequestNotificationPermission = ::requestNotificationPermissionIfNeeded
                )
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val appContainer = (application as ChargeScopeApplication).appContainer
            if (!appContainer.notificationManager.hasNotificationPermission()) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
