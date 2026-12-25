#!/usr/bin/env python3
"""Many spaces of one application on the phone (D386): the few used last stand
below it, and do not move while they are looked at; the application's own page
has them all; what other programs keep stands folded away at the foot; and the
same of what is shared with somebody; also after Android took the app away.
Pictures go to $OUT/few-*.png; with BEFORE=1 only those of the page as it was,
with MANY=500 how a page of so many does.

Whose lists these are begins on this computer and moves to the phone."""
import os
import re
import sys
import tempfile
import time

from apps_phone import APP, Phone, adb, front, moved_in, sh, step, until
from kept import keyboard_away, recents, taken_away
from people import Person, Program, meet, share
import suite

NAMES = ["Attic", "Bakery", "Chemist", "Dinner on Friday", "Farm shop"]
BOTH = ["Cabin", "Cake sale", "Camping", "Car", "Cellar", "Choir"]
ALL = sorted(NAMES + BOTH)
FOOT = "From other programs"


def lists(person, names, others=()):
    by = None
    for n in names:
        by, _ = share(person, others, "shopping", {"name": n, "nodes": [{"kind": "item", "what": "Bananas"}]}, by=by)


def texts(p):
    return [n["text"] or n["name"] for n in sorted(p.nodes(), key=lambda n: (n["box"][1], n["box"][0])) if n["text"] or n["name"]]


def rows(p, names=ALL):
    """Those of these on the screen, from its top."""
    return [x for x in texts(p) if x in names]


def to_top(p):
    for _ in range(4):
        p.finger((540, 700), (540, 1900))()


def on_page(p, secs=30):
    p.find("All 11: Shopping list", secs=secs)
    return rows(p)


def dress(p, name, below=False):
    for shape, dark, text in (("light", False, 1.0), ("dark", True, 1.0), ("large", False, 1.6), ("largest", False, 2.0)):
        p.dark(dark)
        p.size(text)
        time.sleep(2)
        front()
        time.sleep(1.5)
        p.shot(f"few-{name}-{shape}")
        if below:
            for _ in range(4):
                p.finger((540, 1700), (540, 700))()
            time.sleep(0.6)
            p.shot(f"few-{name}-{shape}-foot")
            to_top(p)
    p.dark(False)
    p.size(1.0)
    time.sleep(2)
    front()


def details(p):
    for _ in range(6):
        if p.has("New chat"):
            break
        p.back()
        front()
    p.tap("“Ben”")
    p.tap("Details for Ben")
    p.find("Video")


def takes():
    return re.search(r"TOTAL PSS:\s+(\d+)", sh("dumpsys", "meminfo", APP))


def many(p, root, n):
    ana = Person(root, "Ana")
    lists(ana, [f"List {i:03}" for i in range(n)])
    moved_in(p, ana)
    p.find("Apps", secs=90)
    time.sleep(10)

    def frames(what):
        s = sh("dumpsys", "gfxinfo", APP)
        got = {k: re.search(k + r": (\S+)", s) for k in ("Total frames rendered", "50th percentile", "90th percentile", "99th percentile")}
        print(f"  {what}:", ", ".join(f"{k} {v[1]}" for k, v in got.items() if v), f"; it takes up {int(takes()[1]) // 1024} MB", flush=True)
        sh("dumpsys", "gfxinfo", APP, "reset")
    frames("at first")
    p.tap("Apps")
    p.find(f"All {n}: Shopping list", secs=60)
    frames("the page of them all")
    p.tap(f"All {n}: Shopping list")
    p.find("List 003")
    frames("its own page")
    p.shot("few-500-own")
    p.tap("Look for a name")
    p.type("37")
    until(lambda: p.has("List 037") and not p.has("List 003"), "found")
    frames("looked for")
    p.shot("few-500-found")
    p.tap("Clear")
    keyboard_away()
    p.find("List 003")
    sh("dumpsys", "gfxinfo", APP, "reset")
    for _ in range(12):
        sh("input", "swipe", 540, 1800, 540, 500, 120)
    time.sleep(1.5)
    frames("turned far")
    p.shot("few-500-turned")
    row = next(x for x in texts(p) if x.startswith("List ") and x != "List 003")
    at = p.find(row)["at"][1]
    p.tap(row)
    p.find("Bananas")
    p.back()
    assert abs(p.find(row)["at"][1] - at) < 100, "at the same place again"
    frames("one opened, and back")
    p.shot("few-500-back")
    print("all of it")


