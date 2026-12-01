# Runtime-проверка фикса Android 13 / ExLAP на эмуляторе (ветка `fix/android13-exlap-aauto`)

Дата: 2026-11-29. Среда: AVD `iptv-test` (`android-35;google_apis;x86_64`), эмулятор с окном, `-gpu swiftshader_indirect`.
Цель: доказать вживую, что исправление package visibility (RC1), порядка разрешений (RC2) и foreground-сервиса (RC4) работает в runtime, а не только в юнит-тестах.

## Проверяемые APK

| Артефакт | SHA-256 | Подпись |
|---|---|---|
| Baseline: `releases/MQB-Monitor-v1.0.0-release.apk` | `8D03FA032932E5678FEF058B7F05172A29DB0AFDD04B43302D82894B26594644` | CN=MQB Monitor, `930f5400…` |
| Фикс: `app/build/outputs/apk/release/app-release.apk` (ветка фикса) | `E39B0E2F1AB6D0B000D8E9912C122086B695C3579959027DAA661195205B7883` | тот же сертификат `930f5400…` |
| Мост: `aauto-vex-vag-2.4.apk` (versionCode 2400, targetSdk 25) | `B83D4FED492FEF635AB7FD837D7EE94411CB03063C19ABA23E34A1BC8D2814AF` | CN=martoreto |

Read-back по скиллу smoke-test: `adb install -r` → `pm path` → `adb pull` → SHA-256 установленного APK совпал с исходным файлом для обоих сборок (`MATCH=True`); `lastUpdateTime` обновился. Фикс встал поверх baseline без удаления данных (обновление тем же сертификатом).

## 1. A/B: discovery моста (RC1)

Мост установлен в обоих прогонах. Запуск `com.mqbcoding.stats/.ui.CarLiveHostActivity` (биндит `CarStatsService`, лог discovery в `onCreate`).

| Сборка | Logcat |
|---|---|
| Baseline v1.0.0 | `CarStatsService: Service starting...`; строк `CarStatsClient` — **0**, ни одного `Binding to` (`03-baseline-logcat.txt`) |
| Фикс | `CarStatsService: VEX providers visible: 1` → `CarStatsClient: Binding to de.vw.exlap.android/com.github.martoreto.aauto.vex.vag.ExlapCarStatsService` → `Connected to …` (`04-fixed-logcat.txt`) |

Вывод: со старым `<queries>` (java-пакет сервиса вместо app id) Android 11+ не видит мост и не биндится; с исправленным `<queries>` провайдер найден и подключение установлено. Это и есть корень «приложение открывается, но данных нет».

## 2. Живой путь разрешений (RC2)

1. `adb shell pm revoke com.mqbcoding.stats android.permission.POST_NOTIFICATIONS`, force-stop, запуск `SettingsActivity`.
2. Системный диалог вживую: «Allow MQB Monitor to send you notifications?» с кнопками Allow / Don’t allow (uiautomator dump).
3. Тап Allow → `dumpsys package`: `POST_NOTIFICATIONS: granted=true, flags=[ USER_SET|… ]`, `BLUETOOTH_CONNECT: granted=true`.
4. Экран настроек рендерится дальше без краша и без второго наложенного диалога (`02-settings-after-allow.png`).

## 3. Foreground-сервис в car-режиме (RC4)

1. `adb shell cmd uimode car yes` (из-под non-root shell; из-под root API 35 отдаёт SecurityException на bogus packageName).
2. `adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -n com.mqbcoding.stats/.CarModeActiveMonitoringReceiver` (receiver не экспортирован, поэтому из-под root).
3. Результат (`05-fgs-carmode-logcat.txt`):
   - `ActivityManager: Background started FGS: Allowed … targetSdkVersion:35`;
   - `dumpsys activity services`: `isForeground=true foregroundId=1 types=0x00000001` (dataSync), `foregroundNoti=Notification(channel=car … flags=FOREGROUND_SERVICE)`;
   - `dumpsys notification --noredact`: `NotificationRecord … pkg=com.mqbcoding.stats … channel=car … flags=NO_CLEAR|FOREGROUND_SERVICE`;
   - в процессе приложения (`pid 4620`) — 0 строк `FATAL EXCEPTION`; `ForegroundServiceDidNotStartInTimeException` нет.

## 4. Устойчивость к крашу моста (среда эмулятора)

