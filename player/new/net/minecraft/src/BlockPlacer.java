package net.minecraft.src;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Obsidian Edition: what /setblock, /fill and /clone share. */
final class BlockPlacer {
	/** Blocks per command, as in later versions. */
	static final int MOST = 32768;
	final World world;
	/** Places blocks as they are: no block is told, so sand floats and plates need no ground until something next to them changes. */
	final boolean strict;

	BlockPlacer(ICommandSender var1, boolean var2) {
		this.world = var1.getEntityWorld();
		this.strict = var2;
	}

	/** Puts the corners in order and checks the size and that all of the land is there; returns the number of blocks. */
	static int check(World var0, int[] var1, int[] var2) {
		for(int var3 = 0; var3 < 3; ++var3) {
			int var4 = Math.min(var1[var3], var2[var3]);
			var2[var3] = Math.max(var1[var3], var2[var3]);
			var1[var3] = var4;
		}

		long var8 = (long)(var2[0] - var1[0] + 1) * (long)(var2[1] - var1[1] + 1) * (long)(var2[2] - var1[2] + 1);
		if(var8 > (long)MOST) {
			throw new CommandException("Too many blocks: %s, and at most %s are allowed", new Object[]{Long.valueOf(var8), Integer.valueOf(MOST)});
		} else {
			for(int var5 = var1[0] >> 4; var5 <= var2[0] >> 4; ++var5) {
				for(int var6 = var1[2] >> 4; var6 <= var2[2] >> 4; ++var6) {
					if(!var0.getChunkProvider().chunkExists(var5, var6)) {
						throw new CommandException("That place isn\'t loaded", new Object[0]);
					}
				}
			}

			return (int)var8;
		}
	}

	/** Places one block. What was in a container there is gone rather than scattered. Neighbours are told by tellNeighbours. */
	boolean place(int var1, int var2, int var3, int var4, int var5) {
		int var6 = this.world.getBlockId(var1, var2, var3);
		if(var6 == var4 && this.world.getBlockMetadata(var1, var2, var3) == var5) {
			return false;
		} else {
			Block var7 = Block.blocksList[var6];
			if(var7 instanceof ITileEntityProvider) {
				this.world.removeBlockTileEntity(var1, var2, var3);
				if(var7 instanceof BlockSkull && !this.strict) {
					this.world.setBlockMetadata(var1, var2, var3, 8, 4); // as in creative mode: drops nothing
				}
			}

			boolean var8 = this.world.strictPlacing;
			this.world.strictPlacing = this.strict;

			try {
				this.world.setBlock(var1, var2, var3, var4, var5, 2);
			} finally {
				this.world.strictPlacing = var8;
			}

			return true;
		}
	}

	void tellNeighbours(int var1, int var2, int var3) {
		int var4 = this.world.getBlockId(var1, var2, var3);
		this.world.notifyBlockChange(var1, var2, var3, var4);
		if(var4 > 0 && Block.blocksList[var4].hasComparatorInputOverride()) {
			this.world.func_96440_m(var1, var2, var3, var4);
		}
	}

	static int data(ICommandSender var0, String var1) {
		return CommandBase.parseIntBounded(var0, var1, 0, 15);
	}

	static boolean isNumber(String[] var0, int var1) {
		return var0.length > var1 && var0[var1].matches("-?[0-9]+");
	}

	static List blocks(String[] var0) {
		return CommandBase.getListOfStringsFromIterableMatchingLastWord(var0, CommandNames.blockNames());
	}

	/** What may follow a block: its data, or how to place it. */
	static List modes(String[] var0, int var1, String[] var2) {
		int var3 = var0.length - 1;
		if(var3 != var1 && !(var3 == var1 + 1 && isNumber(var0, var1))) {
			return Collections.emptyList();
		} else {
			ArrayList var4 = new ArrayList();
			if(var3 == var1) {
				var4.add("0");
			}

			var4.addAll(Arrays.asList(var2));
			return CommandBase.getListOfStringsFromIterableMatchingLastWord(var0, var4);
		}
	}
}
