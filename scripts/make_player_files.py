#!/usr/bin/env python3
"""Writes player/changes.json and player/new/ from the edited source tree (maintainers only).

Run this after changing the game, before a release. The output holds only text written for
Obsidian Edition. Anything kept from Mojang's code is stored as a position in the player's own
copy, and anything removed is stored as a line count and a checksum.
"""
import difflib
import hashlib
import json
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GAME = ROOT / "work/retromcp-164/minecraft"
BEFORE, AFTER = GAME / "src_original", GAME / "src"
OUT = ROOT / "player"
# The only files besides code that may be published: Celeritas' own shaders (LGPL-3.0) and our list of addresses. The rest is Mojang's.
OWN_RESOURCES = ("assets/sodium/shaders/", "obsidian/version_assets.json")
SHORTEST_COPY = 4  # shorter matches are noise, such as a lone bracket
SHORTEST_MOVE = 16  # shortest text to look up elsewhere in the original file
# The decompiler writes this file in one of two ways, so positions in the whole file would not be reliable.
VARIES = "net/minecraft/src/ThreadDownloadImageDataINNER1.java"


# New files made from one of the game's own: only our text is stored, and positions in the player's copy of that file.
MADE_FROM = {"net/minecraft/src/CeleritasWorldSlice.java": "net/minecraft/src/ChunkCache.java"}
LONGEST_SHARED = 7  # lines in a row a new file may have in common with the game's source


def sha(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def read(path):
    return path.read_bytes().decode("utf-8")


def rewrite(old, new):
    """Describes `new` as ranges copied from `old` plus the text that is ours."""
    a, b = (re.findall(r"\w+|\s|[^\w\s]", text) for text in (old, new))
    starts = [0]
    for token in a:
        starts.append(starts[-1] + len(token))
    parts = []
    for tag, i, j, k, m in difflib.SequenceMatcher(None, a, b, autojunk=False).get_opcodes():
        text = "".join(b[k:m])
        if tag == "equal" and len(text) >= SHORTEST_COPY:
            parts.append([starts[i], starts[j]])
        elif text and parts and isinstance(parts[-1], str):
            parts[-1] += text
        elif text:
            parts.append(text)
    return parts


def without_moved_code(text, original):
    """Replaces code that was moved from elsewhere in the original file by its position there."""
    tokens = re.findall(r"\w+|\s|[^\w\s]", text)
    parts, i = [], 0
    while i < len(tokens):
        found, j, run = -1, i, ""
        while j < len(tokens) and not tokens[i].isspace():
            at = original.find(run + tokens[j])
            if at < 0:
                break
            found, run, j = at, run + tokens[j], j + 1
        if len(re.sub(r"\s", "", run)) >= SHORTEST_MOVE:
            parts.append([found, found + len(run), "file"])
            i = j
        else:
            if parts and isinstance(parts[-1], str):
                parts[-1] += tokens[i]
            else:
                parts.append(tokens[i])
            i += 1
    return parts


def edits(old, new, name):
    a, b = old.split("\n"), new.split("\n")
    result = []
    for tag, i, j, k, m in difflib.SequenceMatcher(None, a, b, autojunk=False).get_opcodes():
        if tag == "equal":
            continue
        edit = {"line": i, "count": j - i}
        # The checksum covers the replaced lines, or the line above when nothing is replaced.
        edit["check"] = sha("\n".join(a[i:j] if j > i else a[i - 1:i]))[:16]
        if m > k:
            edit["write"] = rewrite("\n".join(a[i:j]), "\n".join(b[k:m]))
            if name != VARIES:
                edit["write"] = [piece for part in edit["write"] for piece in
                                 (without_moved_code(part, old) if isinstance(part, str) else [part])]
        result.append(edit)
    return result


def check_ours(names):
    """Stops if a file that would be published whole holds a block of the game's own code."""
    def lines(path):
        return [line.strip() for line in read(path).split("\n") if line.strip()]

    size, known = LONGEST_SHARED + 1, set()
    for path in BEFORE.rglob("*.java"):
        text = lines(path)
        known.update(run for i in range(len(text)) if len("".join(run := tuple(text[i:i + size]))) > 120)
    for name in names:
        text = lines(AFTER / name)
        if any(tuple(text[i:i + size]) in known for i in range(len(text) - size + 1)):
            sys.exit(f"ERROR: {name} holds a block of the game's own code; add it to MADE_FROM")


def main():
    before = {p.relative_to(BEFORE).as_posix() for p in BEFORE.rglob("*.java")}
    after = {p.relative_to(AFTER).as_posix() for p in AFTER.rglob("*.java")}
    if not before or not after:
        sys.exit("ERROR: source trees not found under work/")
    originals = {p.relative_to(BEFORE) for p in BEFORE.rglob("*") if p.is_file() and p.suffix != ".java"}
    resources = set()
    for path in AFTER.rglob("*"):
        if path.is_file() and path.suffix != ".java":
            name = path.relative_to(AFTER)
            if name.as_posix().startswith(OWN_RESOURCES) and name not in originals:
                resources.add(name.as_posix())
                continue
            if name not in originals or path.read_bytes() != (BEFORE / name).read_bytes():
                sys.exit(f"ERROR: {name} is a changed resource file, which the player script cannot carry yet")

    title = re.search(r'OBSIDIAN_EDITION_TITLE = ".* (v[^" ]+)"', read(AFTER / "net/minecraft/src/Minecraft.java"))
    if not title:
        sys.exit("ERROR: version not found in Minecraft.java")
    changes = {"version": title.group(1), "sourceFiles": len(before), "delete": sorted(before - after), "edit": {},
               "create": {}}
    for name in sorted(before & after):
        old, new = read(BEFORE / name), read(AFTER / name)
        if old != new:
            changes["edit"][name] = {"before": sha(old), "after": sha(new), "edits": edits(old, new, name)}

    for name, source in MADE_FROM.items():
        old, new = read(BEFORE / source), read(AFTER / name)
        changes["create"][name] = {"from": source, "before": sha(old), "after": sha(new),
                                   "write": without_moved_code(new, old)}
    whole = after - before - set(MADE_FROM)
    check_ours(whole)

    new_files = OUT / "new"
    if new_files.exists():
        shutil.rmtree(new_files)
    for name in sorted(whole | resources):
        target = new_files / name
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(AFTER / name, target)
    (OUT / "changes.json").write_text(json.dumps(changes, indent=1) + "\n", encoding="utf-8")
    print(f"{changes['version']}: {len(changes['edit'])} files edited, {len(after - before)} added, "
          f"{len(resources)} resource files, "
          f"{len(changes['delete'])} removed")


if __name__ == "__main__":
    main()
