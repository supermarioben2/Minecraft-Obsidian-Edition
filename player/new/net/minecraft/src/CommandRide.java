package net.minecraft.src;

import java.util.List;

/** Obsidian Edition: /ride. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). */
public class CommandRide extends LaterCommand {
	public CommandRide() {
		super("ride");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length == 2 && var2[1].equals("dismount")) {
			Entity var6 = EntitySelector.entity(var1, var2[0]);
			if(var6.ridingEntity == null) {
				throw new CommandException("%s isn\'t riding anything", new Object[]{var6.getEntityName()});
			} else {
				var6.mountEntity((Entity)null);
				notifyAdmins(var1, "%s got off", new Object[]{var6.getEntityName()});
			}
		} else if(var2.length == 3 && var2[1].equals("mount")) {
			Entity var3 = EntitySelector.entity(var1, var2[0]);
			Entity var4 = EntitySelector.entity(var1, var2[2]);
			if(var4 instanceof EntityPlayer) {
				throw new CommandException("Players can\'t be ridden", new Object[0]);
			} else if(var3.worldObj != var4.worldObj) {
				throw new CommandException("They are in different dimensions", new Object[0]);
			} else {
				for(Entity var5 = var4; var5 != null; var5 = var5.ridingEntity) {
					if(var5 == var3) {
						throw new CommandException("Nothing can ride itself", new Object[0]);
					}
				}

				if(var4.riddenByEntity != null) {
					throw new CommandException("%s already has a rider", new Object[]{var4.getEntityName()});
				} else {
					if(var3.ridingEntity != null) {
						var3.mountEntity((Entity)null);
					}

					var3.mountEntity(var4);
					notifyAdmins(var1, "%s rides %s", new Object[]{var3.getEntityName(), var4.getEntityName()});
				}
			}
		} else {
			throw this.usage();
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length == 1 || var2.length == 3 && var2[1].equals("mount") ? targets(var2) : (var2.length == 2 ? getListOfStringsMatchingLastWord(var2, new String[]{"mount", "dismount"}) : null);
	}
}
