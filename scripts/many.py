#!/usr/bin/env python3
"""A pattern of 600 rows on a slow device (D373): how long it takes from a tap
until it is seen, from opening it until it is there, and to go to a row in the
whole of it. Run it with LOOK_MEMORY=2048 LOOK_CORES=2 and an emulator of its
own; once started, that is held to as many of this computer's processors as
SLOW says (one)."""
import os
import re
import subprocess
import tempfile
import time

from apps_phone import APP, Phone, front, set_up, sh, step, until
from bring import down
from patterns import band, words
from people import Person, share

ROWS = 600
DONE = 440
# from here on each has four parts, as those of the throw have eleven
PARTS = 460


def pattern():
    """The last of them have four parts each, and most of the first are done."""
    def key(n):
        return f"01a2a126bd{n:08x}"
    rows = []
    for i in range(1, ROWS + 1):
        r = {"kind": "row", "name": f"Row {i}", "part": f"Panel {(i - 1) // 100 + 1}", "count": f"{170 + i % 9} sts", "order": key(i * 16),
             "words": f"K{i % 7 + 1}, *yo, k2tog, k{i % 5 + 1}, ssk, yo, p{i % 4 + 1}; rep from * to last {i % 7 + 1} sts, k{i % 7 + 1}."}
        if i <= DONE:
            r["done"] = 1
        if i > PARTS:
            r["in"] = [{"kind": "section", "name": f"Part {j}", "words": f"K{j}, yo, k2tog, k{i % 5 + 1}.", "order": key(i * 16 + j)} for j in range(1, 5)]
        rows.append(r)
    return {"name": "Knitting", "nodes": [{"kind": "pattern", "name": "Six Hundred", "craft": "Knitting", "order": key(0), "in": rows}]}


def took(tag="a tap"):
    return [tuple(map(int, m)) for m in re.findall(tag + r": worked out in (\d+) ms, drawn in (\d+)", sh("logcat", "-d", "-s", "look:D"))]


def middle(all):
    all = sorted(all)
    return all[len(all) // 2]


def frames(what):
    s = sh("dumpsys", "gfxinfo", APP)
    n = {k: re.search(k + r": (\S+)", s) for k in ("Total frames rendered", "50th percentile", "90th percentile", "99th percentile")}
    print(f"    {what}:", ", ".join(f"{k} {v[1]}" for k, v in n.items() if v), flush=True)


def ticks(p, what, n):
    x, y = band(p)
    sh("logcat", "-c")
    sh("dumpsys", "gfxinfo", APP, "reset")
    for _ in range(n):
        sh("input", "tap", x, y)
        time.sleep(1.2)
    time.sleep(3)
    taps = took()
    print(f"    {len(taps)} {what}: worked out in {middle([a for a, _ in taps])} ms, at most {max(a for a, _ in taps)};"
          f" seen after {middle([b for _, b in taps])} ms, at most {max(b for _, b in taps)}", flush=True)
    frames(what)
    assert len(taps) == n, taps


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            set_up(p, ben)
            sh("setprop", "log.tag.look", "DEBUG")
            step(f"{ROWS} rows come to the phone")
            prog, space = share(ben, [], "patterns", pattern())
            prog.send({0: 11, 1: space})
            ben.answer("--with", "Ana", "--role", "writer")
            prog.recv()
            front()
            began = time.time()
            p.tap("Join", secs=120)
            p.line("Six Hundred", 240)
            print(f"    there after {time.time() - began:.0f} s", flush=True)
            time.sleep(20)
            slow = os.environ.get("SLOW", "1")
            if p.proc:
                mine = sorted(os.sched_getaffinity(0))[-int(slow):]
                subprocess.run(["taskset", "-acp", ",".join(map(str, mine)), str(p.proc.pid)], stdout=subprocess.DEVNULL, check=True)
                print(f"    from here on {slow} processor(s) for all of the phone", flush=True)
            time.sleep(5)

            step("it is opened")
            x, y = p.line("Six Hundred", 60)["at"]
            sh("dumpsys", "gfxinfo", APP, "reset")
            sh("logcat", "-c")
            sh("input", "tap", x, y)
            p.find("One back", secs=60)
            time.sleep(3)
            frames("opening")
            p.shot("many-1-open")

            print(f"    seen {took()[-1][1]} ms after the tap", flush=True)

            step("one after another, rows and then parts of rows")
            ticks(p, "rows", 20)
            ticks(p, "parts of rows", 20)
            print("    ", words(p)[:8], flush=True)
            p.shot("many-2-ticked")

            step("the whole of it, and through it with a finger")
            down(p, "The whole pattern")
            sh("logcat", "-c")
            p.tap("The whole pattern", secs=60)
            time.sleep(4)
            print(f"    folded out {took()[-1][1]} ms after the tap", flush=True)
            p.shot("many-3-whole")
            sh("dumpsys", "gfxinfo", APP, "reset")
            w, h = map(int, re.findall(r"\d+", sh("wm", "size"))[-2:])
            for _ in range(12):
                sh("input", "swipe", w // 2, h * 3 // 4, w // 2, h // 4, 200)
                time.sleep(0.5)
            time.sleep(2)
            frames("scrolling")
            p.shot("many-4-through")
            print("    memory", re.findall(r"TOTAL PSS:\s+(\d+)", sh("dumpsys", "meminfo", APP)), "kB", flush=True)
        finally:
            ben.stop()
    print("all well")


if __name__ == "__main__":
    main()
