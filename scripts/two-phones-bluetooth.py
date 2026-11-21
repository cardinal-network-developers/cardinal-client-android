#!/usr/bin/env python3
"""Two phones and Bluetooth alone (`carriers/ble.md`): two emulators, each
with its own network behind its own NAT, so neither can reach the other
over IP. The emulator's netsim gives them one Bluetooth air. Ana invites Bo
with an address that leads nowhere; Bo finds her by the invitation's tag;
they write; both services restart, and they find each other by their
trusted contacts' tags.

Touches nothing of a person's own: the emulators run read-only, from the
AVD named by AVD (Medium_Phone_API_36), on ports 5580 and 5582, apart from the 5554 other drives use.

    APK=app/build/outputs/apk/debug/app-debug.apk scripts/two-phones-bluetooth.py
"""

import base64
import json
import os
import subprocess
import sys
import time
from pathlib import Path

SDK = Path(os.environ.get("ANDROID_SDK_ROOT", Path.home() / "Android/Sdk"))
AVD = os.environ.get("AVD", "Medium_Phone_API_36")
APK = os.environ.get("APK", "app/build/outputs/apk/debug/app-debug.apk")
PACKAGE = "network.cardinal.client"
ROOT = Path(os.environ.get("ROOT", Path.home() / "night/two-phones"))
PERMISSIONS = [
    "android.permission.BLUETOOTH_SCAN",
    "android.permission.BLUETOOTH_ADVERTISE",
    "android.permission.BLUETOOTH_CONNECT",
    "android.permission.POST_NOTIFICATIONS",
    "android.permission.RECORD_AUDIO",
]
failures = []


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
             "-memory", "3072", "-cores", "3"],
            stdout=log, stderr=subprocess.STDOUT,
            env={**os.environ, "ANDROID_SDK_ROOT": str(SDK), "ANDROID_HOME": str(SDK)})

    def ask(self, req, wait=3):
        line = base64.b64encode((json.dumps(req) + "\n").encode()).decode()
        out = self.adb("exec-out", f"run-as {PACKAGE} sh -c 'echo {line} | base64 -d | nc -U -q {wait} files/s'",
                       timeout=wait + 60)
        for reply in out.splitlines():
            try:
                return json.loads(reply)
            except ValueError:
                pass
        return {}

    def log(self):
        return self.adb("exec-out", "run-as", PACKAGE, "cat", "files/service.log")

    def stop(self):
        self.adb("emu", "kill")
        try:
            self.proc.wait(30)
        except subprocess.TimeoutExpired:
            self.proc.terminate()


def setup(p, name):
    words = p.ask({"cmd": "setup-begin"})
    answers = [words["words"][i] for i in words["ask"]]
    r = p.ask({"cmd": "setup-finish", "answers": answers, "name": name, "device_name": f"{name}'s phone"}, wait=10)
    check(f"{name} is set up", r.get("ok") is True, str(r))


def main():
    ROOT.mkdir(parents=True, exist_ok=True)
    ana, bo = Phone("ana", 5580), Phone("bo", 5582)
    for p in (ana, bo):
        p.start()
    try:
        for p in (ana, bo):
            until(lambda: p.adb("shell", "getprop", "sys.boot_completed").strip() == "1", f"{p.name} boots", 400)
            p.adb("install", "-r", "-g", APK, timeout=300)
            for perm in PERMISSIONS:
                p.adb("shell", "pm", "grant", PACKAGE, perm)
            p.adb("shell", "cmd", "bluetooth_manager", "enable")
            p.adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity")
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
        r = bo.ask({"cmd": "accept", "code": code, "name": "Ana"}, wait=130)
        check("Bo takes up the invitation over Bluetooth", r.get("ok") is True, str(r))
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
            p.adb("shell", "am", "start", "-n", f"{PACKAGE}/.MainActivity")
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
    finally:
        for p in (ana, bo):
            try:
                (ROOT / f"service-{p.name}.log").write_text(p.log())
                (ROOT / f"bluetooth-{p.name}.json").write_text(json.dumps(p.ask({"cmd": "bluetooth"})))
                (ROOT / f"logcat-{p.name}.txt").write_text(p.adb("logcat", "-d", "-t", "3000", timeout=60))
            except Exception as e:
                print(f"no logs from {p.name}: {e}", flush=True)
            p.stop()
    print(f"{len(failures)} failed" if failures else "all passed", flush=True)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
