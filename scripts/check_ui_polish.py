"""Проверка правок UI v1.0.3: размер верхней строки и подпись датчика."""
import os
import sys
import xml.etree.ElementTree as ET

RES = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
                   "app", "src", "main", "res")
ANDROID = "{http://schemas.android.com/apk/res/android}"


def strings(path):
    root = ET.parse(path).getroot()
    return {e.attrib["name"]: "".join(e.itertext())
            for e in root.findall("string")}


def main():
    errors = []
    layout = ET.parse(os.path.join(RES, "layout", "fragment_dashboard.xml")).getroot()
    sizes = {}
    for tv in layout.iter("TextView"):
        key = tv.attrib.get(f"{ANDROID}id", "").split("/")[-1]
        if key:
            sizes[key] = tv.attrib.get(f"{ANDROID}textSize")
    for key, expected in (
        ("textTitleElementLeft", "18sp"),
        ("textTitleElement", "18sp"),
        ("textTitleElementRight", "18sp"),
        ("textTitleNavDistance", "17sp"),
        ("textTitleNavTime", "17sp"),
    ):
        actual = sizes.get(key)
        if actual != expected:
            errors.append(f"{key}: textSize={actual}, expected {expected}")

    en = strings(os.path.join(RES, "values", "strings_v2.xml"))
    ru = strings(os.path.join(RES, "values-ru", "strings_v2.xml"))
    en_label = en.get("label_dsg_short", "")
    ru_label = ru.get("label_dsg_short", "")
    if "DSG" in en_label or en_label != "Gearbox oil":
        errors.append(f"EN label_dsg_short={en_label!r}")
    if ru_label != "Масло КПП" or "DSG" in ru_label:
        errors.append(f"RU label_dsg_short={ru_label!r}")

    ru_strings = strings(os.path.join(RES, "values-ru", "strings.xml"))
    full = ru_strings.get("element_gearboxOilTemperature", "")
    if "(DSG)" in full or "DSG" in full:
        errors.append(f"RU element_gearboxOilTemperature={full!r}")

    gauges = ET.parse(os.path.join(RES, "layout", "layout_dashboard_gauges.xml")).getroot()
    for n in range(1, 5):
        key = f"value_Element{n}"
        tv = None
        for node in gauges.iter("TextView"):
            if node.attrib.get(f"{ANDROID}id", "").endswith(key):
                tv = node
                break
        if tv is None:
            errors.append(f"{key}: not found")
            continue
        if tv.attrib.get(f"{ANDROID}layout_width") != "96dp":
            errors.append(f"{key}: layout_width={tv.attrib.get(f'{ANDROID}layout_width')}")
        if tv.attrib.get(f"{ANDROID}textSize") != "13sp":
            errors.append(f"{key}: textSize={tv.attrib.get(f'{ANDROID}textSize')}")
        if tv.attrib.get(f"{ANDROID}maxLines") != "1":
            errors.append(f"{key}: maxLines missing")
        if tv.attrib.get(f"{ANDROID}ellipsize") != "end":
            errors.append(f"{key}: ellipsize missing")

    for n in range(1, 5):
        key = f"icon_Element{n}"
        tv = None
        for node in gauges.iter("TextView"):
            if node.attrib.get(f"{ANDROID}id", "").endswith(key):
                tv = node
                break
        if tv is None:
            errors.append(f"{key}: not found")
            continue
        for attr, expected in (("layout_width", "52dp"),
                               ("layout_height", "52dp"),
                               ("textSize", "14sp")):
            actual = tv.attrib.get(f"{ANDROID}{attr}")
            if actual != expected:
                errors.append(f"{key}: {attr}={actual}, expected {expected}")

    for key in ("icon_ClockLeft", "icon_ClockCenter", "icon_ClockRight"):
        tv = None
        for node in gauges.iter("TextView"):
            if node.attrib.get(f"{ANDROID}id", "").endswith(key):
                tv = node
                break
        if tv is None:
            errors.append(f"{key}: not found")
            continue
        for attr in ("layout_width", "layout_height"):
            actual = tv.attrib.get(f"{ANDROID}{attr}")
            if actual != "40dp":
                errors.append(f"{key}: {attr}={actual}, expected 40dp")

    for key in ("titleIcon1", "titleIcon2", "titleIcon3", "titleIcon4"):
        tv = None
        for node in layout.iter("TextView"):
            if node.attrib.get(f"{ANDROID}id", "").endswith(key):
                tv = node
                break
        if tv is None:
            errors.append(f"{key}: not found")
            continue
        for attr in ("layout_width", "layout_height"):
            actual = tv.attrib.get(f"{ANDROID}{attr}")
            if actual != "40dp":
                errors.append(f"{key}: {attr}={actual}, expected 40dp")

    app_ns = "{http://schemas.android.com/apk/res-auto}"
    for clock in ("constraintClockLeft", "constraintClockCenter", "constraintClockRight"):
        for node in gauges.iter("androidx.constraintlayout.widget.ConstraintLayout"):
            if node.attrib.get(f"{ANDROID}id", "").endswith(clock):
                if node.attrib.get(f"{ANDROID}layout_marginStart") or node.attrib.get(f"{ANDROID}layout_marginEnd"):
                    errors.append(f"{clock}: main gauge margin added, would shrink gauge")
                expected_pct = "0.34" if clock == "constraintClockCenter" else "0.32"
                if node.attrib.get(f"{app_ns}layout_constraintWidth_percent") != expected_pct:
                    errors.append(f"{clock}: width_percent changed")

    # Classic SpeedView: readouts are bigger than 18sp, unit smaller but readable,
    # main scale slightly reduced, icons keep room. `sv_speedTextSize` is not `icon_Element*`.
    for key in ("dial_Left", "dial_Center", "dial_Right"):
        tv = None
        for node in gauges.iter():
            if node.attrib.get(f"{ANDROID}id", "").endswith(key):
                tv = node
                break
        if tv is None:
            errors.append(f"{key}: not found")
            continue
        speed_text_padding = "10dp" if key in ("dial_Left", "dial_Right") else "14dp"
        for attr, expected in ((f"{app_ns}sv_speedTextSize", "22sp"),
                               (f"{app_ns}sv_unitTextSize", "14sp"),
                               (f"{app_ns}sv_speedTextPadding", speed_text_padding),
                               (f"{app_ns}sv_unitSpeedInterval", "2dp"),
                               (f"{ANDROID}padding", "16dp"),
                               (f"{app_ns}layout_constraintDimensionRatio", "1:1")):
            actual = tv.attrib.get(attr)
            if actual != expected:
                errors.append(f"{key}: {attr.split('}')[-1]}={actual}, expected {expected}")

        if key in ("dial_Left", "dial_Right"):
            for attr, expected in ((f"{app_ns}sv_speedTextPosition", "CENTER"),
                                   (f"{app_ns}sv_unitUnderSpeedText", "true")):
                actual = tv.attrib.get(attr)
                if actual != expected:
                    errors.append(f"{key}: {attr.split('}')[-1]}={actual}, expected {expected}")

    base = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    arrays = ET.parse(os.path.join(RES, "values", "arrays.xml")).getroot()
    small_values = []
    for arr in arrays.findall("string-array"):
        if arr.attrib.get("name") == "TextDataElementsValues":
            small_values = [i.text for i in arr.findall("item")]
    src = open(os.path.join(base, "app", "src", "main", "java", "com", "mqbcoding",
                            "stats", "DashboardFragment.java"), encoding="utf-8").read()
    import re
    body = src[src.index("private void updateElement"):]
    cases = set(re.findall(r'case "([^"]+)"', body))
    if 'turnMinMaxTextViewsEnabled(boolean enabled)' not in src or 'enabled && !mModernGaugesActive' not in src:
        errors.append("maxValuesActive must not re-show textMax* in modern gauges")
    if "params.width = 40;" in src:
        errors.append("params.width=40px: icon width must use dp, not raw pixels")
    if "Math.round(48 * getResources().getDisplayMetrics().density)" in src:
        errors.append("setupClock icon width 48dp conflicts with 40dp small icons")
    for value in small_values:
        if value not in cases:
            errors.append(f"small sensor value not rendered: {value}")

    if errors:
        print("UI POLISH CHECK FAILED:")
        for e in errors:
            print(" -", e)
        sys.exit(1)
    print("UI POLISH CHECK PASSED: top row 18/17sp, label 'Масло КПП' / 'Gearbox oil'")


if __name__ == "__main__":
    main()
