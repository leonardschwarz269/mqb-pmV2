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

    if errors:
        print("UI POLISH CHECK FAILED:")
        for e in errors:
            print(" -", e)
        sys.exit(1)
    print("UI POLISH CHECK PASSED: top row 18/17sp, label 'Масло КПП' / 'Gearbox oil'")


if __name__ == "__main__":
    main()