В обоих прогонах фикса процесс моста `de.vw.exlap.android` падает: `FATAL EXCEPTION: VexProxy … ClassNotFoundException: com.google.android.gms.car.DynamicApiFactory … AndroidAutoStubPrebuilt.apk`. Это известное ограничение эмулятора: системная заглушка Android Auto без входа в Google Play не содержит полного car-API GMS. **Наше приложение не падает**: `CarStatsClient` логирует `Disconnected`, переживает рестарт моста и снова `Connected`; дашборд продолжает рендериться (`01-dashboard-fixed.png`, на первом скриншоте виден системный диалог краша моста поверх живого дашборда). На реальном устройстве с полноценным Android Auto этого краша нет.

## 5. UI

- `01-dashboard-fixed.png`: живой экран Car UI, три датчика (Масло ДВС / Наддув / Масло DSG), бейдж VAG ExLAP, вкладки — рендер без крашей.
- `02-settings-after-allow.png`: экран настроек RU после выдачи разрешений, демо-превью живо.

## 6. Демо-режим: живые датчики и баннер аларма (без авто)

Проверка в открытом окне эмулятора, доступна пользователю вручную: Настройки → «Демо-режим (без авто)» → кнопка «АЛАРМ 124 °C» → живой экран Car UI.

1. `am force-stop com.mqbcoding.stats` + `am start -n com.mqbcoding.stats/.ui.CarLiveHostActivity --ez extra_demo true --ez extra_overheat true`.
2. Через ~30 с на живом экране баннер: «ВНИМАНИЕ: перегрев масла ДВС (125 °C > 120 °C)» (`06-demo-overheat.png`), бейдж «Демо-режим», датчики ramps прогрева/наддува/КПП живут.
3. Уведомления в демо-режиме нет by design: `AlarmMonitor` — state machine баннера, а уведомления публикуют `OilTempMonitor`/`EngineSpeedMonitor` на живом пути `CarStatsService`. Эффект уведомлений закрыт мок-провайдером (§7).

## 7. Мок-провайдер: «автомобиль на уровне протокола» (живая цепочка bind → данные → алармы)

Отдельный минимальный APK `com.mqbcoding.mockvex` (scratch, не входит в релиз): сервис с intent-filter `com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER` отдаёт синтетическую телеметрию через настоящий `ICarStats` Binder из vex-библиотеки (масло 60→130 °C по +1/0.5 с, обороты, скорость 60 km/h, передача `Gear3`, наддув 1.2 бар, масло DSG 85 °C; числа нарочно `Double`, передача `String` — проверка нормализации). Мост `de.vw.exlap.android` на время прогона отключён (`pm disable-user`), чтобы его краш-диалоги не перекрывали экран.

1. `VEX providers visible: 1` → `Binding to com.mqbcoding.mockvex/.MockVexService` → `Connected to …` → `registerListener, total=1` (`10-mock-logcat.txt`).
2. Дашборд рисует живые значения мока: Масло ДВС 80 °C (растёт), Наддув 1.20 бар, Масло DSG 85 °C, бейдж VAG ExLAP (`07-mock-dashboard.png`).
3. Вкладка ПОКАЗАНИЯ: «Температура масла ДВС 88 °C», «Скорость 60 km/h» (`08-mock-readings.png`); «Нет подключения 0.00 В» — напряжение АКБ мок не отдаёт, ожидаемо.
4. `OilTempMonitor`: ramp `Oil: 62.0 … 69.0` → пересечение порога 70 → уведомление опубликовано: `NotificationRecord … id=2 tag=OilTempMonitor … channel=car`, `android.title=Температура масла`, `android.text=Моторное масло достигло рабочей температуры`, car-extensions (`09-mock-oil-notification.txt`). Авто-dismiss через 60 с подтверждён логом `Dismissing oil temperature notification` ровно +60 с.
5. Баннер `AlarmMonitor` на живом пути: «ВНИМАНИЕ: перегрев масла ДВС (130 °C > 120 °C)».
6. 0 строк `FATAL EXCEPTION` в процессе приложения за все прогоны мока.

Вывод: вся живая цепочка телеметрии (discovery → bind → listener → нормализация → датчики → баннер → уведомление → авто-dismiss) работает end-to-end без автомобиля; единственный непроверенный участок — физическая шина VAG/ExLAP и OBD2-адаптер.

## 8. Torque-путь: два реальных бага цепочки «адаптер не работает» (RC9, RC10) и мок ITorqueService

