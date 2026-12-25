"""A phone for the drives of Apps (scripts/apps*.py): an emulator of our own,
with this app on it and nothing else of Cardinal's. It is only ever spoken to
by its own name, and stopped by its own process: other people's emulators run
on the same computer. The people it talks with are node/crates/look/scripts/
people.py's, here.

CARDINAL_APK is the app (the debug build), LOOK_EMULATOR the emulator's port,
OUT where pictures go, KEEP=1 leaves it running for the next drive.
"""
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

HERE = Path(__file__).resolve().parents[1]
LIB = Path(os.environ.get("CARDINAL_NODE", HERE.parent / "node")) / "crates/look"
sys.path.insert(0, str(LIB / "scripts"))
from people import until  # noqa: E402

SDK = Path(os.environ.get("ANDROID_HOME", Path.home() / "Android/Sdk"))
PORT = int(os.environ.get("LOOK_EMULATOR", "5570"))
SERIAL = f"emulator-{PORT}"
APP = "network.cardinal.client2"
APK = Path(os.environ.get("CARDINAL_APK", HERE / "app/build/outputs/apk/debug/app-debug.apk"))
OUT = Path(os.environ.get("OUT", HERE / "shots"))


def adb(*args, timeout=60, raw=False, data=None):
    r = subprocess.run([SDK / "platform-tools/adb", "-s", SERIAL, *map(str, args)], capture_output=True, timeout=timeout, input=data)
    return r.stdout if raw else r.stdout.decode(errors="replace") + r.stderr.decode(errors="replace")


def sh(*args, **kw):
    return adb("shell", *args, **kw)


