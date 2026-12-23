package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkStatus;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTracker;
import org.embeddedt.embeddium.impl.util.PositionUtil;

/**
 * Which loaded chunks Celeritas may build. A chunk whose neighbours have all arrived is "ready"; a chunk at the edge of
 * what is loaded is built too ("forced"), as the vanilla renderer does, so the edge of the world isn't left empty.
 *
 * Obsidian Edition: ported from Angelica's AngelicaChunkTracker (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasChunkTracker extends ChunkTracker {
	private final LongOpenHashSet chunkReadyForced = new LongOpenHashSet();

	public void onChunkStatusAdded(int var1, int var2, int var3) {
		long var4 = PositionUtil.packChunk(var1, var2);
		int var6 = this.chunkStatus.get(var4);
		int var7 = var6 | var3;
		if(var6 != var7) {
			this.chunkStatus.put(var4, var7);
			this.updateNeighbors(var1, var2);
		}
	}

	public void onChunkStatusRemoved(int var1, int var2, int var3) {
		long var4 = PositionUtil.packChunk(var1, var2);
		int var6 = this.chunkStatus.get(var4);
		int var7 = var6 & ~var3;
		if(var6 != var7) {
			if(var7 == this.chunkStatus.defaultReturnValue()) {
				this.chunkStatus.remove(var4);
			} else {
				this.chunkStatus.put(var4, var7);
			}

			this.updateNeighbors(var1, var2);
		}
	}

	private void updateNeighbors(int var1, int var2) {
		for(int var3 = -1; var3 <= 1; ++var3) {
			for(int var4 = -1; var4 <= 1; ++var4) {
				this.updateMerged(var3 + var1, var4 + var2);
			}
		}
	}

	private void updateMerged(int var1, int var2) {
		long var3 = PositionUtil.packChunk(var1, var2);
		int var5 = this.chunkStatus.get(var3);
		if(var5 != ChunkStatus.FLAG_ALL) {
			boolean var6 = this.chunkReady.remove(var3) | this.chunkReadyForced.remove(var3);
			if(var6 && !this.loadQueue.remove(var3)) {
				this.unloadQueue.add(var3);
			}
		} else {
			int var7 = var5;
			for(int var8 = -1; var8 <= 1; ++var8) {
				for(int var9 = -1; var9 <= 1; ++var9) {
					var7 &= this.chunkStatus.get(PositionUtil.packChunk(var8 + var1, var9 + var2));
				}
			}

			if(var7 == ChunkStatus.FLAG_ALL) {
				if((this.chunkReadyForced.add(var3) || this.chunkReady.add(var3)) && !this.unloadQueue.remove(var3)) {
					this.loadQueue.add(var3);
				}
			} else if((this.chunkReadyForced.add(var3) || this.chunkReady.remove(var3)) && !this.unloadQueue.remove(var3)) {
				this.loadQueue.add(var3);
			}
		}
	}

	public LongCollection getReadyChunks() {
		LongOpenHashSet var1 = new LongOpenHashSet(this.chunkReady);
		var1.addAll(this.chunkReadyForced);
		return LongSets.unmodifiable(var1);
	}
}
