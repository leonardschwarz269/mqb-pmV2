import os
import re
import sys
import xml.etree.ElementTree as ET

RES_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "app", "src", "main", "res"
)

KNOWN_BAD_TYPOS = [
    "Ценатральный",
    "знаечени",
    "черещ",
    "уголе",
    "Элемената",
    "об. мин",
    "не доступна",
]

PLACEHOLDER_RE = re.compile(r"%(?:\d+\$)?[-+# 0,(]*(?:\d+)?(?:\.\d+)?[sdfx]")


def load_strings(path):
    tree = ET.parse(path)
    out = {}
    for elem in tree.getroot().findall("string"):
        if elem.attrib.get("translatable") == "false":
            continue
        name = elem.attrib["name"]
        out[name] = "".join(elem.itertext())
    return out


def main():
    errors = []
    for fname in ("strings.xml", "strings_v2.xml"):
        en_path = os.path.join(RES_DIR, "values", fname)
        ru_path = os.path.join(RES_DIR, "values-ru", fname)
        en = load_strings(en_path)
        ru = load_strings(ru_path)

        missing = [k for k in en if k not in ru]
        if missing:
            errors.append(f"{fname}: missing in values-ru ({len(missing)}): {missing[:10]}")

        for k, en_val in en.items():
            if k not in ru:
                continue
            ru_val = ru[k]
            en_ph = PLACEHOLDER_RE.findall(en_val)
            ru_ph = PLACEHOLDER_RE.findall(ru_val)
            if en_ph != ru_ph:
                errors.append(f"{fname}:{k}: placeholder mismatch EN={en_ph} vs RU={ru_ph}")
            for typo in KNOWN_BAD_TYPOS:
                if typo in ru_val:
                    errors.append(f"{fname}:{k}: typo found: {typo!r}")

        print(f"{fname}: EN={len(en)}, RU={len(ru)}, missing={len(missing)}")

    # Validate arrays.xml XML syntax & Themes length parity
    arr_tree = ET.parse(os.path.join(RES_DIR, "values", "arrays.xml")).getroot()
    arrays = {el.attrib["name"]: el.findall("item") for el in arr_tree}
    te = len(arrays.get("ThemesEntries", []))
    tv = len(arrays.get("Themes", []))
    tt = len(arrays.get("ThemesThumbs", []))
    if not (te == tv == tt and te > 0):
        errors.append(f"arrays.xml Themes length mismatch: Entries={te}, Values={tv}, Thumbs={tt}")
    else:
        print(f"arrays.xml Themes parity OK: {te} items")

    if errors:
        print("ERRORS:")
        for e in errors:
            print(" -", e)
        sys.exit(1)
    print("i18n CHECK PASSED: 100% RU parity, valid XML, 0 typos.")


if __name__ == "__main__":
    main()
