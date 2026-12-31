#!/usr/bin/env python3
"""Builds Minecraft: Obsidian Edition from your own official copy of Minecraft 1.6.4.

It decompiles your copy, applies the Obsidian Edition changes, compiles the result and
installs it as a separate Prism Launcher instance. See README.md in this folder.
"""
import argparse
import hashlib
import json
import os
import platform
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
HOME = Path.home()
WINDOWS = os.name == "nt"
EXE = ".exe" if WINDOWS else ""

MC_VERSION = "1.6.4"
MC_SHA1 = "1703704407101cf72bd88e68579e3696ce733ecd"
LWJGL_VERSION = "2.9.4-nightly-20150209"
MAIN_CLASS = "net.minecraft.client.main.Main"

# The decompiler is a separate open-source project (MIT licence).
DECOMPILER_URL = "https://github.com/ReSpouted/RetroMCP-Legacy/releases/download/v1.0.0/RetroMCP-Legacy-GUI.jar"
DECOMPILER_SHA256 = "3ac54e9797a3f40082712fd490ff5a88aaab62c82580acedbf2ccac3190cfb26"

# Open-source libraries the changed game needs beyond Mojang's, from Maven Central: name, SHA-1, size. fastutil and
# JOML are for the Celeritas terrain renderer (v0.0.8 on), Netty with QUIC for online worlds through e4mc (v0.0.18 on).
# fastutil and Netty are under the Apache License 2.0, JOML under the MIT licence.
MAVEN_URL = "https://repo1.maven.org/maven2/"
EXTRA_LIBRARIES = [
    ("it.unimi.dsi:fastutil:7.1.0", "9835253257524c1be7ab50c057aa2d418fb72082", 17655579),
    ("org.joml:joml:1.10.5", "22566d58af70ad3d72308bab63b8339906deb649", 712082),
    ("io.netty:netty-buffer:4.1.142.Final", "8892801c5a57e57ee0cf686ef8ff66c6a60ffa41", 365950),
    ("io.netty:netty-codec:4.1.142.Final", "257dec211cf5ef34ee08c6237fb5fa31f9d67dbf", 366069),
    ("io.netty:netty-common:4.1.142.Final", "ed4b59f9e00d614bfe53ba01ab231544128daa8b", 742245),
    ("io.netty:netty-handler:4.1.142.Final", "bdad330f320c652902dab10a5902fae4f2493330", 598606),
    ("io.netty:netty-resolver:4.1.142.Final", "cc35c3492d3822d77e2d8126ab154ec5437bbbe8", 37908),
    ("io.netty:netty-transport:4.1.142.Final", "e1046979086ea66f248622326765cbf03c3fc8bf", 524519),
    ("io.netty:netty-transport-native-unix-common:4.1.142.Final", "b4c15768cb8a91e199104bcb8c13d82108f05d18", 46072),
    ("io.netty.incubator:netty-incubator-codec-classes-quic:0.0.75.Final", "bcb4499fa6dd6831e5b48e3ffdc649b02dfa29a5", 262642),
]

# The part of Netty made for one kind of computer each; only the matching ones are downloaded.
SYSTEM_LIBRARIES = [
    ("io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:windows-x86_64", "e8fdaf4e5cc51bd75ab7ab59bd6a3e18d0682a1c", 1494804),
    ("io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:linux-x86_64", "3ae2af89777ce6eed143506312192a8a06f33050", 2722469),
    ("io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:linux-aarch_64", "ff731acc945cc35271765bd2be7d1e495b2ecbbd", 2567212),
    ("io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:osx-x86_64", "1a2e576050602e29136ef129515ef268e68f8655", 2470619),
    ("io.netty.incubator:netty-incubator-codec-native-quic:0.0.75.Final:osx-aarch_64", "f024a27e9b1b8bc4c51e8c0d138dccbe384f1d1c", 2336728),
]

INSTANCE_NAME = "Minecraft Obsidian Edition"
JAR_NAME = "minecraft-obsidian.jar"


class Problem(Exception):
    """Something the player can act on; shown without a traceback."""


