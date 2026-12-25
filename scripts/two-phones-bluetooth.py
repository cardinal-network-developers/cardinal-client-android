#!/usr/bin/env python3
"""Two phones and Bluetooth alone (`carriers/ble.md`): two emulators, each
with its own network behind its own NAT, so neither can reach the other
over IP. The emulator's netsim gives them one Bluetooth air. Ana invites Bo
with an address that leads nowhere; Bo finds her by the invitation's tag;
they write; both services restart, and they find each other by their
trusted contacts' tags; Bo's Bluetooth restarts, and they find each other
again. Then Bo's phone starts again on nothing and is
added to Ana's devices over Bluetooth alone (CPace on an L2CAP channel):
its window shows the code, Ana types it as an admin's, and before it
joins the new phone says it will join as an admin.

Touches nothing of a person's own: the emulators run read-only, from the
AVD named by AVD (Medium_Phone_API_36), on ports 5580 and 5582, apart from the 5554 other drives use.
One run at a time: a second refuses while one goes, or while emulators on
those ports are left from another, since adb would give it the other's
phones (it then reinstalled the app under the first run, which saw "They
stopped answering"). Stopped by a signal, a run still stops its emulators.

Where the first meeting breaks it is tried again, up to three times, and the
last line says how many it took ("all passed; the first meeting took 2 tries").

    APK=app/build/outputs/apk/debug/app-debug.apk scripts/two-phones-bluetooth.py
"""

import fcntl
import json
import os
import re
import signal
import subprocess
import sys
import threading
import time
from pathlib import Path

import cardinal_api
import drive

SDK = Path(os.environ.get("ANDROID_SDK_ROOT", Path.home() / "Android/Sdk"))
AVD = os.environ.get("AVD", "Medium_Phone_API_36")
APK = os.environ.get("APK", "app/build/outputs/apk/debug/app-debug.apk")
PACKAGE = drive.PACKAGE
ACTIVITY = f"{PACKAGE}/{drive.CLASSES}.MainActivity"
ROOT = Path(os.environ.get("ROOT", Path.home() / "night/two-phones"))
PERMISSIONS = [
    "android.permission.BLUETOOTH_SCAN",
    "android.permission.BLUETOOTH_ADVERTISE",
    "android.permission.BLUETOOTH_CONNECT",
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.RECORD_AUDIO",
]
failures = []
# What went wrong on the way to a check that passed: said at the end too.
notes = []
# How often Bo takes up the invitation before that has failed.
TRIES = 3


def check(what, ok, more=""):
    print(("ok   " if ok else "FAIL ") + what + (f": {more}" if more and not ok else ""), flush=True)
    if not ok:
        failures.append(what)


def until(f, what, secs):
    end = time.time() + secs
    while time.time() < end:
        try:
            v = f()
            if v:
                return v
        except Exception:
            pass
        time.sleep(1)
    print(f"timed out: {what}", flush=True)
    return None


