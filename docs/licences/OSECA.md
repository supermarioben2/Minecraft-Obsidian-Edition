# Old looks and animations

These features are based on [OSECA](https://github.com/Adrenix/OSECA) (Old Sound, Eye Candy & Animations, also called Old Swing) by Adrenix, under the Minecraft Mod Public License 2.0.3 below. We used its 1.12.2 and 1.18 versions. OSECA changes newer versions of the game through a mod loader; our code does the same inside the 1.6.4 classes.

The licence lets anyone share a changed version if it is free of charge, credits the author and keeps to the same licence. This part of Obsidian Edition must therefore never be sold.

| Feature | In OSECA | Our files |
|---|---|---|
| Swing speeds by kind of item, single item and potion effect | `MixinInjector.Swing`, `LivingEntityMixin`, `CustomSwings`, `ClientConfig.Swings`, `CustomizeScreen` | `SwingSpeeds`, `GuiSwingSpeeds`, `EntityPlayerSP`, `ItemRenderer` |
| Arm Sway | `ItemInHandRendererMixin` | `ItemRenderer` |
| Collision Bobbing | `PlayerMixin.onAiBobbing` | `EntityPlayer`, `EntityPlayerSP` |
| Vertical Bobbing | `GameRendererMixin`, `PlayerMixin.onAiStep` | `EntityRenderer` |
| Old Tooltips | `ScreenMixin` | `TooltipBox`, `GuiContainer`, `GuiSearchableOptions` |
| 2D Items | `ItemEntityRendererMixin`, `RenderEntityItemMixin` | `RenderItem.renderFlatItem` |
| Old Re-equip | `ItemInHandRendererMixin.onTick`, `ItemRendererMixin.onReequipMain` | `ItemRenderer.updateEquippedItem` |
| Tool Breaking | `LivingEntityMixin.onBreakItem`, `EntityLivingBaseMixin` | `EntityLivingBase.renderBrokenItemStack`, `NetClientHandler.handleLevelSound` |
| Show Version | `GuiFabricMixin`, `CandyEvents.renderOverlay` | `GuiIngame` |

What 1.6.4 already has, so that nothing had to be added:

- **Button hovering:** the buttons in OSECA's picture are the same as those of 1.6.4, pixel by pixel, with the same yellow text.
- **Durability bar colours:** the same formula.
- **Item holding:** OSECA moves the pose of newer versions closer to the old one. 1.6.4 still has the old one, so moving it would take it further away.
- **Vertical bobbing:** 1.6.4 has it with the same formula. Only its setting is new.
- **Item dropping:** newer versions swing the arm when an item is dropped. 1.6.4 doesn't.
- **Smooth sneaking:** newer versions let the view glide down. In 1.6.4 it drops by 0.08 blocks within one tick, and 60% of the way back up is done after one tick too. OSECA's own 1.12.2 version leaves this feature out as well.
- **Re-equipping on a slot change:** 1.6.4 already dips the hand every time, even for the same kind of item. Only the dip caused by wear is left out by Old Re-equip.

Different from OSECA: flat items are drawn as 1.6.4 does it with Fast graphics, instead of pressing the thick ones flat, which avoids the uneven light and odd shine OSECA names as known problems. a swing that is turned off stays off with Haste and Mining Fatigue, Haste never makes a swing shorter than one tick, and all speeds are in one screen with a search box. None of OSECA's pictures, sounds or other asset files are included.

## Minecraft Mod Public License

Unless otherwise stated, this license applies to all directories, files, and assets across all versions/branches.

Minecraft Mod Public License

Version 2.0.3

0. Definitions

**Game**: Computer software which provides diversion or amusement. Often a form of play. 

**Mod**: Software which modifies the Game, in any form (source, compiled binary, etc).

**Asset**: Graphic, audio, data file, or other medium used by the Mod.

**User**: Anyone who that interacts with the Game or the Mod in any way.

**Dependency**: Software required for the Mod to execute, compile, or otherwise "work" correctly.

**API**: Software intermediary for interaction with the Mod.

**Derivative**: Software which includes any portion of the Mod other than the API, with modifications, additions, or subtractions.

**Addon**: Software that extends the Mod, but is not a derivative.

**Modpack**: A collection of mods and configuration files pre-tested to work when installed together.

**Modpack Creator**: An individual who creates modpacks.

**Author(s)**: Original programmer or programmers responsible for writing the Mod.

**Contributor**: Programmer or programmers who contribute code to the Mod, but are not the Author.

**Codebase**: The Mod source code, complete with source history and Contributor records.

**Distributor**: Anyone who distributes the compiled mod.

1. Scope

The present license is granted to any User of the Mod.

The User is expected to comply with any Game End User License Agreement (EULA) and/or Terms of Service (ToS) as it exists at the time the Mod is initially distributed.

This license is separate from the license of any Mod it depends on and does not invalidate any license requirement of the dependency.

2. Liability

The User accepts the following liability:
 - The Mod is provided 'as is' with no warranties, implied or otherwise.
 - The Author is not responsible for dragon, troll, pirate, or ninja attacks.
 - Slaying any and all mythological creatures is the sole responsibility of the User.
 - The Author takes no responsibility for any damages incurred from the use or misuse of the Mod.
 - The Mod may alter fundamental parts of the Game.
 - The User is liable for any and all damages resulting from the use or misuse of the Mod.
 - The Author may not be held responsible for the incompetency or sadism of a Modpack Creator.

3. Right to use

The User is allowed to install the Mod and play without restriction.  
The User may not limit access to the Mod in any way, except as provided by the Game.  

4. Right to examine

The User may decompile compiled binaries of the Mod.  
The User may examine the Mod's source code.

5. Right to distribute

The Author reserves the right to distribute the Mod.  
The Author may designate a person or organization as a Distributor.  
A Distributor is granted the right to distribute the Mod.  
The Author may require that a Distributor provides a direct link to the Codebase.  
The User may not distribute the Mod without being granted distribution rights from the Author.  
The Author may revoke distribution rights from any Distributor.  

6. Right to contribute

The User may "fork" the Codebase.  
The User may compile the Codebase.  
The User may submit contributions to the Author for inclusion in the Mod.  
The User grants the Author all rights to any contribution.  
The User renounces all rights to their contribution except as specified under this license.  
The User retains the right to re-use code they've written.  
The Author may specify a Contributor License Agreement allowing a Contributor to retain some or all rights.  

7. Right to derive

The User may create Derivative(s) based on the Mod.  
A Derivative must contain changes which a reasonably informed person would consider significant.  

The User may distribute a Derivative if the following conditions are met:
 - The Derivative does not generate revenue.
 - The Derivative provides credit to the Author.
 - The Derivative complies with the Mod license.

8. Right to Assets
Unless otherwise specified, Assets are considered a part of the Mod.  
Unless otherwise specified, Assets are governed by the same rights as the Mod.  
The Author may specify categorical exceptions to Asset licensing.  
The Author may specify exact or Codebase path exceptions to Asset licensing.  
The Author may include Assets licensed under different licenses.  

9. Right to distribute addons

The User may develop non-Derivative Addons.  
An Addon may include the Mod API without being considered a Derivative.  
The Addon may be distributed under a different license.  

10. Right to create Modpack(s)

The User may create Modpack(s) which include the Mod.  
A Modpack Creator is granted the right to distribute the Mod as part of a Modpack.  

Modpacks containing the Mod may not be used to generate revenue unless specifically granted this right by the Author.  

11. Author responsibilities

The Author must make the Mod source freely and publicly available.  

12. Author rights

The Author may grant a User the status of Contributor or Author.  
The Author retains the right to the Mod name.  
The Author may change the Mod license, but cannot do so retroactively.