Контекст: жалоба пользователя — в машине демо работает, а взаимодействия с адаптером нет. Torque-режим (MIB3/OBD2) проверен тестовым APK `org.prowl.torque` (scratch-мок, не входит в релиз): сервис `org.prowl.torque.remote.TorqueService` отдаёт синтетические OBD-значения через настоящий AIDL `ITorqueService` из репо (PID 0x5c масло, 0x0c обороты, 0x0d скорость, 0x05 ОЖ, 0x0105 DSG, 0xff1238 АКБ, 0xff1202 наддув; масло ramp 60→130 °C).

- **RC9 (краш холодного старта).** С установленным Torque приложение падало в `onResume`: `startTorque()` вызывает `startService()` для чужого пакета, Android 12+ запрещает фоновый старт → `BackgroundServiceStartNotAllowedException`, FATAL. Без установленного Torque строка не крашится, поэтому прежние смоуки её не видели. Фикс: `try/catch (IllegalStateException | SecurityException)` + `Log.w`; сервис поднимает bind ниже.
- **RC10 (bind никогда не соединялся).** `bindService(intent, torqueConnection, 0)` — flags=0 не создаёт сервис; единственным подъёмником был запрещённый `startService`. Следствие: даже с настоящим Torque Pro после холодного старта на Android 12+ соединение не устанавливалось и датчики оставались пустыми. Фикс: `Context.BIND_AUTO_CREATE`.

Evidence: до фикса — FATAL в logcat, процесс мока не поднимался, стрелки на максимуме; после фикса — `Torque startService skipped` (guard сработал), процесс мока жив, `getValueForPid 0x5c = 66→67…`, датчики 83 °C / 1.20 бар / 85 °C, бейдж Torque OBD2 (`11-torque-mock-dashboard.png`, `11-torque-mock-logcat.txt`). 0 FATAL. Гейты после обоих фиксов: 15/15 юнит-тестов, lint 0 ошибок, assembleDebug/Release успешны.

Ограничение: вкладка ПОКАЗАНИЯ в Torque-режиме пуста by design upstream (`ReadingsViewFragment` наполняется только vex-схемой и демо; в upstream-исходниках Torque там тоже нет) — `12-torque-mock-readings-upstream-limit.png`. Кандидат на отдельное улучшение, не регрессия модернизации.

## 9. E1: тест-сборка моста с симулятором головной единицы ExLAP (настоящие ExlapReader/ExlapSessionService/ExlapCarStatsService)

Мост открыт (GPL-3.0), поэтому вместо внешнего мока собрана тест-сборка из его исходников (scratch `exlap-bench`): `ExlapProxyService` заменён симулятором головной единицы, говорящим на XML-протоколе ExLAP по спецификации, снятой с `ExlapReader.java`: ConnectionRequest → ConnectionReturn → Init → Capabilities → Challenge → digest SHA-256 (AUTH_RSE_3) → UrlList → Interface → Subscribe → Dat каждые 500 мс. Оригинальные `ExlapReader`, `ExlapSessionService`, `ExlapCarStatsService` не менялись, кроме импортов support→androidx. Отклонения тест-сборки: классы `IVexProxy` взяты из jar (дубликаты aidl), permission-гейт `CAR_VENDOR_EXTENSION` снят с манифеста сервиса (только тест-сборка), добавлен `gradle.properties` с `android.useAndroidX`.

Живая цепочка (`13-exlap-bench-logcat.txt`): `Binding to de.vw.exlap.android/…ExlapCarStatsService` → `ExlapReader: Connected to EXLAP server` → `digest OK` → `Discovered 7 URLs` → Interface/Subscribe → `ExlapCarStatsService: New schema.` → Dat-пакеты. Дашборд: бейдж VAG ExLAP, масло ramp до 130 °C, баннер «ВНИМАНИЕ: перегрев масла ДВС (130 °C > 120 °C)» (`13-exlap-bench-dashboard-alarm.png`). Вкладка ПОКАЗАНИЯ: живая схема с единицами из Interface (`14-exlap-bench-readings.png`; «Скорость … °C» — артефакт спеки симулятора, единицы всех числовых полей заданы как °C, не баг приложения). Уведомление «Температура масла» в канале «Автомобиль» + авто-dismiss через 60 с (`15-exlap-bench-oil-notification.txt`). 0 FATAL в процессах приложения и моста.

Покрыто: сессии ExLAP, digest-авторизация, discovery схемы, единицы, нормализация, баннеры и уведомления — весь слой выше транспорта GMS/AA. Не покрыто: `VexProxyService` → GMS Car API → vendor-channel Android Auto и физическая шина. DHU vendor-extension не поддерживает вовсе (подтверждено по офдокам), поэтому этот слой на эмуляторе недоступен ничем, кроме тест-сборки.

