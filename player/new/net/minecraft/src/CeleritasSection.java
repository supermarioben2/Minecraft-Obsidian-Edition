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
	final int x;
	final int y;
	final int z;
	/** Whether the chunk was missing (an EmptyChunk): then everything reads as air and dark, as EmptyChunk does. */
	private boolean missingChunk;
	/** Block ids and metadata, or null when the section has nothing stored (all air). */
	private int[] ids;
	private byte[] metadata;
	private NibbleArray blockLight;
	private NibbleArray skyLight;
	/** The section's coloured light (ColouredLight.sectionLevels), or null. */
	short[] colouredLight;
	private final int[] heightMap = new int[256];
	private final BiomeGenBase[] biomes = new BiomeGenBase[256];
	private final Short2ObjectOpenHashMap<TileEntity> tileEntities = new Short2ObjectOpenHashMap<TileEntity>();
	long lastUsed;

	CeleritasSection(World var1, int var2, int var3, int var4) {
		this.x = var2;
		this.y = var3;
		this.z = var4;
		Chunk var5 = var1.getChunkFromChunkCoords(var2, var4);
		this.missingChunk = var5 == null || var5 instanceof EmptyChunk;
		if(!this.missingChunk) {
			System.arraycopy(var5.heightMap, 0, this.heightMap, 0, 256);
			for(int var6 = 0; var6 < 16; ++var6) {
				for(int var7 = 0; var7 < 16; ++var7) {
					this.biomes[var6 << 4 | var7] = var1.getBiomeGenForCoords((var2 << 4) + var7, (var4 << 4) + var6);
				}
			}

			this.colouredLight = var3 >= 0 && var3 < 16 ? ColouredLight.sectionLevels(var5, var3) : null;
			ExtendedBlockStorage var8 = var3 >= 0 && var3 < 16 ? var5.getBlockStorageArray()[var3] : null;
			if(var8 != null) {
				this.copy(var5, var8);
			}
		}
	}

	private void copy(Chunk var1, ExtendedBlockStorage var2) {
		byte[] var3 = var2.getBlockLSBArray();
		NibbleArray var4 = var2.getBlockMSBArray();
		NibbleArray var5 = var2.getMetadataArray();
		this.ids = new int[4096];
		this.metadata = new byte[4096];
		this.blockLight = copyOf(var2.getBlocklightArray());
		this.skyLight = copyOf(var2.getSkylightArray());
		for(int var6 = 0; var6 < 4096; ++var6) {
			int var7 = var6 & 15;
			int var8 = var6 >> 8;
			int var9 = var6 >> 4 & 15;
			int var10 = var3[var6] & 255;
			if(var4 != null) {
				var10 |= var4.get(var7, var8, var9) << 8;
			}

			this.ids[var6] = var10;
			this.metadata[var6] = (byte)var5.get(var7, var8, var9);
			if(var10 > 0) {
				Block var11 = Block.blocksList[var10];
				if(var11 != null && var11.hasTileEntity()) {
					// As WorldRenderer does through ChunkCache: this also makes a block entity the client hasn't made yet
					// (a chest's, for example), so it must happen here, on the main thread.
					TileEntity var12 = var1.getChunkBlockTileEntity(var7, (this.y << 4) + var8, var9);
					if(var12 != null) {
						this.tileEntities.put((short)var6, var12);
					}
				}
			}
		}

		this.tileEntities.trim();
	}

	private static NibbleArray copyOf(NibbleArray var0) {
		return var0 == null ? null : new NibbleArray((byte[])var0.data.clone(), 4);
	}

	/** True when this section has blocks stored (Celeritas skips building sections without). */
	boolean hasBlocks() {
		return this.ids != null;
	}

	/** The game's own block light and the coloured light of a block, for ColouredLight.vertexLight: colours | block << 12. */
	int getLightAndColour(int var1) {
		int var2 = this.colouredLight == null ? 0 : this.colouredLight[var1];
		return this.blockLight == null ? var2 : var2 | (this.blockLight.data[var1 >> 1] >> ((var1 & 1) << 2) & 15) << 12;
	}

	int getBlockId(int var1, int var2, int var3) {
		return this.ids == null ? 0 : this.ids[var2 << 8 | var3 << 4 | var1];
	}

	int getBlockMetadata(int var1, int var2, int var3) {
		return this.metadata == null ? 0 : this.metadata[var2 << 8 | var3 << 4 | var1];
	}

	TileEntity getBlockTileEntity(int var1, int var2, int var3) {
		return this.tileEntities.isEmpty() ? null : (TileEntity)this.tileEntities.get((short)(var2 << 8 | var3 << 4 | var1));
	}

	BiomeGenBase getBiome(int var1, int var2) {
		return this.biomes[var2 << 4 | var1];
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
