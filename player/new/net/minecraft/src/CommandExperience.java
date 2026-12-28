package net.minecraft.src;

import java.util.List;

/** Obsidian Edition: /experience. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). /xp stays as it was. */
public class CommandExperience extends LaterCommand {
	public CommandExperience() {
		super("experience");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length != 3 && var2.length != 4) {
			throw this.usage();
		} else {
			boolean var3 = var2[0].equals("query");
			String var4 = var2.length == 4 ? var2[3] : (var3 ? var2[2] : "points");
			boolean var5 = var4.equals("levels");
			if(!var5 && !var4.equals("points") || var3 && var2.length != 3) {
				throw this.usage();
			} else if(var3) {
				EntityPlayerMP var11 = getPlayer(var1, var2[1]);
				answer(var1, var11.getEntityName() + " has " + (var5 ? var11.experienceLevel : Math.round(var11.experience * (float)var11.xpBarCap())) + " experience " + var4);
			} else {
				boolean var6 = var2[0].equals("set");
				if(!var6 && !var2[0].equals("add")) {
					throw this.usage();
				} else {
					int var7 = !var6 && var5 ? parseInt(var1, var2[2]) : parseIntWithMin(var1, var2[2], 0);
					EntityPlayerMP[] var8 = EntitySelector.players(var1, var2[1]);
					if(var8.length == 0) {
						throw new PlayerNotFoundException();
					} else {
						for(int var9 = 0; var9 < var8.length; ++var9) {
							EntityPlayerMP var10 = var8[var9];
							if(var5) {
								var10.addExperienceLevel(var6 ? var7 - var10.experienceLevel : var7);
							} else if(var6) {
								if(var7 >= var10.xpBarCap() && var8.length == 1) {
									throw new CommandException("At level %s, %s can have at most %s points", new Object[]{Integer.valueOf(var10.experienceLevel), var10.getEntityName(), Integer.valueOf(var10.xpBarCap() - 1)});
								}

								var10.experience = (float)Math.min(var7, var10.xpBarCap() - 1) / (float)var10.xpBarCap();
								var10.addExperienceLevel(0); // tells the player's game
							} else {
								var10.addExperience(var7);
							}
						}

						notifyAdmins(var1, var6 ? "Set the experience %s of %s to %s" : "Added experience %s to %s: %s", new Object[]{var4, var8.length == 1 ? var8[0].getEntityName() : var8.length + " players", Integer.valueOf(var7)});
					}
				}
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length == 1 ? getListOfStringsMatchingLastWord(var2, new String[]{"add", "set", "query"}) : (var2.length == 2 ? targets(var2) : (var2.length == 4 || var2.length == 3 && var2[0].equals("query") ? getListOfStringsMatchingLastWord(var2, new String[]{"points", "levels"}) : null));
	}
}
