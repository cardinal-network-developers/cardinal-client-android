#!/usr/bin/env python3
"""A photo chosen for a recipe, by finger, judged by what the others in the
space then have: the picture, the right way up, and nothing of where it was
taken, when, on what, or of the small picture a camera puts inside. The photos
are nobody's: node/crates/photo/tests/files. Pictures go to $OUT/photo-*.png.

TELLS=1 is for an app from before: it only prints what each one tells.
"""
import io
import os
import tempfile
import time

from PIL import Image, ImageOps

from apps_phone import APP, LIB, Phone, adb, front, set_up, sh, step, until
from people import Person, share

PHOTOS = LIB.parent / "photo/tests/files"
TOLD = [b"home", b"GPS", b"Made-up", b"2026", b"THUMBNAIL", b"XMP", b"ftyp"]
DOWN = "/sdcard/Pictures"


def told(b):
    return [t.decode() for t in TOLD if t in b]


def look_at(b):
    """Its size and two of its corners, as it is seen."""
    try:
        p = ImageOps.exif_transpose(Image.open(io.BytesIO(b))).convert("RGB")
    except OSError as e:
        return None, None, str(e)
    return p.size, p.getpixel((8, 8)), p.getpixel((8, p.height - 9))


def main():
    before = os.environ.get("TELLS") == "1"
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("a recipe Ben shares")
            set_up(p, ben)
            there, space = share(ben, [], "recipes", {"name": "Ours", "nodes": [{"kind": "recipe", "name": "Soup"}]}, look="recipes-1")
            there.send({0: 11, 1: space})
            ben.answer("--with", "Ana", "--role", "writer")
            there.recv()
            front()
            p.tap("Join", secs=60)
            p.tap("Soup", secs=60)

            def photo():
                return there.things(space, "recipe")[0].get("photo")

            # no picture but the one it is given: one an earlier drive left would be the newest, and the one tapped
            sh("find /sdcard/Download /sdcard/Pictures /sdcard/DCIM -type f "
               r"\( -iname '*.jp*g' -o -iname '*.png' -o -iname '*.webp' -o -iname '*.avif' -o -iname '*.heic' \) -delete")
            sh("content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")

            for name in ["photo.jpg", "photo.png", "photo.webp", "photo.avif", "photo.heic"]:
                step(name)
                sh("rm", "-f", f"{DOWN}/*")
                adb("push", PHOTOS / name, f"{DOWN}/{name}")
                sh("content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")
                assert told(adb("exec-out", "cat", f"{DOWN}/{name}", raw=True))
                was = photo()
                p.tap("Change")
                p.find("Save")
                words = "Another picture…" if p.has("Another picture…") else "Choose a picture…"
                p.down_to(words)
                p.tap(words)
                time.sleep(2)
                one = until(lambda: next((n for n in p.nodes() if n["name"].startswith(("Photo taken", "Photo,"))), None), "the photo", 40)
                sh("input", "tap", *one["at"])
                came = until(lambda: next((w for w in ("A picture", "It could not be read") if p.has(w)), None), "what came of it", 40)
                p.shot(f"photo-{name}")
                if name == "photo.heic" and came != "A picture":
                    # an emulator may decode none, whoever wrote it: then it is
                    # refused in words, and not put there as it is
                    print("    this phone opens no HEIC, and says so", flush=True)
                    p.down_to("Save")
                    p.tap("Save")
                    time.sleep(3)
                    assert photo() == was
                    continue
                assert came == "A picture", came
                p.down_to("Save")
                p.tap("Save")
                until(lambda: photo() not in (None, was), "Ben has it")
                to = ben.home / f"got-{name}"
                there.ask({0: 10, 1: space, 2: photo(), 3: str(to)})
                b = to.read_bytes()
                print("    tells", told(b), look_at(b), len(b), "bytes, of", (PHOTOS / name).stat().st_size, flush=True)
                time.sleep(1)
                p.shot(f"photo-{name}-there")
                if before:
                    continue
                assert not told(b)
                size, top, foot = look_at(b)
                assert size == (96, 64) and top[0] > 200 and foot[2] > 200, "it lies on its side"
                if name in ("photo.avif", "photo.heic"):
                    assert b.startswith(b"\xff\xd8\xff")
                assert "chosen" not in sh("run-as", APP, "ls", "cache")
        finally:
            ben.stop()
    print("all of it")


if __name__ == "__main__":
    main()
