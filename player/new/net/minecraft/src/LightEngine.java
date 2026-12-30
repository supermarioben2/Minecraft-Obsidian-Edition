package net.minecraft.src;

import java.util.Arrays;

/**
 * Works out sky light and block light. Changed blocks are only noted; when the light is needed, all of them are worked out
 * together, brightest first, so that every block is set about once, however many changes there were.
 *
 * Obsidian Edition: based on Phosphor by JellySquid, as brought to Minecraft 1.7.10 by ArchaicFix
 * (https://github.com/embeddedt/ArchaicFix), licensed under the GNU Lesser General Public License v3.0.
 * See docs/licences/ARCHAICFIX.md. Changed for 1.6.4: rewritten with plain queues and a small table of chunks, changes at the
 * edge of the loaded land are kept in the chunk (Chunk.lightEdges), only the thread that owns the world ever works out light,
 * and the player's game spreads much work over frames.
 */
final class LightEngine {
	private static final int SKY = 0;
	private static final int BLOCK = 1;
	/** More waiting blocks than this are worked out at once, so the list stays small. */
	private static final int MOST_WAITING = 1 << 18;
	private static final int[] SIDE_X = Facing.offsetsXForSide;
	private static final int[] SIDE_Y = Facing.offsetsYForSide;
	private static final int[] SIDE_Z = Facing.offsetsZForSide;
	/** What each of the six sides adds to a position. */
	private static final long[] SIDE = new long[6];

	static {
		for(int var0 = 0; var0 < 6; ++var0) {
			SIDE[var0] = ((long)SIDE_X[var0] << 34) + ((long)SIDE_Z[var0] << 8) + (long)SIDE_Y[var0];
		}
	}

	/** Positions: x + 30000000 << 34 | z + 30000000 << 8 | y. */
	private static final class Positions {
		long[] list = new long[256];
		int size;
		int next;

		void add(long var1) {
			if(this.size == this.list.length) {
				this.list = Arrays.copyOf(this.list, this.size * 2);
			}

			this.list[this.size++] = var1;
		}

		void clear() {
			this.size = 0;
			this.next = 0;
			if(this.list.length > 1 << 16) {
				this.list = new long[256];
			}
		}
	}

	private final World world;
	private final Thread owner = Thread.currentThread();
	private final Positions[] waiting = new Positions[]{new Positions(), new Positions()};
	/** Blocks whose light the original game's way may have left wrong while land was made, block light with the top bit set. */
	private final Positions newLand = new Positions();
	/** Blocks last put into newLand. Most are noted many times over, and the list was mostly sorted to find that out. */
	private static final int RECENT = 1 << 15;
	private long[] recent;
	/** For each light level: blocks set to 0 that had it, and blocks that have it now and pass it on. */
	private final Positions[] darker = new Positions[16];
	private final Positions[] brighter = new Positions[16];
	private final Chunk[] chunks = new Chunk[256];
	private long lastRedrawn = Long.MIN_VALUE;
	private boolean busy;
	/** While true, reading light doesn't work out what is waiting: many blocks are looked at first, then all worked out together. */
	boolean hold;

	LightEngine(World var1) {
		this.world = var1;
		for(int var2 = 0; var2 < 16; ++var2) {
			this.darker[var2] = new Positions();
			this.brighter[var2] = new Positions();
		}
	}

	/** Notes that the light of this block has to be checked. */
	void check(EnumSkyBlock var1, int var2, int var3, int var4) {
		if(var3 < 0 || var3 > 255 || var2 < -30000000 || var4 < -30000000 || var2 >= 30000000 || var4 >= 30000000) {
			return;
		}

		if(var1 == EnumSkyBlock.Sky && this.world.provider.hasNoSky || Thread.currentThread() != this.owner) {
			return;
		}

		Positions var5 = this.waiting[var1 == EnumSkyBlock.Sky ? SKY : BLOCK];
		long var6 = (long)(var2 + 30000000) << 34 | (long)(var4 + 30000000) << 8 | (long)var3;
		if(var5.size == 0 || var5.list[var5.size - 1] != var6) {
			var5.add(var6);
			if(var5.size - var5.next >= MOST_WAITING && !this.busy) {
				this.settle(var1);
			}
		}
	}