Рецепт повторного прогона: `adb uninstall de.vw.exlap.android` → `adb install` тест-APK из scratch `exlap-bench/build/outputs/apk/debug/` → prefs `telemetrySource=exlap` и exlap-запросы датчиков → после прогона вернуть официальный APK v2.4 и `pm disable-user`.

## Ограничения (честно)

- API 35 вместо API 33: образа android-33 на машине нет; поведение package visibility и runtime-разрешений на 13 и 35 регулируется одними правилами (Android 11+ / 13+), но полевой тест на Android 13 + VAG + полноценный Android Auto остаётся обязательным.
- Живые значения телеметрии проверены на мок-провайдере через настоящий vex-протокол (§7); реальная сессия ExLAP с автомобилем не проверена: без автомобиля и полноценного Android Auto её нет, краш моста в этой среде не даёт дойти до данных.
- Диалог выдачи `CAR_VENDOR_EXTENSION` от провайдера в этой среде не наблюдался (мост падает раньше); проверен только факт вызова `CarStatsClient.requestPermissions` без блокировки системного batch.
- Эффект уведомлений алармов проверен вживую на мок-провайдере (§7: масло, порог 70, публикация и авто-dismiss). Уведомление по оборотам двигателя (`EngineSpeedMonitor`) вживую не triggering-лось: мок держит обороты ниже порога; покрыто юнит-тестами.
- Мок-провайдер и отключённый мост — состояние тестовой среды эмулятора, не код приложения; на релизный APK не влияют.
- Мок Torque (§8) покрывает нашу интеграцию с `ITorqueService`; настоящий Torque Pro против ELM327-эмулятора (Ircama, TCP 35000 → WiFi-адаптер 10.0.2.2) — следующий шаг, требует входа пользователя в Google Play и покупки Pro (plugin API только в Pro). Физический BT/CAN-уровень (pairing, обрывы, клоны ELM327, тайминги шины) на эмуляторе не покрывается ничем.
- Тест-сборка моста (§9) не покрывает транспорт GMS/AA; реальная сессия ExLAP с магнитолой MIB2 проверяется только полевым тестом или железным стендом (ESP32 + MIB2).
- Финальное состояние эмулятора: официальный мост v2.4 возвращён и отключён (`disabled-user`), мок Torque и mock-vex отключены, демо-режим включён для просмотра (`16-final-demo-state.png`). Краш моста `DynamicApiFactory` в этой среде — известное ограничение заглушки Android Auto (§4), не приложения.

## Итог

RC1, RC2, RC4 подтверждены вживую на эмуляторе API 35 с установленным мостом aauto-vex-vag v2.4. Плюс RC9 и RC10 (§8) — два реальных бага Torque-пути, объясняющих «в машине адаптер не работает» на Android 12+: краш холодного старта и bind без `BIND_AUTO_CREATE`; оба исправлены и проверены вживую на моке ITorqueService. Внутренности моста (сессии ExLAP, авторизация, схема, единицы) проверены вживую на тест-сборке с симулятором головной единицы (§9). Живая цепочка телеметрии и эффект уведомлений подтверждены end-to-end (§6–9). Остальные изменения покрыты компиляцией, 15/15 юнит-тестами, lint (0 ошибок), i18n-паритетом и независимой верификацией (cycle 3 ACCEPT). Evidence: файлы `03…17` в этом каталоге. Непокрытое: транспорт GMS/AA, физическая шина VAG и OBD2-адаптер — полевой тест или железный стенд.

## 10. Релиз v1.0.2 и read-back

Кандидат: коммит `7086a2b` (ветка `fix/android13-exlap-aauto`), тег `v1.0.2` (`fc87828`), master не тронут (`6842338`). Сборка с `--rerun-tasks`: exit 0, 15/15 тестов, lint 0 ошибок, i18n 100%. Сертификат подписи release APK `930f5400…` совпадает с v1.0.1.

