# Changelog

All notable project changes, newest first. Do not include usernames, home folder paths or other personal details.

## 2026-12-19

### Added

- `scripts/build_jar.sh`: builds a runnable jar from the source tree into `work/dist/`.
- `scripts/install_prism.sh`: installs that jar into its own Prism instance, with rollback.
- `scripts/prism_env.sh`: shared settings for the two scripts above.
- Prism instance "Minecraft Obsidian Edition" (local only, not in Git). See [ADR 0002](ADR/0002-prism-packaging.md).
- `scripts/compile_check.sh`: compiles the full source tree and logs the result.
- `CLAUDE.md`: project rules.
- This changelog.

### Changed

- `scripts/compile_check.sh` now works out the project folder itself instead of storing a personal path.

### Fixed

- The decompiled 1.6.4 source now compiles with 0 errors. 14 files changed, no gameplay change intended. See [ADR 0001](ADR/0001-baseline-decompile-fixes.md).
  - Access, ambiguity and unreachable-catch fixes: `Minecraft`, `IntegratedServer`, `FolderResourcePack`, `DedicatedServer`.
  - Restored `throws` declarations: `NetClientHandler`, `TcpConnection`, `NetLoginHandler`, `ServerListenThread`, `DedicatedServerListenThread`, `IntegratedServerListenThread`, `ThreadLanServerPing`, `ThreadLanServerFind`, `FileResourcePack`, `SoundPoolURLConnection`.

### Known gaps

- The game has not been launched from this build yet.
