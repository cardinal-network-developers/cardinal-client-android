#!/usr/bin/env python3
"""What somebody was writing, and where they were, when the phone took the app
away behind another: there again from the recent apps and from its icon, and
when the phone is turned; drafts in chats also when it was started again. And
what is not kept that way: recovery words and invitations. By finger.

kept.py [only=chat,list]: CARDINAL_APK must be a debug build (run-as ends it)."""
import os
import re
import sys
import tempfile
import time

from apps_phone import APP, LIB, Phone, adb, front, set_up, sh, step, until
from people import Person, share
from unknown import HOUSE

# the usual ones for a test, of nobody's
WORDS = "abandon " * 23 + "art"
bad = []


def check(what, ok):
    print(("PASS " if ok else "FAIL ") + what, flush=True)
    if not ok:
        bad.append(what)


def true(f, secs=20):
    end = time.time() + secs
    while time.time() < end:
        if f():
            return True
        time.sleep(0.2)
    return False


def words(p):
    return [n["text"] or n["name"] for n in p.nodes() if n["text"] or n["name"]]


def written(p, *texts):
    """All of these stand in fields, each in one."""
    fields = [n["text"] for n in p.nodes() if n["is"] == "EditText"]
    return all(t in fields for t in texts)


def keyboard_away():
    if "mInputShown=true" in sh("dumpsys", "input_method"):
        sh("input", "keyevent", 4)
        time.sleep(0.6)


def field(p, name):
    """The field of a sheet or a page by its name, or by what stands in it."""
    def look():
        all = [n for n in p.nodes() if name in (n["name"], n["text"])]
        return next((n for n in all if n["is"] == "EditText"), all[0] if all else None)
    sh("input", "tap", *until(look, f"the field {name}", 20)["at"])
    time.sleep(0.5)


def pen(p):
    """The one field of a conversation."""
    sh("input", "tap", *until(lambda: next((n for n in p.nodes() if n["is"] == "EditText"), None), "the field to write in", 20)["at"])
    time.sleep(0.5)


def empty(p):
    """A conversation is on the screen, with nothing in its field."""
    return p.has("Send") and not any(n["text"] and not n["text"].startswith("Message ") for n in p.nodes() if n["is"] == "EditText")


def taken_away():
    """As Android does when it is short of memory: behind the home screen, with the state of its screen kept."""
    sh("input", "keyevent", 3)
    time.sleep(3)
    was = sh("pidof", APP).strip()
    assert was.isdigit(), was
    sh("run-as", APP, "kill", "-9", was)
    until(lambda: sh("pidof", APP).strip() != was, "it is gone", 10)
    time.sleep(1)


def icon():
    sh("am", "start", "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER", "-f", "0x10200000", "-n", f"{APP}/network.cardinal.client.MainActivity")


def recents():
    sh("input", "keyevent", "KEYCODE_APP_SWITCH")
    time.sleep(2.5)
    sh("input", "tap", 540, 1100)


def turn(on):
    sh("settings", "put", "system", "accelerometer_rotation", 0)
    sh("settings", "put", "system", "user_rotation", 1 if on else 0)
    time.sleep(3)


def there(p, what, ok, alone=lambda: True, turned=True):
    """It is there each way of coming back, and on a page `alone`, which on its side has Chats beside it."""
    for how, back in (("the recent apps", recents), ("its icon", icon)):
        taken_away()
        back()
        check(f"{what}: taken away, then from {how}", true(lambda: ok() and alone()) or bool(print("  ", words(p))))
    if turned:
        turn(True)
        check(f"{what}: turned", true(lambda: ok(), 10) or bool(print("  ", words(p))))
        turn(False)
        check(f"{what}: and turned back", true(lambda: ok(), 10) or bool(print("  ", words(p))))


def files_with(text):
    """This app's own files a text stands in; the service's are sealed, and not looked at."""
    return [l for l in sh("run-as", APP, "grep", "-rl", f"'{text}'", ".").splitlines() if "files/cardinal/" not in l and "grep" not in l]


def chats(p):
    for _ in range(6):
        if p.has("New chat") and p.has("Settings"):
            return
        if p.has("Chats"):
            p.tap("Chats")
        else:
            p.back()
            icon()
        time.sleep(0.8)
    raise SystemExit(f"no way to Chats: {words(p)}")


def open_chat(p, name):
    chats(p)
    n = until(lambda: next((n for n in p.nodes() if n["text"].strip("“”") == name and n["box"][1] > 250), None), name, 30)
    sh("input", "tap", *n["at"])
    p.find("Send", secs=15)