- Локальный артефакт `releases/MQB-Monitor-v1.0.2-release.apk`: SHA-256 `36e711ca6a1e68e7d3339986de0a6986a342129c71f9ee87b024317e0db3e7cd`.
- Установлен на эмулятор API 35: `versionCode=1002`, `versionName=1.0.2`; APK, вытянутый с устройства через `pm path` + `adb pull`, побайтно совпал с локальным (`MATCH=True`). Живой экран в демо-режиме с датчиками, 0 `FATAL EXCEPTION` (`17-v102-installed.png`).
- GitHub Release `https://github.com/leonardschwarz269/mqb-pmV2/releases/tag/v1.0.2`: Latest, ассеты `MQB-Monitor-v1.0.2-release.apk` и `SHA256SUMS.txt`. APK, скачанный с публичной ссылки, побайтно совпал с локальным и установленным (`MATCH=True`). v1.0.1 остаётся доступным для отката, сертификат тот же, данные пользователя при обновлении сохраняются.

## 11. Torque-алик: адаптерный OBD-протокол без покупки Torque Pro

Цель: закрыть участок «Torque ⇄ ELM327», который мок AIDL обходил. На хосте поднят Ircama/ELM327-emulator 4.0.0 (`PYTHONUTF8=1` нужен из-за cp1251 в `setup.py`), AVD подключается к `10.0.2.2:35000`. Свой сценарий `mqb_pids.py` добавляет `015C` (масло) и `221014` (DSG, требует `ATSH 7E1`) к базовому `car`; динамика оборотов и масла задаётся через `emulator.answer`. Script-проба с хоста подтвердила `ELM327`, `41 00`, `41 0C`, `41 0D`, `41 05`, `41 5C`, `62 10 14`, `41 42`, `41 0B` и изменение `010C` между повторами (`20-elmbank-probe.txt`).

Скриптовый мок `org.prowl.torque` доработан: тот же AIDL и component, но внутри `Elm327Client` держит TCP-сессию, делает `ATZ/ATE0/ATL0/ATS0/ATH0/ATSP6/0100`, опрашивает семь PID и кэширует значения; `getValueForPid` отдаёт их приложению. Чистый `ObdCodec` покрыт 4 юнит-тестами (RED→GREEN): маппинг Torque-внутренних ID, ответы с пробелами и без них (ATS0), CAN-заголовок, формулы. Живой прогон выявил и устранил три дефекта: промпт `>` без перевода строки заставлял `readLine()` ждать таймаута; `ATS0` убирает пробелы в ответах; `0142` требует делителя 1000, не 100.

Вживую на API 35: `AT init done`, затем `PID 0xc/0xd/0x5/0x5c/0x105/0xff1238/0xff1202` из настоящих ответов адаптера; дашборд с бейджем Torque OBD2 и значениями 23 °C / 0.20 бар / 55 °C (`19-elmbank-dashboard.png`), `getValueForPid` отдаёт те же числа, 0 `FATAL EXCEPTION`. После принудительной смерти адаптера клиент переподключился (`ECONNREFUSED` → `connecting` → новые значения 17→19 °C), последние значения не обнулились. Evidence: `18-elmbank-logcat.txt`, `19-elmbank-dashboard.png`, `20-elmbank-probe.txt`.

Покрыто: AT-инициализация, кадрирование, ответы OBD Mode 01 и UDS `221014`, формулы, кэш, reconnect. Не покрыто: внутренний движок Torque, Bluetooth/real ELM327-клоны, реальная CAN-шина автомобиля. ELM327-emulator имеет лицензию CC-BY-NC-SA и используется только как внешний тест-инструмент, в дистрибутив не входит. По просьбе пользователя эмулятор и бенч-адаптер после прогона выключены; мок отключён (`disabled-user`), источник телеметрии возвращён в демо.

После независимого ревью (Critical 0, Important 4) сделан один fix-pass, каждый пункт с RED→GREEN тестом и живой проверкой: `latest()` помечает выборку stale через `ObdCodec.isStale()` и логирует `STALE pid=… age=…` (значение не обнуляется), `getUpdateTimeForPID()` отдаёт реальное время выборки; `send()` логирует команду и сырой ответ (`> ATZ raw=ATZ|||ELM327 v1.5||>`, `> 0100 raw=SEARCHING...|4100BE3FA813||>`, `> 010C raw=7E8 04 41 0C 0CD0||>`); список PID приведён к объявляемым десяти (`0x42`, `0xfe1805`, `0x46` теперь отдаются через `0142`, `221014`, `0146`); сброс `ATSH 7E0` перенесён в `finally`, чтобы таймаут DSG не портил остальные датчики. Живой прогон после правок: 5/5 юнит-тестов, raw-диалог и все PID в логе, `STALE` при убитом адаптере с сохранением значения 64.0, reconnect → 21→23 °C, 0 FATAL. Evidence `18…20` пересняты в UTF-8 без BOM. В отложенные minor-замечания ушли: стартовый промпт реального ELM327, жёсткая валидация длины кадра, калибровка однобайтового MAP, неотмеченные чекбоксы плана, частота логов `getValueForPid`, фильтр `0 FATAL` в отчёте.

