#!/usr/bin/env python3
"""The page of Apps on the phone (D384): each application once, with its spaces
below it and a way to begin a new one, also of what only came from a friend;
and Back, which leads to where a space, or the shared folder, was opened from,
also after Android took the app away. Pictures go to $OUT/kinds-*.png; with
BEFORE=1 only those of the page, of an app from before this."""
import os
import sys
import tempfile
import time

from apps_phone import APP, Phone, front, set_up, sh, step, until
from kept import recents, taken_away
from people import Person, share

# made up here: no app comes with it
BOOKS = {"name": "Books we have read, and those we mean to read one day", "sentence": "What we have read, and who has it now.",
         "words": "A book has a name.\n",
         "kinds": [{"kind": 1, "name": "book", "within": [0], "fields": [{"key": 1, "name": "name", "type": "text"}]}]}
# what its spaces bring, as whoever made it would have them seen: without one
# it would be a thing of some other program's
BOOKS_LOOK = bytes.fromhex(
    "1d010d053b23613633643565022d0c200d28132b62726f61641a150c300d301c141d0d18143363656e7472651d141d0e0826236e616d65"
    "303b646973706c61790d2408250d181a150d203c102923626f6f6b3b350a080c200d180f2363617264143363656e7472651d0c1d0d080e"
    "081c0c1520236e616d65303b68656164696e67030c150123626f6f6b022d0c200d30133b72656164696e671a0d0c301c0c150d181c0c15"
    "0d001c14252123426f6f6b302b736d616c6c3433636f6c6f757237081520236e616d65303b646973706c6179")
CLUB = {"name": "The reading club", "nodes": [{"kind": "book", "name": "The long winter"}]}
# of the name of one that comes with this, and another all the same
THEIRS = {**BOOKS, "name": "Recipes", "sentence": "Dishes for a crowd."}
CROWD = {"name": "Street party", "nodes": [{"kind": "book", "name": "Soup for sixty"}]}
LONG = {"name": "Everything we need for the summer house before anybody goes there", "nodes": [{"kind": "item", "what": "Candles"}]}
OURS = {"name": "Groceries", "nodes": [{"kind": "item", "what": "Bananas"}]}
KNOWN = [("recipes", "recipes", "recipes-1"), (BOOKS, CLUB, BOOKS_LOOK), (THEIRS, CROWD, BOOKS_LOOK), ("shopping", LONG, None), ("shopping", OURS, None)]


def page(p):
    """What the page of Apps says from its top to its foot, turned as far as it goes."""
    for _ in range(4):
        p.finger((540, 700), (540, 1900))()
    said, last = [], None
    for _ in range(12):
        now = [n["text"] or n["name"] for n in sorted(p.nodes(), key=lambda n: (n["box"][1], n["box"][0])) if n["text"] or n["name"]]
        if now == last:
            break
        said += [x for x in now if x not in said or x == "Recipes"]
        last = now
        p.finger((540, 1700), (540, 900))()
    for _ in range(4):
        p.finger((540, 700), (540, 1900))()
    return said


def order(p, *names):
    said = page(p)
    at = [said.index(n) if n in said else -1 for n in names]
    assert -1 not in at and at == sorted(at), (names, at, said)


def look(p, name):
    p.shot(f"kinds-{name}")
    p.finger((540, 1700), (540, 700))()
    time.sleep(0.6)
    p.shot(f"kinds-{name}-below")
    p.finger((540, 700), (540, 1900))()
    p.finger((540, 700), (540, 1900))()


def dress(p, shapes=(("light", False, 1.0), ("dark", True, 1.0), ("large", False, 1.6), ("largest", False, 2.0))):
    for name, dark, text in shapes:
        p.dark(dark)
        p.size(text)
        time.sleep(2)
        front()
        time.sleep(1.5)
        look(p, name)
    p.dark(False)
    p.size(1.0)
    time.sleep(2)


def details(p):
    """Ben's page."""
    for _ in range(6):
        if p.has("New chat"):
            break
        p.back()
        front()
    p.tap("“Ben”")
    p.tap("Details for Ben")
    p.find("Apps shared with Ben")


