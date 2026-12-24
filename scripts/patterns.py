#!/usr/bin/env python3
"""A pattern on the phone and the tablet (D373), by finger: one large target
and no wrong second tap; one back; the time round; the same place for another
who is in it, within a moment, and after either was offline; what is folded,
kept; a page by itself; the screen on. Pictures go to $OUT/row-*.png.

LOOK_PHOTOS has the pages of the patterns in data/patterns.json, by their names."""
import os
import signal
import tempfile
import time

from apps_phone import APP, Phone, adb, front, set_up, sh, step, until
from people import Person, share


class Wool:
    """The space as Ben sees it: how often each row and each part of one was done."""

    def __init__(self, ben, prog, space, name):
        self.prog, self.space = prog, space
        self.pattern = next(t for t in prog.things(space, "pattern") if t["name"] == name)
        self.last = self.laps()

    def laps(self):
        rows = self.prog.things(self.space, "row") + self.prog.things(self.space, "section")
        return {t["id"]: (t.get("lap") or 0, bool(t.get("done"))) for t in rows}

    def new(self):
        """What is another since it was last asked."""
        now = self.laps()
        out = {k: (self.last.get(k), v) for k, v in now.items() if self.last.get(k) != v}
        self.last = now
        return out

    def waits(self, what, secs=20):
        began = time.time()
        got = until(self.new, what, secs)
        return got, time.time() - began

    def waits_over(self, what, secs=20):
        """That it goes round no more, which the first of the round says."""
        return until(lambda: [r for r in self.prog.things(self.space, "row") if r.get("over")], what, secs), 0


def band(p):
    """The middle of the one that is tapped: the large one, at the top."""
    p.find("One back")
    marks = [n for n in p.nodes() if n["is"] == "CheckBox"]
    x, y = marks[0]["at"]
    return x, y


def seen(p):
    """Every dot of the screen, without the clock over it."""
    raw = adb("exec-out", "screencap", raw=True)
    wide = int.from_bytes(raw[:4], "little")
    return raw[16 + 4 * wide * 100:]


def again(p):
    """The application stopped and begun again, at the same pattern."""
    sh("am", "force-stop", APP)
    front()
    p.tap("Apps", secs=60)
    p.tap("Knitting", secs=60)
    x, y = p.line("Boathouse Throw", 60)["at"]
    sh("input", "tap", x, y)
    time.sleep(2)


def words(p):
    return [n["text"] for n in p.nodes() if n["text"]]


def at(p):
    """Which row, which time, which part of it."""
    w = words(p)
    row = next((i for i, x in enumerate(w) if x.startswith("Row ") or x.startswith("Round ")), None)
    return w[row:row + 8] if row is not None else w[:12]


