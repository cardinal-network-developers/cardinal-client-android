#!/usr/bin/env python3
"""Pages into Patterns with the help of an AI (D373), by finger: a PDF, a
photo that a camera wrote in, the way out to another app and back with this
one stopped meanwhile, an answer that is cut off, one that is none, one shared
here, an archive, how it will look, and keeping it. The test app of
../sharer stands for the AI (CARDINAL_SHARER). Pictures go to
$OUT/bring-*.png. The pages are those of node/crates/import/trial."""

import io
import os
import re
import struct
import subprocess
import tempfile
import time
import zipfile

from apps_phone import APP, HERE, LIB, Phone, adb, front, set_up, sh, step, until
from people import Person

AI = "network.cardinal.sharer"
TRIAL = LIB.parent / "import/trial"
DOWN = "/sdcard/Download"


def words(p):
    return [n["text"] or n["name"] for n in p.nodes() if n["text"] or n["name"]]


def push(name, data):
    with tempfile.NamedTemporaryFile() as f:
        f.write(data)
        f.flush()
        adb("push", f.name, f"{DOWN}/{name}")
    sh("am", "broadcast", "-a", "android.intent.action.MEDIA_SCANNER_SCAN_FILE", "-d", f"file://{DOWN}/{name}")
    sh("content", "call", "--uri", "content://media", "--method", "scan_file", "--arg", f"{DOWN}/{name}")


def answers(text):
    """What the AI says next."""
    sh("run-as", AI, "mkdir", "-p", "files")
    adb("exec-in", f"run-as {AI} sh -c 'cat > files/answer.txt'", data=text.encode())


def copied():
    """The AI's app is on the screen, and its answer is copied there."""
    sh("am", "start", "-n", f"{AI}/.Ai", "-f", "0x10008000")


def paste(p, text, how="Paste the answer"):
    answers(text)
    copied()
    p.tap("Copy it")
    time.sleep(0.5)
    front()
    down(p, how)
    p.tap(how)
    time.sleep(1)


def down(p, what, tries=12):
    """Turns this page until that is well on the screen, from its top."""
    for _ in range(3):
        p.finger((540, 800), (540, 2100), way=0.2)()
    for _ in range(tries):
        for n in p.nodes():
            if what in (n["text"], n["name"]) and n["box"][3] < 2250:
                return n
        p.finger((540, 1700), (540, 900), way=0.3)()
    p.find(what, secs=1)


def pick(p, name):
    """A file, in the phone's own window for it, by its name there."""
    time.sleep(1.5)
    if not p.has(name):
        p.tap("Show roots")
        p.tap("Downloads")
    x, y = p.find(name, secs=20)["at"]
    sh("input", "tap", x, y)


def camera_photo(png_of):
    """A photo as a camera writes it: lying on its side, and saying so, with its make and where it was."""
    jpg = subprocess.run(["pdftoppm", "-jpeg", "-r", "80", "-f", "1", "-l", "1", png_of], capture_output=True, check=True).stdout
    side = subprocess.run([os.environ.get("CONVERT", "convert"), "jpeg:-", "-rotate", "-90", "-strip", "jpeg:-"], input=jpg, capture_output=True, check=True).stdout
    make = b"SecretCam\0"
    # TIFF, big end first: make, orientation 6, and a GPS table with its version
    ifd0 = struct.pack(">H", 3)
    at = 8 + 2 + 3 * 12 + 4
    ifd0 += struct.pack(">HHII", 0x010F, 2, len(make), at)
    ifd0 += struct.pack(">HHIHH", 0x0112, 3, 1, 6, 0)
    ifd0 += struct.pack(">HHII", 0x8825, 4, 1, at + len(make))
    ifd0 += struct.pack(">I", 0) + make
    ifd0 += struct.pack(">H", 1) + struct.pack(">HHI4B", 0, 1, 4, 2, 3, 0, 0) + struct.pack(">I", 0)
    body = b"Exif\0\0MM\0*" + struct.pack(">I", 8) + ifd0
    return side[:2] + b"\xff\xe1" + struct.pack(">H", len(body) + 2) + body + side[2:]


def size_of(jpg):
    """How wide and high a JPEG is."""
    at = 2
    while True:
        mark, long = jpg[at + 1], struct.unpack(">H", jpg[at + 2:at + 4])[0]
        if 0xC0 <= mark <= 0xCF and mark not in (0xC4, 0xC8, 0xCC):
            h, w = struct.unpack(">HH", jpg[at + 5:at + 9])
            return w, h
        at += 2 + long


def kept(name):
    return adb("exec-out", "run-as", APP, "cat", f"files/import/{name}", raw=True)