	/** Notes that the light of this block, in new land, has to be checked when the light there is finished. */
	void checkLater(EnumSkyBlock var1, int var2, int var3, int var4) {
		if(var3 >= 0 && var3 < 256) {
			long var5 = (long)(var2 + 30000000) << 34 | (long)(var4 + 30000000) << 8 | (long)var3 | (var1 == EnumSkyBlock.Sky ? 0L : Long.MIN_VALUE);
			int var7 = (var2 & 31 | (var4 & 31) << 5 | (var3 & 15) << 10 | (var1 == EnumSkyBlock.Sky ? 0 : 1 << 14)) & RECENT - 1;
			if(this.recent == null) {
				// only here, as the player's game makes no land
				this.recent = new long[RECENT];
				Arrays.fill(this.recent, -1L);
			}

			if(this.recent[var7] != var5) {
				this.recent[var7] = var5;
				this.newLand.add(var5);
			}
		}
	}

	/** As checkLater, for the blocks around this one as well, which may have had their light from here. */
	void checkAroundLater(EnumSkyBlock var1, int var2, int var3, int var4) {
		this.checkLater(var1, var2, var3, var4);

		for(int var5 = 0; var5 < 6; ++var5) {
			this.checkLater(var1, var2 + SIDE_X[var5], var3 + SIDE_Y[var5], var4 + SIDE_Z[var5]);
		}
	}

	void settleNewLand() {
		if(this.newLand.size != 0) {
			long[] var1 = this.newLand.list;
			int var2 = this.newLand.size;
			Arrays.sort(var1, 0, var2);

			for(int var3 = 0; var3 < var2; ++var3) {
				if(var3 == 0 || var1[var3] != var1[var3 - 1]) {
					this.waiting[var1[var3] < 0L ? BLOCK : SKY].add(var1[var3] & Long.MAX_VALUE);
				}
			}

			this.newLand.clear();
			Arrays.fill(this.recent, -1L);
			this.settle();
		}
	}

	boolean isWaiting() {
		return this.waiting[SKY].size + this.waiting[BLOCK].size != 0;
	}

	/** Works out all waiting light. */
	void settle() {
		if(this.isWaiting()) {
			this.settle(EnumSkyBlock.Sky);
			this.settle(EnumSkyBlock.Block);
		}
	}

	/** Other threads may read light, but never start any work here: the light would change under the owner's hands. */
	void settle(EnumSkyBlock var1) {
		Positions var2 = this.waiting[var1 == EnumSkyBlock.Sky ? SKY : BLOCK];
		if(var2.size != 0 && !this.busy && !this.hold && Thread.currentThread() == this.owner) {
			this.work(var1, var2, var2.size);
		}
	}

	/** Works out waiting light for about this long, and at least a part of it. The rest comes next time. */
	void settleFor(long var1) {
		if(this.isWaiting()) {
			long var3 = System.nanoTime();

			for(int var5 = 0; var5 < 2; ++var5) {
				Positions var6 = this.waiting[var5];

				while(var6.size != 0) {
					this.work(var5 == SKY ? EnumSkyBlock.Sky : EnumSkyBlock.Block, var6, Math.min(var6.size, var6.next + 256));
					if(System.nanoTime() - var3 > var1) {
						break;
					}
				}
			}
		}
	}

	private void work(EnumSkyBlock var1, Positions var2, int var3) {
		this.busy = true;
		this.world.theProfiler.startSection("light");

		try {
			this.spread(var1 == EnumSkyBlock.Sky, var2, var3);
		} finally {
			for(int var4 = 0; var4 < 16; ++var4) {
				this.darker[var4].clear();
				this.brighter[var4].clear();
			}

			if(var3 >= var2.size) {
				var2.clear();
			} else {
				var2.next = var3;
			}

			// A chunk that is unloaded must not be kept here
			Arrays.fill(this.chunks, null);
			this.lastRedrawn = Long.MIN_VALUE;
			this.world.theProfiler.endSection();
			this.busy = false;
		}
	}

