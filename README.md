# MQB Монитор v1.0.0 (MQB Performance Monitor V2)

Модернизированный форк [jilleb/mqb-pm](https://github.com/jilleb/mqb-pm) для автомобилей VAG (VW, Audi, Skoda, Seat, Cupra) с поддержкой Android 13–15, обновлённым интерфейсом под Android Auto Coolwalk, полной русской и английской локализацией и поддержкой телеметрии MIB2 (`ExLAP`) + MIB3 (`Torque Pro` OBD2).

> *English summary:* Modernized fork of `jilleb/mqb-pm` updated to Gradle 8.11 / AGP 8.7.3 / `targetSdk 35` / AndroidX, featuring a Coolwalk-ready Digital Cockpit UI, 100% RU/EN localization, MIB3 Torque Pro OBD2 profile, overheat/low-battery alarms, JSON backup/restore, and an interactive on-device Coolwalk/Car UI simulator.

## Что нового в v1.0.0

- **Адаптация под Android Auto Coolwalk (полный экран и сплит-скрин):**
  - Современные дуговые шкалы `ModernArcGaugeView` (270°, внутренние риски, индикатор пика, подсветка перегрева/просадки АКБ) с возможностью вернуться к классическим стрелочным приборам в настройках (`Детали шкал и анимации`).
  - Современная типографика `Modern (Coolwalk)` по умолчанию: жирные табличные цифры (`tnum`) + кириллический `sans-serif-medium`, а также фирменные шрифты VAG (`VW CarUI`, `Audi Type`, `Skoda` и др.).
  - Новые темы `VW R Digital` (по умолчанию) и `Daylight` (высокий контраст для солнечной погоды), градиентные фоны кокпита и дуговой секундомер.
- **100% локализация RU / EN:**
  - Переведены все строки, настройки, подписи датчиков, предупреждения и экраны (`scripts/check_i18n.py` проверяет 100% паритет EN/RU).
- **Источники данных (MIB2 и MIB3):**
  - **MIB2 / MIB2.5:** штатный канал `VAG ExLAP` через `aauto-vex-vag`.
  - **MIB3 / любое авто:** режим `Torque Pro` (OBD2 / UDS-профиль `TorqueMib3Profile`, т. к. на MIB3 канал ExLAP в Android Auto заблокирован на уровне ГУ).
  - **Встроенный демо-режим (`DemoTelemetryProvider`):** проверка тем, сплит-экрана и алармов прямо на телефоне без подключения к авто.
- **Безопасность и удобство:**
  - Пороговые алармы перегрева масла ДВС (по умолчанию `> 120 °C`) и низкого напряжения АКБ (`< 11.8 В`).
  - Экспорт и импорт настроек в JSON через системный Storage Access Framework (`ConfigBackupManager`).
  - Компактные сгруппированные настройки (4 главные категории + вложенные расширенные экраны) и встроенный просмотр `Экран Coolwalk` / `Живой экран авто`.
- **Современная платформа Android (`minSdk 24`, `targetSdk 35`):**
  - Gradle `8.11.1`, AGP `8.7.3`, Kotlin `1.9.25`, AndroidX, R8 release-минификация, Android 14/15 `foregroundServiceType` + `onTimeout`, отказ от постоянного 15-секундного фонового пробуждения батареи.

## Установка на телефон и Android Auto

1. Включите режим разработчика в **Android Auto**: откройте настройки Android Auto → прокрутите вниз → нажмите 10 раз на пункт «Версия» → в меню `⋮` откройте «Для разработчиков» и включите **«Неизвестные источники»**.
2. Для **MIB2 / MIB2.5** установите сервис [aauto-vex-vag](https://github.com/martoreto/aauto-vex-vag/). Для **MIB3** установите **Torque Pro** и включите полный доступ для плагинов в настройках Torque.
3. Установите подписанный APK `MQB-Monitor-v1.0.0-release.apk`.
4. Откройте **MQB Монитор**, выдайте запрошенные разрешения, выберите источник данных и тему. Для проверки на экране телефона нажмите **«Экран Coolwalk»** → **«Живой экран авто»**.
5. Подключите телефон к магнитоле по USB / беспроводному Android Auto и откройте **MQB Монитор** в меню приложений Android Auto.

## Сборка из исходников

Требуется JDK 17 или JDK 21 и Android SDK (`compileSdk 35`).

```bash
# Проверка паритета локализации EN/RU
python scripts/check_i18n.py

# Юнит-тесты, Lint и сборка Debug/Release
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Для подписания release-сборки создайте локальный (gitignored) файл `keystore.properties` в корне репозитория:

```properties
storeFile=/path/to/your.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

## Лицензия и благодарности

Проект распространяется по лицензии **GPL-3.0** (см. [LICENSE.md](LICENSE.md)).  
Основано на [jilleb/mqb-pm](https://github.com/jilleb/mqb-pm) и [martoreto/aauto-vex-vag](https://github.com/martoreto/aauto-vex-vag).
