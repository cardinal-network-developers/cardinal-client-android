#!/usr/bin/env python3
"""Apps on the phone (D372), by finger: with only this app there, Join opens
what is shared, with nothing asked about programs; the ways back; one of a
person's own from the first thing in it to its end; the 24 recovery words; an
icon of its own on the home screen. Pictures go to $OUT/phone-*.png."""
import os
import re
import subprocess
import tempfile
import time

from apps_phone import APP, Phone, front, set_up, sh, step, until
from people import Person, Program, share

RENAME, SEND, COPY, DELETE, LEAVE, WHO, ICON = "Rename…", "Send someone a copy…", "Make my own copy", "Delete it…", "Leave it…", "Who is in it", "Put it on the home screen"
# the usual ones for a test, of nobody's
WORDS = "abandon " * 23 + "art"


def home(p):
    """The home screen, at the page of it where the icon is."""
    sh("input", "keyevent", 3)
    time.sleep(2)
    if not p.has("Saturday"):
        sh("input", "swipe", 900, 1200, 150, 1200, 200)
        time.sleep(1)


def offers(p, shot=None):
    """What the menu of an open space offers."""
    p.tap("More")
    p.find("Look")
    time.sleep(0.5)
    if shot:
        p.shot(shot)
    got = [n["text"] for n in p.nodes()]
    p.back()
    return [w for w in ("Share…", SEND, COPY, WHO, ICON, RENAME, DELETE, LEAVE, "Use this look for everyone") if w in got]


def pick(p, what):
    p.tap("More")
    p.tap(what)


def spaces(p, name):
    return [x[1] for x in p.ask({0: 5}).get(2, []) if x[2] == name]


def add(p, *names):
    for n in names:
        p.type(n)
        p.tap("Add")
        time.sleep(0.8)
    p.tap("Done")