class Phone:
    def __init__(self, name, port):
        self.name, self.port, self.serial = name, port, f"emulator-{port}"

    def adb(self, *args, timeout=60):
        r = subprocess.run(["adb", "-s", self.serial, *map(str, args)], capture_output=True, timeout=timeout)
        return r.stdout.decode(errors="replace")

    def start(self):
        log = open(ROOT / f"emu-{self.name}.log", "wb")
        self.proc = subprocess.Popen(
            [str(SDK / "emulator/emulator"), "-avd", AVD, "-port", str(self.port), "-no-window", "-no-audio",
             "-no-boot-anim", "-gpu", "swiftshader_indirect", "-read-only", "-no-snapshot", "-no-metrics",
             "-camera-front", "emulated", "-camera-back", "emulated",
             "-memory", "3072", "-cores", "3"],
            stdout=log, stderr=subprocess.STDOUT,
            env={**os.environ, "ANDROID_SDK_ROOT": str(SDK), "ANDROID_HOME": str(SDK)})

    def ask(self, req, wait=3):
        return cardinal_api.ask_phone(self.adb, PACKAGE, req, wait, lambda out: None)

    def log(self):
        return self.adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log")

    def screen(self):
        """The window's texts and where they are, from uiautomator."""
        self.adb("shell", "uiautomator", "dump", "/sdcard/window.xml")
        xml = self.adb("exec-out", "cat", "/sdcard/window.xml")
        found = []
        for m in re.finditer(r'<node [^>]*?text="([^"]*)"[^>]*?content-desc="([^"]*)"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
            t, d, x1, y1, x2, y2 = m.groups()
            found.append((t.replace("&apos;", "'").replace("&amp;", "&"), d, (int(x1) + int(x2)) // 2, (int(y1) + int(y2)) // 2))
        return found

    def says(self, words):
        return any(words in t or words in d for t, d, _, _ in self.screen())

    def tap(self, words, secs=30):
        def at():
            return next(((x, y) for t, d, x, y in self.screen() if words in (t, d)), None)
        xy = until(at, f"{self.name}: {words}", secs)
        if xy:
            self.adb("shell", "input", "tap", *xy)
        return bool(xy)

    def stop(self):
        self.adb("emu", "kill")
        try:
            self.proc.wait(30)
        except subprocess.TimeoutExpired:
            self.proc.terminate()


def setup(p, name):
    words = p.ask({"cmd": "setup-begin"})
    answers = [words["words"][i] for i in words["ask"]]
    r = p.ask({"cmd": "setup-finish", "answers": answers, "name": name, "device": f"{name}'s phone"}, wait=10)
    check(f"{name} is set up", r.get("ok") is True, str(r))


def bluetooth_restarts(ana, bo):
    """Bo's Bluetooth goes off and on again, as when the phone's stack
    restarts after a crash (which the emulator's does now and then): the
    listening channel and the scan go with it, the app starts the radio
    again, and the two find each other once more."""
    bo.adb("shell", "cmd", "bluetooth_manager", "disable")
    gone = until(lambda: bo.ask({"cmd": "bluetooth"}).get("on") is False, "bo's radio off", 30)
    check("Bo's service sees its Bluetooth go", bool(gone), str(bo.ask({"cmd": "bluetooth"})))
    bo.adb("shell", "cmd", "bluetooth_manager", "enable")
    again = until(lambda: bo.ask({"cmd": "bluetooth"}).get("on"), "bo's radio on again", 60)
    check("Bo's radio starts again after its Bluetooth restarts", bool(again), str(bo.ask({"cmd": "bluetooth"})))
    ana.ask({"cmd": "say", "who": "Bo", "text": "still there?"})
    got = until(lambda: "still there?" in json.dumps(bo.ask({"cmd": "messages", "who": "Ana"})), "still there", 120)
    check("after its Bluetooth restarts, Bo reads Ana again", bool(got))


def pair_over_bluetooth(ana, bo):
    """Bo's phone, on nothing again, becomes one of Ana's devices with no
    network between them: Ana's admin types the code its window shows, as
    an admin's, and the new phone says so before it joins."""
    (ROOT / "service-bo-before-pairing.log").write_text(bo.log())
    bo.adb("shell", "pm", "clear", PACKAGE, timeout=60)
    for perm in PERMISSIONS:
        bo.adb("shell", "pm", "grant", PACKAGE, perm)
    bo.adb("shell", "am", "start", "-n", ACTIVITY)
    check("Bo's phone starts on nothing", until(lambda: bo.ask({"cmd": "hello"}).get("ok"), "hello", 120) is True
          and not bo.ask({"cmd": "status"}).get("identity"))
    r = bo.ask({"cmd": "bluetooth", "mode": "always"})
    check("the new phone turns Bluetooth on", r.get("mode") == "always", str(r))
    on = until(lambda: bo.ask({"cmd": "bluetooth"}).get("on"), "the new phone's radio on", 60)
    check("the new phone's radio is on, and not too old", on is True and not bo.ask({"cmd": "bluetooth"}).get("too_old"),
          str(bo.ask({"cmd": "bluetooth"})))
    # Both buttons may be below the foot of the window.
    bo.adb("shell", "input", "swipe", 540, 1900, 540, 700, 300)
    bo.tap("I already use Cardinal Contact on another device")
    bo.adb("shell", "input", "swipe", 540, 1900, 540, 700, 300)
    bo.tap("Show the code")
    code = until(lambda: bo.ask({"cmd": "pair-status"}).get("code"), "the code", 30)
    check("the new phone shows its code", bool(code) and until(lambda: bo.says(code), "the code on screen", 20),
          str(code))
    typed = {}

    def type_it():
        typed.update(ana.ask({"cmd": "pair-type", "code": code, "admin": True}, wait=240))

    t = threading.Thread(target=type_it)
    t.start()
    # The power is said before the phone joins: by the service, then in the window.
    power = until(lambda: bo.ask({"cmd": "pair-status"}).get("power"), "the power chosen", 240)
    check("the new phone's service says it joins as an admin (pair-status power)", power == "admin", str(power))
    # Joining takes a fraction of a second over Bluetooth, which a look at
    # the window may miss: then the window says what it joined as.
    shown = until(lambda: bo.says("This device will be able to manage your other devices") and "before"
                  or bo.says("This device joined. It can manage your other devices") and "after", "the power on screen", 60)
    check("its window says it joins as an admin", bool(shown), str(shown))
    print(f"     (said {shown} it joined)", flush=True)
    t.join(300)
    check("Ana adds Bo's phone over Bluetooth, as an admin", bool(typed.get("name")), str(typed))
    ana_id = ana.ask({"cmd": "status"}).get("identity")
    joined = until(lambda: bo.ask({"cmd": "status"}).get("identity") == ana_id, "the new phone is Ana's", 120)
    check("the new phone is Ana's now", bool(joined))
    devices = until(lambda: [d for d in ana.ask({"cmd": "devices"}).get("devices", []) if not d.get("this")],
                    "Ana's devices", 60) or []
    check("Ana's devices list it as an admin", any(d.get("power") in ("admin", "root") for d in devices), str(devices))
    check("the new phone's window opens as Ana",
          bool(until(lambda: bo.says("New chat"), "the app as Ana", 60)))


def ours(phones):
    """None when this run may have the ports, else why not: another run
    holds the lock, or emulators answer on them already."""
    lock = open(Path(os.environ.get("TMPDIR", "/tmp")) / f"cardinal-two-phones-{os.getuid()}.lock", "w")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except OSError:
        return None, "another two-phone run is going"
    listed = subprocess.run(["adb", "devices"], capture_output=True, timeout=60).stdout.decode(errors="replace")
    there = [p.serial for p in phones if re.search(rf"^{p.serial}\s", listed, re.M)]
    if there:
        return None, f"{', '.join(there)} already running, left from another run: stop it first"
    return lock, None


def main():
    ROOT.mkdir(parents=True, exist_ok=True)
    ana, bo = Phone("ana", 5580), Phone("bo", 5582)
    lock, why = ours((ana, bo))
    if why:
        print(f"not run: {why}", flush=True)
        return 2
    # timeout(1) ends a run with SIGTERM: the emulators go with it.
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(143))
    for p in (ana, bo):
        p.start()
    try:
        for p in (ana, bo):
            until(lambda: p.adb("shell", "getprop", "sys.boot_completed").strip() == "1", f"{p.name} boots", 400)
            if p.proc.poll() is not None:
                check(f"{p.name}'s emulator runs", False, f"it ended at once: see emu-{p.name}.log")
                return 1
            # Whatever the emulator's saved phone holds of Cardinal goes first.
            for old in re.findall(r"package:(network\.cardinal\S*)", p.adb("shell", "pm", "list", "packages")):
                p.adb("uninstall", old, timeout=60)
            p.adb("install", "-r", "-g", APK, timeout=300)
            # Quiet on this machine's networks, as in drive.py.
            drive.quiet_phone(p.adb)
            cardinal_api.phone_asker(p.adb, ROOT)
            for perm in PERMISSIONS:
                p.adb("shell", "pm", "grant", PACKAGE, perm)
            p.adb("shell", "cmd", "bluetooth_manager", "enable")
            p.adb("shell", "am", "start", "-n", ACTIVITY)
        for p in (ana, bo):
            check(f"{p.name}'s service answers", until(lambda: p.ask({"cmd": "hello"}).get("ok"), "hello", 120) is True)
            setup(p, p.name.capitalize())
            r = p.ask({"cmd": "bluetooth", "mode": "always"})
            check(f"{p.name} turns Bluetooth on", r.get("mode") == "always", str(r))
        for p in (ana, bo):
            on = until(lambda: p.ask({"cmd": "bluetooth"}).get("on"), f"{p.name}'s radio on", 60)
            check(f"{p.name}'s radio is on, through the app", on is True, str(p.ask({"cmd": "bluetooth"})))
        # Neither phone can reach the other over IP: each emulator is
        # behind its own NAT, at 10.0.2.15.
        code = ana.ask({"cmd": "invite", "address": "10.0.2.15:1", "name": "Ana"}).get("code")
        check("Ana invites", bool(code))
        # The first channel between two emulators broke in most runs with
        # 0.2.5-trial.4 and trial.5. Where the log was kept, Android's own
        # Bluetooth had dropped a packet ("too big") and closed it. A person
        # would try again, and so does this, and says so.
        for n in range(1, TRIES + 1):
            r = bo.ask({"cmd": "accept", "code": code, "name": "Ana"}, wait=130)
            if r.get("ok") is True:
                break
            print(f"     try {n} to meet: {r.get('error')}", flush=True)
            time.sleep(10)
        check("Bo takes up the invitation over Bluetooth", r.get("ok") is True, str(r))
        if r.get("ok") is True and n > 1:
            notes.append(f"the first meeting took {n} tries")
        met = until(lambda: "Bo" in json.dumps(ana.ask({"cmd": "contacts"})), "Ana lists Bo", 60)
        check("Ana lists Bo", bool(met))
        bo.ask({"cmd": "say", "who": "Ana", "text": "on the summit"})
        got = until(lambda: "on the summit" in json.dumps(ana.ask({"cmd": "messages", "who": "Bo"})), "the message", 90)
        check("Ana reads what Bo wrote", bool(got))
        # Both services start again: nothing but their tags brings them together.
        until(lambda: json.dumps(ana.ask({"cmd": "contact-status", "who": "Bo"})).count('"they_give_secret": true'),
              "the presence secrets", 90)
        # The app stopped and opened again, its service with it.
        for p in (ana, bo):
            p.adb("shell", "am", "force-stop", PACKAGE)
        time.sleep(3)
        for p in (ana, bo):
            p.adb("shell", "am", "start", "-n", ACTIVITY)
        for p in (ana, bo):
            until(lambda: p.ask({"cmd": "bluetooth"}).get("on"), f"{p.name}'s radio on again", 120)

        def online(p, who):
            v = p.ask({"cmd": "contact-status", "who": who})
            return any(d.get("online") for d in v.get("devices", []))

        found = until(lambda: online(ana, "Bo") and online(bo, "Ana"), "they find each other", 180)
        check("they find each other by their tags", bool(found),
              json.dumps(ana.ask({"cmd": "contact-status", "who": "Bo"}))[:800])
        ana.ask({"cmd": "say", "who": "Bo", "text": "the view!"})
        got = until(lambda: "the view!" in json.dumps(bo.ask({"cmd": "messages", "who": "Ana"})), "the reply", 90)
        check("Bo reads Ana's reply", bool(got))
        bluetooth_restarts(ana, bo)
        pair_over_bluetooth(ana, bo)
    finally:
        for p in (ana, bo):
            try:
                (ROOT / f"service-{p.name}.log").write_text(p.log())
                (ROOT / f"bluetooth-{p.name}.json").write_text(json.dumps(p.ask({"cmd": "bluetooth"})))
                # All of it (the emulator keeps 2 MB): a failure's start is
                # minutes before the end, and the Bluetooth stack's own lines,
                # HCI timeouts and connections that never complete among them,
                # tell the emulator's faults from Cardinal's.
                (ROOT / f"logcat-{p.name}.txt").write_text(p.adb("logcat", "-d", "-b", "all", "-v", "threadtime", timeout=120))
            except Exception as e:
                print(f"no logs from {p.name}: {e}", flush=True)
            p.stop()
    print("; ".join([f"{len(failures)} failed" if failures else "all passed", *notes]), flush=True)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
