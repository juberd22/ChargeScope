# ChargeScope

**Know your charging.**

ChargeScope is a clean, minimal, offline-only native Android charging monitor built with Kotlin, Jetpack Compose, Material 3, Room, and DataStore Preferences.

## Core Principles

- **Zero advertisements**
- **No `INTERNET` permission** in the merged `AndroidManifest.xml`
- **No analytics, tracking, telemetry, or cloud services**
- **No account or registration required**
- **No root required**
- **No fabricated readings** — unavailable hardware properties display `—`
- **Local-only storage** — charging history and preferences stay exclusively on the device
- **No foreground service** — uses system battery broadcasts and a lightweight, low-priority charging notification

## Features

- **Dashboard**: Circular battery percentage indicator, charging state, charger source (AC / USB / Wireless / Other / Not connected), battery current (`mA` or `A`), voltage (`V`), calculated battery-side power (`W = V × A`), temperature (`°C` or `°F`), charge counter (`mAh`, when supported), active session duration, and conservative estimated time to full.
- **Live Graph**: Custom Jetpack Compose `Canvas` graph with selectable metrics (Current, Power, Temperature) and time ranges (1m, 5m, 15m). Uses a bounded in-memory buffer with zero database writes and renders gaps for missing samples instead of coercing them to zero.
- **Charging History**: Room-backed local session log storing start/end timestamps, initial/final percentage, duration, average valid current, peak battery-side power, peak temperature, and charging source. Includes a detail sheet, individual delete, clear-all confirmation, and startup reconciliation for interrupted sessions.
- **Settings**: System / Light / Dark (AMOLED-friendly) theme, temperature unit (`°C`/`°F`), current unit (`mA`/`A`), notification toggle (with Android 13+ runtime permission request from `MainActivity`), history management, privacy summary, and app version.

## Accuracy Notes

- Reads `BATTERY_PROPERTY_CAPACITY`, `BATTERY_PROPERTY_CURRENT_NOW`, `BATTERY_PROPERTY_CHARGE_COUNTER`, `EXTRA_VOLTAGE`, `EXTRA_TEMPERATURE`, `EXTRA_STATUS`, `EXTRA_PLUGGED`, `EXTRA_LEVEL`, and `EXTRA_SCALE`.
- `Int.MIN_VALUE` and non-positive voltage/charge-counter values are treated strictly as unavailable (`null`), never zero.
- Raw signed current values are preserved (`rawCurrentMicroAmps`, `currentMa`, `currentAmps`). Because Android OEMs differ on the sign convention of `BATTERY_PROPERTY_CURRENT_NOW`, ChargeScope determines direction using the hardware charging status when unambiguous and keeps smoothed presentation values separate from raw readings.
- **Battery-side power** is calculated strictly as `Voltage (V) × Current (A)` at the battery fuel gauge. It is lower than USB charger output wattage due to cable and PMIC conversion losses.

## Project Structure

```
app/src/main/java/com/chargescope/app/
├── ChargeScopeApplication.kt
├── MainActivity.kt
├── ChargeScopeNavHost.kt
├── di/AppContainer.kt
├── domain/
│   ├── model/
│   └── calculator/
├── data/
│   ├── battery/
│   ├── database/
│   └── preferences/
├── notification/
├── receiver/
└── ui/
    ├── theme/
    ├── components/
    ├── dashboard/
    ├── history/
    └── settings/
```

## Build Requirements

- Android Studio (Koala / Ladybug / Meerkat or newer) or command-line Gradle
- JDK 17+
- Android SDK Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`)

## Build & Test Commands

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build release APK (R8 shrinking enabled)
./gradlew assembleRelease
```

### Release Signing (Optional)

To produce a signed release APK, create `keystore.properties` in the project root (do not commit it):

```properties
storeFile=path/to/your-release.keystore
storePassword=your-store-password
keyAlias=your-key-alias
keyPassword=your-key-password
```

## Privacy & Permissions

The merged manifest declares only:

- `android.permission.POST_NOTIFICATIONS` (optional, Android 13+ charging status notification)

It explicitly does **not** declare `INTERNET`, `ACCESS_NETWORK_STATE`, location, contacts, camera, microphone, storage, or foreground service permissions.

## Assumptions & Verification Notes

- Startup reconciliation runs in `ChargeScopeApplication.onCreate()` and in `ChargingStatusReceiver` to recover active sessions or close interrupted sessions cleanly without needing `RECEIVE_BOOT_COMPLETED`.
- Live graph and instantaneous current refresh run only while the UI is actively collecting (`SharingStarted.WhileSubscribed`), preventing background polling and excessive battery usage.
- On devices where `BATTERY_PROPERTY_CHARGE_COUNTER` or `BATTERY_PROPERTY_CURRENT_NOW` is unsupported by the vendor kernel, ChargeScope displays `—` instead of fabricating values.
- Physical-device testing across multiple OEMs (Samsung, Pixel, Xiaomi, OnePlus) and Android versions is still required to verify manufacturer-specific `BatteryManager` sign conventions and notification behavior.
