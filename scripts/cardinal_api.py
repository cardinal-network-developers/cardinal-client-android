"""The local interface (`apps.md#the-local-interface`) for the drives: the
base encoding (`encoding.md`), and the tables as ApiTable.kt copies them from
the spec. A request is a dict with `cmd` and its arguments by name; a reply
comes back as a dict by name, with `ok` (and on a no, `error` and `status`),
keys, ids and hashes as hex, and None for whatever it does not hold, as the
drives have always read them. Only the wire is the base encoding.
"""
import os
import re
import socket
import subprocess
from pathlib import Path

TABLE = Path(__file__).resolve().parent.parent / "app/src/main/java/network/cardinal/client/ApiTable.kt"
MAX_MESSAGE = 256 * 1024
ERRORS = {1: "failed", 2: "malformed", 3: "unknown request", 4: "too large", 5: "needs words", 6: "needs for"}


# The base encoding.

class Record(dict):
    """A record: fields by their keys."""


def _varint(x):
    out = bytearray()
    while x > 0x7F:
        out.append((x & 0x7F) | 0x80)
        x >>= 7
    out.append(x)
    return bytes(out)


def encode(v):
    if isinstance(v, bool):
        return _varint(int(v) << 3)
    if isinstance(v, int):
        if not -(1 << 60) <= v < (1 << 60):
            raise ValueError(f"{v} is outside what an integer may be")
        return _varint(v << 3) if v >= 0 else _varint(((-1 - v) << 3) | 1)
    if isinstance(v, (bytes, bytearray)):
        return _varint((len(v) << 3) | 2) + bytes(v)
    if isinstance(v, str):
        b = v.encode()
        return _varint((len(b) << 3) | 3) + b
    if isinstance(v, (list, tuple)):
        return _varint((len(v) << 3) | 4) + b"".join(encode(x) for x in v)
    if isinstance(v, dict):
        return _varint((len(v) << 3) | 5) + b"".join(_varint(k) + encode(v[k]) for k in sorted(v))
    raise TypeError(f"{type(v).__name__} has no encoding")


class Malformed(ValueError):
    pass


def decode(b):
    """The one value `b` holds, with nothing after it."""
    at = [0]

    def varint():
        v = 0
        for i in range(9):
            if at[0] >= len(b):
                raise Malformed("unexpected end")
            c = b[at[0]]
            at[0] += 1
            v |= (c & 0x7F) << (7 * i)
            if not c & 0x80:
                if c == 0 and i > 0:
                    raise Malformed("non-minimal varint")
                return v
        raise Malformed("varint longer than 9 bytes")

    def value(depth):
        h = varint()
        t, n = h & 7, h >> 3
        left = len(b) - at[0]
        if t == 0:
            return n
        if t == 1:
            return -1 - n
        if t in (2, 3):
            if n > left:
                raise Malformed("length exceeds input")
            raw = bytes(b[at[0]:at[0] + n])
            at[0] += n
            if t == 2:
                return raw
            try:
                return raw.decode("utf-8")
            except UnicodeDecodeError:
                raise Malformed("invalid utf-8")
        if t in (4, 5):
            if depth + 1 > 32:
                raise Malformed("too deep")
            if n > left:
                raise Malformed("length exceeds input")
            if t == 4:
                return [value(depth + 1) for _ in range(n)]
            r, last = Record(), -1
            for _ in range(n):
                k = varint()
                if k <= last:
                    raise Malformed("unsorted or duplicate keys")
                last = k
                r[k] = value(depth + 1)
            return r
        raise Malformed("reserved type")

    v = value(0)
    if at[0] != len(b):
        raise Malformed("trailing bytes")
    return v


# The tables.

def _rows(name):
    m = re.search(name + r' = """\n(.*?)\n"""', TABLE.read_text(), re.S)
    return [r for r in m.group(1).splitlines() if r.startswith("|")]


def _type(t):
    t = t.strip()
    if t.startswith("[") and t.endswith("]"):
        return ("list", _type(t[1:-1]))
    if t.startswith("*") and t.endswith("*"):
        return ("rec", t.strip("*"))
    return ("scalar" if t == "int or text" else t,)


def _fields(cell):
    out = {}
    for n, name, ty in re.findall(r"(\d+) `([^`]+)` (.+?)(?=, \d+ `|$)", cell.strip()):
        gone = ty.endswith("(no longer used)")
        out[name] = (int(n), _type(ty.replace("(no longer used)", "")), gone)
    return out


def _cells(row):
    return [c.strip() for c in row.strip().strip("|").split("|")]


