package net.minecraft.src;

import java.util.Iterator;
import java.util.List;

/**
 * Whether leaves are held up by a log. Vanilla let leaves live 4 steps from a log, but its own big oak, huge
 * jungle, swamp, pine and spruce trees grow leaves further out, and those fell off. Leaves reach 7, like 1.14+.
 * Behaviour modelled on Minecraft Silver Edition (MIT), written separately.
 */
class LeafSupport {
	static final int REACH = 7;
	private static final int SIZE = 16;
	private static final int[] stepX = new int[]{-1, 1, 0, 0, 0, 0};
	private static final int[] stepY = new int[]{0, 0, -1, 1, 0, 0};
	private static final int[] stepZ = new int[]{0, 0, 0, 0, -1, 1};
	private static final int[] seen = new int[SIZE * SIZE * SIZE];
	private static final int[] queue = new int[SIZE * SIZE * SIZE];
	private static int search;

	/**
	 * Walks outwards from the leaf through other leaves, up to REACH steps, and stops at the first log.
	 * Never loads a chunk: land that isn't loaded might hold a log, so it counts as one.
	 */
	static synchronized boolean isHeldUp(World var0, int var1, int var2, int var3) {
		if(++search == Integer.MAX_VALUE) {
			java.util.Arrays.fill(seen, 0);
			search = 1;
		}

		int var4 = 0;
		int var5 = 0;
		Chunk var6 = null;
		int var7 = REACH << 8 | REACH << 4 | REACH;
		seen[var7] = search;
		queue[var5++] = var7;

		for(int var8 = 0; var8 < REACH; ++var8) {
			for(int var9 = var5; var4 < var9; ++var4) {
				var7 = queue[var4];

				for(int var10 = 0; var10 < 6; ++var10) {
					// REACH steps from the middle stay within 0..14, so these never leave the 16 wide cube
					int var11 = (var7 >> 8) + stepX[var10];
					int var12 = (var7 >> 4 & 15) + stepY[var10];
					int var13 = (var7 & 15) + stepZ[var10];
					int var14 = var11 << 8 | var12 << 4 | var13;
					if(seen[var14] != search) {
						seen[var14] = search;
						int var15 = var1 + var11 - REACH;
						int var16 = var2 + var12 - REACH;
						int var17 = var3 + var13 - REACH;
						if(var16 >= 0 && var16 < 256) {
							if(var6 == null || var6.xPosition != var15 >> 4 || var6.zPosition != var17 >> 4) {
								if(!var0.blockExists(var15, var16, var17)) {
									return true;
								}

								var6 = var0.getChunkFromChunkCoords(var15 >> 4, var17 >> 4);
							}

							int var18 = var6.getBlockID(var15 & 15, var16, var17 & 15);
							if(var18 == Block.wood.blockID) {
								return true;
							}

							if(var18 == Block.leaves.blockID) {
								queue[var5++] = var14;
							}
						}
					}
				}
			}
		}

		return false;
	}

	/** Takes away the leaves a new tree grew out of reach of its logs; they would only fall off later. */
	static void trimNewTree(WorldGenerator var0, World var1, List var2) {
		Iterator var3 = var2.iterator();

		while(var3.hasNext()) {
			int[] var4 = (int[])var3.next();
			if(var1.getBlockId(var4[0], var4[1], var4[2]) == Block.leaves.blockID && !isHeldUp(var1, var4[0], var4[1], var4[2])) {
				var0.setBlockAndMetadata(var1, var4[0], var4[1], var4[2], 0, 0);
			}
		}

	}
}
