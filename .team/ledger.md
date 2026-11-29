# Ledger — fix/android13-exlap-aauto
Branch: fix/android13-exlap-aauto from master (6842338). Base unchanged.

TASK T1 | <queries> de.vw.exlap.android + CAR_STATS_PROVIDER | status: verified
VERIFIED T1 | merged debug manifest + AndroidManifestQueriesTest | 2026-11-29
TASK T2 | Android13 permission ordering, REQUEST_PERMISSIONS | status: verified
VERIFIED T2 | compile + unit tests + source read-back | 2026-11-29
TASK T3 | engineSpeedESWarn key + safe numeric | status: verified
VERIFIED T3 | EngineSpeedMonitorKeyTest | 2026-11-29
TASK T4 | CarStatsService/CarModeService robustness | status: verified
VERIFIED T4 | compile + unit tests + source read-back | 2026-11-29
TASK T5 | null-safety + safe parse + no rethrow | status: verified
VERIFIED T5 | compile + unit tests + TelemetryNumbersTest | 2026-11-29
TASK T6 | diagnostics + docs + plan | status: verified
VERIFIED T6 | README + STATUS + plan + i18n parity | 2026-11-29
TASK VERIFY | independent verifier + full gates | status: verified
VERIFIED VERIFY | independent verifier cycles 1-3; cycle3 ACCEPT; 15/15 tests, lint 0 errors, i18n 100%, apksigner Verifies, gradle --rerun-tasks exit 0 | 2026-11-29
VERIFIED RUNTIME | emulator API 35 + bridge v2.4: A/B discovery 0 -> 1 provider + bind/connect; live POST_NOTIFICATIONS dialog -> granted=true; car-mode FGS isForeground=true + notification channel=car; app pid 0 FATAL; report docs/EMULATOR_ANDROID13_FIX_SMOKE.md | 2026-11-29
Ruling: subagent cold-read gate / write workers initially blocked by Free usage limit; parent performed edits with direct read-back. Independent verifier ran 3 cycles and ACCEPTed. Auto-goal via agy auto_goal.py (no native Stop-hook in OpenCode), closed with AUTO-GOAL DONE.
Limits: no field test on Android 13 + VAG + Android Auto; no API33 emulator image; customer symptom/logs absent; CAR_VENDOR_EXTENSION protectionLevel unverified.
DONE | commits aa0b662 (code+tests+README), 06d965d (plan+ledger), 9a6d174 (ledger), 6b15212 (runtime smoke), 9671284 (release v1.0.1), f033de7 (demo+mock runtime docs); pushed origin/fix/android13-exlap-aauto; master and origin/master at 6842338.
RELEASE v1.0.1 | versionCode 1001; gates rerun exit 0 (15/15, lint 0, i18n 100%); cert 930f5400 same as v1.0.0; installed artifact SHA E18CFAD6... runtime visible:1; tag v1.0.1 = 9671284; GitHub release v1.0.1 Latest with APK+SHA256SUMS; downloaded asset hash MATCH=True; README updated; master untouched (merge not approved).
MOCK LIVE PATH | commit f033de7 pushed: demo overheat banner live (06); mock vex provider APK (scratch com.mqbcoding.mockvex, real ICarStats Binder) -> visible:1, Binding/Connected, registerListener; gauges+readings live values (07,08); OilTempMonitor threshold 70 crossing -> notification channel=car title "Температура масла" + auto-dismiss +60s (09,10); 0 FATAL. Bridge disabled-user on emulator for clean UI (test-env state only).
TORQUE+E1 LIVE | commit 89e4121 pushed: RC9 guard startService (BackgroundServiceStartNotAllowedException cold start with Torque installed) + RC10 bindService flags 0 -> BIND_AUTO_CREATE (bind never created service); mock ITorqueService (scratch org.prowl.torque) live getValueForPid ramps, gauges 83C/1.20bar/85C badge Torque OBD2 (11,12); E1 test-bridge exlap-bench (GPL sources, ExlapProxyService replaced by ExLAP HU simulator, digest AUTH_RSE_3 verified) live chain ConnectionRequest->Challenge->digest OK->UrlList 7->Interface->Subscribe->Dat, schema+units in readings, alarm banner 130>120, OilTempMonitor notification channel=car +60s dismiss (13,14,15); 0 FATAL app+bench; gates 15/15 lint 0; final emulator state: official bridge v2.4 restored disabled-user, mocks disabled, demo on (16). Upstream limit: readings tab empty in Torque mode by design. Not covered: GMS/AA transport, physical bus, real Torque Pro+ELM327 (needs Play login+purchase).
RELEASE v1.0.2 | candidate 7086a2b tag v1.0.2 (fc87828), master 6842338 untouched; gates --rerun-tasks exit 0 (15/15 tests, lint 0, i18n 100%), cert 930f5400 same as v1.0.1; artifact releases/MQB-Monitor-v1.0.2-release.apk SHA 36e711ca6a1e68e7d3339986de0a6986a342129c71f9ee87b024317e0db3e7cd; installed API35 versionCode=1002 versionName=1.0.2 pulled hash MATCH=True; GitHub release v1.0.2 Latest + APK+SHA256SUMS, downloaded asset hash MATCH=True; evidence 17-v102-installed.png, report section 10. Rollback: v1.0.1 stays available, same cert, update keeps data.
