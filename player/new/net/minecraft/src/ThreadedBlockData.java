package net.minecraft.src;

/**
 * One thread's copy of a block's bounds; see Block.bounds().
 *
 * Obsidian Edition: ported from Angelica's ThreadedBlockData (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Added: the owner thread, so Block can tell
 * whether a remembered copy belongs to the thread asking for it.
 */
final class ThreadedBlockData {
	public double minX;
	public double minY;
	public double minZ;
	public double maxX;
	public double maxY;
	public double maxZ;
	final Thread owner = Thread.currentThread();

	ThreadedBlockData(ThreadedBlockData var1) {
		if(var1 != null) {
			this.minX = var1.minX;
			this.minY = var1.minY;
			this.minZ = var1.minZ;
			this.maxX = var1.maxX;
			this.maxY = var1.maxY;
			this.maxZ = var1.maxZ;
		}
	}
}
