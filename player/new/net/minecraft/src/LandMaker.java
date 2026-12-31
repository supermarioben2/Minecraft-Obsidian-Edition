package net.minecraft.src;

/**
 * Obsidian Edition: makes land in two steps, so that the longer one can be done ahead on other threads (LandAhead). The idea is
 * from C2ME (LGPL-3.0, see docs/licences/C2ME.md).
 */
interface LandMaker extends IChunkProvider {
	/** The shape of the land, its ground, caves and height map. Uses nothing of the world but its seed and settings. */
	Chunk beginChunk(int x, int z);

	/** What has to be done on the world's own thread, in the order the land comes into the world: where structures begin. */
	Chunk finishChunk(Chunk chunk);

	/** One that makes the same land, with arrays and biomes of its own, for use on another thread. */
	LandMaker another();
}
