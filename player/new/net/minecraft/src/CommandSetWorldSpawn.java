package net.minecraft.src;

import java.util.List;
import net.minecraft.server.MinecraftServer;

/** Obsidian Edition: /setworldspawn, where new players and those without a bed appear, and where compasses point. */
public class CommandSetWorldSpawn extends LaterCommand {
	public CommandSetWorldSpawn() {
		super("setworldspawn");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length != 0 && var2.length != 3) {
			throw this.usage();
		} else {
			World var3 = var1.getEntityWorld();
			if(var3.provider.dimensionId != 0) {
				throw new CommandException("The spawn point of the world has to be in the Overworld", new Object[0]);
			} else {
				int[] var4 = place(var1, var2.length == 3 ? var2 : new String[]{"~", "~", "~"}, 0);
				var3.setSpawnLocation(var4[0], var4[1], var4[2]);
				MinecraftServer.getServer().getConfigurationManager().sendPacketToAllPlayers(new Packet6SpawnPosition(var4[0], var4[1], var4[2]));
				notifyAdmins(var1, "Set the world spawn point to %s, %s, %s", new Object[]{Integer.valueOf(var4[0]), Integer.valueOf(var4[1]), Integer.valueOf(var4[2])});
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return coordinates(var1, var2, 0);
	}
}
