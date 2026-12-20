# Changelog

All notable project changes, newest first. Do not include usernames, home folder paths or other personal details.

## Unreleased

### Added

- A script that lets players build and install the game from their own official copy of Minecraft 1.6.4. See [player/README.md](../player/README.md) and [ADR 0003](ADR/0003-player-builds.md).
- A main [README](../README.md) with an overview and a step-by-step installation guide.

## v0.0.4: OPSec Update (2026-12-20)

Built, tested automatically, and played from Prism without problems. The first GitHub release; its notes cover everything since v0.0.1-test.

### Added

- Menu background setting: choose from 92 blocks, with search and live preview, under Video Settings. See [Menu background](menu-background.md).

### Changed

- Obsidian replaces dirt as the default menu background.
- Background blocks are half their old size in menus and a quarter in the credits, and follow the GUI Scale setting everywhere.
- Scrolling lists show a see-through black box over a still background, instead of a second background that scrolls.
- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.4".

### Tested

- In the running game, from 640x480 to 4K and at two GUI scales: search, clicking, scrolling, reset, saving, reopening the game, and use inside a world.
- The world, server, resource pack, language, general statistics, superflat and Realms lists display correctly. The Blocks and Items statistics tabs are untested.
- All 92 blocks load. Invalid settings and damaged resource packs fall back to obsidian, or to a plain color if obsidian is damaged too.

## v0.0.3 (2026-12-20)

Built and installed in Prism. Played from Prism without problems before the skin fix was added; the skin fix is tested automatically only.

### Security

- Session tokens and personal details are no longer written to logs, console output or crash reports. See [Privacy](privacy.md).
  - New class `PrivacyFilter`, plus changes to 15 existing classes.
  - Fixed a second leak: a failed online login could show the session token on the "Disconnected" screen.
- Chat, usernames, IP addresses and server addresses are no longer logged.
- `options.txt` no longer stores the last Direct Connect address, so that box is empty after a restart.
- Statistics files no longer contain the username. Existing files are renamed automatically.

### Removed

- Mojang usage statistics (the "snooper"), in both the game and the built-in server, with its settings screen and option. See [Telemetry](privacy.md#telemetry).
- The Realms availability check at startup, which sent the username and session token to Mojang. The Realms button no longer appears.

### Fixed

- Player skins and capes load again. Mojang retired the address 1.6.4 used, so every player looked like Steve. See [Skins and capes](skins.md).
  - New class `SkinLookup`, used by `ThreadDownloadImageDataINNER1`.

### Changed

- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.3".
- Options screen: "Resource Packs" is centred where "Snooper Settings" used to be beside it.

### Tested

- With network access blocked and recorded, v0.0.2 tried to contact the snooper twice and Realms once while starting and loading a new world. v0.0.3 contacted only the skin and cape address. This was before the skin fix.
- With the skin fix, a public account's modern skin and cape display in a new world, and the game contacts only the three addresses in [Skins and capes](skins.md). Without internet, the player looks like Steve and the game keeps running.
- The main menu and Options screen display correctly. A new flat world loads, runs for 10 seconds and closes without a crash.
- A test with made-up tokens, names, addresses and paths found leaks in v0.0.2 and none in v0.0.3.

## v0.0.2 (2026-12-20)

Built, installed and launched in Prism, then replaced by v0.0.3.

### Changed

- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.2" instead of "Minecraft 1.6.4". See [Game name and version text](branding.md).
  - `Minecraft`: new constant `OBSIDIAN_EDITION_TITLE`, used for the window title.
  - `GuiMainMenu`: `drawScreen` shows the same constant, and moves it up one line in narrow windows so it does not overlap the copyright notice.

### Tested

- Reopening a saved world works in `v0.0.1-test`. LAN, servers and resource packs are still untested.

## v0.0.1-test (2026-12-20)

First test version: the unmodified-gameplay 1.6.4 baseline, compiled from source and launched in Prism.
The Git tag covers scripts and docs only; the game source and jar are never published.

### Added

- `scripts/build_jar.sh`: builds a runnable jar from the source tree into `work/dist/`.
- `scripts/install_prism.sh`: installs that jar into its own Prism instance, with rollback.
- `scripts/prism_env.sh`: shared settings for the two scripts above.
- Prism instance "Minecraft Obsidian Edition" (local only, not in Git). See [ADR 0002](ADR/0002-prism-packaging.md).
- `scripts/compile_check.sh`: compiles the full source tree and logs the result.
- Local, gitignored backup of this version in `work/backups/v0.0.1-test/`.
- This changelog.

### Changed

- `scripts/compile_check.sh` now works out the project folder itself instead of storing a personal path.

### Fixed

- The decompiled 1.6.4 source now compiles with 0 errors. 14 files changed, no gameplay change intended. See [ADR 0001](ADR/0001-baseline-decompile-fixes.md).
  - Access, ambiguity and unreachable-catch fixes: `Minecraft`, `IntegratedServer`, `FolderResourcePack`, `DedicatedServer`.
  - Restored `throws` declarations: `NetClientHandler`, `TcpConnection`, `NetLoginHandler`, `ServerListenThread`, `DedicatedServerListenThread`, `IntegratedServerListenThread`, `ThreadLanServerPing`, `ThreadLanServerFind`, `FileResourcePack`, `SoundPoolURLConnection`.

### Known gaps

- Not yet tested: reopening a saved world, opening to LAN, joining a server, and loading resource packs.