def step(text):
    print(f"\n> {text}", flush=True)


def checksum(path, kind):
    digest = hashlib.new(kind)
    with open(path, "rb") as file:
        for block in iter(lambda: file.read(1 << 20), b""):
            digest.update(block)
    return digest.hexdigest()


# --- Finding what is already on the computer ---

def find_prism(chosen):
    if chosen:
        if not (chosen / "instances").is_dir():
            raise Problem(f"{chosen} is not a Prism Launcher data folder (it has no 'instances' folder).")
        return chosen
    places = [
        HOME / ".local/share/PrismLauncher",
        HOME / ".var/app/org.prismlauncher.PrismLauncher/data/PrismLauncher",
        HOME / ".var/app/net.lutris.Lutris/data/PrismLauncher",
        HOME / "Library/Application Support/PrismLauncher",
        HOME / "scoop/persist/prismlauncher",
    ]
    if os.environ.get("APPDATA"):
        places.append(Path(os.environ["APPDATA"]) / "PrismLauncher")
    found = [place for place in places if (place / "instances").is_dir()]
    if not found:
        raise Problem("Prism Launcher was not found. If it is installed, open it, click Folders > Launcher Root, "
                      "and pass that folder with --prism.")
    if len(found) > 1:
        listing = "\n".join(f"  {place}" for place in found)
        raise Problem(f"More than one Prism Launcher was found. Choose one with --prism:\n{listing}")
    return found[0]


def find_game(chosen, prism):
    places = [chosen] if chosen else [
        prism / f"libraries/com/mojang/minecraft/{MC_VERSION}/minecraft-{MC_VERSION}-client.jar",
        HOME / f".minecraft/versions/{MC_VERSION}/{MC_VERSION}.jar",
        HOME / f"Library/Application Support/minecraft/versions/{MC_VERSION}/{MC_VERSION}.jar",
        Path(os.environ.get("APPDATA") or HOME) / f".minecraft/versions/{MC_VERSION}/{MC_VERSION}.jar",
    ]
    for place in places:
        if place.is_file():
            if checksum(place, "sha1") == MC_SHA1:
                return place
            if chosen:
                raise Problem(f"{place} is not the official, unmodified Minecraft {MC_VERSION} jar.")
    if chosen:
        raise Problem(f"{chosen} does not exist.")
    raise Problem(f"No official Minecraft {MC_VERSION} jar was found. Create a plain {MC_VERSION} instance in Prism "
                  "Launcher, launch it once, then run this again. Or pass your own jar with --jar.")


def find_libraries(prism):
    """The libraries Prism gives the game, so the build matches what it will run with."""
    advice = f"Launch a plain {MC_VERSION} instance in Prism Launcher once, then run this again."
    libraries = []
    for meta in (f"net.minecraft/{MC_VERSION}", f"org.lwjgl/{LWJGL_VERSION}"):
        meta_file = prism / f"meta/{meta}.json"
        if not meta_file.is_file():
            raise Problem(f"Prism has not downloaded the details for {meta}. {advice}")
        for library in json.loads(meta_file.read_text(encoding="utf-8"))["libraries"]:
            artifact = library.get("downloads", {}).get("artifact")
            if not artifact or "natives" in library:
                continue
            group, name, version = library["name"].split(":")[:3]
            place = f"{group.replace('.', '/')}/{name}/{version}/{name}-{version}.jar"
            file = prism / "libraries" / place
            if not file.is_file() or checksum(file, "sha1") != artifact["sha1"]:
                raise Problem(f"The library {library['name']} is missing or damaged. {advice}")
            libraries.append((f"{group}:{name}:{version}", place, file, artifact))
    return libraries


def system_libraries(system=None, machine=None):
    """Those of SYSTEM_LIBRARIES that fit this computer. Without one, everything works except online worlds."""
    system = system or platform.system()
    machine = (machine or platform.machine()).lower()
    if system == "Windows":
        kinds = ["windows-x86_64"]  # Java 8 for ARM computers is this kind too
    elif system == "Darwin":
        kinds = ["osx-x86_64", "osx-aarch_64"]  # Java 8 can be either kind on newer Macs
    else:
        kinds = ["linux-aarch_64" if machine in ("aarch64", "arm64") else "linux-x86_64"]
    return [library for library in SYSTEM_LIBRARIES if library[0].rsplit(":", 1)[1] in kinds]


