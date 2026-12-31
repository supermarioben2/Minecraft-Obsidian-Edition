# The player script

`build_obsidian.py` builds Obsidian Edition from your own official copy of Minecraft 1.6.4 and adds it to Prism Launcher.

**To install the game, follow the step-by-step guide in the [main README](../README.md#installing).** This page covers the details.

## What it needs

- Prism Launcher, with a plain 1.6.4 instance that has been launched once
- A Java 8 JDK
- Python 3.8 or newer
- About 2 GB of free memory, and an internet connection for about 26 MB of downloads

## Pointing to files yourself

The script looks in the usual places. If it can't find something, or finds more than one, add one of these to the end of the command:

| Option | Use it for |
| --- | --- |
| `--prism "FOLDER"` | Prism's data folder (in Prism: Folders > Launcher Root) |
| `--jdk "FOLDER"` | A Java 8 JDK |
| `--jar "FILE"` | Your official 1.6.4 jar |
| `--decompiler "FILE"` | An already downloaded `RetroMCP-Legacy-GUI.jar` v1.0.0 |

Put the real location between the quotation marks. For example:

```
python3 player/build_obsidian.py --prism "/path/to/PrismLauncher"
```

## What it does to your computer

- Downloads one tool, the open-source decompiler [RetroMCP-Legacy](https://github.com/ReSpouted/RetroMCP-Legacy), and refuses to run it if its checksum is wrong.
- Downloads the open-source libraries the game uses (fastutil, JOML, and Netty for online worlds) from Maven Central into Prism's library folder, and checks them the same way.
- Works in a temporary folder, which it deletes when it finishes. If the build fails, the folder is kept for its logs and the script says where it is.
- Adds or updates only the "Minecraft Obsidian Edition" instance. Your other instances and your original jar are not changed.
- When updating, keeps the last build as `minecraft-obsidian.jar.previous` in the instance's `libraries` folder.

How it works is explained in [ADR 0003](../docs/ADR/0003-player-builds.md).
