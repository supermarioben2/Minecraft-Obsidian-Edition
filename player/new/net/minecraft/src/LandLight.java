package net.minecraft.src;

/**
 * The original game's way of working out light, faults included, for World.updateLightOfNewLand.
 *
 * Obsidian Edition: the original looked up a chunk for every block it read, and twice looked whether all chunks around were
 * there. Here the chunks around the last one are kept, since one chunk of land after another is decorated.
 */
final class LandLight {
	private final World world;
	private final int[] queue = new int[32768];
	/** The chunks last looked for, in an 8 by 8 pattern. Those that aren't loaded are kept as null. */
	private final Chunk[] chunks = new Chunk[64];
	private final int[] placeX = new int[64];
	private final int[] placeZ = new int[64];
	/** The chunk that was last in the middle, and whether all around it were there. */
	private int middleX, middleZ;
	private boolean allNear;

	LandLight(World var1) {
		this.world = var1;
		this.forgetChunks();
	}

	void forgetChunks() {
		java.util.Arrays.fill(this.chunks, null);
		java.util.Arrays.fill(this.placeX, Integer.MIN_VALUE);
		this.middleX = Integer.MIN_VALUE;
	}

	private Chunk chunk(int var1, int var2) {
		int var3 = var1 & 7 | (var2 & 7) << 3;
		if(this.placeX[var3] != var1 || this.placeZ[var3] != var2) {
			this.chunks[var3] = this.world.chunkExists(var1, var2) ? this.world.getChunkFromChunkCoords(var1, var2) : null;
			this.placeX[var3] = var1;
			this.placeZ[var3] = var2;
		}

		return this.chunks[var3];
	}

	/** Whether all chunks within this many blocks are there. */
	private boolean allThere(int var1, int var2, int var3) {
		for(int var4 = var1 - var3 >> 4; var4 <= var1 + var3 >> 4; ++var4) {
			for(int var5 = var2 - var3 >> 4; var5 <= var2 + var3 >> 4; ++var5) {
				if(this.chunk(var4, var5) == null) {
					return false;
				}
			}
		}

		return true;
	}

	/** The chunk of a block, or null outside of the world. */
	private Chunk chunkAt(int var1, int var2) {
		return var1 < -30000000 || var2 < -30000000 || var1 >= 30000000 || var2 >= 30000000 ? null : this.chunk(var1 >> 4, var2 >> 4);
	}

	private int lightAt(EnumSkyBlock var1, int var2, int var3, int var4) {
		Chunk var5 = this.chunkAt(var2, var4);
		return var5 == null ? var1.defaultLightValue : var5.getSavedLightValue(var1, var2 & 15, var3 < 0 ? 0 : Math.min(var3, 255), var4 & 15);
	}

	private int blockAt(int var1, int var2, int var3) {
		Chunk var4 = var2 < 0 || var2 >= 256 ? null : this.chunkAt(var1, var3);
		return var4 == null ? 0 : var4.getBlockID(var1 & 15, var2, var3 & 15);
	}

	private void setLight(EnumSkyBlock var1, int var2, int var3, int var4, int var5) {
		Chunk var6 = var3 < 0 || var3 >= 256 ? null : this.chunkAt(var2, var4);
		if(var6 != null) {
			var6.setLightValue(var1, var2 & 15, var3, var4 & 15, var5);
			this.world.markBlockForRenderUpdate(var2, var3, var4);
		}
	}

	private int lightFor(EnumSkyBlock var1, int var2, int var3, int var4) {
		if(var1 == EnumSkyBlock.Sky) {
			Chunk var5 = this.chunkAt(var2, var4);
			if(var5 == null ? this.world.canBlockSeeTheSky(var2, var3, var4) : var5.canBlockSeeTheSky(var2 & 15, var3, var4 & 15)) {
				return 15;
			}
		}

		int var10 = this.blockAt(var2, var3, var4);
		int var6 = var1 == EnumSkyBlock.Sky ? 0 : Block.lightValue[var10];
		int var7 = Block.lightOpacity[var10];
		if(var7 >= 15 && Block.lightValue[var10] > 0 || var7 < 1) {
			var7 = 1;
		}

		if(var7 >= 15) {
			return 0;
		}

		for(int var8 = 0; var8 < 6 && var6 < 14; ++var8) {
			int var9 = this.lightAt(var1, var2 + Facing.offsetsXForSide[var8], var3 + Facing.offsetsYForSide[var8], var4 + Facing.offsetsZForSide[var8]) - var7;
			if(var9 > var6) {
				var6 = var9;
			}
		}

		return var6;
	}

