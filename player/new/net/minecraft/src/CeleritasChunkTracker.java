package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.LongCollection;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkStatus;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTracker;
import org.embeddedt.embeddium.impl.util.PositionUtil;

/**
 * Which chunks Celeritas may build: every loaded one. A chunk at the edge of what is loaded is built too, as the vanilla renderer
 * does, so the edge of the world isn't left empty; when its neighbour arrives, NetClientHandler has it built again.
 *
 * Obsidian Edition: ported from Angelica's AngelicaChunkTracker (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Changed: Angelica also tells the renderer when a
 * chunk's neighbours come or go, which changes nothing here. When neighbours left in the same frame, those messages cancelled
 * each other out, and the renderer kept most of the land that was gone.
 */
final class CeleritasChunkTracker extends ChunkTracker {
	public void onChunkStatusAdded(int var1, int var2, int var3) {
		long var4 = PositionUtil.packChunk(var1, var2);
		int var6 = this.chunkStatus.get(var4) | var3;
		this.chunkStatus.put(var4, var6);
		if(var6 == ChunkStatus.FLAG_ALL && this.chunkReady.add(var4) && !this.unloadQueue.remove(var4)) {
			this.loadQueue.add(var4);
		}
	}

	public void onChunkStatusRemoved(int var1, int var2, int var3) {
		long var4 = PositionUtil.packChunk(var1, var2);
		int var6 = this.chunkStatus.get(var4) & ~var3;
		if(var6 == this.chunkStatus.defaultReturnValue()) {
			this.chunkStatus.remove(var4);
		} else {
			this.chunkStatus.put(var4, var6);
		}

		if(var6 != ChunkStatus.FLAG_ALL && this.chunkReady.remove(var4) && !this.loadQueue.remove(var4)) {
			this.unloadQueue.add(var4);
		}
	}

	/** Only for a renderer that starts from nothing: what was still to be told to the one before it no longer matters. */
	public LongCollection getReadyChunks() {
		this.loadQueue.clear();
		this.unloadQueue.clear();
		return super.getReadyChunks();
	}
}
