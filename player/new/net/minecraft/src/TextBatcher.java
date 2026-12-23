package net.minecraft.src;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: collects the letters of a text and draws them together, instead of one draw per letter.
 *
 * Adapted from Angelica 2.0.0-alpha25's BatchingFontRenderer by eigenraven (https://github.com/GTNewHorizons/Angelica,
 * LGPL-3.0, see docs/licences/ANGELICA.md).
 *
 * Changes from Angelica: FontRenderer still places every letter, so text looks exactly like 1.6.4's; quads are drawn in
 * the order they were added (Angelica sorts them by texture and draws shadows letter by letter); blending and the alpha
 * test are left as the caller set them, as vanilla does. The custom fonts and the smoothing shader aren't ported.
 */
final class TextBatcher {
	/** Per vertex: x, y, u, v as floats, then the colour as 4 bytes. */
	private static final int VERTEX_INTS = 5;
	private static final int VERTEX_BYTES = VERTEX_INTS * 4;
	private static final int QUAD_INTS = VERTEX_INTS * 4;
	private static final int MAX_QUADS = 2048;
	private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;
	/** Shared by every font: only the game's main thread draws text. */
	private static final ByteBuffer BYTES = BufferUtils.createByteBuffer(MAX_QUADS * QUAD_INTS * 4);
	private static final IntBuffer INTS = BYTES.asIntBuffer();
	private static final FloatBuffer POSITIONS = BYTES.asFloatBuffer();
	private static final FloatBuffer TEXTURE = floatsFrom(8);
	private static final ByteBuffer COLOURS = bytesFrom(16);

	private final TextureManager textures;
	private final FontSettings settings;
	/** Draws without smoothing, whatever the settings say (the font screens). */
	boolean plain;
	private final int[] data = new int[MAX_QUADS * QUAD_INTS];
	private int quads;
	/** Runs of quads that share a texture (a ResourceLocation, a CustomFont.Page, or null: plain colour), in drawing order. */
	private final Object[] runTexture = new Object[MAX_QUADS];
	private final int[] runStart = new int[MAX_QUADS];
	private int runs;
	private int depth;
	private float red;
	private float green;
	private float blue;
	private float alpha;
	private int packedColour;
	private boolean colourSet;

	TextBatcher(TextureManager textures, FontSettings settings) {
		this.textures = textures;
		this.settings = settings;
	}

	private static FloatBuffer floatsFrom(int offset) {
		ByteBuffer copy = BYTES.duplicate().order(ByteOrder.nativeOrder());
		copy.position(offset);
		return copy.slice().order(ByteOrder.nativeOrder()).asFloatBuffer();
	}

	private static ByteBuffer bytesFrom(int offset) {
		ByteBuffer copy = BYTES.duplicate();
		copy.position(offset);
		return copy.slice().order(ByteOrder.nativeOrder());
	}

	boolean isBatching() {
		return this.depth > 0;
	}

	/** Starts collecting. Can be nested: everything is drawn at the outermost end(). The OpenGL state must not change in between. */
	void begin() {
		++this.depth;
	}

	void end() {
		if(this.depth > 0 && --this.depth == 0) {
			this.flush();
			if(this.colourSet) {
				// vanilla leaves the last text colour set
				GL11.glColor4f(this.red, this.green, this.blue, this.alpha);
				this.colourSet = false;
			}
		}
	}

	void colour(float red, float green, float blue, float alpha) {
		this.red = red;
		this.green = green;
		this.blue = blue;
		this.alpha = alpha;
		this.colourSet = true;
		int r = toByte(red);
		int g = toByte(green);
		int b = toByte(blue);
		int a = toByte(alpha);
		this.packedColour = LITTLE_ENDIAN ? a << 24 | b << 16 | g << 8 | r : r << 24 | g << 16 | b << 8 | a;
	}

	private static int toByte(float value) {
		return value <= 0.0F ? 0 : value >= 1.0F ? 255 : (int)(value * 255.0F + 0.5F);
	}

