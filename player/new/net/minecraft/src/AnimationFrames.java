package net.minecraft.src;

import java.nio.IntBuffer;
import org.lwjgl.opengl.ARBCopyImage;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GLContext;

/**
 * Obsidian Edition: keeps the pictures of a moving texture, with their borders and smaller versions, on the graphics card. The
 * next one is then copied to the atlas there, instead of being worked out and sent again each time. Each is made when it is
 * first needed, so textures that are never seen take up nothing. Which textures move at all is decided before (TextureAtlasSprite.tickAnimation).
 *
 * The idea is from FoamFix (FastTextureAtlasSprite by Kobata and Adrian "asie" Siekierka, docs/licences/FOAMFIX.md).
 */
final class AnimationFrames {
	/** The atlas whose textures are moving right now, or 0. */
	static int atlas;
	/** Whether the graphics card can do it: -1 while that isn't known. */
	private static int supported = -1;
	private static boolean checked;

	private final int texture;
	private final int wide;
	private final int tall;
	private final int border;
	private final boolean[] ready;

	private AnimationFrames(int width, int height, int count, boolean bordered) {
		this.border = bordered ? BlockMipmaps.BORDER : 0;
		this.wide = bordered ? BlockMipmaps.getRoom(width) : width;
		this.tall = bordered ? BlockMipmaps.getRoom(height) : height;
		this.ready = new boolean[count];
		this.texture = GL11.glGenTextures();
		int levels = bordered ? BlockMipmaps.LEVELS : 0;
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, levels);

		for(int level = 0; level <= levels; ++level) {
			GL11.glTexImage2D(GL11.GL_TEXTURE_2D, level, GL11.GL_RGBA, this.wide >> level, this.tall * count >> level, 0, GL12.GL_BGRA, GL12.GL_UNSIGNED_INT_8_8_8_8_REV, (IntBuffer)null);
		}

		GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlas);
	}

	/** For this moving texture, or null if it can't be done. */
	static AnimationFrames make(int width, int height, int count, boolean bordered) {
		if(supported < 0) {
			supported = GLContext.getCapabilities().GL_ARB_copy_image ? 1 : 0;
		}

		int tall = bordered ? BlockMipmaps.getRoom(height) : height;
		return supported == 0 || tall * count > Minecraft.getGLMaximumTextureSize() ? null : new AnimationFrames(width, height, count, bordered);
	}

	/** Puts a picture on the atlas, which is bound. Whether that worked. */
	boolean show(int[] pixels, int picture, int width, int height, int x, int y) {
		if(supported == 0) {
			return false;
		}

		int from = picture * this.tall;
		if(!this.ready[picture]) {
			this.ready[picture] = true;
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
			if(this.border != 0) {
				BlockMipmaps.upload(pixels, width, height, this.border, from + this.border, true);
			} else {
				TextureUtil.uploadTextureSub(pixels, width, height, 0, from, false, false);
			}

			GL11.glBindTexture(GL11.GL_TEXTURE_2D, atlas);
		}

		int levels = this.border != 0 && Minecraft.getMinecraft().gameSettings.mipmaps > 0 ? BlockMipmaps.LEVELS : 0;

		for(int level = 0; level <= levels; ++level) {
			ARBCopyImage.glCopyImageSubData(this.texture, GL11.GL_TEXTURE_2D, level, 0, from >> level, 0, atlas, GL11.GL_TEXTURE_2D, level, x - this.border >> level, y - this.border >> level, 0, this.wide >> level, this.tall >> level, 1);
		}

		if(!checked) {
			// Some drivers say they can and then don't
			checked = true;
			if(GL11.glGetError() != GL11.GL_NO_ERROR) {
				supported = 0;
				Minecraft.getMinecraft().getLogAgent().logWarning("Moving textures are sent to the graphics card each time: it can't copy them");
				return false;
			}
		}

		return true;
	}

	void delete() {
		GL11.glDeleteTextures(this.texture);
	}
}