def get_extra_libraries(prism):
    """Downloads the extra libraries into Prism's own library folder, where Prism looks for them when the game starts."""
    libraries = []
    for name, sha1, size in EXTRA_LIBRARIES + system_libraries():
        group, artifact, version, *kind = name.split(":")
        place = f"{group.replace('.', '/')}/{artifact}/{version}/{'-'.join([artifact, version, *kind])}.jar"
        file = prism / "libraries" / place
        if not file.is_file() or checksum(file, "sha1") != sha1:
            print(f"  Downloading {name} ({size // 1000000 or 1} MB)")
            file.parent.mkdir(parents=True, exist_ok=True)
            part = file.with_name(file.name + ".part")
            try:
                with urllib.request.urlopen(MAVEN_URL + place, timeout=60) as source, open(part, "wb") as target:
                    shutil.copyfileobj(source, target)
            except OSError as error:
                raise Problem(f"Downloading {name} failed ({error}). Check your connection and run this again.")
            if checksum(part, "sha1") != sha1:
                part.unlink()
                raise Problem(f"The download of {name} is not the expected file, so it was not used.")
            os.replace(part, file)
        libraries.append((name, place, file, {"url": MAVEN_URL + place, "sha1": sha1, "size": size}))
    return libraries


def is_jdk8(folder):
    compiler = folder / f"bin/javac{EXE}"
    if not compiler.is_file():
        return False
    try:
        result = subprocess.run([str(compiler), "-version"], stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=30)
    except (OSError, subprocess.TimeoutExpired):
        return False
    return b"javac 1.8." in result.stdout


def find_jdk(chosen):
    if chosen:
        if not is_jdk8(chosen):
            raise Problem(f"{chosen} is not a Java 8 development kit (JDK).")
        return chosen
    places = [Path(os.environ["JAVA_HOME"])] if os.environ.get("JAVA_HOME") else []
    on_path = shutil.which("javac")
    if on_path:
        places.append(Path(on_path).resolve().parent.parent)
    for folder, pattern in ((Path("/usr/lib/jvm"), "*"), (HOME / ".sdkman/candidates/java", "*"), (HOME / ".jdks", "*"),
                            (Path("/Library/Java/JavaVirtualMachines"), "*/Contents/Home"),
                            (Path(os.environ.get("ProgramFiles", "C:/Program Files")), "*/*jdk*8*")):
        if folder.is_dir():
            places += sorted(folder.glob(pattern))
    for place in places:
        if is_jdk8(place):
            return place
    raise Problem("A Java 8 development kit (JDK) is needed. Install 'Temurin 8 JDK' from https://adoptium.net, then run "
                  "this again. The Java that Prism Launcher installs cannot compile. If you have one, pass it with --jdk.")


# --- Building ---

def get_decompiler(chosen, target):
    if chosen:
        if not chosen.is_file():
            raise Problem(f"{chosen} does not exist.")
        shutil.copyfile(chosen, target)
    else:
        print(f"  Downloading {DECOMPILER_URL} (3 MB)")
        try:
            with urllib.request.urlopen(DECOMPILER_URL, timeout=60) as source, open(target, "wb") as file:
                shutil.copyfileobj(source, file)
        except OSError as error:
            raise Problem(f"The download failed ({error}). You can download it yourself and pass it with --decompiler.")
    if checksum(target, "sha256") != DECOMPILER_SHA256:
        raise Problem("The decompiler is not the expected file, so it was not run.")