REQUESTS = {}
for _r in _rows("REQUEST_ROWS"):
    _c = _cells(_r)
    REQUESTS[re.search(r"`([^`]+)`", _c[1]).group(1)] = {
        "n": int(_c[0]), "args": _fields(_c[2]), "reply": _fields(_c[3]), "gone": "no longer answered" in _c[1]}
RECORDS = {_cells(_r)[0].strip("*"): _fields(_cells(_r)[1]) for _r in _rows("RECORD_ROWS")}
# What the service's program writes when asked `--store` or `--clear`, and
# the fields an error may carry after key 1 (of error 4, which item: `at`, `id`).
PROGRAM = {_cells(_r)[0].strip("`"): _fields(_cells(_r)[1]) for _r in _rows("PROGRAM_ROWS")}
ERROR_FIELDS = _fields(re.search(r'ERROR_FIELDS = """\n(.*?)\n"""', TABLE.read_text(), re.S).group(1))
STREAMS = {}
for _r in _rows("STREAM_ROWS"):
    _c = _cells(_r)
    STREAMS.setdefault(_c[0].strip("`"), {})[int(_c[1])] = (_c[2], _fields(_c[3]))


def _to_wire(ty, v, at):
    kind = ty[0]
    if kind == "list":
        return [_to_wire(ty[1], x, f"{at}[{i}]") for i, x in enumerate(v)]
    if kind == "rec":
        return _record(RECORDS[ty[1]], v, at)
    if kind == "bytes":
        return bytes.fromhex(v) if isinstance(v, str) else bytes(v)
    if kind == "bool":
        if v not in (0, 1):
            raise TypeError(f"{at} should be true or false")
        return int(v)
    if kind in ("uint", "int"):
        if isinstance(v, bool) or not isinstance(v, int):
            raise TypeError(f"{at} should be a number")
        return v
    if kind == "kind":
        return v if isinstance(v, int) else bytes.fromhex(v)
    if kind in ("text", "ref", "scalar"):
        if isinstance(v, (bytes, bytearray)) and kind == "ref":
            return bytes(v)
        if kind == "scalar" and isinstance(v, int):
            return v
        if not isinstance(v, str):
            raise TypeError(f"{at} should be text")
        return v
    raise TypeError(f"no type {kind}")


def _record(fields, named, at):
    r = Record()
    for k, v in named.items():
        if v is None:
            continue
        if k not in fields or fields[k][2]:
            raise KeyError(f"{at}.{k} has no number")
        n, ty, _ = fields[k]
        r[n] = _to_wire(ty, v, f"{at}.{k}")
    return r


class Reply(dict):
    """A reply by name: what it does not hold is None."""

    def __missing__(self, key):
        return None


def _from_wire(ty, v):
    kind = ty[0]
    if kind == "list":
        return [_from_wire(ty[1], x) for x in v] if isinstance(v, list) else None
    if kind == "rec":
        return _named(RECORDS[ty[1]], v, 1) if isinstance(v, dict) else None
    if kind == "bool":
        return {0: False, 1: True}.get(v) if isinstance(v, int) else None
    if isinstance(v, bytes):
        return v.hex()
    return v


def _named(fields, r, first):
    by_n = {n: (name, ty) for name, (n, ty, gone) in fields.items() if not gone}
    out = Reply()
    for k, v in r.items():
        if k >= first and k in by_n:
            name, ty = by_n[k]
            got = _from_wire(ty, v)
            if got is not None:
                out[name] = got
    return out


def encode_request(req):
    req = dict(req)
    name = req.pop("cmd")
    spec = REQUESTS.get(name)
    if spec is None or spec["gone"]:
        raise KeyError(f"there is no request {name}")
    r = _record(spec["args"], req, name)
    r[0] = spec["n"]
    return encode(r)


def _done(r, fields):
    status = r.get(0)
    if status != 0:
        why = r.get(1) or ERRORS.get(status, f"error {status}")
        out = Reply(ok=False, error=why, status=status, needs_words=status == 5, needs_for=status == 6)
        out.update(_named(ERROR_FIELDS, r, 2))
        return out
    out = _named(fields, r, 2)
    out["ok"] = True
    return out


def decode_reply(name, msg):
    return _done(decode(msg), REQUESTS[name]["reply"])


def decode_program(option, msg):
    """What `cardinald --store` or `--clear` wrote: one record, by name, as a reply."""
    return _done(decode(msg), PROGRAM[option])


def stream_message(stream, kind, **fields):
    n, (name, spec) = next((n, s) for n, s in STREAMS[stream].items() if s[0] == kind)
    r = _record(spec, fields, kind)
    r[0] = n
    return encode(r)