def in_front(app):
    return app in "".join(l for l in sh("dumpsys", "window").splitlines() if "mCurrentFocus" in l)


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("a new phone, with this app and no other of Cardinal's")
            set_up(p, ben)
            others = [l for l in sh("pm", "list", "packages").split() if "cardinal" in l]
            assert others == [f"package:{APP}"], others
            recipes, space = share(ben, [], "recipes", "recipes", look="recipes-1")
            recipes.send({0: 11, 1: space})
            ben.answer("--with", "Ana", "--role", "writer")
            recipes.recv()

            step("Join, and there is a recipe on the screen, with nothing asked")
            front()
            p.find("Join", secs=60)
            p.shot("phone-1-offered")
            x, y = p.find("Join")["at"]
            began = time.time()
            sh("input", "tap", x, y)
            p.find("Sunday roast")
            took = time.time() - began
            print(f"    {took:.2f} s, with up to 3 of them for looking", flush=True)
            assert took < 10, took
            time.sleep(1.5)
            p.shot("phone-2-joined")

            step("a tap opens one with all of it, and every page has its way back in sight")
            p.tap("Buttermilk pancakes")
            p.find("Change")
            time.sleep(1)
            p.shot("phone-3-one")
            p.tap("Family recipes")
            p.find("Sunday roast")
            got = offers(p, "phone-4-menu")
            assert got == ["Share…", SEND, COPY, WHO, ICON, RENAME, LEAVE], got
            pick(p, WHO)
            p.find("Who is in Family recipes")
            p.find("Ben")
            time.sleep(0.5)
            p.shot("phone-5-who")
            p.tap("Close")
            # opened from Chats, where the offer stood, and so back to them
            p.tap("Chats")
            p.find("New chat")
            p.tap("Apps")
            p.find("Family recipes")
            time.sleep(0.5)
            p.shot("phone-6-list")
            assert p.has("Chats") and p.has("Files"), "the other places are in sight"

            step("on the page of the one it is shared with, to open")
            p.tap("Chats")
            # who only says their own name stands in quotes
            p.tap("“Ben”")
            p.tap("Details for Ben")
            p.tap("Apps shared with Ben")
            p.find("Apps with Ben")
            p.shot("phone-7-person")
            p.tap("Family recipes")
            p.find("Sunday roast")
            time.sleep(0.5)
            p.shot("phone-7-from-ben")
            p.way_back("Apps with Ben")
            p.find("Family recipes")
            assert not p.has("New: Recipes"), "what is shared with him, not all of them"
            p.tap("Family recipes")
            p.find("Sunday roast")

            step("an invitation opened as a link comes in over it, connects nobody, and Apps is as it was after")
            code = ben.cli("invite", "--address", f"10.0.2.2:{ben.port}", "--name", "Ben").strip()
            sh("am", "start", "-a", "android.intent.action.VIEW", "-d", f"'{code}'", "-p", APP)
            p.find("Connect")
            assert any(code in n["text"] for n in p.nodes()), "the link is in the field"
            p.shot("phone-7-link")
            assert not p.has("Sunday roast"), "the recipes are not in the way"
            p.back()
            p.tap("Apps")
            until(lambda: p.has("Family recipes"), "the recipes again")
            if p.has("All apps"):
                p.tap("All apps")
            p.find("New: Recipes")

            step("one of her own, begun here")
            p.tap("New: Shopping list")
            p.find("Start it")
            time.sleep(0.5)
            p.shot("phone-9-name")
            p.type("Groceries")
            p.tap("Start it")
            p.find("Groceries", secs=40)
            p.tap("New item")
            time.sleep(0.8)
            add(p, "Bananas", "Rye flour")
            p.find("Bananas")
            time.sleep(0.5)
            p.shot("phone-10-begun")

            step("the 24 recovery words are not kept, and what they are is said")
            p.tap("New item")
            time.sleep(0.8)
            # in pieces, as a phone that is busy drops keys from one long one
            for at in range(0, len(WORDS), 32):
                p.type(WORDS[at:at + 32])
            until(lambda: any(len(n["text"].split()) == 24 for n in p.nodes()), "all 24 of them")
            p.tap("Add")
            # no picture of this one: a drive stores none of recovery words
            p.find("These look like your 24 recovery words")
            time.sleep(0.5)
            p.tap("Take them out")
            time.sleep(0.8)
            assert not any("abandon" in n["text"] for n in p.nodes()), "the field is empty"
            p.tap("Done")
            assert not any("abandon" in n["text"] for n in p.nodes())
            log = subprocess.run([os.path.expandvars("$ANDROID_HOME/platform-tools/adb"), "-s", f"emulator-{os.environ['LOOK_EMULATOR']}", "logcat", "-d"], capture_output=True, text=True, errors="replace").stdout
            # what `adb shell input` was told to type is the drive's own
            told = [l for l in log.splitlines() if re.search(r"\babandon\b", l) and "input" not in l.lower() and "adbd" not in l]
            assert not told, told[:3]

            step("another name, asked as everywhere in Cardinal")
            got = offers(p)
            assert got == ["Share…", SEND, COPY, ICON, RENAME, DELETE], got
            pick(p, RENAME)
            time.sleep(1)
            p.shot("phone-12-rename")
            p.tap("Groceries", "EditText")
            sh("input", "keycombination", 113, 29)
            p.type("Saturday")
            p.tap("Rename")
            p.find("Saturday", secs=20)
            p.find("Bananas")

            step("shared from here, and Ben takes it")
            pick(p, "Share…")
            p.find("Ben", secs=20)
            time.sleep(0.8)
            p.shot("phone-13-share")
            asked = " ".join(n["text"] for n in p.nodes())
            assert "Saturday" in asked and "wants" not in asked, asked
            p.tap("Ben")
            p.tap("Share")
            until(lambda: "Saturday" in ben.cli("apps", "offers"), "Ben is offered it", 60)
            ben.cli("apps", "join", "Saturday")
            b = Program(ben, "shopping")
            his = until(lambda: spaces(b, "Saturday"), "Ben has it", 60)[0]
            until(lambda: len(b.things(his, "item")) == 2, "with what is in it", 60)
            b.write(his, [b.make(his, "item", what="Oats")])
            p.line("Oats", 60)
            got = offers(p)
            assert LEAVE not in got or DELETE not in got, got

            step("Ben's device is off: whom a tick waits for is said, and no longer once he has it")
            ben.stop()
            p.tap("Bananas", "CheckBox")
            p.find("Waiting to reach Ben", secs=40)
            time.sleep(0.5)
            p.shot("phone-13-waiting")
            ben.serve()
            until(lambda: not p.has("Waiting to reach Ben"), "he has it", 120)
            # and it is not finished after all, for what comes
            pick(p, "Undo")
            p.line("Bananas")

            step("a copy of one recipe for Ben")
            p.tap("All apps")
            p.tap("Family recipes")
            p.tap("Buttermilk pancakes")
            p.find("Change")
            pick(p, SEND)
            p.find("Ben", secs=20)
            time.sleep(0.8)
            p.shot("phone-14-send")
            p.tap("Ben")
            p.tap("Send")
            until(lambda: re.search(r"cardinal2 keep Ana ([0-9a-f]+)", ben.cli("messages", "Ana")), "a copy came to Ben", 60)
            p.find("Buttermilk pancakes")
            p.tap("Family recipes")

            step("a copy of her own of all of it, which is only hers, and is deleted")
            pick(p, COPY)
            time.sleep(4)
            p.shot("phone-15-copied")
            got = offers(p)
            assert DELETE in got and WHO not in got, got
            pick(p, DELETE)
            p.find("Delete", secs=20)
            time.sleep(0.8)
            p.shot("phone-16-delete")
            p.tap("Delete")
            p.find("Apps", secs=20)
            time.sleep(1)
            p.shot("phone-17-deleted")
            assert sum(n["text"] == "Family recipes" for n in p.nodes()) == 1

            step("an icon of its own on the home screen, that opens it")
            p.tap("Saturday")
            p.find("Bananas")
            pick(p, ICON)
            time.sleep(2)
            p.shot("phone-18-icon-asked")
            p.tap(next(w for w in ("Add to home screen", "Add to Home screen", "Add automatically", "Add") if p.has(w)))
            time.sleep(1.5)
            front()
            if p.has("All apps"):
                p.tap("All apps")
            home(p)
            p.shot("phone-19-home")
            p.tap("Saturday")
            p.line("Bananas")
            time.sleep(0.5)
            assert in_front(APP)

            step("and when the app was not running")
            sh("am", "force-stop", APP)
            home(p)
            began = time.time()
            p.tap("Saturday")
            p.line("Bananas", 60)
            print(f"    {time.time() - began:.2f} s", flush=True)

            step("left: it is gone here, and Ben keeps his")
            pick(p, LEAVE)
            p.find("Leave", secs=20)
            time.sleep(0.8)
            p.shot("phone-20-leave")
            p.tap("Leave")
            time.sleep(3)
            p.shot("phone-21-left")
            print("all of it", flush=True)
        except BaseException:
            p.shot("failed")
            raise
        finally:
            ben.stop()


if __name__ == "__main__":
    main()
