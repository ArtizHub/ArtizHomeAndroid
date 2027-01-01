#!/usr/bin/env python3
#
# SPDX-FileCopyrightText: 2026 Nextcloud GmbH and Nextcloud contributors
# SPDX-License-Identifier: AGPL-3.0-or-later
#
"""Checks that every translatable string has a translation in each locale."""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ElementTree
from pathlib import Path

RES_DIR = Path(__file__).resolve().parent.parent / "app/src/main/res"
BASE_STRINGS = RES_DIR / "values/strings.xml"
TARGET_LOCALES = ("ru",)
FORMAT_SPECIFIER = re.compile(r"%(?:\d+\$)?[sdf]")
REQUIRED_PLURAL_QUANTITIES = {
    "ru": {"one", "few", "many", "other"},
}
DEFAULT_PLURAL_QUANTITIES = {"one", "other"}


def load_strings(path: Path) -> dict[str, ElementTree.Element]:
    root = ElementTree.parse(path).getroot()

    return {
        element.get("name"): element
        for element in root
        if element.get("name") and element.get("translatable") != "false"
    }


def find_missing_keys(base: dict[str, ElementTree.Element], target: dict[str, ElementTree.Element]) -> list[str]:
    return [key for key in base if key not in target]


def find_format_mismatches(
    base: dict[str, ElementTree.Element], target: dict[str, ElementTree.Element]
) -> list[str]:
    mismatches = []

    for key, base_element in base.items():
        target_element = target.get(key)
        if target_element is None or base_element.tag != "string" or target_element.tag != "string":
            continue

        base_specifiers = sorted(FORMAT_SPECIFIER.findall(base_element.text or ""))
        target_specifiers = sorted(FORMAT_SPECIFIER.findall(target_element.text or ""))
        if base_specifiers != target_specifiers:
            mismatches.append(f"{key}: expected {base_specifiers}, got {target_specifiers}")

    return mismatches


def find_plural_gaps(
    locale: str, base: dict[str, ElementTree.Element], target: dict[str, ElementTree.Element]
) -> list[str]:
    required = REQUIRED_PLURAL_QUANTITIES.get(locale, DEFAULT_PLURAL_QUANTITIES)
    gaps = []

    for key, base_element in base.items():
        target_element = target.get(key)
        if target_element is None or base_element.tag != "plurals":
            continue

        quantities = {item.get("quantity") for item in target_element}
        missing = required - quantities
        if missing:
            gaps.append(f"{key}: missing {sorted(missing)}")

    return gaps


def find_stale_keys(base: dict[str, ElementTree.Element], target: dict[str, ElementTree.Element]) -> list[str]:
    return [key for key in target if key not in base]


def check_locale(locale: str, base: dict[str, ElementTree.Element]) -> list[str]:
    target = load_strings(RES_DIR / f"values-{locale}/strings.xml")
    errors = []

    missing = find_missing_keys(base, target)
    if missing:
        errors.append(f"{len(missing)} untranslated strings: {', '.join(sorted(missing))}")

    format_mismatches = find_format_mismatches(base, target)
    if format_mismatches:
        errors.append("format specifiers differ:\n  " + "\n  ".join(format_mismatches))

    plural_gaps = find_plural_gaps(locale, base, target)
    if plural_gaps:
        errors.append("plurals are incomplete:\n  " + "\n  ".join(plural_gaps))

    stale = find_stale_keys(base, target)
    if stale:
        print(f"WARNING values-{locale}: {len(stale)} strings no longer exist in values")

    print(f"values-{locale}: {len(target)} strings checked")

    return errors


def main() -> int:
    base = load_strings(BASE_STRINGS)
    failed = False

    for locale in TARGET_LOCALES:
        errors = check_locale(locale, base)
        for error in errors:
            print(f"ERROR values-{locale}: {error}", file=sys.stderr)
        failed = failed or bool(errors)

    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