def main():
    with tempfile.TemporaryDirectory(prefix="lk", dir=os.environ.get("LOOK_TMP", "/tmp")) as root, Phone() as p:
        ben = Person(root, "Ben")
        try:
            step("a phone, and a pattern shared with it")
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
            throw = Wool(ben, prog, space, "Boathouse Throw")
            time.sleep(2)
            p.shot("row-1-throw")
            assert "KEEP_SCREEN_ON" in sh("dumpsys", "window"), "the screen stays on"
            assert not p.has("Add to this"), "no button where the hand rests"

            step("a tap ticks one part of the row, and Ben has it within a moment")
            was = at(p)
            x, y = band(p)
            took = []
            for _ in range(3):
                began = time.time()
                sh("input", "tap", x, y)
                got, secs = throw.waits("Ben has the tick")
                took.append(time.time() - began)
                assert len(got) == 1, got
                time.sleep(1.2)
            print(f"    {', '.join(f'{t:.2f}' for t in took)} s, the tap itself in it", flush=True)
            assert at(p) != was
            p.shot("row-2-ticked")

            step("a second tap of a tired hand is not one")
            sh(f"input tap {x} {y} & input tap {x} {y} & wait")
            got, _ = throw.waits("the one tick")
            time.sleep(1.5)
            got.update(throw.new())
            assert len(got) == 1, got

            step("one back, as often as it was tapped")
            for _ in range(4):
                p.tap("One back")
                got, _ = throw.waits("one less")
                assert len(got) == 1 and all((a or (0,))[0] > b[0] for a, b in got.values()), got
                time.sleep(0.8)
            assert at(p) == was, (at(p), was)

            step("on the tablet, on its side and upright")
            for name, size in (("wide", (2560, 1600, 320)), ("high", (1600, 2560, 320))):
                p.shape(*size)
                p.shot(f"row-3-tablet-{name}")
                x, y = band(p)
                sh("input", "tap", x, y)
                got, _ = throw.waits("the tick on the tablet")
                assert len(got) == 1, got
                p.tap("One back")
                throw.waits("and back")
            # its words are measured for these dots, and not for those it had on the phone
            time.sleep(1.5)
            was_seen = seen(p)
            again(p)
            now_seen = seen(p)
            p.shot("row-3-tablet-again")
            other = sum(a != b for a, b in zip(was_seen[::4], now_seen[::4]))
            assert other < len(now_seen) // 4 // 1000, f"{other} dots are others when it is begun again"
            p.dark(True)
            p.shot("row-3-tablet-dark")
            p.dark(False)
            p.size(1.5)
            time.sleep(1.5)
            p.shot("row-3-tablet-large")
            p.size(1.0)
            p.shape()
            p.size(2.0)
            time.sleep(1.5)
            p.shot("row-3-phone-largest")
            p.size(1.0)
            time.sleep(1.5)

            step("what is folded out is so the next time")
            p.down_to("Stitches")
            p.tap("Stitches")
            time.sleep(0.6)
            p.shot("row-4-stitches")
            had = len(words(p))
            again(p)
            p.down_to("Stitches")
            assert p.find("Stitches"), had
            p.shot("row-5-again")

            step("pages that are on a device which can't be reached now")
            away = "can't be reached now."

            def there():
                return [n for n in p.nodes() if n["name"].startswith("Picture of Page")]

            def said(n):
                return n["name"].endswith(away)

            ben.proc.send_signal(signal.SIGSTOP)
            sh("am", "force-stop", APP)
            # fetched as soon as they were known of, so they are taken from it again
            sh("run-as", APP, "find", "files/cardinal/blobs", "-type", "f", "-delete")
            again(p)
            p.down_to("The pages")
            p.tap("The pages")
            time.sleep(1)
            p.down_to("Page 1")
            p.finger((540, 1700), (540, 1000), way=0.3)()
            until(lambda: any(said(n) for n in there()), "it says so in its place")
            p.shot("row-5-away")
            # two beside each other, down to where there is little room
            for name, shape in (("wide", (2560, 1600, 320)), ("high", (1600, 2560, 320)), ("narrow", (1200, 2000, 320))):
                p.shape(*shape)
                time.sleep(1.5)
                p.shot(f"row-5-away-{name}")
                print("   ", name, [(n["box"][2] - n["box"][0]) * 160 // shape[2] for n in there()], flush=True)
            p.shape()
            ben.proc.send_signal(signal.SIGCONT)
            for _ in range(30):
                pages = there()
                gone = next((n for n in pages if said(n)), None)
                if pages and not gone:
                    break
                if gone:
                    sh("input", "tap", *gone["at"])
                else:
                    p.down_to("Page 1")
                    p.finger((540, 1700), (540, 1000), way=0.3)()
                time.sleep(2)
            else:
                raise SystemExit("it did not come when it was tried again")
            assert not p.has("Close"), "it is looked for, and not looked at"
            p.shot("row-5-here")

            step("a page by itself, and larger")
            p.tap("Picture of Page 1")
            time.sleep(1.5)
            assert not p.has("Delete"), "not what is asked of a thing"
            p.shot("row-6-page")
            sh("input tap 500 1100 & sleep 0.15; input tap 500 1100 & wait")
            time.sleep(1.5)
            p.shot("row-7-larger")
            p.back()

            step("long enough: on to what comes next, and one back")
            for _ in range(8):
                p.finger((540, 800), (540, 2100), way=0.2)()
            was = at(p)
            p.down_to("Reached: on to what comes next")
            p.tap("Reached: on to what comes next")
            got, _ = throw.waits_over("it is over")
            time.sleep(1)
            for _ in range(3):
                p.finger((540, 800), (540, 2100), way=0.2)()
            p.shot("row-8-reached")
            now = at(p)
            print("    from", was[:3], "to", now[:3], flush=True)
            assert now != was and not any(x.startswith("Time") for x in now[:3]), now
            p.tap("One back")
            time.sleep(1.5)
            p.shot("row-9-back")
            print("    and one back:", at(p)[:4], flush=True)
            assert any(x.startswith("Time") for x in at(p)), at(p)
        finally:
            ben.stop()
    print("all well")


if __name__ == "__main__":
    main()