def main():
    mittens = (TRIAL / "mittens.answer.txt").read_text()
    hat = (TRIAL / "hat.answer.txt").read_text() if (TRIAL / "hat.answer.txt").exists() else (TRIAL / "hat.truth.txt").read_text()
    whale = (TRIAL / "whale.answer.txt").read_text()
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("Patterns, begun on a new phone")
            set_up(p, ben)
            p.install(os.environ.get("CARDINAL_SHARER", HERE / "sharer/build/outputs/apk/debug/sharer-debug.apk"))
            push("mittens.pdf", (TRIAL / "mittens.pdf").read_bytes())
            push("photo-1.jpg", camera_photo(TRIAL / "hat.pdf"))
            p.back()
            front()
            p.tap("Apps", secs=60)
            time.sleep(1)
            p.tap("New: Patterns", secs=60)
            p.tap("Start it")
            p.tap("New pattern", secs=30)
            p.tap("Bring in from a PDF or photos")

            step("a PDF: each of its pages")
            p.tap("Choose a PDF")
            pick(p, "mittens.pdf")
            p.find("2 pages", secs=30)
            p.shot("bring-1-pages")
            w, h = size_of(kept("page-1.jpg"))
            assert max(w, h) == 2400, (w, h)

            step("sent to the AI's app: the PDF and the words, which are copied as well")
            down(p, "Send it to an app…")
            p.tap("Send it to an app…")
            time.sleep(2)
            p.shot("bring-2-sheet")
            if not p.has("Test AI"):
                p.finger((540, 1900), (540, 600))()
                time.sleep(1)
            assert not p.has("Share with someone"), "this app is no AI"
            p.tap("Test AI", secs=20)
            said = until(lambda: next((x for x in words(p) if x.startswith("Given")), None), "the AI has it")
            print("   ", said, flush=True)
            assert re.match(r"Given 1: application/pdf \d{4,}; words \d{4,}", said), said

            step("this app is stopped meanwhile, and the answer is still taken")
            answers(mittens)
            p.tap("Copy it")
            sh("am", "force-stop", APP)
            front()
            p.find("Bring in from a PDF or photos", secs=60)
            p.find("2 pages", secs=30)
            down(p, "Paste the answer")
            p.tap("Paste the answer")
            p.find("This is what came", secs=20)
            time.sleep(0.6)
            p.shot("bring-3-came")
            print("   ", [w for w in words(p)][:12], flush=True)

            step("how it will look, and back")
            down(p, "See how it looks")
            p.tap("See how it looks")
            p.find("So it will look. It is not kept yet.")
            p.shot("bring-4-look")
            assert p.has("Tram Stop Mittens")
            p.back()
            p.find("This is what came")

            step("kept, with its pages")
            down(p, "Keep it in Patterns")
            p.tap("Keep it in Patterns")
            p.find("One back", secs=60)
            p.shot("bring-5-kept")
            down(p, "The pages")
            p.tap("The pages")
            p.finger((540, 1900), (540, 900))()
            time.sleep(1.5)
            p.shot("bring-6-pages")
            assert "import" not in sh("run-as", APP, "ls", "files"), "nothing of it is left behind"
            p.back()

            step("a photo is turned upright, and what the camera wrote in it is gone")
            p.tap("New pattern")
            p.tap("Bring in from a PDF or photos")
            p.tap("Choose photos")
            time.sleep(2)
            p.shot("bring-7-photos")
            photo = until(lambda: next((n for n in p.nodes() if n["name"].startswith("Photo taken") or n["name"].startswith("Photo,")), None), "the photo", 20)
            sh("input", "tap", *photo["at"])
            time.sleep(1)
            done = next(n for n in p.nodes() if re.match(r"(Add|Done)\b", n["text"] or n["name"] or ""))
            sh("input", "tap", *done["at"])
            p.find("1 page", secs=30)
            jpg = kept("page-1.jpg")
            w, h = size_of(jpg)
            assert h > w and b"SecretCam" not in jpg and b"Exif" not in jpg, (w, h)

            step("what is no answer, and the text itself, are said to be neither")
            paste(p, "I am sorry, I cannot read that PDF.")
            p.find("That cannot be used yet")
            p.shot("bring-8-none")
            down(p, "Copy the text")
            p.tap("Copy the text")
            time.sleep(0.5)
            down(p, "Paste the answer")
            p.tap("Paste the answer")
            time.sleep(1)
            assert any("text for the AI" in w for w in words(p)), words(p)

            step("an answer that is cut off, and its rest")
            lines = hat.splitlines(keepends=True)
            cut = len(lines) * 3 // 5
            paste(p, "".join(lines[:cut]))
            p.find("The answer stops before its end")
            p.shot("bring-9-cut")
            assert not p.has("Keep it in Patterns")
            paste(p, "".join(lines[cut:]), "Paste the rest")
            p.find("This is what came")

            step("left as it is, and gone on with from Apps")
            p.back()
            p.back()
            p.tap("Pages for Patterns", secs=20)
            p.find("This is what came")
            down(p, "Stop, and keep none of it")
            p.tap("Stop, and keep none of it")
            time.sleep(1)
            assert "import" not in sh("run-as", APP, "ls", "files")

            step("an answer shared here by itself")
            answers(whale)
            copied()
            p.tap("Share it")
            p.find("This is what came", secs=20)
            p.shot("bring-10-shared")

            step("an archive the AI made, with its pictures")
            b = io.BytesIO()
            with zipfile.ZipFile(b, "w") as z:
                z.writestr("answer.txt", re.sub(r"^photo: 1$", "photo: whale.jpg", whale, flags=re.M))
                z.writestr("whale.jpg", camera_photo(TRIAL / "whale.pdf"))
            push("whale.zip", b.getvalue())
            down(p, "Open a file it made")
            p.tap("Open a file it made")
            pick(p, "whale.zip")
            p.find("This is what came", secs=20)
            time.sleep(1)
            p.shot("bring-11-archive")
            jpg = kept("named-0")
            w, h = size_of(jpg)
            assert h > w and b"SecretCam" not in jpg, (w, h)
            down(p, "Keep it in Patterns")
            p.tap("Keep it in Patterns")
            p.find("One back", secs=60)
            p.back()
            time.sleep(1)
            p.shot("bring-12-list")
            assert p.line("Pebble the Whale") and p.line("Tram Stop Mittens")
            crashed = [l for l in sh("logcat", "-d", "-s", "AndroidRuntime:E").splitlines() if "cardinal" in l]
            assert not crashed, crashed
        finally:
            ben.stop()
    print("all well")


if __name__ == "__main__":
    main()
