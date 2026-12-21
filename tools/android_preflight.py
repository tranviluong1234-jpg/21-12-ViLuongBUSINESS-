#!/usr/bin/env python3
"""Static preflight checks for the VĨ LƯƠNG BUSINESS Android wrapper."""
from pathlib import Path
import json
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
errors = []

def fail(message):
    errors.append(message)
    print(f"::error::{message}")

# Clean the known obsolete resource before validating/building. Older GitHub
# repository contents can retain this file when a ZIP is uploaded over an
# existing tree; it is not part of the current source and is never needed.
android_root = ROOT / "android"
removed_legacy = []
if android_root.exists():
    for legacy in android_root.rglob("notification_listener_config.xml"):
        try:
            legacy.unlink()
            removed_legacy.append(str(legacy.relative_to(ROOT)))
        except OSError as exc:
            fail(f"Cannot remove obsolete notification listener resource {legacy}: {exc}")
if removed_legacy:
    for name in removed_legacy:
        print(f"::notice::Removed stale legacy Android resource: {name}")
else:
    print("Legacy notification listener resource cleanup: nothing to remove.")

# Required source files.
required = [
    "index.html", "public/vl-native.js", "package.json", "bun.lock",
    "android/settings.gradle", "android/build.gradle", "android/app/build.gradle",
    "android/app/src/main/AndroidManifest.xml",
    "android/app/src/main/java/com/viluong/ai/business/MainActivity.java",
    "android/app/src/main/java/com/viluong/ai/business/NotificationReaderService.java",
    "android/app/src/main/java/com/viluong/ai/business/MediaPlaybackService.java",
]
for rel in required:
    if not (ROOT / rel).is_file():
        fail(f"Missing required project file: {rel}")

# Parse structured files and Android resources.
for path in ROOT.rglob("*.xml"):
    if any(part in {"build", ".gradle"} for part in path.parts):
        continue
    try:
        ET.parse(path)
    except Exception as exc:
        fail(f"Invalid XML {path.relative_to(ROOT)}: {exc}")

for rel in ("package.json", "tsconfig.json", "metadata.json"):
    path = ROOT / rel
    if path.exists():
        try:
            json.loads(path.read_text(encoding="utf-8"))
        except Exception as exc:
            fail(f"Invalid JSON {rel}: {exc}")

manifest_path = ROOT / "android/app/src/main/AndroidManifest.xml"
if manifest_path.exists():
    manifest = manifest_path.read_text(encoding="utf-8")
    for token in (
        'android:name=".NotificationReaderService"',
        'android.permission.BIND_NOTIFICATION_LISTENER_SERVICE',
        'android:name=".MediaPlaybackService"',
        'android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK',
    ):
        if token not in manifest:
            fail(f"AndroidManifest.xml missing required declaration: {token}")
    if "notificationFilter" in manifest:
        fail("Obsolete notificationFilter attribute remains in AndroidManifest.xml")

# The old invalid resource must never return.
for path in (ROOT / "android").rglob("*.xml"):
    content = path.read_text(encoding="utf-8", errors="replace")
    if "android:notificationFilter" in content:
        fail(f"Obsolete android:notificationFilter found in {path.relative_to(ROOT)}")
for path in (ROOT / "android").rglob("notification_listener_config.xml"):
    fail(f"Obsolete notification_listener_config.xml still exists: {path.relative_to(ROOT)}")

# Validate the two previously failing Java declarations.
notification_java = ROOT / "android/app/src/main/java/com/viluong/ai/business/NotificationReaderService.java"
if notification_java.exists():
    content = notification_java.read_text(encoding="utf-8")
    if "import android.service.notification.NotificationListenerService;" not in content:
        fail("NotificationReaderService.java has the wrong NotificationListenerService import")
    if "import android.app.NotificationListenerService;" in content:
        fail("NotificationReaderService.java still imports NotificationListenerService from android.app")
    if "extends NotificationListenerService" not in content:
        fail("NotificationReaderService.java does not extend NotificationListenerService")

main_java = ROOT / "android/app/src/main/java/com/viluong/ai/business/MainActivity.java"
if main_java.exists():
    content = main_java.read_text(encoding="utf-8")
    if "Settings.ACTION_TETHER_SETTINGS" in content:
        fail("MainActivity.java still references the nonexistent ACTION_TETHER_SETTINGS")
    if "Settings.ACTION_WIRELESS_SETTINGS" not in content:
        fail("MainActivity.java is missing the supported wireless settings action")

# Every bridge method called by the JavaScript adapter must have a native dispatcher case.
bridge_js = ROOT / "public/vl-native.js"
if bridge_js.exists() and main_java.exists():
    js = bridge_js.read_text(encoding="utf-8")
    java = main_java.read_text(encoding="utf-8")
    js_methods = set(re.findall(r"sendNative\('([^']+)'", js))
    java_cases = set(re.findall(r'case "([^"]+)":', java))
    missing = sorted(js_methods - java_cases)
    if missing:
        fail("Native bridge methods missing in MainActivity dispatcher: " + ", ".join(missing))

# Keep the original Preview HTML as the app entry point.
html = ROOT / "index.html"
if html.exists() and '<script src="./vl-native.js"></script>' not in html.read_text(encoding="utf-8"):
    fail("index.html does not load public/vl-native.js")

if errors:
    print(f"Preflight FAILED: {len(errors)} issue(s).")
    sys.exit(1)
print("Preflight passed: Android manifest/resources, native bridge mapping, and required source files.")
