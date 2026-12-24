#!/usr/bin/env python3
"""Two devices in one pattern that cannot reach each other for a while (D373):
what was ticked on one, on the other, on both, and where a round ends on both.
Each time they must end at one place, and at one that makes sense to who
knits. The phone is ticked by finger; the other is a service on this computer,
and what it ticks is written as the app writes it: one tap, one thing."""

import os
import tempfile
import time

from apps_phone import Phone, front, set_up, sh, step, until
from patterns import band, words
from people import Person, share

LOOP = 1


def often(t):
    """How often it was done: the most, where two said it at once."""
    n = t.get("lap") or 0
    return max(v[1] for v in n) if isinstance(n, list) else n


class Other:
    """The device that is not in the hand."""

    def __init__(self, prog, space):
        self.prog, self.space = prog, space
        self.part = next(f["key"] for f in prog.kinds["section"]["fields"] if f["name"] == "lap")

    def rows(self):
        """Those that go round, in their order: what each part of them says."""
        rows = sorted((r for r in self.prog.things(self.space, "row") if r.get("loop") == LOOP), key=lambda r: r["order"])
        parts = self.prog.things(self.space, "section")
        first = rows[0]["order"]
        inside = sorted((s for s in parts if s["order"] > first), key=lambda s: s["order"])
        out = []
        for i, r in enumerate(rows):
            end = rows[i + 1]["order"] if i + 1 < len(rows) else "~"
            out.append((r, [s for s in inside if r["order"] < s["order"] < end]))
        return out

    def parts(self):
        """Each part and how often it was done: by itself, or with its whole row."""
        return [(s, max(often(s), often(r))) for r, all in self.rows() for s in all]

    def tick(self, n=1):
        """The part it is at, which is the first that was done the fewest times: and the next, and so on."""
        for _ in range(n):
            parts = self.parts()
            least = min(n for _, n in parts)
            s = next(s for s, n in parts if n == least)
            self.prog.ask({0: 8, 1: self.space, 2: [{0: 33, 1: s["id"], 2: self.part, 3: least + 1}]})

    def counts(self):
        """How often each part was done, all in their order."""
        return [n for _, n in self.parts()]


def apart(on):
    sh("cmd", "connectivity", "airplane-mode", "enable" if on else "disable")
    time.sleep(1)


def at(p):
    """The row, the time round, and how much of the row is done, on the phone."""
    w = words(p)
    row = next(x for x in w if x.startswith("Row "))
    lap = next((x for x in w if x == "Time" or x.startswith("Time ")), None)
    return row, lap, next((x for x in w if " of 11" in x), None)


def tick(p, n):
    for _ in range(n):
        sh("input", "tap", *band(p))
        time.sleep(0.6)


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("one pattern, on two")
            set_up(p, ben)
            prog, space = share(ben, [], "patterns", "patterns")
            prog.send({0: 11, 1: space})
            ben.answer("--with", "Ana", "--role", "writer")
            prog.recv()
            front()
            p.tap("Join", secs=60)
            x, y = p.line("Boathouse Throw", 60)["at"]
            time.sleep(2)
            sh("input", "tap", x, y)
            other = Other(prog, space)
            p.find("One back", secs=30)
            # where the first border and the cast on are behind it
            was = other.counts()
            print("    starts at", at(p), "with", sum(was), "parts done", flush=True)

            def together(what, more, secs=60):
                """Both say the same, and it is so many parts further than before."""
                nonlocal was
                began = time.time()
                want = sum(was) + more
                until(lambda: sum(other.counts()) == want, f"{what}: {want} parts, and not {sum(other.counts())}", secs)
                took = time.time() - began
                time.sleep(2)
                now = other.counts()
                assert sum(now) == want and max(now) - min(now) <= 1, now
                was = now
                here = at(p)
                print(f"    {what}: {here}, after {took:.1f} s", flush=True)
                return here

            step("three ticked on the phone while it is apart come to the other")
            apart(True)
            tick(p, 3)
            assert other.counts() == was
            apart(False)
            together("the phone's three", 3)

            step("two ticked on the other while the phone is apart come to the phone")
            apart(True)
            other.tick(2)
            before = at(p)
            apart(False)
            here = together("the other's two", 2)
            until(lambda: at(p) != before, "the phone goes on", 60)
            print("    the phone is at", at(p), flush=True)

            step("the same two ticked on both are two, and three against one are three")
            apart(True)
            tick(p, 2)
            other.tick(2)
            apart(False)
            together("the same two", 2)
            apart(True)
            tick(p, 3)
            other.tick(1)
            apart(False)
            together("three against one", 3)

            step("the end of a round on both: one end, and one new round")
            parts = len(was)
            left = parts - sum(1 for n in was if n > min(was))
            other.tick(left - 1)
            was = other.counts()
            until(lambda: at(p)[2] and at(p)[2].startswith("10 of"), "the phone is at the last part of the round", 90)
            now = at(p)
            print("    before it:", now, flush=True)
            apart(True)
            tick(p, 1)
            mine = at(p)
            other.tick(1)
            apart(False)
            here = together("the end on both", 1)
            assert here[0] == "Row 1" and here == mine and here[1] != now[1], (now, mine, here)
            p.shot("apart-1-round")

            step("the end on one, and further than that on the other")
            other.tick(parts - 1)
            was = other.counts()
            until(lambda: at(p)[2] and at(p)[2].startswith("10 of"), "the phone is at the last part of the round", 90)
            apart(True)
            tick(p, 4)
            mine = at(p)
            other.tick(1)
            apart(False)
            here = together("four against one, over the end", 4)
            assert here == mine and here[0] == "Row 1" and here[2].startswith("3 of"), (mine, here)
            p.shot("apart-2-over")

            step("one back on the phone, and a tick on the other")
            apart(True)
            p.tap("One back")
            time.sleep(0.6)
            other.tick(1)
            apart(False)
            time.sleep(15)
            now = other.counts()
            print("    parts:", sum(now) - sum(was), "further;", at(p), flush=True)
            p.shot("apart-3-back")
            assert max(now) - min(now) <= 1 and -1 <= sum(now) - sum(was) <= 1, now
        finally:
            apart(False)
            ben.stop()
    print("all well")


if __name__ == "__main__":
    main()
