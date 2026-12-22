package com.chargescope.app.domain.model

enum class ChargingState(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    NOT_CHARGING("Not charging"),
    FULL("Full"),
    UNKNOWN("Unknown")
}

enum class ChargerSource(val label: String) {
    AC("AC"),
    USB("USB"),
    WIRELESS("Wireless"),
    DOCK("Other"),
    OTHER("Other"),
    NONE("Not connected")
}

enum class CurrentDirection(val label: String) {
    CHARGING("Charging"),
    DISCHARGING("Discharging"),
    IDLE("Idle"),
    UNKNOWN("Unknown")
}

enum class GraphMetric(val label: String) {
    CURRENT("Current"),
    POWER("Power"),
    TEMPERATURE("Temp")
}

enum class GraphTimeRange(val label: String, val durationMs: Long) {
    ONE_MINUTE("1m", 60_000L),
    FIVE_MINUTES("5m", 300_000L),
    FIFTEEN_MINUTES("15m", 900_000L)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TemperatureUnit(val symbol: String, val label: String) {
    CELSIUS("°C", "Celsius (°C)"),
    FAHRENHEIT("°F", "Fahrenheit (°F)")
}

enum class CurrentUnit(val symbol: String, val label: String) {
    MILLIAMPS("mA", "Milliamperes (mA)"),
    AMPS("A", "Amperes (A)")
}
