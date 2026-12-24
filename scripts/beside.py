#!/usr/bin/env python3
"""The trial beside the app itself on one phone (src/trial): both run, both
keep what is theirs, neither changes the other, and the trial taken away
leaves the app as it was. CARDINAL_APK is the app, which may be an older one
that is on people's phones; CARDINAL_TRIAL is the trial."""
import os
import re
import tempfile
import time

from apps_phone import APP, HERE, Phone, adb, front, set_up, sh, step, until
from people import Person

TRIAL = "network.cardinal.patterns.trial"
WINDOW = "network.cardinal.client.MainActivity"


def trial():
    sh("am", "start", "-n", f"{TRIAL}/{WINDOW}")
    time.sleep(1)


def talk(p):
    """The app, at what was said with Ben."""
    front()
    p.tap("\u201cBen\u201d", secs=60)


def its(*path):
    return sh("run-as", APP, "cat", "/".join(("files", *path)))


def settings():
    """What the app's service has for settings, whole."""
    return its("cardinal", "config.toml")


def files():
    """The app's files that stay: with what they hold, but for those a running service writes as it goes."""
    all = sh("run-as", APP, "sh", "-c", "'cd files && find . -type f | sort'").split()
    return {f for f in all if not re.search(r"\.log|-wal|-shm|\.tmp|/cache/", f)}


def answering(port):
    """Whether something on the phone listens there."""
    return "open" in sh(f"toybox nc -z -w 1 127.0.0.1 {port} && echo open")


def runs(app):
    """The app and its service, by their processes."""
    who = sh("dumpsys", "package", app)
    uid = re.search(r"(?:userId|appId)=(\d+)", who)[1]
    return len([l for l in sh("ps", "-A", "-o", "UID,NAME").splitlines() if l.split()[:1] == [uid]])


def takes(*intent):
    """Which apps answer to this."""
    return set(re.findall(r"packageName=(\S+)", sh("cmd", "package", "query-activities", *intent)))


def sent(app):
    """The bytes the phone counted of an app, in and out, but not from itself to itself."""
    uid = re.search(r"(?:userId|appId)=(\d+)", sh("dumpsys", "package", app))[1]
    sh("dumpsys", "netstats", "--poll")
    said = sh("dumpsys", "netstats", "detail")
    n = 0
    for part in re.split(r"\n(?=\s*ident=)", said):
        if f"uid={uid} " in part.split("\n")[0]:
            n += sum(int(rb) + int(tb) for rb, tb in re.findall(r"rb=(\d+).*?tb=(\d+)", part))
    return n


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("the app, set up, with a word from Ben")
            sh("logcat", "-c")
            set_up(p, ben, listen="0.0.0.0:7172")
            ben.cli("say", "Ana", "Tea at four")
            talk(p)
            p.find("Tea at four", secs=60)
            p.shot("beside-1-app")
            was, had = settings(), files()
            links = {k: takes(*v) for k, v in {
                "a link": ("-a", "android.intent.action.VIEW", "-c", "android.intent.category.BROWSABLE", "-d", "cardinal:x"),
                "a share": ("-a", "android.intent.action.SEND", "-t", "text/plain"),
                "a picture shared": ("-a", "android.intent.action.SEND", "-t", "image/jpeg"),
            }.items()}
            assert all(APP in who for who in links.values()), links
            assert answering(7172), "its service listens"

            step("the trial is put beside it, and is ready with nothing asked")
            p.install(os.environ.get("CARDINAL_TRIAL", HERE / "app/build/outputs/apk/trial/app-trial.apk"))
            began = time.time()
            trial()
            p.line("Pebble the Whale", 60)
            x, y = p.line("Boathouse Throw", 60)["at"]
            print(f"    in {time.time() - began:.0f} s", flush=True)
            p.shot("beside-2-trial")
            assert "requestPermissions" not in sh("dumpsys", "activity", "top") and not p.has("Allow"), "it asks nothing"
            sh("input", "tap", x, y)
            band = p.find("One back")["at"]
            head = next(n for n in p.nodes() if n["is"] == "CheckBox")["at"]
            for _ in range(3):
                sh("input", "tap", *head)
                time.sleep(1.2)
            assert p.has("3 of 380"), band
            assert answering(7172) and answering(47172), "each listens at its own port"
            assert runs(APP) >= 2 and runs(TRIAL) >= 2, (runs(APP), runs(TRIAL))

            step("it takes nothing of the app's: no link, no share, no place in Files")
            for k, v in {
                "a link": ("-a", "android.intent.action.VIEW", "-c", "android.intent.category.BROWSABLE", "-d", "cardinal:x"),
                "a share": ("-a", "android.intent.action.SEND", "-t", "text/plain"),
                "a picture shared": ("-a", "android.intent.action.SEND", "-t", "image/jpeg"),
            }.items():
                assert takes(*v) == links[k], (k, takes(*v), links[k])
            who = sh("dumpsys", "package", TRIAL)
            assert "DOCUMENTS_PROVIDER" not in who and "APPLICATION_INTERFACE" not in who, who
            assert not re.search(r"android\.permission\.\w+: granted=true.*USER_SET", who)

            step("the app goes on as it was: what Ben says comes, and what is said here goes")
            ben.cli("say", "Ana", "Bring the needles")
            front()
            p.find("Bring the needles", secs=60)
            x, y = next(n for n in p.nodes() if n["is"] == "EditText")["at"]
            sh("input", "tap", x, y)
            p.type("They are packed")
            p.tap("Send")
            until(lambda: "They are packed" in ben.cli("messages", "Ana"), "Ben has the answer")

            step("both stopped, and the trial started first")
            for a in (APP, TRIAL):
                sh("am", "force-stop", a)
            time.sleep(1)
            trial()
            p.line("Boathouse Throw", 60)
            assert not answering(7172), "it is not in the app's place"
            front()
            until(lambda: answering(7172), "the app's service, at its own port")
            talk(p)
            p.find("They are packed", secs=60)
            trial()
            x, y = p.line("Boathouse Throw", 60)["at"]
            sh("input", "tap", x, y)
            assert p.find("3 of 380"), "the trial kept its place"
            p.shot("beside-3-trial-again")
            assert settings() == was, (was, settings())
            assert files() >= had - {f for f in had if "/clip" in f}, had - files()

            step("the trial never spoke to anything outside the phone")
            n, m = sent(TRIAL), sent(APP)
            print(f"    the trial {n} bytes, the app {m}", flush=True)
            assert n == 0 and m > 0, (n, m)

            step("the trial is taken away, and the app is as it was")
            assert "Success" in adb("uninstall", TRIAL)
            time.sleep(1)
            assert TRIAL not in sh("pm", "list", "packages") and not answering(47172)
            sh("am", "force-stop", APP)
            ben.cli("say", "Ana", "See you there")
            talk(p)
            for said in ("Tea at four", "They are packed", "See you there"):
                p.find(said, secs=60)
            p.shot("beside-4-app")
            assert settings() == was and files() >= had, had - files()
            assert "ana" in ben.cli("contacts").lower()
            crashed = [l for l in sh("logcat", "-d", "-s", "AndroidRuntime:E").splitlines() if "cardinal" in l]
            assert not crashed, crashed
        finally:
            ben.stop()
    print("all well")


if __name__ == "__main__":
    main()