def decompile(work, game, libraries, jdk, decompiler):
    tool = work / "decompiler.jar"
    get_decompiler(decompiler, tool)
    (work / "conf").mkdir()
    (work / "jars").mkdir()
    shutil.copyfile(game, work / "jars/minecraft.jar")
    # Set the workspace up directly. The tool's own setup would download the game again.
    with zipfile.ZipFile(tool) as archive:
        version = json.loads(archive.read(f"mappings/BetterJSONs/jsons/{MC_VERSION}.json").decode("utf-8"))
        with archive.open(f"mappings/versionsV2/{MC_VERSION}.zip") as inner:
            with zipfile.ZipFile(inner) as mappings:
                mappings.extractall(work / "conf")
    version["libraries"] = []
    for name, place, file, artifact in libraries:
        target = work / "libraries" / place
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(file, target)
        details = {"path": place, "sha1": artifact["sha1"], "size": artifact["size"], "url": artifact["url"]}
        version["libraries"].append({"name": name, "downloads": {"artifact": details}})
    (work / "conf/version.json").write_text(json.dumps(version), encoding="utf-8")

    with open(work / "decompile.log", "wb") as log:
        # The tool reports compile errors in its own output. They are expected, and our changes fix them.
        subprocess.run([str(jdk / f"bin/java{EXE}"), "-Xmx1500m", "-Djava.awt.headless=true", "-cp", str(tool),
                        "org.mcphackers.mcp.main.MainCLI"], cwd=str(work), input=b"decompile\n", stdout=log,
                       stderr=subprocess.STDOUT)
    return work / "minecraft/src_original"


def sha256(text):
    return hashlib.sha256(text.encode("utf-8")).hexdigest()


def find_block(lines, edit, name):
    """Finds where an edit belongs when the file is laid out differently from ours."""
    size = edit["count"] or 1
    found = [i for i in range(len(lines) - size + 1) if sha256("\n".join(lines[i:i + size]))[:16] == edit["check"]]
    if len(found) != 1:
        raise Problem(f"{name} did not decompile as expected, so it could not be changed. Please run this again. "
                      "If it keeps happening, report it.")
    return found[0] if edit["count"] else found[0] + 1


def apply_edits(text, change, name):
    expected = sha256(text) == change["before"]
    lines = text.split("\n")
    places = [(edit["line"] if expected else find_block(lines, edit, name), edit) for edit in change["edits"]]
    for start, edit in sorted(places, key=lambda place: place[0], reverse=True):
        end = start + edit["count"]
        old = "\n".join(lines[start:end])
        # Text is ours. Two numbers are a range to keep from the replaced lines of the player's own file,
        # and with "file" after them, a range from anywhere in that file.
        new = ""
        for part in edit.get("write", []):
            if isinstance(part, str):
                new += part
            elif len(part) == 2:
                new += old[part[0]:part[1]]
            elif expected:
                new += text[part[0]:part[1]]
            else:
                raise Problem(f"{name} did not decompile as expected, so it could not be changed. "
                              "Please run this again. If it keeps happening, report it.")
        lines[start:end] = new.split("\n") if "write" in edit else []
    result = "\n".join(lines)
    if expected and sha256(result) != change["after"]:
        raise Problem(f"{name} did not come out as expected. The download of this project may be damaged.")
    return result


def apply_changes(source, changes):
    count = sum(1 for _ in source.rglob("*.java")) if source.is_dir() else 0
    if count != changes["sourceFiles"]:
        raise Problem(f"Decompiling gave {count} source files instead of {changes['sourceFiles']}.")
    for name in changes["delete"]:
        (source / name).unlink()
    # New files based on one of the game's own: text is ours, two numbers are a range of the player's copy of that file.
    for name, change in changes["create"].items():
        original = (source / change["from"]).read_bytes().decode("utf-8").replace("\r\n", "\n")
        if sha256(original) != change["before"]:
            raise Problem(f"{change['from']} did not decompile as expected, so {name} could not be made from it. "
                          "Please run this again. If it keeps happening, report it.")
        text = "".join(part if isinstance(part, str) else original[part[0]:part[1]] for part in change["write"])
        if sha256(text) != change["after"]:
            raise Problem(f"{name} did not come out as expected. The download of this project may be damaged.")
        (source / name).write_bytes(text.encode("utf-8"))
    for name, change in changes["edit"].items():
        file = source / name
        text = file.read_bytes().decode("utf-8").replace("\r\n", "\n")
        file.write_bytes(apply_edits(text, change, name).encode("utf-8"))
    for file in (HERE / "new").rglob("*.java"):
        target = source / file.relative_to(HERE / "new")
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(file, target)