def chat(p, ben):
    step("a draft in a chat")
    open_chat(p, "Ben")
    pen(p)
    p.type("half a sentence for")
    keyboard_away()
    there(p, "the draft", lambda: written(p, "half a sentence for"), lambda: not p.has("New chat"))
    check("in a file of the app's until then", files_with("half a sentence") == ["./no_backup/drafts"] or bool(print("  ", files_with("half a sentence"))))
    p.shot("kept-1-chat")
    chats(p)
    open_chat(p, "Ben")
    check("it is there after another page too", written(p, "half a sentence for"))
    p.tap("Send")
    check("it goes from the field", true(lambda: empty(p)))
    taken_away()
    recents()
    check("sent, it is no draft any more", true(lambda: empty(p)) and not files_with("half a sentence"))

    pen(p)
    p.type("never mind")
    time.sleep(3)
    for _ in "never mind":
        sh("input", "keyevent", 67)
    keyboard_away()
    taken_away()
    icon()
    check("cleared, it is none either", true(lambda: empty(p)) and not files_with("never mind"))

    step("a message being changed")
    said = until(lambda: next((n for n in p.nodes() if "half a sentence for" in (n["text"] + n["name"]) and n["is"] != "EditText"), None), "the message", 20)
    p.finger(said["at"], hold=0)
    time.sleep(1)
    sh("input", "motionevent", "UP", *said["at"])
    p.tap("Edit")
    time.sleep(0.5)
    sh("input", "keyevent", "KEYCODE_MOVE_END")
    p.type(" Sunday")
    keyboard_away()
    there(p, "the change", lambda: written(p, "half a sentence for Sunday") and p.has("Editing your message"))
    p.tap("Send")
    check("saved, it is the message that is changed", true(lambda: any("half a sentence for Sunday" in m["text"] for m in ben_has(ben)), 30))


def ben_has(ben):
    import cardinal_api
    who = cardinal_api.ask(ben.home / "s", {"cmd": "conversations"})["conversations"][0]["name"]
    return cardinal_api.ask(ben.home / "s", {"cmd": "messages", "who": who})["messages"]


def group(p, ben):
    step("a group being made")
    chats(p)
    p.tap("New chat")
    p.tap("New group")
    field(p, "Name")
    p.type("Supper cl")
    keyboard_away()
    p.tap("Ben", "CheckBox") if p.has("Ben", "CheckBox") else p.tap("Ben")
    ticked = lambda: any(n["on"] for n in p.nodes())
    check("Ben is ticked", true(ticked, 5))
    there(p, "the new group", lambda: written(p, "Supper cl") and ticked())
    p.shot("kept-2-group")
    p.tap("Make group")
    step("a draft in a group")
    open_chat(p, "Supper cl")
    pen(p)
    p.type("who brings the")
    keyboard_away()
    there(p, "the draft in the group", lambda: written(p, "who brings the"), lambda: not p.has("New chat"))
    time.sleep(2)
    p.tap("Details for Supper cl")
    p.down_to("Leave group…")
    p.tap("Leave group…")
    for _ in range(4):
        # whoever owns it says first who looks after it then
        if p.has("Who looks after Supper cl?"):
            p.tap("Ben")
        if p.has("Leave"):
            p.tap("Leave")
        time.sleep(1.5)
    p.find("New chat", secs=60)
    time.sleep(3)
    check("the group left, its draft is gone", not files_with("who brings the"))
    taken_away()
    recents()
    check("and Chats is what there is", true(lambda: p.has("New chat")))


def contact(p, ben):
    step("a contact's name, and an invitation for someone")
    open_chat(p, "Ben")
    p.tap("Details for Ben")
    p.down_to("Name you see")
    field(p, "Ben")
    p.type("jamin at w")
    keyboard_away()
    there(p, "the name", lambda: any("jamin at w" in n["text"] for n in p.nodes() if n["is"] == "EditText"), turned=False)
    chats(p)
    p.tap("New chat")
    p.tap("Invite someone")
    p.tap("Who is it for? (optional)")
    p.type("Cora from")
    keyboard_away()
    there(p, "whom it is for", lambda: written(p, "Cora from"))
    p.shot("kept-3-invite")
    chats(p)
    p.tap("Settings")
    p.tap("Storage")
    title = words(p)[:4]
    taken_away()
    recents()
    check("a page of Settings is the one that comes back", true(lambda: words(p)[:4] == title) or bool(print("  ", title, words(p)[:6])))