	/** Adds a rectangle from (x, y) to (x2, y2); slant moves the top edge right and the bottom edge left (italics). */
	void quad(Object texture, float x, float y, float x2, float y2, float slant, float u, float v, float u2, float v2) {
		if(this.quads == MAX_QUADS) {
			this.flush();
		}

		if(this.runs == 0 || this.runTexture[this.runs - 1] != texture) {
			this.runTexture[this.runs] = texture;
			this.runStart[this.runs++] = this.quads;
		}

		int index = this.quads++ * QUAD_INTS;
		index = this.vertex(index, x + slant, y, u, v);
		index = this.vertex(index, x - slant, y2, u, v2);
		index = this.vertex(index, x2 - slant, y2, u2, v2);
		this.vertex(index, x2 + slant, y, u2, v);
	}

	private int vertex(int index, float x, float y, float u, float v) {
		this.data[index] = Float.floatToRawIntBits(x);
		this.data[index + 1] = Float.floatToRawIntBits(y);
		this.data[index + 2] = Float.floatToRawIntBits(u);
		this.data[index + 3] = Float.floatToRawIntBits(v);
		this.data[index + 4] = this.packedColour;
		return index + VERTEX_INTS;
	}

	private boolean isSmooth(Object texture) {
		return texture != null && !this.plain && this.settings.smooths(texture instanceof CustomFont.Page);
	}

	private void flush() {
		if(this.quads == 0) {
			return;
		}

		boolean soft = false;
		boolean smooth = false;
		for(int run = 0; run < this.runs; ++run) {
			boolean smoothRun = this.isSmooth(this.runTexture[run]);
			smooth |= smoothRun;
			soft |= smoothRun || this.runTexture[run] instanceof CustomFont.Page;
		}

		if(soft) {
			// soft edges need blending, which the game leaves off for most text
			GL11.glPushAttrib(GL11.GL_COLOR_BUFFER_BIT);
			if(!GL11.glIsEnabled(GL11.GL_BLEND)) {
				GL11.glEnable(GL11.GL_BLEND);
				GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			}

			smooth = smooth && TextSmoother.prepare(this.settings, this.data, this.quads, QUAD_INTS);
		}

		INTS.clear();
		INTS.put(this.data, 0, this.quads * QUAD_INTS);
		GL11.glVertexPointer(2, VERTEX_BYTES, POSITIONS);
		GL11.glTexCoordPointer(2, VERTEX_BYTES, TEXTURE);
		GL11.glColorPointer(4, true, VERTEX_BYTES, COLOURS);
		GL11.glEnableClientState(GL11.GL_VERTEX_ARRAY);
		GL11.glEnableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
		GL11.glEnableClientState(GL11.GL_COLOR_ARRAY);

		for(int run = 0; run < this.runs; ++run) {
			int start = this.runStart[run];
			int count = (run + 1 < this.runs ? this.runStart[run + 1] : this.quads) - start;
			Object texture = this.runTexture[run];
			if(texture == null) {
				GL11.glDisable(GL11.GL_TEXTURE_2D);
			} else if(texture instanceof CustomFont.Page) {
				((CustomFont.Page)texture).bind();
			} else {
				this.textures.bindTexture((ResourceLocation)texture);
			}

			if(smooth) {
				TextSmoother.use(this.isSmooth(texture));
			}

			GL11.glDrawArrays(GL11.GL_QUADS, start * 4, count * 4);
			if(texture == null) {
				GL11.glEnable(GL11.GL_TEXTURE_2D);
			}

			this.runTexture[run] = null;
		}

		if(smooth) {
			TextSmoother.finish();
		}

		if(soft) {
			GL11.glPopAttrib();
		}

		GL11.glDisableClientState(GL11.GL_VERTEX_ARRAY);
		GL11.glDisableClientState(GL11.GL_TEXTURE_COORD_ARRAY);
		GL11.glDisableClientState(GL11.GL_COLOR_ARRAY);
		this.quads = 0;
		this.runs = 0;
	}
}