def main():
    n = int(os.environ.get("MANY", 0))
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        if n:
            return many(p, root, n)
        ana, ben = Person(root, "Ana"), Person(root, "Ben")
        try:
            step("somebody with eleven lists, and the spaces of other programs")
            meet(ana, ben)
            lists(ana, NAMES)
            share(ana, [ben], "recipes", "recipes", look="recipes-1")
            suite.keep(ana, [ben], circles=30)
            lists(ana, BOTH, [ben])
            # what the phone sends there goes to this computer's
            sh("true")
            adb("reverse", f"tcp:{ben.port}", f"tcp:{ben.port}")
            moved_in(p, ana)
            p.tap("Apps", secs=90)
            if os.environ.get("BEFORE"):
                p.find("Attic", secs=60)
                time.sleep(2)
                dress(p, "before", below=True)
                details(p)
                time.sleep(1.5)
                p.shot("few-before-details")
                return

            step("five of the lists, and the way to all of them")
            seen = on_page(p, 60)
            # nothing is known of when any was used, on a phone that looks for the first time
            assert seen == ALL[:5], seen
            time.sleep(1)
            dress(p, "1-page", below=True)
            for _ in range(5):
                p.finger((540, 1700), (540, 900))()
            now = texts(p)
            assert FOOT in now and "Trip to the lake" not in now and "Mail" not in now, now
            to_top(p)

            step("what Ben changes while the page is looked at moves nothing on it")
            his = Program(ben, "shopping")
            choir = next(s[1] for s in his.ask({0: 5}).get(2, []) if "Choir" in s.values())
            his.write(choir, [his.make(choir, "item", what="Song sheets")])
            time.sleep(12)
            assert on_page(p) == seen, rows(p)
            p.tap("Files")
            time.sleep(1)
            p.tap("Apps")
            came = on_page(p)
            print("  from Ben:", "it is the latest" if came == ["Choir", *seen[:4]] else f"not come, {came}", flush=True)
            reached = came != seen

            step("the application's own page: all of them by name, and to look for one")
            p.tap("Shopping list")
            p.find("Look for a name")
            time.sleep(0.6)
            now = rows(p)
            assert now == ALL[:len(now)] and len(now) > 5, now
            dress(p, "2-own")
            p.tap("Look for a name")
            p.type("ben")
            until(lambda: not p.has("Attic") and p.has("Car") and p.has("Choir"), "those with Ben")
            p.shot("few-3-found")
            p.tap("Clear")
            p.type("zebra")
            p.find("None of them has that name.")
            p.tap("Clear")
            keyboard_away()
            p.find("Attic")

            step("a space from there, and Back to it, and then to Apps, where it is the latest")
            p.tap("Bakery")
            p.find("Bananas")
            p.back()
            p.find("Look for a name")
            p.finger((540, 1500), (540, 900))()
            where = p.find("Choir")["at"][1]
            p.tap("Choir")
            p.find("Bananas")
            p.back()
            assert abs(p.find("Choir")["at"][1] - where) < 60, "at the same place again"
            p.finger((540, 900), (540, 1700))()
            p.tap("Bakery")
            p.way_back("Shopping list")
            p.find("Look for a name")
            p.back()
            assert on_page(p)[0] == "Bakery", rows(p)

            step("one more from there")
            p.tap("All 11: Shopping list")
            p.tap("New: Shopping list")
            p.find("Start it")
            p.type("Zoo")
            p.tap("Start it")
            p.find("New item", secs=40)
            p.back()
            p.find("Look for a name")
            p.back()
            p.find("All 12: Shopping list")
            assert rows(p, ALL + ["Zoo"])[:2] == ["Zoo", "Bakery"], rows(p, ALL + ["Zoo"])

            step("folded away, and so the next time")
            p.tap("Fold: Shopping list")
            p.find("Unfold: Shopping list")
            assert not rows(p, ALL + ["Zoo"]) and p.has("Family recipes") and p.has("New: Shopping list")
            p.shot("few-4-folded")
            sh("am", "force-stop", APP)
            front()
            p.tap("Apps", secs=60)
            p.find("Unfold: Shopping list", secs=60)
            assert not rows(p, ALL + ["Zoo"])

            step("what other programs keep: one line for each, and nothing of 30 circles but their number")
            p.down_to(f"Unfold: {FOOT}")
            p.tap(f"Unfold: {FOOT}")
            for _ in range(4):
                p.finger((540, 1700), (540, 700))()
            time.sleep(0.6)
            now = [x for x in texts(p) if x.endswith((", 1", ", 30"))]
            assert now == ["Calendar, 1", "Family, 1", "Mail, 30", "Photos, 1", "Family private, 1", "Mail private, 1"], now
            assert not p.has("Trip to the lake") and not p.has("New: Mail")
            p.shot("few-5-programs")
            p.tap("Mail, 30")
            p.find("Bread oven")
            assert not p.has("New: Mail")
            p.shot("few-6-mail")
            p.tap("Look for a name")
            p.type("lake")
            until(lambda: not p.has("Bread oven"), "looked for")
            keyboard_away()
            p.tap("Trip to the lake")
            p.find("More")
            time.sleep(1)
            p.shot("few-7-circle")
            p.back()
            p.find("Clear")
            p.find("Trip to the lake")
            p.back()
            p.find("Mail private, 1")

            step("the same with Ben: nothing of it in Details, five on the page, his folding his own")
            details(p)
            time.sleep(1)
            assert not p.has("Family recipes") and not p.has("Shopping list")
            p.shot("few-8-details")
            p.tap("Apps shared with Ben")
            p.find("All 6: Shopping list")
            his_five = rows(p)
            assert len(his_five) == 5 and not set(his_five) - set(BOTH), his_five
            if reached:
                assert his_five[0] == "Choir", his_five
            p.down_to(f"Unfold: {FOOT}")
            assert not p.has("Mail, 2") and not any(x.startswith("New") for x in texts(p))
            p.shot("few-9-with-ben")
            p.tap(f"Unfold: {FOOT}")
            p.find("Mail, 2")
            p.find("Family, 1")
            assert not p.has("Mail private, 1")
            to_top(p)
            p.tap("All 6: Shopping list")
            p.find("Camping")
            assert not p.has("Attic") and not p.has("New: Shopping list")
            time.sleep(0.6)
            p.shot("few-10-own-with-ben")
            p.tap("Camping")
            p.find("Bananas")

            step("also after Android took the app away: there again, and Back leads the same way")
            taken_away()
            recents()
            p.find("Bananas", secs=60)
            p.back()
            p.find("Cabin")
            assert not p.has("Attic")
            taken_away()
            recents()
            p.find("Cabin", secs=60)
            assert not p.has("Attic") and not p.has("Bananas")
            p.back()
            p.find("Apps with Ben")
            p.find("All 6: Shopping list")
            p.back()
            p.find("Apps shared with Ben")
            crash = sh("logcat", "-d", "-b", "crash")
            assert APP not in crash, crash[-3000:]
            print("all of it", flush=True)
        except BaseException:
            p.shot("few-failed")
            raise
        finally:
            ben.stop()


if __name__ == "__main__":
    main()
    sys.exit(0)
