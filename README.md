# Minecraft: Obsidian Edition

Obsidian Edition is a fan-made mod of Minecraft Java Edition 1.6.4. The goal is to reimagine that classic version with new features and mechanics.
It runs on its own, so you don't need Forge, Fabric or any other mod loader.

**Current version: v0.0.18, the "Play with Friends" update.** You can now open your world to friends anywhere, straight from the game menu. There's no router to set up and nothing extra to install, and neither of you learns the other's internet address.

- [What's different](#whats-different)
- [Old worlds and world options](#old-worlds-and-world-options)
- [Better snow](#better-snow)
- [Playing with friends](#playing-with-friends)
- [Seeing further](#seeing-further)
- [Night and darkness](#night-and-darkness)
- [Light that's right](#light-thats-right)
- [Coloured light](#coloured-light)
- [A much faster game](#a-much-faster-game)
- [A clearer picture](#a-clearer-picture)
- [Settings that explain themselves](#settings-that-explain-themselves)
- [Old looks and animations](#old-looks-and-animations)
- [Extra features](#extra-features)
- [Commands](#commands)
- [Smoother single player](#smoother-single-player)
- [Riding in multiplayer](#riding-in-multiplayer)
- [Measuring performance](#measuring-performance)
- [Bugs we've fixed](#bugs-weve-fixed)
- [Good to know](#good-to-know)
- [Installing](#installing)
- [Updating](#updating)
- [If something goes wrong](#if-something-goes-wrong)
- [Special thanks](#special-thanks)
- [AI-generated content](#ai-generated-content)

## What's different

It's still early in development, so it plays like the 1.6.4 you remember, with these improvements:

- **Play with friends online:** open your world and send a friend the address. No router settings, no extra programs. [More below.](#playing-with-friends)
- **Beta 1.7.3 worlds:** hills, cliffs and beaches as they were in 2011, with the animals, villages and strongholds of 1.6.4. [More below.](#old-worlds-and-world-options)
- **Alpha 1.1.2 worlds:** the wild hills of 2010, with strange monoliths and, if you like, endless winter. [More below.](#old-worlds-and-world-options)
- **Better snow:** it piles up in storms, falls, lies around grass and fences, and is soft under your feet. [More below.](#better-snow)
- **Seeing further:** a new Render Distance shows land up to 512 blocks away. [More below.](#seeing-further)
- **Real darkness:** a cave without a torch is pitch black, and a night is as bright as its moon. [More below.](#night-and-darkness)
- **A new night sky:** coloured stars, the Milky Way, and a moon that travels around the world. [More below.](#the-night-sky)
- **Light that's right:** no more dark patches beside lava and lamps, or daylight left behind under a roof. [More below.](#light-thats-right)
- **Coloured light:** lava glows orange, portals purple and redstone red. [More below.](#coloured-light)
- **A much faster game:** over four times the frame rate of the original 1.6.4 in our test. The land is drawn in a new, modern way, and it still looks like 1.6.4. [More below.](#a-much-faster-game)
- **A clearer picture:** smooth edges, calm distant land, a gamma slider and a quicker VSync, all optional. [More below.](#a-clearer-picture)
- **Settings you can search:** find any setting by name, and rest the mouse on it to read what it does. [More below.](#settings-that-explain-themselves)
- **Enchantments that tell you what they do:** no more looking up what Smite is for. [More below.](#settings-that-explain-themselves)
- **Looks and animations of Alpha and Beta:** rich green grass, a slower arm swing, a steadier view, flat dropped items and plain item name boxes. [More below.](#old-looks-and-animations)
- **New commands:** find a village or a biome, summon mobs, fill whole areas, and see suggestions while you type. [More below.](#commands)
- **Smooth scrolling:** lists, menus, the chat and the hotbar glide instead of jumping. [More below.](#extra-features)
- **Zoom:** hold **C** to look at something far away. [More below.](#extra-features)
- **Dynamic lights:** a torch in your hand lights up the cave around you. [More below.](#extra-features)
- **Your choice of font:** keep the Minecraft font, or use any font on your computer. [More below.](#extra-features)
- **Smoother single player:** mobs, items and arrows move evenly and are shown where they really are. [More below.](#smoother-single-player)
- **Better riding in multiplayer:** horses, boats and pigs answer at once, even on a server far away. [More below.](#riding-in-multiplayer)
- **See how well it runs:** an optional FPS counter and graph, and a `/benchmark` command that saves a detailed report. [More below.](#measuring-performance)
- **Smoother exploring:** new land is prepared in the background and loaded bit by bit, so teleporting far away no longer freezes the world for about a second or makes the land flicker. New land in the Nether no longer makes the game stutter, and redstone and water keep working on time while you explore.
- **Baby zombies burn in daylight**, like other zombies. A helmet, shade or water protects them too.
- **Fewer bugs:** 91 long-standing problems are fixed. [See the full list below.](#bugs-weve-fixed)
- **Menus that don't overwork your computer:** the original drew some menus thousands of times a second, for no benefit. They now run at a sensible speed.
- **More privacy:** the game no longer sends usage statistics to Mojang, your login details stay out of its log files, and logging in to servers is encrypted.
- **Numbered worlds:** a second world with the same name is saved in a folder called "New World (1)" instead of "New World-". Worlds you already have keep their folders.
- **Working skins and capes:** they stopped loading in the original 1.6.4. Slim (Alex-style) skins have proper slim arms.
- **Custom menu backgrounds:** choose from 92 blocks under **Options > Video Settings > Menu Background**.

## Old worlds and world options

When you create a world, click **More World Options**. Rest the mouse on an option to read what it does.

**World Type: Beta 1.7.3** makes the land of Beta 1.7.3:

- Hills, cliffs, beaches, caves, ores and trees are like Beta's. An old seed gives you nearly the same land again, and even the Far Lands are back.
- Beta's own biomes return: Rainforest, Seasonal Forest, Shrubland, Savanna and Ice Desert.
- About 15% of the land is made of 1.6.4's biomes, such as jungles, swamps and extreme hills. There are also mushroom islands in the sea.
- Villages, temples, strongholds, mineshafts, ravines and animals are those of 1.6.4, so nothing is missing.

**World Type: Alpha 1.1.2** makes the land of Alpha 1.1.2, from 2010:

- Hills, cliffs, beaches, caves, ores and trees are like Alpha's for the same seed.
- About 85% of the land is Alpha's one biome. The rest is pieces of 1.6.4's biomes, and there are mushroom islands.
- **Monoliths** are huge blocks of land that reach the height limit, hollow below with deep water. In Alpha they were a rare accident, and here there are more. `/locate monolith` finds the nearest one.
- **Winter** is a box you can tick, for a world covered in snow. Alpha chose this at random.
- Villages, temples, strongholds, mineshafts, ravines and animals are those of 1.6.4 here too.

**Large Biomes** is a box beside the World Type. Tick it to make the biomes of a Default, Beta 1.7.3 or Alpha 1.1.2 world four times as wide.

**Generate Structures** has three choices:

| Choice | What you get |
| --- | --- |
| **Full** | Everything, as in 1.6.4. |
| **Beta** | Only dungeons. |
| **Off** | Nothing at all. In the original, "Off" still made dungeons, desert wells and Nether fortresses. |

Without Nether fortresses there are no blazes, and without strongholds there's no way to the End, so choose **Full** if you want to finish the game.

The worlds you already have don't change, and new Default worlds still come out the same from their seed.

## Better snow

In the original, snow is a thin carpet that only lies on full blocks. Now it behaves more like the real thing, in every kind of world.

You can change each part in **Options > Video Settings > Environment**:

| Setting | What it does |
| --- | --- |
| **Snow-Covered Blocks** | Snow also lies around grass, flowers, fences, walls and gates, and on slabs and stairs. |
| **Snow Under Trees** | Whether snow gets to the ground under trees, or to their lower leaves too. |
| **Snow Piling**, **Snow Depth** | When falling snow gets deeper, and how deep. At first it's in thunderstorms, up to 6 layers. |
| **Snow Melting** | What makes snow melt. At first, deep snow slowly melts down to one layer. |
| **Falling Snow** | Snow falls when the block under it goes, piles up where it lands, and freezes still water. |
| **Soft Snow** | You sink into deep snow and walk slower, but falls hurt less and you can climb out easily. |
| **Handy Snow** | Plants, fences and other blocks go straight into snow. Use a shovel, or sneak with an empty hand, to take a snowball. |
| **Leaf Snowflakes** | A few snowflakes drift down from snowy leaves. |

It's all on by default, and it uses the pictures of your own resource pack. In a friend's world, their settings count. Friends with v0.0.15 can still join you, but they don't see the new snow.

If you open such a world in an older version, everything is still there except the snow around plants, fences and stairs.

**Cloud Height**, on the same page, moves the clouds anywhere from 64 to 320 blocks high. The original is 128.

## Playing with friends

Open your world to a friend, wherever they are. It works through the free relays of [e4mc](https://github.com/vgskye/e4mc-minecraft-architectury), which pass everything on between your two games.

You both need Obsidian Edition v0.0.18 or later, and each your own Minecraft account.

**To open your world:**

1. Press **Esc** and choose **Play with Friends**.
2. Choose **Open World**. After a moment, the address of your world is copied for you.
3. Paste it to your friend, for example in a chat program.
4. When your friend joins, accept them in **Esc > Online World**, or type `/e4mc accept`.

**To join a friend's world:** choose **Multiplayer > Direct Connect** in the main menu, paste the address and join.

The world stays open until you choose **Close to Others** or leave it. It gets a new address each time.

**Made to be safe:**

- **You don't see each other's internet address,** and no door is opened in your home network.
- **What you do and write is encrypted** between your two games. The relay can't read it.
- **Nobody can pretend to be your friend.** Mojang confirms every guest's account.
- **You decide who comes in.** With **Ask Before Joining**, which is on at first, each new player waits until you accept them.
- Give the address only to people you want to play with, and don't show it in a stream or a screenshot.

**Good to know:**

- The relay itself does see both of your internet addresses, as every website you visit does. Only a VPN hides that. [What everyone can see, in detail.](docs/privacy.md#online-worlds)
- Everything your friend does travels through the relay, so they may notice a short delay. The further you both are from the relay, the longer it is. You as the host notice nothing.
- This needs e4mc's service to be running. It isn't ours, so we can't promise that it always is.
- To play in the same home, set **Open To** to **Local Network**. That is the original's Open to LAN, and works without the internet.

## Seeing further

Set **Options > Video Settings > Render Distance** to **Very Far**, one step beyond Far, to see land up to 32 chunks (512 blocks) away. Far shows about 10 chunks. It works in every kind of world, old and new.

- **Only what you see changes.** Mobs, machines and plants work as they do with Far.
- **Nearest land comes first.** After a jump to a new place, all of it was there in about 9 seconds in our test. Saved land takes about as long.
- **It costs frames.** On our computer, standing still ran at about 2000 FPS instead of 5900, and the world took about 360 MB of memory instead of 110. On a slower computer, try it and see if it still feels smooth.
- **It needs memory.** With less than 2 GB for the game you see 24 chunks, and with less than 1 GB 16.
- **With friends:** in a world you open to others, a guest gets Very Far if you have both chosen it.

It needs the Celeritas renderer, which is on by default. The Nether and the End look the same as with Far, because their fog hides everything beyond 96 blocks.

## Night and darkness

In the original game, even the deepest cave is only dim. Here, light is something you plan for and carry with you.

It only changes what you see. Light levels, monsters, crops and your saved world work exactly as before, and you can use it on any server.

### In the dark

- **Caves are pitch black** without a light. This goes for every unlit place: mineshafts, temples, dungeons and your own cellar.
- **Nights follow the moon.** A full moon high in the sky lights the land in silver blue. On a night without a moon, you only have starlight.
- **Your eyes get used to the dark.** Wait a little, and what's within about eight blocks slowly appears, faint and without colour. Step back into bright light and it dazzles you for a moment.
- **The dark looks the way eyes see it:** soft, almost without colour, and with a faint grain. It fades in gradually as the light fades, so there's no visible edge.
- **A thin mist drifts through dark places.** It glows warm around a torch and bluish under the moon, and can't be seen at all in a black cave.
- **Water is murky.** You can't see far at first, but your eyes adjust. You see less in swamps, and further with Respiration or a water breathing potion.

### In the light

- **Days stay clear and colourful.** Only spots that get next to no light are dark, such as a cave you see from outside. Looking out of a cave, sunlit land is just as clear.
- **Torches and lamps** keep their warm colour up close and fade out softly at the edge.
- **Night vision potions, lightning and void fog** work together with the darkness.
- **Brightness** makes lit places lighter, but it no longer lights up the dark.

### The night sky

- The moon goes around the world once every eight days, so when it rises depends on its phase. It's amber near the horizon and silver blue high up.
- There are thousands of stars in different colours, and a Milky Way.
- The moon and the sun keep their size and shape wherever you look. In the original, a wide field of view stretches them towards the edges of the screen. Stars and the Milky Way are stretched much less there too, also in the original sky.

### Make it your own

It's all on by default. You can change it in **Options > Video Settings > Lighting**:

| Setting | What it does |
| --- | --- |
| **Realistic Darkness** | Turns all of the darkness on or off. |
| **Night Sky** | The new moon, stars and Milky Way, or the original sky. |
| **Eye Adaptation** | Whether your eyes get used to the dark. |
| **Darkest Colour** | What complete darkness looks like: **Black**, **Eigengrau** (the dark grey you see with your eyes closed) or **End Void** (the dark purple of the End's sky). |
| **Beta Darkness** | Dark places are never fully black and keep a hint of their colour, as in Alpha and Beta. Off by default. |
| **Dark Noise** | How strong the grain in the dark is, or none at all. |
| **Eerie Mist**, **Murky Water** | Turn these on or off. |
| **Starlight**, **Cave Light** | How light moonless nights and caves are at least. Turn these up if it's too dark for you. |
| **Dark Nether**, **Dark End** | Whether the Nether and the End are darker too. |

Pressing **F1** hides the hearts and hotbar, but keeps the darker edges of the view. If you'd like F1 to hide those too, as in the original, turn on **F1 Hides Darkness** in **Lighting > Debugging Settings**.

Eye adaptation, the grain, the mist and **Darkest Colour** need a graphics card with OpenGL 3.0, which most made since about 2008 have. Without it, you still get dark caves and nights.

## Light that's right

The original game sometimes got light wrong: a lamp's light stopped in a straight line, lava in a new cave didn't glow, or daylight stayed behind under a roof. It also worked light out one block at a time, which took long when much changed at once.

The game now has a new light engine, based on Phosphor and ArchaicFix:

- **No more patches.** Light spreads as far as it should, also into land that's loaded later. What you see now matches what the game itself counts, for example when monsters appear.
- **Much quicker.** A large roof high in the air (48x48 blocks) used to take the game about one and a half seconds to work out. Now it takes a few hundredths of a second.
- **Your old worlds are corrected too,** once, as you visit each place. A few spots may look darker or brighter than you remember, because their light was wrong before.

New worlds still come out the same from their seed. There's nothing to set: it's simply how light works now.

## Coloured light

Every light source now lights what's around it in its own colour:

- **Torches, glowstone and redstone lamps** are warm, while **lava, fire and jack o'lanterns** are a deeper orange.
- **Redstone torches and glowing redstone ore** are red, **Nether portals** are purple, and **beacons** are a cool blue-green.
- Where two lights meet, their colours mix.
- Mobs, items, paintings, chests and your own hand take on the colour of the light around them.
- **Monster spawners** have a faint glow, so they're easier to find in a dark dungeon. It's only for show: monsters still appear, and the glow doesn't shine through walls.

With **Dynamic Lights** on, what you hold glows in the same colour as when it's placed, and a lava bucket glows like lava. Where a held light meets a placed one, the placed one counts for more.

Redstone torches, portals and lit furnaces also shine brighter than in the original. It's only for show: where monsters appear doesn't change, and it works on any server.

Coloured light is on by default, and in our tests it made no real difference to the frame rate. In **Options > Video Settings > Lighting** you can switch it off, or choose how strong the colours are with **Colour Strength**. It needs the Celeritas renderer (see below).

## A much faster game

We flew the same 25-second route over new land three times with each version, on the same computer with the same settings. The original 1.6.4, v0.0.17 and v0.0.18 were measured on the same day, and the others on earlier days:

| Version | Average FPS | FPS in the slowest moments |
| --- | --- | --- |
| **Original Minecraft 1.6.4** | **1346** | **253** |
| v0.0.7 | 1505 | 290 |
| v0.0.8 | 3545 | 1260 |
| v0.0.9 | 3840 | 1428 |
| v0.0.10 | 5730 | 1745 |
| v0.0.11 | 5901 | 1884 |
| v0.0.12 | 5859 | 1935 |
| v0.0.13 | 5824 | 2032 |
| v0.0.14 | 5535 | 1636 |
| v0.0.15 | 5679 | 1681 |
| v0.0.16 | 5976 | 2039 |
| v0.0.17 | 5831 | 1912 |
| **v0.0.18** | **5728** | **1913** |

**That makes v0.0.18 over 4 times as fast as the original game on average, and over 7 times as fast in the slowest moments.** Online play is what's new in it, and nothing was changed about its speed.

Our numbers are with Render Distance on Far, all of the new lighting on, and the options from [A clearer picture](#a-clearer-picture) off. "The slowest moments" are the slowest 1% of frames, the ones you notice as stutter. Results differ by a few percent from run to run and from day to day, so small differences between our versions mean nothing: v0.0.10 to v0.0.18 are about equally fast on average. Your own numbers will depend on your computer and settings.

Most of this comes from a new way of drawing the land, called Celeritas. It prepares new land in the background, so the game doesn't have to stop and wait. There are smaller savings too: clouds, held and dropped items and text take less work to draw, and textures you can't see aren't animated. Since v0.0.10, the game also no longer keeps asking the graphics card where the camera is, which used to hold up every frame.

New in v0.0.17:

- **Land comes about twice as fast:** it's prepared on other processor threads, and each piece takes less work. With [Very Far](#seeing-further), all the land around a new place is there in about 9 seconds instead of 17 to 23, depending on the kind of world. The land itself is the same as before.
- **Less work for the world while you fly:** about a third less with Very Far.
- While that much land arrives at once, the slowest frames can be slower than before, mostly on computers with few processor threads: 138 FPS instead of 243 in our test with 4 threads.

New in v0.0.16:

- **Fewer stutters:** compared with the build just before these changes, the frame rate in the slowest moments is about 25% higher when flying far over new land, and about 40% higher among 240 animals and villagers. The average stays about the same, because the graphics card sets it.
- **Less memory:** a world takes 98 MB instead of 139 at the farthest view.
- **Quicker land:** new land takes 10 to 15% less time to make, depending on the kind of world.
- **Moving water, lava and fire** stay on the graphics card instead of being sent there again and again. That was the largest regular hitch.

New in v0.0.13:

- **Much less memory after leaving a world:** the game used to hold on to worlds you had left until you closed it. After playing three worlds in our test, it now holds 45 MB instead of 332.
- **Quicker light and land:** see [Light that's right](#light-thats-right). The game also finds each piece of land two to three times as fast.

New in v0.0.11:

- **Fewer stutters:** sounds and pictures no longer hold the game up the first time they're needed, and new land gets ready faster.
- **No more freezes from running water:** water pouring into a big cave could stop the game for up to half a second.
- **Less wasted memory:** while flying, the game makes about 70% less throwaway memory, so it has less to clean up.

You can change all of it in **Options > Video Settings > Optimization**:

| Setting | What it does |
| --- | --- |
| **Renderer** | Celeritas (fast) or Vanilla (the original way). |
| **Chunk Threads** | Prepares new land in the background. |
| **Cave Culling**, **Entity Culling** | Skip caves, mobs and items that are hidden from view. |
| **FPS Reducer** | Slows the game down to save power while it's in the background, or when you've been away for 5 minutes. |
| **Animations** | Only animate the water, lava and fire you can see. |
| **Item Limit**, **Spawner Mobs** | How many dropped items are drawn, and from how far away you can see the mob spinning in a spawner. |
| **Cached Clouds**, **Cached Items**, **Batched Text** | Draw the same picture with less work. |

**Chunk Lighting**, on the **Lighting** page, switches between Celeritas' smooth lighting and the original one.

Celeritas needs a graphics card with OpenGL 3.3, which most made since about 2010 have. On older ones the game uses the original way by itself.

## A clearer picture

These are all off at first, so the game looks as you know it until you turn them on. You can switch them at any time while playing.

| Setting | What it does |
| --- | --- |
| **Antialiasing** | Smooths jagged edges. **FXAA** and **SMAA** are fast and smooth leaves and grass too. **MSAA Low**, **Medium** and **High** only smooth the edges of blocks and cost more. |
| **Mipmaps** | Keeps distant land from flickering. Trees far away look a little fuller. |
| **Anisotropic** | Keeps the ground sharp where it stretches away from you. Needs Mipmaps. |
| **Gamma** | Makes the whole picture lighter or darker, menus too, if your screen is too dark or too bright. |
| **Low Latency VSync** | Makes the mouse feel quicker while VSync is on. |

Gamma and Low Latency VSync are on the first page of **Options > Video Settings**, and the others are on the **Visuals** page. Blocks up close, the hotbar and menus keep their crisp pixels.

On our computer, at 2560x1440, FXAA, SMAA and Gamma each cost about a tenth of a millisecond per frame or less, and Mipmaps with Anisotropic cost next to nothing. MSAA High is the slowest, at a bit over half a millisecond. Low Latency VSync has only been tested on 60 Hz screens and on simulated faster ones, so if it doesn't feel right on yours, leave it off.

## Settings that explain themselves

**Video Settings** is sorted into pages, such as **Visuals**, **Lighting**, **Environment** and **Optimization**, so nearly everything is one or two clicks away. If you're updating, your settings are kept.

- **Search:** type in the box at the top to find any setting, and change it right there. Other common names work too, such as "fps limit" or "gamma".
- **Descriptions:** rest the mouse on a setting to read what it changes and what each choice means. If a setting is greyed out, it tells you what it needs.
- **Search in Controls:** type what you want to do ("jump") or a key ("space") to find a control.
- **Enchantments:** enchanted books and gear show what each enchantment does. If there are more than three, hold **Shift** to read them.

## Old looks and animations

Some small things felt different in Alpha and Beta, and now you can choose. They only change what you see: mining, fighting and what other players see stay the same.

They're in **Options > Video Settings > Visuals**:

| Setting | What it does |
| --- | --- |
| **Swing Speeds** | How fast your arm swings. It's slower by default, as in Alpha and Beta. You can set it for swords, tools, blocks or any single item, or turn the swing off. For the speed of 1.6.4, choose 6. |
| **Arm Sway** | Whether your hand lags behind when you look around. Off by default. |
| **Collision Bobbing** | Whether the view shifts when you walk but don't get anywhere, such as sneaking at an edge. Off by default. |
| **Vertical Bobbing** | Whether the view tips when you jump and fall. On by default. |
| **Old Tooltips** | Plain, see-through boxes behind item names, instead of the purple border. On by default. |
| **2D Items** | Whether dropped items are flat pictures that always face you. Off by default. |
| **Old Re-equip** | Keeps your hand from dipping when a tool wears down while you mine. Off by default. |
| **Tool Breaking** | Whether a tool breaks with a sound and splinters. On by default. |
| **Show Version** | Shows the version in the top left corner, as in Alpha and Beta. Off by default. |

**Beta Grass Colours** is on the **Environment** page. It gives grass, leaves and vines the rich greens of old versions:

- **Beta** (the default) still differs a little in each biome.
- **Alpha** is one bright green everywhere.
- **Off** has the colours of 1.6.4.

## Extra features

- **Zoom** (settings on the **Visuals** page): hold **C** to zoom in, and turn the mouse wheel to zoom further. Your hand and the crosshair are hidden while you zoom. You can choose another key in **Controls**.
- **Dynamic Lights** (on the **Lighting** page): torches, glowstone and lava buckets light up what's around them while you hold them or when they lie on the ground. So do burning mobs, lit TNT and creepers about to explode, and Blazes glow faintly. A light you carry is a little weaker than one you place. It's only for show: monsters still appear as if the light weren't there. It's on by default in new installations, and needs the Celeritas renderer. If you're updating, your own setting is kept.
- **Smooth Scrolling** (on the **Visuals** page): settings, lists, the chat, the Creative inventory and the hotbar glide when you turn the mouse wheel. You can choose how long each takes, or turn it off.
- **Font** (in **Video Settings**): use any font installed on your computer for the game's text, and adjust its size, spacing, shadow and smoothing. The Minecraft font is the default, and it looks exactly as it always has.

## Commands

1.6.4 had few commands. These are new, or can do more than before:

| What you can do | Command |
| --- | --- |
| Find the nearest village, temple, mineshaft, stronghold, Nether fortress or monolith. Click the place in the answer to get the command that takes you there. | `/locate` |
| Find a biome, up to 16,384 blocks away. | `/locatebiome` |
| Make a mob, a minecart, a boat and more. | `/summon` |
| Place one block, fill an area, or copy one. | `/setblock`, `/fill`, `/clone` |
| Put an item into a hand, an armour slot or a chest. | `/item replace` |
| Hurt something, or seat it on something else. | `/damage`, `/ride` |
| Give or check experience, or move the world's spawn. | `/experience`, `/setworldspawn` |
| Remove or teleport anything, not only players. | `/kill`, `/tp` |

- **Suggestions:** a list opens while you type, and **Tab** fills in the marked word. Turn it off with **Suggest Commands** in **Options > Multiplayer Settings**.
- **Aim at more than players:** `@e` means everything that moves, and `@s` means yourself. `/kill @e[type=item,r=20]` clears away the items lying around you.
- **Floating blocks:** add `strict` to `/setblock`, `/fill` or `/clone`, and sand stays in the air until something disturbs it. That's handy for traps.

They need cheats, as commands always have. [All commands in detail.](docs/commands.md)

**When you open your world to friends**, you can use `/kick`, `/ban` and `/pardon`, and everyone can see who's there with `/list`. With cheats on, you can also make a friend an operator with `/op`. Nobody can kick or ban you from your own world. `/e4mc` looks after [online worlds](#playing-with-friends).

## Smoother single player

Since Minecraft 1.3, single player has run a small server in the background, with its own clock. The two clocks drifted apart, so mobs, dropped items and arrows moved in little jerks and were shown a fraction of a second behind where they really were.

In Obsidian Edition, the game and its server take turns again, as single player did before 1.3:

- Mobs, items and arrows move evenly and are shown exactly where they are.
- When you hit a mob, it's knocked back straight away.
- Mobs no longer jitter when you walk past them.
- If the game gets busy (for example while it makes new land), it doesn't slow down. Blocks you've mined stay mined, and you're not pulled back while walking.

This only applies to single player. Servers and worlds opened to others work as in the original game.

## Riding in multiplayer

In the original game, a horse, boat or pig on a server only moves after the server has answered, so it feels slow and jumpy. Now your own game moves it at once, and the server checks that the move is possible. Minecarts glide more smoothly too.

Both you and the server, or the friend who opened their world, need v0.0.11 or later. If one of you has something older, riding works as it did before.

## Measuring performance

**FPS counter and graph:** turn it on in **Options > Video Settings > Show FPS**. Choose a counter, a graph of how long each frame took, or both. It's off by default.

**Benchmark:** type `/benchmark` in chat to start recording, play for a while, then type it again. The game saves a report in the `benchmarks` folder of your game folder. It shows your average frame rate, how bad the slowest moments were, any stutters and what caused them, and a line for each second. Leaving the world also saves it.

It's handy for comparing settings, or for telling us exactly where the game slowed down. The report includes your graphics card, settings and position in the world, but no names. [More about benchmarks.](docs/benchmarks.md)

## Bugs we've fixed

These bugs are in the original 1.6.4. Mojang fixed most of them in later versions, but never in 1.6.4 itself.

The MC numbers are from Mojang's public bug tracker. You can look any of them up at [bugs.mojang.com](https://bugs.mojang.com). "No report" means we couldn't find one.

### Animals

| What's better now | Bug |
| --- | --- |
| Putting a lead on an animal works from a few blocks away. Before, it could look attached when it wasn't. | MC-14165 |
| Getting on a horse from a few blocks away works, instead of just turning you around. | MC-14518 |
| Feeding animals from a few blocks away works. Before, you could see hearts but get no baby. | MC-15548 |
| Animals calm down a few seconds after being hit. They used to run around in a panic forever. | MC-22927 |
| Foals can take after either parent, and sometimes have new markings. Before, they mostly copied one parent. | MC-28768 |
| Animals and items no longer slip into walls and fences when you reload your world. | MC-2025 |
| Saddling a pig makes a sound. | MC-28405 |
| Swapping a horse's armour makes a sound. | MC-28625 |
| Shearing a mooshroom makes a sound. | MC-29088 |
| Hearts appear when a baby animal is born. | No report |
| Mobs turn their heads smoothly instead of in small jumps. | MC-165038 |
| Mobs in single player are shown where they really are, and no longer jitter when you walk past or hit them. | No report |

### Monsters and villagers

| What's better now | Bug |
| --- | --- |
| Monsters leave you alone in Creative mode, even if you switch to it in the middle of a fight. | MC-2638, MC-4592 |
| Baby zombies drop items and experience, like grown-up ones. | MC-4150 |
| Zombie pigmen created by lightning carry their gold sword. | MC-10257 |
| Desert villagers no longer hide indoors because it's raining somewhere else. | MC-1105 |
| Ghasts puff up before they shoot, so you can see it coming, and slimes wobble smoothly. | MC-165038 |
| You can see the trail an enderman leaves when it teleports, and the puff when a golem or the Wither is built. | No report |
| Coloured items held by monsters, such as spawn eggs and dyed armour, show their real colours instead of white. | MC-1865 |

### Fighting and surviving

| What's better now | Bug |
| --- | --- |
| If you switch to your sword and hit straight away, you do sword damage. Before, the hit counted as the item you held a moment earlier. | MC-28289 |
| Protection armour and the Resistance effect no longer protect you from starving. | MC-944 |
| Extra hearts from armour you're wearing are no longer lost when your world loads. This goes for mobs too. | MC-17876 |
| In single player, a mob you hit is knocked back straight away, and doesn't jump back. | No report |
| Water in a cauldron puts you out if you're on fire. It uses up one level of water. | MC-3871 |

### Building and blocks

| What's better now | Bug |
| --- | --- |
| Breaking and placing at the same moment no longer leaves a block floating in the air. | MC-9686 |
| Carpets burn, like the wool they're made of. | MC-14865 |
| Axes cut wooden slabs quickly, rather than stone ones. | MC-11027 |
| Axes can't break stone slabs in Adventure mode any more. | MC-15688 |
| Using Silk Touch on a glowing redstone lamp gives you a normal lamp. | MC-3973 |
| TNT no longer destroys flowing lava, just as it never destroyed still lava. | MC-30070 |
| Spawn eggs work on lava as well as water. | MC-31031 |
| New fireworks stack with the ones you made earlier. | MC-13565 |
| Blocks you've mined no longer reappear when the game is busy. | No report |
| Sand, gravel and anvils no longer vanish for a moment as they land. | No report |
| In Creative mode, your hand no longer moves when you try to place a block where it can't go. | MC-669 |

### Trees and new land

| What's better now | Bug |
| --- | --- |
| Living trees keep their leaves. Before, big oaks, huge jungle trees, swamp trees, pines and spruces slowly lost some of them. Leaves still fall when you cut a tree down. | No report |
| Pine and swamp trees can grow high up in the mountains, above height 128. | No report |
| Trees in new land no longer miss some of their snow in straight lines. | MC-119599 |
| Plants and flowing water at the edge of the loaded land no longer make the game load the land behind it. | No report |
| Exploring no longer uses up memory and holds up redstone and water. The game was checking every block of sand and gravel in new land to see if it should fall. | No report |

### Getting around

| What's better now | Bug |
| --- | --- |
| Boats glide through lily pads and break them, instead of falling apart themselves. | MC-16435 |
| Nether portals light even if there's extra obsidian next to the frame. | MC-10077 |
| After you go through a portal, other players see you where you really are. Before, you could appear about 50 blocks away. | MC-29424 |
| Players who teleport are visible to others straight away. Before, they could stay invisible until they walked a few blocks. | No report |
| Eyes of Ender stay in your hand in a world without strongholds, instead of leading you to one that isn't there. | MC-131236 |
| Riding a minecart round a corner, your view turns with the cart again. | MC-201 |
| Horses no longer lag behind and jump back when you ride them on a server. The server needs Obsidian Edition too. | MC-14946 |
| Minecart sounds no longer stutter, or start slow and low. | No report |
| Leaving a world no longer loses changes that were still being saved. | MC-10976 |
| Land you return to while it's being saved no longer goes back to how it was before. | MC-107257 |
| An older save can no longer replace a newer one. | No report |
| Teleporting far away no longer drops you into the ground. | No report |
| Teleporting several times in a row no longer makes you drop out of the world. | No report |
| In single player, you're no longer pulled back while walking when the game is busy. | No report |

### Light and graphics

| What's better now | Bug |
| --- | --- |
| Exploring the Nether is much smoother, and there are no more dark patches beside lava and glowstone. Nether worlds you already have are corrected as you visit them. | No report |
| Spruce, birch and jungle logs show their own wood on the ends, instead of oak. | No report |
| Slim (Alex-style) skins have slim arms, without black stripes. | No report |
| Smoke, bubbles and other particles in front of water, ice and portals no longer look as if they're behind them. | No report |
| Water behind a Nether portal or ice no longer vanishes, and neither does a portal behind water. This needs the Celeritas renderer. | No report |
| Lit TNT, blocks in minecarts and wet wolves are no longer black in dark places. | MC-6932, MC-41825, MC-105248 |
| The dark edges of the view fade in gently in dark places. Before, they appeared at once at high frame rates. | No report |
| Closed rooms no longer fill with daylight when their roof is at certain heights, such as 63. | MC-7508 |
| The sun and the moon keep their shape and size when they're near the edge of the screen. | MC-127400 (in part) |
| Arrows stuck in a player no longer change the shading of other things. The Ender Dragon had the same problem. | MC-10135 |
| Water running down into a big cave no longer freezes the game. | No report |
| Smoke shows when lava meets water, and when a redstone torch burns out. | No report |
| Light from lamps reaches into land that was loaded later, instead of stopping at its edge. | MC-116690 |
| Lava in new caves lights up what's around it. | MC-80966 |
| Large roofs high in the air keep the daylight out. | No report |
| You see the right light after many blocks change at once, such as after an explosion. | No report |
| No more black patches of darkness under overhangs and trees, in lakes and in the distance. | No report |
| Movement is smooth at high frame rates. Before, the game timed frames only to the nearest thousandth of a second. | No report |

### Weather and sound

| What's better now | Bug |
| --- | --- |
| You can hear the rain with **Particles** set to **Minimal**. | No report |
| Thunderstorms look properly dark, instead of like ordinary rain. | MC-673 |
| Minecart sounds that had already ended no longer start again when you close the pause menu. | No report |
| Landing from a jump makes one footstep sound instead of two at once. | No report |
| Music discs follow the **Sound** slider all the time. Before, they jumped to the **Music** slider when you changed a volume setting. | MC-29321 |

### Menus and multiplayer

| What's better now | Bug |
| --- | --- |
| Double-clicking a server joins it, instead of sometimes pressing Cancel by accident. | MC-3575 |
| The server list no longer crashes the game when you edit or delete someone's LAN world. Those buttons are now switched off for LAN worlds. | MC-12731 |
| Chat lines that end in bold are no longer bold from the first letter. This goes for other text styles too. | No report |
| Completing a name in chat no longer freezes the game on servers with thousands of players. | No report |
| Menus no longer make your computer work hard for nothing. | MC-11037 |
| Worlds you've left no longer stay in memory. | MC-29277 |
| Banning a newer kind of internet address (IPv6) works. | No report |

### Commands and map making

These matter if you use cheats, run a server or make maps.

| What's better now | Bug |
| --- | --- |
| You can go to bed straight after `/time set night`. | MC-5550 |
| Pressing Tab no longer completes commands you're not allowed to use. It could show the names and addresses of banned players. | No report |
| `/help` with a page that doesn't exist tells you so, instead of "Unknown command". | MC-12769 |
| A typing mistake in `/weather` no longer changes the weather's timing. | MC-12913 |
| Breeding gives no experience when the `doMobLoot` rule is off. | MC-28400 |
| Nether portals don't create zombie pigmen when the `doMobSpawning` rule is off. | MC-4973 |
| The wither can't destroy command blocks, with its blue skulls or with its body. | MC-29279 |

Want the technical details? See [Vanilla bug fixes](docs/bug-fixes.md). The [changelog](docs/CHANGELOG.md) lists every change in every version.

## Good to know

- **Your worlds:** worlds from normal 1.6.4 and older versions of Obsidian Edition should open as usual. This is still an early version, so back up any world you care about.
- **Multiplayer:** you can join normal 1.6.4 servers, and friends with normal 1.6.4 can join you on your local network. [Online worlds](#playing-with-friends) need Obsidian Edition on both sides. Many of the fixes run on the computer that hosts the game, so you won't get all of them on a normal 1.6.4 server. Smoother single player is for single player only.
- **Modern skins:** the game shows them without their outer clothing layers, because 1.6.4 can't draw those. Hats are shown.
- **Windows and Mac:** Obsidian Edition has only been tested on Linux so far. It should work on the others too.

## Installing

We can't give you a finished game to download, because it would contain Mojang's work. Instead, this project includes a small program called the **player script**.
It takes your own copy of Minecraft 1.6.4, adds our changes, and puts the result in Prism Launcher for you.

Your normal Minecraft, your other Prism instances and their worlds are not changed.

You only need to do steps 1 to 4 once.

### Step 1: Install Prism Launcher

Prism Launcher is a free program for running different versions of Minecraft.

1. Download it from [prismlauncher.org](https://prismlauncher.org) and install it.
2. Open it and sign in with the Microsoft account that owns your copy of Minecraft.

### Step 2: Get Minecraft 1.6.4

1. In Prism, click **Add Instance**.
2. Choose version **1.6.4** from the list and click **OK**. Leave the mod loader set to **None**.
3. Select the new instance and click **Launch**.
4. When you see the Minecraft main menu, close the game.

This downloads the official files that the player script needs.

### Step 3: Install Java 8

You need the **JDK** version of Java 8. The Java that Prism installs for itself isn't enough.

1. Go to [adoptium.net/temurin/releases/?version=8](https://adoptium.net/temurin/releases/?version=8).
2. Choose your operating system, and make sure the package type is **JDK**, not JRE.
3. Install it:
   - **Windows:** download the `.msi` file, open it and follow the steps.
   - **Mac:** download the `.pkg` file, open it and follow the steps.
   - **Linux:** download the `.tar.gz` file. In your home folder, create a folder called `.jdks` and extract the file into it.

### Step 4: Install Python

- **Windows:** download Python from [python.org/downloads](https://www.python.org/downloads/) and install it. If the installer offers **Add python.exe to PATH**, tick it.
- **Mac:** download Python from [python.org/downloads](https://www.python.org/downloads/) and install it.
- **Linux:** you almost certainly have it already.

### Step 5: Download Obsidian Edition

1. On this project's main page, click the green **Code** button, then **Download ZIP**.
2. Extract the ZIP file. On Windows, right-click it and choose **Extract All**.
3. Open the extracted folder. You're in the right place if you can see a folder called `player`.

### Step 6: Run the player script

First, open a terminal (a window for typing commands) in that folder:

- **Windows:** click the address bar at the top of the folder window, type `cmd` and press Enter.
- **Mac:** open the **Terminal** app, type `cd` and a space, drag the folder into the window and press Enter.
- **Linux:** right-click an empty space in the folder and choose **Open Terminal Here** or similar.

Then copy in the command for your computer and press Enter.

**Windows:**

```
py player\build_obsidian.py
```

**Mac and Linux:**

```
python3 player/build_obsidian.py
```

It usually takes about a minute and needs an internet connection. When it has worked, you'll see a line starting with **Done.**

### Step 7: Play

1. Close Prism Launcher and open it again.
2. Select **Minecraft Obsidian Edition** and click **Launch**.

You should see "Minecraft: Obsidian Edition v0.0.18" in the bottom left of the main menu.

## Updating

Already playing an older version of Obsidian Edition?

1. Back up any worlds you care about.
2. Close Minecraft.
3. Repeat steps 5 to 7 with the new version.

Your worlds and settings are kept.

## Removing it

In Prism, right-click **Minecraft Obsidian Edition** and choose **Delete**. **This also deletes the worlds you made in it.**

## If something goes wrong

The player script normally tells you what's wrong and how to fix it. These are the most likely problems:

| What you see | What to do |
| --- | --- |
| `python3` or `py` is not found | Repeat step 4, then open a new terminal. |
| `can't open file` | The terminal is in the wrong folder. Repeat step 6 from the folder that contains `player`. |
| "Prism Launcher was not found" | Open Prism once. If that doesn't help, see [Pointing to files yourself](player/README.md#pointing-to-files-yourself). |
| "More than one Prism Launcher was found" | See [Pointing to files yourself](player/README.md#pointing-to-files-yourself). |
| "No official Minecraft 1.6.4 jar was found", or a message about launching a plain 1.6.4 instance | Repeat step 2. Make sure you launch the game, not just create the instance. |
| "A Java 8 development kit (JDK) is needed" | Repeat step 3, and check that you chose **JDK** and version **8**. |
| "The download failed" | Check your internet connection and try again. |
| "did not decompile as expected" | Run the same command again. |

## Please don't share the finished game

The finished game contains Mojang's work, so please don't upload it or send it to others. Share this project instead, so they can build it from their own copy.

## SPECIAL THANKS

Obsidian Edition builds on the work of others. Please give their projects a visit!

These projects keep old Minecraft versions alive and running well:

- **[Angelica](https://github.com/GTNewHorizons/Angelica)** by the GT New Horizons team and its contributors. This performance mod for Minecraft 1.7.10 is where the faster rendering, dynamic lights, zoom and font features come from. We brought them over to 1.6.4 under its licence, the LGPL-3.0.
- **[Minecraft: Silver Edition](https://github.com/phoenixinflames/Minecraft-Silver-Edition)** by phoenixinflames. It was our main reference for fixing old bugs, and our coloured light, with its colours, is based on its version. Riding in multiplayer is adapted from it too, as are antialiasing, mipmaps, gamma and Low Latency VSync, and most of our [new commands](#commands), their suggestions and the moderation of opened worlds follow its example. So do our Beta grass colours, the cloud height, the Very Far render distance, the ores, plants and mixed biomes of our Beta worlds, and the monoliths of our Alpha worlds. It showed how a game as old as 1.6.4 can use e4mc's relays. It also inspired our FPS counter, benchmark, smoother single player, faster land loading, sorted settings and many of the fixes for stutters.
- **[Moderner Beta](https://codeberg.org/Nostalgica-Reverie/moderner-beta)** by BlueStaggo and B3spectacled. The hills, climate and caves of our [Beta and Alpha worlds](#old-worlds-and-world-options) follow this mod, which brings back the land of old versions. We wrote our own code to make the same land. It's under the MIT licence.
- **[VintageFix](https://github.com/embeddedt/VintageFix)** by embeddedt, who also made Celeritas. This performance mod for Minecraft 1.12.2 showed us how to fix the black TNT, minecarts and wet wolves, the shading around arrows and the dragon, and the chat freeze. Studying it also led us to the memory savings. It's under the LGPL-3.0.
- **[ArchaicFix](https://github.com/embeddedt/ArchaicFix)** by embeddedt. This mod with fixes for Minecraft 1.7.10 brought us the new light engine, the numbered world names and the search for leftover worlds in memory. It's under the LGPL-3.0.
- **[FoamFix](https://github.com/asiekierka/FoamFix)** by Adrian "asie" Siekierka and its contributors. This mod for saving memory gave us the ideas for keeping moving textures on the graphics card, sharing what's held in memory many times, quicker hoppers, and not loading land beyond the edge. The fix for sounds after a pause came to it from Forkage by immibis. We wrote our own code. FoamFix is under the LGPL-3.0, and its version for Minecraft 1.7.10 under the MIT licence.
- **[C2ME](https://github.com/RelativityMC/C2ME-fabric)** by ishland and the RelativityMC team. This mod for much later versions gave us the ideas for preparing land on other processor threads and reading saved land ahead of time. We wrote our own code. It's under the LGPL-3.0.
- **[Generator Accelerator](https://github.com/DenisMasterHerobrine/GeneratorAccelerator)** by DenisMasterHerobrine. This mod for much later versions gave us the ideas for quicker ore veins, caves and structures. We wrote our own code and used none of the mod's, which is under the PolyForm Shield licence.
- **[Phosphor](https://www.curseforge.com/minecraft/mc-mods/phosphor-forge)** by JellySquid, who also made Sodium. ArchaicFix's light engine, and so [ours](#light-thats-right), is based on this mod.

Playing with friends:

- **[e4mc](https://github.com/vgskye/e4mc-minecraft-architectury)** by Skye. Our [online worlds](#playing-with-friends) use its free relays, and how the game talks to them follows this mod. It's under the MIT licence. Thank you for running this service for everyone!
- **[e4mc Retro](https://github.com/xhyrom/e4mc-retro)** by xhyrom. This version for old Minecraft helped us understand how it all works. We used none of its code. It's under the Apache License 2.0.
- **[Netty](https://netty.io)** by The Netty Project makes the connection to the relays. It's under the Apache License 2.0.

Old looks, commands and clearer menus:

- **[OSECA](https://github.com/Adrenix/OSECA)** (Old Sound, Eye Candy & Animations) by Adrenix. Our [old looks and animations](#old-looks-and-animations) are based on this mod, which brings the feel of Alpha and Beta to newer versions. It's under the Minecraft Mod Public License, so this part must always stay free of charge.
- **[Smooth Scrolling](https://github.com/Leclowndu93150/Smooth-Scrolling)** by Leclowndu93150. What glides and how it feels, down to the hotbar frame that leaves at one end and comes in at the other, follows this mod. We wrote our own code.
- **[BiomeSpy](https://github.com/MoePus/BiomeSpy)** by MoePus. Its idea of looking at a coarse map first makes `/locatebiome` so quick. We wrote our own code.
- **[Controlling](https://github.com/jaredlll08/Controlling)** by Jared. The search in Controls comes from this mod.
- **[Enchantment Descriptions](https://github.com/Darkhax-Minecraft/Enchantment-Descriptions)** by Darkhax. The idea of explaining enchantments right on the item is from this mod. We wrote our own texts.

Snow and files from other versions:

- **[Snow! Real Magic!](https://github.com/Snownee/SnowRealMagic)** by Snownee. How [our snow](#better-snow) lies, piles up, falls, melts and feels follows this mod. We wrote our own code and use none of its pictures. It's under the MIT licence.
- **[Snow Under Trees](https://github.com/bl4ckscor3/SnowUnderTrees)** by bl4ckscor3. Snow below leaves follows this mod. It's under the MIT licence.
- **[Simple Snowy Fix](https://github.com/KostromDan/Simple-Snowy-Fix)** by KostromDan. It showed us how to give every new tree its snow. It's under the LGPL-3.0.
- **[TX Loader](https://github.com/glowredman/TX-Loader)** by glowredman. The idea of using Mojang's files from other versions without including them is from this mod. Nothing in the game uses it yet. It's under the LGPL-3.0.

And three projects that make the dark worth looking at, which our [night and darkness](#night-and-darkness) are based on:

- **[Realistic Dark](https://modrinth.com/shader/realistic-dark)** by dairycultist. This shader shows darkness the way real eyes see it. The blur, the grain and the colour eigengrau come from its ideas.
- **[More Darkness](https://github.com/payangar-dev/more-darkness)** by Payangar. This mod is where the pitch black caves, nights that follow the moon, murky water and eyes that adapt come from.
- **[Stellar View](https://github.com/Povstalec/StellarView)** by Povstalec. The moon's journey around the world, the coloured stars and the Milky Way are based on this mod.

The moon that keeps its shape follows an idea from **[Distortion-Free Wide-Angle Portraits on Camera Phones](https://research.google/pubs/distortion-free-wide-angle-portrait-on-camera-phone/)** by YiChang Shih, Wei-Sheng Lai and Chia-Kai Liang: correct the one thing that looks wrong, and leave everything around it alone.

Angelica itself stands on the shoulders of others. Thank you also to the people behind [Celeritas](https://git.taumc.org/embeddedt/celeritas), Embeddium and Sodium (the new way of drawing the land), FalseTweaks, LambDynamicLights and DynamicLightsReforged.

The full credits and licences are in [Code ported from Angelica](docs/licences/ANGELICA.md), [Code ported from Minecraft: Silver Edition](docs/licences/SILVER.md), [Night sky, darkness and eyes](docs/licences/NIGHT.md), [Changes based on VintageFix](docs/licences/VINTAGEFIX.md), [Changes based on ArchaicFix and Phosphor](docs/licences/ARCHAICFIX.md), [Changes based on FoamFix](docs/licences/FOAMFIX.md), [Online worlds](docs/licences/E4MC.md), [Beta and Alpha worlds](docs/licences/MODERNER-BETA.md), [Snow](docs/licences/SNOW-REAL-MAGIC.md), [Snow under trees](docs/licences/SNOW-UNDER-TREES.md), [Snow on new trees](docs/licences/SIMPLE-SNOWY-FIX.md), [Files from other versions](docs/licences/TX-LOADER.md), [Old looks and animations](docs/licences/OSECA.md), [Smooth scrolling](docs/licences/SMOOTH-SCROLLING.md) and [Settings menus](docs/licences/MENUS.md).

## AI-generated content

Much of this project's code and documentation, including this page, was written with the help of an AI assistant (Claude, by Anthropic). A person directs the project and playtests it.

---

Obsidian Edition is an unofficial fan project. It is not made, approved or supported by Mojang or Microsoft.
