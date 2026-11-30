# GOAL (auto-goal, self-set)
mqbpm на Android 13 корректно обнаруживает aauto-vex-vag, запрашивает права Android 13, не падает без моста/данных, подтверждённые RC1..RC8 исправлены; тесты + i18n + сборка debug+release зелёные; изменения в ветке fix/android13-exlap-aauto, коммиты локально + push; план docs/plans/2026-11-29-android13-exlap-aauto-fix.md.

verify: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon --console=plain` exit0 && `python scripts/check_i18n.py` && `apksigner verify` && merged manifest содержит de.vw.exlap.android + CAR_STATS_PROVIDER && no secrets in diff && independent verifier ACCEPT.
stop when: необратимое / секреты / нужен выбор пользователя / блок >=3 / план сломан / запрос мержа в master или push master / field-test на реальном Android 13 + VAG + Android Auto.
