#!/usr/bin/env python3
"""Every kind of field on the sheet of a thing (D382), by finger, judged by what
another one in the space then has: a day, a time that begins at now, a choice, a
switch, a file by its name, a thing without a word; and what is in one opened by
the phone's own apps, and only when tapped. Pictures go to $OUT/days-*.png."""
import os
import tempfile
import time

from apps_phone import APP, LIB, Phone, adb, front, set_up, sh, step, until
from people import Person, share
from unknown import HOUSE

NOTE = "Ask at office@example.org or 555 010 0199, or see https://example.org/bills."
PAPER = "Water bill, March.pdf"


def in_front():
    """The app on the screen."""
    said = sh("dumpsys", "activity", "activities")
    return next((l for l in said.splitlines() if "ResumedActivity" in l), "")


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            set_up(p, ben)
            there, space = share(ben, [], HOUSE, {"name": "The house", "nodes": [
                {"kind": "bill", "name": "Rent", "due": 0, "how": "Cash", "note": NOTE}]})
            there.send({0: 11, 1: space})
            ben.answer("--with", "Ana", "--role", "writer")
            there.recv()
            front()
            p.tap("Join", secs=60)
            p.find("Rent", secs=60)
            time.sleep(1)
            p.shot("days-1-before")

            def bill(name):
                return next((b for b in there.things(space, "bill") if b["name"] == name), None)

            step("nothing in it is said so, and is not there")
            p.tap("Add to this")
            p.find("Add")
            p.tap("Add")
            p.find("There is nothing in it yet.")

            step("a day, a choice, a switch and a file")
            p.tap("Name")
            p.type("Water")
            p.back()
            p.tap("Choose a day…")
            time.sleep(1)
            p.shot("days-2-day")
            p.tap("Choose")
            assert not p.has("There is nothing in it yet."), "it is not said once there is"
            p.tap("Cash")
            p.tap("Card")
            p.tap("Every month", "CheckBox" if p.has("Every month", "CheckBox") else None, nth=1 if not p.has("Every month", "CheckBox") else 0)
            sh("rm", "-f", "/sdcard/Download/*")
            # a whole one, since the phone's own app is to open it
            adb("push", LIB.parent / "import/trial/dishcloth.pdf", f"/sdcard/Download/{PAPER}")
            sh("content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")
            p.down_to("Choose a file…")
            p.tap("Choose a file…")
            time.sleep(2)
            p.shot("days-3-files")
            p.tap(PAPER, secs=40)
            p.find(PAPER, secs=40)
            time.sleep(0.5)
            p.shot("days-4-sheet")
            p.down_to("Add")
            p.tap("Add")
            b = until(lambda: bill("Water"), "Ben has it")
            print("   ", b)
            assert (b["how"], b["every month"]) == ("Card", True) and not b.get("paid")
            assert abs(b["due"] - time.time() / 86400) < 2
            p.tap("Done")

            step("a thing without a word, whose time begins at now")
            p.tap("Add to this")
            p.tap("Reading")
            p.tap("Choose a day and time…")
            time.sleep(1)
            p.shot("days-5-time")
            p.tap("Choose")
            time.sleep(1)
            p.shot("days-6-time-set")
            p.tap("Units")
            p.type("4417")
            p.back()
            p.tap("Add")
            r = until(lambda: there.things(space, "reading"), "Ben has the reading")[0]
            assert r["units"] == 4417 and abs(r["when"] - time.time() * 1000) < 180_000
            p.tap("Done")
            time.sleep(1)
            p.shot("days-7-list")

            step("what is in one opens when it is tapped, and not before")
            p.tap("Water")
            p.find("Change")
            time.sleep(1)
            p.shot("days-8-water")
            assert APP in in_front()
            p.tap(PAPER)
            time.sleep(3)
            p.shot("days-9-opened")
            said = in_front()
            print("   ", said.strip())
            assert APP not in said or p.has(f"No app on this phone opens {PAPER}.")
            front()
            p.back()
            p.tap("Rent")
            note = p.find(NOTE)
            time.sleep(0.5)
            p.shot("days-10-rent")
            # at its first line, somewhat along it: the address of the office
            a, b, c, d = note["box"]
            sh("input", "tap", a + (c - a) * 4 // 10, b + 30)
            time.sleep(3)
            said = in_front()
            print("   ", said.strip())
            assert APP not in said or p.has("This phone has no app for email addresses.")
        finally:
            ben.stop()
    print("all of it")


if __name__ == "__main__":
    main()