def build_jar(work, source, game, libraries, jdk):
    classes = work / "classes"
    classes.mkdir()
    sources = work / "sources.list"
    sources.write_text("".join(f'"{file.as_posix()}"\n' for file in sorted(source.rglob("*.java"))), encoding="utf-8")
    with open(work / "compile.log", "wb") as log:
        result = subprocess.run([str(jdk / f"bin/javac{EXE}"), "-nowarn", "-encoding", "UTF-8", "-source", "1.8",
                                 "-target", "1.8", "-cp", os.pathsep.join(str(file) for _, _, file, _ in libraries),
                                 "-d", str(classes), f"@{sources}"], stdout=log, stderr=subprocess.STDOUT)
    if result.returncode:
        raise Problem("The changed game did not compile.")
    jar = work / JAR_NAME
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as output, zipfile.ZipFile(game) as original:
        output.writestr("META-INF/MANIFEST.MF", f"Manifest-Version: 1.0\r\nMain-Class: {MAIN_CLASS}\r\n\r\n")
        for file in sorted(classes.rglob("*.class")):
            output.write(file, file.relative_to(classes).as_posix())
        # Our own files that are not code, such as the Celeritas terrain shaders.
        for file in sorted((HERE / "new").rglob("*")):
            if file.is_file() and file.suffix != ".java":
                output.write(file, file.relative_to(HERE / "new").as_posix())
        # Pictures, language files and so on, without Mojang's signatures (they only fit the original classes).
        for item in original.infolist():
            if not item.filename.endswith(("/", ".class")) and not item.filename.startswith("META-INF/"):
                output.writestr(item, original.read(item), zipfile.ZIP_DEFLATED)
    return jar


# --- Installing ---

def check_instance(prism):
    """Stops early rather than touching an instance that this project did not make."""
    instance = prism / "instances" / INSTANCE_NAME
    if instance.exists() and not (instance / "patches/obsidian.json").is_file():
        raise Problem(f"Prism already has an instance called '{INSTANCE_NAME}' that was not made by this project. "
                      "Rename it, then run this again.")
    return instance


def write_patch(file, version, extra):
    """Prism's description of our part of the instance: the game jar and the extra libraries Prism should load."""
    patch = {"formatVersion": 1, "uid": "obsidian", "name": INSTANCE_NAME, "version": version,
             "libraries": [{"name": name, "downloads": {"artifact": artifact}} for name, _, _, artifact in extra],
             "mainJar": {"name": "obsidian:minecraft-obsidian:dev", "MMC-hint": "local", "MMC-filename": JAR_NAME}}
    file.write_text(json.dumps(patch, indent=4), encoding="utf-8")


