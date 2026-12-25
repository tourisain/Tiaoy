#!/usr/bin/env python3
"""Bump Tiaoy's Android versionCode and semantic versionName.

Usage: bump_version.py [none|patch|minor|major]
  none   keep the current version (used for the first release)
  patch  1.0.0 -> 1.0.1, code +1   (default)
  minor  1.0.0 -> 1.1.0, code +1
  major  1.0.0 -> 2.0.0, code +1
"""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
VERSION_FILE = ROOT / "version.properties"


def read_properties() -> dict[str, str]:
    values: dict[str, str] = {}
    for line in VERSION_FILE.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        key, _, value = line.partition("=")
        values[key.strip()] = value.strip()
    return values


def main() -> int:
    mode = (sys.argv[1] if len(sys.argv) > 1 else "patch").lower()
    if mode not in {"none", "patch", "minor", "major"}:
        print(f"unknown bump mode: {mode}", file=sys.stderr)
        return 2

    values = read_properties()
    code = int(values.get("VERSION_CODE", "1"))
    name = values.get("VERSION_NAME", "1.0.0")
    parts = name.split(".")
    while len(parts) < 3:
        parts.append("0")
    major, minor, patch = (int(part) for part in parts[:3])

    if mode == "major":
        major, minor, patch = major + 1, 0, 0
    elif mode == "minor":
        minor, patch = minor + 1, 0
    elif mode == "patch":
        patch += 1

    if mode != "none":
        code += 1

    new_name = f"{major}.{minor}.{patch}"
    VERSION_FILE.write_text(
        f"VERSION_CODE={code}\nVERSION_NAME={new_name}\n",
        encoding="utf-8",
    )
    print(f"VERSION_CODE={code}")
    print(f"VERSION_NAME={new_name}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())