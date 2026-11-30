# Android 13 + ExLAP/aauto-vex-vag: «программа не работает» Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:subagent-driven-development (orchestrated verified-delegation). Steps use checkbox syntax.

**Goal:** Устранить подтверждённые причины «не работает» на Android 13 (API 33) для mqbpm поверх aauto-vex-vag, не ломая MIB2/MIB3/Demo/Torque и не трогая `master`, плюс диагностику и тесты.

**Architecture:** Android Auto projection app `com.mqbcoding.stats`. Телеметрия — Binder IPC к компаньон-приложению `aauto-vex-vag` через `com.github.martoreto.aauto.vex.CarStatsClient`, discovery через `PackageManager.queryIntentServices(com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER)`. Фикс = корректный `<queries>`, корректный порядок runtime-разрешений Android 13, устойчивый `CarStatsService`, null-safety, исправление ключа `engineSpeedESWarn`, диагностика, документация. Без новых зависимостей.

**Tech Stack:** Java 17 / Kotlin, AndroidX, `com.github.martoreto:aauto-vex-base:v4.4`, `com.github.martoreto:aauto-sdk:v4.7`, `app/libs/aauto.aar`, JUnit4. minSdk24/targetSdk35.

**Spec:** `C:/Users/oloru/AppData/Local/Temp/opencode/research/SYNTHESIS.md` (+ R1..R4 findings). Research root-cause `RC1..RC8`.

## Global Constraints

