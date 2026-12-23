package net.minecraft.src;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: keeps the 3D shape of flat items (and their enchantment shine) on the graphics card. Vanilla
 * builds the shape of a held or dropped item from hundreds of small faces every frame.
 *
 * Ported from Angelica 2.0.0-alpha25's ItemRenderListManager (https://github.com/GTNewHorizons/Angelica), which is
 * itself from FalseTweaks:
 *
 *   This file is part of FalseTweaks. Copyright (C) 2022-2024 FalsePattern. All Rights Reserved.
 *   Modifications by Angelica in accordance with LGPL v3.0.
 *   FalseTweaks is free software: you can redistribute it and/or modify it under the terms of the GNU Lesser General
 *   Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option)
 *   any later version. It is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
 *   implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License
 *   for more details. See docs/licences/ANGELICA.md.
 *
 * Changes: shapes are kept in display lists instead of GTNHLib vertex buffers, in a LinkedHashMap instead of fastutil's,
 * and a shape is never recorded while another display list is being recorded.
 */
final class ItemRenderCache {
	/** Angelica's default cache size. */
	static final int CACHE_SIZE = 512;
	/** One minute. */
	private static final int EXPIRY_TICKS = 1200;
	/** Least recently used first. */
	private static final LinkedHashMap cache = new LinkedHashMap(64, 0.75F, true);
	private static final Key probe = new Key();
	private static int smallestExpiry;

	private ItemRenderCache() {
	}

	/** Draws the shape from the cache, recording it first if needed. Returns false if the caller should draw it itself. */
	static boolean render(float minU, float minV, float maxU, float maxV, int widthSubdivisions, int heightSubdivisions, float thickness) {
		probe.set(minU, minV, maxU, maxV, widthSubdivisions, heightSubdivisions, thickness);
		int time = elapsedTicks();
		Entry entry = (Entry)cache.get(probe);
		if(entry != null) {
			GL11.glCallList(entry.list);
			entry.expiry = time + EXPIRY_TICKS;
			// Prevent constant map lookups by only storing the expiry of the least recently used entry.
			if(time > smallestExpiry) {
				Iterator it = cache.entrySet().iterator();
				Entry oldest = (Entry)((Map.Entry)it.next()).getValue();
				smallestExpiry = oldest.expiry + 20;
				if(time > smallestExpiry) {
					it.remove();
					GLAllocation.deleteDisplayLists(oldest.list);
					smallestExpiry = cache.isEmpty() ? 0 : ((Entry)((Map.Entry)cache.entrySet().iterator().next()).getValue()).expiry + 20;
				}
			}

			return true;
		}

		if(GL11.glGetInteger(GL11.GL_LIST_INDEX) != 0) {
			return false;
		}

		if(cache.size() >= CACHE_SIZE) {
			Iterator it = cache.entrySet().iterator();
			entry = (Entry)((Map.Entry)it.next()).getValue();
			it.remove();
		} else {
			entry = new Entry(GLAllocation.generateDisplayLists(1));
		}

		cache.put(new Key(probe), entry);
		entry.expiry = time + EXPIRY_TICKS;
		GL11.glNewList(entry.list, GL11.GL_COMPILE);
		ItemRenderer.renderItemIn2DUncached(Tessellator.instance, minU, minV, maxU, maxV, widthSubdivisions, heightSubdivisions, thickness);
		GL11.glEndList();
		GL11.glCallList(entry.list);
		return true;
	}

	/** Frees every shape, for example when the item textures are packed again. */
	static void clear() {
		Iterator it = cache.values().iterator();
		while(it.hasNext()) {
			GLAllocation.deleteDisplayLists(((Entry)it.next()).list);
		}

		cache.clear();
		smallestExpiry = 0;
	}

	static int size() {
		return cache.size();
	}

	private static int elapsedTicks() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.thePlayer == null ? 0 : mc.thePlayer.ticksExisted;
	}

	private static final class Entry {
		final int list;
		int expiry;

		Entry(int list) {
			this.list = list;
		}
	}

	private static final class Key {
		float minU;
		float minV;
		float maxU;
		float maxV;
		int widthSubdivisions;
		int heightSubdivisions;
		float thickness;

		Key() {
		}

		Key(Key other) {
			this.set(other.minU, other.minV, other.maxU, other.maxV, other.widthSubdivisions, other.heightSubdivisions, other.thickness);
		}

		void set(float minU, float minV, float maxU, float maxV, int widthSubdivisions, int heightSubdivisions, float thickness) {
			this.minU = minU;
			this.minV = minV;
			this.maxU = maxU;
			this.maxV = maxV;
			this.widthSubdivisions = widthSubdivisions;
			this.heightSubdivisions = heightSubdivisions;
			this.thickness = thickness;
		}

		public boolean equals(Object o) {
			if(!(o instanceof Key)) {
				return false;
			}

			Key k = (Key)o;
			return Float.floatToIntBits(k.minU) == Float.floatToIntBits(this.minU) && Float.floatToIntBits(k.minV) == Float.floatToIntBits(this.minV) && Float.floatToIntBits(k.maxU) == Float.floatToIntBits(this.maxU) && Float.floatToIntBits(k.maxV) == Float.floatToIntBits(this.maxV) && k.widthSubdivisions == this.widthSubdivisions && k.heightSubdivisions == this.heightSubdivisions && Float.floatToIntBits(k.thickness) == Float.floatToIntBits(this.thickness);
		}

		public int hashCode() {
			int h = Float.floatToIntBits(this.minU);
			h = h * 31 + Float.floatToIntBits(this.minV);
			h = h * 31 + Float.floatToIntBits(this.maxU);
			h = h * 31 + Float.floatToIntBits(this.maxV);
			h = h * 31 + this.widthSubdivisions;
			h = h * 31 + this.heightSubdivisions;
			return h * 31 + Float.floatToIntBits(this.thickness);
		}
	}
}