	private void spread(boolean var1, Positions var2, int var3) {
		for(int var4 = var2.next; var4 < var3; ++var4) {
			long var5 = var2.list[var4];
			Chunk var7 = this.chunkAt(var5);
			if(var7 != null) {
				int var8 = lightAt(var7, var5, var1);
				int var9 = blockAt(var7, var5);
				int var10 = this.lightFor(var7, var5, var1, sourceAt(var7, var5, var9, var1), opacity(var9));
				if(var10 > var8) {
					this.brighten(var7, var5, var1, var10);
				} else if(var10 < var8) {
					this.darken(var7, var5, var1, var8);
				}
			}
		}

		for(int var11 = 15; var11 >= 0; --var11) {
			Positions var12 = this.darker[var11];

			for(int var13 = 0; var13 < var12.size; ++var13) {
				this.finishDarkening(var12.list[var13], var1, var11);
			}

			var12 = this.brighter[var11];

			for(int var14 = 0; var14 < var12.size; ++var14) {
				long var15 = var12.list[var14];
				Chunk var17 = this.chunkAt(var15);
				// If it changed again while it waited, it was queued again as well
				if(lightAt(var17, var15, var1) == var11) {
					this.redraw(var15);
					if(var11 > 1) {
						this.passOn(var17, var15, var1, var11);
					}
				}
			}
		}

	}

	/** This block had this much light and was set to 0. Finds what is left, and darkens the blocks that had their light from here. */
	private void finishDarkening(long var1, boolean var3, int var4) {
		Chunk var5 = this.chunkAt(var1);
		if(lightAt(var5, var1, var3) >= var4) {
			return;
		}

		int var6 = blockAt(var5, var1);
		int var7 = opacity(var6);
		int var8 = sourceAt(var5, var1, var6, var3);
		if(this.lightFor(var5, var1, var3, var8, var7) >= var4) {
			this.brighten(var5, var1, var3, var4);
			return;
		}

		for(int var9 = 0; var9 < 6; ++var9) {
			long var10 = var1 + SIDE[var9];
			Chunk var12 = this.neighbour(var5, var1, var10, var9);
			if(var12 == null) {
				noteEdge(var5, var1, var9, var3);
			} else if(var12 != NONE) {
				int var13 = lightAt(var12, var10, var3);
				if(var13 != 0) {
					if(var4 - opacity(blockAt(var12, var10)) >= var13) {
						this.darken(var12, var10, var3, var13);
					} else if(var7 < 15) {
						var8 = Math.max(var8, var13 - var7);
					}
				}
			}
		}

		this.brighten(var5, var1, var3, var8);
	}

	private void passOn(Chunk var1, long var2, boolean var4, int var5) {
		for(int var6 = 0; var6 < 6; ++var6) {
			long var7 = var2 + SIDE[var6];
			Chunk var9 = this.neighbour(var1, var2, var7, var6);
			if(var9 == null) {
				noteEdge(var1, var2, var6, var4);
			} else if(var9 != NONE) {
				int var10 = lightAt(var9, var7, var4);
				if(var10 < var5 - 1) {
					int var11 = opacity(blockAt(var9, var7));
					if(var11 < 15 && var5 - var11 > var10) {
						this.brighten(var9, var7, var4, var5 - var11);
					}
				}
			}
		}

	}

	/** The light this block should have, going by the blocks next to it. */
	private int lightFor(Chunk var1, long var2, boolean var4, int var5, int var6) {
		if(var6 >= 15 || var5 >= 15 - var6) {
			return var5;
		}

		for(int var7 = 0; var7 < 6; ++var7) {
			long var8 = var2 + SIDE[var7];
			Chunk var10 = this.neighbour(var1, var2, var8, var7);
			if(var10 != null && var10 != NONE) {
				var5 = Math.max(var5, lightAt(var10, var8, var4) - var6);
			}
		}

		return var5;
	}

