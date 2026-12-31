# Commands

Commands added or extended in v0.0.14. They need cheats, and work in the chat, in command blocks and on servers. Names are
those of later versions (`stone`, `diamond_sword`, `iron_golem`, with or without `minecraft:`) or the numbers of 1.6.4. The
chat takes at most 100 characters.

## Suggestions while typing
A list opens above the chat. **Tab** takes the marked word, and again takes the next one; the **arrow keys**, the **mouse** and
the **wheel** choose; **Esc** closes the list. If there is nothing to choose, it shows how the command is written. It can be
turned off in Options > Multiplayer Settings > Suggest Commands, and works on other 1.6.4 servers too, as it asks them the way
Tab always did.

## Who is meant
| | |
| --- | --- |
| `@p` `@r` `@a` | nearest, random, all players (as before) |
| `@s` | whoever runs the command (not a command block) |
| `@e` | everything that isn't a block: mobs, items, minecarts, players |

`@e` takes `type`, `name` (with `!` for all others), `r` and `rm` (farthest, nearest), `c` (how many; negative: the farthest) and
`x`, `y`, `z`. Example: `/kill @e[type=item,r=20]`.

## The commands
| Command | What it does |
| --- | --- |
| `/summon <entity> [x y z]` | Makes a mob, minecart, boat, lit TNT and so on |
| `/kill [target]` | Without a target: yourself, as before |
| `/tp`, `/teleport` | Moves everything, to land that isn't loaded as well |
| `/time query <daytime\|day\|gametime>` | |
| `/locate <structure>` | `village`, `temple` (or `desert_temple`, `jungle_temple`, `witch_hut`), `mineshaft`, `stronghold`, `fortress`, and `monolith` in Alpha 1.1.2 worlds. Click the place in the answer to get the `/tp` for it |
| `/locatebiome <biome>` | Up to 16384 blocks away |
| `/item replace entity <target> <slot> with <item> [count] [data]` | `weapon`, `armor.head`, `hotbar.0`, `inventory.0` … |
| `/item replace block <x y z> container.<n> with <item> [count] [data]` | |
| `/damage <target> <amount> [type] [by <entity>]` | |
| `/ride <target> mount <vehicle>`, `/ride <target> dismount` | |
| `/experience add\|set\|query` | `/xp` stays as it was |
| `/setblock <x y z> <block> [data] [mode]` | `replace`, `keep`, `destroy`, `strict` |
| `/fill <from> <to> <block> [data] [mode]` | The same, and `outline`, `hollow`, `replace <block>`. At most 32768 blocks |
| `/clone <from> <to> <place> [replace\|masked] [normal\|force\|move] [strict]` | Copies chests with what is in them |
| `/setworldspawn [x y z]` | Overworld only |

**strict** places blocks without telling the blocks around them. Sand stays in the air, and so do pressure plates on it, until
something next to them changes or somebody steps on the plate:

```
/fill ~-2 20 ~-2 ~2 20 ~2 sand strict
/fill ~-2 21 ~-2 ~2 21 ~2 stone_pressure_plate strict
```

## Worlds opened to others
| Who | Commands |
| --- | --- |
| Everyone | `/list` |
| The host, and operators | `/kick`, `/ban`, `/pardon`, `/banlist` |
| The host | `/ban-ip`, `/pardon-ip`, `/e4mc`, and with cheats `/op`, `/deop` |

`/e4mc` looks after an online world (Play with Friends) and needs no cheats:

| Command | What it does |
| --- | --- |
| `/e4mc accept [player]`, `/e4mc decline [player]` | Lets a waiting player in, or not, until the world is closed |
| `/e4mc copy` | Copies the address |
| `/e4mc status` | Whether the world is online |
| `/e4mc retry` | Tries to put the world online again |
| `/e4mc stop` | Closes the world to others |

Guests of an online world have no address, so `/ban-ip` doesn't work on them; `/ban` does, by their account's name.

"Allow Cheats: ON" gives guests the other commands, but doesn't make them moderators. Nobody can act on the host, and only the
host on operators. Operators last until the world is closed; bans are kept in the game's folder, for all of its worlds. Dedicated
servers keep their own rules.

All of this is in `Moderation`. Another way of opening a world, such as a tunnel, calls `Moderation.opened(server)` and gives each
player's address in `INetworkManager.getRemoteAddress`. Without real addresses, everybody seems to come from this computer, so
such an address can't be banned.

## How fast
Measured on the development computer:

- `/locatebiome` in Beta 1.7.3 worlds asks the climate for one place in 8 blocks, then closer by. At most 45 ms, or 365 ms with
  large biomes, spread over ticks.
  Slivers of a biome narrower than that can be missed. Beta's own biomes are only found in these worlds.
- `/locatebiome`: about 2 ms on average, 20 ms with Large Biomes. Testing point by point took 373 ms and missed 4 of 63. It rules
  places out on the coarse map that 1.6.4 makes its biomes from, an idea from [BiomeSpy](https://github.com/MoePus/BiomeSpy)
  by MoePus (none of its code is used). Long searches go on in later ticks, so the world never stands still.
- `/locate`: under 1 ms, up to 16 the first time. It asks the structure's own rules and makes no land, so worlds stay the same.
- `/fill` with 32768 blocks: 2 to 16 ms, and 4 to 32 with the light.
