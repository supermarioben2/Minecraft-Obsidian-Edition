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

