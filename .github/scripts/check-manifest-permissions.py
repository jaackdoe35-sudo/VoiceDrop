#!/usr/bin/env python3
"""Enforce VoiceDrop's exact merged Android manifest permission allowlist."""

from __future__ import annotations

import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID_NS = "http://schemas.android.com/apk/res/android"
ANDROID_NAME = f"{{{ANDROID_NS}}}name"

# ACCESS_NETWORK_STATE does not grant Internet access; Media3 uses it to observe
# connectivity. The generated receiver permission is app-scoped and signature-level.
ALLOWED_PERMISSIONS = {
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
    "android.permission.WAKE_LOCK",
    "com.jaackdoe.voicedrop.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION",
}
REQUIRED_PERMISSIONS = {
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK",
    "android.permission.WAKE_LOCK",
}
PERMISSION_TAGS = {
    "uses-permission",
    "uses-permission-sdk-23",
    "uses-permission-sdk-m",
}


def declared_permissions(manifest_path: Path) -> set[str]:
    root = ET.parse(manifest_path).getroot()
    return {
        name
        for element in root
        if element.tag in PERMISSION_TAGS
        if (name := element.attrib.get(ANDROID_NAME))
    }


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: check-manifest-permissions.py <merged-manifest>", file=sys.stderr)
        return 2

    manifest_path = Path(sys.argv[1])
    if not manifest_path.is_file():
        print(f"Manifest not found: {manifest_path}", file=sys.stderr)
        return 2

    try:
        permissions = declared_permissions(manifest_path)
    except (ET.ParseError, OSError) as error:
        print(f"Cannot parse merged manifest: {error}", file=sys.stderr)
        return 2

    unexpected = sorted(permissions - ALLOWED_PERMISSIONS)
    missing = sorted(REQUIRED_PERMISSIONS - permissions)
    if unexpected:
        print("FAIL: unapproved Android permissions:")
        for permission in unexpected:
            print(f"  - {permission}")
    if missing:
        print("FAIL: required playback permissions are missing:")
        for permission in missing:
            print(f"  - {permission}")
    if unexpected or missing:
        return 1

    print("PASS: merged manifest contains only approved permissions.")
    for permission in sorted(permissions):
        print(f"  - {permission}")
    print("INTERNET and broad storage/media permissions are not allowed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
