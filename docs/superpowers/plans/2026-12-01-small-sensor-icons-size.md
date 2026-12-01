# Small sensor icons size Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Увеличить четыре дополнительные иконки датчиков до 40dp и 14sp, не затронув остальную композицию дашборда.

**Architecture:** Точечная правка четырёх `TextView` в `layout_dashboard_gauges.xml`. Фоновые drawable и привязки остаются прежними. Regression-проверка добавляется в существующий `scripts/check_ui_polish.py`, чтобы размер не откатился молча.

**Tech Stack:** Android XML layout, Python stdlib для проверки UI, Gradle/AGP для сборки, UIAutomator bounds для замеров на эмуляторе.

**Spec:** `docs/superpowers/specs/2026-12-01-small-sensor-icons-size-design.md`

## Global Constraints

- `icon_Element1..4`: `android:layout_width="40dp"`, `android:layout_height="40dp"`, `android:textSize="14sp"`.
- Не менять `constraintClock*` и их `layout_constraintWidth_percent` (`0.32/0.34/0.32`).
- Не менять `value_Element1..4` (`96dp/11sp`) и их привязки.
- Не менять drawable-ресурсы и код `DashboardFragment`.
- Не публиковать v1.0.6 без отдельного разрешения.

## Review Focus

- Размер иконок может откатиться при будущих правках layout: проверка 40dp/14sp в `check_ui_polish.py`.
- Иконки могут наехать на текстовое поле датчика: замер bounds на API 34/35, иконка ниже `value_Element*` без перекрытия.
- Иконки могут выйти за пределы бокового циферблата: замер bounds внутри `constraintClockLeft/Right`.
- Две иконки в левом циферблате могут слипнуться: замер зазора между `icon_Element1` и `icon_Element3`.
- Изменение background drawable может вызвать краш при рендере: скан logcat на `FATAL EXCEPTION` и `ClassCastException`.

---

### Task 1: Увеличение иконок и защита от регресса

**Files:**
- Modify: `app/src/main/res/layout/layout_dashboard_gauges.xml` (блоки `icon_Element1..4`)
- Modify: `scripts/check_ui_polish.py`
- Create: `docs/superpowers/specs/2026-12-01-small-sensor-icons-size-design.md` (уже записан по дизайну)
- Create: `docs/superpowers/plans/2026-12-01-small-sensor-icons-size.md` (этот план)

**Interfaces:**
- Consumes: существующие id `icon_Element1..4`, `value_Element1..4`, `constraintClockLeft/Right`.
- Produces: иконки 40dp/14sp, проверка в `check_ui_polish.py`, зелёные гейты и смоук на двух AVD.

- [ ] **Step 1: Создать ветку от master**

```bash
git checkout -b fix/sensor-icon-size master
git status --porcelain
```

Ожидаемо: чистое дерево, ветка `fix/sensor-icon-size`.

- [ ] **Step 2: Добавить падающую проверку в `scripts/check_ui_polish.py`**

Для каждого `icon_Element1..4` проверить `android:layout_width == "40dp"`, `android:layout_height == "40dp"`, `android:textSize == "14sp"`. Сообщение об ошибке должно содержать id элемента.

- [ ] **Step 3: Убедиться, что проверка падает**

Запуск: `python scripts/check_ui_polish.py`
Ожидаемо: FAIL с упоминанием `icon_Element1` и текущих `32dp/12sp`.

- [ ] **Step 4: Внести правку в layout**

У четырёх `TextView` `icon_Element1..4` заменить `32dp/32dp/12sp` на `40dp/40dp/14sp`. Остальные атрибуты не трогать.

- [ ] **Step 5: Убедиться, что проверка проходит**

Запуск: `python scripts/check_ui_polish.py`
Ожидаемо: PASS, включая прежние проверки верхней строки и `constraintClock*`.

- [ ] **Step 6: Полные гейты**

```bash
gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease :app:lintDebug --rerun-tasks --no-daemon --console=plain
python scripts/check_i18n.py
git diff --check
```

Ожидаемо: BUILD SUCCESSFUL exit 0, 15/15 тестов, lint 0, i18n 100%, diff-check 0.

- [ ] **Step 7: Смоук на API 34 и API 35**

Собрать release APK, установить на `aa-dhu-test` и `iptv-test`, открыть «Экран Coolwalk» → «Живой экран авто», снять `uiautomator dump`, измерить bounds `icon_Element1..4`, `value_Element1..4` и `constraintClockLeft/Right/Center`. Ожидаемо: иконки внутри своих циферблатов, без перекрытия значений и центрального циферблата, зазор между `icon_Element1` и `icon_Element3` положительный, `FATAL_EXCEPTION=0`, `ClassCastException=0`.

- [ ] **Step 8: Commit**

```bash
git add app/src/main/res/layout/layout_dashboard_gauges.xml scripts/check_ui_polish.py docs/superpowers/specs/2026-12-01-small-sensor-icons-size-design.md docs/superpowers/plans/2026-12-01-small-sensor-icons-size.md
git commit -m "feat: увеличить четыре иконки датчиков до 40dp/14sp"
```

Публикацию и merge не выполнять без отдельного разрешения.
