package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.LongArrayList;

/**
 * Obsidian Edition: the last snow on new land. The original puts snow on each chunk before the chunks next to it have their
 * trees, so at the edges, leaves that came later stay green (MC-119599, fixed for later versions by Simple Snowy Fix, LGPL-3.0,
 * see docs/licences/SIMPLE-SNOWY-FIX.md; this is our own way). Snow that also lies below trees, on plants and on fences needs
 * the same wait. A chunk's snow is finished once all chunks around it have theirs, so nothing can be put on top of it any more,
 * and the land itself, which goes by what is already there, is the same as ever. Land from earlier versions is left as it is.
 */
final class LandSnow {
	private final ChunkProviderServer chunks;
	private final WorldServer world;
	private final ChunkProviderGenerate generator;
	/** Chunks that were just decorated or loaded; those around them may have all neighbours now. */
	private final LongArrayList changed = new LongArrayList();

	LandSnow(ChunkProviderServer chunks, WorldServer world, IChunkProvider generator) {
		this.chunks = chunks;
		this.world = world;
		this.generator = generator instanceof ChunkProviderGenerate ? (ChunkProviderGenerate)generator : null;
	}

	/** The land of this chunk, which reaches half into the next ones, has everything that grows and stands on it. */
	void decorated(Chunk chunk) {
		if(this.generator == null) {
			return;
		}

		for(int i = 0; i < 256; ++i) {
			if(this.generator.isSnowy((chunk.xPosition << 4) + 8 + (i & 15), 127, (chunk.zPosition << 4) + 8 + (i >> 4))) {
				chunk.snowWaits = true;
				break;
			}
		}

		this.changed.add(ChunkCoordIntPair.chunkXZ2Int(chunk.xPosition, chunk.zPosition));
	}

	void loaded(Chunk chunk) {
		if(this.generator != null && chunk.isTerrainPopulated) {
			this.changed.add(ChunkCoordIntPair.chunkXZ2Int(chunk.xPosition, chunk.zPosition));
		}
	}

	/** Not while any land is being decorated: what is around isn't finished then. */
	void finish() {
		while(!this.changed.isEmpty()) {
			long place = this.changed.removeLong(this.changed.size() - 1);
			int x = (int)(place & 4294967295L);
			int z = (int)(place >>> 32);
			for(int i = 0; i < 9; ++i) {
				Chunk chunk = this.chunks.getIfLoaded(x + i % 3 - 1, z + i / 3 - 1);
				if(chunk != null && chunk.snowWaits && this.hasAllAround(chunk)) {
					chunk.snowWaits = false;
					chunk.isModified = true;
					this.snow((chunk.xPosition << 4) + 8, (chunk.zPosition << 4) + 8);
				}
			}
		}
	}

	private boolean hasAllAround(Chunk chunk) {
		for(int i = 0; i < 9; ++i) {
			Chunk around = this.chunks.getIfLoaded(chunk.xPosition + i % 3 - 1, chunk.zPosition + i / 3 - 1);
			if(around == null || !around.isTerrainPopulated) {
				return false;
			}
		}

		return true;
	}

	private void snow(int left, int back) {
		boolean underTrees = this.world.snowRules.underTrees > 0;
		for(int i = 0; i < 256; ++i) {
			int x = left + (i & 15);
			int z = back + (i >> 4);
			int y = this.world.getPrecipitationHeight(x, z);
			if(y > 0 && this.generator.isSnowy(x, y, z)) {
				SnowCover.snowfall(this.world, x, y, z, 2);
				if(underTrees && this.world.getBlockId(x, y - 1, z) == Block.leaves.blockID) {
					SnowCover.snowUnderLeaves(this.world, x, y, z, 2);
				}
			}
		}
	}
}
