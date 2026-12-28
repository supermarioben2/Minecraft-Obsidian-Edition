package net.minecraft.src;

import java.nio.IntBuffer;
import java.util.Arrays;
import org.lwjgl.opengl.EXTTextureFilterAnisotropic;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: smaller versions of the block textures for land further away (mipmaps), so it doesn't shimmer, and
 * anisotropic filtering, which keeps the ground sharp where it is seen at a flat angle. Only the world uses them: blocks
 * in menus, the hotbar and the hand stay as crisp as ever, and up close so does the land.
 *
 * After McplusMipmaps of Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md): colours are averaged by how
 * solid they are, so leaves get no dark edges, and each texture has a border around it, which repeats it. Without that, whatever
 * is read just outside of a texture would be its neighbour on the atlas, and show as a grid along the edges of blocks.
 */
final class BlockMipmaps {
	/** Around each texture. All places on the atlas are multiples of this, so that they stay whole in the smallest version. */
	static final int BORDER = 16;
	private static final int LEVELS = 4;
	static final String[] NAMES = new String[]{"options.off", "Low", "High"};
	static final int[] ANISOTROPIC = new int[]{1, 2, 4, 8, 16};
	private static final int[][] smaller = new int[LEVELS + 1][];
	private static IntBuffer buffer = GLAllocation.createDirectIntBuffer(64 * 64);
	/** Whether the atlas has borders and room for the smaller versions. It keeps them once made, so that settings can change at once. */
	private static boolean made;
	private static boolean tooLarge;
	private static boolean using;
	private static float most = -1.0F;

	private BlockMipmaps() {
	}

	/** Multisampling reads outside of textures too, so it needs the border. */
	static boolean isWanted() {
		GameSettings settings = Minecraft.getMinecraft().gameSettings;
		return settings.mipmaps > 0 || Antialiasing.isMultisampling(settings.antialiasing);
	}

	/** After a setting has changed. */
	static void update() {
		Minecraft mc = Minecraft.getMinecraft();
		if(isWanted() && !made && !tooLarge && mc.renderGlobal != null) {
			TextureObject atlas = mc.getTextureManager().getTexture(TextureMap.locationBlocksTexture);
			if(atlas != null) {
				// all textures have a new place now, which the land has to know
				mc.getTextureManager().loadTexture(TextureMap.locationBlocksTexture, atlas);
				mc.renderGlobal.loadRenderers();
			}
		}
	}

	/** The resource pack's textures don't fit on the atlas with a border. */
	static boolean isTooLarge() {
		return tooLarge;
	}

	static float mostAnisotropic() {
		if(most < 0.0F) {
			most = GLContext.getCapabilities().GL_EXT_texture_filter_anisotropic ? GL11.glGetFloat(EXTTextureFilterAnisotropic.GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT) : 1.0F;
		}

		return most;
	}