- Рабочая ветка `fix/android13-exlap-aauto` от `master`. **Не трогать `master`, не мержить в `master`, не релизить.** Commit локально + push ветки на GitHub (явно разрешено пользователем). Только свои файлы `git add <…>`, без `git add .`. Коммиты на русском `feat:/fix:/docs:`. 
- **Не коммитить секреты/keystore/keystore.properties/local.properties.**
- Имя пакета моста **`de.vw.exlap.android`**; service `com.github.martoreto.aauto.vex.vag.ExlapCarStatsService`; action `com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER`; permission `com.google.android.gms.permission.CAR_VENDOR_EXTENSION`; метод `CarStatsClient.start()`.
- Компаньон **aauto-vex-vag v2.4** (`aauto-vex-vag-2.4.apk`, app id `de.vw.exlap.android`).
- `POST_NOTIFICATIONS` только API≥33; `BLUETOOTH_CONNECT` только API≥31; `CAR_VENDOR_EXTENSION` НЕ запрашивать через `ActivityCompat.requestPermissions`.
- i18n EN/RU паритет (`scripts/check_i18n.py`); если добавляем строки — в оба `strings.xml`.
- minSdk24 не поднимать; targetSdk не менять. minify release не ломать. **Не добавлять `usesCleartextTraffic`** (телеметрия Binder).
- Все правки минимальные; без `// TODO`/`pass`; конкретные исключения/лог, не `catch: pass`.
- Гейты: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon --console=plain`, `check_i18n.py`, `apksigner verify`.
- Scratch только `C:\Users\oloru\AppData\Local\Temp\opencode`. Python `C:\Users\oloru\AppData\Local\Python\bin\python.exe`. JDK21. Android SDK `C:\Users\oloru\tools\android-sdk`.

## Review Focus (input classes / failure modes; test added in owning task)

1. **aauto-vex-vag not installed** → `queryIntentServices` empty; no crash; clear logcat; `CarStatsClient.requestPermissions` no-op. (T1/T2/T5 test)
2. **`CAR_VENDOR_EXTENSION` not granted** → no bind; no crash; `CarStatsClient.requestPermissions` still attempted; not bundled into `ActivityCompat`. (T2 test)
3. **Android 13 fresh install `POST_NOTIFICATIONS` denied** → no crash; provider logic not blocked; FGS notification hidden but not fatal. (T2/T4 test)
4. **`onRequestPermissionsResult` REQUEST_PERMISSIONS** → re-evaluate provider + location. (T2 test)
5. **`CarStatsClient` no provider / `onServiceDisconnected` / exception** → no crash; re-`start`; null-safe. (T4 test)
6. **`mStatsClient == null`** in `DashboardFragment.onPause`/`onServiceDisconnected`. (T4 test)
7. **`lastLocation == null`** in `GeocodeLocationService`. (T4 test)
8. **`engineSpeedESWarn` set in UI** → `EngineSpeedMonitor` reads it. (T3 test)
9. **`engineSpeed` non-Float type** → no silent `-1f`. (T3 test)
10. **`Float.parseFloat` bad value** → no crash. (T3 test)

## File Structure

- `app/app/src/main/AndroidManifest.xml` — `<queries>`.
- `app/app/src/main/java/com/mqbcoding/stats/SettingsActivity.java` — perm ordering + `REQUEST_PERMISSIONS`.
- `app/app/src/main/java/com/mqbcoding/stats/CarStatsService.java` — try/catch + diagnostics + null.
- `app/app/src/main/java/com/mqbcoding/stats/CarModeService.java` — `startForeground` order + safe.
- `app/app/src/main/java/com/mqbcoding/stats/CarModeActiveMonitoringReceiver.java` — safe (already wrapped; verify).
- `app/app/src/main/java/com/mqbcoding/stats/DashboardFragment.java` — null-safe mStatsClient + unbind + no rethrow.
- `app/app/src/main/java/com/mqbcoding/stats/GeocodeLocationService.java` — null location + timer.
- `app/app/src/main/java/com/mqbcoding/stats/EngineSpeedMonitor.kt` — key `engineSpeedESWarn` + safe engineSpeed numeric.
- `app/app/src/main/java/com/mqbcoding/stats/OilTempMonitor.java` — safe parse. (if present)
- `app/app/src/main/java/com/mqbcoding/stats/WheelStateMonitor.java` — safe parse + null. (if present)
- `app/app/src/test/java/com/mqbcoding/stats/*Test.java` / `*Test.kt` — new tests.
- `app/README.md`, `app/docs/…`, `STATUS.md`, this plan.

---

### Task 1: `<queries>` package visibility (RC1)
**Files:** Modify `app/app/src/main/AndroidManifest.xml`. Test `app/app/src/test/java/com/mqbcoding/stats/AndroidManifestQueriesTest.java`.
**Interfaces:** none.
- [ ] **Step 1:** test reads `app/app/src/main/AndroidManifest.xml`, asserts `<package android:name="de.vw.exlap.android"/>`, `<intent><action android:name="com.github.martoreto.aauto.vex.CAR_STATS_PROVIDER"/></intent>`, `org.prowl.torque`, NOT `com.github.martoreto.aauto.vex.vag`.
- [ ] **Step 2:** run `:app:testDebugUnitTest --tests com.mqbcoding.stats.AndroidManifestQueriesTest` → FAIL.
- [ ] **Step 3:** replace `<queries>` block: `de.vw.exlap.android` + `<intent action CAR_STATS_PROVIDER/>` + `org.prowl.torque`.
- [ ] **Step 4:** run test → PASS. `:app:testDebugUnitTest` green. **Step 5:** commit `fix: корректный <queries> для aauto-vex-vag (de.vw.exlap.android + CAR_STATS_PROVIDER) Android 11+/13`.

### Task 2: Android-13 permission ordering (RC2)
**Files:** `SettingsActivity.java`. 
**Interfaces:** `REQUEST_PERMISSIONS=0`, `REQUEST_LOCATION_PERMISSION=5`, `PERMISSION_CAR_VENDOR_EXTENSION`.
- [ ] **Step 1:** `onResume`: `permissionsToRequest` = `WRITE_EXTERNAL_STORAGE`(API≤29) + `POST_NOTIFICATIONS`(API≥33, not granted) + `BLUETOOTH_CONNECT`(API≥31, not granted). **Remove `PERMISSION_CAR_VENDOR_EXTENSION` from `ActivityCompat` batch.** 
- [ ] **Step 2:** if `!permissionsToRequest.isEmpty()` → `requestPermissions(...REQUEST_PERMISSIONS)`, but **do not `return` before provider auth**; 
- [ ] **Step 3:** always `try{ CarStatsClient.requestPermissions(this);}catch(Exception ignored){}` + `checkLocationPermissions()`. 
- [ ] **Step 4:** `onRequestPermissionsResult`: handle `REQUEST_PERMISSIONS` (→ provider auth + location); keep `REQUEST_LOCATION_PERMISSION`. 
- [ ] **Step 5:** `:app:testDebugUnitTest`, `:app:lintDebug`. **Step 6:** commit `fix: порядок runtime-разрешений Android 13 + CarStatsClient.requestPermissions`.

### Task 3: `EngineSpeedMonitor` key + safe numeric (RC7 + minor)
**Files:** `EngineSpeedMonitor.kt`. Test `app/app/src/test/java/com/mqbcoding/stats/EngineSpeedMonitorKeyTest.kt`.
- [ ] **Step 1:** test `PREF_ES_WARN == "engineSpeedESWarn"`. 
- [ ] **Step 2:** `PREF_ES_WARN = "engineSpeedESWarn"` (matches `settings.xml`). 
- [ ] **Step 3:** `engineSpeed` safe: `is Number→toFloat`, `is String→toFloatOrNull`, else `-1f`. 
- [ ] **Step 4:** `PREF_ES_INFORM/HINT` already `toFloatOrNull`. tests + green. **Step 5:** commit `fix: ключ engineSpeedESWarn + безопасный engineSpeed`.

### Task 4: `CarStatsService` + `CarModeService` robustness (RC4 + RC5)
**Files:** `CarStatsService.java`, `CarModeService.java`, `CarModeActiveMonitoringReceiver.java`.
- [ ] **Step 1:** `CarStatsService.onCreate`: `mStatsClient.start()` in try/catch; register listeners before; null-safe `onDestroy`. 
- [ ] **Step 2:** log provider diagnostics `CarStatsClient.getProviderInfos(this).size()` (tag `CarStatsService`). 
- [ ] **Step 3:** `CarModeService.onStartCommand`: call `startForeground` **before** `stopSelf`; `mForegroundStarted`; `catch`; `notification!=null`. 
- [ ] **Step 4:** `CarModeActiveMonitoringReceiver` already wrapped + UI_MODE check; verify. 
- [ ] **Step 5:** green; commit `fix: устойчивость CarStatsService/CarModeService на Android 13`.

### Task 5: null-safety + safe parse + no rethrow (RC5 + minor)
**Files:** `DashboardFragment.java`, `GeocodeLocationService.java`, `OilTempMonitor.java`, `WheelStateMonitor.java`.
- [ ] **Step 1:** `DashboardFragment`: `mStatsClient!=null` before `unregisterListener`/`getMergedMeasurements`; safe `unbindService`; remove `throw E`. 
- [ ] **Step 2:** `GeocodeLocationService`: null `lastLocation` before `getAltitude`; catch `Exception`; `geocodingTimer` null. 
- [ ] **Step 3:** `OilTempMonitor`/`WheelStateMonitor`: safe `Float` parse + null (no crash). 
- [ ] **Step 4:** `DashboardFragment` `Float.parseFloat` safe. **Step 5:** green; commit `fix: null-safety и безопасный парсинг телеметрии`.

### Task 6: diagnostics + docs + plan (RC3)
**Files:** `app/README.md`, `app/docs/…`, `STATUS.md`, this plan.
- [ ] **Step 1:** README Android-13 чек-лист + troubleshooting + aauto-vex-vag v2.4 + `de.vw.exlap.android` + `<queries>` + CAR_VENDOR_EXTENSION + AA unknown sources + `POST_NOTIFICATIONS` + logcat tags + MIB2 vs MIB3 + Torque; исправить расхождения (MIB3/`TorqueMib3Profile`, версия моста). 
- [ ] **Step 2:** STATUS plan→fact. **Step 3:** `check_i18n.py`. **Step 4:** commit `docs: Android 13 + aauto-vex-vag v2.4 + troubleshooting`.

---

## Verification (independent verifier, fresh context; not the worker)
- `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon --console=plain` (exit 0)
- `C:\Users\oloru\AppData\Local\Python\bin\python.exe scripts\check_i18n.py`
- `apksigner verify` debug+release; confirm `<queries>` in merged manifest `app/build/intermediates/.../AndroidManifest.xml`
- confirm no secrets in `git diff`, branch `fix/android13-exlap-aauto`, `master` untouched
- **honest limits:** not verified on real Android 13 + VAG + Android Auto; no API33 emulator image; customer symptom/logs absent; `CAR_VENDOR_EXTENSION` protectionLevel unverified; `Unparseable date` upstream not reproduced.
