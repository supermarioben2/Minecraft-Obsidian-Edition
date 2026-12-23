# ADR 0004: Celeritas converted to Java 8 and LWJGL 2

Date: 2026-12-21. Status: accepted (v0.0.8).

## Context

Angelica draws terrain with **Celeritas** 2.5.2-GTNH, a Sodium/Embeddium fork by embeddedt (LGPL-3.0). Angelica
2.0.0-alpha25 uses that exact version. It is written for Java 17 and calls an LWJGL 3 style interface. Obsidian Edition
runs on Java 8 with Minecraft 1.6.4's LWJGL 2.9.4, and has no mod loader, Mixin, log4j or GTNHLib.

## Decision

Celeritas' source (`celeritas-common` and `celeritas-lwjgl2-service`, the GTNH Maven sources jars) is converted once and
kept in the game source under `org/embeddedt/` and `com/mitchej123/`. Its shaders are in `assets/sodium/shaders/`.

- **Java 17 → 8**: `var` gets its real type, records become small final classes, switch expressions and pattern
  `instanceof` are written out, Lombok annotations are written out as code, and `List.of`/`Map.of` and similar become
  the helpers in `util/Java8`. This was done with throw-away tools, and the result was checked by compiling it.
- **LWJGL**: Celeritas' `LWJGLService` gets its LWJGL 2 version (`LWJGL2Service`), which is Celeritas' own. OpenGL
  constants that LWJGL 2 keeps under other class names were copied into `impl/gl/lwjgl2`. Off-heap memory uses
  `sun.misc.Unsafe`, through `MemoryUtilities` and `LWJGL2MemoryStack`, in place of GTNHLib.
- **Services**: Celeritas finds its services with `ServiceLoader`. These calls are replaced by direct `new` calls. The
  GL state manager is Celeritas' pass-through version, which calls OpenGL directly. Angelica's own state manager (GLSM)
  is not ported.
- **Removed**: Celeritas' options screen, its class transformers and its log4j logging (a small stand-in prints to the
  console instead).
- **Libraries**: fastutil 7.1.0 (Apache-2.0) and JOML 1.10.5 (MIT) aren't copied into this repository. Prism downloads
  them from Maven Central with their SHA-1, from the instance patch. The build scripts read them from `work/libs`
  (`EXTRA_LIBRARIES` in `scripts/prism_env.sh`), and the player script fetches them.
- **Our changes to Celeritas** are marked "Obsidian Edition":
  - fog uses OpenGL's own formulas (`GL_LINEAR`, and `GL_EXP` under water and in lava);
  - the light map is sampled at texel centres, as 1.6.4 does;
  - a few fields are made `protected` for the glue.

The 1.6.4 glue lives in `net/minecraft/src/Celeritas*.java`. It is a port of Angelica 2.0.0-alpha25's glue.

## Consequences

- Updating Celeritas means converting it again. Its version is fixed at 2.5.2-GTNH.
- Celeritas needs OpenGL 3.3. On older graphics the vanilla renderer is used, and the option says so.
- `sun.misc.Unsafe` is present in all Java 8 runtimes that Prism uses.
