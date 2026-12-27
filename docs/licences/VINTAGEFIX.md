# Changes based on VintageFix

Some fixes and memory savings in Minecraft: Obsidian Edition after v0.0.10 come from a study of **VintageFix**
(https://github.com/embeddedt/VintageFix), a performance mod for Minecraft 1.12.2 by embeddedt, who also made Celeritas.

VintageFix is licensed under the **GNU Lesser General Public License, version 3 or later** ([LGPL-3.0.txt](LGPL-3.0.txt),
[GPL-3.0.txt](GPL-3.0.txt)). Its notice reads:

> Portions copyright (C) 2020 malte0811 (FerriteCore, originally distributed under MIT)
> Portions copyright (C) 2016, 2017, 2018, 2019, 2020, 2021 Adrian Siekierka
> Portions copyright (c) 2023 embeddedt

No file of VintageFix is copied. Its changes are written for Forge and Minecraft 1.12.2, so each was written anew for
1.6.4. The changed places are marked in the source, and stay under the LGPL-3.0.

## What was taken over

| Change | VintageFix source | Our files |
|---|---|---|
| Lit TNT, blocks in minecarts and wet wolves aren't darkened twice | `mixin/bugfix/dark_entities` | `RenderTNTPrimed`, `RenderMinecart`, `RenderWolf` |
| Arrows stuck in a player, the dragon's healing beam and the dying dragon don't turn the light for what is drawn next | `mixin/bugfix/render_state_leaks` | `RendererLivingEntity`, `RenderDragon` |
| The list of active chunks is only made anew when a player enters another chunk | `mixin/allocation_rate/MixinWorldClient` | `World` |
| Looking whether a file exists doesn't open it | the resource pack caches (idea only) | `DefaultResourcePack` |
| At most 100 names are listed in chat when completing a name | `mixin/bugfix/tab_complete_ddos` | `GuiChat` |

## What the study led to

These aren't in VintageFix. They were found while looking for the same kind of waste in this game: pictures use only as
much memory as they need while loading (`TextureUtil`), the names of mobs aren't searched for colours in every frame
(`RendererLivingEntity`), and the terrain renderer makes less throwaway memory (`ChunkRenderList`, the block shaders).