	private void brighten(Chunk var1, long var2, boolean var4, int var5) {
		this.brighter[var5].add(var2);
		setLight(var1, var2, var4, var5);
	}

	private void darken(Chunk var1, long var2, boolean var4, int var5) {
		this.darker[var5].add(var2);
		setLight(var1, var2, var4, 0);
	}

	/** Neighbours in this chunk need no search. NONE: above or below the world. null: that chunk isn't loaded. */
	private static final Chunk NONE = new Chunk((World)null, 0, 0);

	private Chunk neighbour(Chunk var1, long var2, long var4, int var6) {
		if(var6 < 2) {
			return (var6 == 0 ? ((int)var2 & 255) == 0 : ((int)var2 & 255) == 255) ? NONE : var1;
		}

		// The chunk is the same unless one of the bits above the lowest four of x or z changed
		return ((var2 ^ var4) & CHUNK_BITS) == 0L ? var1 : this.chunkAt(var4);
	}

	private static final long CHUNK_BITS = ~(15L << 34 | 15L << 8 | 255L);

	private Chunk chunkAt(long var1) {
		int var3 = (int)(var1 >>> 34) - 30000000 >> 4;
		int var4 = (int)(var1 >>> 8 & 67108863L) - 30000000 >> 4;
		int var5 = var3 & 15 | (var4 & 15) << 4;
		Chunk var6 = this.chunks[var5];
		if(var6 != null && var6.xPosition == var3 && var6.zPosition == var4) {
			return var6;
		}

		if(!this.world.chunkProvider.chunkExists(var3, var4)) {
			return null;
		}

		var6 = this.world.chunkProvider.provideChunk(var3, var4);
		if(var6.isEmpty()) {
			return null;
		}

		return this.chunks[var5] = var6;
	}

	// x and z are 30000000 too high in a position, which is a multiple of 16
	private static int x(long var0) {
		return (int)(var0 >>> 34) & 15;
	}

	private static int z(long var0) {
		return (int)(var0 >>> 8) & 15;
	}

	private static int blockAt(Chunk var0, long var1) {
		ExtendedBlockStorage var3 = var0.getBlockStorageArray()[(int)var1 >> 4 & 15];
		return var3 == null ? 0 : var3.getExtBlockID(x(var1), (int)var1 & 15, z(var1));
	}

	private static int lightAt(Chunk var0, long var1, boolean var3) {
		int var4 = (int)var1 & 255;
		ExtendedBlockStorage var5 = var0.getBlockStorageArray()[var4 >> 4];
		if(var5 == null) {
			return var3 && var4 >= var0.heightMap[z(var1) << 4 | x(var1)] ? 15 : 0;
		}

		return var3 ? var5.getExtSkylightValue(x(var1), var4 & 15, z(var1)) : var5.getExtBlocklightValue(x(var1), var4 & 15, z(var1));
	}

	private static void setLight(Chunk var0, long var1, boolean var3, int var4) {
		var0.setLightValue(var3 ? EnumSkyBlock.Sky : EnumSkyBlock.Block, x(var1), (int)var1 & 255, z(var1), var4);
	}

	/** The light that comes from this block itself, or straight from the sky. */
	private static int sourceAt(Chunk var0, long var1, int var3, boolean var4) {
		return var4 ? (((int)var1 & 255) >= var0.heightMap[z(var1) << 4 | x(var1)] ? 15 : 0) : Block.lightValue[var3];
	}

	/** How much light this block takes away, 15 if none gets in. Light gets into solid blocks that shine, as it always did. */
	private static int opacity(int var0) {
		int var1 = Block.lightOpacity[var0];
		return var1 >= 15 ? (Block.lightValue[var0] > 0 ? 1 : 15) : Math.max(1, var1);
	}

