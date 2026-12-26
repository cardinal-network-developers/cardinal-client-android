#!/usr/bin/env python3
"""Pictures of Apps (D372) on a phone and on a tablet, upright and on its
side: the list, one of each application by its first look, one opened, a
sheet, and two applications Cardinal does not know; light and dark, small and
large words. They go to $OUT/apps-*.png, to be looked at."""
import json
import os
import sys
import tempfile
import time

from apps_phone import LIB, Phone, front, set_up, step
from people import Person, share
from unknown import EATEN, EATING, TRAVELLED, TRIPS

KNOWN = [("shopping", "shopping", "shopping-1", None), ("chores", "chores", "chores-1", None), ("recipes", "recipes", "recipes-1", "Buttermilk pancakes"),
         (EATING, EATEN, None, "The Brass Ladle"), (TRIPS, TRAVELLED, None, "The lake house")]
# these bring no look, and stand with what other programs keep (D386)
FOOT = {EATEN["name"]: EATING["name"], TRAVELLED["name"]: TRIPS["name"]}
TABLET = (1600, 2560, 320)
ON_ITS_SIDE = (2560, 1600, 320)
SHAPES = {"light": {}, "dark": {"dark": True}, "small": {"text": 0.85}, "large": {"text": 1.6},
          "tablet": {"shape": TABLET}, "side": {"shape": ON_ITS_SIDE}, "tablet-dark": {"shape": TABLET, "dark": True}, "side-large": {"shape": ON_ITS_SIDE, "text": 1.4}}


def main(only):
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            set_up(p, ben)
            names = []
            for app, data, look, _ in KNOWN:
                prog, space = share(ben, [], app, data, look=look)
                prog.send({0: 11, 1: space})
                ben.answer("--with", "Ana", "--role", "writer")
                prog.recv()
                names.append(data["name"] if isinstance(data, dict) else json.loads((LIB / f"data/{data}.json").read_text())["name"])
                front()
                p.find("Join", secs=60)
                if len(names) == 2:
                    p.shot("apps-offered")
                p.tap("Join")
                p.find("More", secs=60)
                p.tap("Chats")
                p.find("New chat")
            p.tap("Apps")
            p.find(names[0], secs=60)
            p.down_to("Unfold: From other programs")
            p.tap("Unfold: From other programs")
            for tag, how in SHAPES.items():
                if only and tag not in only:
                    continue
                step(tag)
                p.shape(*how.get("shape", ()))
                p.size(how.get("text", 1.0))
                p.dark(how.get("dark", False))
                front()
                p.find("Apps", secs=60)
                for _ in range(4):
                    p.finger((540, 700), (540, 1900))()
                p.find(names[0], secs=60)
                time.sleep(1)
                p.shot(f"apps-{tag}-list")
                for i, (name, (*_, one)) in enumerate(zip(names, KNOWN)):
                    if name in FOOT:
                        p.down_to(f"{FOOT[name]}, 1")
                        # at the very foot, and not half behind the edge
                        p.finger((540, 1200), (540, 650))()
                        p.tap(f"{FOOT[name]}, 1")
                        p.tap(name)
                    else:
                        # below its application, which may be called the same
                        p.down_to(name)
                        p.tap(name, nth=len([n for n in p.nodes() if n["name"] == f"New: {name}"]))
                    p.find("More")
                    time.sleep(2)
                    p.shot(f"apps-{tag}-{i}")
                    if one:
                        p.down_to(one)
                        p.tap(one)
                        p.find("Change")
                        time.sleep(1.2)
                        p.shot(f"apps-{tag}-{i}-one")
                        if i == 2:
                            p.tap("Change")
                            time.sleep(1.5)
                            p.shot(f"apps-{tag}-{i}-sheet")
                            p.back()
                            if not p.has("More"):
                                p.back()
                        p.back()
                        if i == 2:
                            # one that has nothing in it yet
                            p.down_to("Sunday roast")
                            p.tap("Sunday roast")
                            p.find("Change")
                            time.sleep(1.2)
                            p.shot(f"apps-{tag}-{i}-bare")
                            p.back()
                    if name in FOOT:
                        p.back()
                        p.find(name)
                        p.back()
                    else:
                        p.tap("All apps")
                    p.find("Apps")
            print("all of it", flush=True)
        except BaseException:
            p.shot("failed")
            raise
        finally:
            ben.stop()


if __name__ == "__main__":
    main(sys.argv[1:])
