# Changelog

All notable project changes, newest first. Do not include usernames, home folder paths or other personal details.

## v0.0.18: Play with Friends (2026-12-31)

| 25-second test flight, Far, average of 3 runs | FPS | 1% low |
| --- | --- | --- |
| Original 1.6.4 | 1346 | 253 |
| v0.0.17 | 5831 | 1912 |
| v0.0.18 | 5728 | 1913 |

The averages of the two versions are 1.8% apart, while runs of the same version differ by up to 5%. An earlier series gave 5844 and 6006 FPS, 2.7% apart.

### Online worlds

- **Play with friends over the internet, without setting up a router.** Game menu, Play with Friends, Open World. The game gets an address from [e4mc](https://github.com/vgskye/e4mc-minecraft-architectury) and copies it; a friend pastes it in Multiplayer, Direct Connect. It is built in; the player script fetches the library it needs (Netty). The way it works follows e4mc and [Minecraft Silver Edition](https://github.com/phoenixinflames/Minecraft-Silver-Edition).
- Both players need Obsidian Edition and their own Minecraft account. **Open To: Local Network** is the original Open to LAN.
- **Safe and private by design.** Neither player learns the other's internet address, no port is opened, everything is encrypted between the two games, and guests must prove their account. See [Privacy](privacy.md#online-worlds).
- **Ask Before Joining** (on by default): the host accepts or declines each new player, in the Online World screen or with `/e4mc accept` and `/e4mc decline`. Also `/e4mc copy`, `status`, `retry` and `stop`. Only the host can use them.
- The Online World screen replaces Play with Friends in the game menu while the world is online. It copies or shows the address, lists who is waiting, and closes the world to others without leaving it.
- If the connection to e4mc is lost, the game tries again by itself and gets a new address.
- Logging in to any online server now sends the session token to Mojang encrypted. The original sent it over an unencrypted connection.
- In a test through e4mc's real service the guest was in the world after about 1 second and had all land within 3. The delay is the distance to the relay and back.

## v0.0.17: Far Horizons (2026-12-31)

| 25-second test flight, Far, average of 3 runs | FPS | 1% low |
| --- | --- | --- |
| Original 1.6.4 | 1314 | 238 |
| v0.0.16 | 5976 | 2039 |
| v0.0.17 | 5918 | 2056 |

The two versions are equal within what differs from run to run.

### Very Far render distance

- **Render Distance: Very Far** (Video Settings, one step beyond Far) shows land up to 32 chunks (512 blocks) away; Far shows about 10. The idea is from [Minecraft Silver Edition](https://github.com/phoenixinflames/Minecraft-Silver-Edition). It works in every world type, old and new. With less than 2 GB of memory for the game it is 24 chunks, with less than 1 GB 16.
- It needs the Celeritas renderer (Optimization, Renderer). With the original renderer, and in the Nether and the End, whose fog hides everything beyond 96 blocks anyway, it is the same as Far.
- Only what you see changes. Mobs, machines, growing plants and the number of animals and monsters work as with Far.
- In a world opened to others, each player has their own distance. Guests get Very Far if they and the host have both chosen it.
- Land loads nearest first, in a circle, as its corners would never be drawn. While you move, land at the edge comes little by little and with its light already right.
- When only the light of a chunk is corrected, its height map is no longer worked out again. This helps every render distance.

| Average of 4 runs, 1280x720 | v0.0.16, Far | Now, Far | Very Far |
| --- | --- | --- | --- |
| Standing, FPS / 1% low | 5879 / 1884 | 5907 / 1947 | 2017 / 884 |
| Flying over new land, FPS / 1% low | 5411 / 1391 | 5417 / 1442 | 1778 / 468 |
| Memory held | 104 MB | 107 MB | 364 MB |

### Java settings

- **No more freezes of about 60 ms on long flights with Very Far.** They came from Java's full clean-ups of memory, one about every 40 seconds. `scripts/install_prism.sh` now gives the game its 4 GB from the start and a small, fixed part for short-lived data. In 4-minute flights the worst frame went from 64 to 66 ms to 15 to 19 ms, with the same average FPS. With Far nothing changes. A full clean-up can still come after a much longer flight.
- This is for development builds. The player script still starts the game with 1 GB and lets it grow to 4 GB.
- The game comes to use its whole 4 GB, so this is only set on computers with at least 12 GB, and never over settings changed by hand.
- Tried and not used, as they were slower or no better: the G1 and CMS collectors, and only a larger start.

### Faster land

Ideas from [C2ME](https://github.com/RelativityMC/C2ME-fabric) and [Generator Accelerator](https://github.com/DenisMasterHerobrine/GeneratorAccelerator), two mods for much later versions, written anew for this one. Every world type still makes the same land from the same seed, and there is nothing to set.

- **Land is prepared on up to two other processor threads**, whether it is new or read from the disk. The world's own thread adds what needs its neighbours, in the same order as before.
- **Less work for each chunk:** ore veins go straight into the land, each cave tunnel is followed once (Default worlds), and a chunk no longer looks through every village and mineshaft ever found in the world.
- **Very Far fills up in half the time while you stand still.** The land at its edge used to wait 5 seconds for neighbours that weren't coming. While you move it still comes little by little, as that is smoother.
- **Saving keeps up.** Thousands of chunks could wait in memory to be written.
- **Sand and gravel:** in new land nobody has seen yet they fall at once instead of one by one, and blocks that have just landed are only drawn where you can see them.

| Very Far, after a jump to new land | Before | Now |
| --- | --- | --- |
| Default, all land in sight | 17.1 s | 8.9 s |
| Beta 1.7.3 | 22.9 s | 9.5 s |
| Alpha 1.1.2 | 20.9 s | 9.3 s |
| Default, 4 processor threads and 2 GB | 17.0 s | 9.5 s |
| Flying, FPS / 1% low | 1820 / 522 | 1868 / 522 |
| Flying, the world's work for each tick | 7.2 ms | 4.7 ms |

With Far, the frame rate is the same as before. While all that land arrives in half the time, the slowest frames can be slower: on 4 processor threads the 1% low was 138 FPS instead of 243.

### Gameplay

- **Baby zombies burn in daylight**, by the same rules as other zombies: only under the open sky, not in water, and not while something on their head protects them. A helmet wears out in the sun as theirs does. Zombie pigmen still don't burn.

### Fixes

- **Some new Superflat worlds crashed the game while they were created** (4 of 40 in our test, with structures and a bonus chest; only in v0.0.16). The game looked for the spawn point before the world could note changes of its light.

## v0.0.16: Those who Snow (2026-12-29)

Worlds with the land of Alpha 1.1.2, snow that piles up, falls and feels soft, and fewer stutters with less memory. In the same 25-second flight (average of three runs each, taking turns on the same day), the original 1.6.4 ran at 1285 FPS with a 1% low of 251, v0.0.15 at 5679 with 1681, and this version at 5757 with 1836. An earlier series the same day gave the original 1279 with 236, v0.0.15 5434 with 1606 and this version 5664 with 1665. It was repeated because v0.0.15's runs differed by 13%.

### Added
- **Alpha 1.1.2 worlds**: a new World Type when creating a world, also with Large Biomes. Hills, cliffs, beaches, caves, ores and trees are those of Alpha 1.1.2 for the same seed, with its rare monoliths. About 85% of the land is Alpha's one biome, with pieces of 1.6.4's biomes and mushroom islands. Villages, temples, strongholds, mineshafts, ravines and animals are 1.6.4's. Based on Moderner Beta and Silver Edition (see [licences/MODERNER-BETA.md](licences/MODERNER-BETA.md) and [licences/SILVER.md](licences/SILVER.md)).
- **More monoliths**, after Silver Edition's Modern Alpha: huge, flat at the height limit, and hollow below with air and deep water. Two of three squares of 1400 blocks have one (`BetaMonoliths`).
- **Winter**: a box to tick for Alpha 1.1.2 worlds, for its snow-covered worlds. The pieces of 1.6.4's biomes are cold ones there.
- **`/locate monolith`** in Alpha 1.1.2 worlds. Click the place in the answer to get the `/tp` to its top.
- **Cloud Height** (Video Settings, Environment, under Clouds): 64 to 320 blocks, 128 as in the original at first. After Silver Edition (see [licences/SILVER.md](licences/SILVER.md)).
- **Better snow**, after Snow! Real Magic! ([licences/SNOW-REAL-MAGIC.md](licences/SNOW-REAL-MAGIC.md)) and Snow Under Trees ([licences/SNOW-UNDER-TREES.md](licences/SNOW-UNDER-TREES.md)). Each has its own setting in Video Settings, Environment:
  - **Snow-Covered Blocks**: snow lies around grass, flowers, fences, walls and gates and on slabs and stairs. The block stays what it is, and worlds still open in earlier versions (which drop this snow).
  - **Snow Under Trees**: Off, on the ground, or on lower leaves too.
  - **Falling Snow**: snow without ground falls, piles up where it lands, and freezes still water.
  - **Snow Piling** and **Snow Depth**: storms add layers, evenly, up to 6. **Snow Melting**: extra layers melt slowly afterwards.
  - **Soft Snow**: feet sink in, deep snow slows you down, softens falls, and can be climbed out of without jumping.
  - **Handy Snow**: fences, plants and stairs go into snow. A shovel, or an empty hand while sneaking, takes one layer as a snowball.
  - **Leaf Snowflakes**: a few snowflakes drift down from snowy leaves.
  - The edges of the snow are made from the resource pack's own pictures (`SnowSprites`). In worlds opened to others, the host's settings count. Players with v0.0.15 can still join and just don't see this snow.
- **Files from other versions** (`VersionAssets`): new features can use Mojang's textures and sounds from older and newer versions without this project containing them. Nothing uses it yet, so nothing is downloaded. See [version-assets.md](version-assets.md), [privacy.md](privacy.md#files-from-other-versions) and [licences/TX-LOADER.md](licences/TX-LOADER.md).
- Alpha has its own entry in `CaveStyle`, and whether a world has ravines is decided there too.

### Faster and smaller
Several ideas come from FoamFix ([licences/FOAMFIX.md](licences/FOAMFIX.md)). Nothing looks different and worlds come out the same, so there are no new settings. Measured against the build before, taking turns, at Render Distance Far (five runs each): standing among 240 animals and villagers the 1% low rose from 812 to 1153 FPS and the 0.1% low from 580 to 854, and flying over new land from 1195 to 1488 and from 673 to 851. In the usual 25-second flight (four runs each) the 1% low rose from 2030 to 2230, and the 0.1% low stayed within the usual variation (866 and 825). The average stayed the same within the usual variation (-2 to +3%), because the graphics card sets it. The server's ticks take 8 to 11% less time.

- **Moving textures stay on the graphics card** (`AnimationFrames`). Water, lava, fire and portals are copied there instead of being sent again in every tick. That takes 52 instead of 178 microseconds with mipmaps on High, and was the largest regular hitch. Still only what is in view is moved, as before. Needs `ARB_copy_image`; other graphics cards work as before.
- **New land takes 10 to 15% less time to make**: 15% in Default, 10% in Beta 1.7.3 and 13% in Alpha 1.1.2 worlds. Its light looks up chunks less often (`LandLight`, `LightEngine`), ores and caves do less arithmetic (`WorldGenMinable`), and random numbers are made without locks (`FastRandom`, the same numbers).
- **A world takes 30% less memory**: 98 instead of 139 MB at Far, and the title screen 31 instead of 39 MB. Light that is the same in a whole section is held once for all of them (`NibbleArray`), the original renderer's pieces are no longer made while Celeritas draws, and buffers start small and grow when needed (`Tessellator`, `TextureUtil`): 3 instead of 26 MB.
- **Hoppers** that are empty or full stop searching (`TileEntityHopper`), which takes them half to a third of the time when full. Entity data is read without a lock (`DataWatcher`), and many entities are removed at once 20 times as fast (`World.updateEntities`).
- **Plants, water and lava at the edge of the loaded land** no longer load the land behind it (`WorldServer.isLandAround`). Flowing water there waits until its surroundings have been loaded.

### Fixed
- **Sounds that had ended started again after the pause menu.** Now only those go on that the menu stopped (`SoundManager`).
- **Links open through the desktop's own program on Linux** (`xdg-open`), instead of loading Java's window system into the game (`OpenLink`).
- **Trees without snow along the borders of chunks in new land** (MC-119599), in every kind of world. After an idea of Simple Snowy Fix ([licences/SIMPLE-SNOWY-FIX.md](licences/SIMPLE-SNOWY-FIX.md)).
- **Slightly dark or bright spots along the borders of chunks**, in every kind of world. The light of land that had not arrived yet was never looked at again in the player's game (`LightEngine.checkSides`), and the server kept some corrections in new land to itself (`WorldServer.finishSkyLight`, `ChunkProviderServer.populate`).
- **Dark sky light in open air below roofs in new land**: a layer of nothing but air began without light when something was put into it while land was made (`LightEngine.checkUnlitSky`).
- **Light under high roofs was missing in the player's game** where a layer held nothing but air (`Packet51MapChunk.isLitUnderRoof`).

## v0.0.15: Beta Worlds Update (2026-12-28)

Worlds with the land of Beta 1.7.3, large biomes and a choice of structures for every world, old greens for grass and leaves, and smooth scrolling. In the same 25-second flight (average of three runs each, taking turns on the same day), the original 1.6.4 ran at 1289 FPS with a 1% low of 246, v0.0.14 at 5535 with 1636, and this version at 5538 with 1691. An earlier series the same day gave v0.0.14 5594 with 1709 and this version 5361 with 1671, which is within the usual variation.

### Added
- **Beta 1.7.3 worlds**: a new World Type when creating a world. Hills, cliffs, beaches, caves, ores and trees are those of Beta 1.7.3 for the same seed, and so are the Far Lands. Beta's own biomes are back: Rainforest, Seasonal Forest, Shrubland, Savanna and Ice Desert, while 1.6.4's Ice Plains stand in for its Tundra. About 15% of the land is pieces of 1.6.4's biomes, such as jungles, extreme hills and swamps, with mushroom islands in the sea. Villages, temples, strongholds, mineshafts, ravines and animals are 1.6.4's. Based on Moderner Beta and Silver Edition (see [licences/MODERNER-BETA.md](licences/MODERNER-BETA.md) and [licences/SILVER.md](licences/SILVER.md)). Other world types come out the same as before.
- **Large Biomes for every kind of land**: a box to tick beside the World Type when creating a world, for Default and Beta 1.7.3 (Superflat has no biomes to widen). In a large Beta world each biome is four times as wide, and so are the pieces of 1.6.4's biomes, while hills, caves, the sea and mushroom islands keep their size. Large Biomes is therefore no longer a World Type of its own; worlds made with it stay as they are.
- **Generate Structures has three choices**: "Off" makes none at all, "Beta" only dungeons, and "Full" everything. With Off and Beta there are no Nether fortresses and desert wells either. In 1.6.4 "Off" still made dungeons, fortresses and wells, and worlds made with it before go on that way (`StructureSet`).
- Notes about both when the mouse rests on them, as in Video Settings (`HoverNote`).
- Which caves a world gets is now chosen in one place (`CaveStyle`), so that other kinds can be added.
- **Beta Grass Colours** (Video Settings, Environment): the rich greens of old versions for grass, leaves and vines. "Beta" (at first) still differs a little in each biome, "Alpha" is one bright green everywhere, and "Off" is as in 1.6.4. Grass (the sides of the block too), leaves and vines in your hand take the colour of the biome you are in. Based on Silver Edition (see [licences/SILVER.md](licences/SILVER.md)); each biome's colours are worked out once (`BetaColours`).
- **Smooth scrolling** in lists, settings, the chat, the command suggestions, the Creative inventory and the hotbar, after the Smooth Scrolling mod (see [licences/SMOOTH-SCROLLING.md](licences/SMOOTH-SCROLLING.md)). Each has its own time in Video Settings, Visuals, Smooth Scrolling, where "Off" jumps as in the original. Hotbar Wrap decides whether the frame leaves at one end and comes in at the other. Equally fast at any frame rate (`ScrollGlide`).
- **Beta Darkness** (Video Settings, Lighting, off at first): complete darkness as in Alpha and Beta, up to Beta 1.7.3. Every block keeps 5% of its own colour, and 10% in the Nether, instead of going fully black. It adds to Darkest Colour, Cave Light, Eye Adaptation, the mist and the noise, and needs Realistic Darkness (`Darkness.least`).

### Changed
- **Clouds** moved from Visuals to the new page Environment, which is on the first page of Video Settings.
- The Optimisation page is now spelled **Optimization**. Searching finds it either way.

### Fixed
- **Eyes of Ender flew to strongholds that don't exist** (MC-131236) in worlds without structures. Now they stay in your hand there (`ChunkProviderGenerate.findClosestStructure`).

## v0.0.14: Commands and Night Sky Update (2026-12-28)

New commands with suggestions while you type, moderation for worlds you open to others, teleports without flicker, and a sky that keeps its shape. In the same 25-second flight (average of three runs each on the same day), v0.0.13 ran at 5881 FPS with a 1% low of 1939, and this version at 5778 FPS with a 1% low of 1890, which is within the usual variation.

### Added
- **New commands**: `/summon`, `/locate`, `/locatebiome`, `/item replace`, `/damage`, `/ride`, `/experience`, `/setblock`, `/fill`, `/clone` and `/setworldspawn`. `/kill` and `/tp` work on everything, and `/time` can be asked. See [commands.md](commands.md).
- **`@e` and `@s`** in commands, with `type`, `name` and distances.
- **`strict`** for `/setblock`, `/fill` and `/clone`: places blocks without telling the blocks around them, so that sand and pressure plates float until somebody steps on them.
- **Suggestions while you type a command**, or how it is written. Can be turned off in the chat settings (Suggest Commands).
- **Moderation in worlds you open to others**: `/kick`, `/ban`, `/pardon`, `/ban-ip`, `/pardon-ip`, `/banlist`, `/op`, `/deop` and `/list` (`Moderation`).
- Several of these are based on Silver Edition (see [licences/SILVER.md](licences/SILVER.md)).

### Fixed
- **A piece of land could keep its old light or blocks until you moved**, when it changed again while it was being drawn (Celeritas renderer, `RenderSectionManager`). In v0.0.13 it happened in 4 of 28 test runs made for it, now in none.
- **After a long teleport the land flickered for about a second.** The picture raced from the old place to the new one, again in every tick, because the game took the player out of the world together with the land they left. The player also stood still for that time. Since v0.0.9; now the new place is there at once and fills in from near to far (`WorldClient.unloadEntities`, `NetClientHandler.handleFlying`).
- **The Celeritas renderer kept most of the land that was gone** after a teleport, and showed it for a moment when you came back. After five teleports it held 23,392 pieces, and now the 7,056 that are there (`CeleritasChunkTracker`).
- **The moon, sun, stars and Milky Way were stretched away from the middle of the view.** A flat screen does that, so with a field of view of 90 the moon covered over four times as much of the screen near the side, more in the corners, and leaned over. Now the moon and the sun are equally large and square wherever they are in the view. The stars and the Milky Way are as they were in and around the middle, and their stretching levels off towards the edges. Everything stays in its place (`SkyShape`). This also goes for the original sun, moon and stars, whose stretching is one part of MC-127400; the land is still stretched as in the original. Graphics cards without shaders draw the sky as before.
- **Completing a command showed lists to players who may not use it**, such as banned addresses (`CommandHandler`).
- **IPv6 addresses were cut off wrongly** when checked against the ban list (`Moderation.addressOf`).
- A wrong number in `/tp` and other commands showed the name of a message instead of the message.

## v0.0.13: Light Engine Update (2026-12-27)

A new light engine after Phosphor and ArchaicFix, worlds that leave the memory when you leave them, and safer saving. In the same 25-second flight (average of three runs each on the same day), v0.0.12 ran at 5977 FPS with a 1% low of 1973, and this version at 5824 FPS with a 1% low of 2032.

### Added
- **A new light engine**, based on Phosphor as brought to 1.7.10 by ArchaicFix (see [licences/ARCHAICFIX.md](licences/ARCHAICFIX.md)). Light is worked out for all changes together instead of block by block (`LightEngine`). A roof of 48x48 blocks high in the air took about 1.5 seconds and now takes 0.03, and 15,000 changed blocks took 156 ms and now take 25. It has no setting, because it only makes the light right and quicker.
- **Land from earlier versions gets its light put right** once, when it is loaded.

### Changed
- **New worlds with the same name are numbered**, "New World (1)", instead of getting one more dash each time. This is the name of the folder; existing worlds keep theirs.
- **Finding chunks is about two to three times as fast** (`LongHashMap`).

### Fixed
- **Dark and bright patches of light**: lamps next to land that wasn't loaded yet stayed cut off at its edge, lava in new land didn't shine, and too much light stayed under large roofs.
- **Light that differed between the player and the server** after many blocks changed at once, such as a roof or an explosion.
- **Worlds that were left stayed in memory** until the game was closed, and so did the Overworld after going to the Nether. After opening and leaving three worlds the game held 332 MB, and now 45 (`Minecraft.loadWorld` and the places listed in [bug-fixes.md](bug-fixes.md)).
- **Land that was loaded again while it was being saved could come back as it was before the save, or be generated anew** (MC-107257). It is now taken from what is being saved (`AnvilChunkLoader`).
- **An older save could end up on top of a newer one** when the game and its saving thread wrote the same piece of land at the same time. Now only one writes at a time, in order.

## v0.0.12: Clearer View Update (2026-12-27)

Optional antialiasing, mipmaps, gamma and a quicker VSync, more looks of Alpha and Beta, a clearer view out of dark places, and safer saving. With the new options off it is as fast as before: in the same 25-second flight (average of three runs each on the same day), v0.0.11 ran at 5955 FPS with a 1% low of 1955, and this version at 5859 FPS with a 1% low of 1935, which is within the usual variation.

### Added
- **More looks of old versions, after OSECA, in Video Settings > Visuals.** All are off at first, so nothing changes until you want it:
  - **2D Items:** dropped items are flat pictures that always face you. Blocks and items in frames stay as they are, and enchanted items keep their shine.
  - **Old Re-equip:** the hand no longer dips when the server counts the wear of a tool differently, such as while mining with Unbreaking.
  - **Show Version:** the version in the top left corner, as in Alpha and Beta. The FPS display moves below it.
  - **Tool Breaking** can be turned off: tools and armour then wear out without sound and splinters.
- **Low Latency VSync** (off), on the first page of Video Settings: each frame starts as late as possible, so the mouse feels quicker with VSync. It measures the screen's refresh rate itself, and steps aside where the computer can't keep up with the screen. On a 60 Hz screen, the time from reading the mouse to the finished frame fell from about 17 ms to 10 ms without a refresh being missed (`LowLatency`).
- **Gamma**, below Brightness: makes the whole picture lighter or darker, menus too, for screens that are too dark or too bright (`ScreenGamma`).
- **Antialiasing** (off), in Visuals: FXAA and SMAA smooth jagged edges for little, leaves and grass too. MSAA Low, Medium and High smooth only the edges of blocks and cost more. All can be switched at any time, and menus and the hotbar stay crisp (`Antialiasing`).
- **Mipmaps** and **Anisotropic** filtering (off), in Visuals: distant land no longer flickers, and the ground stays sharp where it stretches away. Blocks close up, in the hand and in menus stay as they are (`BlockMipmaps`).
- These are based on Silver Edition (see [licences/SILVER.md](licences/SILVER.md)).
- **A search box in Visuals.** It shows the settings of that page first, then those of the other pages.

### Changed
- Brightness and VSync are on the first page of Video Settings now, and its three sections are side by side.
- Lists of settings that don't fit on the screen (Visuals, search results, Swing Speeds) now glide instead of jumping by a row, and rows at the edge are cut off softly.

### Fixed
- **Parts of a world could be saved too late and lost when leaving it.** The original game closes a world's files at once, even while the last pieces are still being written. Those changes were dropped, with "Stream Closed" in the log. Files now stay open while in use (`RegionFileCache`, `ThreadedFileIOBase`).
- **The dark edges of the view came and went at once with many FPS.** The original game fades them a little each frame: about 2 seconds at 60 FPS, but a tenth of a second at 3000. Now they take about 3 seconds at any frame rate, only show where it is really dark, and are about half as strong.
- **Sunlit land seen from under a cliff or out of a cave** looks as it does from outside, without pale mist over it (Eerie Mist). The mist stays in caves and at night.
- **No more black line on the horizon** when looking out to sea from a dark place.

## v0.0.11: Quality of Life Update (2026-12-26)

Settings that explain themselves, looks and animations of Alpha and Beta, riding without delay in multiplayer, and fewer stutters. In the same 25-second flight (average of three runs each on the same day), v0.0.10 ran at 5730 FPS with a 1% low of 1745, and this version at 5901 FPS with a 1% low of 1884. The 0.1% low rose from 633 to 765.

### Added
- **A search box in Video Settings.** It finds the settings of every page by name, and they can be changed right in the results. Words can be in any order, and other common names work too ("fps limit", "gamma", "vsync", "color").
- **A search box in Controls.** It finds a control by its action ("jump") or by its key ("w", "space", "left click"). A key that matches exactly comes first. The idea comes from the mod Controlling (see [licences/MENUS.md](licences/MENUS.md)).
- **Descriptions in Video Settings.** Rest the mouse on a setting for a moment to read what it changes and what each of its values means. The value chosen now is yellow, and a greyed-out setting also tells what it needs, such as "Needs Realistic Darkness". They work in search results too.
- **Descriptions of enchantments.** Enchanted books and gear tell below the name of each enchantment what it does, for all 22 of them. With more than three enchantments on one item, hold Shift to read them. The idea comes from the mod Enchantment Descriptions (see [licences/MENUS.md](licences/MENUS.md)). Searching in the Creative inventory works as before.
- **Animations and looks of Alpha and Beta**, based on the mod OSECA (see [licences/OSECA.md](licences/OSECA.md)). Each has a setting under Video Settings, Visuals. Only what you see changes: mining, fighting and what other players see stay the same.
  - **Swing Speeds:** the arm swings slower, in 8 ticks instead of 6. The new screen sets the speed for swords, tools, blocks and everything else, for the time with Haste or Mining Fatigue, for everything at once, and for every single item. Higher is slower, and 0 turns the swing off.
  - **Arm Sway** (off): the hand no longer lags behind when looking around.
  - **Collision Bobbing** (off): the view no longer shifts while walking without getting anywhere. In 1.6.4 this happens when sneaking at an edge.
  - **Vertical Bobbing** (on): the view tips when jumping and falling. 1.6.4 already did this; now it can be turned off by itself.
  - **Old Tooltips** (on): plain see-through boxes instead of the purple border, for items, enchantments and the descriptions in the settings.

### Changed
- **Video Settings are sorted anew**, so nearly everything is on its first page or one page further:
  - First page: Render Distance, GUI Scale, Fullscreen and Show FPS, then the sections, Menu Background and Font.
  - **Visuals:** graphics, clouds, FPS limit (Performance), VSync, particles, view bobbing, zoom, server textures and 3D anaglyph.
  - **Lighting:** brightness, smooth and chunk lighting, dynamic and coloured lights, and everything from the old Night and Darkness screen. Debugging Settings opens from here.
  - **Optimisation:** the renderer and everything else about speed, now with Advanced OpenGL.
  - The Extra Features and Night and Darkness screens are gone. All settings keep their values.
- Long item tooltips no longer run off the top or left edge of the screen, and the name box of the anvil no longer shows through them.
- Changes made with a slider in Video Settings are also saved when the screen is closed with Esc.
- **Far fewer stutters**, based on Silver Edition 1.12 (see [licences/SILVER.md](licences/SILVER.md)). In the same 25-second flight (two runs each), the 1% low rose from about 1795 to 2050 FPS and the 0.1% low from about 656 to 930. The average stayed about the same.
  - Sounds no longer hold the game up the first time they play (up to 69 ms before, 2 ms now). The sound system runs on a thread of its own (`SoundCalls`).
  - Pictures of mobs, armour, menus, weather and effects load with the world instead of the first time they are seen (`EarlyPictures`).
  - Land is handed to the threads that build it much faster (`CeleritasSection`). On a fast flight over new land at Far, frames over 2.5 ms went from 198 to about 35.
  - Water that runs down into a big cave no longer freezes the game (141 to 557 ms before, about 5 ms now). The sky light it changes is worked out a little each frame.
- **Riding in multiplayer without the delay.** Horses, boats and pigs answer at once, however far away the server is, and stay closer to where the server has them. Minecarts glide more smoothly. The server checks every move and puts the mount back if it can't be right. Both the game and the server (or the host of a LAN world) need this version; with an older one on either side, riding works as it did before. Adapted from Silver Edition.
- **Less throwaway memory**, after a study of VintageFix (see [licences/VINTAGEFIX.md](licences/VINTAGEFIX.md)). While flying, the game makes about 70% less of it, so Java stops to clean up less often. With 4 GB, as three flights each, the average rose from about 5710 to 6150 FPS and the 1% low from 1965 to 2095. The 0.1% low fell from about 850 to 805, and the longest frame went from about 10.7 to 8.5 ms.
  - The terrain renderer no longer works out and sends the age of every piece of land in each frame. Only a fade-in effect that this game leaves out used it.
  - Pictures use as much memory as they need while loading, not 16 MB each. Loading all resources again takes 55 MB instead of 264 MB.
  - Names of mobs are no longer looked up and searched for colours in every frame. Dinnerbone and Grumm still work.
  - The list of chunks around players is only made anew when a player enters another one.
  - Looking whether a file exists no longer opens it and leaves it open.

### Fixed
- **Sand, gravel and anvils no longer flicker or turn black for a second after landing.** The falling block was still drawn over the landed one, most of all while the player stood still. It happened with the Celeritas renderer only, since v0.0.8.
- **Light no longer shines through the corners of walls made of TNT or glowstone.** A torch behind such a corner lit up the floor and walls inside, though the light itself never got in. It happened with the Celeritas chunk lighting only, since v0.0.8. The game's own smooth lighting was always right, and light levels and mob spawning were never affected.
- **Closed rooms no longer fill with daylight when their roof is at certain heights.** With the roof on the top layer of a 16-block section (height 15, 31, 47, 63 and so on) and nothing higher in the chunk, the game could miss it after many blocks changed at once, or when light reached an empty part of the chunk. The bug is in the original game. New worlds still come out the same from their seed.
- Landing from a jump makes one step sound, and the next footstep no longer overlaps with it.
- In Creative, the hand no longer moves when right-clicking where a block can't go.
- Switching to fullscreen no longer lists all resolutions of the screen first, which could make other programs stall. Only macOS needs that list.
- **Lit TNT, blocks in minecarts and wet wolves are no longer black in dark places.** They were darkened twice (from VintageFix).
- Arrows stuck in a player, the healing beam of the Ender Dragon and the dying dragon no longer turn the shading of what is drawn after them (from VintageFix).
- Completing a name in chat on a big server lists at most 100 names. 5,000 names froze the game for 63 ms (from VintageFix).

## v0.0.10: Realistic Darkness Update (2026-12-25)

Real darkness, a new night sky and lights that work together. In the same 25-second flight (average of three runs each), v0.0.9 ran at 3840 FPS with a 1% low of 1428, and this version, with all of it on, at 5721 FPS with a 1% low of 1607.

### Added
- **Colour Strength** (on the Extra Features screen, next to Coloured Light): a slider for how strong the colours of light are, from 0% (white light) to 200%, in steps of 10%. 100% is the default and looks as v0.0.9 did. It works on land, mobs, items, the hand and particles, and changes at once while sliding, without building the land again. The idea and range come from Silver Edition's Colour Intensity. Frame rate (average of two runs each): v0.0.9 3766 FPS, 100% 3927, 200% 3908, which is within the usual difference between runs.
- **Realistic Darkness** (on by default; on the new Night and Darkness screen, opened from Extra Features): places without light are really dark, so light is something to plan for and carry. Based on More Darkness and Realistic Dark (see [licences/NIGHT.md](licences/NIGHT.md)).
  - Caves without a lamp are pitch black. Nights follow the moon: a full moon high in the sky lights the land in silver blue, and a night without a moon has only starlight.
  - **Eye Adaptation**: in the dark, what is within about eight blocks slowly appears, faint and without colour. Eyes adapt gently both ways, like the auto exposure of newer games, and coming back into the light dazzles a little.
  - Whatever is dark in view, even a cave seen from the surface by day, is blurred, noisy, and nearly without colour. As in Realistic Dark, each spot is judged by its own brightness and that right around it, wherever the player stands. Blur, noise and loss of colour grow evenly as it gets darker, so there is no visible edge between light and dark.
  - Lamplight is tone-mapped: it keeps its colour next to the lamp instead of ending in a flat yellow patch, and fades out softly at its far end.
  - **Darkest Colour** is what the darkest dark looks like: Black (the default), Eigengrau (22, 22, 29), the dark grey eyes see without light, or End Void (18, 14, 24), the colour of the End's sky. **Dark Noise**, a fine grain that shimmers in place, goes down to off. Water, lamps and moonlit land keep their colour. In daylight only spots with next to no light are affected, so the land, forests and shade stay in full colour while caves in the distance are still dark and noisy. Haze in front of a dark place is taken into account, so an overhang far away has the same darkness as one near by. The sky seen from inside a cave looks as it does outside.
  - **Eerie Mist** (on by default): a thin mist that drifts slowly through dark places. It has no light of its own and only shows what hangs in the air around it: warm around a torch, bluish under the moon, and nothing at all in a black cave. Daylight and well lit places stay clear.
  - Lamps, lava and flames in front of the eyes no longer make the dark around them darker: eyes get used to daylight, not to a lamp in a cave.
  - Void fog works together with all of this: deep down it closes in slowly, is black, and swallows noise, mist and the glow of lamps instead of lying behind them. As in 1.6.4, there is none in Creative mode.
  - **Murky Water**: sight under water is short and grows as the eyes get used to it. It is shorter in swamps, and longer with Respiration or a water breathing potion.
  - **Starlight** and **Cave Light** set how light moonless nights and caves are at least. The End has a faint glow of its own, so that the dragon can be fought. **Dark Nether** and **Dark End** leave those two as they were when off.
  - The game's Brightness setting makes lit places lighter, but never lights up the dark. Night vision and lightning work as before.
  - Only what is seen changes: light levels, mob spawning, saves and multiplayer are the same.
  - Eye Adaptation, noise, blur and eigengrau need OpenGL 3.0 and are left out without it.
- Monster Spawners have a faint glow (part of Coloured Light) and Blazes light what is right around them (part of Dynamic Lights). Both are only drawn: the light level stays 0, so mobs spawn as before, and the glow is too faint to look like a safe place. A spawner's glow doesn't shine through walls.
- **Debugging Settings** (opened from Extra Features), with **F1 Hides Darkness** (off by default): on, F1 also takes away the dark edges of the view, as in 1.6.4.
- **Night Sky** (on by default, same screen): the moon goes round the world once every eight days, so its phase and the time it rises belong together. It is amber near the horizon and silver blue high up. There are thousands of coloured stars and a Milky Way, which dim slightly near bright lamps. Based on StellarView.

### Changed
- Dynamic Lights are now on (Fancy) for new installations. An existing setting is kept.
- The arm, the held item and the crosshair are hidden while zooming, and there is no crosshair in third person.
- F1 hides the HUD but no longer the dark edges of the view.
- Dynamic Lights are 15% dimmer and reach 6.5 blocks instead of 7.75, so a held torch doesn't outshine a placed one. Where the two meet, the colour of the light that stands in the world counts for more. Fewer sections are built again when a light moves.
- The game no longer asks the graphics driver for the camera, the fog and errors many times a frame, which made it wait for most of each frame. It remembers the first two itself (`SceneState`) and asks for errors twice a second, so an error can't flood the log any more. Nothing looks different.
- On the Extra Features screen, Coloured Light and Colour Strength now come first, followed by Dynamic Lights.

## v0.0.9: Coloured Light Update (2026-12-22)

Coloured light, and faster land, with ideas from Minecraft: Silver Edition (MIT licence, see [licences/SILVER.md](licences/SILVER.md)). Building and drawing the land was already covered by the Celeritas renderer, so the land work is about making, loading, saving and sending it. Worlds are the same as before: the same seed gives the same land. In the same 25-second flight (average of three runs each), v0.0.8 ran at 3545 FPS with a 1% low of 1260, and this version at 3789 FPS with a 1% low of 1440.

### Added
- **Coloured Light** (on by default, needs the Celeritas renderer; on the Extra Features screen): torches, lava, fire, glowstone, jack o'lanterns, redstone, portals, beacons and other glowing blocks light their surroundings in their own colour, with Silver Edition's colours. Where lights meet, the colours mix.
  - Mobs, items, paintings, chests, particles and the hand are coloured like the land around them.
  - **Dynamic Lights** have colours too: a glowing block in the hand or on the ground gives the light it gives when placed, a lava bucket that of lava, and a burning mob that of fire.
  - Redstone torches, repeaters, comparators and ore, nether portals and lit furnaces look brighter than in the vanilla game, as in Silver Edition.
  - It is only drawn. The world's own light, where mobs spawn, saves and multiplayer are unchanged, and it works on any server.

### Changed
- New land is made in a little over half the time, and new land's sky light is finished faster.
- Land coming into view is loaded over several ticks, nearest first, instead of all at once. Teleporting to new land no longer freezes the world for about a second.
- Autosaves are spread over several ticks. Pausing, quitting and `/save-all` still save everything at once.
- Chunks are sent as fast as each player's connection takes them. On a slow connection, chat and other news no longer wait behind a long queue of land; on a fast one, the land arrives sooner. The full view can take slightly longer to arrive on a slow connection.
- Chunks are no longer compressed in single player, where nothing used the compressed copy.
- The land is no longer redrawn when water or lava only switches between flowing and still, or when light is set to the value it already has.
- A new chunk is held back for up to 5 seconds until its light is finished, so fewer dark patches appear and then vanish. The land right around a player who joins, respawns or teleports never waits.

### Fixed
- Text with a shadow, such as chat, no longer starts in the style it ends in. A chat line ending in bold used to be bold from its first letter.
- Water, ice and Nether portals now show through each other. Water behind a portal used to vanish, and so did a portal behind water. This needs the Celeritas renderer; the Vanilla renderer still hides them with Fancy graphics.
- After a far teleport the player could sink into the ground, and sometimes take fall damage. The ground is now sent before the player's new position.
- After teleporting between far places in quick succession, the player could be dropped from the world along with the chunk they had left.

## v0.0.8: Performance Update (2026-12-22)

Brings over speed-ups and features from the Angelica mod for 1.7.10 (LGPL-3.0, see [licences/ANGELICA.md](licences/ANGELICA.md)). Shaders are not part of it for now. In the same 25-second flight (average of three runs each), v0.0.7 ran at 1505 FPS with a 1% low of 290, and this version at 3643 FPS with a 1% low of 1406. Those runs were made just before the font settings were added; the default font takes the same path as before.

### Added
- A new **Optimisation** screen, opened from Video Settings. **Show FPS** moved there from Video Settings.
- **FPS Reducer** (on by default): 10 FPS while the game is in the background, nothing drawn while minimised, and 30 FPS after 5 minutes without mouse or keyboard input. Your own frame limit still applies when it is lower. A benchmark recording is never slowed down.
- **Animations: Visible Only** (on by default): water, lava, fire and other animated textures are only updated while something shows them. When they come back into view they show the right frame at once.
- **Item Limit** (256 by default): when more dropped items are in view than the limit, the furthest aren't drawn.
- **Spawner Mobs** (16 blocks by default): how far away the little spinning mob inside a spawner is drawn.
- **Cached Clouds** (on by default): clouds are built once and kept on the graphics card, instead of every cloud face being sent again each frame. They look the same.
- **Cached Items** (on by default): the 3D shape of flat items (swords, apples, tools...) held or dropped, and their enchantment shine, is kept on the graphics card.
- **Batched Text** (on by default): the letters of a text are sent to the graphics card together instead of one by one, and the F3 screen is drawn in one go. Text looks the same.
- Chests, signs and other block entities look up their light once a tick instead of every frame.
- **Celeritas terrain renderer** (on by default, needs OpenGL 3.3): the land is built on background threads and drawn in large batches with shaders, so the game runs much faster and stutters less while new land loads. It looks the same as before. On older graphics cards the game keeps the classic renderer. Five new switches on the Optimisation screen:
  - **Renderer** (Celeritas or Vanilla);
  - **Chunk Threads** (build the land on background threads);
  - **Chunk Lighting** (Celeritas' smooth lighting, or the vanilla one);
  - **Cave Culling** (skip caves and rooms that can't be seen);
  - **Entity Culling** (skip mobs and items hidden behind terrain).
- A new **Extra Features** screen, opened from the Optimisation screen:
  - **Dynamic Lights** (off by default, needs the Celeritas renderer): torches and other glowing blocks in the hand or on the ground, lava buckets, burning mobs, lit TNT and creepers about to explode light up what is around them. Choose how often it updates: Fastest, Fast, Fancy or Realtime. It is only drawn: mobs still spawn as if the light weren't there.
  - **Font...**: use any font installed on the computer for the game's text. The Minecraft font stays the default, and nothing changes until another one is chosen. **Text Style** sets the smoothing (custom fonts, all text or off), size, letter width, spacing, shadow and boldness, with a live preview. Letters a font doesn't have are drawn in the Minecraft font.
  - **Zoom Key** (on by default): hold **C** to zoom in, and turn the mouse wheel to zoom further. The key can be changed in Controls. **Smooth Zoom** glides in and out, and **Zoom Camera** makes the view turn smoothly while zoomed.

### Changed
- Light updates near unloaded land no longer reach into it (Angelica's backport of a Forge fix).
- The game is now built as Java 8 (it was Java 6). It already ran on Java 8.
- The game now uses two open-source libraries, fastutil and JOML, which Prism Launcher downloads by itself.

## v0.0.7: Fixes & Optimisation Update, Part 3 of 3 (2026-12-20)

Smoother exploring, living trees that keep their leaves, slim skins, and 12 fixes in all. Each fix was tested against v0.0.6. This completes the update. See [Vanilla bug fixes](bug-fixes.md).

### Fixed

- MC-165038: ghasts swell up before they shoot again. Mob heads turn smoothly instead of in 5-degree jumps, and slimes squish smoothly.
- Falling sand, gravel and anvils no longer vanish for a moment as they land.
- Effects the server made but never sent now reach players: smoke when lava meets water or a redstone torch burns out, the puff when a snow golem, iron golem or Wither is built, hearts when a baby animal is born, endermen's teleport trails, and the blast when the ender dragon smashes blocks.
- Particles in front of water, ice and Nether portals are no longer drawn underneath them.
- Far fewer stutters while exploring the Nether, and no more dark patches beside lava, fire and glowstone there. Existing Nether worlds are corrected as you visit them.
- Multiplayer: a player who teleports is visible to others at once, not only after walking a few blocks.
- Rain can be heard with Particles set to Minimal.
- Endermen in the rain no longer show a teleport trail to the wrong place.
- Spruce, birch and jungle logs show their own wood on the ends instead of oak's. Resource packs keep their own pictures.
- Living trees no longer shed leaves: leaves reach 7 blocks from a log, like 1.14 and later (4 before). Big oak and huge jungle trees no longer grow leaves out of reach of their logs.
- Slim (Alex-style) skins get 3-pixel arms, without black stripes. See [Skins and capes](skins.md).
- Pine and swamp trees can grow above height 128.
- Exploring no longer queues a check for every block of sand and gravel, which used up memory and delayed redstone and water.

## v0.0.6: Fixes & Optimisation Update, Part 2 of 3 (2026-12-20)

Smooth single player, a benchmark recorder and an FPS display, and 11 more fixes. Each fix was tested against v0.0.5. See [Vanilla bug fixes](bug-fixes.md) and [Benchmarks](benchmarks.md).

### Added

- Smooth single player: the game and its built-in server tick in step, as single player did before 1.3. Every tick shows exactly one server tick, so mobs, items and projectiles move evenly and are one tick behind instead of three to five. The game never waits for the server. Hosted worlds and servers keep vanilla timing. Based on Silver Edition's approach.
- Benchmark recorder: type `/benchmark` in chat to start recording, and again (or leave the world) to save `benchmarks/benchmark_<date>.txt` with average FPS, 1% and 0.1% lows, frame time percentiles, stutters, server tick times, memory, the slowest frames with what they spent their time on, and one line per second. See [Benchmarks](benchmarks.md).
- Show FPS (Video Settings, off by default): a frame counter, a frame time graph, or both in one panel. Shows when a benchmark records.

### Fixed

- MC-944: the Resistance effect no longer reduces starvation damage, like Protection since v0.0.5.
- MC-29279: a wither that is hurt no longer destroys command blocks around it, like its blue skulls since v0.0.5.
- MC-201: riding a minecart, your view turns with the cart round corners again.
- Minecart sounds no longer stutter, or start slowed down.
- MC-17876: extra hearts from worn gear are no longer lost when a world loads.
- Black patches of darkness under overhangs, in lakes and in the distance: sky light is finished once a chunk's neighbours exist. Chunks are saved with the `LightPopulated` tag.
- Blocks you mined no longer come back when the server lags, and the player at this computer is no longer rubber-banded.
- Mobs and items are shown at their exact places in single player, and mobs no longer jitter when you walk past or hit them.
- Knockback in single player no longer shows a tick late or snaps back.
- Frames are timed to the microsecond instead of the millisecond.

## v0.0.5: Fixes & Optimisation Update, Part 1 of 3 (2026-12-20)

Fixes 40 bugs from the original 1.6.4. Each fix was tested against v0.0.4. The second release on GitHub, and the first that players can build and install themselves.

### Added

- A script that lets players build and install the game from their own official copy of Minecraft 1.6.4. See [player/README.md](../player/README.md) and [ADR 0003](ADR/0003-player-builds.md).
- A main [README](../README.md) with an overview and a step-by-step installation guide.

### Changed

- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.5".
- The [README](../README.md) describes the game and its bug fixes in plain language.

### Fixed

Bugs from the original 1.6.4. See [Vanilla bug fixes](bug-fixes.md).

- MC-673: thunderstorms darken the sky for every player.
- MC-944: Protection enchantments no longer reduce starvation damage.
- MC-1105: villagers no longer go indoors because it is raining in another biome.
- MC-1865: spawn eggs, firework stars, dyed armour and other coloured items show their colours when held by mobs.
- MC-2025: mobs and items no longer slip into walls and fences after a world is reloaded.
- MC-2638, MC-4592: mobs no longer target players in Creative, including players who switch to it during a fight.
- MC-3575: double-clicking a server no longer presses Cancel on the connecting screen.
- MC-3871: water in a cauldron puts out burning players and mobs, using one level.
- MC-3973: Silk Touch on a lit redstone lamp gives a normal lamp.
- MC-4150: baby zombies drop loot and experience.
- MC-4973: nether portals no longer spawn zombie pigmen when `doMobSpawning` is off.
- MC-5550: players can sleep straight after `/time set night`.
- MC-9686: breaking and placing at the same moment no longer leaves a block floating in the air.
- MC-10077: nether portals light when there is more obsidian next to the frame.
- MC-10257: zombie pigmen made by lightning hold a gold sword.
- MC-11027, MC-15688: axes speed up wooden slabs instead of stone slabs, and no longer break stone slabs in Adventure mode.
- MC-11037: every menu without a world loaded has the same frame limit as the title screen. Very quick clicks in lists and on their buttons always register.
- MC-12731: LAN worlds can no longer be edited or deleted in the server list, which crashed the game.
- MC-12769: `/help` with a page number out of range says so instead of "Unknown command".
- MC-12913: `/weather` with a wrong name no longer resets the weather timers.
- MC-13565: newly crafted fireworks and firework stars stack with older ones.
- MC-14165, MC-14518, MC-15548: leads, feeding animals and getting on horses work from a few blocks away.
- MC-14865: carpets burn.
- MC-16435: boats break lily pads without breaking themselves.
- MC-22927: animals calm down a few seconds after being hit.
- MC-28289: attacking straight after switching items uses the new item's damage.
- MC-28400: breeding gives no experience when `doMobLoot` is off.
- MC-28405: saddling a pig plays the saddle sound.
- MC-28625: swapping horse armour plays the armour sound.
- MC-28768: foals take their markings from both parents equally, and sometimes get new ones.
- MC-29088: shearing a mooshroom plays the shear sound.
- MC-29279: blue wither skulls no longer destroy command blocks.
- MC-29321: music discs follow the Sound volume instead of the Music volume.
- MC-29424: other players see you in the right place after you use a portal.
- MC-30070: explosions no longer destroy flowing lava.
- MC-31031: spawn eggs work on lava.

## v0.0.4: OPSec Update (2026-12-20)

Built, tested automatically, and played from Prism without problems. The first GitHub release; its notes cover everything since v0.0.1-test.

### Added

- Menu background setting: choose from 92 blocks, with search and live preview, under Video Settings. See [Menu background](menu-background.md).

### Changed

- Obsidian replaces dirt as the default menu background.
- Background blocks are half their old size in menus and a quarter in the credits, and follow the GUI Scale setting everywhere.
- Scrolling lists show a see-through black box over a still background, instead of a second background that scrolls.
- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.4".

### Tested

- In the running game, from 640x480 to 4K and at two GUI scales: search, clicking, scrolling, reset, saving, reopening the game, and use inside a world.
- The world, server, resource pack, language, general statistics, superflat and Realms lists display correctly. The Blocks and Items statistics tabs are untested.
- All 92 blocks load. Invalid settings and damaged resource packs fall back to obsidian, or to a plain color if obsidian is damaged too.

## v0.0.3 (2026-12-20)

Built and installed in Prism. Played from Prism without problems before the skin fix was added; the skin fix is tested automatically only.

### Security

- Session tokens and personal details are no longer written to logs, console output or crash reports. See [Privacy](privacy.md).
  - New class `PrivacyFilter`, plus changes to 15 existing classes.
  - Fixed a second leak: a failed online login could show the session token on the "Disconnected" screen.
- Chat, usernames, IP addresses and server addresses are no longer logged.
- `options.txt` no longer stores the last Direct Connect address, so that box is empty after a restart.
- Statistics files no longer contain the username. Existing files are renamed automatically.

### Removed

- Mojang usage statistics (the "snooper"), in both the game and the built-in server, with its settings screen and option. See [Telemetry](privacy.md#telemetry).
- The Realms availability check at startup, which sent the username and session token to Mojang. The Realms button no longer appears.

### Fixed

- Player skins and capes load again. Mojang retired the address 1.6.4 used, so every player looked like Steve. See [Skins and capes](skins.md).
  - New class `SkinLookup`, used by `ThreadDownloadImageDataINNER1`.

### Changed

- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.3".
- Options screen: "Resource Packs" is centred where "Snooper Settings" used to be beside it.

### Tested

- With network access blocked and recorded, v0.0.2 tried to contact the snooper twice and Realms once while starting and loading a new world. v0.0.3 contacted only the skin and cape address. This was before the skin fix.
- With the skin fix, a public account's modern skin and cape display in a new world, and the game contacts only the three addresses in [Skins and capes](skins.md). Without internet, the player looks like Steve and the game keeps running.
- The main menu and Options screen display correctly. A new flat world loads, runs for 10 seconds and closes without a crash.
- A test with made-up tokens, names, addresses and paths found leaks in v0.0.2 and none in v0.0.3.

## v0.0.2 (2026-12-20)

Built, installed and launched in Prism, then replaced by v0.0.3.

### Changed

- The window title and main menu now say "Minecraft: Obsidian Edition v0.0.2" instead of "Minecraft 1.6.4". See [Game name and version text](branding.md).
  - `Minecraft`: new constant `OBSIDIAN_EDITION_TITLE`, used for the window title.
  - `GuiMainMenu`: `drawScreen` shows the same constant, and moves it up one line in narrow windows so it does not overlap the copyright notice.

### Tested

- Reopening a saved world works in `v0.0.1-test`. LAN, servers and resource packs are still untested.

## v0.0.1-test (2026-12-20)

First test version: the unmodified-gameplay 1.6.4 baseline, compiled from source and launched in Prism.
The Git tag covers scripts and docs only; the game source and jar are never published.

### Added

- `scripts/build_jar.sh`: builds a runnable jar from the source tree into `work/dist/`.
- `scripts/install_prism.sh`: installs that jar into its own Prism instance, with rollback.
- `scripts/prism_env.sh`: shared settings for the two scripts above.
- Prism instance "Minecraft Obsidian Edition" (local only, not in Git). See [ADR 0002](ADR/0002-prism-packaging.md).
- `scripts/compile_check.sh`: compiles the full source tree and logs the result.
- Local, gitignored backup of this version in `work/backups/v0.0.1-test/`.
- This changelog.

### Changed

- `scripts/compile_check.sh` now works out the project folder itself instead of storing a personal path.

### Fixed

- The decompiled 1.6.4 source now compiles with 0 errors. 14 files changed, no gameplay change intended. See [ADR 0001](ADR/0001-baseline-decompile-fixes.md).
  - Access, ambiguity and unreachable-catch fixes: `Minecraft`, `IntegratedServer`, `FolderResourcePack`, `DedicatedServer`.
  - Restored `throws` declarations: `NetClientHandler`, `TcpConnection`, `NetLoginHandler`, `ServerListenThread`, `DedicatedServerListenThread`, `IntegratedServerListenThread`, `ThreadLanServerPing`, `ThreadLanServerFind`, `FileResourcePack`, `SoundPoolURLConnection`.

### Known gaps

- Not yet tested: reopening a saved world, opening to LAN, joining a server, and loading resource packs.
