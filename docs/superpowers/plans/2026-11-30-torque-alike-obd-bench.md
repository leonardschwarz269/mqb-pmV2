# Torque-alike OBD bench Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Проверить адаптерный OBD-протокол без Torque Pro: мок `org.prowl.torque` говорит с виртуальным ELM327 по TCP и отдаёт настоящие OBD-значения нашему приложению через прежний AIDL.

**Architecture:** Чистый парсер/калькулятор PID на JVM тестируется юнит-тестами; Android-клиент держит одно TCP-соединение с эмулятором адаптера и кэширует выборки; существующий `TorqueService` меняет источник значений с синтетики на этот кэш, сохраняя component name и AIDL. Виртуальный адаптер — Ircama/ELM327-emulator на хосте Windows с пользовательским сценарием для `015C` и `221014`.

**Tech Stack:** Java 17, Android SDK 35, Gradle 8.11/AGP 8.7.3, AIDL `ITorqueService`, JUnit 4, Python 3.14 + ELM327-emulator, AVD `iptv-test` API 35, adb root.

**Spec:** `docs/superpowers/specs/2026-11-30-torque-alike-obd-bench-design.md`

## Global Constraints

- Scratch-код только в `C:\Users\oloru\AppData\Local\Temp\opencode\mock-torque\`; репозиторий меняется только evidence и отчётом.
- Пакет и component мока неизменны: `org.prowl.torque/.remote.TorqueService`, AIDL из `app/app/src/main/aidl/`.
- Никаких покупок, входа в Google Play и неофициальных APK. ELM327-emulator (CC-BY-NC-SA) — только внешний тест-инструмент, в дистрибутив не входит.
- Эмулятор слушает `0.0.0.0:35000`; AVD обращается к `10.0.2.2:35000`; `ATSP0` не моделируется, задаём `ATSP6`.
- Один запрос в полёте; `SoTimeout=2500`; при таймауте/обрыве значение помечается stale, а не обнуляется.
- Секретов в логах и отчёте нет; брать их из `keystore.properties` не требуется.

## Review Focus

- Эмулятор по умолчанию слушает только `127.0.0.1`: если не задать `-i 0.0.0.0`, AVD не увидит адаптер. Тест: Task 1, TCP-проба с `10.0.2.2`/`127.0.0.1` и проверка `ATZ`.
- Torque-внутренние PID `ff12xx` не являются OBD-командами: без трансляции в `0142`/`010B` приложение получит `NO DATA`. Тест: Task 2, `commandFor()` assertions.
- Базовый сценарий `car` не содержит `015C` и `221014`: без своего `merge`-сценария масло и DSG не ответят. Тест: Task 1, проба `015C` и `221014`.
- Эхо, `SEARCHING...`, `>` и `NO DATA` легко принять за значение. Тест: Task 2, парсер возвращает null на служебные строки; Task 3, logcat показывает только числовые значения.
- Обрыв соединения при рестарте эмулятора: без backoff и stale-флага датчики покажут ноль или зависнут. Тест: Task 3, рестарт эмулятора и проверка reconnect + сохранение последнего значения.

---

### Task 1: Хостовый виртуальный адаптер с нужными PID

**Files:**
- Create: `C:\Users\oloru\AppData\Local\Temp\opencode\research\mqb_pids.py`
- Create: `C:\Users\oloru\AppData\Local\Temp\opencode\research\elm_probe.py`
- No repo files.

**Interfaces:**
- Produces: работающий TCP-эмулятор на `10.0.2.2:35000` с ответами на `010C`, `010D`, `0105`, `015C`, `221014`, `0142`, `010B`; протокол проверки — `elm_probe.py`.

- [ ] **Step 1: Установить пакет**

Run: `C:\Users\oloru\AppData\Local\Python\bin\python.exe -m pip install ELM327-emulator`
Expected: успех, `python -m elm --version` печатает версию.

- [ ] **Step 2: Написать сценарий PID**

`mqb_pids.py`: словарь `ObdMessage` с записями `OIL_TEMP` (`Request: ^015C$`, `Response` содержит `41 5C 64`) и `DSG_TEMP` (`Request: ^221014$`, `Header: 7E1`, `Response` содержит `62 10 14 5F`). Синтаксис — по README Ircama (`HD`/`SZ`/`DT`/`PA`).

- [ ] **Step 3: Поднять эмулятор и применить сценарий**

Run: `python -m elm -s car -n 35000 -i 0.0.0.0`, в консоли: `merge mqb_pids`, `scenario mqb_pids`. Задать динамику через `emulator.answer`: `RPM` и `OIL_TEMP` с формулой от `time.time()` (масло растёт +1 °C каждые ~2 с, обороты циклически 800…1300).

- [ ] **Step 4: Проба протокола**

`elm_probe.py`: TCP-клиент шлёт `ATZ`, `ATE0`, `ATSP6`, `0100`, `010C`, `010D`, `0105`, `015C`, `221014`, `0142`, `010B`, читает до `>`. Expected: `ELM327`, `41 00`, `41 0C`, `41 0D`, `41 05`, `41 5C`, `62 10 14`, `41 42`, `41 0B`. Повтор `010C` через 3 с даёт другое значение.

- [ ] **Step 5: Зафиксировать результат**

Сохранить вывод пробы в `research/elm-probe.txt` (scratch). Проверка: файл содержит все ожидаемые ответы.

---

### Task 2: Чистый парсер OBD-ответов и формул PID

**Files:**
- Create: `mock-torque/src/main/java/org/prowl/torque/bench/ObdCodec.java`
- Test: `mock-torque/src/test/java/org/prowl/torque/bench/ObdCodecTest.java`
- Modify: `mock-torque/build.gradle` (добавить `testImplementation 'junit:junit:4.13.2'`)

**Interfaces:**
- Consumes: форматы ответов из Task 1.
- Produces: `static String commandFor(long pid)`, `static Float valueFromLine(String line, long pid)`; `null` означает «не числовое значение PID».

- [ ] **Step 1: Написать падающие тесты**

`ObdCodecTest`: `commandFor(0xff1238)=="0142"`, `commandFor(0xff1202)=="010B"`, `commandFor(0x5c)=="015C"`, `commandFor(7)==null`; `valueFromLine("41 0C 13 FB", 0x0c)==1278.75f`; то же для `"7E8 04 41 0C 13 FB"`; `valueFromLine("41 0D 3C", 0x0d)==60f`; `valueFromLine("41 05 64", 0x05)==60f`; `valueFromLine("41 5C 64", 0x5c)==60f`; `valueFromLine("41 42 04 EC", 0xff1238)==12.6f`; `valueFromLine("41 0B 2E E0", 0xff1202)==1.2f`; `valueFromLine("62 10 14 5F", 0x0105)==55f`; `valueFromLine("NO DATA", 0x0c)==null`; `valueFromLine("SEARCHING...", 0x0c)==null`.

- [ ] **Step 2: Прогнать тесты до FAIL**

Run из `mqbpm/app`: `.\gradlew.bat -p 'C:\Users\oloru\AppData\Local\Temp\opencode\mock-torque' testDebugUnitTest --no-daemon --console=plain`
Expected: FAIL, класс `ObdCodec` не существует.

- [ ] **Step 3: Реализовать `ObdCodec`**

Без Android-зависимостей. `commandFor` по таблице: `0x0c→010C`, `0x0d→010D`, `0x05→0105`, `0x5c→015C`, `0x0105→221014`, `0xff1238→0142`, `0xff1202→010B`; для `221014` ответ начинается с `62 10 14`. Парсер: разбить строку по пробелам, отбросить `7E8`/PCI-байт, найти пару `41 <pid>` (или `62 10 14`), взять последующие байты; формулы: rpm `(A*256+B)/4f`, скорость `A`, температуры `A-40f`, АКБ `(A*256+B)/100f`, наддув `(A*256+B)/1000f` (кПа→бар), DSG `A-40f`.

- [ ] **Step 4: Прогнать тесты до PASS**

Тот же запуск, что в Step 2. Expected: BUILD SUCCESSFUL, все тесты зелёные.

---

### Task 3: Android-клиент ELM327 и кэш вместо синтетики

**Files:**
- Create: `mock-torque/src/main/java/org/prowl/torque/bench/Elm327Client.java`
- Modify: `mock-torque/src/main/AndroidManifest.xml` (`INTERNET`)
- Modify: `mock-torque/src/main/java/org/prowl/torque/remote/TorqueService.java` (убрать `pump`, получать значения из кэша)

**Interfaces:**
- Consumes: `ObdCodec.commandFor/valueFromLine`, адрес из Task 1.
- Produces: `Float latest(long pid)`, `boolean connectedRecently()`, `void start()`, `void stop()`.

- [ ] **Step 1: Реализовать клиент в отдельном `HandlerThread`**

Сокет `10.0.2.2:35000`, `SoTimeout=2500`, один запрос в полёте (`AtomicBoolean`), чтение до `>`. Init: `ATZ` → `ATE0` → `ATL0` → `ATS0` → `ATH0` → `ATSP6` → `0100`; дальше цикл опроса 7 PID раз в 250 мс. Echo и служебные строки пропускать через `valueFromLine()==null`. Лог `TorqueProxyBench`: команда, сырой ответ, разобранное значение.

- [ ] **Step 2: Кэш и reconnect**

`ConcurrentHashMap<Long, Sample{float value; long updatedAt;}>`; `latest()` возвращает последнее значение и помечает stale если `now-updatedAt>5000`; при EOF/исключении закрыть сокет, backoff 1/2/4/8 с, полный ATZ-реинит. `isConnectedToECU()` = есть свежий ответ.

- [ ] **Step 3: Подключить к AIDL-сервису**

В `TorqueService` удалить `pump`/`tick`, `value()` delegating в `Elm327Client.latest()`; `onCreate()` запускает клиент, `onDestroy()` останавливает. unit/min/max/unit оставить как есть; `getVersion()` не менять.

- [ ] **Step 4: Собрать APK**

Run: `.\gradlew.bat -p 'C:\Users\oloru\AppData\Local\Temp\opencode\mock-torque' assembleDebug --no-daemon --console=plain`
Expected: BUILD SUCCESSFUL, APK в `build/outputs/apk/debug/mock-torque-debug.apk`.

- [ ] **Step 5: Живая проверка reconnect**

С эмулятором из Task 1: force-stop мока, запустить приложение, снять logcat; перезапустить эмулятор, убедиться в `ATZ OK` после reconnect и что `getValueForPid` продолжает отдавать число, не ноль. Expected: 0 FATAL в процессе приложения.

---

### Task 4: Живой прогон и evidence

**Files:**
- Modify: `app/docs/EMULATOR_ANDROID13_FIX_SMOKE.md` (новая секция)
- Create: `app/docs/emulator-smoke-android13/18-elmbank-logcat.txt`, `19-elmbank-dashboard.png`, `20-elmbank-probe.txt`

**Interfaces:**
- Consumes: APK из Task 3, эмулятор из Task 1.

- [ ] **Step 1: Подготовить среду**

Проверить `adb shell pm list packages org.prowl`: мок уже установлен, `adb install -r` поверх. Prefs `telemetrySource=torque`, как в §8 отчёта; после root-push — `chown u0_a210:u0_a210` + `restorecon`.

- [ ] **Step 2: Прогнать сценарий**

Force-stop приложения и мока, `logcat -c`, `am start -n com.mqbcoding.stats/.ui.CarLiveHostActivity`, ждать ~20 с. Expected в logcat: `ATZ OK`, `41 00`, `41 0C`, `getValueForPid 0x5c = …` с меняющимися значениями, бейдж Torque OBD2, 0 FATAL. Скриншот через `cmd /c "adb exec-out screencap -p > file"`.

- [ ] **Step 3: Вернуть среду**

`pm disable-user --user 0 org.prowl.torque`, prefs `telemetrySource=auto`, `demoModeActive=true`, перезапустить приложение. Expected: бейдж Демо-режим, 0 FATAL.

---

### Task 5: Сохранение результата

**Files:**
- Modify: `app/docs/EMULATOR_ANDROID13_FIX_SMOKE.md`, `app/.team/ledger.md`, `STATUS.md` (вне git).

- [ ] **Step 1: Дописать отчёт**

Секция с тем, что именно проверено (AT/OBD-диалог, PID, динамика), что не покрыто (внутренний движок Torque, BT, CAN), пути evidence.

- [ ] **Step 2: Коммит и push**

Только свои файлы: `git add docs/EMULATOR_ANDROID13_FIX_SMOKE.md docs/emulator-smoke-android13/18-* 19-* 20-* .team/ledger.md`; коммит в `fix/android13-exlap-aauto`, push. Expected: `git status` чистый, remote read-back коммита.

---

## Self-review

Spec покрыт: Tasks 1–4 дают виртуальный адаптер, AIDL-клиент, динамику и evidence; не покрытое явно перечислено в отчёте. Review Focus закреплён тестами в Task 1 Step 4, Task 2 Step 1, Task 3 Step 5, Task 4 Step 2. Типы `commandFor`/`valueFromLine` согласованы между Task 2 и Task 3. План короче кода, который описывает: конкретные строки и формулы заданы, тела методов не расписаны.