## 12. Правки UI по отзыву заказчика и релиз v1.0.3

Две косметические правки: верхняя строка живого экрана стала крупнее (`textTitleElementLeft/Center/Right` 16→18sp, навигационные поля 15→17sp) и подпись датчика «Масло DSG» заменена на «Масло КПП» (в показаниях — «Температура масла КПП»). Скрипт `scripts/check_ui_polish.py` сначала упал на всех расхождениях (RED), после правок прошёл (GREEN). Гейты: 15/15 юнит-тестов, lint 0, i18n 100%, assembleDebug/Release успешны, подпись `930f5400…`.

Живой экран в демо-режиме на API 35: бейдж «Демо-режим», датчики 103 °C / 1.64 бар / 85 °C, подпись «Масло КПП», увеличенная верхняя строка, 0 FATAL (`21-ui-polish.png`). APK из `releases/MQB-Monitor-v1.0.3-release.apk`, SHA-256 `aaf3e9b38d3345f6fded9672baf078d81a23a97e7a2ea6f84f65c9132440a79a`: установленный на эмуляторе и скачанный с GitHub файлы побайтно совпали. GitHub Release v1.0.3 — Latest, ассеты APK + SHA256SUMS. После проверки по явному разрешению выполнен merge `fix/android13-exlap-aauto` → `master` (`1ba7eb9`, `--no-ff`), master запушен; тег `v1.0.3` (`557cc48`) указывает на коммит, вошедший в merge.

## 13. Регрессия v1.0.4 и исправление в v1.0.5

В v1.0.4 четыре маленьких датчика стали читаемыми, но в `layout_dashboard_gauges.xml` появились `layout_marginStart/End=96dp` на `constraintClockLeft/Center/Right`. Отступы сжали цепочку трёх главных циферблатов. Заказчик увидел это на эмуляторе Android Auto в демо-режиме: в v1.0.3 циферблаты были нормальные, после обновления до v1.0.4 снова мелкие. Скриншот я не смотрел глазами: модель не принимает изображения. Вывод построен на замерах UI и разнице layout.

Исправление состоит из двух коммитов. `dfb18ff` убрал сжимающие отступы и вернул `layout_constraintWidth_percent=0.32/0.34/0.32`. `6052a30` перенёс `value_Element1..4` внутрь левого и правого циферблатов и сохранил поля 96dp и 11sp с одной строкой и обрезкой. Скрипт `check_ui_polish.py` теперь отдельно проверяет, что на `constraintClock*` нет `layout_marginStart/End` и проценты ширины не изменились.

Гейты на коммите `6052a30` и на финальном дереве с поднятой версией: `--rerun-tasks` exit 0, 8 наборов и 15 тестов, 0 failures и errors, lint 0, i18n 100%, `git diff --check` чистый. `apksigner verify` вернул 0, сертификат `930f5400…` совпадает с сертификатом v1.0.4, поэтому обновление ставится поверх старой версии без удаления данных.

Смоук релизного APK `MQB-Monitor-v1.0.5-release.apk`, SHA-256 `6d1ee87cd9056fa10f51d2557bcd89e7e61c1716abb89cbe5754b81c153a4b51`, на двух эмуляторах в демо-режиме:

- `aa-dhu-test` API 34: циферблаты 387/412/387 px, датчики 252 px (96dp при плотности 420) внутри боковых циферблатов, без перекрытия центра.
- `iptv-test` API 35: циферблаты 389/413/389 px, датчики 252 px, те же условия.

На обоих `versionName=1.0.5`, `versionCode=1005`, хеш установленного APK совпал с исходным, `FATAL EXCEPTION=0`, `ClassCastException=0`. Верхняя строка (`textTitleElement*`, `textSourceBadge`) на месте. Подписи «Масло КПП» на этом экране нет, её покрывает `check_i18n.py`; `blinking_State` в демо не выбран, для него есть рендер-ветка в `updateElement` и юнит-проверка.

Дампы UI, PNG и логи сборки сохранены в scratch `C:\Users\oloru\AppData\Local\Temp\opencode\v105-evidence\`. Не покрыто эмулятором: реальный канал Android Auto и шина VAG, физический OBD2-адаптер. Для этого нужен полевой тест на телефоне и автомобиле.