def install(prism, instance, jar, version, extra):
    installed = instance / "libraries" / JAR_NAME
    if instance.exists():
        new = installed.with_name(JAR_NAME + ".new")
        shutil.copyfile(jar, new)
        try:
            if installed.exists():
                os.replace(installed, installed.with_name(JAR_NAME + ".previous"))
            os.replace(new, installed)
        except PermissionError:
            raise Problem("The installed game is in use. Close Minecraft, then run this again.")
        write_patch(instance / "patches/obsidian.json", version, extra)
        return "Updated"

    # Assemble the instance elsewhere, then move it in, so Prism never sees half of one.
    stage = Path(tempfile.mkdtemp(prefix="obsidian-", dir=str(prism)))
    try:
        for folder in ("patches", "libraries", "minecraft"):
            (stage / folder).mkdir()
        pack = {"components": [
            {"uid": "org.lwjgl", "version": LWJGL_VERSION, "cachedName": "LWJGL 2", "cachedVersion": LWJGL_VERSION,
             "dependencyOnly": True},
            {"uid": "net.minecraft", "version": MC_VERSION, "cachedName": "Minecraft", "cachedVersion": MC_VERSION,
             "important": True},
            {"uid": "obsidian", "version": version, "cachedName": INSTANCE_NAME, "cachedVersion": version},
        ], "formatVersion": 1}
        settings = ["[General]", "ConfigVersion=1.2", "InstanceType=OneSix", f"name={INSTANCE_NAME}",
                    "iconKey=default", "OverrideMemory=true", "MinMemAlloc=1024", "MaxMemAlloc=4096"]
        # Use Prism's own Java 8 if it has one; otherwise Prism picks one itself.
        java = sorted((prism / "java").glob(f"eclipse_temurin_jre8*/bin/java{'w.exe' if WINDOWS else ''}"))
        if java:
            settings += ["AutomaticJava=false", "OverrideJavaLocation=true", f"JavaPath={java[0].as_posix()}"]
        (stage / "mmc-pack.json").write_text(json.dumps(pack, indent=4), encoding="utf-8")
        write_patch(stage / "patches/obsidian.json", version, extra)
        (stage / "instance.cfg").write_text("\n".join(settings) + "\n", encoding="utf-8")
        shutil.copyfile(jar, stage / "libraries" / JAR_NAME)
        stage.chmod(0o755)
        os.rename(stage, instance)
    except BaseException:
        shutil.rmtree(stage, ignore_errors=True)
        raise
    return "Created"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--jar", type=Path, help=f"your official Minecraft {MC_VERSION} jar (default: look for it)")
    parser.add_argument("--prism", type=Path, help="Prism Launcher's data folder (default: look for it)")
    parser.add_argument("--jdk", type=Path, help="a Java 8 JDK folder (default: look for it)")
    parser.add_argument("--decompiler", type=Path, help="an already downloaded RetroMCP-Legacy-GUI.jar v1.0.0")
    options = parser.parse_args()
    changes = json.loads((HERE / "changes.json").read_text(encoding="utf-8"))
    print(f"Minecraft: Obsidian Edition {changes['version']}")

    step("Checking your computer")
    prism = find_prism(options.prism and options.prism.expanduser().resolve())
    instance = check_instance(prism)
    game = find_game(options.jar and options.jar.expanduser().resolve(), prism)
    libraries = find_libraries(prism)
    extra = get_extra_libraries(prism)
    jdk = find_jdk(options.jdk and options.jdk.expanduser().resolve())
    print(f"  Prism Launcher: {prism}\n  Minecraft {MC_VERSION}: {game}\n  Java 8 JDK: {jdk}")

    # The work folder holds Mojang's code, so it is removed on success and kept only to explain a failure.
    work = Path(tempfile.mkdtemp(prefix="obsidian-build-"))
    try:
        step("Decompiling your copy of Minecraft (about a minute)")
        source = decompile(work, game, libraries, jdk, options.decompiler and options.decompiler.expanduser().resolve())
        step("Applying the Obsidian Edition changes")
        apply_changes(source, changes)
        step("Compiling")
        jar = build_jar(work, source, game, libraries + extra, jdk)
        step("Installing")
        print(f"  {install(prism, instance, jar, changes['version'], extra)} the Prism instance '{INSTANCE_NAME}'.")
    except Problem as problem:
        if not (work / "decompile.log").is_file():
            shutil.rmtree(work, ignore_errors=True)
            raise
        raise Problem(f"{problem}\nThe logs are in {work}. That folder also holds Mojang's code: do not share it, "
                      "and delete it when you are done.")
    except BaseException:
        shutil.rmtree(work, ignore_errors=True)
        raise
    shutil.rmtree(work, ignore_errors=True)
    print("\nDone. Restart Prism Launcher if the instance is not listed, then launch it.\n"
          "The finished game contains Mojang's work, so please do not share it. Share this project instead.")


if __name__ == "__main__":
    try:
        main()
    except Problem as problem:
        sys.exit(f"\nERROR: {problem}")
    except KeyboardInterrupt:
        sys.exit("\nStopped.")
