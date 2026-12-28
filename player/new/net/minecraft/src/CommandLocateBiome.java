package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;

/** Obsidian Edition: /locatebiome. The search itself is in BiomeSearch. */
public class CommandLocateBiome extends LaterCommand {
	/** How far to look, in blocks. */
	private static final int RANGE = 16384;
	/** How long to search in a tick, in nanoseconds; a tick has 50 ms. */
	private static final long PER_TICK = 20000000L;

	public CommandLocateBiome() {
		super("locatebiome");
	}

	/** "FrozenOcean" and "Ice Plains" are frozen_ocean and ice_plains. */
	private static String name(BiomeGenBase var0) {
		return var0 == BiomeGenBase.hell ? "nether" : (var0 == BiomeGenBase.sky ? "the_end" : var0.y.replaceAll("([a-z])([A-Z])", "$1_$2").replace(' ', '_').toLowerCase(Locale.ROOT));
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length != 1) {
			throw this.usage();
		} else {
			BiomeGenBase var3 = null;

			for(int var4 = 0; var4 < BiomeGenBase.biomeList.length; ++var4) {
				if(BiomeGenBase.biomeList[var4] != null && name(BiomeGenBase.biomeList[var4]).equalsIgnoreCase(var2[0])) {
					var3 = BiomeGenBase.biomeList[var4];
				}
			}

			if(var3 == null) {
				throw new CommandException("There is no biome called %s", new Object[]{var2[0]});
			} else {
				ChunkCoordinates var6 = var1.getCommandSenderPosition();
				BiomeSearch var5 = new BiomeSearch(var1.getEntityWorld().getWorldChunkManager(), var3.biomeID, var6.posX, var6.posZ, RANGE);
				if(var5.search(System.nanoTime() + PER_TICK)) {
					answer(var1, var5, name(var3), var6);
				} else {
					new Later(var1, var5, name(var3), var6);
				}
			}
		}
	}

	private static void answer(ICommandSender var0, BiomeSearch var1, String var2, ChunkCoordinates var3) {
		if(var1.found == null) {
			var0.sendChatToPlayer(ChatMessageComponent.createFromText("There is no " + var2 + " within " + RANGE + " blocks").setColor(EnumChatFormatting.RED));
		} else {
			CommandLocate.answer(var0, var2, var1.found[0], "~", var1.found[1], var3);
		}
	}

	/** Goes on in the next ticks, so that the world never stands still. */
	private static final class Later implements IUpdatePlayerListBox {
		private final ICommandSender sender;
		private final BiomeSearch search;
		private final String name;
		private final ChunkCoordinates from;

		Later(ICommandSender var1, BiomeSearch var2, String var3, ChunkCoordinates var4) {
			this.sender = var1;
			this.search = var2;
			this.name = var3;
			this.from = var4;
			MinecraftServer.getServer().everyTick(this, true);
		}

		public void update() {
			if(this.search.search(System.nanoTime() + PER_TICK)) {
				MinecraftServer.getServer().everyTick(this, false);
				answer(this.sender, this.search, this.name, this.from);
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		if(var2.length != 1) {
			return null;
		} else {
			ArrayList var3 = new ArrayList();

			for(int var4 = 0; var4 < BiomeGenBase.biomeList.length; ++var4) {
				if(BiomeGenBase.biomeList[var4] != null) {
					var3.add(name(BiomeGenBase.biomeList[var4]));
				}
			}

			return getListOfStringsFromIterableMatchingLastWord(var2, var3);
		}
	}
}
