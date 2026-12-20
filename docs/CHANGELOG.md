# Changelog

All notable project changes, newest first. Do not include usernames, home folder paths or other personal details.

## Unreleased

### Changed

- `CLAUDE.md` is no longer tracked in this repository. It stays on the development machine with its own local history.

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
- `CLAUDE.md`: project rules.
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