def read_stream(stream, msg):
    """A message of `watch` or `call-media`: (its name, its fields with bytes as bytes), or None."""
    r = decode(msg)
    got = STREAMS[stream].get(r.get(0))
    if got is None:
        return None
    name, spec = got
    by_n = {n: f for f, (n, _, _) in spec.items()}
    return name, {by_n[k]: v for k, v in r.items() if k in by_n}


def connect(path, timeout=30):
    s = socket.socket(socket.AF_UNIX, socket.SOCK_SEQPACKET)
    s.settimeout(timeout)
    s.connect(str(path))
    s.setsockopt(socket.SOL_SOCKET, socket.SO_SNDBUF, 2 * MAX_MESSAGE)
    return s


def receive(s):
    msg = s.recv(MAX_MESSAGE + 1)
    if not msg:
        raise ConnectionError("the service closed the connection")
    return msg


def pages(req, once):
    """Asks with `once` (request dict -> reply), page by page where the answer
    comes in pages by position, and puts the pages together."""
    first = once(req)
    spec = REQUESTS[req["cmd"]]
    if not first.get("ok") or "after" not in spec["args"] or "after" in req:
        return first
    got = [first]
    while got[-1].get("more") and got[-1].get("next") is not None and len(got) < 1000:
        got.append(once({**req, "after": got[-1]["next"]}))
        if not got[-1].get("ok"):
            return got[-1]
    if len(got) == 1:
        return first
    out = Reply(first)
    for name, (n, ty, gone) in spec["reply"].items():
        if ty[0] == "list" and any(p.get(name) is not None for p in got):
            out[name] = [x for p in got for x in (p.get(name) or [])]
    out["more"] = False
    out.pop("next", None)
    return out


def ask(path, req, timeout=30):
    """Asks the service at `path`, as a client does, on one connection."""
    with connect(path, timeout) as s:
        def once(r):
            s.send(encode_request(r))
            return decode_reply(r["cmd"], receive(s))
        return pages(req, once)


# A phone's service, from a drive: its nc speaks streams, and the service a
# socket that keeps messages whole, so a little program does the asking.

ASK_ON_PHONE = "/data/local/tmp/cardinal-ask"


def phone_asker(adb, tmp):
    """Builds `seqpacket.c` for the emulator with the NDK (ANDROID_NDK, or
    ../.tools/android-ndk-r27c) and puts it on the phone, through `adb`
    (args -> output). An app installed afresh copies it again by itself."""
    here = Path(__file__).resolve().parent
    out = Path(tmp) / "cardinal-ask"
    if not out.exists():
        ndk = Path(os.environ.get("ANDROID_NDK", here.parent.parent / ".tools/android-ndk-r27c"))
        clang = ndk / "toolchains/llvm/prebuilt/linux-x86_64/bin/x86_64-linux-android29-clang"
        subprocess.run([str(clang), "-O2", "-o", str(out), str(here / "seqpacket.c")], check=True, timeout=120)
    adb("push", str(out), ASK_ON_PHONE, timeout=60)
    adb("shell", "chmod", "755", ASK_ON_PHONE)


def ask_phone_raw(adb, package, msg, secs=30):
    """One message to the service of the app `package` on a phone, and its
    reply's bytes as they came; None where nothing answered."""
    out = adb("exec-out", f"run-as {package} sh -c '[ -x files/ask ] || "
              f"{{ cp {ASK_ON_PHONE} files/ask && chmod 700 files/ask; }}; "
              f"./files/ask files/s {msg.hex()} {secs}'", timeout=secs + 30)
    for line in out.splitlines():
        try:
            return bytes.fromhex(line.strip())
        except ValueError:
            pass
    return None


def ask_phone(adb, package, req, wait=2, said=print):
    """Asks the service of the app `package` on a phone, page by page where
    the answer comes in pages; {} where nothing answered, after `said` is
    told what came instead."""
    secs = max(wait, 30)

    def once(r):
        try:
            msg = encode_request(r).hex()
        except (KeyError, TypeError, ValueError) as e:
            said(f"not asked: {e}")
            return {}
        out = adb("exec-out", f"run-as {package} sh -c '[ -x files/ask ] || "
                  f"{{ cp {ASK_ON_PHONE} files/ask && chmod 700 files/ask; }}; "
                  f"./files/ask files/s {msg} {secs}'", timeout=secs + 30)
        for line in out.splitlines():
            try:
                return decode_reply(r["cmd"], bytes.fromhex(line.strip()))
            except ValueError:
                pass
        said(out)
        return {}
    return pages(req, once)