	private void redraw(long var1) {
		if(this.world.isRemote) {
			int var3 = (int)var1 & 15;
			int var4 = x(var1);
			int var5 = z(var1);
			// Away from its section's sides, a block only shows in its own section
			if(var3 > 0 && var3 < 15 && var4 > 0 && var4 < 15 && var5 > 0 && var5 < 15) {
				long var6 = var1 & ~(15L << 34 | 15L << 8 | 15L);
				if(var6 == this.lastRedrawn) {
					return;
				}

				this.lastRedrawn = var6;
			}

			this.world.markBlockForRenderUpdate((int)(var1 >>> 34) - 30000000, (int)var1 & 255, (int)(var1 >>> 8 & 67108863L) - 30000000);
		}
	}

	/** Light changed next to land that isn't loaded. The chunk remembers where, and both sides are checked when it is. */
	private static void noteEdge(Chunk var0, long var1, int var3, boolean var4) {
		// The sky light of new land is checked in full when it is finished (WorldServer.finishSkyLight)
		if(!var0.worldObj.isRemote && (var0.skyLightFinished || !var4)) {
			if(var0.lightEdges == null) {
				var0.lightEdges = new int[4];
			}

			var0.lightEdges[var3 - 2] |= 1 << ((int)var1 >> 4 & 15) + (var4 ? 0 : 16);
			var0.isModified = true;
		}
	}

	/** This chunk was just loaded: checks the light along its sides where it changed while one of the two was missing. False if nowhere. */
	boolean checkEdges(Chunk var1) {
		boolean var7 = false;

		for(int var2 = 0; var2 < 4; ++var2) {
			int var3 = SIDE_X[var2 + 2];
			int var4 = SIDE_Z[var2 + 2];
			if(this.world.chunkProvider.chunkExists(var1.xPosition + var3, var1.zPosition + var4)) {
				Chunk var5 = this.world.chunkProvider.provideChunk(var1.xPosition + var3, var1.zPosition + var4);
				// Facing.oppositeSide of 2..5 is 3, 2, 5, 4
				int var6 = (var1.lightEdges == null ? 0 : var1.lightEdges[var2]) | (var5.lightEdges == null ? 0 : var5.lightEdges[var2 ^ 1]);
				if(var6 != 0) {
					var7 = true;
					this.checkEdge(var1, var3, var4, var6);
					this.checkEdge(var5, -var3, -var4, var6);
					if(var1.lightEdges != null) {
						var1.lightEdges[var2] = 0;
						var1.isModified = true;
					}

					if(var5.lightEdges != null) {
						var5.lightEdges[var2 ^ 1] = 0;
						var5.isModified = true;
					}
				}
			}
		}

		return var7;
	}

	/**
	 * The player's game: these sections of this chunk have just arrived. Their light is right, but that of the chunks next to it
	 * may not be: it was worked out here while this one was missing, or changed on the server because of blocks in this one.
	 * Checks the blocks right next to it whose light doesn't fit that of the blocks around them.
	 */
	void checkSides(Chunk var1, int var2) {
		boolean var3 = !this.world.provider.hasNoSky;

		for(int var4 = 2; var4 < 6; ++var4) {
			Chunk var5 = this.world.chunkProvider.provideChunk(var1.xPosition + SIDE_X[var4], var1.zPosition + SIDE_Z[var4]);
			if(!var5.isEmpty()) {
				for(int var6 = 0; var6 < 16; ++var6) {
					if((var2 >> var6 & 1) != 0 && (var1.getBlockStorageArray()[var6] != null || var5.getBlockStorageArray()[var6] != null)) {
						for(int var7 = 0; var7 < 256; ++var7) {
							int var8 = SIDE_X[var4] == 0 ? var7 & 15 : (SIDE_X[var4] > 0 ? 0 : 15);
							int var9 = SIDE_Z[var4] == 0 ? var7 & 15 : (SIDE_Z[var4] > 0 ? 0 : 15);
							long var10 = (long)((var5.xPosition << 4) + var8 + 30000000) << 34 | (long)((var5.zPosition << 4) + var9 + 30000000) << 8 | (long)((var6 << 4) + (var7 >> 4));
							long var12 = var10 + SIDE[var4 ^ 1];
							if(!this.fits(var5, var10, var1, var12, false)) {
								this.waiting[BLOCK].add(var10);
							}

							if(var3 && !this.fits(var5, var10, var1, var12, true)) {
								this.waiting[SKY].add(var10);
							}
						}
					}
				}
			}
		}

		// A chunk that is unloaded must not be kept here
		Arrays.fill(this.chunks, null);
	}

