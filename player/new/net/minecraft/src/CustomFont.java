package net.minecraft.src;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: a font from the player's computer, drawn into pictures of 128 letters as they are needed.
 * Adapted from Angelica's FontProviderCustom (LGPL-3.0). The pictures stay in memory instead of a folder, only letters the
 * font has are used (the Minecraft font fills in the rest), and letters are measured exactly.
 */
class CustomFont {
	private static final int PAGE_SIZE = 128;
	private final FontSettings settings;
	private final Font font;
	private final int quality;
	private final Page[] pages = new Page[65536 / PAGE_SIZE];

	CustomFont(FontSettings settings, Font font) {
		this.settings = settings;
		this.quality = settings.quality.asInt();
		this.font = font.deriveFont((float)this.quality);
	}

	Font getFont() {
		return this.font;
	}

	/** 128 letters in one picture. */
	class Page {
		private final boolean[] has = new boolean[PAGE_SIZE];
		private final int[] left = new int[PAGE_SIZE];
		private final int[] top = new int[PAGE_SIZE];
		private final int[] advance = new int[PAGE_SIZE];
		private BufferedImage picture;
		private int texture;
		private int imageWidth;
		private int imageHeight;
		private int padding;
		private int lineHeight;

		private Page(int first) {
			int count = 0;
			for(int i = 0; i < PAGE_SIZE; ++i) {
				char letter = (char)(first + i);
				this.has[i] = !Character.isISOControl(letter) && !Character.isSurrogate(letter) && letter != 167 && CustomFont.this.font.canDisplay(letter);
				if(this.has[i]) {
					++count;
				}
			}

			if(count == 0) {
				return;
			}

			BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
			Graphics2D graphics = image.createGraphics();
			graphics.setFont(CustomFont.this.font);
			FontMetrics metrics = graphics.getFontMetrics();
			graphics.dispose();
			this.lineHeight = Math.max(1, metrics.getHeight());
			this.padding = Math.max(1, CustomFont.this.quality / 6);
			int columns = (int)Math.ceil(Math.sqrt((double)count) * 1.5D);
			int cellHeight = this.lineHeight + 2 * this.padding;
			int x = 0;
			int y = 0;
			int column = 0;
			for(int i = 0; i < PAGE_SIZE; ++i) {
				if(this.has[i]) {
					if(column == columns) {
						column = 0;
						x = 0;
						y += cellHeight;
					}

					this.advance[i] = metrics.charWidth((char)(first + i));
					this.left[i] = x;
					this.top[i] = y;
					x += this.advance[i] + 2 * this.padding;
					this.imageWidth = Math.max(this.imageWidth, x);
					++column;
				}
			}

			this.imageHeight = y + cellHeight;
			image = new BufferedImage(this.imageWidth, this.imageHeight, BufferedImage.TYPE_INT_ARGB);
			graphics = image.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			graphics.setFont(CustomFont.this.font);
			for(int i = 0; i < PAGE_SIZE; ++i) {
				if(this.has[i]) {
					graphics.setClip(this.left[i], this.top[i], this.advance[i] + 2 * this.padding, cellHeight);
					graphics.drawString(String.valueOf((char)(first + i)), this.left[i] + this.padding, this.top[i] + this.padding + metrics.getAscent());
				}
			}

			graphics.dispose();
			// Only the see-through part shapes a letter. Black in the empty pixels would darken the edges.
			int[] pixels = image.getRGB(0, 0, this.imageWidth, this.imageHeight, (int[])null, 0, this.imageWidth);
			for(int i = 0; i < pixels.length; ++i) {
				pixels[i] |= 16777215;
			}

			image.setRGB(0, 0, this.imageWidth, this.imageHeight, pixels, 0, this.imageWidth);
			this.picture = image;
		}

		/** Main thread only: the picture goes to the graphics card the first time it is drawn. */
		void bind() {
			if(this.picture != null) {
				this.texture = TextureUtil.glGenTextures();
				TextureUtil.uploadTextureImageAllocate(this.texture, this.picture, true, true);
				this.picture = null;
			} else {
				GL11.glBindTexture(GL11.GL_TEXTURE_2D, this.texture);
			}
		}
	}

	private Page page(char letter) {
		int index = letter / PAGE_SIZE;
		Page page = this.pages[index];
		if(page == null) {
			page = this.pages[index] = new Page(index * PAGE_SIZE);
		}

		return page;
	}

	static boolean isSpace(char letter) {
		return letter == 32 || letter == 160 || letter == 8239;
	}

	boolean has(char letter) {
		return isSpace(letter) || this.page(letter).has[letter % PAGE_SIZE];
	}

	/** Game pixels for each pixel of the pictures: at size 1 a line of text is 12 game pixels high, like Angelica's default. */
	private float scale(Page page) {
		return 12.0F * this.settings.size.get() / (float)page.lineHeight;
	}

	float width(char letter) {
		if(isSpace(letter)) {
			return 4.0F * this.settings.wordSpacing.get();
		}

		Page page = this.page(letter);
		return Math.max(0.0F, (float)page.advance[letter % PAGE_SIZE] * this.scale(page) * this.settings.width.get() + this.settings.spacing.get());
	}

	/** Adds a letter; (x, y) is where the Minecraft font's letter would start. */
	void draw(TextBatcher batcher, char letter, float x, float y, boolean italic, boolean bold, boolean shadow) {
		if(isSpace(letter)) {
			return;
		}

		Page page = this.page(letter);
		int index = letter % PAGE_SIZE;
		float scale = this.scale(page);
		float scaleX = scale * this.settings.width.get();
		int pixelsWide = page.advance[index] + 2 * page.padding;
		int pixelsHigh = page.lineHeight + 2 * page.padding;
		float left = x - (float)page.padding * scaleX;
		// centred on the 8 pixel high Minecraft letter
		float top = y + 4.0F - (float)pixelsHigh * scale / 2.0F;
		float u = (float)page.left[index] / (float)page.imageWidth;
		float v = (float)page.top[index] / (float)page.imageHeight;
		float u2 = (float)(page.left[index] + pixelsWide) / (float)page.imageWidth;
		float v2 = (float)(page.top[index] + pixelsHigh) / (float)page.imageHeight;
		int copies = shadow ? this.settings.shadowCopies.asInt() : 1;
		int thickness = bold ? this.settings.boldCopies.asInt() : 0;
		for(int copy = 1; copy <= copies; ++copy) {
			// the game already moved the shadow one pixel right and down
			float offset = shadow ? this.settings.shadowDistance.get() * (float)copy / (float)copies - 1.0F : 0.0F;
			for(int i = 0; i <= thickness; ++i) {
				float shift = offset + (thickness == 0 ? 0.0F : (float)i / (float)thickness);
				batcher.quad(page, left + shift, top + offset, left + shift + (float)pixelsWide * scaleX, top + offset + (float)pixelsHigh * scale, italic ? 1.0F : 0.0F, u, v, u2, v2);
			}
		}

	}

	/** Main thread only. */
	void delete() {
		for(int i = 0; i < this.pages.length; ++i) {
			if(this.pages[i] != null && this.pages[i].texture != 0) {
				GL11.glDeleteTextures(this.pages[i].texture);
			}

			this.pages[i] = null;
		}

	}
}
