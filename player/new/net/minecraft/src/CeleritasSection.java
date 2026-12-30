package net.minecraft.src;

import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;

/**
 * A copy of one 16x16x16 section of the world, made on the main thread, that a chunk-building thread can read while the
 * world goes on changing. Answers the same questions, with the same rules, as Chunk does for ChunkCache.
 *
 * Obsidian Edition: ported from Angelica's ClonedChunkSection (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Changed for 1.6.4: blocks are ids, and
 * light in a section with nothing stored follows Chunk.getSavedLightValue (the height map decides the sky light).
 */
final class CeleritasSection {
	private static final boolean[] HAS_TILE_ENTITY = blocksWithTileEntities();
	final int x;
	final int y;
	final int z;
	/** Whether the chunk was missing (an EmptyChunk): then everything reads as air and dark, as EmptyChunk does. */
	private boolean missingChunk;
	/** Block ids (the low eight bits, and the high four if any block needs them) and metadata, or null when the section has nothing stored (all air). */
	private byte[] ids;
	private NibbleArray highIds;
	private NibbleArray metadata;
	private NibbleArray blockLight;
	private NibbleArray skyLight;
	/** Obsidian Edition: the snow on blocks (SnowCover), or null. */
	private NibbleArray snow;
	/** The section's coloured light (ColouredLight.sectionLevels), or null. */
	short[] colouredLight;
	private final int[] heightMap = new int[256];
	private byte[] biomes;
	/** Made only for a section that has any: most have none. */
	private Short2ObjectOpenHashMap<TileEntity> tileEntities;
	long lastUsed;

	CeleritasSection(World var1, int var2, int var3, int var4) {
		this.x = var2;
		this.y = var3;
		this.z = var4;
		Chunk var5 = var1.getChunkFromChunkCoords(var2, var4);
		this.missingChunk = var5 == null || var5 instanceof EmptyChunk;
		if(!this.missingChunk) {
			System.arraycopy(var5.heightMap, 0, this.heightMap, 0, 256);
			byte[] var9 = var5.getBiomeArray();
			for(int var6 = 0; var6 < 256; ++var6) {
				if(var9[var6] == -1) {
					// Not known yet: asking for it stores it.
					var5.getBiomeGenForWorldCoords(var6 & 15, var6 >> 4, var1.provider.worldChunkMgr);
				}
			}

			this.biomes = (byte[])var5.getBiomeArray().clone();

			this.colouredLight = var3 >= 0 && var3 < 16 ? ColouredLight.sectionLevels(var5, var3) : null;
			ExtendedBlockStorage var8 = var3 >= 0 && var3 < 16 ? var5.getBlockStorageArray()[var3] : null;
			if(var8 != null) {
				this.copy(var5, var8);
			}
		}
	}

	private void copy(Chunk var1, ExtendedBlockStorage var2) {
		// Obsidian Edition: this runs on the main thread, and taking every block apart here made up most of the long frames
		// while flying over new land. The arrays are copied whole, and the builder's thread takes them apart as it reads.
		byte[] var3 = (byte[])var2.getBlockLSBArray().clone();
		NibbleArray var4 = copyOf(var2.getBlockMSBArray());
		this.ids = var3;
		this.highIds = var4;
		this.metadata = copyOf(var2.getMetadataArray());
		this.blockLight = copyOf(var2.getBlocklightArray());
		this.skyLight = copyOf(var2.getSkylightArray());
		this.snow = var1.worldObj.snowRules.covers ? copyOf(var2.snow) : null;
		for(int var6 = 0; var6 < 4096; ++var6) {
			int var10 = var3[var6] & 255;
			if(var4 != null) {
				var10 |= nibble(var4, var6) << 8;
			}

			if(HAS_TILE_ENTITY[var10]) {
				// As WorldRenderer does through ChunkCache: this also makes a block entity the client hasn't made yet
				// (a chest's, for example), so it must happen here, on the main thread.
				TileEntity var12 = var1.getChunkBlockTileEntity(var6 & 15, (this.y << 4) + (var6 >> 8), var6 >> 4 & 15);
				if(var12 != null) {
					if(this.tileEntities == null) {
						this.tileEntities = new Short2ObjectOpenHashMap<TileEntity>();
					}

					this.tileEntities.put((short)var6, var12);
				}
			}
		}
	}

