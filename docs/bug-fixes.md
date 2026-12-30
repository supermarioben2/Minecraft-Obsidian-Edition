# Vanilla bug fixes

Technical notes on the bugs from the original Minecraft 1.6.4 that Obsidian Edition fixes. For a plain-language list, see the [README](../README.md#bugs-weve-fixed). Numbers refer to Mojang's bug tracker.

The fixes are written for this project. [Minecraft Silver Edition](https://github.com/phoenixinflames/Minecraft-Silver-Edition) was the main reference, and the notes say where our fix differs.

## v0.0.16

Tested in Default, Beta 1.7.3 and Alpha 1.1.2 worlds, with and without Large Biomes, and Alpha also with Winter.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-119599 | Each chunk got its snow before the chunks beside it had their trees, so leaves near its border stayed green | `LandSnow` finishes the snow once all chunks around have been made. Bare leaves near a cold place in seed 1: 28 in Default, 41 in Large Biomes, 29 in Alpha, now none. All other blocks come out the same from their seed | Not checked |
| No report | `SoundManager.resumeAllSounds` started every looping sound again after the pause menu, also those that had ended | It remembers which ones it paused. In a test with one running and one ended sound, the ended one started again 3 of 3 times, now never | Not checked |
| No report | Random block ticks and flowing water at the edge of the loaded land loaded or made the chunks behind it, one after the other | `WorldServer` leaves blocks within 5 blocks of missing land alone until it is there | Not checked |

## v0.0.15

Tested in every world type with every choice of structures.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-131236 | `ChunkProviderGenerate.findClosestStructure` gave the place of a stronghold even in worlds made without structures, so Eyes of Ender flew to nothing and were used up | It asks `mapFeaturesEnabled` first, and the eye stays in the hand | Not checked |

## v0.0.14

Each fix was tested against the build before it.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-127400 (one part of it) | A flat screen stretches what is away from its middle, by 1/cos(a) across and 1/cos(a)² outwards. With a field of view of 90 the moon covered up to 6.65 times as much of the screen in the corners | `SkyShape` takes the stretching out of the sun and the moon in a vertex shader (now at most 1.07 times, which is rounding to whole dots). For stars and the Milky Way it levels off at 1.4. Places in the sky stay, and so does the land | Not fixed (the report was open in December 2026) |
| No report | `ServerConfigurationManager.allowUserToConnect` cut an address at its first colon, so bans of IPv6 addresses didn't work | `Moderation.addressOf` | Not checked |
| No report | `CommandHandler.getPossibleCommands` completed commands without asking whether the player may use them, which could show banned names and addresses | It asks first | Not checked |

## v0.0.13

Each fix was tested against the build before it.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-107257 | `AnvilChunkLoader.writeNextIO` took a chunk off the list before it was in the file. Loaded in between, it came back older, or was generated anew if it had never been saved. A test that saves and loads all the time got older land 21,160 times in 2.9 million loads and none 43,857 times | The chunk being written is remembered until it is in the file, and `loadChunk` looks there too. The same test: none in 1.6 million loads | Later versions |
| No report of its own (close to MC-10976) | The server writes too (`saveExtraData`). With the "File IO Thread" busy on an older version of the same chunk, that one could be finished last and stay | `writeNextIO` runs one at a time. When aimed at that moment, the older version won 508 of 508 times before, and never now | Not checked |
| MC-116690 | Light changed beside land that wasn't loaded stopped at its edge for good: 29,748 blocks too dark in a test with lamps | `Chunk.lightEdges` remembers the sections, is saved, and both sides are checked when the land is loaded (from ArchaicFix's Phosphor) | Later versions |
| No report | Light was worked out within 17 blocks of each change only, so a large roof high up left 30,310 blocks too bright | `LightEngine` follows light as far as it reaches | Not checked |
| MC-80966 (the closest report) | World generation puts lava into caves without lighting it: 4,129 to 36,052 dark blocks per seed in 225 chunks | `LightEngine.checkUnlitLamps`, when the light of a new chunk is finished | Later versions |
| No report | With 64 or more changes in a chunk, only the changed sections are sent. The player's game never learned that the light around them changed | `LightEngine.sectionsReplaced` checks the blocks around them | Not checked |
| MC-29277 (the connection of a stopped server); no report found for the others | Worlds that were left stayed in memory. They were held by `RenderGlobal`, `RenderManager`, `TileEntityRenderer`, `EffectRenderer`, `Minecraft`, `WorldGenBigTree`, `EnchantmentHelper` and the stopped `IntegratedServer`, and since earlier versions of ours by `EyeEffects`, `Darkness`, `SinglePlayerTicks` and finished chunk-building threads | Each lets go when the world is left. A test that follows references found 11 of 11 old worlds and players still there before, and none now | Not checked |

## v0.0.12

Each fix was tested against the build before it.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-10976 (the closest report) | `Minecraft.loadWorld` closed all region files when leaving a world, while the "File IO Thread" could still be writing: that piece was lost ("Stream Closed" in the log), and a piece loaded just then seemed never to have been made. Also, a piece handed to `ThreadedFileIOBase` just as it finished could stay unwritten | `RegionFileCache` looks a file up and reads or writes it in one go that closing has to wait for. The thread looks once more before it leaves the list. In a test that forces the bad timing, 1,565 of 1,600 pieces lost their last save before, and none now | Later versions |
| No report | `GuiIngame.renderVignette` moved the dark edges of the view a hundredth of the way each frame: seconds at 60 FPS, a tenth of a second at 3000 | The fade follows time. They also start in deeper darkness and are weaker | Not checked |

## v0.0.11

Each fix was tested against the build before it.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-7508, MC-51752 | `Chunk.generateHeightMap` and `generateSkylightMap` began one block too low and missed the top layer of the highest section (height 15, 31, 47, 63 and so on). Sky light came through a roof there | Both begin at the top layer. Land that is still being generated keeps the old start, so worlds come out the same from their seed: 1,024 chunks were compared | Later versions |
| MC-6932, MC-41825, MC-105248 | Lit TNT, blocks in minecarts and wet wolves were black in the dark: the light map darkened them, and their own brightness did so again | They are drawn at full brightness, and only the light map darkens them (from VintageFix) | Later versions for MC-6932, not checked for the others |
| MC-10135 | Arrows stuck in a player set the lights up again while the view was turned, so everything drawn after them was shaded from another side. The dragon's healing beam and the dying dragon did the same | Lighting is only switched off and on (from VintageFix) | 1.15 for arrows, not checked for the dragon |
| MC-14946 | Horses, boats and pigs only moved once the server had answered | The rider's game moves them, and the server checks each move (`Riding`, from Silver Edition). Both sides need this version | Not checked |
| MC-669 | In Creative, the hand moved when a block couldn't be placed | It only moves when something happened | 1.9 |
| No report | Water running down into a big cave froze the game for 141 to 557 ms | The sky light it changes is worked out a little each frame | Not checked |
| No report | Landing from a jump played two step sounds on top of each other | One sound for each landing | Not checked |
| No report | Completing a name in chat listed every match. 5,000 names froze the game for 63 ms | At most 100 are listed (from VintageFix) | Not checked |

## v0.0.9

Each fix was tested against v0.0.8.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| No report | Text with a shadow, such as chat, started in the style it ended in: bold, underlined, struck through, slanted or scrambled, up to the first colour code | `FontRenderer.drawString` clears the style between drawing the shadow and the text | Not checked |
| No report | Water behind a Nether portal or ice was missing, and so was a portal behind water (Fancy graphics) | `EntityRenderer.renderWorld` first recorded the nearest see-through face of each pixel and then drew only that one. Celeritas already sorts these faces, so with it they are drawn once, furthest first. The far sides of water and portals are left out, so on their own they look as before. The Vanilla renderer can't sort them and is unchanged | Not checked |
| No report | After a far teleport the player sank up to four blocks into the ground, because the game had their new position before it had the land | `NetServerHandler.setPlayerLocation` has the 3 by 3 chunks around the player sent first (`EntityPlayerMP.sendLandAround`); the same goes for joining, respawning and changing dimension | Not checked |
| No report | After a teleport, the chunk the player had left could be unloaded before their next update, and they were removed from the world with it (20 of 60 teleports in a test) | `PlayerManager.loadAround` moves the player to their new chunk at once | Not checked |

## v0.0.7

Part 3 of 3 of the fixes & optimisation update. Each fix was tested against v0.0.6.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-165038 | Ghasts never swelled up before they shot. Mob heads turned in 5-degree jumps, and slimes squished without moving smoothly | The server shares the ghast's attack counter, every head turn is sent and eased over three ticks, and the slime keeps its last squish | Ghasts: still open. Heads: later versions |
| No report | Falling sand and gravel vanished for a moment as they landed | The falling block is drawn until the chunk is redrawn with the landed block | Later versions |
| No report | Smoke when lava meets water or a redstone torch burns out, the puff when a golem or Wither is built, hearts when a baby animal is born, endermen's teleport trails and the dragon's blasts were made on the server, where nobody saw them | The server sends them to players within 32 blocks | Later versions |
| No report | Particles looked as if they were under water, ice or a Nether portal, even in front of it | Particles are drawn after these blocks, and those behind them before as well | Not checked |
| No report | Stutters while exploring the Nether, and dark patches beside lava and glowstone | The server works out a new chunk's light once, and the game spreads light updates over frames | Not checked |
| No report | A player who teleported stayed invisible to others until they walked a few blocks | Who sees an entity is decided by where it is now | Not checked |
| No report | Rain made no sound with Particles set to Minimal | Splashes are still placed for the sound, but not shown | Not checked |
| No report | Spruce, birch and jungle logs showed oak wood on their ends | The game's own picture is coloured like each tree's planks and bark while loading | Later versions |
| No report | Slim skins showed black stripes on the arms | Players with a slim skin get 3-pixel arms | 1.8 |
| No report | Living big oak, huge jungle, swamp, pine and spruce trees shed leaves | Leaves reach 7 blocks from a log, and big trees grow none out of reach | 1.14 (the reach) |
| No report | Pine and swamp trees didn't grow above height 128 | The limit is now the height of the world, 256 | Not checked |
| No report | World generation queued a fall check for each block of sand and gravel | Only blocks with nothing under them are checked | Not checked |

The ideas for these fixes come from Minecraft Silver Edition (MIT licence). The code is our own.

### MC-165038: ghasts, heads and slimes

- **Ghasts:** `RenderGhast` grows a ghast with its `attackCounter`, which counts up to 20 before a shot. Since 1.3 only the server has the counter. `EntityGhast` now keeps it in data watcher slot 17, and the game reads it each tick (`onUpdate`). Unmodified games ignore the slot. Against a server without it, the game counts the last half of the swell itself while the ghast shows its shooting face.
- **Heads:** `EntityTrackerEntry` sent a head turn only once it reached 4/256 of a turn (5.6 degrees), and the game set it at once. Now every change is sent. Outside smooth single player mobs are checked every 3 ticks, so `EntityLivingBase.setServerHeadYaw` spreads the turn over 3 ticks, as later versions do. Other players' heads are set as before.
- **Slimes:** `EntitySlime.onUpdate` copied `squishFactor` into `prevSquishFactor` after changing it, so the two were always equal and nothing was blended between ticks. It is now copied before.

### Falling blocks landing

- `RenderFallingSand` stopped drawing a falling block as soon as its block arrived. The chunk is only redrawn with the block later: in the same frame within 16 blocks, otherwise two chunks a frame, nearest first. The server may also remove the falling block before its block arrives.
- `LandingBlocks` keeps drawing the falling block until its chunk has been rebuilt after the block arrived. `WorldRenderer.builds` (with Celeritas `RenderSection.startRebuild` and `getRebuildShown`) counts rebuilds, so a chunk that keeps changing doesn't keep it drawn. It gives up after a second, or after half a second if the block never arrives. If the block would break into an item (on a torch, say), it lets go at once. A removed falling block is drawn with the other entities (`RenderGlobal.renderEntities`).
- While the landed block fills its space, the falling block is lit from its brightest side (`LandingBlocks.brightestSide`), as that space has no light inside it. The space above is filled too in a column.
- With Celeritas, the check first compared frame numbers. Celeritas only changes those when its render lists change, so while the camera stood still the rebuild was never noticed, and the falling block stayed for the full second, flickering over the landed one. Rebuilds now have numbers of their own.

### Server effects

- 1.6.4 could show particles the server sent (`Packet63WorldParticles`) but never sent any. `World.spawnParticleForAll` shows a particle on the game's side. In `WorldServer` it sends it to players within 32 blocks; the game shows particles up to 16 blocks away. The packet has no direction, so a particle's motion becomes a random one of the same size.
- Used for code that runs only on the server: `BlockFluid.triggerLavaMixEffects`, the burn-out smoke in `BlockRedstoneTorch.updateTick`, the golems in `BlockPumpkin.onBlockAdded`, the Wither in `BlockSkull.makeWither`, the birth hearts in `EntityAIMate` and `EntityAnimal`, `EntityEnderman.teleportTo`, and `EntityDragon.destroyBlocksInAABB`.
- Hearts when an animal is fed were already sent (entity status 18). Other particle code also runs in the game itself, and is unchanged.
- An enderman in the rain or on fire is now teleported only by the server. The game teleported its own copy to a different random place, with a trail pointing there, until the server put it right.

### Particles and see-through blocks

- Particles don't record their depth. `EntityRenderer.renderWorld` drew them before the see-through blocks (water, ice, Nether portals and tripwire), which then covered every particle.
- All particles are now drawn after those blocks, so depth decides for each pixel which is in front. Particles that may be behind one are drawn before it as well, so bubbles still show through the surface.
- `BehindWater` finds those particles by checking the blocks between the camera and each one, once a tick and when the camera has moved 0.1 blocks. When in doubt a particle is drawn both times. That only shows on faint particles, which can look slightly stronger near water. Without see-through blocks in view, nothing is checked.
- Silver Edition compares whether the camera and the particle are each in water. Checking the blocks between them also covers smoke behind a wall of water, ice and portals.
- Large explosion clouds and items being picked up record their depth, so they were already right.

### Nether light

- New Nether chunks had no light. The server and the game each checked every block of every chunk, over 512 ticks. Each lava, fire or glowstone block the server sent also re-lit up to 15 blocks around it, all in one frame.
- **Server:** `WorldServer.finishSkyLight` now also handles worlds without a sky. Once the chunks around a chunk are in place, `NetherLight` spreads the light of all its blocks together, brightest first, for at most about 5 ms a tick (chunks about to be sent come on top).
- Corrections reach players who already have the chunk. They wait up to 40 ticks for the neighbouring chunks, so a chunk is not sent again for each one. Light from newly generated neighbours is sent too (`WorldServer.startRecordingNewLand`).
- Sections of only air were never sent, so the light above the lava sea was missing in them. In worlds without a sky they are now sent when they are lit.
- **Game:** `WorldClient` queues the light checks after block changes and does about 2 ms of them a frame, and at least one. A change to a block that shines and blocks light like the old one needs no check. This applies in every dimension.
- A light update stops 17 blocks from where it began, so it leaves blocks with a check of their own waiting to that check (`World.hasLightCheckQueued`). Without this, several lights placed together left dark spots.
- `lightByServer` tells the game that it needs no checks of its own. It only exists within one computer. Over a network the game still checks, for about 2 ms a tick, and finds nothing to correct if the server runs this version.
- Silver Edition also skips the game's checks and queues light updates. The spreading, the corrections and the rule for waiting checks are our own.

### Invisible after a teleport

- `EntityTrackerEntry.updatePlayerEntity` decided who sees an entity by the position last sent to players. Right after a teleport that is still the old one, and the check only runs again once the entity has moved 4 blocks. It now uses the entity's own position, for the distance and for the chunk.
- This also works the other way: a player who teleports away is removed from the others' games at once. Only the server needs the fix, so older games joining it benefit too.

### Rain sound

- `EntityRenderer.addRainParticles` plays the rain sound at one of the splashes it makes, and Minimal made none. Minimal now looks for as many places as Decreased, without showing anything. The other settings are unchanged.

### Log ends

- The code was right. Mojang's 1.6.4 files hold the same picture, oak's, under all four names (`log_oak_top`, `log_spruce_top`, `log_birch_top`, `log_jungle_top`).
- `LogTops` runs as a texture loads (`TextureAtlasSprite.loadSprite`). If the picture is exactly the game's own oak top, its wood is coloured by the difference between oak planks and that tree's planks, and its rim by the difference between their barks. Nothing on disk changes and no Mojang picture is shipped. A resource pack's own picture is never touched.
- Silver Edition ships new pictures instead.

### Slim skins

- A slim skin leaves the fourth column of the arms empty. `ImageBufferDownload` makes the body solid, which turned that column black, and `ModelBiped` always drew it.
- Mojang's profile answer says whether a skin is slim. `SkinLookup` already asks for it to find the skin, so nothing more is sent. `RenderPlayer.chooseModel` then draws the player with `ModelSlimPlayer`, in the world, in the inventory and for your own hand.
- Until the skin has arrived the player is Steve with normal arms. Items sit in the middle of the slimmer hand. Armour sleeves keep their size, as in newer versions.
- Silver Edition's slim arms hang half a pixel lower, as in 1.8. Ours stay level with the shoulders and with armour.

### Leaves

- `BlockLeaves.updateTick` let leaves live 4 steps from a log, through other leaves. Placing the trunk already makes a tree's leaves check themselves, so trees lost leaves without anyone touching them.
- `LeafSupport.isHeldUp` searches up to 7 steps and stops at the first log. `BlockLog.breakBlock` tells leaves up to 7 blocks away to check again, so felled trees still lose all their leaves.
- Close to land that isn't loaded, a leaf now waits. Vanilla used the answer of the last leaf it had checked, whichever tree that was on.
- `WorldGenBigTree` and `WorldGenHugeTrees` note the leaves they place, and `LeafSupport.trimNewTree` removes those out of reach when the tree is done. This covers new land and saplings.
- Trees in existing worlds keep the leaves they still have, apart from leaves out of reach.

### Tall pine and swamp trees

- `WorldGenTaiga1` and `WorldGenSwamp` had the old world height, 128, in three places each. The other trees already used 256. The same seed makes the same land, apart from these trees above 128.

### Sand and gravel checks

- `BlockSand.onBlockAdded` queued a check for each block. The server does at most 1000 updates a tick, oldest first, so redstone and water waited behind them.
- While land is made (`fallInstantly`), a check is now queued only if the block can fall. Blocks placed in play are unchanged, and removing the block underneath still makes sand fall.

### Not needed: flapping chickens

- Silver Edition also fixed chickens that flap forever on the ground. This doesn't happen here: smooth single player already works out when a mob stands on something (`EntityLivingBase.updateLegsAndFooting`), and the unchanged movement used in multiplayer does so too.

### Testing v0.0.7

Compared with v0.0.6 in the real game (`work/tests/run_cli5.sh`, `run_cli6.sh`, `run_cli7.sh`, `run_cli8.sh`, `run_cli9.sh`, `run_cli11.sh` and `run_mp8.sh`), and on a server (`run_sim10.sh`).

| Bug | Before | After |
| --- | --- | --- |
| Ghasts | Attacking for 10 seconds (4 shots), the attack counter rose to 19 on the server and stayed 0 in the game. The ghast stayed its normal size | The game followed the server and the ghast grew to 5.27 wide (4.50 normally) before each shot. Against a server that doesn't share the counter, it still grew for the last half |
| Heads | A head turning 1 degree a tick, outside smooth single player: no turn in 82 of 99 ticks, then up to 7 degrees at once. At 3 degrees a tick: up to 9.8 degrees at once | Turned every tick: at most 1.4 degrees a tick at 1 degree a tick, 3.3 at 3. Smooth single player is unchanged |
| Slimes | The squish was blended between ticks in 0 of 136 ticks | In 121 of 127 (the others are when it is still) |
| Falling sand | Landing 25 blocks away while other chunks waited to be redrawn: 2 frames of bare ground at every landing (15 of 15) | No gaps (0 of 15), and no dark frames. Close up, neither version showed a gap |
| Effects | None of these reached the game: lava and water smoke (8), torch burn-out smoke (5), golem and Wither puffs (120 each), birth hearts (7), enderman trails (128 each), dragon blast (1) | All arrived, with exactly the numbers the server made. Feeding hearts are unchanged (14) |
| Enderman in rain | 64 trails in 10 seconds, none along the path the server teleported it | No trails elsewhere: every trail shown lies along a real teleport |
| Particles and water | A test particle in front of, behind, above and under water, ice and a portal, in Fancy and Fast graphics: 10 of 24 cases wrong, all of them particles in front that were covered | 0 of 24 wrong |
| Particle speed | 3000 particles over a pool: 0.45 ms a frame | 0.49 ms. With 200 particles there is no difference |
| Nether stutters | 25 seconds over 500 blocks of new Nether: 1% low 171 FPS, 19 frames over 33 ms, worst 103 ms. Light took 1.8 s of the game's time, up to 102 ms in one frame | 1% low 288 FPS, no frames over 33 ms, one over 16.7 ms (worst 29 to 32 ms). Light took 1.0 s. Average FPS unchanged |
| Nether light | Half a minute after landing, within 5 chunks: 77,000 blocks too dark in the game and 55,500 on the server | None on either, also in a world saved by v0.0.6. 147 lights placed or removed at once: all correct, at most 3 ms of light a frame (73 ms before) |
| Teleports | Two players on a real server. Teleported back in 5 ways (`/tp`, 40 blocks away, ender pearl, from the Nether, away and back at once): invisible to the other player each time | Visible each time, also to a v0.0.6 game on the new server |
| Rain sound | Minimal: 0 sounds in 10 seconds, in Fancy and Fast. Other settings: 68 to 70 | Minimal: 69, with no splashes shown. Other settings unchanged |
| Slim skins | Modern and old-format slim skins, seen from behind: about 6,000 black pixels on the arms | None from any side, holding items, in armour or after reloading textures. Your own arm is slim too. Normal skins and Steve look the same, and the same addresses are asked |
| Log ends | All four the same picture, upright and lying down | Four different ones. With a pack that has its own oak and spruce ends, both show exactly as in the pack |
| Leaves | 40 to 60 trees of each of 9 kinds, every leaf checked until nothing changed. Lost: huge jungle 26%, big oak 22%, swamp 15%, pine 5%, spruce 3%, others none | None lost, also for trees grown from saplings. All leaves still go when a tree is felled |
| Leaves out of reach | In 60 big oaks 23 leaves, in 40 huge jungle trees 196 | None |
| Leaf speed | 8 to 12 millionths of a second for a leaf check, 7 to 8 for a broken log | 0.3 to 0.7 for a leaf check, 25 to 29 for a broken log. Growing a tree: no clear difference |
| Tall trees | 20 tries at each height: no pine or swamp tree from 125 up | All 20 grow at every height tried up to 240 |
| Sand checks | 1024 new chunks: 601,826 updates waiting (82 MB), of which about 5,700 had to fall. A redstone lamp due in 4 ticks changed after 603 (30 seconds) | 6,067 waiting (1 MB), the lamp changed after 7 ticks. Chunks took 2.1 ms each instead of 2.4 to 2.5 |
| Same world | Two seeds, 1024 and 484 chunks, with desert and forest | Every block the same as in v0.0.6. The same amount of sand and gravel hangs in the air after everything has settled |
| Speed after these | Standard flight: 1377 FPS average, 1% low 257 | 1377 and 254 |
| Chickens | On 12 kinds of ground, on block edges, after a fall and in multiplayer: no flapping, in either version | |
| Speed | Standard flight: 1280 FPS average, 1% low 240. Falling avalanche: 2669 FPS, 1% low 1196 | 1257 and 253, within run-to-run variation. Avalanche 2653 and 1096: the slowest 1% of frames is up to 0.1 ms slower while landed blocks are drawn |

All earlier tests give the same results as v0.0.6, apart from random variation. Mixed versions work together in multiplayer, either way round.

## v0.0.6

Part 2 of 3 of the fixes & optimisation update. The first two finish fixes from v0.0.5.

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-944 (rest) | The Resistance effect reduced starvation damage, and Resistance V stopped it completely | Resistance no longer applies to starvation | 1.9, which made starvation ignore Resistance |
| MC-29279 (rest) | A wither that was hurt destroyed command blocks around it | Its body spares command blocks, as its skulls do | 1.7. No separate bug report was found |
| MC-201 | Riding a minecart round a corner, your view stayed facing the old way | Your view turns with the cart again | Later versions |
| No report | Minecart sounds stuttered, or started very slow and low and took 20 seconds to reach full speed | The sound starts at full pitch and is never stopped on the tick it starts | Later versions |
| MC-17876 | Extra hearts from worn gear were lost each time a world loaded, for players and mobs | The health is given back once the gear counts again | Still open in Mojang's tracker |
| No report | Black patches of darkness under overhangs and trees, in lakes and in the distance | A chunk's sky light is finished once its neighbours exist, and the corrections are sent to players | 1.7, which added a similar step |
| Smooth single player | Since 1.3, mobs, items and projectiles in single player stuttered and were shown three to five ticks late | The game and its built-in server tick in step, as before 1.3. Each tick shows exactly one server tick, one tick behind | Never in vanilla |
| No report | Blocks you mined came back when the server lagged | The server counts real time as well as its ticks, and does not send back a block that is about to break | Not checked |
| No report | Rubber-banding in single player: pulled back when the server's world was behind | The player at this computer is trusted, as vanilla already did for moving too quickly | Not checked |
| No report | Mobs and items shown in slightly wrong places in single player; mobs jittered when you walked past or hit them | Exact positions in single player, and mobs there are no longer moved a second time on screen | Never in vanilla |
| No report | Knockback showed a tick late and snapped back | It shows on the next tick, where the server has it | Not checked |
| No report | Frames were timed to the millisecond, so motion was uneven at high frame rates | Timed to the microsecond | Not checked |

### MC-944: Resistance and starvation

- `EntityLivingBase.applyPotionDamageCalculations` skipped Resistance only for falling out of the world. It now skips starvation too.
- Nothing else changes: every other kind of damage is reduced exactly as before, and Protection still works with Resistance against them.
- Starving is now the same with or without the effect: down to 10 health on Easy, 1 on Normal, and death on Hard.

### MC-29279: the wither's body

- After it is hurt, the wither breaks the blocks around it a second later (`EntityWither.updateAITasks`), unless `mobGriefing` is off. It already spared bedrock and End portal blocks, and now spares command blocks.
- Its explosion when it is made already left command blocks alone, because they are as strong as bedrock.

### MC-201: the view in a minecart

- `Entity.updateRidden` worked out how far the cart turned, but since 1.3.1 it never applied the turn to the rider's view. It also measured the cart's own direction, which flips when a cart reverses.
- The turn now comes from the rail the cart is on (`EntityMinecart.getRailHeading`) and the way it is moving. A turn of more than 135 degrees in one tick is a cart rolling back, not a corner, so the view does not spin round.
- Only the player at this computer turns (`EntityPlayerSP.turnsWithMinecart`). Other players and mobs in carts are unchanged, and you can still look round with the mouse.
- Silver Edition keeps one record for all carts, so another rider nearby can confuse it. Ours keeps one for each rider.

### Minecart sounds

- `SoundUpdaterMinecart` raised the pitch from 0 by a tiny step each tick, so a moving cart sounded slowed down for its first 20 seconds. It now starts at full pitch, like Silver Edition and later versions.
- On the tick a sound was started, the sound system could still report it as not playing, so the same code stopped it again. Over and over, this made the sound stutter. It is now stopped only when the cart is quiet.

### MC-17876: extra hearts

- When a game is saved, the bonus from worn gear is taken off first (`EntityLivingBase.writeEntityToNBT`). On loading, the health was cut down to the maximum without it, and the gear only counted again a tick later.
- `EntityLivingBase` now remembers how much was cut on loading and gives it back on that first tick (`updateEquipment`). Health that was below the old maximum is not changed, and health can never go above the real maximum.
- Health Boost and held items were not affected, because they are saved differently.

### Black sky-light patches

- A chunk's sky light can only be worked out properly when the chunks around it exist. Chunks at the edge of the loaded area, and blocks that trees and lakes from a neighbour placed into them, were left too dark. The game only repaired a few of these later, and never told players' games about the repair.
- `WorldServer.finishSkyLight` finishes a chunk once every chunk within 2 is loaded and the chunks next to it are fully generated. It checks every column again (`Chunk.recheckAllSkyLightGaps`), then lights any block that is darker than a neighbour allows (`Chunk.relightDarkSpots`).
- This happens just before a chunk is sent to a player, and for up to 64 chunks a tick in the background. Sections that change are sent again to players who already have them (`PlayerInstance.resendSections`), and so are later repairs made while chunks tick.
- Finished chunks are saved with the `LightPopulated` tag, the same name later versions use, so this is done once per chunk. Older worlds are finished as you visit them. Older versions of the game ignore the tag.
- This is our own design. Finishing a chunk takes about 0.4 ms.

### Smooth single player

Since 1.3, single player has run a server on its own thread with its own clock. The game and the server drift apart, so one tick of the game showed the moves of zero, one or two server ticks. To hide that, mobs glided to each new position over three ticks, and so were shown three to five ticks late. This is our own version of Silver Edition's fix, and works the same way (`SinglePlayerTicks`).

- In a single player world that is not open to LAN, each game tick lets the server run one tick (`Minecraft.runTick`, `MinecraftServer.run`). The game reads what that tick sent just before it moves entities, and only whole server ticks (`MemoryConnection.processReadPackets`), so each tick shows exactly one server tick.
- The game never waits for the server, so it never runs in slow motion. The one exception: when a frame runs two ticks in a row (low frame rates), the second waits up to 10 ms for the server. The server waits for the game for at most a quarter of a second, then goes back to its own clock until the game ticks again.
- The server reads the player's packets before it ticks the world, not after (`MinecraftServer.updateTimeLightAndEntities`). A hit or a step shows one tick sooner.
- In step, every move and turn of every entity is sent every tick (`EntityTrackerEntry`). Paintings and item frames are left out, because they never move.
- Hosted worlds and servers keep vanilla timing. Starting the game with `-Dobsidian.vanillaTicks=true` turns this off, for comparisons.
- After a frame's ticks run, the frame is drawn as of that moment, not as of before the ticks (`Timer.catchUp`). This applies only in step.

### Exact positions, jittery mobs and knockback

- The server puts each entity's exact position into the packets that move or make it (`Packet30Entity`, `Packet34EntityTeleport`, `Packet24MobSpawn`, `Packet23VehicleSpawn`). These are never written to a network, so the network format is unchanged. A game in the same program receives the very same packet, and uses the exact position instead of one rounded to 1/32 of a block. Item frames and leash knots still go by their block.
- Mobs glide to the server's position in one tick instead of three.
- In step, mobs on screen are no longer moved again by the game's own physics (`EntityLivingBase.onLivingUpdate`). A player walking past or a hit used to push them on screen, and the next position from the server pulled them back. Their legs still swing, and they still know when they stand on something. Mobs you ride are left alone.
- Items, arrows, fireballs and the like still move by themselves on screen. In step, after their own update they are put where the server had them (`Entity.placeAtServerMove`), including on the tick they appear. They used to be a tick ahead on their own guess.
- Head turns from the server are made during the mob's update, so they stay smooth now that packets are read first.

### Mining and rubber-banding

- `ItemInWorldManager.blockRemoving` counted only server ticks. A server that fell behind (making new land, saving) counted fewer ticks than the player mined for, refused the block and sent it back. Real time now counts too, so nobody can mine faster than a player really can.
- If the block still needs a moment on the server, it is no longer sent back to the player (`NetServerHandler.handleBlockDig`). It popped back, its cracks were gone, and players mined it again.
- `NetServerHandler.handleFlying` pulled players back when its own move did not end where the player said ("moved wrongly"). The player at this computer is now trusted, as vanilla already did for moving too quickly. Other players on a LAN world are checked as before.
- The trust only applies where the land under the player has already been sent to them (`NetServerHandler.landSentAt`). After a teleport, a respawn or fast flying, the game may not have the ground yet, and the player falls on screen. There the server still puts them back on top, as vanilla does. Silver Edition trusts the host everywhere.

### Frame timing

`Timer.updateTimer` read the clock in whole milliseconds, so how far a frame was between two ticks jumped in steps of a fiftieth. It now reads it to the microsecond.

### Testing v0.0.6

Compared with v0.0.5, in a real game server without internet (`work/tests/run_sim8.sh` and `run_sim9.sh`) and in the real game (`run_cli2.sh` and `run_cli3.sh`).

| Bug | Before | After |
| --- | --- | --- |
| MC-944 | A player starving on Hard lost 8, 6, 4, 2 and 0 health from 10 hits, with Resistance I to V | 10 at every level. Every other kind of damage is reduced exactly as before |
| MC-29279 | 0 of 165 command blocks left around a hurt wither | 165 of 165. Stone and obsidian are still broken, and bedrock still is not. Of all blocks, only command blocks changed. Nothing changes with `mobGriefing` off |
| MC-201 | Riding a powered loop, the cart turned 1901 degrees and the view 0 | The view turned with the cart and stayed side-on to the track on every straight. On straight track, after reversing and with the mouse, nothing changes |
| Minecart sound | Pitch started at 0 and was 0.14 after 3 seconds. With a stand-in sound system that answers at once, the sound was started and stopped 259 times and silent the whole ride | Pitch 1.0 from the start. Started twice, stopped once, never silent, however late the sound system answers |
| MC-17876 | After saving and loading, a player with a +10 helmet went from 30/30 to 20/30, and so did a zombie. In the real game, 44/44 became 34/44 | Both keep 30/30, and 44/44 in the real game. A hurt player keeps the same health. Health Boost and held items stay as they were |
| Sky light | Within 64 blocks of spawn, 580 to 780 blocks were too dark on screen, compared with light worked out again from scratch | 0 to 25 blocks. On the server, 19 to 34 became 0 to 18. Server tick time is unchanged |
| Smooth single player | Each game tick saw 1 server tick in 196 of 200 and 2 in 4. A pig moved by the server was shown 3 ticks late and up to 0.51 blocks off, and moved evenly in 115 of 190 ticks | 1 server tick in every game tick. The pig was 1 tick late and exactly in place, and moved evenly in all 194 ticks. Frame rate and server tick time are unchanged |
| Positions | Items were up to 0.41 blocks off, arrows up to 16.8, a cow you walk into up to 0.18 | Items 0.05, arrows and the cow exactly in place |
| Knockback | A hit cow first moved on screen 4 ticks after the hit | 2 ticks after the hit, which is the next tick, exactly where the server had it |
| Slow server | With each server tick slowed to 70 ms, the game kept 19.5 ticks a second; a hit cow snapped back 0.05 | The game kept 19.6 ticks a second, so nothing runs in slow motion; no snapping back |
| Mining | With each server tick slowed to 150 ms, both mined dirt blocks came back and the player was stuck behind them | Nothing came back, and the player walked straight through |
| Rubber-banding | Walking where only the server still had a block: pulled back, stuck at 2.8 blocks | Not pulled back, walked on to 9.1 blocks |
| Teleporting | Teleported 4 times onto land the game had not received yet: put back on top 4/4 | The same (4/4). Trusting the host everywhere left the player a block deep in the ground 4/4 |
| Other | Pausing stops the world. Going to the Nether and back, opening to LAN (vanilla timing again), quitting and opening the world again all work | The same |

All earlier tests give the same results as v0.0.5, apart from random variation.

## v0.0.5

| Bug | What was wrong | Fix | Mojang fixed it in |
| --- | --- | --- | --- |
| MC-673 | Thunderstorms looked like ordinary rain | The server now tells players when thunder starts and stops | 13w39a (1.7) |
| MC-944 | Protection enchantments reduced starvation damage | Protection no longer applies to starvation | 13w36a (1.7) |
| MC-1105 | Desert villagers went indoors when it rained elsewhere | Villagers check whether rain or snow can fall in their biome | 13w39a (1.7) |
| MC-1865 | Spawn eggs, firework stars and dyed armour were white when held by mobs | Mobs now use the right picture and colour for each layer of an item | 1.7.2 |
| MC-2025 | Mobs slipped into walls and fences after a world was reloaded | The exact collision box is saved with each entity | 15w45a (1.9) and 17w47a (1.13) |
| MC-2638, MC-4592 | Mobs kept attacking players who switched to Creative, or who hit them in Creative | Every mob drops a Creative player as its target | 1.7 |
| MC-3575 | Double-clicking a server could press Cancel on the connecting screen | The second click is used up by the server list | 1.7 |
| MC-3871 | Water in a cauldron did not put out fire | It does, and uses one level of water | 1.7 |
| MC-3973 | Silk Touch on a lit redstone lamp gave a lit lamp | It gives the normal lamp | 1.7 |
| MC-4150 | Baby zombies dropped no loot or experience | They drop both | 1.7 |
| MC-4973 | Nether portals spawned zombie pigmen with `doMobSpawning` off | Portals follow the rule | 13w37a (1.7) |
| MC-5550 | `/time set night` set a time too early for sleeping | It sets 13000 instead of 12500 | 13w36a (1.7) |
| MC-9686 | Breaking and placing at the same moment could leave a block floating | The game aims again between the two actions | 1.7.2 |
| MC-10077 | Portals did not light with obsidian next to the frame on the other axis | Both directions are tried | 13w37a (1.7) |
| MC-10257 | Zombie pigmen made by lightning had no weapon | They get a gold sword | 13w36a (1.7) |
| MC-11027, MC-15688 | Axes were fast on stone slabs, and could break them in Adventure mode | The axe's list names the wooden slabs instead | 13w43a (1.7) |
| MC-11037 | Menus without a world drew thousands of frames a second | They share the title screen's limit | 1.7.2 |
| MC-12731 | Edit and Delete on a LAN world crashed the game | Both buttons stay off for LAN worlds | 13w36a (1.7) |
| MC-12769 | `/help 99` answered "Unknown command" | It says the number is too big or too small | 13w43a (1.7) |
| MC-12913 | `/weather` with a wrong name reset the weather timers | The name is checked first | by 1.7.9 |
| MC-13565 | New fireworks did not stack with ones that had been saved | New ones use the same internal names as saved ones | 13w41b (1.7) |
| MC-14165, MC-14518, MC-15548 | Leads, feeding and mounting from a few blocks away only appeared to work | The server measures reach the way the player's own game does | 1.7.2 |
| MC-14865 | Carpets were fireproof | They burn | 13w41b (1.7) |
| MC-16435 | Boats broke on lily pads | Only the lily pad breaks | 13w41a (1.7) |
| MC-22927 | Animals panicked forever after a hit | They forget who hit them after 5 seconds | 13w36a (1.7) |
| MC-28289 | An attack right after switching items used the old item's damage | Held items are applied just before the attack | Still open |
| MC-28400 | Breeding gave experience with `doMobLoot` off | Breeding follows the rule | 13w37a (1.7) |
| MC-28405 | Saddling a pig was silent | It plays the saddle sound | 13w39a (1.7) |
| MC-28625 | Swapping horse armour was silent | Every change of armour plays the armour sound | 13w38a (1.7) |
| MC-28768 | Foals mostly took one parent's markings, and never new ones | Both parents count equally, with a small chance of new markings | 13w37a (1.7) |
| MC-29088 | Shearing a mooshroom was silent | It plays the shear sound | 13w37a (1.7) |
| MC-29279 | Blue wither skulls destroyed command blocks | Command blocks resist them, like bedrock | 13w36a (1.7) |
| MC-29321 | Music discs switched to the Music volume when a volume setting changed | They always follow the Sound volume | 13w36a (1.7) |
| MC-29424 | After a portal, other players saw you in the wrong place | You are moved into the portal before others are told where you are | 13w43a (1.7) |
| MC-30070 | Explosions destroyed flowing lava | Flowing lava is as strong as still lava | 1.8 |
| MC-31031 | Spawn eggs worked on water but not on lava | They work on both | 13w43a (1.7) |

### MC-673: dark thunderstorms

- `WorldServer.updateWeather` compares the thunder setting with what players were last told, so it also catches changes made by `/weather` and by sleeping.
- `ServerConfigurationManager.updateTimeAndWeatherForPlayer` tells players who join or change dimension during a storm.
- It uses `Packet70GameEvent` types 101 and 102, the same numbers as Silver Edition. The original game ignores them.
- Both the server and the player need the fix. Original 1.6.4 players can still join, and Obsidian Edition can still join original servers, but the sky stays as it was.

### MC-944: starvation

Only starvation and only Protection are affected. Resistance is covered in v0.0.6.

### MC-1105: villagers and rain

Villagers in dry biomes still go indoors at night and during thunderstorms, because the game treats a thunderstorm as dark enough for monsters everywhere, deserts included.

### MC-1865: items held by mobs

- `RenderBiped` sets the colour for each layer, as Silver Edition does. That is not enough on its own: `EntityLivingBase.getItemIcon` also returned the base picture for every layer, which made creeper eggs solid black.
- `RenderWitch` has its own copy of the drawing code and needed the same change. Without it, the corrected pictures would have made witches' potions white.
- Two other items gain their colour from the same change: potions and lily pads held by mobs.

### MC-2025: mobs in walls

- Rebuilding the box from the saved position is off by a tiny rounding error. That can place a mob just inside a block, which then no longer stops it.
- `Entity` saves the box as `ObsidianBox`. It is used only if it matches the saved position and size to within 0.001 blocks, so old worlds and edited saves still load normally.
- Older versions ignore the extra data. A world saved with the fix was opened in v0.0.4 with nothing missing or moved below the floor.
- The bug report lists another cause that is not covered here: baby animals growing up next to a wall.

### MC-2638 and MC-4592: Creative players

- `EntityLiving.isCreativePlayer` is the one shared check. It uses `disableDamage`, as the original game does when mobs look for a target.
- `EntityLiving.updateAITasks` (zombies, skeletons, wolves and so on) and `EntityCreature.updateEntityActionState` (spiders, endermen, blazes, pigmen) clear the target before the mob acts.
- Silver Edition makes the first check in `EntityAITarget`. That misses zombies called by other zombies, so ours is made for every mob, every tick.
- Some mobs remember a target separately and needed their own check: skeletons and witches (`EntityAIArrowAttack`), creepers already about to explode (`EntityAICreeperSwell`), ghasts, the wither's side heads and the Ender Dragon.
- Projectiles already in the air still land. Mobs go back to attacking when the player returns to Survival.

### MC-3575: double-clicking a server

The server list notices clicks while it is being drawn, before the same click is passed to the open screen. `GuiMultiplayer.connectToServer` now throws away waiting mouse events first. Silver Edition ignores Cancel for 0.3 seconds instead, which can run out on a slow computer.

### MC-3871: cauldrons

- The water height is worked out as in 1.7: the entity has to reach the water.
- `BlockCauldron` also updates comparators, and clears the burning state at once so that one entity never uses two levels.
- Entities that are immune to fire are ignored. A blaze counts as burning while it attacks and would otherwise empty the cauldron.
- Dropped items are not put out. The original game pushes them out of cauldrons, so they never stay in the water.

### MC-3973: lit lamps

Lit lamps already in a world or an inventory are not changed.

### MC-4150: baby zombies

- This includes baby zombie villagers and baby zombie pigmen. Other baby animals still drop nothing.
- Baby zombies give 12 experience instead of 5, the same 2.5 times bonus as 1.7.

### MC-4973: pigmen from portals

Only natural spawning is affected. Spawn eggs still work with the rule off, and the spawn rate with the rule on is the same.

### MC-5550: night

In clear weather, beds work from about 12540. `/time set 12500` still sets exactly 12500.

### MC-9686: floating blocks

- `Minecraft.clickMouse` aims again before placing if the targeted block is gone. Silver Edition does this too, after every attack.
- Holding both buttons could cause the same problem in the opposite order: a block was placed, then the block supporting it was broken in the same tick. `Minecraft.runTick` now also aims again after placing.
- If there is another block behind the broken one, the new block is placed against that. If there is nothing in reach, nothing is placed. A player on the bug tracker reported that 1.7 ignores the second click instead.
- The fix is in the player's own game, so it needs nothing from the server.

### MC-10077: portals

- `BlockPortal.tryToCreatePortal` tries a frame along the X axis, then one along the Z axis, like Silver Edition. Each try starts from the place that was lit.
- If two complete frames cross and the fire is inside both, the X axis frame lights.
- Incomplete or blocked frames still do not light, and frames keep their original size.

### MC-10257: pigmen from lightning

The sword can drop when the pigman is killed, at the same rate as for other zombie pigmen. Zombie pigmen already in a world are not changed.

### MC-11027 and MC-15688: axes and slabs

Axes were already fast on wooden slabs, because the game checks the material too. Stone slabs now take an axe as long as a bare hand, and still need a pickaxe to drop.

### MC-11037: menu frame limit

- `Minecraft.getLimitFramerate` applies the title screen's limit (35 frames a second) whenever no world is loaded, like Silver Edition. Menus inside a world still follow the player's setting.
- Lists only look at the mouse button when they are drawn, so at 35 frames a second they missed very short clicks, such as touchpad taps. `Minecraft.waitForMenuFrame` watches the button while it waits, and draws at once when it changes.
- Screens with a list also throw away button clicks that arrive between two ticks. `Minecraft.runGameLoop` now handles a click as soon as it arrives. In v0.0.4, 59 of 100 clicks of 20 ms on Join Server and Cancel registered; now all do.

### MC-12731: LAN worlds

Clicking a LAN world already turned Edit and Delete off, but `GuiMultiplayer.initGuiControls` turned them back on when the window was resized or the player returned from a failed connection. Silver Edition ignores the buttons instead.

### MC-12769: help pages

The limits are the real ones for that player: someone without operator rights has fewer pages. A number too long for the game to read, such as 99999999999, is reported as not valid. Words still give "Unknown command".

### MC-13565: fireworks

- The game compares hidden names inside the item's data, and saving changes two of them. Silver Edition corrects the outer name in `ItemStack.setTagCompound`. `RecipeFireworks` corrects that one and the name of each star inside a rocket; without the second, rockets with stars would still not stack after a reload.
- This covers firework stars as well as rockets. Different fireworks still do not stack.

### MC-14165, MC-14518 and MC-15548: reach

- The player's game measures from the eyes to the nearest edge of the animal. The server measured from feet to feet, so it could refuse a click that had already shown a lead, hearts or a turn towards the horse.
- `NetServerHandler.isWithinReach` uses the player's way of measuring: up to 7 blocks in Creative and 4 in Survival, as in Silver Edition. That is one block more than the player's game can aim, to allow for movement. Anything the old check accepted still works.
- Attacks use the same check, so far hits in Creative count too.
- The server no longer needs a clear view for this, because a click past the edge of a block was refused as well. The player's own game still does not aim through blocks, but a cheating one could now reach a little further through a wall: in Survival, 4.4 blocks to the middle of a cow instead of 3.
- The fix is on the server. On an original server, the old behaviour stays.

### MC-14865: carpets

Carpets use the same values as 1.7 and Silver Edition: they catch fire easily and last a little longer than wool. Nothing burns with `doFireTick` off.

### MC-16435: boats and lily pads

- Lily pads already let boats through. The boat was stopped by the item a broken lily pad drops, because boats bump into every entity, and breaking needs only one bump at speed.
- `EntityBoat.getCollisionBox` ignores dropped lily pads. Silver Edition skips the breaking when a lily pad is next to the boat, which would also save a boat that hits a wall there.
- Boats still break on solid blocks, and still bump into other items, animals and boats.

### MC-22927: panic

- `EntityLivingBase` forgets an attacker after 100 ticks, like 1.7 and Silver Edition. An animal finishes the run it is on, so it usually calms down after 5 to 8 seconds. Horses can take up to about 12.
- Animals still panic while they burn. Wolves and iron golems keep fighting, because they remember their target separately.
- A pet that was told to sit stays up while its owner is under attack. That now ends after 5 seconds as well.

### MC-28289: switching and attacking

- Equipment was applied once a tick, so a switch and an attack in the same tick used the old damage. `EntityPlayer.attackTargetEntityWithCurrentItem` now calls `EntityLivingBase.updateEquipment` first, as Silver Edition does.
- Mojang's tracker lists this bug as open again, so it is not certain that 1.7 fixed it.

### MC-28400: breeding

This covers every animal that can be bred. The babies are still born with the rule off.

### MC-28405, MC-28625 and MC-29088: sounds

- The server plays each sound once, so everyone nearby hears it.
- Taking horse armour off plays the armour sound too, as in Silver Edition. Swapping armour for the same kind stays silent.

### MC-28768: foals

Each parent's markings have 2 chances in 5, and the last one picks any of the five markings. Colours already worked and are unchanged. Foals already in a world keep their markings.

### MC-29279: command blocks

Only the skulls are covered. The wither's body is covered in v0.0.6.

### MC-29321: music discs

Discs play at half the Sound volume, as they always did when they started. Turning Music down to 0 no longer stops a disc. Turning Sound down to 0 silences it, and it carries on when Sound is turned up again.

### MC-29424: portals

- `ServerConfigurationManager.transferEntityToWorld` let the player join the new world first and moved them into the portal afterwards. Other players were only told about the first place.
- The order is now the other way round, as the bug report suggests and as Silver Edition does. Portals that still have to be made, the End, and items and animals use the same code and still work.
- The fix is on the server, so players with the original game see it too.

### MC-30070: flowing lava

Flowing lava also protects the blocks behind it from explosions now, as water and still lava do. Blue wither skulls still destroy all lava.

### MC-31031: spawn eggs

The animal or monster appears in the lava, so most of them burn.

## Testing

Each fix was checked in the old and the new build:

| Bug | Before | After |
| --- | --- | --- |
| MC-673 | Sunlight 0.75 in a thunderstorm, the same as rain | 0.58, for every player with the fix |
| MC-944 | 0.40 damage on average from 1.00 starvation, in full Protection IV | 1.00 |
| MC-1105 | Desert villagers go indoors in rain | They stay out. Plains and snowy biomes are unchanged |
| MC-1865 | White or grey items | Correct colours. Other items look identical |
| MC-2025 | 61 of 3,200 got into a wall after a reload; 8 of 512 escaped from crowded pens | 0 and 0 |
| MC-2638, MC-4592 | Of 17 kinds of mob that chose a target, all kept it after the switch to Creative, most until the end of the test | None did. Hostile mobs attack again in Survival |
| MC-3575 | Cancel was pressed by 41 of 60 double-clicks | 0 of 60. Pressing Cancel on purpose still works |
| MC-3871 | Nothing was put out | Zombies, cows, chickens, arrows and players were, for one level each |
| MC-3973 | Lit lamp | Normal lamp. Six other blocks are unchanged |
| MC-4150 | No items, no experience | About 1 item, as for adults, and 12 experience. Picked-up gear is always returned |
| MC-4973 | 10, 16 and 25 pigmen in 20,000 portal updates on Easy, Normal and Hard, with the rule on or off | The same with the rule on, none with it off |
| MC-5550 | A 2 second wait before sleeping, or no sleep at all with `doDaylightCycle` off | Sleep at once in both cases |
| MC-9686 | In Creative, a block floated in 9 of 24 tries with both buttons held. In Survival, in 2 of 16 | 0 of 24 and 0 of 16. Ordinary breaking and placing are unchanged |
| MC-10077 | An obsidian wall behind the frame stopped it lighting | It lights from either lower block, in both directions. In 7,500 random frames, every portal that lit before still lights the same way |
| MC-10257 | None had a sword | All do. They stay peaceful until attacked |
| MC-11027, MC-15688 | An Efficiency V diamond axe broke a stone slab in 6 ticks, and any axe broke it in Adventure mode | 200 ticks, the same as by hand, and not in Adventure mode. Of 3,423 combinations of tool and block, only axes on stone slabs changed |
| MC-11037 | 5,000 to 9,000 frames a second on Max FPS, 120 on Balanced | About 35 in all nine menus tested. Clicks down to 10 ms, the mouse wheel, dragging and typing work as before |
| MC-12731 | The game crashed | Edit and Delete are off for LAN worlds, and still work for saved servers |
| MC-12769 | "Unknown command" | "The number you have entered (99) is too big, it must be at most 6" |
| MC-12913 | Both timers changed | Neither changes. Correct names work as before |
| MC-13565 | New and saved ones did not stack | They do: by hand, with shift-click, when picked up and on the ground |
| MC-14165, MC-14518, MC-15548 | In Creative, 87 to 93 of 100 clicks that the player's game accepted also worked on the server | All of them, in 36,000 random clicks with leads, food, horses and attacks, in Creative and Survival |
| MC-14865 | 0 of 384 carpets burned | 364 of 384. Wool and stone are unchanged |
| MC-16435 | 25 of 25 boats broke on a lily pad field, after about 11 blocks | 0 of 25, with 67 lily pads broken on the way. All boats still break on a stone wall |
| MC-22927 | Every animal still panicked after 45 seconds | None for longer than 12 seconds, most for about 6. A second hit makes them panic again |
| MC-28289 | Wrong damage in 26 of 30 switches between six items | 0 of 30, also with Strength and Sharpness, and after 2,000 random switches and hits |
| MC-28400 | One orb for each baby, with the rule on or off | The same with the rule on, none with it off. All eight kinds of animal still have babies |
| MC-28405, MC-28625, MC-29088 | Silent | One sound each. Baby pigs, pigs that already have a saddle, baby mooshrooms and reloaded horses stay silent |
| MC-28768 | 80% one parent, 20% the other, 0% new, in 20,000 foals | 40%, 40% and 20% random |
| MC-29279 | Destroyed | Not destroyed. Of all blocks, command blocks are the only change for blue skulls |
| MC-29321 | The disc jumped from 0.4 to 0.5 when Music changed, and stopped at Music 0 | It stays at 0.4, and follows only the Sound slider. Background music is unchanged |
| MC-29424 | Others saw the player about 50 blocks away, in both directions | Exactly where they are, with real game clients too |
| MC-30070 | TNT destroyed 799 of 1,522 flowing lava blocks | 0. Of all blocks, flowing lava is the only change for TNT and creepers |
| MC-31031 | 0 of 24 kinds of egg worked on lava | All 24, with their names, using one egg each in Survival |