def lists(p, ben):
    step("a list being named")
    chats(p)
    p.tap("Apps")
    p.tap("New") if p.has("New") else None
    p.tap("Shopping list")
    p.find("New: Shopping list")
    p.type("Groceries fo")
    keyboard_away()
    there(p, "the name of the new list", lambda: written(p, "Groceries fo") and p.has("New: Shopping list"))
    p.tap("Start it")

    step("a row being added")
    p.tap("New item", secs=40)
    time.sleep(1)
    p.type("Oat mil")
    field(p, "Aisle")
    p.type("Dai")
    keyboard_away()
    there(p, "the row", lambda: written(p, "Oat mil", "Dai"), lambda: p.has("Add"))
    p.shot("kept-4-row")
    p.tap("Add")
    time.sleep(1)
    p.tap("Done")
    p.find("Oat mil")

    step("a row being changed")
    p.tap("More")
    p.tap("Put it on the home screen")
    time.sleep(2)
    p.tap(next(w for w in ("Add to home screen", "Add to Home screen", "Add automatically", "Add") if p.has(w)))
    time.sleep(1.5)
    icon()
    p.tap("Oat mil")
    p.find("Save")
    field(p, "Amount")
    p.type("2 litr")
    keyboard_away()
    there(p, "the change of a row", lambda: written(p, "Oat mil", "2 litr", "Dai"), lambda: p.has("Save"))
    p.shot("kept-5-change")
    taken_away()
    if not p.has("Groceries fo"):
        sh("input", "swipe", 900, 1200, 150, 1200, 200)
        time.sleep(1.5)
    p.tap("Groceries fo")
    check("the change of a row: taken away, then from the list's own icon", true(lambda: written(p, "Oat mil", "2 litr", "Dai")) or bool(print("  ", words(p))))
    p.tap("Save")
    time.sleep(1.5)
    check("saved, it is the same row", true(lambda: any("2 litr" in w for w in words(p)) and not p.has("Save") and len([n for n in p.nodes() if n["is"] == "CheckBox"]) == 1) or bool(print("  ", p.nodes())))
    taken_away()
    recents()
    check("the open list comes back, with no sheet", true(lambda: any("Oat mil" in w for w in words(p)) and p.has("New item")) and not p.has("Save"))
    p.tap("All apps")
    taken_away()
    recents()
    check("and where none was open, none is", true(lambda: p.has("Groceries fo") and p.has("Files")) and not p.has("New item"))

    step("a row in something just made")
    p.tap("New")
    p.tap("Recipes")
    p.find("New: Recipes")
    p.tap("Start it")
    p.tap("New recipe", secs=40)
    time.sleep(1)
    p.type("Tomato soup")
    p.tap("Add")
    time.sleep(1)
    p.tap("Done")
    p.tap("Tomato soup")
    p.find("Change")
    p.tap("Add to this")
    time.sleep(1)
    p.type("Basi")
    keyboard_away()
    there(p, "the row in the recipe", lambda: written(p, "Basi"), lambda: p.has("Add"))
    p.tap("Add")
    time.sleep(1)
    p.tap("Done")
    check("it is in the recipe", true(lambda: p.has("Change") and any("Basi" in w for w in words(p))))


def secret(p, ben):
    # nothing here says what is on the screen, and `main` has it take no picture
    step("an invitation, and recovery words, are not kept")
    chats(p)
    p.tap("New chat")
    p.tap("Use an invitation")
    code = ben.cli("invite", "--address", f"10.0.2.2:{ben.port}", "--name", "Ben").strip()
    p.tap("Paste what they sent you")
    p.type(code[:40])
    keyboard_away()
    turn(True)
    check("turned, the invitation is still in its field", true(lambda: written(p, code[:40]), 10))
    turn(False)
    taken_away()
    recents()
    check("taken away, its page comes back without it", true(lambda: p.has("Connect")) and not any("cardinal:" in n["text"] for n in p.nodes()))
    for what, text, part in (("an invitation", code[:60], code[10:40]), ("recovery words", WORDS, "abandon abandon")):
        open_chat(p, "Ben")
        pen(p)
        p.type(text)
        keyboard_away()
        time.sleep(3)
        check(f"{what} in a chat: in no file of the app's", not files_with(part))
        turn(True)
        check(f"{what} in a chat: still there, turned", true(lambda: any(part in n["text"] for n in p.nodes()), 10))
        turn(False)
        taken_away()
        recents()
        check(f"{what} in a chat: not there again", true(lambda: p.has("Send")) and not any(part in n["text"] for n in p.nodes()))
        check(f"{what} in a chat: nor in a file", not files_with(part))
    chats(p)
    p.tap("Apps")
    if not p.has("New item"):
        p.tap("Groceries fo")
    p.tap("New item")
    time.sleep(1)
    p.type(WORDS)
    field(p, "Aisle")
    p.type("Fro")
    keyboard_away()
    taken_away()
    recents()
    check("recovery words in a row: not there again, and the rest is", true(lambda: written(p, "Fro")) and not any("abandon" in n["text"] for n in p.nodes()))
    p.tap("Done")


