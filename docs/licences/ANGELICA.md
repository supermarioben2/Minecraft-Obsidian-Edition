# Code ported from Angelica

Parts of Minecraft: Obsidian Edition v0.0.8 and later are ported from **Angelica**
(https://github.com/GTNewHorizons/Angelica), a performance mod for Minecraft 1.7.10 by the GTNewHorizons team and
its contributors (see Angelica's README for the full list of authors and of the projects it builds on).

Angelica is licensed under the **GNU Lesser General Public License, version 3** ([LGPL-3.0.txt](LGPL-3.0.txt)), which
builds on the **GNU General Public License, version 3** ([GPL-3.0.txt](GPL-3.0.txt)). The ported code stays under the
LGPL-3.0: you may change and share it under those terms. Every ported part is marked in the source with a comment that
says "from Angelica (LGPL-3.0)". This project's own code is not covered by this notice.

Angelica's HUD caching is under a different licence (CC-BY-NC-SA 4.0) and is not copied into this project.

## What was ported, and where it lives

| Feature | Angelica source | Our files |
|---|---|---|
| Only animate textures that are on screen | `MixinTextureAtlasSprite`, `MixinTextureMap`, `MixinRenderBlocks` (animation), `AnimationsRenderUtils` | `TextureAtlasSprite`, `TextureMap`, `WorldRenderer`, `RenderGlobal` |
| FPS reducer | `FpsReducer`, `ReducerStateMachine` | `FpsReducer`, `Minecraft` |
| Light update range (Angelica's backport of Forge pull request 4729) | `MixinWorld_FixLightUpdateLag` | `World` |
| Dynamic dropped item render distance | `MixinRenderGlobal_ItemRenderDist` | `RenderGlobal` |
| Spawner mob render distance | `MixinTileEntityMobSpawner` | `TileEntityMobSpawner` |
| Clouds built once (Angelica 2.0.0-alpha25, from Minecraft Forge 1.12, LGPL-2.1) | `CloudRenderer`, `MixinRenderGlobal` (vbo) | `CloudRenderer`, `RenderGlobal` |
| Flat item shapes kept on the graphics card (Angelica 2.0.0-alpha25, from FalseTweaks by FalsePattern, LGPL-3.0) | `ItemRenderListManager`, `MixinItemRenderer` | `ItemRenderCache`, `ItemRenderer` |
| Block entity light looked up once a tick | `TesrLightCache`, `MixinTileEntityRendererDispatcher_LightCache` | `TesrLightCache`, `TileEntityRenderer` |
| Freeing an unknown display list doesn't crash | `MixinGLAllocation` | `GLAllocation` |
| Celeritas terrain renderer: terrain built on worker threads, drawn by region with shaders, with cave culling and entity culling (Angelica 2.0.0-alpha25 glue) | `CeleritasSetup`, `CeleritasWorldRenderer`, `AngelicaRenderSectionManager`, `AngelicaChunkBuilderMeshingTask`, `WorldSlice`, `ClonedChunkSection(Cache)`, `ChunkBuildBuffersExt`, `AngelicaFogService`, `AngelicaChunkTracker`, mixins on `RenderGlobal`, `EntityRenderer`, `WorldClient`, `ChunkProviderClient`, `TextureMap`, `TextureAtlasSprite` | `Celeritas*`, `RenderGlobal`, `EntityRenderer`, `WorldClient`, `ChunkProviderClient`, `TextureMap`, `TextureAtlasSprite`, `LandingBlocks` |
| Thread-safe block shapes and tessellators for the worker threads | `ThreadedBlockData`, `MixinBlock`, `MixinTessellator`, `MixinRenderBlocks` | `ThreadedBlockData`, `Block` (and 10 block classes), `Tessellator`, `RenderBlocks`, `BlockPistonExtension` |
| Text drawn in batches (Angelica 2.0.0-alpha25) | `BatchingFontRenderer`, `MixinFontRenderer`, `MixinGuiIngameForge` | `TextBatcher`, `FontRenderer`, `GuiIngame` |
| Custom fonts and text smoothing (Angelica 2.0.0-alpha25) | `FontProviderCustom`, `FontStrategist`, `FontConfig`, `FontConfigScreen`, `fontFilter.vsh`/`.fsh` | `CustomFont`, `FontSettings`, `TextSmoother`, `GuiFontSettings`, `GuiFontStyle`, `TextBatcher`, `FontRenderer` |
| Dynamic lights | `DynamicLights`, `ChunkRebuildManager`, `AdaptiveTickCalculator`, mixins on `Entity`, `EntityCreeper`, `EntityTNTPrimed`, `World`, `EntityRenderer` | `DynamicLights`, `WorldClient`, `RenderGlobal`, `CeleritasWorldSlice`, `CeleritasMeshTask`, `CeleritasBuildContext` |
| Zoom key | `Zoom`, `MixinEntityRenderer_Zoom`, `MixinMinecraft_Zoom`, `MixinMouseFilter` | `Zoom`, `EntityRenderer`, `Minecraft`, `MouseFilter`, `GuiControls` |
| Options for the above | `SodiumGameOptions`, `SodiumGameOptionPages` | `GameSettings`, `EnumOptions`, `GuiOptimisationSettings`, `GuiVideoSettings` |

Most features come from the newest Angelica. Where the newest version needs Angelica's own OpenGL layer (GLSM, from
Angelica 2.1.0 on), the port follows Angelica 2.0.0-alpha25, the last release before it. The cloud renderer also
carries Minecraft Forge's LGPL-2.1 notice, and the item shapes FalseTweaks' notice, in the source.

Angelica's dynamic lights are based on **LambDynamicLights** by LambdAurora, through anthxnymc's **DynamicLightsReforged**
(https://github.com/anthxnymc/DynamicLightsReforged). That code is under the MIT licence, whose text is in
[LambDynamicLights-MIT.txt](LambDynamicLights-MIT.txt). Newer LambDynamicLights versions use another licence; nothing was
taken from them.

## Celeritas and its libraries

The terrain renderer is **Celeritas** 2.5.2-GTNH (https://git.taumc.org/embeddedt/celeritas, GTNH build), by embeddedt
and contributors, based on Embeddium and Sodium (by JellySquid and contributors). It is licensed under the **LGPL-3.0**
(the same [LGPL-3.0.txt](LGPL-3.0.txt) and [GPL-3.0.txt](GPL-3.0.txt)). It is kept in the source under
`org/embeddedt/` and `com/mitchej123/`, with its shaders in `assets/sodium/shaders/`, converted to Java 8 and LWJGL 2
(see [ADR 0004](../ADR/0004-celeritas-java8-lwjgl2.md)). Our changes are marked "Obsidian Edition". Its `MergeSort`
comes from fastutil, and keeps its Apache License 2.0 notice. Its `QuadTree` keeps its LGPL-3.0 credit to XFactHD.

Two libraries are downloaded by Prism Launcher from Maven Central, not kept in this repository:

| Library | Licence |
|---|---|
| fastutil 7.1.0, by Sebastiano Vigna (https://fastutil.di.unimi.it) | Apache License 2.0 ([Apache-2.0.txt](Apache-2.0.txt)) |
| JOML 1.10.5 (https://github.com/JOML-CI/JOML) | MIT ([JOML-MIT.txt](JOML-MIT.txt)) |

The source of everything ported is in this repository (the player files in `player/`), as the LGPL asks.
