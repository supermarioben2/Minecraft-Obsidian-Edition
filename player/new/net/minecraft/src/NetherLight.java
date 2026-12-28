package net.minecraft.src;

/**
 * Nether light: works out the block light of one chunk in full, once.
 *
 * World generation only fills in blocks; their light used to be found by asking World.updateLightByType about every
 * block, spread over 512 ticks, on the server and again in the game. This looks for the blocks of a chunk that are
 * darker than their surroundings make them and lets the light of all of them spread together, brightest first, so each
 * block is set about once. The result is the same. Chunks from before the light engine (LightEngine) use it too.
 */
final class NetherLight {
	private final World world;
	private final Chunk[] chunks = new Chunk[9];
	/** The blocks whose light still has to spread, for each light level: y << 12 | z << 6 | x, from the corner of the 3 by 3 chunks. */
	private final int[][] queued = new int[16][64];
	private final int[] queuedCount = new int[16];

	private NetherLight(World var1, Chunk var2) {
		this.world = var1;

		for(int var3 = 0; var3 < 9; ++var3) {
			this.chunks[var3] = var1.getChunkFromChunkCoords(var2.xPosition + var3 % 3 - 1, var2.zPosition + var3 / 3 - 1);
		}

	}

	/** Light reaches less than 16 blocks, so only this chunk and the 8 around it are read and changed. They must be loaded. */
	static void finish(World var0, Chunk var1) {
		NetherLight var2 = new NetherLight(var0, var1);
		var2.darkenTooBright(var1);
		var2.findTooDark(var1);
		var2.spread();
	}

	/** How much light this block takes away, 15 if none gets in. The same rule as World.computeLightValue. */
	private static int opacity(int var0) {
		int var1 = Block.lightOpacity[var0];
		return var1 >= 15 ? (Block.lightValue[var0] > 0 ? 1 : 15) : Math.max(1, var1);
	}

	private Chunk chunkAt(int var1, int var2) {
		return this.chunks[(var2 >> 4) * 3 + (var1 >> 4)];
	}

	private int lightAt(int var1, int var2, int var3) {
		return var2 < 0 || var2 > 255 ? 0 : this.chunkAt(var1, var3).getSavedLightValue(EnumSkyBlock.Block, var1 & 15, var2, var3 & 15);
	}

	/** The light this block should have, going by the blocks next to it. */
	private int lightFor(int var1, int var2, int var3, int var4) {
		int var5 = opacity(var4);
		if(var5 >= 15) {
			return 0;
		}

		int var6 = Block.lightValue[var4];
		if(var6 < 14) {
			for(int var7 = 0; var7 < 6; ++var7) {
				var6 = Math.max(var6, this.lightAt(var1 + Facing.offsetsXForSide[var7], var2 + Facing.offsetsYForSide[var7], var3 + Facing.offsetsZForSide[var7]) - var5);
			}
		}

		return var6;
	}

	/** Light left behind by a block that is gone. This is rare, so the game's own way of removing light will do. */
	private void darkenTooBright(Chunk var1) {
		ExtendedBlockStorage[] var2 = var1.getBlockStorageArray();

		for(int var3 = 0; var3 < 4096 * var2.length; ++var3) {
			int var4 = var3 >> 8;
			ExtendedBlockStorage var5 = var2[var4 >> 4];
			if(var5 != null) {
				int var6 = var3 & 15;
				int var7 = var3 >> 4 & 15;
				int var8 = var5.getExtBlocklightValue(var6, var4 & 15, var7);
				if(var8 > 0 && var8 > this.lightFor(var6 + 16, var4, var7 + 16, var5.getExtBlockID(var6, var4 & 15, var7))) {
					this.world.updateLightByType(EnumSkyBlock.Block, (var1.xPosition << 4) + var6, var4, (var1.zPosition << 4) + var7);
				}
			}
		}

	}

	/** A section of nothing but air doesn't exist until light gets in, which happens at its edges. */
	private void findTooDark(Chunk var1) {
		ExtendedBlockStorage[] var2 = var1.getBlockStorageArray();
		int var9 = Math.min(256, var1.getTopFilledSegment() + 32);

		for(int var3 = 0; var3 < 256 * var9; ++var3) {
			int var4 = var3 >> 8;
			ExtendedBlockStorage var5 = var2[var4 >> 4];
			int var6 = var3 & 15;
			int var7 = var3 >> 4 & 15;
			if(var5 == null) {
				int var10 = var4 & 15;
				if(var6 == 0 || var6 == 15 || var7 == 0 || var7 == 15 || var10 == 0 || var10 == 15) {
					this.brighten(var6 + 16, var4, var7 + 16, this.lightFor(var6 + 16, var4, var7 + 16, 0));
				}
			} else {
				int var8 = var5.getExtBlockID(var6, var4 & 15, var7);
				if(opacity(var8) < 15) {
					this.brighten(var6 + 16, var4, var7 + 16, this.lightFor(var6 + 16, var4, var7 + 16, var8));
				}
			}
		}

	}

	/** Sets the light of this block if it was darker, and queues it to spread. */
	private void brighten(int var1, int var2, int var3, int var4) {
		if(var4 > this.lightAt(var1, var2, var3)) {
			this.chunkAt(var1, var3).setLightValue(EnumSkyBlock.Block, var1 & 15, var2, var3 & 15, var4);
			if(this.queuedCount[var4] == this.queued[var4].length) {
				this.queued[var4] = java.util.Arrays.copyOf(this.queued[var4], this.queuedCount[var4] * 2);
			}

			this.queued[var4][this.queuedCount[var4]++] = var2 << 12 | var3 << 6 | var1;
		}

	}

	private void spread() {
		for(int var1 = 15; var1 > 1; --var1) {
			for(int var2 = 0; var2 < this.queuedCount[var1]; ++var2) {
				int var3 = this.queued[var1][var2];
				int var4 = var3 & 63;
				int var5 = var3 >> 12;
				int var6 = var3 >> 6 & 63;
				// It may have become brighter while it waited; then it was queued again, and is done already
				if(this.lightAt(var4, var5, var6) != var1) {
					continue;
				}

				for(int var7 = 0; var7 < 6; ++var7) {
					int var8 = var4 + Facing.offsetsXForSide[var7];
					int var9 = var5 + Facing.offsetsYForSide[var7];
					int var10 = var6 + Facing.offsetsZForSide[var7];
					if(var8 >= 0 && var8 < 48 && var10 >= 0 && var10 < 48 && var9 >= 0 && var9 < 256) {
						ExtendedBlockStorage var11 = this.chunkAt(var8, var10).getBlockStorageArray()[var9 >> 4];
						int var12 = var11 == null ? 1 : opacity(var11.getExtBlockID(var8 & 15, var9 & 15, var10 & 15));
						if(var12 < 15) {
							this.brighten(var8, var9, var10, var1 - var12);
						}
					}
				}
			}
		}

	}
}