def kinds(p, ben):
    step("a row with a day, a choice, a switch and a file (D382)")
    paper = "Water bill.pdf"
    adb("push", LIB.parent / "import/trial/hat.pdf", f"/sdcard/Download/{paper}")
    sh("content", "call", "--uri", "content://media", "--method", "scan_volume", "--arg", "external_primary")
    chats(p)
    theirs, space = share(ben, [], HOUSE, {"name": "The house", "nodes": [{"kind": "bill", "name": "Rent", "due": 0, "how": "Cash"}]})
    theirs.send({0: 11, 1: space})
    ben.answer("--with", "Ana", "--role", "writer")
    theirs.recv()
    icon()
    p.tap("Join", secs=60)
    p.find("Rent", secs=60)
    p.tap("Add to this")
    field(p, "Name")
    p.type("Water")
    keyboard_away()
    p.tap("Choose a day…")
    p.tap("Choose")
    p.tap("Card")
    p.tap("Every month", nth=1)
    p.down_to("Choose a file…")
    p.tap("Choose a file…")
    p.tap(paper, secs=40)
    p.find(paper, secs=40)
    turn(True)
    keyboard_away()  # it is back with the name, over the rest
    for _ in range(8):
        if p.has(paper):
            break
        sh("input", "swipe", 1200, 900, 1200, 450, 400)
    p.find(paper, secs=2)
    turn(False)
    keyboard_away()
    p.down_to(paper)
    check("turned, the file has its name", true(lambda: p.has(paper), 10))
    there(p, "the bill", lambda: written(p, "Water") and p.has("No day") and p.has("Choose a file…") and any(n["on"] for n in p.nodes()), turned=False)
    p.shot("kept-6-kinds")
    p.down_to("Add")
    p.tap("Add")
    bill = until(lambda: next((b for b in theirs.things(space, "bill") if b["name"] == "Water"), None), "Ben has the bill", 30)
    check("the day, the choice and the switch are what they were", (bill["how"], bill["every month"]) == ("Card", True) and abs(bill["due"] - time.time() / 86400) < 2
          or bool(print("  ", bill)))
    check("and the file is chosen again, not said to be there", not bill.get("paper"))
    p.tap("Done")

    step("a row with a time and a number, and nothing written")
    p.tap("Add to this")
    p.tap("Reading")
    p.tap("Now")
    field(p, "Units")
    p.type("4417")
    keyboard_away()
    at = time.time() * 1000
    there(p, "the reading", lambda: written(p, "4417") and p.has("No time"))
    p.shot("kept-7-reading")
    p.tap("Add")
    got = until(lambda: theirs.things(space, "reading"), "Ben has the reading", 30)[0]
    check("the time is the one it had", got["units"] == 4417 and abs(got["when"] - at) < 60_000 or bool(print("  ", got, at)))
    p.tap("Done")


def again(p, ben):
    step("the phone started again")
    open_chat(p, "Ben")
    pen(p)
    p.type("before the phone went off")
    keyboard_away()
    sh("input", "keyevent", 3)
    time.sleep(2)
    adb("reboot")
    time.sleep(15)
    until(lambda: sh("getprop", "sys.boot_completed").strip() == "1", "the phone starts", 300)
    time.sleep(15)
    sh("input", "keyevent", 82)
    icon()
    true(lambda: p.has("New chat") or p.has("Send"), 90)
    open_chat(p, "Ben")
    check("the draft is there", true(lambda: written(p, "before the phone went off")))


def main():
    parts = {f.__name__: f for f in (chat, group, contact, lists, secret, kinds, again)}
    only = next((a[5:].split(",") for a in sys.argv[1:] if a.startswith("only=")), list(parts))
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("a new phone")
            shot, p.shot = p.shot, lambda name: None
            set_up(p, ben)
            sh("logcat", "-b", "crash", "-c")
            for name in only:
                # recovery words are in no picture, not even one of what went wrong
                p.shot = (lambda name: None) if name == "secret" else shot
                try:
                    parts[name](p, ben)
                except (Exception, SystemExit) as e:
                    # what stands on the screen may be what no picture is to have
                    check(f"{name} goes through ({type(e).__name__}: {'' if name == 'secret' else str(e)[:300]})", False)
                    turn(False)
                    sh("am", "force-stop", APP)
                    icon()
                    time.sleep(4)
            crash = sh("logcat", "-d", "-b", "crash")
            check("nothing fell over", APP not in crash or bool(print(re.sub(r"(?i)(abandon\s+)+", "…", crash)[-3000:])))
        finally:
            ben.stop()


if __name__ == "__main__":
    main()
    print(f"\n{len(bad)} failed" if bad else "\nnone failed", flush=True)
    sys.exit(bool(bad))
