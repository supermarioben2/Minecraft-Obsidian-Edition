# ADR 0003: Letting players build the game themselves

- **Date:** 2026-12-20
- **Status:** Accepted. First used for v0.0.5. Works on Linux.
- **Scope:** Distribution tooling only. No game source changes.

## Context

The game jar and the decompiled source contain Mojang's work and must not be published, so the GitHub repository alone cannot be played.
Ordinary patch files are not safe to publish either: they quote the original code that they remove or that surrounds each change.

## Decision

Players supply the official 1.6.4 jar. `player/build_obsidian.py` decompiles it, applies our changes, compiles it and installs a Prism instance.
Instructions for players are in the [main README](../../README.md), with details in [player/README.md](../../player/README.md).

### What is published

| File | Contents |
| --- | --- |
| `player/build_obsidian.py` | The player script. Standard Python only |
| `player/new/` | Source files written for this project or taken from open-source projects (Celeritas, see [licences](../licences/ANGELICA.md)), and Celeritas' shaders |
| `player/changes.json` | Edits to existing files |

`changes.json` holds only text we wrote:

- Removed code is stored as a line number, a line count and a checksum.
- Kept code is stored as character positions in the player's own file. Since v0.0.5 this includes code that moved to another place in the same file.
- Since v0.0.8, a new file made from one of the game's own (`CeleritasWorldSlice`, from `ChunkCache`) is stored the same way, under `create`.
  The generator stops if any other new file shares more than 7 lines in a row with the game's source.
- Each edited file has a checksum for before and after.

`scripts/make_player_files.py` writes `changes.json` and `new/` from the local source tree. **Run it after every game change, before a release.**
It stops if a picture, language or other resource file was changed, because the format does not carry those yet.

### Differences between decompiles

The decompiler is not fully repeatable. In eight runs, 1,560 of 1,562 files were always identical.
`RConThreadClient` and `ThreadDownloadImageDataINNER1` each come out in one of two equivalent forms. We edit only the second, and never store positions in the whole file for it.
When a file does not match its "before" checksum, each edit is placed by the checksum of the lines it replaces, and the build stops unless exactly one place fits.

The decompiler must be given the same libraries that Prism uses. Without them, about 20 files differ.

### Safety checks

- The Minecraft jar, the libraries and the decompiler must match known checksums.
- An instance with the same name that this project did not make is never touched.
- Nothing is installed unless every step succeeded.

## Verification

### v0.0.18

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked. As Netty is new in this version, the second folder was given it beforehand.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.
- Tested on Linux only. For Windows and Mac, the choice of Netty's files was tested, but not the game.

### v0.0.17

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and one of the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.16

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.15

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.14

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.13

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.12

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.11

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.10

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.7

- Built from the official jar in throwaway Prism folders, once with the live decompiler download and once with the network blocked. Both succeeded.
- Every class file matches the development build, except `RConThreadClient` in one of the two, which the decompiler writes in different forms, and the manifest.
- The first attempt failed: a new line in `ThreadDownloadImageDataINNER1` was placed where only one of its two forms has room for it. Changes to that file must stay on lines that both forms share. This is why the player script is tested before every release.
- The 6 new classes are stored whole in `player/new/`.

### v0.0.6

- Built from the official jar in throwaway Prism folders, once with the live decompiler download and once with the network blocked. Both succeeded.
- Every class file matches the development build, except the two that the decompiler writes in different forms (`RConThreadClient` and `ThreadDownloadImageDataINNER1`, both equivalent) and the manifest.
- The 3 new classes (`SinglePlayerTicks`, `Benchmark`, `FpsDisplay`) are stored whole in `player/new/`.

### v0.0.9

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` was compared with the original source. No blocks of the game's code are new in it, only single common statements.

### v0.0.8

- Built twice from the official jar in throwaway Prism folders: once with live downloads, and once with the network blocked.
- Every file in the finished jar matches the development build, except the manifest and the two classes that the decompiler writes in different forms.
- `changes.json` and `player/new/` were compared with the original source, as for the earlier versions. No personal details were found.

### v0.0.5

- Built twice from the official jar in throwaway Prism folders: once with the live decompiler download, and once with the network blocked.
- Every class file matches the development build, except the two that the decompiler writes in different forms.
- `changes.json` was compared with the original source. Nothing of Mojang's is left in it beyond method headers and common one-line statements.

### First version

- From the official jar to an installed instance in 14 seconds on the development computer, with the network blocked and the decompiler supplied by hand.
- 2,446 of 2,448 files in the resulting jar are identical to the released v0.0.4 jar.
  The others are the manifest and `ThreadDownloadImageDataINNER1`, as explained above.
- All 1,563 classes pass JVM verification. Menus, the block picker, a new world, and skins online and offline were checked in the running game.
- The changes applied cleanly to eight separate decompiles, also when converted to Windows line endings.
- Updating kept the world and settings. Thirteen failure cases gave a clear message and changed nothing.
- **Not yet tested:** Windows, macOS, and launching the new instance from Prism itself.

## Consequences

- The build depends on the RetroMCP-Legacy v1.0.0 download staying available. A copy can be supplied with `--decompiler`.
- The build also needs a Java 8 JDK. From v0.0.8 our code is compiled as Java 8 (it was Java 6 before), so the game needs Java 8 or newer, which Prism already uses for 1.6.4.
- `build_jar.sh` and `install_prism.sh` remain the tools for development.
