#!/usr/bin/env python3
"""Replies of real services in states the drives seldom bring about, for the
typed records' tests (app/src/test/resources/replies): the fields a reply may
leave out, there. Four services of CARDINAL2_BIN (the 2 line's cardinal2) on this computer, no phone:

- Ana, Sam, Bo and Cy meet, and each names a picture for the others;
- Sam says more than a page to Ana, in reply, with a file, edited, reacted to;
- Ana's groups: Band, with Sam; Choir, with all three, moves on when she takes Cy out (Sam
  and Bo see what it was and who moved it; Cy's has ended), and again when
  she makes Bo a reader;
- Sam rings Ana, between two and in Choir, and the call is answered;
- Ana names Sam and Bo her guardians, asks Cy too, and recovers on a new
  device: agreed, confirmed, finished.

After each step every request the app makes that only reads (as the export
says: `reads`) is asked of each, as it is and with pages small enough to need
`next` (`limit`), and each reply that differs is kept as the drive's
DRIVE_CAPTURE keeps them: a line of the request's name, its message and the
reply, in hex. Asking changes nothing.

    CARDINAL2_BIN=…/cardinal2 CARDINAL2_TMP=/tmp scripts/capture_states.py OUT
"""
import shutil
import struct
import sys
import tempfile
import zlib
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import cardinal_api  # noqa: E402
import drive  # noqa: E402
from drive import fresh, join_group, meet, stop_people, until  # noqa: E402


def png(path, rgb):
    """A small picture of one colour."""
    def chunk(kind, data):
        body = kind + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body))
    rows = b"".join(b"\x00" + bytes(rgb) * 8 for _ in range(8))
    Path(path).write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 8, 8, 8, 2, 0, 0, 0))
                           + chunk(b"IDAT", zlib.compress(rows)) + chunk(b"IEND", b""))
    return str(path)


class Kept:
    """The replies kept so far, each different one once."""

    def __init__(self, out):
        self.out = Path(out)
        self.seen = set()
        if self.out.exists():
            for line in self.out.read_text().splitlines():
                self.seen.add(tuple(line.split("\t")[1:3]))
        self.new = 0

    def ask(self, p, req):
        msg = cardinal_api.encode_request(req)
        with cardinal_api.connect(p.sock, 20) as s:
            s.send(msg)
            got = cardinal_api.receive(s)
        key = (msg.hex(), got.hex())
        if key not in self.seen:
            self.seen.add(key)
            self.new += 1
            with open(self.out, "a") as f:
                f.write(f"{req['cmd']}\t{key[0]}\t{key[1]}\n")
        try:
            return cardinal_api.decode_reply(req["cmd"], got)
        except Exception:
            return None

    def look(self, p):
        """Every request the app makes that only reads, of `p`."""
        ask = lambda **r: self.ask(p, r) or {}  # noqa: E731
        for cmd in ("hello", "me", "pair-status", "read-markers", "call", "clip", "guardians", "guarding",
                    "recovery-sheet", "router", "bluetooth", "network", "hosting", "conditions"):
            ask(cmd=cmd)
        for cmd in ("status", "devices", "invitations", "introductions", "space-usage", "peer-list", "conflicts"):
            ask(cmd=cmd)
            ask(cmd=cmd, limit=1)
        for c in ask(cmd="conversations").get("conversations") or []:
            who = bytes.fromhex(c["id"])
            ask(cmd="messages", who=who)
            ask(cmd="messages", who=who, limit=2)
            ask(cmd="contact-status", who=who)
            ask(cmd="contact-status", who=who, limit=1)
        ask(cmd="conversations", limit=1)
        ask(cmd="contacts")
        ask(cmd="contacts", limit=1)
        for g in ask(cmd="groups").get("groups") or []:
            group = bytes.fromhex(g["group"])
            ask(cmd="messages", group=group)
            ask(cmd="messages", group=group, limit=2)
            ask(cmd="group-members", group=group)
            ask(cmd="group-members", group=group, limit=1)
            ask(cmd="group-leaving", group=group)
        ask(cmd="groups", limit=1)
        top = ask(cmd="files", path="")
        ask(cmd="files", path="", limit=1)
        for f in (top.get("files") or [])[:6]:
            if f.get("folder"):
                inside = ask(cmd="files", path=f["name"])
                ask(cmd="files", path=f["name"], limit=1)
                ask(cmd="deleted", path=f["name"])
                for g in (inside.get("files") or [])[:6]:
                    ask(cmd="files", path=f"{f['name']}/{g['name']}")
                    ask(cmd="history", path=f"{f['name']}/{g['name']}")


