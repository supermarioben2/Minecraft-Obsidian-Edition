package net.minecraft.src;

/**
 * Obsidian Edition: finds the nearest place with a biome, for /locatebiome.
 *
 * The idea of BiomeSpy (MoePus) is to rule places out with a cheap test before working out their biome. Its test is about the
 * climate of Minecraft 1.18 and later, which this version doesn't have, so nothing of its code is used. Here the biomes are
 * made by enlarging a coarse map again and again: a desert can only be where that map (GenLayerBiome, one point for 256
 * blocks) has a desert close by. So the coarse map is looked at first, and only squares that can have the biome are worked
 * out, 32x32 points at once, which is also much quicker than point by point.
 */
final class BiomeSearch {
	/** Points of 4 blocks along the side of a square that is worked out at once. */
	private static final int SQUARE = 32;
	/** Points along the side of a part of the coarse map that is worked out at once. */
	private static final int PART = 32;
	private final WorldChunkManager manager;
	private final GenLayer squares;
	private final int biome;
	private final int startX;
	private final int startZ;
	private final int rings;
	private final boolean[] sources;
	private GenLayer coarse;
	private int coarseShift;
	private final LongHashMap parts = new LongHashMap();
	private int ring;
	private int side;
	private double best = Double.MAX_VALUE;
	/** Where it is, once done; null if there is none. */
	int[] found;

	/** @param var5 how far to look, in blocks */
	BiomeSearch(WorldChunkManager var1, int var2, int var3, int var4, int var5) {
		this.manager = var1;
		this.squares = var1.biomeSquares();
		this.biome = var2;
		this.startX = var3;
		this.startZ = var4;
		this.rings = var5 / (SQUARE * 4);
		this.sources = sourcesOf(var2);
		if(this.squares instanceof GenLayerRiverMix) {
			GenLayer var6 = ((GenLayerRiverMix)this.squares).withoutRivers();

			int var7;
			for(var7 = 0; var6 != null && !(var6 instanceof GenLayerBiome); var6 = var6.parent) {
				if(var6 instanceof GenLayerZoom) {
					++var7;
				}
			}

			this.coarse = var6;
			this.coarseShift = var7;
		}
	}

