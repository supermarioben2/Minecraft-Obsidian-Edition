package net.minecraft.src;

import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: one thing that glides to where it was scrolled instead of jumping there. The idea and how it feels are
 * those of the Smooth Scrolling mod (docs/licences/SMOOTH-SCROLLING.md): quick at first, then softer. Equally fast at any
 * frame rate, and it costs one comparison while nothing moves.
 */
final class ScrollGlide {
	/** The settings go up to this many milliseconds, in steps. */
	static final int LONGEST = 600;
	static final int STEP = 50;
	private float at;
	private long last;

	/** Goes on towards the target, in GUI pixels. The time is how long nearly the whole way takes, in milliseconds; 0 jumps. */
	float follow(float target, int time) {
		long now = System.nanoTime();
		long passed = now - this.last;
		this.last = now;
		if(this.at != target) {
			// after 3 of these 95% is done; a long pause between two frames isn't made up for at once
			float left = (this.at - target) * (float)Math.exp((double)Math.min(passed, 100000000L) * -3.0E-6D / (double)Math.max(1, time));
			this.at = time <= 0 || Math.abs(left) < 0.1F ? target : target + left;
		}

		return this.at;
	}

	float get() {
		return this.at;
	}

	/** Is there at once. */
	void set(float position) {
		this.at = position;
	}

	/** To whole pixels of the screen, so that text and pictures stay sharp. */
	static float sharp(float position, float scale) {
		return (float)Math.round(position * scale) / scale;
	}

	static int getScale(Minecraft mc) {
		return new ScaledResolution(mc.gameSettings, mc.displayWidth, mc.displayHeight).getScaleFactor();
	}

	/** Nothing is drawn outside of this box, in GUI pixels, until endClip(). */
	static void clip(Minecraft mc, float left, float top, float right, float bottom) {
		float scale = (float)getScale(mc);
		int x = Math.max(0, Math.round(left * scale));
		int y = Math.max(0, mc.displayHeight - Math.round(bottom * scale));
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(x, y, Math.max(0, Math.round(right * scale) - x), Math.max(0, mc.displayHeight - Math.round(top * scale) - y));
	}

	static void endClip() {
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}
}