def main():
    out = sys.argv[1]
    kept = Kept(out)
    root = tempfile.mkdtemp(dir=drive.TMP, prefix="capture-")
    try:
        ana, ana_words = fresh(root, "Ana")
        sam, _ = fresh(root, "Sam")
        bo, _ = fresh(root, "Bo")
        cy, _ = fresh(root, "Cy")
        people = [ana, sam, bo, cy]
        look = lambda: [kept.look(p) for p in people]  # noqa: E731
        meet(ana, sam)
        meet(ana, bo)
        meet(ana, cy)
        meet(sam, bo)
        look()

        # Each names a picture for the others.
        colours = {"Ana": (200, 40, 40), "Sam": (40, 200, 40), "Bo": (40, 40, 200), "Cy": (200, 200, 40)}
        for p in people:
            for c in p.ask({"cmd": "contacts"})["contacts"]:
                them = c["name"].split()[0].capitalize()
                pic = png(Path(root) / f"{p.name}-{them}.png", colours.get(them, (90, 90, 90)))
                p.ask({"cmd": "contact", "who": bytes.fromhex(c["identity"]), "picture": pic})
        until(lambda: all(c.get("picture") for c in ana.ask({"cmd": "contacts"})["contacts"]), "Ana's pictures", 30)

        # More than a page, from Sam to Ana: in reply, with a file, edited, reacted to.
        sam_ana = next(c["identity"] for c in sam.ask({"cmd": "contacts"})["contacts"] if c["name"].lower().startswith("ana"))
        ana_sam = next(c["identity"] for c in ana.ask({"cmd": "contacts"})["contacts"] if c["name"].lower().startswith("sam"))
        for i in range(6):
            sam.ask({"cmd": "say", "who": bytes.fromhex(sam_ana), "text": f"sam says {i}"})
        until(lambda: len(ana.ask({"cmd": "messages", "who": bytes.fromhex(ana_sam)})["messages"]) >= 6, "Ana hears Sam", 40)
        first = ana.ask({"cmd": "messages", "who": bytes.fromhex(ana_sam)})["messages"][0]["id"]
        ana.ask({"cmd": "say", "who": bytes.fromhex(ana_sam), "text": "in reply", "reply_to": bytes.fromhex(first)})
        notes = Path(root) / "notes.txt"
        notes.write_text("the notes\n")
        ana.ask({"cmd": "say", "who": bytes.fromhex(ana_sam), "text": "the notes", "attach": [str(notes)]})
        mine = ana.ask({"cmd": "messages", "who": bytes.fromhex(ana_sam)})["messages"][-1]["id"]
        ana.ask({"cmd": "edit-message", "who": bytes.fromhex(ana_sam), "id": bytes.fromhex(mine), "text": "the notes, again"})
        ana.ask({"cmd": "react", "who": bytes.fromhex(ana_sam), "id": bytes.fromhex(first), "text": "👍"})
        ana.ask({"cmd": "mark-read", "who": bytes.fromhex(ana_sam)})
        until(lambda: len(sam.ask({"cmd": "messages", "who": bytes.fromhex(sam_ana)})["messages"]) >= 8, "Sam hears Ana", 40)
        look()

        # Choir: all three join; Ana takes Cy out, and it moves on; Bo is made a reader.
        names = {p.name: next(c["identity"] for c in ana.ask({"cmd": "contacts"})["contacts"]
                              if c["name"].lower().startswith(p.name.lower())) for p in (sam, bo, cy)}
        choir = ana.ask({"cmd": "group-create", "name": "Choir", "people": [bytes.fromhex(names[n]) for n in names]})["group"]
        for p in (sam, bo, cy):
            until(lambda: any(o["group"] == choir for o in p.ask({"cmd": "groups"})["offers"]), f"{p.name} is offered Choir", 40)
            join_group(p.ask, bytes.fromhex(choir))
        # And Band, Ana's with Sam alone: more groups than a page of one.
        band = ana.ask({"cmd": "group-create", "name": "Band", "people": [bytes.fromhex(names["Sam"])]})["group"]
        until(lambda: any(o["group"] == band for o in sam.ask({"cmd": "groups"})["offers"]), "Sam is offered Band", 40)
        join_group(sam.ask, bytes.fromhex(band))
        for p in people:
            p.ask({"cmd": "say", "group": bytes.fromhex(choir), "text": f"{p.name} in the choir"})
        until(lambda: len(ana.ask({"cmd": "messages", "group": bytes.fromhex(choir)})["messages"]) >= 4, "Ana hears the choir", 60)
        look()
        out_ = ana.ask({"cmd": "group-remove", "group": bytes.fromhex(choir), "who": bytes.fromhex(names["Cy"])})
        second = out_["group"]
        until(lambda: any(g["group"] == second for g in sam.ask({"cmd": "groups"})["groups"]), "Sam follows", 60)
        until(lambda: any(g.get("ended") for g in cy.ask({"cmd": "groups"})["groups"]), "Cy's Choir ends", 60)
        # A lower role moves it on again.
        third = ana.ask({"cmd": "group-role", "group": bytes.fromhex(second), "who": bytes.fromhex(names["Bo"]),
                         "role": "reader"})["group"]
        until(lambda: any(g["group"] == third and g.get("role") == "reader" for g in bo.ask({"cmd": "groups"})["groups"]),
              "Bo is a reader", 60)
        until(lambda: any(g["group"] == third for g in sam.ask({"cmd": "groups"})["groups"]), "Sam follows again", 60)
        look()

        # Sam rings Ana: between two, and in Choir; answered.
        calls(kept, look, ana, sam, bo, sam_ana, third)

        # Ana's guardians, Sam and Bo, then a change waiting for them, then
        # her recovery on a new device, agreed, confirmed and finished.
        guardians(kept, look, root, ana, ana_words, sam, bo, cy)
    finally:
        stop_people()
        shutil.rmtree(root, ignore_errors=True)
    print(f"{kept.new} replies kept anew in {out}")


