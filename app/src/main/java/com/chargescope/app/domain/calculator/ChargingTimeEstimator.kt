package com.chargescope.app.domain.calculator

import kotlin.math.roundToLong

data class ChargeLevelPoint(
    val timestampMs: Long,
    val levelPercent: Int
)

/**
 * Estimates remaining time to full charge from recent battery percentage progression.
 *
 * Design notes:
 * - Requires at least [MIN_OBSERVATION_WINDOW_MS] of observation and positive percentage gain.
 * - Rejects unreliable/implausible rates (e.g., < 1% per 30 min or > 10% per min).
 * - Accounts for lithium-ion constant-voltage taper above 80% by applying a conservative taper
 *   multiplier so estimates never promise unrealistically short completion times.
 */
object ChargingTimeEstimator {
    const val MIN_OBSERVATION_WINDOW_MS = 120_000L // 2 minutes
    const val MIN_PERCENT_GAIN = 2
    private const val MIN_RATE_PERCENT_PER_MIN = 1.0 / 30.0
    private const val MAX_RATE_PERCENT_PER_MIN = 10.0
    private const val MAX_ESTIMATE_MS = 24L * 60L * 60L * 1000L // 24 hours
    private const val TAPER_THRESHOLD_PERCENT = 80
    private const val TAPER_MULTIPLIER = 1.45

    /**
     * Returns estimated milliseconds until 100%, or null when insufficient/unreliable data exists.
     * Returns 0L when battery is already at 100%.
     */
    fun estimateTimeToFullMs(
        history: List<ChargeLevelPoint>,
        currentLevelPercent: Int?
    ): Long? {
        if (currentLevelPercent == null) return null
        if (currentLevelPercent >= 100) return 0L
        if (history.size < 2) return null

        val sorted = history.sortedBy { it.timestampMs }
        val first = sorted.first()
        val last = sorted.last()

        val elapsedMs = last.timestampMs - first.timestampMs
        val gainedPercent = last.levelPercent - first.levelPercent

        if (elapsedMs < MIN_OBSERVATION_WINDOW_MS || gainedPercent < MIN_PERCENT_GAIN) {
            return null
        }

        val elapsedMinutes = elapsedMs / 60_000.0
        val ratePercentPerMin = gainedPercent / elapsedMinutes
        if (!ratePercentPerMin.isFinite() ||
            ratePercentPerMin < MIN_RATE_PERCENT_PER_MIN ||
            ratePercentPerMin > MAX_RATE_PERCENT_PER_MIN
        ) {
            return null
        }

        val remainingBelowTaper = (TAPER_THRESHOLD_PERCENT - currentLevelPercent).coerceAtLeast(0)
        val remainingAboveTaper = if (currentLevelPercent < TAPER_THRESHOLD_PERCENT) {
            100 - TAPER_THRESHOLD_PERCENT
        } else {
            100 - currentLevelPercent
        }

        val effectiveMinutes = (remainingBelowTaper / ratePercentPerMin) +
            (remainingAboveTaper / ratePercentPerMin) * TAPER_MULTIPLIER

        val estimatedMs = (effectiveMinutes * 60_000.0).roundToLong()
        return if (estimatedMs in 1..MAX_ESTIMATE_MS) estimatedMs else null
    }
}