def bens(p, what="what is shared with him"):
    until(lambda: p.has("Apps with Ben") and p.has("Family recipes") and not p.has("More") and not p.has("New: Recipes"), what, 20)


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("a new phone, with what Ben shares")
            set_up(p, ben)
            progs = []
            for app, data, how in KNOWN:
                prog, space = share(ben, [], app, data, look=how)
                progs.append((prog, space))
                prog.send({0: 11, 1: space})
                ben.answer("--with", "Ana", "--role", "writer")
                prog.recv()
                front()
                p.tap("Join", secs=60)
                p.find("More", secs=60)
                for _ in range(3):
                    if p.has("New chat"):
                        break
                    p.back()
                    if p.has("All apps"):
                        p.back()
                p.find("New chat")
            p.tap("Apps")
            p.find("Groceries", secs=60)
            time.sleep(1.5)
            if os.environ.get("BEFORE"):
                dress(p)
                return

            step("each application once, with its spaces below it")
            dress(p)
            order(p, "New: Shopping list", LONG["name"], "Groceries", "New: Recipes", "Family recipes",
                  f"New: {BOOKS['name']}", "The reading club", "Street party", "New: Chores", "New: Patterns")
            assert not p.has("New"), "each says of what"

            step("one more of an application that has some")
            p.tap("New: Shopping list")
            p.find("Start it")
            time.sleep(0.8)
            p.shot("kinds-2-name")
            p.type("Hardware")
            p.tap("Start it")
            p.find("New item", secs=40)
            p.tap("All apps")
            order(p, "New: Shopping list", "Groceries", "Hardware", "New: Recipes")

            step("and one of what only came from Ben, which is another of the same")
            p.down_to(f"New: {BOOKS['name']}")
            p.tap(f"New: {BOOKS['name']}")
            p.find("Start it")
            p.type("To read")
            p.tap("Start it")
            p.find("New book", secs=40)
            time.sleep(0.8)
            p.shot("kinds-3-theirs")
            p.tap("All apps")
            order(p, f"New: {BOOKS['name']}", "The reading club", "To read")

            step("opened from what is shared with Ben, Back leads to that and to him, one step at a time")
            details(p)
            time.sleep(0.6)
            p.shot("kinds-4-details")
            assert not p.has("Family recipes"), "none of them stands in his details"
            p.tap("Apps shared with Ben")
            bens(p)
            assert not any((n["text"] or n["name"]).startswith("New") for n in p.nodes()), "nothing new begins there"
            time.sleep(0.6)
            p.shot("kinds-4-with-ben")
            p.tap("Family recipes")
            p.tap("Buttermilk pancakes")
            p.find("Change")
            p.back()
            p.find("Sunday roast")
            p.shot("kinds-5-from-ben")
            p.back()
            bens(p)
            p.shot("kinds-6-back")
            p.tap("Family recipes")
            p.find("Sunday roast")
            p.way_back("Apps with Ben")
            bens(p)

            step("also after Android took the app away")
            p.tap("Family recipes")
            p.find("Sunday roast")
            taken_away()
            recents()
            p.find("Sunday roast", secs=60)
            p.way_back("Apps with Ben")
            bens(p)
            p.back()
            p.find("Apps shared with Ben")
            p.tap("Apps shared with Ben")
            bens(p)

            step("left while it is open: what else is shared with him, and Back is still to him")
            p.down_to("Street party")
            p.tap("Street party")
            p.find("Soup for sixty")
            p.tap("More")
            p.tap("Leave it…")
            p.find("Leave", secs=20)
            p.tap("Leave")
            bens(p)
            until(lambda: not p.has("Street party"), "it is gone", 20)
            p.shot("kinds-7-gone")
            p.back()
            p.find("Apps shared with Ben")

            step("the folder shared with him, from his page")
            p.tap("Files")
            until(lambda: not p.has("Video"), "the folder", 20)
            time.sleep(1)
            p.shot("kinds-8-folder")
            p.back()
            until(lambda: p.has("Video") and p.has("Files"), "his page", 20)

            step("a copy he sent, opened in the conversation")
            prog, space = progs[0]
            prog.send({0: 18, 1: space})
            ben.answer("--space", "Ana")
            prog.recv()
            p.back()
            p.tap("Keep it", secs=60)
            p.tap("In Family recipes", secs=60)
            p.find("More", secs=40)
            # a copy's things are all made at once, so it may be anywhere on the page
            p.down_to("Sunday roast")
            p.back()
            p.find("In Family recipes")
            p.shot("kinds-9-conversation")

            step("and from the page of the apps, or from Apps after all, it is that")
            p.back()
            p.tap("Apps")
            p.tap("Family recipes")
            p.find("More")
            p.down_to("Sunday roast")
            p.back()
            p.find("New: Recipes")
            p.back()
            p.find("New chat")
            crash = sh("logcat", "-d", "-b", "crash")
            assert APP not in crash, crash[-3000:]
            print("all of it", flush=True)
        except BaseException:
            p.shot("kinds-failed")
            raise
        finally:
            ben.stop()


if __name__ == "__main__":
    main()
    sys.exit(0)
