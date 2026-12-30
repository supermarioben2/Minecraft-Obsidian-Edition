#!/usr/bin/env python3
"""Adds a file from another version of Minecraft to the list the game downloads from (VersionAssets.java).

  version_assets.py find 1.12.2 stone            list a version's files with "stone" in their name
  version_assets.py add 1.12.2 assets/minecraft/textures/blocks/stone_andesite.png textures/blocks/stone_andesite.png
  version_assets.py add b1.7.3 terrain.png textures/blocks/beta_grass_top.png --cut 0,0,16,16
  version_assets.py remove textures/blocks/stone_andesite.png
  version_assets.py list

Files that only the launcher downloads (sounds, languages, music) are named as the game does: minecraft/sounds/dig/stone1.ogg.
--force puts a file above the player's resource packs. Only addresses, sizes and fingerprints are stored, never Mojang's files.
What this tool downloads itself stays in work/, which Git ignores. See docs/version-assets.md.
"""
import argparse, hashlib, json, struct, sys, urllib.request, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LIST = ROOT / "work/retromcp-164/minecraft/src/obsidian/version_assets.json"
CACHE = ROOT / "work/version-assets"
HOSTS = ("resources.download.minecraft.net", "piston-data.mojang.com", "launcher.mojang.com", "piston-meta.mojang.com", "launchermeta.mojang.com")
MANIFEST = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"


class NoRedirect(urllib.request.HTTPRedirectHandler):
    def redirect_request(self, *a):
        return None


def get(address, sha1=None):
    """Downloads once, without anything that tells who or what asks. Checked if its fingerprint is known."""
    if not any(address.startswith("https://" + host + "/") for host in HOSTS):
        sys.exit("Not one of Mojang's download servers")
    kept = CACHE / sha1 if sha1 else None
    if kept and kept.exists():
        data = kept.read_bytes()
    else:
        opener = urllib.request.build_opener(NoRedirect)
        opener.addheaders = [("User-Agent", "Java"), ("Accept", "*/*")]
        data = opener.open(address, timeout=60).read()
    if sha1 and hashlib.sha1(data).hexdigest() != sha1:
        sys.exit("The download is not what Mojang's list says")
    if kept and not kept.exists():
        CACHE.mkdir(parents=True, exist_ok=True)
        kept.write_bytes(data)
    return data


def version(name):
    for entry in json.loads(get(MANIFEST))["versions"]:
        if entry["id"] == name:
            return json.loads(get(entry["url"], entry["sha1"]))
    sys.exit("There is no version " + name)


def sources(name):
    details = version(name)
    client = details["downloads"]["client"]
    get(client["url"], client["sha1"])
    index = details["assetIndex"]
    return client, zipfile.ZipFile(CACHE / client["sha1"]), json.loads(get(index["url"], index["sha1"]))["objects"]


def make(name, source, target, cut, force):
    client, jar, objects = sources(name)
    entry = {"name": target, "version": name, "source": source}
    if source in jar.namelist():
        info, data = jar.getinfo(source), jar.read(source)
        with open(jar.filename, "rb") as file:
            file.seek(info.header_offset + 26)
            lengths = struct.unpack("<HH", file.read(4))
        entry.update(address=client["url"], size=len(data), sha1=hashlib.sha1(data).hexdigest())
        entry["from"] = info.header_offset + 30 + sum(lengths)
        if info.compress_type == zipfile.ZIP_DEFLATED:
            entry["packed"] = info.compress_size
        elif info.compress_type != zipfile.ZIP_STORED:
            sys.exit("That file is packed in an unknown way")
    elif source in objects:
        thing = objects[source]
        address = "https://resources.download.minecraft.net/%s/%s" % (thing["hash"][:2], thing["hash"])
        get(address, thing["hash"])
        entry.update(address=address, size=thing["size"], sha1=thing["hash"])
    else:
        sys.exit("%s has no %s. Look for it with: find %s <part of its name>" % (name, source, name))
    if cut:
        entry["cut"] = [int(n) for n in cut.split(",")]
        if len(entry["cut"]) != 4:
            sys.exit("--cut needs x,y,width,height")
    if force:
        entry["force"] = True
    return entry


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--list", type=Path, default=LIST, help="another list, for tests")
    todo = parser.add_subparsers(dest="todo", required=True)
    find = todo.add_parser("find")
    find.add_argument("version")
    find.add_argument("text")
    add = todo.add_parser("add")
    add.add_argument("version")
    add.add_argument("source")
    add.add_argument("name")
    add.add_argument("--cut")
    add.add_argument("--force", action="store_true")
    todo.add_parser("remove").add_argument("name")
    todo.add_parser("list")
    a = parser.parse_args()
    if a.todo == "find":
        _, jar, objects = sources(a.version)
        for name in sorted(set(jar.namelist()) | set(objects)):
            if a.text in name and not name.endswith((".class", "/")):
                print(name)
        return
    entries = json.loads(a.list.read_text()) if a.list.exists() else []
    if a.todo == "list":
        for e in entries:
            print(e["name"], "from", e["version"], e["source"])
        return
    kept = [e for e in entries if e["name"] != a.name]
    if a.todo == "add":
        kept.append(make(a.version, a.source, a.name, a.cut, a.force))
    elif len(kept) == len(entries):
        sys.exit("Not in the list: " + a.name)
    a.list.write_text(json.dumps(sorted(kept, key=lambda e: e["name"]), indent=1) + "\n")
    print("%d files in the list" % len(kept))


if __name__ == "__main__":
    main()