	/** Whether the first block's light is right, going by the second, which is next to it in another chunk, and by the others around it. */
	private boolean fits(Chunk var1, long var2, Chunk var4, long var5, boolean var7) {
		int var8 = lightAt(var1, var2, var7);
		int var9 = lightAt(var4, var5, var7);
		// Most blocks: all dark, or both under the open sky
		if(var8 == 0 && var9 < 2 || var7 && var8 == 15 && ((int)var2 & 255) >= var1.heightMap[z(var2) << 4 | x(var2)]) {
			return true;
		}

		int var10 = blockAt(var1, var2);
		return this.lightFor(var1, var2, var7, sourceAt(var1, var2, var10, var7), opacity(var10)) == var8;
	}

	private void checkEdge(Chunk var1, int var2, int var3, int var4) {
		for(int var5 = 0; var5 < 32; ++var5) {
			if((var4 >>> var5 & 1) != 0) {
				for(int var6 = 0; var6 < 256; ++var6) {
					int var7 = var2 == 0 ? var6 & 15 : (var2 > 0 ? 15 : 0);
					int var8 = var3 == 0 ? var6 & 15 : (var3 > 0 ? 15 : 0);
					this.check(var5 < 16 ? EnumSkyBlock.Sky : EnumSkyBlock.Block, (var1.xPosition << 4) + var7, ((var5 & 15) << 4) + (var6 >> 4), (var1.zPosition << 4) + var8);
				}
			}
		}

	}

	/**
	 * Checks every block of this chunk under the open sky that is dark. When something is put into a layer of nothing but air
	 * below a roof while land is made, such as under a monolith of Alpha, that layer begins without any light, and only the
	 * edges of the roof are looked at later.
	 */
	void checkUnlitSky(Chunk var1) {
		ExtendedBlockStorage[] var2 = var1.getBlockStorageArray();

		for(int var3 = 0; var3 < var2.length; ++var3) {
			if(var2[var3] != null) {
				for(int var4 = 0; var4 < 256; ++var4) {
					for(int var5 = Math.max(0, var1.heightMap[var4] - (var3 << 4)); var5 < 16; ++var5) {
						if(var2[var3].getExtSkylightValue(var4 & 15, var5, var4 >> 4) != 15) {
							this.check(EnumSkyBlock.Sky, (var1.xPosition << 4) + (var4 & 15), (var3 << 4) + var5, (var1.zPosition << 4) + (var4 >> 4));
						}
					}
				}
			}
		}

	}

	/** Checks every block of this chunk that shines but isn't lit yet: world generation puts lava into caves without a word. */
	void checkUnlitLamps(Chunk var1) {
		ExtendedBlockStorage[] var2 = var1.getBlockStorageArray();

		for(int var3 = 0; var3 < var2.length; ++var3) {
			if(var2[var3] != null && !var2[var3].isEmpty()) {
				for(int var4 = 0; var4 < 4096; ++var4) {
					int var5 = Block.lightValue[var2[var3].getExtBlockID(var4 & 15, var4 >> 8, var4 >> 4 & 15)];
					if(var5 > 0 && var2[var3].getExtBlocklightValue(var4 & 15, var4 >> 8, var4 >> 4 & 15) < var5) {
						this.check(EnumSkyBlock.Block, (var1.xPosition << 4) + (var4 & 15), (var3 << 4) + (var4 >> 8), (var1.zPosition << 4) + (var4 >> 4 & 15));
					}
				}
			}
		}

	}