	/** The atlas of block textures is bound and has just been made. */
	static void prepare(boolean bordered, boolean didNotFit, int width, int height) {
		made = bordered;
		tooLarge = didNotFit;
		if(bordered) {
			// A new picture on the graphics card is smooth up close until told otherwise. The original upload does that, but isn't used here.
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);

			for(int level = 1; level <= LEVELS; ++level) {
				GL11.glTexImage2D(GL11.GL_TEXTURE_2D, level, GL11.GL_RGBA, Math.max(1, width >> level), Math.max(1, height >> level), 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)null);
			}

			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, LEVELS);
		}
	}

	/** The room a texture takes on the atlas. */
	static int getRoom(int size) {
		return size + 3 * BORDER - 1 & -BORDER;
	}

	/** Puts a texture with its border on the bound atlas, and its smaller versions. */
	static void upload(int[] pixels, int width, int height, int x, int y, boolean first) {
		if(Minecraft.getMinecraft().gameSettings.anaglyph) {
			pixels = TextureUtil.updateAnaglyph(pixels);
		}

		int wide = getRoom(width);
		int tall = getRoom(height);
		int[] all = room(0, wide * tall);

		// Around plants and the like goes their own edge: the opposite side would show as specks above them.
		boolean plant = hasHoles(pixels, width * height);

		for(int row = 0; row < tall; ++row) {
			int from = (plant ? Math.max(0, Math.min(height - 1, row - BORDER)) : Math.floorMod(row - BORDER, height)) * width;
			int to = row * wide;
			if(plant) {
				Arrays.fill(all, to, to + BORDER, pixels[from]);
				System.arraycopy(pixels, from, all, to + BORDER, width);
				Arrays.fill(all, to + BORDER + width, to + wide, pixels[from + width - 1]);
				continue;
			}

			int column = Math.floorMod(-BORDER, width);

			for(int done = 0; done < wide; column = 0) {
				int count = Math.min(width - column, wide - done);
				System.arraycopy(pixels, from + column, all, to + done, count);
				done += count;
			}
		}

		x -= BORDER;
		y -= BORDER;
		// a moving texture is sent again and again, so without mipmaps only what is seen
		int levels = first || Minecraft.getMinecraft().gameSettings.mipmaps > 0 ? LEVELS : 0;
		boolean holes = false;

		for(int level = 0; level < levels; ++level) {
			holes |= halve(smaller[level], wide >> level, tall >> level, room(level + 1, (wide >> level + 1) * (tall >> level + 1)));
		}

		// The graphics card mixes two sizes. A see-through spot, which is mostly black, would darken the edges of plants
		// that way, so it gets the colour of what is around it.
		for(int level = levels - 1; holes && level >= 0; --level) {
			fillHoles(smaller[level], wide >> level, tall >> level, smaller[level + 1]);
		}

		for(int level = 0; level <= levels; ++level) {
			send(level, smaller[level], x >> level, y >> level, wide >> level, tall >> level);
		}
	}

	private static boolean hasHoles(int[] pixels, int count) {
		for(int index = 0; index < count; ++index) {
			if(pixels[index] >>> 24 == 0) {
				return true;
			}
		}

		return false;
	}

	private static int[] room(int level, int size) {
		if(smaller[level] == null || smaller[level].length < size) {
			smaller[level] = new int[size];
		}

		return smaller[level];
	}

	private static void send(int level, int[] pixels, int x, int y, int width, int height) {
		int count = width * height;
		if(buffer.capacity() < count) {
			buffer = GLAllocation.createDirectIntBuffer(count);
		}

		buffer.clear();
		buffer.put(pixels, 0, count);
		buffer.flip();
		GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, level, x, y, width, height, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, buffer);
	}

	/** Returns whether anything is completely see-through. */
	private static boolean halve(int[] from, int width, int height, int[] to) {
		int index = 0;
		boolean holes = false;

		for(int y = 0; y < height; y += 2) {
			for(int x = 0; x < width; x += 2) {
				int at = y * width + x;
				int a = from[at];
				int b = from[at + 1];
				int c = from[at + width];
				int d = from[at + width + 1];
				holes |= a >>> 24 == 0 || b >>> 24 == 0 || c >>> 24 == 0 || d >>> 24 == 0;
				to[index++] = blend(a, b, c, d);
			}
		}

		return holes;
	}

	private static void fillHoles(int[] pixels, int width, int height, int[] half) {
		int count = width * height;

		for(int index = 0; index < count; ++index) {
			if(pixels[index] >>> 24 == 0) {
				pixels[index] = half[(index / width >> 1) * (width >> 1) + (index % width >> 1)] & 16777215;
			}
		}
	}

	static int blend(int a, int b, int c, int d) {
		int solidA = a >>> 24;
		int solidB = b >>> 24;
		int solidC = c >>> 24;
		int solidD = d >>> 24;
		int solid = solidA + solidB + solidC + solidD;
		if(solid == 0) {
			// nothing to see, but some blocks are drawn without looking at that
			return ((a >> 16 & 255) + (b >> 16 & 255) + (c >> 16 & 255) + (d >> 16 & 255) >> 2) << 16 | ((a >> 8 & 255) + (b >> 8 & 255) + (c >> 8 & 255) + (d >> 8 & 255) >> 2) << 8 | (a & 255) + (b & 255) + (c & 255) + (d & 255) >> 2;
		}

		int red = (a >> 16 & 255) * solidA + (b >> 16 & 255) * solidB + (c >> 16 & 255) * solidC + (d >> 16 & 255) * solidD;
		int green = (a >> 8 & 255) * solidA + (b >> 8 & 255) * solidB + (c >> 8 & 255) * solidC + (d >> 8 & 255) * solidD;
		int blue = (a & 255) * solidA + (b & 255) * solidB + (c & 255) * solidC + (d & 255) * solidD;
		int half = solid >> 1;
		return (solid + 2 >> 2) << 24 | (red + half) / solid << 16 | (green + half) / solid << 8 | (blue + half) / solid;
	}

	/** Before the land is drawn, with the atlas bound. */
	static void start() {
		GameSettings settings = Minecraft.getMinecraft().gameSettings;
		using = made && settings.mipmaps > 0;
		if(using) {
			// uploads of moving textures set this back
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, settings.mipmaps == 1 ? GL11.GL_NEAREST_MIPMAP_NEAREST : GL11.GL_NEAREST_MIPMAP_LINEAR);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, settings.mipmaps == 1 ? 2 : LEVELS);
			anisotropic(settings.anisotropic);
		}
	}

	/**
	 * Water and other see-through blocks, with the atlas bound: from far away anisotropic filtering reads far beyond the
	 * border, into empty places of the atlas, and water would get holes.
	 */
	static void seeThrough(boolean on) {
		if(using) {
			anisotropic(on ? 0 : Minecraft.getMinecraft().gameSettings.anisotropic);
		}
	}

	/** After the world and before the hand. */
	static void stop() {
		if(using) {
			using = false;
			Minecraft.getMinecraft().getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
			GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
			anisotropic(0);
		}
	}

	private static void anisotropic(int setting) {
		if(mostAnisotropic() > 1.0F) {
			GL11.glTexParameterf(GL11.GL_TEXTURE_2D, EXTTextureFilterAnisotropic.GL_TEXTURE_MAX_ANISOTROPY_EXT, Math.min(mostAnisotropic(), (float)ANISOTROPIC[setting]));
		}
	}
}