def calls(kept, look, ana, sam, bo, sam_ana, second):
    try:
        sam.ask({"cmd": "call-start", "who": bytes.fromhex(sam_ana)})
        until(lambda: (ana.ask({"cmd": "call"}).get("call") or {}).get("state") == "ringing", "Ana rung", 30)
        look()
        ana.ask({"cmd": "call-answer"})
        until(lambda: (sam.ask({"cmd": "call"}).get("call") or {}).get("state") == "live", "a call between two", 30)
        look()
        sam.ask({"cmd": "call-end"})
        until(lambda: not ana.ask({"cmd": "call"}).get("call"), "the call ends", 30)
        sam_second = next(g["group"] for g in sam.ask({"cmd": "groups"})["groups"] if g["group"] == second)
        sam.ask({"cmd": "call-start", "group": bytes.fromhex(sam_second)})
        until(lambda: (ana.ask({"cmd": "call"}).get("call") or {}).get("state") == "ringing", "Ana rung in Choir", 30)
        look()
        ana.ask({"cmd": "call-answer"})
        bo.ask({"cmd": "call-answer"})
        until(lambda: len((ana.ask({"cmd": "call"}).get("call") or {}).get("voices") or []) >= 2, "voices on the group call", 30)
        look()
        sam.ask({"cmd": "call-end"})
        ana.ask({"cmd": "call-end"})
        bo.ask({"cmd": "call-end"})
        look()
    except TimeoutError as e:
        # What was kept before it stands.
        print(f"the calls stopped: {e}")


def guardians(kept, look, root, ana, ana_words, sam, bo, cy):
    try:
        for g in (sam, bo):
            ana.ask({"cmd": "guardians-ask", "who": g.name})
            until(lambda: "Ana" in (g.ask({"cmd": "guarding"}).get("asked") or []), f"{g.name} is asked", 40)
            look()
            g.ask({"cmd": "guarding-accept", "who": "Ana"})
        drive.name_guardians(ana, ["Sam", "Bo"], drive.phrase(ana_words), delay=4)
        until(lambda: "Ana" in [x["name"] for x in sam.ask({"cmd": "guarding"}).get("guarding") or []], "Sam guards Ana", 60)
        look()
        # Cy asked too, and accepted, not chosen.
        ana.ask({"cmd": "guardians-ask", "who": "Cy"})
        until(lambda: "Ana" in (cy.ask({"cmd": "guarding"}).get("asked") or []), "Cy is asked", 40)
        look()
        cy.ask({"cmd": "guarding-accept", "who": "Ana"})
        look()
        # A new device of Ana's, with Sam's and Bo's invitations.
        new = drive.Person(root, "NewAna")
        try:
            for g in (sam, bo):
                code = g.ask({"cmd": "guarding-invite", "who": "Ana"})["code"]
                new.ask({"cmd": "recover-start", "code": code})
            recover = lambda: kept.ask(new, {"cmd": "recover"}) or {}  # noqa: E731
            until(lambda: recover().get("asked"), "the recovery is asked", 60)
            fp = until(lambda: recover().get("fingerprint"), "its words", 30)
            until(lambda: any(r.get("fingerprint") == fp for x in sam.ask({"cmd": "guarding"}).get("guarding") or []
                              for r in x.get("recoveries") or []), "Sam sees it", 60)
            look()
            recover()
            for g in (sam, bo):
                until(lambda: g.ask({"cmd": "guarding-endorse", "who": "Ana", "fingerprint": fp, "understood": True}).get("ok") is not False,
                      f"{g.name} agrees", 60)
            look()
            recover()
            for g in (sam, bo):
                until(lambda: g.ask({"cmd": "guarding-confirm", "who": "Ana", "fingerprint": fp, "understood": True}).get("ok") is not False,
                      f"{g.name} confirms", 60)
            until(lambda: recover().get("in_effect"), "the recovery is in effect", 60)
            look()
            held = drive.until_true(lambda: recover().get("held"), 60)
            kept.ask(new, {"cmd": "recover-finish", "without_account": not held})
            kept.ask(new, {"cmd": "recover"})
            kept.ask(new, {"cmd": "guardians"})
            look()
        finally:
            new.stop()
    except TimeoutError as e:
        # What was kept before it stands.
        print(f"the guardians stopped: {e}")


if __name__ == "__main__":
    main()
