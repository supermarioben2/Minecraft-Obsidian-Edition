package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.MinecraftServer;

/** Obsidian Edition: what the commands of later Minecraft versions share (see docs/commands.md). */
abstract class LaterCommand extends CommandBase {
	private final String name;

	LaterCommand(String var1) {
		this.name = var1;
	}

	public String getCommandName() {
		return this.name;
	}

	public String getCommandUsage(ICommandSender var1) {
		return CommandUsages.ofLater(this.name);
	}

	public int getRequiredPermissionLevel() {
		return 2;
	}

	WrongUsageException usage() {
		return new WrongUsageException(CommandUsages.ofLater(this.name), new Object[0]);
	}

	static void answer(ICommandSender var0, String var1) {
		var0.sendChatToPlayer(ChatMessageComponent.createFromText(var1));
	}

	/** Players and selectors for the last word; after "@e[type=" the kinds of entities. */
	static List targets(String[] var0) {
		String var1 = var0[var0.length - 1];
		ArrayList var2 = new ArrayList();
		if(var1.startsWith("@e[")) {
			for(Object var4 : CommandNames.entityNames()) {
				var2.add("@e[type=" + var4 + "]");
			}
		} else {
			String[] var5 = MinecraftServer.getServer().getAllUsernames();

			for(int var6 = 0; var6 < var5.length; ++var6) {
				var2.add(var5[var6]);
			}

			var2.add("@p");
			var2.add("@a");
			var2.add("@r");
			var2.add("@s");
			var2.add("@e");
			var2.add("@e[type=");
		}

		return getListOfStringsFromIterableMatchingLastWord(var0, var2);
	}

	/** For a word of a place that begins at the given one: where the player looks, and "here". */
	static List coordinates(ICommandSender var0, String[] var1, int var2) {
		int var3 = var1.length - 1 - var2;
		ArrayList var4 = new ArrayList();
		if(var3 >= 0 && var3 < 3) {
			if(var0 instanceof EntityPlayerMP) {
				EntityPlayerMP var5 = (EntityPlayerMP)var0;
				Vec3 var6 = var5.worldObj.getWorldVec3Pool().getVecFromPool(var5.posX, var5.posY + (double)var5.getEyeHeight(), var5.posZ);
				Vec3 var7 = var5.getLook(1.0F);
				MovingObjectPosition var8 = var5.worldObj.rayTraceBlocks(var6, var6.addVector(var7.xCoord * 5.0D, var7.yCoord * 5.0D, var7.zCoord * 5.0D));
				if(var8 != null && var8.typeOfHit == EnumMovingObjectType.TILE) {
					var4.add(var3 == 0 ? var8.blockX + " " + var8.blockY + " " + var8.blockZ : (var3 == 1 ? var8.blockY + " " + var8.blockZ : "" + var8.blockZ));
				}
			}

			var4.add(var3 == 0 ? "~ ~ ~" : (var3 == 1 ? "~ ~" : "~"));
		}

		return getListOfStringsFromIterableMatchingLastWord(var1, var4);
	}

	/** The block that three words name; "~" counts from the sender. */
	static int[] place(ICommandSender var0, String[] var1, int var2) {
		ChunkCoordinates var3 = var0.getCommandSenderPosition();
		int[] var4 = new int[]{MathHelper.floor_double(func_110666_a(var0, (double)var3.posX, var1[var2])), MathHelper.floor_double(func_110665_a(var0, (double)var3.posY, var1[var2 + 1], 0, 0)), MathHelper.floor_double(func_110666_a(var0, (double)var3.posZ, var1[var2 + 2]))};
		if(var4[1] >= 0 && var4[1] < 256) {
			return var4;
		} else {
			throw new CommandException("The height must be between 0 and 255", new Object[0]);
		}
	}

	static boolean isLoaded(World var0, double var1, double var3) {
		return var0.getChunkProvider().chunkExists(MathHelper.floor_double(var1) >> 4, MathHelper.floor_double(var3) >> 4);
	}
}
