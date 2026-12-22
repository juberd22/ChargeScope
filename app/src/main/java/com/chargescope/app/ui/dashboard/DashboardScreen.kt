package com.chargescope.app.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chargescope.app.domain.model.ChargerSource
import com.chargescope.app.domain.model.ChargingState
import com.chargescope.app.ui.components.BatteryRingIndicator
import com.chargescope.app.ui.components.Formatters
import com.chargescope.app.ui.components.LiveChargingGraphCard
import com.chargescope.app.ui.components.StatCard

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snapshot = state.snapshot
    val prefs = state.preferences
    val activeSession = state.activeSession

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ChargeScope",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Know your charging.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Offline",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                BatteryRingIndicator(
                    levelPercent = snapshot?.levelPercent,
                    chargingState = snapshot?.chargingState ?: ChargingState.UNKNOWN,
                    chargerSource = snapshot?.chargerSource ?: ChargerSource.NONE
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Primary live telemetry grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val displayCurrent = snapshot?.smoothedCurrentMa ?: snapshot?.signedDisplayCurrentMa
                val currentSub = when {
                    snapshot?.rawCurrentMicroAmps == null -> "Unavailable"
                    else -> "Raw ${snapshot.rawCurrentMicroAmps / 1000} mA · ${snapshot.currentDirection.label}"
                }
                StatCard(
                    label = "Battery Current",
                    value = Formatters.formatCurrent(displayCurrent, prefs.currentUnit),
                    subtitle = currentSub,
                    highlight = snapshot?.isPluggedIn == true,
                    modifier = Modifier.weight(1f)
                )

                val displayPower = snapshot?.smoothedPowerWatts ?: snapshot?.batteryPowerWatts
                StatCard(
                    label = "Battery-Side Power",
                    value = Formatters.formatPower(displayPower),
                    subtitle = "V × A (calculated)",
                    highlight = snapshot?.isPluggedIn == true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Voltage",
                    value = Formatters.formatVoltage(snapshot?.voltageVolts),
                    subtitle = snapshot?.rawVoltageMillivolts?.let { "$it mV" } ?: "Unavailable",
                    modifier = Modifier.weight(1f)
                )

                val displayTemp = snapshot?.smoothedTemperatureCelsius ?: snapshot?.temperatureCelsius
                StatCard(
                    label = "Temperature",
                    value = Formatters.formatTemperature(displayTemp, prefs.temperatureUnit),
                    subtitle = "Battery sensor",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Charge Counter",
                    value = Formatters.formatChargeCounter(snapshot?.chargeCounterMah),
                    subtitle = if (snapshot?.chargeCounterMah != null) "Coulomb counter" else "Not reported",
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    label = "Session Duration",
                    value = if (activeSession != null) {
                        Formatters.formatDuration(activeSession.durationMs)
                    } else {
                        Formatters.UNAVAILABLE
                    },
                    subtitle = activeSession?.percentGained?.let { gain ->
                        val sign = if (gain >= 0) "+" else ""
                        "$sign$gain% this session"
                    } ?: if (snapshot?.isPluggedIn == true) "Active" else "Not charging",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            StatCard(
                label = "Estimated Time to Full",
                value = Formatters.formatEta(
                    etaMs = state.estimatedTimeToFullMs,
                    isPluggedIn = snapshot?.isPluggedIn == true,
                    isFull = snapshot?.chargingState == ChargingState.FULL
                ),
                subtitle = "Estimate only based on recent charge rate (accounts for >80% taper)",
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LiveChargingGraphCard(
                samples = state.graphSamples,
                selectedMetric = state.selectedMetric,
                selectedRange = state.selectedRange,
                currentUnit = prefs.currentUnit,
                temperatureUnit = prefs.temperatureUnit,
                onMetricSelected = viewModel::selectMetric,
                onRangeSelected = viewModel::selectRange
            )
        }

        item {
            Text(
                text = "Note: Battery-side power is calculated from battery voltage and current. It is lower than USB charger output wattage due to cable and PMIC conversion losses.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
    }
}
