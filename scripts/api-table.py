#!/usr/bin/env python3
"""Copies the local interface's tables out of the spec (`apps.md`, Numbers,
Records, and Events and frames) into ApiTable.kt, row for row, for the app
and for scripts/cardinal_api.py to read. Run with the spec's apps.md:

    scripts/api-table.py ../core/spec/apps.md
"""
import re
import sys
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "app/src/main/java/network/cardinal/client/ApiTable.kt"


def rows(text, heading):
    """The rows of every table under `heading` up to the next heading of its level or higher."""
    at = text.index(heading)
    level = len(heading) - len(heading.lstrip("#"))
    end = len(text)
    for m in re.finditer(r"^(#+) ", text[at + len(heading):], re.M):
        if len(m.group(1)) <= level:
            end = at + len(heading) + m.start()
            break
    out = []
    for line in text[at:end].splitlines():
        if line.startswith("| ") and not re.match(r"\|\s*(#|Record|Stream)\s*\|", line) and not line.startswith("|---"):
            out.append(line)
    return out


def main():
    spec = Path(sys.argv[1]).read_text()
    requests = rows(spec, "#### Numbers")
    requests = [r for r in requests if re.match(r"\| \d+ \|", r)]
    records = rows(spec, "##### Records")
    streams = rows(spec, "##### Events and frames")
    for r in requests + records + streams:
        if "$" in r or '"""' in r:
            raise SystemExit(f"cannot hold in a Kotlin raw string: {r}")

    def block(name, doc, lines):
        body = "\n".join(lines)
        return f'/** {doc} */\ninternal const val {name} = """\n{body}\n"""\n'

    OUT.write_text(
        "package network.cardinal.client\n\n"
        "// The local interface's tables, copied row for row from the spec\n"
        "// (`apps.md#numbers`) by scripts/api-table.py: run it again on a newer spec\n"
        "// rather than changing these by hand. Api.kt reads them, and so does\n"
        "// scripts/cardinal_api.py.\n\n"
        + block("REQUEST_ROWS", "Each request: its number, name, arguments and reply's fields.", requests) + "\n"
        + block("RECORD_ROWS", "The records that replies hold, with their fields.", records) + "\n"
        + block("STREAM_ROWS", "The events of `watch` and the frames of `call-media`.", streams))
    print(f"{len(requests)} requests, {len(records)} records, {len(streams)} stream messages -> {OUT}")


main()
