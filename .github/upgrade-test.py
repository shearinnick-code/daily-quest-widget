"""Updates the app over an older build while its widget is on the real home screen, then taps it.

Usage: upgrade-test.py OLD_APK NEW_APK
"""
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET

PACKAGE = "com.shearinnick.dailyquest.debug"
OLD, NEW = sys.argv[1:3]
failures = []


def adb(*args):
    done = subprocess.run(["adb", *args], capture_output=True, text=True, errors="replace")
    return done.stdout + done.stderr


def nodes():
    """Everything on screen as (label, center x, center y, checked)."""
    adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
    text = adb("exec-out", "cat", "/sdcard/ui.xml")
    try:
        root = ET.fromstring(text[text.index("<?xml"):])
    except (ValueError, ET.ParseError):
        return []
    found = []
    for node in root.iter("node"):
        label = node.get("text") or node.get("content-desc")
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", node.get("bounds")))
        if label:
            found.append((label, (x1 + x2) // 2, (y1 + y2) // 2, node.get("checked")))
    return found


def wait(part, seconds=40):
    end = time.time() + seconds
    while time.time() < end:
        for node in nodes():
            if part.lower() in node[0].lower():
                return node
        time.sleep(1)
    return None


def expect(step, part, seconds=40):
    node = wait(part, seconds)
    print(("ok    " if node else "FAIL  ") + step + ": " + part, flush=True)
    if not node:
        failures.append(step)
        print("      on screen:", [(n[0], n[3]) for n in nodes()], flush=True)
    return node


def tap(node):
    if node:
        adb("shell", "input", "tap", str(node[1]), str(node[2]))


def open_app():
    adb("shell", "am", "start", "-W", "-n", PACKAGE + "/com.shearinnick.dailyquest.MainActivity")


def home():
    adb("shell", "input", "keyevent", "KEYCODE_HOME")
    time.sleep(3)


adb("logcat", "-G", "8M")
print(adb("install", "-r", OLD))
open_app()
time.sleep(5)
for _ in range(4):
    adb("shell", "input", "swipe", "500", "1800", "500", "500", "300")
tap(expect("find the add button", "Add widget to home screen", 20))
time.sleep(3)
print("pin dialog:", [n[0] for n in nodes()])
for name in ("Add to home screen", "Add automatically", "Add"):
    button = next((n for n in nodes() if n[0].lower() == name.lower()), None)
    if button:
        tap(button)
        break
time.sleep(3)
home()
expect("old widget", "Step 0 of 15")
tap(wait("Walk 10 minutes"))
expect("old tap", "Step 1 of 15")

adb("logcat", "-c")
print("UPDATE", adb("install", "-r", NEW))
time.sleep(20)
print("after update:", [(n[0], n[3]) for n in nodes()])
expect("new layout without opening the app", "Lv 1")
tap(wait("Read 5 pages"))
expect("tap after update", "Step 2 of 15")
tap(wait("Climber at step"))
expect("character sheet", "STR 1")
tap(wait("Your climber"))
expect("back to the mountain", "Step")

open_app()
time.sleep(5)
print("app:", [n[0] for n in nodes()])
home()
expect("after opening the app", "Lv 1")
before = [(n[0], n[3]) for n in nodes()]
tap(wait("Drink water"))
expect("tap after opening the app", "Step 3 of 15")

# Android limits background work for apps that are used less, but only on battery.
adb("shell", "dumpsys", "battery", "unplug")
steps = 3
for bucket in ("active", "frequent", "rare", "restricted"):
    print(adb("shell", "am", "set-standby-bucket", PACKAGE, bucket).strip())
    for _ in range(2):
        steps = 2 if steps == 3 else 3
        started = time.time()
        tap(wait("Drink water"))
        expect(bucket + " tap", "Step %d of 15" % steps, 45)
        print("      %.0f seconds, bucket now %s" % (
            time.time() - started, adb("shell", "am", "get-standby-bucket", PACKAGE).strip()), flush=True)
        # Let the widget's background session end, so the next tap has to start one.
        time.sleep(60)
    tap(wait("Climber at step"))
    expect(bucket + " character sheet", "STR 1", 45)
    tap(wait("Your climber"))
    expect(bucket + " mountain", "Climber at step", 45)
open_app()
time.sleep(5)
print("app at the end:", [n[0] for n in nodes()])

if failures:
    print("before last tap:", before)
    log = adb("logcat", "-d")
    keep = r"AndroidRuntime|Glance|WM-|JobScheduler|QuotaController|AppWidget|dailyquest|RemoteViews|ANR"
    lines = [line for line in log.splitlines() if re.search(keep, line)]
    print("\n".join(line[:260] for line in lines[:220]))
print("FAILURES:", failures)
sys.exit(bool(failures))
