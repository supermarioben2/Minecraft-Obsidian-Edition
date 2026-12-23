package net.minecraft.src;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

/**
 * Obsidian Edition: lowers the frame rate while nobody is looking at the game, to save power and heat.
 *
 * Ported from Angelica's FpsReducer and ReducerStateMachine (https://github.com/GTNewHorizons/Angelica),
 * licensed under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 *
 * States, as in Angelica: in the background 10 FPS, minimised 20 updates a second and nothing is drawn, no mouse or
 * keyboard input for 5 minutes 30 FPS. The player's own frame limit still applies when it is lower. Left out of the
 * port: Angelica's volume settings (all 100%, no change, by default) and its two key bindings (unbound by default).
 */
public final class FpsReducer {
	static final int OFF = 0;
	static final int FOCUSED = 1;
	static final int IDLE = 2;
	static final int UNFOCUSED = 3;
	static final int MINIMIZED = 4;
	static final int UNFOCUSED_FPS = 10;
	static final int MINIMIZED_FPS = 20;
	static final int IDLE_FPS = 30;
	static final long IDLE_TIMEOUT_NANOS = 5L * 60L * 1000000000L;
	private static int state = FOCUSED;
	private static long lastInputNanos = System.nanoTime();
	private static long lastMouseEvent;
	private static long lastKeyEvent;
	private static int lastMouseX = -1;
	private static int lastMouseY = -1;

	private FpsReducer() {
	}

	/** Works out the state once a frame, before drawing. */
	static void evaluateFrame(Minecraft mc) {
		long now = System.nanoTime();
		if(Display.isCreated()) {
			long mouseEvent = Mouse.isCreated() ? Mouse.getEventNanoseconds() : 0L;
			long keyEvent = Keyboard.isCreated() ? Keyboard.getEventNanoseconds() : 0L;
			int mouseX = Mouse.isCreated() ? Mouse.getX() : 0;
			int mouseY = Mouse.isCreated() ? Mouse.getY() : 0;
			if(mouseEvent != lastMouseEvent || keyEvent != lastKeyEvent || mouseX != lastMouseX || mouseY != lastMouseY) {
				lastInputNanos = now;
			}

			lastMouseEvent = mouseEvent;
			lastKeyEvent = keyEvent;
			lastMouseX = mouseX;
			lastMouseY = mouseY;
		}

		state = evaluate(mc.gameSettings.fpsReducer && !Benchmark.running() && Display.isCreated(), !Display.isCreated() || Display.isVisible(), !Display.isCreated() || Display.isActive(), now - lastInputNanos);
	}

	static int evaluate(boolean enabled, boolean visible, boolean active, long sinceInputNanos) {
		return !enabled ? OFF : (!visible ? MINIMIZED : (!active ? UNFOCUSED : (sinceInputNanos >= IDLE_TIMEOUT_NANOS ? IDLE : FOCUSED)));
	}

	/** The frame rate this state allows, or 0 for no limit of its own. */
	static int stateCap() {
		return state == UNFOCUSED ? UNFOCUSED_FPS : (state == MINIMIZED ? MINIMIZED_FPS : (state == IDLE ? IDLE_FPS : 0));
	}

	/** Combines the player's limit (0 for none) with the state's, as Angelica's mergeCap does. */
	static int mergeCap(int userFps, int stateFps) {
		return userFps == 0 ? stateFps : (stateFps == 0 ? userFps : Math.min(userFps, stateFps));
	}

	/** True while minimised: the game keeps running but draws nothing. */
	static boolean skipRender() {
		return state == MINIMIZED;
	}

	static int state() {
		return state;
	}
}
