# ADR 0001: Baseline decompile fixes

- **Date:** 2026-12-19
- **Status:** Accepted. Parts A and B applied; the full tree compiles.
- **Scope:** Compiler compatibility only. No gameplay change intended.

## Context

The decompiled Minecraft 1.6.4 source does not compile with Temurin 8 `javac` as produced by RetroMCP-Legacy.
Inspecting the original `minecraft.jar` shows that the causes are already in the shipped game, not introduced by local setup:

- The `throws` declarations are missing from methods and constructors. The JVM ignores them at run time, but `javac` requires them.
- Two overriding methods are less accessible than the parent method. The obfuscated classes have the same mismatch.

The decompiler also omitted a cast that selects between two overloads of `File.listFiles`.

## Part A: the four errors first reported

| File | Change | Why |
| --- | --- | --- |
| `Minecraft.java` | In `launchIntegratedServer`, removed the `try`/`catch (IOException)` around creating `NetClientHandler` | The constructor used here cannot raise a checked `IOException`, so `javac` rejects the catch |
| `IntegratedServer.java` | `tick()` changed from `protected` to `public` | Must be at least as accessible as `MinecraftServer.tick()` |
| `FolderResourcePack.java` | Cast `DirectoryFileFilter.DIRECTORY` to `java.io.FileFilter` | Resolves the ambiguity; the original bytecode calls the `FileFilter` overload |
| `DedicatedServer.java` | `updateTimeLightAndEntities()` changed from `protected` to `public` | Must be at least as accessible as the `MinecraftServer` method |

## Part B: errors hidden behind Part A

With only Part A in place, `javac` proceeds to exception checking and stops at the first failing class.
Running it with `-XDshouldStopPolicyIfError=FLOW` lists everything at once: 22 errors in 12 files.
All are resolved by restoring `throws` in 10 files, with no logic removed:

| File | Restored |
| --- | --- |
| `NetClientHandler.java` | `throws IOException` on the two host/port constructors |
| `TcpConnection.java` | `throws IOException` on both constructors |
| `NetLoginHandler.java` | `throws IOException` on the constructor, plus import |
| `ServerListenThread.java` | `throws IOException` on the constructor |
| `DedicatedServerListenThread.java` | `throws IOException` on the constructor, plus import |
| `IntegratedServerListenThread.java` | `throws IOException` on the constructor |
| `ThreadLanServerPing.java` | `throws IOException` on the constructor |
| `ThreadLanServerFind.java` | `throws IOException` on the constructor |
| `FileResourcePack.java` | `throws IOException` on `close()`, `throws Throwable` on `finalize()` |
| `SoundPoolURLConnection.java` | `throws IOException` on `getInputStream()`, plus import |

## Verification

- `./scripts/compile_check.sh` exits 0 with 0 errors, 2 existing warnings and 1562 classes.
- All 1562 classes load and pass JVM bytecode verification (`-Xverify:all`).
- `FolderResourcePack.getResourceDomains()` returns the expected folders for a test resource pack.
- Launched in Prism on 2026-12-19 as `v0.0.1-test`; see [ADR 0002](0002-prism-packaging.md).

## Consequences

- `src_pre_fix/` remains the untouched baseline for comparison.
- Re-running the decompiler over `src/` would discard these fixes.