	void update(EnumSkyBlock var1, int var2, int var3, int var4) {
		// Obsidian Edition: a solid block that doesn't shine, such as ore put into stone, is always this bright. If it already is,
		// there is nothing to do, and the search below would find that out the long way (idea from Silver Edition, MIT licence).
		Chunk var7 = this.chunkAt(var2, var4);
		if(var3 >= 0 && var3 < 256 && var7 != null) {
			int var8 = var7.getBlockID(var2 & 15, var3, var4 & 15);
			if(Block.lightValue[var8] == 0 && Block.lightOpacity[var8] >= 15) {
				int var9 = var1 == EnumSkyBlock.Sky && var7.canBlockSeeTheSky(var2 & 15, var3, var4 & 15) ? 15 : 0;
				if(var9 == var7.getSavedLightValue(var1, var2 & 15, var3, var4 & 15)) {
					return;
				}
			}
		}

		if(this.middleX != var2 >> 4 || this.middleZ != var4 >> 4) {
			this.middleX = var2 >> 4;
			this.middleZ = var4 >> 4;
			this.allNear = this.allThere(var2, var4, 16);
		}

		if(this.allNear && var3 + 16 >= 0 && var3 - 16 < 256) {
			// Obsidian Edition, from Angelica (LGPL-3.0), a backport of Forge pull request 4729: light only spreads 17 blocks when
			// the chunks around are there, otherwise 15, so an update near unloaded land no longer stalls the game.
			this.spread(var1, var2, var3, var4, this.allThere(var2, var4, 18) ? 17 : 15);
		}
	}

	private void spread(EnumSkyBlock var1, int var2, int var3, int var4, int var5) {
		int[] var6 = this.queue;
		int var7 = 0;
		int var8 = 0;
		int var9 = this.lightAt(var1, var2, var3, var4);
		int var10 = this.lightFor(var1, var2, var3, var4);
		if(var10 > var9) {
			var6[var8++] = 133152;
		} else if(var10 < var9) {
			var6[var8++] = 133152 | var9 << 18;

			while(var7 < var8) {
				int var11 = var6[var7++];
				int var12 = (var11 & 63) - 32 + var2;
				int var13 = (var11 >> 6 & 63) - 32 + var3;
				int var14 = (var11 >> 12 & 63) - 32 + var4;
				int var15 = var11 >> 18 & 15;
				if(this.lightAt(var1, var12, var13, var14) != var15) {
					continue;
				}

				this.setLight(var1, var12, var13, var14, 0);
				if(var15 <= 0 || Math.abs(var12 - var2) + Math.abs(var13 - var3) + Math.abs(var14 - var4) >= var5) {
					continue;
				}

				for(int var16 = 0; var16 < 6; ++var16) {
					int var17 = var12 + Facing.offsetsXForSide[var16];
					int var18 = var13 + Facing.offsetsYForSide[var16];
					int var19 = var14 + Facing.offsetsZForSide[var16];
					int var20 = var15 - Math.max(1, Block.lightOpacity[this.blockAt(var17, var18, var19)]);
					if(this.lightAt(var1, var17, var18, var19) == var20 && var8 < var6.length) {
						var6[var8++] = var17 - var2 + 32 | var18 - var3 + 32 << 6 | var19 - var4 + 32 << 12 | var20 << 18;
					}
				}
			}

			var7 = 0;
		}

		while(var7 < var8) {
			int var21 = var6[var7++];
			int var22 = (var21 & 63) - 32 + var2;
			int var23 = (var21 >> 6 & 63) - 32 + var3;
			int var24 = (var21 >> 12 & 63) - 32 + var4;
			int var25 = this.lightAt(var1, var22, var23, var24);
			int var26 = this.lightFor(var1, var22, var23, var24);
			if(var26 != var25) {
				this.setLight(var1, var22, var23, var24, var26);
				if(var26 > var25 && Math.abs(var22 - var2) + Math.abs(var23 - var3) + Math.abs(var24 - var4) < var5 && var8 < var6.length - 6) {
					// in the original's order: west, east, down, up, north, south
					for(int var27 = 0; var27 < 6; ++var27) {
						int var28 = ORDER[var27];
						int var29 = var22 + Facing.offsetsXForSide[var28];
						int var30 = var23 + Facing.offsetsYForSide[var28];
						int var31 = var24 + Facing.offsetsZForSide[var28];
						if(this.lightAt(var1, var29, var30, var31) < var26) {
							var6[var8++] = var29 - var2 + 32 + (var30 - var3 + 32 << 6) + (var31 - var4 + 32 << 12);
						}
					}
				}
			}
		}
	}

	private static final int[] ORDER = new int[]{4, 5, 0, 1, 2, 3};
}
