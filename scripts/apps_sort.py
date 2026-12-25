#!/usr/bin/env python3
"""A list sorted for oneself on the phone (D385), by finger: from the menu, A to
Z and an order of one's own, where a thing and a whole aisle are dragged, or
moved from their menus; which writes nothing in the list, is there on a
computer of the same person and comes back from it, and is there after the app
was away. Pictures go to $OUT/sort-*.png."""
import os
import tempfile
import time

import cardinal_api
from apps_phone import APP, Phone, adb, front, set_up, sh, step, until
from people import Person, Window, share, shown

FRUIT, DAIRY, BAKING, REST = "Fruit and vegetables", "Dairy", "Baking", "Everything else"
AISLES = [FRUIT, DAIRY, BAKING, REST]
SORTS = ["List order", "A to Z", "My order"]
AGAIN = "Start again from the list order"
THINGS = ["Bananas", "Carrots", "Spinach", "Buttermilk", "Eggs", "Butter", "Rye flour", "Birthday candles", "Dog food", "Light bulbs",
          "Yoghurt", "Pears", "Apples", "Tea"]


def stands(p):
    """The things and the aisles that are on the screen, from its top."""
    out = {}
    for n in p.nodes():
        for words in (n["text"], n["name"]):
            name = (words or "").split(", ")[0]
            if name in THINGS + AISLES and n["box"][1] < n["box"][3]:
                out[name] = min(out.get(name, 9999), n["at"][1])
    return sorted(out, key=out.get)


def order(p, *names, secs=20):
    """These stand in this order, whatever is between them."""
    last = []

    def look():
        last[:] = stands(p)
        at = [last.index(n) if n in last else -1 for n in names]
        return -1 not in at and at == sorted(at)
    try:
        until(look, "", secs)
    except SystemExit:
        raise SystemExit(f"not {names}, but {last}")


def menu(p):
    """What the menu offers of all this."""
    p.tap("More")
    p.find("Look")
    time.sleep(0.5)
    all = [n["text"] for n in p.nodes()]
    p.back()
    return [w for w in SORTS + [AGAIN] if w in all]


def pick(p, what):
    p.tap("More")
    p.tap(what)
    time.sleep(0.6)


def middle(p, name):
    return p.line(name)["at"] if name not in AISLES else p.find(name)["at"]


def drag(p, name, to, after=True, shot=None):
    """Held until it is in the hand, and put past another."""
    (_, y), (_, ty) = middle(p, name), middle(p, to)
    up = p.finger((400, y), (400, ty + (50 if after else -50)), hold=0.9, way=0.8)
    if shot:
        p.shot(shot)
    up()
    time.sleep(0.6)


def held(p, name):
    """The menu of a thing, or of an aisle: held, and let go where it is."""
    _, y = middle(p, name)
    p.finger((400, y), hold=0.9)()


