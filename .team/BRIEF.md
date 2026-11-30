# BRIEF — fix/android13-exlap-aauto

## Цель
mqbpm «не работает» на Android 13 + aauto-vex-vag. Устранить подтверждённые RC1..RC8 (см. SYNTHESIS.md + план docs/plans/2026-11-29-android13-exlap-aauto-fix.md).

## Scope / не трогать
- НЕ master; НЕ мержить в master; ветка fix/android13-exlap-aauto от master. Commit локально + push ветки (разрешено).
- НЕ коммитить keystore/keystore.properties/local.properties/secrets. Только свои файлы.
- Без новых зависимостей; minSdk/targetSdk не менять; НЕ usesCleartextTraffic; i18n EN/RU паритет.
- Torque/MIB3/Demo не ломать; минимальные правки.

## Контракты (зафиксированы)
- мост app id `de.vw.exlap.android`; service `com.github.martoreto.aauto.vex.vag.ExlapCarStatsService`; action `com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER`; perm `com.google.android.gms.permission.CAR_VENDOR_EXTENSION`; `CarStatsClient.start()`; aauto-vex-vag v2.4.
- `REQUEST_PERMISSIONS=0`, `REQUEST_LOCATION_PERMISSION=5`; `POST_NOTIFICATIONS` API33+; `BLUETOOTH_CONNECT` API31+; `CAR_VENDOR_EXTENSION` НЕ через ActivityCompat.
- `engineSpeedESWarn` key; `CarStatsService`, `CarModeService`, `CarModeActiveMonitoringReceiver`, `DashboardFragment`, `GeocodeLocationService`, `EngineSpeedMonitor`, `OilTempMonitor`, `WheelStateMonitor`.
