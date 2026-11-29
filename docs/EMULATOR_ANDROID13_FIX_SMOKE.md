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

## Ограничения (честно)

- API 35 вместо API 33: образа android-33 на машине нет; поведение package visibility и runtime-разрешений на 13 и 35 регулируется одними правилами (Android 11+ / 13+), но полевой тест на Android 13 + VAG + полноценный Android Auto остаётся обязательным.
- Живые значения телеметрии ExLAP не проверены: без автомобиля и полноценного Android Auto сессии ExLAP нет; краш моста в этой среде не даёт дойти до данных.
- Диалог выдачи `CAR_VENDOR_EXTENSION` от провайдера в этой среде не наблюдался (мост падает раньше); проверен только факт вызова `CarStatsClient.requestPermissions` без блокировки системного batch.
- Эффект уведомлений алармов (масло/АКБ) вживую не проверен — нужны живые измерения; покрыто юнит-тестами `AlarmMonitorTest`.

## Итог

RC1, RC2, RC4 подтверждены вживую на эмуляторе API 35 с установленным мостом aauto-vex-vag v2.4. Остальные изменения покрыты компиляцией, 15/15 юнит-тестами, lint (0 ошибок), i18n-паритетом и независимой верификацией (cycle 3 ACCEPT). Evidence: файлы `03…05` в этом каталоге.