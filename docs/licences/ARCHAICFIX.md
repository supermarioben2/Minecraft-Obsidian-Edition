# Changes based on ArchaicFix and Phosphor

The light engine and some other changes in Minecraft: Obsidian Edition after v0.0.12 come from **ArchaicFix**
(https://github.com/embeddedt/ArchaicFix, commit 0f444d1), a mod with fixes and speed-ups for Minecraft 1.7.10 by embeddedt,
who also made Celeritas and VintageFix. Its light engine is a backport of **Phosphor** by JellySquid.

ArchaicFix is licensed under the **GNU Lesser General Public License v3.0** ([LGPL-3.0.txt](LGPL-3.0.txt),
[GPL-3.0.txt](GPL-3.0.txt)), and so are the files below that are based on it. Its occlusion culling is an exception: it is
derived from Mojang's own code, isn't under that licence, and **nothing of it was used**.

## What was taken over

| Change | ArchaicFix source | Our files |
|---|---|---|
| Light is only worked out when it is needed, all changes together, brightest first; changes next to land that isn't loaded are remembered in the chunk and saved with it | the Phosphor light engine | `LightEngine`, `Chunk`, `World`, `WorldClient`, `WorldServer`, `ChunkProviderServer`, `AnvilChunkLoader`, `Packet51MapChunk`, `NetClientHandler` |
| New worlds with the same name are numbered | `mixins/client/core/MixinGuiCreateWorld` | `GuiCreateWorld` |
| Finding chunks faster | `mixins/common/core/MixinLongHashMap` (idea only) | `LongHashMap` |
| Worlds that were left don't stay in memory | several (idea only) | see the changelog |

## What is different here

- The light engine is written anew for 1.6.4, with plain queues of positions and a small table of chunks.
- Only the thread that owns a world works out light. In ArchaicFix any thread that reads light could start it, which clashed
  with Angelica's chunk-building threads (issue 173). Here those threads only read copies made beforehand.
- The player's game spreads much light work over frames, by how long a frame takes.
- New land is decorated with the original game's light, as flowers, mushrooms and trees look at it, so worlds still come out
  the same from their seed. All light touched meanwhile is then checked.
- Land saved by earlier versions is checked in full once, when it is loaded.
- `LongHashMap` is our own: chunks are placed like squares on a grid. ArchaicFix's formula was measured and was slower here.

## What was left out

- Occlusion culling: the Celeritas renderer already has a newer one of its own (Video Settings, Optimisation, Cave Culling).
- Fixes for Forge and its mods, which this game doesn't have.
