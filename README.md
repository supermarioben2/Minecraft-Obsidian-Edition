# Minecraft: Obsidian Edition

Obsidian Edition is a fan-made mod of Minecraft Java Edition 1.6.4. The goal is to reimagine that classic version with new features and mechanics.
It runs on its own, so you don't need Forge, Fabric or any other mod loader.

It's still early in development. So far it has:

- **More privacy:** the game no longer sends usage statistics to Mojang, and your login details stay out of its log files.
- **Working skins and capes:** they stopped loading in the original 1.6.4.
- **Custom menu backgrounds:** choose from 92 blocks.

The [changelog](docs/CHANGELOG.md) lists everything that has changed.

## How installing works

We can't give you a finished game to download, because it would contain Mojang's work. Instead, this project includes a small program called the **player script**.
It takes your own copy of Minecraft 1.6.4, adds our changes, and puts the result in Prism Launcher for you.

Your normal Minecraft, your other Prism instances and their worlds are not changed.

> **Tested on Linux only.** It should also work on Windows and Mac, but nobody has tried it there yet.

## Installing

You only need to do steps 1 to 4 once.

### Step 1: Install Prism Launcher

Prism Launcher is a free program for running different versions of Minecraft.

1. Download it from [prismlauncher.org](https://prismlauncher.org) and install it.
2. Open it and sign in with the Microsoft account that owns your copy of Minecraft.

### Step 2: Get Minecraft 1.6.4

1. In Prism, click **Add Instance**.
2. Choose version **1.6.4** from the list and click **OK**. Leave the mod loader set to **None**.
3. Select the new instance and click **Launch**.
4. When you see the Minecraft main menu, close the game.

This downloads the official files that the player script needs.

### Step 3: Install Java 8

You need the **JDK** version of Java 8. The Java that Prism installs for itself isn't enough.

1. Go to [adoptium.net/temurin/releases/?version=8](https://adoptium.net/temurin/releases/?version=8).
2. Choose your operating system, and make sure the package type is **JDK**, not JRE.
3. Install it:
   - **Windows:** download the `.msi` file, open it and follow the steps.
   - **Mac:** download the `.pkg` file, open it and follow the steps.
   - **Linux:** download the `.tar.gz` file. In your home folder, create a folder called `.jdks` and extract the file into it.

### Step 4: Install Python

- **Windows:** download Python from [python.org/downloads](https://www.python.org/downloads/) and install it. If the installer offers **Add python.exe to PATH**, tick it.
- **Mac:** download Python from [python.org/downloads](https://www.python.org/downloads/) and install it.
- **Linux:** you almost certainly have it already.

### Step 5: Download Obsidian Edition

1. On this project's main page, click the green **Code** button, then **Download ZIP**.
2. Extract the ZIP file. On Windows, right-click it and choose **Extract All**.
3. Open the extracted folder. You're in the right place if you can see a folder called `player`.

### Step 6: Run the player script

First, open a terminal (a window for typing commands) in that folder:

- **Windows:** click the address bar at the top of the folder window, type `cmd` and press Enter.
- **Mac:** open the **Terminal** app, type `cd` and a space, drag the folder into the window and press Enter.
- **Linux:** right-click an empty space in the folder and choose **Open Terminal Here** or similar.

Then copy in the command for your computer and press Enter.

**Windows:**

```
py player\build_obsidian.py
```

**Mac and Linux:**

```
python3 player/build_obsidian.py
```

It usually takes about a minute and needs an internet connection. When it has worked, you'll see a line starting with **Done.**

### Step 7: Play

1. Close Prism Launcher and open it again.
2. Select **Minecraft Obsidian Edition** and click **Launch**.

You should see "Minecraft: Obsidian Edition" and the version number in the bottom left of the main menu.

To change the menu background, go to **Options > Video Settings > Menu Background**.

## Updating

Close Minecraft, then repeat steps 5 to 7 with the new version. Your worlds and settings are kept, but it's always wise to back up worlds you care about.

## Removing it

In Prism, right-click **Minecraft Obsidian Edition** and choose **Delete**. **This also deletes the worlds you made in it.**

## If something goes wrong

The player script normally tells you what's wrong and how to fix it. These are the most likely problems:

| What you see | What to do |
| --- | --- |
| `python3` or `py` is not found | Repeat step 4, then open a new terminal. |
| `can't open file` | The terminal is in the wrong folder. Repeat step 6 from the folder that contains `player`. |
| "Prism Launcher was not found" | Open Prism once. If that doesn't help, see [Pointing to files yourself](player/README.md#pointing-to-files-yourself). |
| "More than one Prism Launcher was found" | See [Pointing to files yourself](player/README.md#pointing-to-files-yourself). |
| "No official Minecraft 1.6.4 jar was found", or a message about launching a plain 1.6.4 instance | Repeat step 2. Make sure you launch the game, not just create the instance. |
| "A Java 8 development kit (JDK) is needed" | Repeat step 3, and check that you chose **JDK** and version **8**. |
| "The download failed" | Check your internet connection and try again. |
| "did not decompile as expected" | Run the same command again. |

## Please don't share the finished game

The finished game contains Mojang's work, so please don't upload it or send it to others. Share this project instead, so they can build it from their own copy.

---

Obsidian Edition is an unofficial fan project. It is not made, approved or supported by Mojang or Microsoft.
