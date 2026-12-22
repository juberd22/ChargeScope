package com.chargescope.app.domain.calculator

/**
 * Bounded rolling average calculator for smoothing presentation values without
 * altering raw hardware readings.
 */
class RollingAverage(private val maxSamples: Int) {
    init {
        require(maxSamples > 0) { "maxSamples must be positive" }
    }

    private val buffer = ArrayDeque<Double>(maxSamples)
    private var sum = 0.0

    fun add(value: Double?): Double? {
        if (value == null || !value.isFinite()) {
            return averageOrNull()
        }
        if (buffer.size == maxSamples) {
            sum -= buffer.removeFirst()
        }
        buffer.addLast(value)
        sum += value
        return averageOrNull()
    }

    fun averageOrNull(): Double? {
        return if (buffer.isEmpty()) null else sum / buffer.size
    }

    fun clear() {
        buffer.clear()
        sum = 0.0
    }

    val size: Int
        get() = buffer.size
}