def drive(p, root, ben):
    step("a new phone, and a list Ben shares")
    set_up(p, ben)
    prog, space = share(ben, [], "shopping", "shopping")
    prog.send({0: 11, 1: space})
    ben.answer("--with", "Ana", "--role", "writer")
    prog.recv()
    front()
    p.tap("Join", secs=60)
    order(p, FRUIT, "Bananas", "Carrots", DAIRY, "Buttermilk", "Butter", BAKING, "Rye flour", REST, "Light bulbs", secs=60)

    def things():
        return sorted(prog.things(space, "item"), key=lambda t: t["id"])
    was = things()

    step("the menu has the three ways, and the list stands as everyone has it")
    p.tap("More")
    p.find("A to Z")
    time.sleep(0.6)
    p.shot("sort-1-menu")
    p.back()
    assert menu(p) == SORTS
    p.shot("sort-2-list-order")

    step("A to Z: one run by name, without the aisles, what is got in its place among them, and nothing to drag")
    pick(p, "A to Z")
    order(p, "Bananas", "Birthday candles", "Butter", "Buttermilk", "Carrots", "Dog food", "Eggs", "Light bulbs", "Rye flour", "Spinach")
    assert not [x for x in stands(p) if x in AISLES], stands(p)
    p.shot("sort-3-a-to-z")
    drag(p, "Bananas", "Butter")
    if p.has("Change…"):
        p.back()
    order(p, "Bananas", "Birthday candles", "Butter")

    step("My order begins as the list is; a thing is dragged, and then a whole aisle")
    pick(p, "My order")
    # said for a few seconds, which is less than looking for it by name may take
    p.shot("sort-4-my-order-begun")
    order(p, FRUIT, "Bananas", "Carrots", DAIRY, "Buttermilk", "Butter", BAKING, "Rye flour", REST, "Light bulbs")
    assert menu(p) == SORTS, "there is nothing to begin again from yet"
    drag(p, "Buttermilk", "Butter", shot="sort-5-thing-in-hand")
    order(p, DAIRY, "Butter", "Buttermilk", BAKING)
    drag(p, BAKING, DAIRY, after=False, shot="sort-6-aisle-in-hand")
    order(p, BAKING, "Rye flour", "Birthday candles", DAIRY, "Butter", "Buttermilk")

    step("and from the menu of an aisle, and of a thing")
    held(p, REST)
    p.find("Move up")
    time.sleep(0.4)
    p.shot("sort-7-aisle-menu")
    assert not p.has("Move down") and not p.has("Delete")
    p.tap("Move up")
    order(p, BAKING, REST, "Light bulbs", DAIRY, "Butter")
    held(p, "Carrots")
    p.find("Move up")
    time.sleep(0.4)
    p.shot("sort-8-thing-menu")
    assert p.has("Delete") and p.has("Change…") and not p.has("Move down")
    p.tap("Move up")
    order(p, FRUIT, "Carrots", "Bananas", BAKING, "Rye flour", REST, "Light bulbs", DAIRY, "Butter", "Buttermilk")
    p.shot("sort-9-my-order")
    mine = stands(p)

    step("nothing was written in the list")
    time.sleep(4)
    assert things() == was

    step("a computer of hers has it so, with nothing asked")
    cardinal_api.phone_asker(lambda *a, **k: adb(*a, **k), root)

    def typed(code, at):
        r = cardinal_api.ask_phone(adb, APP, {"cmd": "pair-type", "code": code, "at": f"10.0.2.2:{at}"}, 120)
        assert r.get("ok"), r
    also = Person(root, "Ana", also=lambda d: shown(d, typed))
    try:
        w = Window(also)
        there = until(lambda: w.space("Shopping"), "the list is there", 120)
        doc = {t["id"][:16]: t["what"] for t in was}
        until(lambda: w.stand(there)[2] == [FRUIT, BAKING, REST, DAIRY], "the aisles are as here", 60)
        by, ids, groups = w.stand(there)
        assert by == 2, by
        assert len(ids) == len(doc), (len(ids), len(doc))

        step("and what is arranged there is so here, while it is open")
        r = w.ask({0: 23, 1: there, 3: {1: [{1: 1, 2: ids, 3: [{1: 3, 2: [DAIRY, FRUIT, BAKING, REST]}]}]}})
        assert r[0] == 0
        order(p, DAIRY, "Butter", FRUIT, "Carrots", BAKING, "Rye flour", REST, "Light bulbs", secs=60)

        step("moved, and the app taken away at once after: it is there again, here and there")
        drag(p, DAIRY, FRUIT)
        order(p, FRUIT, "Carrots", "Bananas", DAIRY, "Butter", BAKING, REST)
        sh("input", "keyevent", 3)
        time.sleep(3)
        sh("am", "force-stop", APP)
        time.sleep(1)
        front()
        p.tap("Apps", secs=60)
        p.tap("Shopping", secs=60)
        order(p, FRUIT, "Carrots", "Bananas", DAIRY, "Butter", BAKING, REST, secs=60)
        until(lambda: w.stand(there)[2] == [FRUIT, DAIRY, BAKING, REST], "the aisles are as here", 90)
    finally:
        also.stop()
    mine = stands(p)

    step("the list order is there as it was; and begun again from it, with a way to take that back")
    pick(p, "List order")
    order(p, FRUIT, "Bananas", "Carrots", DAIRY, "Buttermilk", "Butter", BAKING, REST)
    pick(p, "My order")
    until(lambda: stands(p) == mine, "her own again", 20)
    pick(p, AGAIN)
    order(p, FRUIT, "Bananas", "Carrots", DAIRY, "Buttermilk", "Butter")
    p.shot("sort-10-begun-again")
    p.tap("Undo")
    until(lambda: stands(p) == mine, "her own again", 20)
    assert things() == was

    step("large words, and at night")
    for name, dark, text in (("night", True, 1.0), ("large", False, 1.6), ("largest", False, 2.0)):
        p.dark(dark)
        p.size(text)
        time.sleep(2)
        front()
        time.sleep(1.5)
        p.shot(f"sort-{name}")
        p.tap("More")
        time.sleep(1)
        p.shot(f"sort-{name}-menu")
        p.finger((700, 1500), (700, 900))()
        p.shot(f"sort-{name}-menu-below")
        p.back()
    p.dark(False)
    p.size(1.0)
    time.sleep(2)
    front()

    step("what she may only read is sorted all the same, and dragged")
    data = {"name": "The club's list", "nodes": [{"kind": "item", "what": w, "aisle": i} for w, i in (("Pears", "Fruit"), ("Apples", "Fruit"), ("Tea", "Drinks"))]}
    AISLES.extend(["Fruit", "Drinks"])
    q, theirs = share(ben, [], "shopping", data)
    q.send({0: 11, 1: theirs})
    ben.answer("--with", "Ana", "--role", "reader")
    q.recv()
    front()
    for _ in range(4):
        if p.has("New chat"):
            break
        p.back()
        front()
    p.tap("Join", secs=60)
    order(p, "Fruit", "Pears", "Apples", "Drinks", "Tea", secs=60)
    pick(p, "My order")
    drag(p, "Pears", "Apples")
    order(p, "Fruit", "Apples", "Pears", "Drinks")
    drag(p, "Drinks", "Fruit", after=False)
    order(p, "Drinks", "Tea", "Fruit", "Apples", "Pears")
    held(p, "Fruit")
    p.find("Move up")
    assert not p.has("Delete")
    p.back()
    p.shot("sort-11-reader")


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            drive(p, root, ben)
        except BaseException:
            p.shot("sort-failed")
            raise
        finally:
            p.dark(False)
            p.size(1.0)
            ben.stop()
    print("all of it")


if __name__ == "__main__":
    main()
