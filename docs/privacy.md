# Privacy: what the game logs, saves and sends

From v0.0.3, Obsidian Edition does not write session tokens or personal details to its logs, console output or crash reports.
It also sends no usage statistics to Mojang. See [Telemetry](#telemetry).

A session token is the temporary key that proves a player is logged in. Anyone who has it could act as that player until it expires.
The original 1.6.4 writes it to `output-client.log` on every start.

## How it works

There are two layers:

1. **Removed at the source.** The code that wrote personal details no longer does.
2. **`PrivacyFilter` as a safety net.** Log files, console output and crash reports pass through `PrivacyFilter.clean`.

| Removed | Shown instead |
| --- | --- |
| Session tokens, in plain or web address form | `[session-token-removed]` |
| Names of the player and of other players seen in the session | `[player]` |
| IP addresses, and host names attached to them | `[address]` |
| Addresses of online worlds (`….e4mc.link`) | `[address]` |
| Home folder path | `~` |
| User names in other folder paths | `[user]` |

## Changes by class

| Class | Change |
| --- | --- |
| `PrivacyFilter` | New. Cleans text, and wraps the console streams |
| `Main` | Turns on console filtering first; no longer prints unknown launch arguments, only how many there were |
| `Session`, `EntityPlayer` | Tell the filter which token and player names to remove |
| `LogFormatter`, `CrashReport` | Pass their finished text through the filter |
| `Minecraft` | No longer logs the username and session ID at startup |
| `NetClientHandler` | Cleans the login error shown on the "Disconnected" screen, which could include the token |
| `GuiNewChat`, `MinecraftServer.sendChatToPlayer` | No longer log chat |
| `GuiConnecting` | No longer logs the server address |
| `ServerConfigurationManager`, `NetLoginHandler` | No longer log player names and IP addresses when players join or fail to join |
| `GameSettings` | No longer saves the last Direct Connect address to `options.txt` |
| `StatsSyncher`, `StatFileWriter` | Statistics files no longer contain the username or use it in the file name |

Statistics files are named with a code calculated from the username, so each account keeps its own statistics.
The code is not readable, but someone who already knows a username could calculate it and check for a match.
Existing files are renamed automatically.

## Still saved, because the game needs it

- **World saves:** `players/<username>.dat` holds each player's inventory and position. Signs, written books, tamed animals and player heads can also hold names.
- **Server list:** `servers.dat` holds the servers a player chooses to save.

World names, resource pack names, seeds and coordinates can still appear in logs and crash reports.

- **Benchmark reports** (from v0.0.6, only when you type `/benchmark`): the Java version, operating system name, CPU thread count, memory, graphics card name, window size, video settings, and the player's position each second. No names, folders or addresses. Check a report before sharing it if the position matters to you. See [Benchmarks](benchmarks.md).

## Outside the game's control

- The launcher keeps its own account files and logs.
- If Java itself crashes, it can write an `hs_err_pid*.log` file that includes system details. Do not share those publicly.
- Versions before v0.0.3 still log the token. This includes rolling back with `install_prism.sh --rollback`.

## Telemetry

The original 1.6.4 has a usage reporter called the "snooper". It sent system, graphics and world details with a random ID to `snoop.minecraft.net`, once for the game and once for the built-in singleplayer server.
It is removed, not just switched off, so there is no setting that can turn it back on.

| Class | Change |
| --- | --- |
| `PlayerUsageSnooper`, `PlayerUsageSnooperThread`, `IPlayerUsage` | Deleted. These collected and sent the data |
| `GuiSnooper`, `GuiSnooperList` | Deleted. This was the "Snooper Settings" screen |
| `Minecraft`, `MinecraftServer`, `IntegratedServer`, `DedicatedServer` | No longer collect data or start the snooper |
| `GameSettings`, `EnumOptions`, `EnumOptionsHelper` | `snooperEnabled` option removed. An old `snooperEnabled` line in `options.txt` is ignored, and disappears at the next save |
| `GuiOptions` | "Snooper Settings" button removed, "Resource Packs" button centred |
| `RunnableTitleScreen` | Deleted. At every start it asked Mojang whether Realms was available, sending the username and session token |
| `GuiMainMenu` | No longer runs that Realms check, so the Realms button never appears |

## Still contacts Mojang

These are game features, not telemetry:

- **Skins and capes** are looked up by player name through Mojang's public profile service. The token is not sent. See [Skins and capes](skins.md).
- **Online login** sends the token to `sessionserver.mojang.com`, which it needs to join online servers and online worlds. From v0.0.18 this is always encrypted (https). The original used unencrypted http.
- **Hosting an online world** asks the same service whether each guest's account is theirs. It sends the guest's name and a one-time code, not their address.

Sounds and other assets of 1.6.4 are downloaded by Prism, not by the game.

### Files from other versions

`VersionAssets` can download Mojang's files from other versions of the game. **Its list is empty for now, so it makes no connection.**
Once a feature needs a file, the game asks for it once, and never again while it is there. It works like this:

- It is a plain request for a few bytes at a fixed address, over https. It is the same for every player.
- All it holds: the address, which bytes, `User-Agent: Java` without a version, `Accept: */*`, and `Cache-Control` and `Pragma: no-cache`.
- No name, account, token, cookie or number of any kind, and nothing about the computer, the world or this project.
- Only `resources.download.minecraft.net`, `piston-data.mojang.com` and `launcher.mojang.com` are ever asked. An answer can't send the game to another address.
- Nothing is reported back, and a failed download is logged without its address or reason.

As with every download, and with skins, Mojang's server sees the internet address (IP) the request comes from. Only a proxy or VPN can hide that.
The developer's tool `scripts/version_assets.py` sends the same kind of request. It also asks `piston-meta.mojang.com` for the public lists of versions.

## Online worlds

From v0.0.18, **Play with Friends** can open a world to friends over the internet through [e4mc](licences/E4MC.md)'s free relays. Nothing connects to e4mc unless you open a world this way or join one.

| Who | Learns | Does not learn |
| --- | --- | --- |
| The other player | Your player name, and what you do and write in the world | Your internet address |
| e4mc's relay | Both players' internet addresses, the world's random address, when and how much data passes | Names, chat, the world's name or content, login tokens |
| Someone who finds the address | That an Obsidian Edition world is there, and how many are playing | The host's name, the world's name. They can't come in unless the host lets them |
| The local network | Nothing: no port is opened and nothing is announced | |

- **Encryption:** everything after the first greeting is encrypted between the two games. Mojang's account check covers the keys, so if anyone in between replaced them, the guest is not let in.
- **Accounts:** guests must prove to Mojang that their account is theirs. Nobody can use a friend's name.
- **Ask Before Joining** (on unless you turn it off): the host decides about each new player. The answer counts until the world is closed and isn't saved.
- **The address** is new each time, hidden until you ask for it, not written to logs, and gone when the world is closed.
- **Before a guest is let in**, the game accepts only the few kinds of messages that logging in needs.
- **Limits:** the relay always sees the internet address of both players, as every website does; only a VPN hides that. A relay that was itself tampered with could learn the name of a guest who tries to join, but not their token, and that guest would not get in. Links that other players write in chat lead wherever they say, and opening one shows your internet address to that site.

## For future changes

- Online worlds: nothing about the player, computer or world may go to the relay unencrypted. The private test `run_online.sh` records what the relay sees and searches it.
- Do not log names, addresses, chat or tokens. The filter is a backup, not a replacement for this.
- Log through `ILogAgent`. New code that writes its own files must call `PrivacyFilter.clean` itself.
- A future dedicated server would need a console reply that does not go through `MinecraftServer.sendChatToPlayer`, which no longer logs.