	private static boolean[] blocksWithTileEntities() {
		boolean[] var0 = new boolean[Block.blocksList.length];

		for(int var1 = 1; var1 < var0.length; ++var1) {
			var0[var1] = Block.blocksList[var1] != null && Block.blocksList[var1].hasTileEntity();
		}

		return var0;
	}

	private static int nibble(NibbleArray var0, int var1) {
		return var0.getData()[var1 >> 1] >> ((var1 & 1) << 2) & 15;
	}

	private static NibbleArray copyOf(NibbleArray var0) {
		return var0 == null ? null : var0.copy();
	}

	/** True when this section has blocks stored (Celeritas skips building sections without). */
	boolean hasBlocks() {
		return this.ids != null;
	}

	/** The game's own block light and the coloured light of a block, for ColouredLight.vertexLight: colours | block << 12. */
	int getLightAndColour(int var1) {
		int var2 = this.colouredLight == null ? 0 : this.colouredLight[var1];
		return this.blockLight == null ? var2 : var2 | (this.blockLight.getData()[var1 >> 1] >> ((var1 & 1) << 2) & 15) << 12;
	}

	int getBlockId(int var1, int var2, int var3) {
		if(this.ids == null) {
			return 0;
		} else {
			int var4 = var2 << 8 | var3 << 4 | var1;
			return this.highIds == null ? this.ids[var4] & 255 : this.ids[var4] & 255 | nibble(this.highIds, var4) << 8;
		}
	}

	int getBlockMetadata(int var1, int var2, int var3) {
		return this.metadata == null ? 0 : nibble(this.metadata, var2 << 8 | var3 << 4 | var1);
	}

	int getSnowOn(int var1, int var2, int var3) {
		return this.snow == null ? 0 : nibble(this.snow, var2 << 8 | var3 << 4 | var1);
	}

	TileEntity getBlockTileEntity(int var1, int var2, int var3) {
		return this.tileEntities == null ? null : (TileEntity)this.tileEntities.get((short)(var2 << 8 | var3 << 4 | var1));
	}

	BiomeGenBase getBiome(int var1, int var2) {
		BiomeGenBase var3 = this.biomes == null ? null : BiomeGenBase.biomeList[this.biomes[var2 << 4 | var1] & 255];
		return var3 == null && !this.missingChunk ? BiomeGenBase.plains : var3;
	}

	/** Chunk.getSavedLightValue, for x and z in 0..15 and y the world height (0..255). */
	int getSavedLightValue(EnumSkyBlock var1, int var2, int var3, int var4, boolean var5) {
		if(this.missingChunk) {
			return 0;
		} else if(this.ids == null) {
			return var3 >= this.heightMap[var4 << 4 | var2] ? var1.defaultLightValue : 0;
		} else if(var1 == EnumSkyBlock.Sky) {
			return var5 ? 0 : this.skyLight.get(var2, var3 & 15, var4);
		} else {
			return var1 == EnumSkyBlock.Block ? this.blockLight.get(var2, var3 & 15, var4) : var1.defaultLightValue;
		}
	}

	/** Chunk.getBlockLightValue, for x and z in 0..15 and y the world height (0..255). */
	int getBlockLightValue(int var1, int var2, int var3, int var4, boolean var5) {
		if(this.missingChunk) {
			return 0;
		} else if(this.ids == null) {
			return !var5 && var4 < EnumSkyBlock.Sky.defaultLightValue ? EnumSkyBlock.Sky.defaultLightValue - var4 : 0;
		} else {
			int var6 = var5 ? 0 : this.skyLight.get(var1, var2 & 15, var3);
			var6 -= var4;
			int var7 = this.blockLight.get(var1, var2 & 15, var3);
			return var7 > var6 ? var7 : var6;
		}
	}
}