	/**
	 * The player's game: the server sent these sections anew because much changed in them. Their own light is right, but nobody
	 * tells the blocks around them: those of other sections and chunks, and those now above or below the top of their column.
	 */
	void sectionsReplaced(Chunk var1, int var2, int[] var3) {
		int var4 = var1.xPosition << 4;
		int var5 = var1.zPosition << 4;

		for(int var6 = 0; var6 < 256; ++var6) {
			if(var1.heightMap[var6] != var3[var6]) {
				this.columnChanged(var1, var6 & 15, var6 >> 4, var3[var6], var1.heightMap[var6]);
			}
		}

		for(int var7 = 0; var7 < 16; ++var7) {
			if((var2 >> var7 & 1) != 0) {
				int var8 = var7 << 4;

				for(int var9 = 0; var9 < 256; ++var9) {
					int var10 = var9 & 15;
					int var11 = var9 >> 4;
					if(var7 > 0 && (var2 >> var7 - 1 & 1) == 0) {
						this.checkBoth(var4 + var10, var8 - 1, var5 + var11);
					}

					if((var2 >> var7 + 1 & 1) == 0) {
						this.checkBoth(var4 + var10, var8 + 16, var5 + var11);
					}

					this.checkBoth(var4 - 1, var8 + var10, var5 + var11);
					this.checkBoth(var4 + 16, var8 + var10, var5 + var11);
					this.checkBoth(var4 + var11, var8 + var10, var5 - 1);
					this.checkBoth(var4 + var11, var8 + var10, var5 + 16);
				}
			}
		}

	}

	private void checkBoth(int var1, int var2, int var3) {
		this.check(EnumSkyBlock.Sky, var1, var2, var3);
		this.check(EnumSkyBlock.Block, var1, var2, var3);
	}

	/** The top of this column moved: checks the blocks between the old and the new height. */
	void columnChanged(Chunk var1, int var2, int var3, int var4, int var5) {
		int var6 = Math.min(var4, var5);
		int var7 = Math.min(255, Math.max(var4, var5));
		int var8 = (var1.xPosition << 4) + var2;
		int var9 = (var1.zPosition << 4) + var3;
		ExtendedBlockStorage[] var10 = var1.getBlockStorageArray();

		for(int var11 = Math.max(0, var6 - 1); var11 <= var7; ++var11) {
			this.check(EnumSkyBlock.Sky, var8, var11, var9);
		}

		// A section of nothing but air stores no light: it changed along with the height, and nobody told the blocks around it.
		// Those under the open sky themselves don't need any.
		for(int var12 = var6; var12 < var7; ++var12) {
			if(var10[var12 >> 4] != null) {
				var12 |= 15;
				continue;
			}

			for(int var13 = 2; var13 < 6; ++var13) {
				int var14 = var8 + SIDE_X[var13];
				int var15 = var9 + SIDE_Z[var13];
				Chunk var16 = (var14 >> 4) == var1.xPosition && (var15 >> 4) == var1.zPosition ? var1 : (this.world.chunkProvider.chunkExists(var14 >> 4, var15 >> 4) ? this.world.chunkProvider.provideChunk(var14 >> 4, var15 >> 4) : null);
				if(var16 != null && !var16.isEmpty() && var12 < var16.heightMap[(var15 & 15) << 4 | var14 & 15]) {
					this.check(EnumSkyBlock.Sky, var14, var12, var15);
				}
			}

			if(this.world.isRemote && ((var12 & 15) == 15 || var12 == var7 - 1)) {
				this.world.markBlockRangeForRenderUpdate(var8, Math.max(var6, var12 & -16), var9, var8, var12, var9);
			}
		}

	}
}
