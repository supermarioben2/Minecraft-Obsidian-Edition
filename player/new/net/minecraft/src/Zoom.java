package net.minecraft.src;

/**
 * Obsidian Edition: hold the zoom key to look closer; the mouse wheel zooms further in or out.
 *
 * Ported from Angelica's Zoom (https://github.com/GTNewHorizons/Angelica, LGPL-3.0, see docs/licences/ANGELICA.md).
 * Changes: the key is read once a frame instead of through Forge events, the key is C by default (Angelica leaves it
 * unset), and the arm, what it holds and the crosshair are hidden while zooming.
 */
final class Zoom {
	private static final float MIN = 1.0F;
	private static final float MAX = 64.0F;
	private static final float STEP = 1.2F;
	private static final float DEFAULT = 4.0F;
	private static final float SNAP = 0.001F;
	/** Angelica's default smooth zoom speed. */
	private static final int SMOOTH_SPEED = 20;
	private static float zoom = DEFAULT;
	private static float current = 1.0F;
	private static long lastNanos;
	private static boolean active;

	private Zoom() {
	}

	static boolean isActive() {
		return active;
	}

	/** From the press of the key until the view has glided back: the arm and the crosshair aren't drawn meanwhile. */
	static boolean isZoomed() {
		return active || current > 1.0001F;
	}

	/** Once a frame, before the camera is moved. Returns true when a zoom has just ended. */
	static boolean update(Minecraft mc) {
		GameSettings settings = mc.gameSettings;
		boolean wasActive = active;
		active = settings.zoom && mc.currentScreen == null && mc.theWorld != null && settings.keyBindZoom.pressed;
		if(!active) {
			zoom = DEFAULT;
		}

		long now = System.nanoTime();
		float seconds = lastNanos == 0L ? 0.0F : (float)(now - lastNanos) / 1.0E9F;
		lastNanos = now;
		float target = active ? zoom : 1.0F;
		if(seconds <= 0.0F || !settings.zoomSmooth) {
			current = target;
		} else {
			// A long frame doesn't make the zoom jump.
			seconds = Math.min(seconds, 0.1F);
			current += (target - current) * (1.0F - (float)Math.exp((double)(-seconds * (float)SMOOTH_SPEED)));
			if(Math.abs(target - current) < SNAP) {
				current = target;
			}
		}

		return wasActive && !active;
	}

	/** The mouse wheel turned while zooming. */
	static void scroll(int wheel) {
		if(wheel != 0) {
			zoom = Math.max(MIN, Math.min(MAX, zoom * (wheel > 0 ? STEP : 1.0F / STEP)));
		}
	}

	static float applyToFov(float fov) {
		return current > 1.0001F ? fov / current : fov;
	}

	static float mouseSpeed() {
		return active ? 1.0F / (1.0F + 0.2F * (zoom - MIN)) : 1.0F;
	}
}
