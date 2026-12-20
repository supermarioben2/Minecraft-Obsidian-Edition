# Play Minecraft: Obsidian Edition

`build_obsidian.py` builds the game from **your own official copy of Minecraft 1.6.4** and adds it to Prism Launcher as a separate instance.
None of Mojang's code or artwork is included here, which is why you need your own copy.

## What you need

1. **Prism Launcher**, signed in to an account that owns Minecraft.
2. **Minecraft 1.6.4:** in Prism, create a plain 1.6.4 instance and launch it once. This downloads the official files.
3. **A Java 8 JDK:** "Temurin 8 JDK" from [adoptium.net](https://adoptium.net). The Java that Prism installs cannot compile.
4. **Python 3.8 or newer.**

You also need about 2 GB of free memory, and an internet connection for one 3 MB download.

## Build and install

Download this whole project, open a terminal in its folder, and run:

```bash
python3 player/build_obsidian.py
```

On Windows, use `py player\build_obsidian.py`.

It takes about a minute. Then launch "Minecraft Obsidian Edition" in Prism. Restart Prism first if the instance is not listed.

To update, download the new version of this project and run the same command. Your worlds and settings are kept, and the previous build is saved as `minecraft-obsidian.jar.previous` in the instance's `libraries` folder.

## If something is not found

The script looks in the usual places and tells you what is missing. You can also point to things yourself:

| Option | Use it for |
| --- | --- |
| `--jar FILE` | Your official 1.6.4 jar |
| `--prism FOLDER` | Prism's data folder (in Prism: Folders > Launcher Root) |
| `--jdk FOLDER` | A Java 8 JDK |
| `--decompiler FILE` | An already downloaded `RetroMCP-Legacy-GUI.jar` v1.0.0 |

## What it does to your computer

- Downloads one tool, the open-source decompiler [RetroMCP-Legacy](https://github.com/ReSpouted/RetroMCP-Legacy), and refuses to run it if its checksum is wrong.
- Works in a temporary folder, which it deletes when it finishes. If the build fails, the folder is kept for its logs and the script says where it is.
- Adds or updates only the "Minecraft Obsidian Edition" instance. Your other instances and your original jar are not changed.

**Please do not share the finished game or an export of the instance.** Both contain Mojang's work. Share this project instead.

Tested on Linux only. Windows and macOS should work but have not been tried yet.
