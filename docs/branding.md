# Game name and version text

How the game shows its name and version, and what to change for a new version.

## For each new version

1. Change `OBSIDIAN_EDITION_TITLE` in `Minecraft.java` (package `net.minecraft.src`).
2. Run `scripts/build_jar.sh`, then `scripts/install_prism.sh`.
3. Run `scripts/make_player_files.py`, so that players get the same version.
4. Add the version to `docs/CHANGELOG.md`, and update the version and the lists of changes in `README.md`.

## Where it is used

| Place in the game | Class and method | Notes |
| --- | --- | --- |
| Window title bar | `Minecraft.startGame` | Set once, while the game starts |
| Main menu, bottom left | `GuiMainMenu.drawScreen` | Redrawn every frame |

The main menu text shares its line with the copyright notice. The current text is 161 pixels wide, against 73 for the original.
When both do not fit, such as in a 1024x768 or 640x480 window, `drawScreen` moves the version text up one line (10 pixels).
The copyright notice is unchanged.

## Deliberately still "1.6.4"

| Place | Class | Why |
| --- | --- | --- |
| Server list and server queries | `MinecraftServer.getMinecraftVersion`, `ServerData` | Tells other games and servers which version this is compatible with |
| Realms requests | `McoClient` | Sent to Mojang's service. Not used since v0.0.3, which removed the Realms check |
| F3 debug screen | `GuiIngame` | Not part of this change |
| Crash reports | `CallableMinecraftVersion` | Not part of this change |
| Server logs and ban list header | `IntegratedServer`, `DedicatedServer`, `BanList` | Not part of this change |

The `--version` launch argument comes from Prism and is separate from this text.
