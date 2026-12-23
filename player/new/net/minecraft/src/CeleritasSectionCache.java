package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.Long2ReferenceLinkedOpenHashMap;

/**
 * Recently made section copies (CeleritasSection), so that the 27 builds that need a section (its own and its
 * neighbours') share one copy. A copy is dropped when its section changes, and after 5 seconds unused.
 *
 * Obsidian Edition: ported from Angelica's ClonedChunkSectionCache (https://github.com/GTNewHorizons/Angelica), licensed
 * under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasSectionCache {
	private static final int MAX_CACHE_SIZE = 512;
	private static final long MAX_CACHE_DURATION = 5000000000L;
	private final World world;
	private final Long2ReferenceLinkedOpenHashMap<CeleritasSection> byPosition = new Long2ReferenceLinkedOpenHashMap<CeleritasSection>();
	private long time;

	CeleritasSectionCache(World var1) {
		this.world = var1;
		this.time = System.nanoTime();
	}

	private static long key(int var0, int var1, int var2) {
		return ((long)var0 & 4194303L) << 42 | ((long)var1 & 1048575L) << 22 | (long)var2 & 4194303L;
	}

	synchronized void cleanup() {
		this.time = System.nanoTime();
		java.util.Iterator<CeleritasSection> var1 = this.byPosition.values().iterator();
		while(var1.hasNext()) {
			if(this.time > var1.next().lastUsed + MAX_CACHE_DURATION) {
				var1.remove();
			}
		}
	}

	synchronized CeleritasSection acquire(int var1, int var2, int var3) {
		long var4 = key(var1, var2, var3);
		CeleritasSection var6 = this.byPosition.getAndMoveToLast(var4);
		if(var6 == null) {
			while(this.byPosition.size() >= MAX_CACHE_SIZE) {
				this.byPosition.removeFirst();
			}

			var6 = new CeleritasSection(this.world, var1, var2, var3);
			this.byPosition.putAndMoveToLast(var4, var6);
		}

		var6.lastUsed = this.time;
		return var6;
	}

	synchronized void invalidate(int var1, int var2, int var3) {
		this.byPosition.remove(key(var1, var2, var3));
	}
}
