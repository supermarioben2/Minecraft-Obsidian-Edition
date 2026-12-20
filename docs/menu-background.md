# Menu background

From v0.0.4, players can choose which block is shown behind the menus. The default is obsidian instead of dirt.

## Using it

**Options > Video Settings > Menu Background...**

- Type in the search box to filter by name. Words can be in any order, so "planks oak" finds Oak Wood Planks.
- Click a block to use it. The screen itself is a live preview, and the choice is saved straight away.
- **Reset to Default** goes back to obsidian.

It applies everywhere the game used dirt: menus, lists, loading screens and the end credits.
The title screen keeps its panorama, and most menus opened inside a world keep their see-through background.

## Block size

Each block is drawn 16 GUI pixels wide, the same as an item icon, so it follows the **GUI Scale** setting on any display.
The original game used 32 in menus and 64 in the credits, which looked very large on big screens.
To change it, edit `MenuBackground.BLOCK_SIZE`.

## Scrolling lists

Lists such as worlds, servers, resource packs, languages and statistics show their entries in a see-through black box.
The blocks behind stay still and line up with the rest of the screen. In the original game, each list had its own background that scrolled with it.

`MenuBackground.drawList` draws this for every list. A new list that extends `GuiSlot` gets it automatically, and can change the width of the box with `getBoxLeft` and `getBoxRight`.

## Which blocks are offered

92 blocks. The list is built from the game's own blocks, so new Obsidian Edition blocks that meet the rules appear automatically.

| Rule | Leaves out, for example |
| --- | --- |
| In the creative menu | Lit redstone ore, mushroom blocks, command block |
| Full, solid block | Glass, ice, water, lava, plants, stairs, fences, pistons |
| Does not store data (no tile entity) | Furnace, dispenser, dropper, jukebox, note block |
| Not leaves or a slab | All leaves, single and double slabs |
| Texture not already listed | Monster eggs, jack o'lantern (its sides match the pumpkin) |

Blocks with several textures use their side. Grass Block and Mycelium use their top, because their sides are mostly dirt.

## If something goes wrong

- If the saved block is unknown, or its texture is missing or damaged, the game switches the setting to obsidian and logs a warning.
- If obsidian cannot be loaded either, the background is a plain dark purple. The game keeps running.
- If a resource pack animates a block, only the first frame is used.

## How it works

| Class | Change |
| --- | --- |
| `MenuBackground` | New. Builds the list of blocks, and applies and saves a choice |
| `MenuBackgroundTexture` | New. Loads the chosen block's texture, with the fallbacks above |
| `GuiMenuBackground`, `GuiMenuBackgroundSlot` | New. The picker screen and its list |
| `GameSettings` | New `menuBackground` option, saved in `options.txt` as a texture name such as `obsidian` |
| `GuiVideoSettings` | New button. "Done" is now half width to make room |
| `Minecraft` | Registers the new texture at startup |
| `GuiScreen`, `GuiSlot`, `GuiWinGame`, `LoadingScreenRenderer`, `SelectionListBase`, `GuiScreenSelectLocation` | Use the shared block size |
| `GuiSlot`, `GuiScreenSelectLocation`, `SelectionListBase` | Lists use the shared see-through box instead of their own scrolling background and edge shadows |

Every screen already drew the same texture, `Gui.optionsBackground`. The new texture is registered in its place, so those screens only needed the new block size.

Menus draw the background at a quarter of its brightness or less. Very dark blocks, such as obsidian and coal, are brightened first so their pattern stays visible.

## Known limits

- The new button and screen text is in English only. Block names and search use the game's language.
- A resource pack that replaces `options_background.png` no longer changes the background. Its block textures do.