class Phone:
    """`with Phone() as p:` one that is started, with the window on it."""

    def __enter__(self):
        OUT.mkdir(parents=True, exist_ok=True)
        # its own process, or one left running for the next drive (KEEP=1)
        self.proc = None
        if adb("get-state").strip() != "device":
            env = {**os.environ, "ANDROID_HOME": str(SDK), "ANDROID_SDK_ROOT": str(SDK)}
            avd = os.environ.get("LOOK_AVD", "Medium_Phone_API_36")
            # no radio that others' phones on this computer would hear, and nothing of a real one
            self.proc = subprocess.Popen(
                [SDK / "emulator/emulator", "-avd", avd, "-port", str(PORT), "-read-only", "-no-snapshot", "-no-window", "-no-audio",
                 "-no-boot-anim", "-no-metrics", "-gpu", "swiftshader_indirect", "-memory", os.environ.get("LOOK_MEMORY", "4096"), "-cores", os.environ.get("LOOK_CORES", "4"),
                 "-camera-front", "none", "-camera-back", "none", "-feature", "-BluetoothEmulation,-WiFiPacketStream"],
                env=env, stdout=open(OUT / "emulator.log", "wb"), stderr=subprocess.STDOUT, start_new_session=True)
            (OUT / "emulator.pid").write_text(str(self.proc.pid))
        until(lambda: sh("getprop", "sys.boot_completed").strip() == "1", "the phone starts", 300)
        sh("settings", "put", "global", "heads_up_notifications_enabled", "0")
        sh("pm", "disable-user", "--user", "0", "com.android.vending")
        # the keyboard's lesson in handwriting, which it lays over whatever is there
        sh("settings", "put", "secure", "stylus_handwriting_enabled", "0")
        self.size(1.0)
        return self

    def __exit__(self, *_):
        self.size(1.0)
        self.shape()
        self.dark(False)
        if self.proc and not os.environ.get("KEEP"):
            adb("emu", "kill")
            try:
                self.proc.wait(30)
            except subprocess.TimeoutExpired:
                self.proc.terminate()

    def install(self, apk, *how):
        said = adb("install", "-r", *how, apk, timeout=300)
        assert "Success" in said, said

    def size(self, text):
        """How large its words are."""
        sh("settings", "put", "system", "font_scale", text)

    def shape(self, w=None, h=None, dpi=None):
        """How large its screen is, in dots, and how close they are: as made, with none."""
        sh("wm", "size", f"{w}x{h}" if w else "reset")
        sh("wm", "density", dpi or "reset")
        time.sleep(3)

    # ---- What is on it ----

    def nodes(self):
        """Everything a screen reader has: class, text, name, what is said of it, and its middle and edges."""
        sh("uiautomator", "dump", "/sdcard/apps.xml")
        xml = sh("cat", "/sdcard/apps.xml")
        try:
            root = ET.fromstring(xml[xml.index("<?xml"):])
        except (ValueError, ET.ParseError):
            return []
        out = []
        for n in root.iter("node"):
            a, b, c, d = map(int, re.findall(r"-?\d+", n.get("bounds")))
            out.append({"is": n.get("class", "").split(".")[-1], "text": n.get("text"), "name": n.get("content-desc"), "on": n.get("checked") == "true",
                        "tap": n.get("clickable") == "true", "stop": n.get("focusable") == "true", "at": ((a + c) // 2, (b + d) // 2), "box": (a, b, c, d)})
        slow = [n for n in out if n["text"] in ("Wait", "Close app")]
        if slow and any("isn't responding" in n["text"] or n["text"] == "Bluetooth keeps stopping" for n in out):
            # the emulator's own are slow to start, or do not, which is not what is looked at
            sh("input", "tap", *slow[0]["at"])
            return []
        return out

    def find(self, words, sort=None, secs=30, nth=0):
        def look():
            all = [n for n in self.nodes() if words in (n["text"], n["name"]) and sort in (None, n["is"])]
            return all[nth] if len(all) > nth else None
        try:
            return until(look, words, secs)
        except SystemExit:
            self.shot("failed")
            raise SystemExit(f"not found: {words!r} among {[(n['is'], n['text'] or n['name']) for n in self.nodes() if n['text'] or n['name']]}")

    def has(self, words, sort=None):
        return any(words in (n["text"], n["name"]) and (sort is None or n["is"] == sort) for n in self.nodes())

    def line(self, words, secs=30):
        """A line by what it is called, which its other words come after; not its tick."""
        def look():
            return next((n for n in self.nodes() if n["is"] != "CheckBox" and (words in (n["text"], n["name"]) or n["name"].startswith(words + ", "))), None)
        return until(look, f"the line {words}", secs)

    def tap(self, words, sort=None, secs=30, nth=0):
        x, y = self.find(words, sort, secs, nth)["at"]
        sh("input", "tap", x, y)
        time.sleep(0.4)

    def way_back(self, words):
        """The way back at the top of an open space, by where it says it leads: the same may be said further down."""
        self.find(words)
        sh("input", "tap", *min((n for n in self.nodes() if words in (n["text"], n["name"])), key=lambda n: n["at"][1])["at"])
        time.sleep(0.4)

    def type(self, text):
        sh("input", "text", "'" + text.replace(" ", "%s") + "'")
        time.sleep(0.4)

    def finger(self, *points, hold=0.0, way=0.4):
        """A finger put down, held, drawn through the points and taken up."""
        (x, y), rest = points[0], points[1:]
        steps = [f"input motionevent DOWN {x} {y}"] + ([f"sleep {hold}"] if hold else [])
        for (tx, ty) in rest:
            many = 8
            steps += [f"input motionevent MOVE {x + (tx - x) * i // many} {y + (ty - y) * i // many}" for i in range(1, many + 1)]
            x, y = tx, ty
        sh("; ".join(steps))
        time.sleep(way)
        return lambda: (sh("input", "motionevent", "UP", x, y), time.sleep(0.5))

    def shot(self, name):
        (OUT / f"{name}.png").write_bytes(adb("exec-out", "screencap", "-p", raw=True))

    def dark(self, on):
        sh("cmd", "uimode", "night", "yes" if on else "no")
        time.sleep(1.5)

    def back(self):
        sh("input", "keyevent", 4)
        time.sleep(0.8)

    def down_to(self, words):
        """Turns the page until it is there."""
        for _ in range(12):
            if self.has(words):
                return
            self.finger((540, 1200), (540, 650))()
        self.find(words, secs=2)


def front(*how):
    """The app, as from its icon."""
    sh("am", "start", "-n", f"{APP}/network.cardinal.client.MainActivity", *how)
    time.sleep(1)


def step(name):
    print("-", name, flush=True)


def fresh(p, listen):
    """The app on a new phone, not started yet."""
    # and nothing of Cardinal's an earlier drive left there: the phone is only read, so its own picture keeps it
    for old in re.findall(r"package:(network\.cardinal\S*)", sh("pm", "list", "packages")):
        adb("uninstall", old)
    p.install(APK, "-g")
    # nothing told to the network round it, and no looking for a newer one
    conf = f'[daemon]\nlisten = "{listen}"\ndiscovery = false\n[update]\nauto_check = false\n'.encode()
    sh("run-as", APP, "mkdir", "-p", "files/cardinal")
    adb("exec-in", f"run-as {APP} sh -c 'cat > files/cardinal/config.toml'", data=conf)
    until(lambda: "auto_check" in sh("run-as", APP, "cat", "files/cardinal/config.toml"), "its settings")
    sh("run-as", APP, "touch", "files/asked-sleep")


def moved_in(p, person, listen="0.0.0.0:17273"):
    """The app on a new phone, with all that somebody of people.py's has. They
    are stopped here first, and not started again: they are on the phone now."""
    person.stop()
    fresh(p, listen)
    made = subprocess.run(["tar", "-C", person.home, "-c", "--exclude=./log", "--exclude=./s", "--exclude=./s-*", "--exclude=./config.toml", "."],
                          capture_output=True, check=True).stdout
    adb("exec-in", f"run-as {APP} tar -C files/cardinal -x", data=made, timeout=300)
    front()


def set_up(p, ben, listen="0.0.0.0:17273"):
    """The app on a new phone, whose person knows Ben: through its own screens."""
    fresh(p, listen)
    front()
    p.tap("What should people call you?", secs=60)
    p.type("Ana")
    p.tap("This is my first device")
    p.find("I have written them down")
    words = dict(re.match(r"(\d+)\. (\w+)$", n["text"]).groups() for n in p.nodes() if re.match(r"\d+\. \w+$", n["text"]))
    assert len(words) == 24, words
    p.tap("I have written them down")
    p.find("Check your words")
    for n in sorted({m for x in p.nodes() for m in re.findall(r"Word number (\d+)", x["text"])}, key=int):
        p.tap(f"Word number {n}")
        p.type(words[n])
    p.tap("Finish")
    p.tap("New chat", secs=60)
    p.tap("Use an invitation")
    code = ben.cli("invite", "--address", f"10.0.2.2:{ben.port}", "--name", "Ben").strip()
    p.tap("Paste what they sent you")
    for at in range(0, len(code), 40):
        p.type(code[at:at + 40])
    if "mInputShown=true" in sh("dumpsys", "input_method"):
        sh("input", "keyevent", 4)
    p.tap("Connect")
    until(lambda: "ana" in ben.cli("contacts").lower(), "they know each other", 60)
