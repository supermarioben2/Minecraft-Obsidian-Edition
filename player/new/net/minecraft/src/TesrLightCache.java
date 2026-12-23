package net.minecraft.src;

import java.util.Arrays;

/**
 * Obsidian Edition: remembers the light each block entity (chest, sign, ...) is drawn with, for one tick, instead of
 * looking it up again every frame. Light only changes when the world ticks, so the cache is dropped when the world's
 * time moves on.
 *
 * Ported from Angelica's TesrLightCache (https://github.com/GTNewHorizons/Angelica), licensed under the GNU Lesser
 * General Public License v3.0. See docs/licences/ANGELICA.md. Angelica keeps the values in a fastutil map, which
 * 1.6.4 doesn't have, so this has a small map of its own with the same keys; it counts the world's ticks instead of
 * the client's, and is only used from the drawing thread.
 */
final class TesrLightCache {
	private static final long EMPTY = Long.MIN_VALUE;
	private static long[] keys = newKeys(256);
	private static int[] values = new int[256];
	private static int size;
	private static World cachedWorld;
	private static long cachedTick = Long.MIN_VALUE;

	private TesrLightCache() {
	}

	private static long[] newKeys(int capacity) {
		long[] array = new long[capacity];
		Arrays.fill(array, EMPTY);
		return array;
	}

	static void clear() {
		if(size > 0) {
			Arrays.fill(keys, EMPTY);
			size = 0;
		}

		cachedWorld = null;
		cachedTick = Long.MIN_VALUE;
	}

	static int getLightBrightnessForSkyBlocks(World world, int x, int y, int z) {
		long tick = world.getTotalWorldTime();
		if(world != cachedWorld || tick != cachedTick) {
			clear();
			cachedWorld = world;
			cachedTick = tick;
		}

		long key = key(x, y, z);
		int mask = keys.length - 1;
		int slot = mix(key) & mask;

		while(keys[slot] != EMPTY) {
			if(keys[slot] == key) {
				return values[slot];
			}

			slot = slot + 1 & mask;
		}

		int packed = world.getLightBrightnessForSkyBlocks(x, y, z, 0);
		keys[slot] = key;
		values[slot] = packed;
		if(++size * 2 > keys.length) {
			grow();
		}

		return packed;
	}

	private static void grow() {
		long[] oldKeys = keys;
		int[] oldValues = values;
		keys = newKeys(oldKeys.length * 2);
		values = new int[oldKeys.length * 2];
		int mask = keys.length - 1;

		for(int i = 0; i < oldKeys.length; ++i) {
			if(oldKeys[i] != EMPTY) {
				int slot = mix(oldKeys[i]) & mask;
				while(keys[slot] != EMPTY) {
					slot = slot + 1 & mask;
				}

				keys[slot] = oldKeys[i];
				values[slot] = oldValues[i];
			}
		}

	}

	private static int mix(long key) {
		long h = key * -7046029254386353131L;
		return (int)(h ^ h >>> 32);
	}

	/** 26 bits for x and z cover the world border, 8 bits for y; no two positions share a key (as in Angelica). */
	private static long key(int x, int y, int z) {
		return (long)(x & 67108863) << 34 | (long)(y & 255) << 26 | (long)(z & 67108863);
	}
}
