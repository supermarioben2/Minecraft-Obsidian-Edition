# Files from other versions

New features can use Mojang's own textures and sounds from any other version, older or newer. They are never part of this project:
each player's game downloads them from Mojang. For now the list is empty, so nothing is downloaded.

## Adding a file

```bash
scripts/version_assets.py find 1.12.2 andesite
scripts/version_assets.py add 1.12.2 assets/minecraft/textures/blocks/stone_andesite.png textures/blocks/stone_andesite.png
```

- The last name is the one the game uses. It can be a new one, or one the game already has, which replaces it.
- Versions before 1.5 keep all blocks in one picture. `--cut x,y,width,height` takes a part of it:
  `add b1.7.3 terrain.png textures/blocks/old_stone.png --cut 16,0,16,16`
- Sounds and languages have names like `minecraft/sounds/dig/stone1.ogg`; `find` lists them too.
- Resource packs can replace these files like any other. `--force` puts one above them.
- `list` and `remove <name>` do what they say.

The tool writes `obsidian/version_assets.json`: addresses, places, sizes and fingerprints, none of the files. What it downloads itself
stays in `work/version-assets`, which Git ignores.

**A feature must still work without its files**, for players without internet at the first start. They arrive in the background, and
the game then loads its textures once more. After that they are in `version-assets` in the game's folder.

## What it does differently from TX Loader

| TX Loader | Here |
| --- | --- |
| Asks for the list of all versions at every start | Never asks: everything is worked out when a file is added |
| Downloads a whole version (10 MB and more) for one texture | Downloads only the bytes of that file, often less than 1 KB |
| Keeps the game waiting while it downloads | In the background |
| Looks for other versions in the home folder | Looks at nothing outside the game's folder |
| Uses what it gets | Checks each file's SHA-1 fingerprint when it arrives and at every start |

What is sent is in [privacy.md](privacy.md#files-from-other-versions).
