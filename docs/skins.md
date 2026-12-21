# Skins and capes

How the game finds player skins, and what to expect from modern ones.

## Why this changed

The original 1.6.4 downloads skins from `skins.minecraft.net`. Mojang has retired that address, so every player looked like Steve.
From v0.0.3, the game uses Mojang's current public service instead.

## How it works

1. Ask `api.mojang.com` for the account ID that matches the player name.
2. Ask `sessionserver.mojang.com` for that account's public profile, which lists its skin and cape.
3. Download the images from `textures.minecraft.net`.

Only the player name and public account ID are sent, over https. The session token is never sent.

| Class | Change |
| --- | --- |
| `SkinLookup` | New. Turns the old skin or cape address into the current one |
| `ThreadDownloadImageDataINNER1` | Asks `SkinLookup` for the address before downloading, and notes whether the skin is slim |
| `ModelSlimPlayer`, `RenderPlayer` | From v0.0.7: players with a slim ("Alex") skin get 3-pixel arms |

- Each player is looked up once per game session, shared between skin, cape and player head. A changed skin appears after restarting the game.
- If the service cannot be reached, or the player has no account, the player looks like Steve. Restart the game to try again.
- Images are only accepted from `textures.minecraft.net`.

## Known limits

1.6.4 only understands the older 64x32 skin layout. With a modern 64x64 skin:

- Jacket, sleeve and trouser layers are not shown. The hat layer is.
- The left arm and leg mirror the right ones.

Fixing these means changing the player model.
