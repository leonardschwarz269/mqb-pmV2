# MQB Монитор v1.0.11 (MQB Performance Monitor V2)

Модернизированная версия приложения телеметрии для автомобилей концерна VAG (Volkswagen, Audi, Skoda, Seat, Cupra) на базе открытого проекта [jilleb/mqb-pm](https://github.com/jilleb/mqb-pm). Релиз `v1.0.11` переведён на современный стек Android 13–15 (`targetSdk 35`), адаптирован под интерфейс Android Auto Coolwalk, полностью переведён на русский язык и поддерживает работу как со штатной шиной MIB2/MIB2.5 (`ExLAP`), так и с мультимедиа MIB3 через связку `Torque Pro` + OBD2-адаптер. В `v1.0.2` исправлены два бага Torque-пути на Android 12+: падение при холодном старте из-за фонового `startService` и соединение без `BIND_AUTO_CREATE`, из-за которого датчики оставались пустыми даже с установленным Torque Pro. В `v1.0.4` по отзыву заказчика увеличен шрифт верхней строки и подпись датчика КПП изменена на «Масло КПП». В `v1.0.5` исправлена регрессия `v1.0.4`: три главных циферблата вернулись к размеру `v1.0.3`, а четыре маленьких датчика остались читаемыми и больше не перекрывают циферблаты. Версию `v1.0.4` использовать не рекомендуется. В `v1.0.6` все мелкие значки (`icon_Element1..4`, `icon_Clock*`, `titleIcon1..4`) доведены до `40dp`, одинаково во всех 23 темах. В `v1.0.7` увеличены внутренние числа `SpeedView`/`ModernArcGaugeView` и уменьшена основная шкала для зазора под значки; `params.width=40px` исправлено на `40dp`. В `v1.0.8` левый `SpeedView`-текст `dial_Left` и правый `dial_Right` выше, выровнены `CENTER`, `sv_unitUnderSpeedText=true`, `sv_speedTextPadding=10dp`, `sv_speedTextSize=22sp`, `sv_unitTextSize=14sp`, `sv_unitSpeedInterval=2dp`; classic max/min `textMax*` не перекрывают датчики, `textMax*` не возвращается в modern при `maxValuesActive=true`. В `v1.0.9` галочка `maxValuesActive` гейтит показ пика, верхние датчики подняты. В `v1.0.10` маленькие значки `icon_Element1..4` увеличены до `52dp`, значения — до `13sp`. В `v1.0.11` три главных циферблата уменьшены примерно на 6% (`layout_constraintWidth_percent` `0.30/0.32/0.30`), чтобы освободить сверху и снизу место под пары «значение + значок».

> *English summary:* Modernized fork of `jilleb/mqb-pm` upgraded to Gradle 8.11 / AGP 8.7.3 / `targetSdk 35` / AndroidX, with a responsive Android Auto Coolwalk Digital Cockpit UI, 100% RU/EN localization, MIB3 telemetry mode via Torque Pro OBD2, threshold alarms, JSON settings backup, and an on-device Car UI simulator.

---

## Состав релиза v1.0.11

### 1. Платформа и совместимость (Android 7.0 – Android 15)
- Миграция с устаревшего стека 2019 года на Gradle `8.11.1`, AGP `8.7.3`, Kotlin `1.9.25`, Java 17, AndroidX, `minSdk 24`, `compileSdk 35`, `targetSdk 35`.
- Корректная обработка разрешений Android 13–15 (`POST_NOTIFICATIONS`, `BLUETOOTH_CONNECT`, геолокация), типов foreground-сервисов (`connectedDevice|dataSync`) и системного тайм-аута `Service.onTimeout()` в Android 15.
- Устранён постоянный 15-секундный фоновый будильник вне режима автомобиля, снижавший автономность смартфона.
- Включена release-минификация R8 с сохранением всех контрактов `aauto.aar`, `aauto-vex-base`, `ITorqueService` AIDL и Gson.

### 2. Интерфейс Android Auto Coolwalk и типографика
- **Современные дуговые шкалы Digital Cockpit (`ModernArcGaugeView`)**: открытые дуги 270° с внутренними рисками, отметкой пикового значения и цветовой сигнализацией перегрева/просадки АКБ. В разделе настроек «Детали шкал и анимации» доступен переключатель обратно на классические стрелочные приборы.
- **Типографика `Modern (Coolwalk)` по умолчанию**: жирные табличные цифры (`tnum`) для показаний и `sans-serif-medium` с полной поддержкой кириллицы для заголовков и подписей. Фирменные шрифты VAG (`VW CarUI`, `Audi Type`, `Skoda` и др.) сохранены в настройках.
- **Оформление и темы**: добавлены темы `VW R Digital` (по умолчанию) и высококонтрастная дневная `Daylight`, синхронизированные градиентные фоны для всех вкладок (`Дашборд`, `Секундомер`, `Показания`, `О программе`), а также адаптивный дуговой секундомер и живой график по нажатию на центральный прибор.

### 3. Локализация и настройки
- 100% паритет русской и английской локализации (`strings.xml`: 313/313, `strings_v2.xml`: 99/99, темы `arrays.xml`: 23/23), проверяемый скриптом `scripts/check_i18n.py`.
- Компактная структура настроек смартфона: 4 основные категории (`Источник данных и MIB3`, `Оформление`, `Алармы безопасности`, `Профили и резервная копия`) и 3 вложенных экрана расширенных параметров.
- Пороговые алармы безопасности: перегрев масла ДВС (по умолчанию `> 120 °C`) и низкое напряжение АКБ (`< 11.8 В`).
- Экспорт и импорт конфигурации в JSON через системный Storage Access Framework (`ConfigBackupManager`).
- Встроенный демо-режим (`DemoTelemetryProvider`) и экран «Живой экран авто» (`CarLiveHostActivity`) для проверки дашборда, сплит-скрина Coolwalk, алармов, графиков и секундомера прямо на телефоне без подключения к автомобилю.

---

## Совместимость мультимедиа VAG

| Головное устройство | Источник данных в приложении | Требования к подключению | Примечание |
|---|---|---|---|
| **MIB2 / MIB2.5** | `Авто` или `VAG ExLAP` | Установленный сервис [aauto-vex-vag](https://github.com/martoreto/aauto-vex-vag/) | Прямое чтение штатных каналов автомобиля через Android Auto |
| **MIB3** | `Torque Pro OBD2` | Приложение **Torque Pro** (включён доступ плагинов) + OBD2-адаптер (ELM327) | Заводской канал `ExLAP` заблокирован в прошивке MIB3; данные поступают через профиль `TorqueMib3Profile`, изображение выводится на штатный экран через Android Auto |
| **Проверка без авто** | `Демо-режим` | Только смартфон Android | Доступно в приложении через «Экран Coolwalk» -> «Живой экран авто» |

---

## Скриншоты (release APK, локаль `ru-RU`)

| Полноэкранный Coolwalk (`VW R Digital`) | Сплит-скрин Coolwalk (`VW R Digital`) |
|---|---|
| ![Полноэкранный Coolwalk](docs/screenshots/01-dashboard-full-vwr.png) | ![Сплит-скрин Coolwalk](docs/screenshots/02-dashboard-split-vwr.png) |

| `Audi Virtual Cockpit` + аларм перегрева `> 120 °C` | Дневная тема `Daylight` + живой график наддува |
|---|---|
| ![Audi VC + Аларм](docs/screenshots/03-dashboard-alarm-audivc.png) | ![Daylight + График](docs/screenshots/04-dashboard-daylight-graph.png) |

| Дуговой секундомер | Классический стрелочный режим (опция) |
|---|---|
| ![Секундомер](docs/screenshots/05-stopwatch.png) | ![Классический режим](docs/screenshots/06-classic-analog-vwr.png) |

<details>
<summary>Экран настроек на смартфоне (компактные категории + живое превью)</summary>

![Настройки MQB Монитор](docs/screenshots/07-settings-ru.png)

</details>

---

## Текущий статус верификации

| Проверка | Статус | Детали |
|---|---|---|
| Сборка Debug и Release (R8) | Пройдено | Gradle `8.11.1`, `targetSdk 35`, `apksigner verify` подтверждён |
| Android Lint (`:app:lintDebug`) | Пройдено | `0` ошибок (`Error`/`Fatal`) |
| Юнит-тесты (`:app:testDebugUnitTest`) | Пройдено | 8 наборов, 15/15 тестов (`AlarmMonitor`, `ConfigBackupManager`, `DemoTelemetryProvider`, `TorqueMib3Profile`, `ModernArcGaugeFormatting`, `AndroidManifestQueriesTest`, `EngineSpeedMonitorKeyTest`, `TelemetryNumbersTest`) |
| Паритет локализации EN/RU | Пройдено | `scripts/check_i18n.py`: 0 пропусков и расхождений |
| Эмулятор Android 14/15 (`release APK`) | Пройдено | 8 живых сценариев UI, обновление поверх, SAF-экспорт JSON, полный цикл секундомера, `0` фатальных исключений в `logcat` |
| Runtime-проверка фикса Android 13 (эмулятор API 35 + мост v2.4) | Пройдено | A/B: старый APK — 0 провайдеров и 0 `Binding to`; фикс — `VEX providers visible: 1` + bind/connect; живой диалог `POST_NOTIFICATIONS` → `granted=true`; FGS в car-режиме (`isForeground=true`, уведомление канала `car`); отчёт `docs/EMULATOR_ANDROID13_FIX_SMOKE.md` |
| Проекция Android Auto (DHU / ГУ) и живые ЭБУ | Требует полевого теста | На x86_64-эмуляторе Google Play блокирует обновление системной заглушки Android Auto; финальная проверка проекции (`MainCarActivity`) и живых датчиков `ExLAP` / `Torque Pro` выполняется на физическом смартфоне и автомобиле VAG |

---

## Установка и первичный запуск

1. Скачайте подписанный `MQB-Monitor-v1.0.11-release.apk` из раздела [Releases](../../releases) и сверьте SHA-256 по `SHA256SUMS.txt`.

   > Начиная с `v1.0.1` в опубликованный релиз входит исправление Android 13/ExLAP: видимость моста `aauto-vex-vag` через `<queries>`, порядок запроса разрешений, устойчивость foreground-сервиса и разбора телеметрии. В `v1.0.2` добавлены исправления холодного старта и bind сервиса Torque на Android 12+, в `v1.0.4` — правки верхней строки и подписи датчика КПП, в `v1.0.5` — возврат трёх главных циферблатов и читаемых маленьких датчиков, в `v1.0.6` — все мелкие значки `40dp` во всех темах. Обновление встаёт поверх `v1.0.0` и предыдущих версий, включая `v1.0.4`, без удаления данных (тот же сертификат подписи).
2. Установите APK на смартфон Android и предоставьте запрошенные приложением разрешения.
3. **Для просмотра на телефоне без автомобиля**: откройте приложение, нажмите «Экран Coolwalk», затем «Живой экран авто».
4. **Для отображения в Android Auto на магнитоле**:
   - В настройках Android Auto на телефоне пролистайте вниз и нажмите 10 раз на пункт «Версия» для активации режима разработчика.
   - В меню `⋮` -> «Для разработчиков» включите **«Неизвестные источники»**.
   - На некоторых прошивках Android 14–15 Android Auto скрывает приложения, установленные из файлового менеджера; в этом случае установите APK через `KingInstaller` или с ПК командой:
     ```bash
     adb install -i com.android.vending MQB-Monitor-v1.0.11-release.apk
     ```
5. **Подключение телеметрии**:
   - **MIB2 / MIB2.5**: установите **aauto-vex-vag v2.4** (`aauto-vex-vag-2.4.apk`, package `de.vw.exlap.android`, versionCode 2400) и выберите источник «Авто» или «VAG ExLAP». Другие версии моста не проверялись.
   - **MIB3**: установите **Torque Pro**, включите полный доступ для плагинов в настройках Torque, подключите OBD2-адаптер и выберите источник «Torque Pro OBD2» (в приложении доступна встроенная «Памятка по MIB3»). ExLAP на MIB3 недоступен; `TorqueMib3Profile` — это набор PID для Torque (проверен юнит-тестами), а не второй канал телеметрии в приложении.

### Диагностика: приложение открывается, но данных нет (Android 13)

1. Убедитесь, что установлен **aauto-vex-vag v2.4** именно с package `de.vw.exlap.android`. Это другой app id, чем java-пакет сервиса `com.github.martoreto.aauto.vex.vag.ExlapCarStatsService`. На Android 11+ (включая 13) мост виден только благодаря объявлениям `<queries>`: `de.vw.exlap.android` и action `com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER`.
2. Выдайте разрешения: `POST_NOTIFICATIONS` (Android 13), `BLUETOOTH_CONNECT` (Android 12+), локацию (если включена). `com.google.android.gms.permission.CAR_VENDOR_EXTENSION` выдаёт Android Auto; приложение запрашивает его через `CarStatsClient.requestPermissions()`, а не системным диалогом разрешений.
3. Проверьте, что в Android Auto включены режим разработчика и «Неизвестные источники», и что **сам aauto-vex-vag** тоже виден в Android Auto. Без Android Auto и совместимой VAG-машины ExLAP-сессии не будет.
4. Снимите логи и найдите строку `VEX providers visible: N` (тег `CarStatsService`):
   ```bash
   adb logcat -d | findstr /C:"CarStatsClient" /C:"CarStatsService" /C:"CarModeService" /C:"AndroidRuntime"
   ```
   `VEX providers visible: 0` означает, что мост не установлен или не виден через `<queries>`: счётчик считает `PackageManager.queryIntentServices`, а не проверяет разрешения. `Binding to ...` подтверждает `bindService`. Если подключение есть, а `onNewMeasurements` не приходят — проверьте ExLAP-сессию и прошивку ГУ (известная проблема `Unparseable date` в aauto-vex-vag).
5. Для MIB3 ExLAP недоступен: используйте Torque Pro + OBD2; проверьте `BLUETOOTH_CONNECT` и полный доступ плагинов в Torque. На Android 12+ лог холодного старта должен содержать `Torque startService skipped` (фоновый старт запрещён системой) и `Connected to torque service!`, а в logcat мок-сервиса или Torque — вызовы `getValueForPid`. Если `getValueForPid` нет, соединение не установлено.

---

## Сборка из исходников

Требуется JDK 17 или JDK 21 и Android SDK (`compileSdk 35`).

```bash
# Проверка паритета локализации EN/RU
python scripts/check_i18n.py

# Lint, юнит-тесты и сборка Debug/Release APK
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Для подписания release-сборки создайте локальный файл `keystore.properties` в корне репозитория (исключён из git через `.gitignore`):

```properties
storeFile=/path/to/release.keystore
storePassword=...
keyAlias=...
keyPassword=...
```

---

## Лицензия и исходные проекты

Распространяется под лицензией **GNU General Public License v3.0** (см. [LICENSE.md](LICENSE.md)).  
Основано на [jilleb/mqb-pm](https://github.com/jilleb/mqb-pm) и [martoreto/aauto-vex-vag](https://github.com/martoreto/aauto-vex-vag).
