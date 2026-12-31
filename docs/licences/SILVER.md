# Code ported from Minecraft: Silver Edition

**Coloured light** in Minecraft: Obsidian Edition is based on **Minecraft: Silver Edition**, another project built on
Minecraft 1.6.4: its `McplusColorLight` and `McplusDynamicLight`. The colour of each light, the way light spreads in
three colours and the way it is mixed come from there. It was rewritten for the Celeritas terrain renderer, and lives in
`ColouredLight`, `ColouredChunkVertex`, `DynamicLights` (the colours) and the terrain shader (`USE_COLOURED_LIGHT`).

**Riding in multiplayer without the delay** (`Riding`, with small changes to the boat, horse, pig, minecart and network
classes) is adapted from `McplusRide` of Silver Edition 1.12. It uses a channel of its own, so the two editions don't
mix it up.

**Fewer stutters and small fixes**, also from Silver Edition 1.11.1 and 1.12: sounds on a thread of their own
(`SoundCalls`, after `McplusSoundThread`), pictures that load with the world (`EarlyPictures`, after
`McplusMobPictures`), sky light under running water that is worked out a little at a time (`World.checkSkyLight`), one
step sound for each landing, and the hand that stays still in Creative. These were written anew for this project.

**Smooth picture and quicker mouse**, from the copy of Silver Edition 1.12 as well:

- `Antialiasing`, after `McplusPostAA` and `McplusMsaa`. The FXAA and SMAA shaders are Silver's own, adapted here. Silver
  wrote them from the published descriptions of the techniques (FXAA by NVIDIA, SMAA by Jorge Jimenez and others). Here
  the world is drawn into a picture of its own instead of being copied from the window, and smoothed before the noise and mist.
- `BlockMipmaps`, after `McplusMipmaps`. Here only the world uses the smaller textures, see-through spots take the
  colour around them, and a resource pack that doesn't fit with borders is loaded without them.
- `ScreenGamma`, after `McplusGamma`.
- `LowLatency`, after Low Latency VSync in Silver's `Minecraft`. Here the time between two refreshes is measured, and
  missed refreshes are told apart from close ones.

**Commands**, after `McplusCommands` and the command suggestions of Silver Edition 1.12: `@e` and `@s` (`EntitySelector`),
`/summon`, `/locate`, `/locatebiome`, `/item`, `/damage`, `/ride`, `/experience`, the additions to `/kill`, `/tp` and
`/time`, the list while typing (`CommandSuggestions`) and moderation in opened worlds (`Moderation`). Silver decided what they
are called and do; they were written anew here, and the searches work in another way. `/setblock`, `/fill`, `/clone` and
`/setworldspawn` are this project's own.

**Online worlds** (`E4mcSession`, `OnlineWorld`): Silver Edition 1.12's `mcplus.e4mc` showed how 1.6.4 can use e4mc's newer relays, by
sending the greeting they expect first. It was written anew here, without an open port and with the relay's certificate checked. See
[E4MC.md](E4MC.md).

**Beta Grass Colours** (`BetaColours`), after `McplusBetaColour` of Silver Edition 1.12: how a biome's green is chosen, its two
presets, and the colour of grass, leaves and vines in the hand. Here each biome's colours are worked out once and kept.

**Beta 1.7.3 worlds** (`ChunkProviderBeta`, `BetaPatches`), after `McplusBetaChunkProvider` and `McplusMushroomIsles`: Beta's
order of ores, trees and plants with 1.6.4's structures and animals, veins of clay, mushroom islands raised from the sea, and
the idea of its "Modern Beta" worlds to mix the biomes of both versions. The land itself follows Moderner Beta (see
[MODERNER-BETA.md](MODERNER-BETA.md)).

**Alpha 1.1.2 worlds** (`BetaMonoliths`, `/locate monolith`), after the "Modern Alpha" worlds of Silver Edition: more monoliths
than Alpha's own, spread over squares of land, Alpha's one biome among pieces of 1.6.4's, and finding the nearest monolith.

**Cloud Height** (Video Settings, Environment), after the same setting of Silver Edition: 64 to 320 blocks, 128 at first.

Silver Edition is under the MIT licence:

MIT License

Copyright (c) 2026 Minecraft Silver Edition contributors

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

