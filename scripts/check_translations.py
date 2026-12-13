"""Check the string resources for the languages offered by TouchLock."""

from collections import Counter
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET


RES = Path(__file__).resolve().parents[1] / "app/src/main/res"
FORMAT = re.compile(r"%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[A-Za-z%]")


def load_strings(folder):
    path = RES / folder / "strings.xml"
    entries = {}
    seen = set()
    for node in ET.parse(path).getroot().findall("string"):
        key = node.attrib["name"]
        if key in seen:
            raise ValueError(f"{path}: duplicate string {key}")
        seen.add(key)
        if node.get("translatable") == "false":
            continue
        text = "".join(node.itertext()).strip()
        if not text:
            raise ValueError(f"{path}: empty string {key}")
        entries[key] = Counter(FORMAT.findall(text)) if node.get("formatted") != "false" else Counter()
    return entries


def main():
    base = load_strings("values")
    errors = []
    for folder in ("values-iw", "values-hi", "values-ru"):
        translated = load_strings(folder)
        for key in sorted(base.keys() - translated.keys()):
            errors.append(f"{folder}: missing {key}")
        for key in sorted(translated.keys() - base.keys()):
            errors.append(f"{folder}: extra {key}")
        for key in sorted(base.keys() & translated.keys()):
            if base[key] != translated[key]:
                errors.append(f"{folder}: format placeholders differ in {key}")
    if errors:
        print("\n".join(errors), file=sys.stderr)
        return 1
    print(f"{len(base)} strings match across the default language and 3 translations")
    return 0


if __name__ == "__main__":
    sys.exit(main())
