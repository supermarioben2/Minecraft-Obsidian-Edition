# ADR 0002: Packaging for Prism Launcher

- **Date:** 2026-12-19
- **Status:** Accepted. First launch succeeded on 2026-12-19.
- **Scope:** Build and install tooling only. No game source changes.

## Context

The edited source tree compiles (see [ADR 0001](0001-baseline-decompile-fixes.md)) but needs to run in Prism Launcher to be tested.
Prism runs as an AppImage inside the Lutris flatpak, so its data folder is
`$HOME/.var/app/net.lutris.Lutris/data/PrismLauncher`.
Prism's own 1.6.4 client jar has the same SHA-1 as the jar that was decompiled (`1703704407101cf72bd88e68579e3696ce733ecd`).

## Decision

### Build: `scripts/build_jar.sh`

- Compiles the whole tree from scratch, so classes from deleted files cannot linger.
- Uses only the libraries listed in Prism's metadata for Minecraft 1.6.4 and LWJGL 2.9.4-nightly-20150209, and checks their SHA-1.
  `compile_check.sh` uses the RetroMCP library folder, which also holds unrelated newer libraries, so it can accept code that would crash in Prism.
- Adds the non-code files from the original jar. Resource files placed in the source tree override them.
- Leaves out `META-INF`, because Mojang's signatures only match the original classes.
- Writes `work/dist/minecraft-obsidian.jar`.

### Install: `scripts/install_prism.sh`

- Creates a separate instance, "Minecraft Obsidian Edition", with Prism's Temurin 8 and a 4 GB memory limit.
- A component file, `patches/obsidian.json`, sets `mainJar` to the local jar in the instance's `libraries/` folder.
- Later runs replace only the jar and keep the last one as `minecraft-obsidian.jar.previous`.
  `--rollback` swaps the two.
- Sets the Java options in `prism_env.sh` (since 2026-12-31): 4 GB from the start, 384 MB of it for new data, kept there for two
  clean-ups at most. Only with 12 GB of memory or more, only over the settings the script itself once made, and only while Prism is
  closed, as it would write its own copy back. The old settings stay in `instance.cfg.previous`.
- Refuses to run while that instance's game is open, or if an instance of the same name was not created by the script.

### Settings

`scripts/prism_env.sh` holds the shared paths. `PRISM_DIR` and `JDK_DIR` can be overridden as environment variables.
Paths are resolved at run time, so no username or home folder is stored in Git.

## Alternatives considered

- **Adding the classes to Mojang's jar as a jar mod:** leaves the unused obfuscated classes in the game.
- **Prism's "Replace Minecraft.jar" button:** a manual step for every build. Kept as the fallback if the component file does not work.
- **Modifying an existing instance:** puts its worlds and settings at risk.

## Verification

- The build has 1562 classes and every non-code file from the original jar.
- Create, update, rollback and both refusal cases were tested against a temporary Prism folder.
- Prism detected and loaded the new instance.
- Prism started the game with `minecraft-obsidian.jar` as the only game jar on its launch command.
- First session, about three minutes: a new world was created, played, paused, saved and closed, with no crash report.
  The only `SEVERE` log line, `Realms: Server not available!`, also appears in the unmodified 1.6.4 instance.
- Second session: the saved world reopened and closed without errors.
- **Not yet tested:** opening to LAN, joining a server, and loading resource packs.

## Consequences

- The jar and any export of the instance contain Mojang files and must not be shared.
- A 1.6.4 instance must have been launched in Prism once, so that its libraries are downloaded.
- Each test version can be kept in `work/backups/<version>/` (gitignored): source tree, jar, diff from the baseline and checksums.
  Backups are read-only, for reference only, and sit on the same disk as the project.
- To undo everything, delete the "Minecraft Obsidian Edition" instance in Prism. This also deletes its worlds.