	/** From which biomes of the coarse map this one can come; null if it can be next to anything. */
	private static boolean[] sourcesOf(int var0) {
		BiomeGenBase[] var1;
		if(var0 == BiomeGenBase.river.biomeID) {
			return null;
		} else if(var0 == BiomeGenBase.beach.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.ocean};
		} else if(var0 == BiomeGenBase.forest.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.forest, BiomeGenBase.plains};
		} else if(var0 == BiomeGenBase.forestHills.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.forest};
		} else if(var0 == BiomeGenBase.desertHills.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.desert};
		} else if(var0 == BiomeGenBase.taigaHills.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.taiga};
		} else if(var0 == BiomeGenBase.jungleHills.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.jungle};
		} else if(var0 == BiomeGenBase.extremeHillsEdge.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.extremeHills};
		} else if(var0 == BiomeGenBase.iceMountains.biomeID || var0 == BiomeGenBase.frozenRiver.biomeID || var0 == BiomeGenBase.frozenOcean.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.icePlains};
		} else if(var0 == BiomeGenBase.mushroomIslandShore.biomeID) {
			var1 = new BiomeGenBase[]{BiomeGenBase.mushroomIsland};
		} else {
			var1 = new BiomeGenBase[]{BiomeGenBase.biomeList[var0]};
		}

		boolean[] var2 = new boolean[256];

		for(int var3 = 0; var3 < var1.length; ++var3) {
			var2[var1[var3].biomeID] = true;
		}

		return var2;
	}

	/** Looks on until it is done or the time (System.nanoTime) has come; true once done. */
	boolean search(long var1) {
		if(this.manager instanceof BetaBiomes) {
			return this.searchBeta((BetaBiomes)this.manager, var1);
		} else if(this.biome >= BiomeGenBase.rainforest.biomeID && this.biome <= BiomeGenBase.alphaWinter.biomeID && this.squares != null) {
			// only in Beta 1.7.3 and Alpha 1.1.2 worlds
			return true;
		} else if(this.squares == null) {
			// one biome everywhere: the Nether, the End, Superflat
			if(this.manager.getBiomeGenAt(this.startX, this.startZ).biomeID == this.biome) {
				this.found = new int[]{this.startX, this.startZ};
			}

			return true;
		} else {
			int var3 = this.startX >> 2 >> 5;
			int var4 = this.startZ >> 2 >> 5;

			while(this.ring <= this.rings && (double)(this.ring - 1) * (SQUARE * 4) <= Math.sqrt(this.best)) {
				while(this.side <= this.ring * 2) {
					int var5 = this.side - this.ring;
					this.look(var3 + var5, var4 - this.ring);
					if(this.ring > 0) {
						this.look(var3 + var5, var4 + this.ring);
						if(var5 != -this.ring && var5 != this.ring) {
							this.look(var3 - this.ring, var4 + var5);
							this.look(var3 + this.ring, var4 + var5);
						}
					}

					++this.side;
					if(System.nanoTime() >= var1) {
						return false;
					}
				}

				this.side = 0;
				++this.ring;
			}

			return true;
		}
	}

	/**
	 * Beta's climate has no coarse map, but it can be asked for any place. So one place in 8 blocks is asked first, and where that
	 * fits, those around it. The nearest is then right to a few blocks,
	 * but for slivers narrower than that.
	 */
	private boolean searchBeta(BetaBiomes var1, long var2) {
		if(!var1.canHave(this.biome)) {
			return true;
		}

		while(this.ring <= this.rings && (double)(this.ring - 1) * (SQUARE * 4) <= Math.sqrt(this.best)) {
			for(; this.side < Math.max(1, this.ring * 8); ++this.side) {
				if(System.nanoTime() >= var2) {
					return false;
				}

				// around the ring: along one side after the other
				int var4 = this.ring == 0 ? 0 : this.side % (this.ring * 2) - this.ring;
				int var5 = this.ring == 0 ? 0 : this.side / (this.ring * 2);
				int var6 = var5 == 0 ? var4 : (var5 == 1 ? this.ring : (var5 == 2 ? -var4 : -this.ring));
				int var7 = var5 == 0 ? -this.ring : (var5 == 1 ? var4 : (var5 == 2 ? this.ring : -var4));
				int var8 = (this.startX >> 7) + var6 << 7;
				int var9 = (this.startZ >> 7) + var7 << 7;
				if(var1.mayHave(this.biome, var8, var9)) {
					this.lookInBeta(var1, var8, var9, 128, 8);
				}
			}

			this.side = 0;
			++this.ring;
		}

		return true;
	}

	private void lookInBeta(BetaBiomes var1, int var2, int var3, int var4, int var5) {
		for(int var6 = var2; var6 < var2 + var4; var6 += var5) {
			for(int var7 = var3; var7 < var3 + var4; var7 += var5) {
				double var8 = (double)(var6 - this.startX);
				double var10 = (double)(var7 - this.startZ);
				if(var8 * var8 + var10 * var10 < this.best && var1.has(this.biome, var6, var7)) {
					this.best = var8 * var8 + var10 * var10;
					this.found = new int[]{var6, var7};
					if(var5 > 2) {
						this.lookInBeta(var1, var6 - var5, var7 - var5, var5 * 2, 2);
					}
				}
			}
		}
	}

	private void look(int var1, int var2) {
		int var3 = var1 * SQUARE;
		int var4 = var2 * SQUARE;
		double var5 = away(this.startX, var3 << 2, (var3 + SQUARE << 2) - 1);
		double var7 = away(this.startZ, var4 << 2, (var4 + SQUARE << 2) - 1);
		if(var5 * var5 + var7 * var7 < this.best && this.canHaveIt(var3, var4)) {
			IntCache.resetIntCache();
			int[] var9 = this.squares.getInts(var3, var4, SQUARE, SQUARE);
			int[] var10 = null;

			for(int var11 = 0; var11 < SQUARE * SQUARE; ++var11) {
				if((var10 == null ? var9 : var10)[var11] == this.biome) {
					if(var10 == null) {
						var10 = (int[])var9.clone(); // the next question reuses the array
					}

					this.lookAtBlocks(var3 + var11 % SQUARE, var4 + var11 / SQUARE);
				}
			}
		}
	}

	private static double away(int var0, int var1, int var2) {
		return var0 < var1 ? (double)(var1 - var0) : (var0 > var2 ? (double)(var0 - var2) : 0.0D);
	}

	/** The borders of the last step are blurred, so a point of 4 blocks may have moved a little, or have gone. */
	private void lookAtBlocks(int var1, int var2) {
		int var3 = (var1 << 2) - 4;
		int var4 = (var2 << 2) - 4;
		double var5 = away(this.startX, var3, var3 + 11);
		double var7 = away(this.startZ, var4, var4 + 11);
		if(var5 * var5 + var7 * var7 < this.best) {
			IntCache.resetIntCache();
			int[] var9 = this.manager.biomeBlocks().getInts(var3, var4, 12, 12);

			for(int var10 = 0; var10 < 144; ++var10) {
				if(var9[var10] == this.biome) {
					double var11 = (double)(var3 + var10 % 12 - this.startX);
					double var13 = (double)(var4 + var10 / 12 - this.startZ);
					if(var11 * var11 + var13 * var13 < this.best) {
						this.best = var11 * var11 + var13 * var13;
						this.found = new int[]{var3 + var10 % 12, var4 + var10 / 12};
					}
				}
			}
		}
	}

	/** Whether the coarse map allows the biome in the square that begins at this point. */
	private boolean canHaveIt(int var1, int var2) {
		if(this.sources == null || this.coarse == null) {
			return true;
		} else {
			// Every enlargement looks one point further on, which adds up to less than two points of the coarse map, and the
			// steps between them look one point to each side, which adds up to less than half a point.
			int var3 = 1 << this.coarseShift;
			int var10 = var1 - var3 / 2 >> this.coarseShift;
			int var11 = var1 + SQUARE - 1 + var3 * 5 / 2 >> this.coarseShift;
			int var12 = var2 - var3 / 2 >> this.coarseShift;
			int var13 = var2 + SQUARE - 1 + var3 * 5 / 2 >> this.coarseShift;
			boolean var5 = false;
			// ice only freezes the sea where there is one
			boolean var6 = this.biome != BiomeGenBase.frozenOcean.biomeID;

			for(int var7 = var10; var7 <= var11; ++var7) {
				for(int var8 = var12; var8 <= var13; ++var8) {
					int var9 = this.coarseBiome(var7, var8);
					var5 |= this.sources[var9];
					var6 |= var9 == BiomeGenBase.ocean.biomeID;
					if(var5 && var6) {
						return true;
					}
				}
			}

			return false;
		}
	}

	private int coarseBiome(int var1, int var2) {
		int var3 = Math.floorDiv(var1, PART);
		int var4 = Math.floorDiv(var2, PART);
		long var5 = ChunkCoordIntPair.chunkXZ2Int(var3, var4);
		byte[] var7 = (byte[])this.parts.getValueByKey(var5);
		if(var7 == null) {
			IntCache.resetIntCache();
			int[] var8 = this.coarse.getInts(var3 * PART, var4 * PART, PART, PART);
			var7 = new byte[PART * PART];

			for(int var9 = 0; var9 < var7.length; ++var9) {
				var7[var9] = (byte)var8[var9];
			}

			this.parts.add(var5, var7);
		}

		return var7[var1 - var3 * PART + (var2 - var4 * PART) * PART] & 255;
	}
}
