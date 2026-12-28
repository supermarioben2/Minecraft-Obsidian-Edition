package net.minecraft.src;

import java.util.Arrays;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: Low Latency VSync. With VSync the game starts the next frame as soon as one is shown, so the mouse is
 * read nearly a whole refresh of the screen before that frame can be seen. This waits first, and starts the frame just
 * early enough to be ready in time, judged by the slowest of the last frames. When frames come too late it leaves more room.
 *
 * After Low Latency VSync of Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). Here the time between two
 * refreshes is measured, as the one the system reports can be that of another screen, and where the screen doesn't hold
 * frames back (a driver without VSync, or a screen with a variable refresh rate) nothing is waited for.
 */
final class LowLatency {
	private static final int FRAMES = 30;
	private static final long MILLISECOND = 1000000L;
	private static final long LEAST_ROOM = 3000000L;
	private static final long RETRY = 10000L * MILLISECOND;
	private static final long[] work = new long[FRAMES];
	private static final long[] gaps = new long[FRAMES];
	private static int workIndex;
	/** How many frames have been measured, FRAMES when done. */
	private static int measured;
	private static int held;
	/** How many frames in a row missed a refresh. */
	private static int missed;
	/** How many frames in a row were only just in time. */
	private static int close;
	/** Grows when more than one in five frames misses a refresh. */
	private static int late;
	/** The time between two refreshes, or 0 if the screen doesn't hold frames back. */
	private static long period;
	private static long measuredAt;
	private static long room;
	private static long workStart;
	private static long lastShown;
	private static int place;
	/** What was waited for in the last frame, for tests. */
	static long lastWait;

	private LowLatency() {
	}

	/** Whether this frame is shown by show, at its end. */
	static boolean isOn(Minecraft mc) {
		GameSettings settings = mc.gameSettings;
		boolean on = settings.lowLatencyVsync && settings.enableVsync && mc.theWorld != null && !Benchmark.running() && FpsReducer.stateCap() == 0 && Display.isActive() && Display.isVisible();
		if(on && settings.limitFramerate > 0) {
			// a lower limit than the screen's sets the pace instead
			on = 1000000000L / (long)EntityRenderer.performanceToFps(settings.limitFramerate) <= reported() + MILLISECOND / 2L;
		}

		if(!on && lastShown != 0L) {
			forget();
		}

		return on;
	}

	private static void forget() {
		measured = held = missed = close = late = workIndex = 0;
		period = workStart = lastShown = lastWait = 0L;
		room = LEAST_ROOM;
		Arrays.fill(work, 0L);
	}

	private static long reported() {
		DisplayMode mode = Display.isFullscreen() ? Display.getDisplayMode() : Display.getDesktopDisplayMode();
		return 1000000000L / (long)(mode != null && mode.getFrequency() > 0 ? mode.getFrequency() : 60);
	}

	/** Shows the finished frame, and waits until it is time to begin the next one. */
	static void show() {
		// on another screen, or in another window
		int now = ((Display.getX() * 31 + Display.getY()) * 31 + Display.getWidth()) * 31 + Display.getHeight();
		if(now != place || lastShown == 0L) {
			place = now;
			forget();
		}

		if(measured == FRAMES && period == 0L) {
			// nothing to win here: waiting for each frame would only cost FPS, so this is the original VSync for a while
			Display.update();
			if(System.nanoTime() - measuredAt > RETRY) {
				forget();
			}

			return;
		}

		// the graphics card's part of the work: without this it would look as if the screen held the frame back
		GL11.glFinish();
		long start = System.nanoTime();
		if(workStart != 0L) {
			work[workIndex++ % FRAMES] = start - workStart;
		}

		Display.update(false);
		// until this frame is on its way to the screen, which with VSync is the next refresh
		GL11.glFinish();
		long shown = System.nanoTime();
		if(measured < FRAMES) {
			measure(shown, shown - start);
		} else {
			waitFor(shown - start, shown);
		}

		lastShown = shown;
		Display.processMessages();
		if(Mouse.isCreated()) {
			Mouse.poll();
		}

		if(Keyboard.isCreated()) {
			Keyboard.poll();
		}

		workStart = System.nanoTime();
	}

	private static void measure(long shown, long blocked) {
		lastWait = 0L;
		if(lastShown == 0L) {
			return;
		}

		gaps[measured++] = shown - lastShown;
		if(blocked > MILLISECOND / 4L) {
			++held;
		}

		if(measured == FRAMES) {
			long[] sorted = (long[])gaps.clone();
			Arrays.sort(sorted);
			long middle = sorted[FRAMES / 2];
			long told = reported();
			measuredAt = shown;
			// slower than the screen: the game couldn't keep up while this was measured
			period = held < FRAMES / 2 || middle < 2L * MILLISECOND ? 0L : (middle > told + told / 3L ? told : middle);
		}
	}

	private static void waitFor(long blocked, long shown) {
		long most = Math.max(LEAST_ROOM, period / 2L);
		if(shown - lastShown > period + period / 2L) {
			// a refresh was missed: more room at once, which is given back slowly
			room = Math.min(most, room + 2L * MILLISECOND);
			late += 5;
			if(++missed >= FRAMES) {
				// again and again: perhaps the screen isn't what it was
				measured = held = missed = 0;
			}
		} else {
			if(blocked < MILLISECOND) {
				// only just in time: once is harmless, but again and again frames slip later until a refresh gets none
				if(++close >= 3) {
					close = 0;
					room = Math.min(most, room + MILLISECOND);
				}
			} else {
				close = 0;
				room = Math.max(LEAST_ROOM, room - MILLISECOND / 500L);
			}

			missed = 0;
		}

		if(late > 0) {
			--late;
		}

		if(late > 4 * FRAMES) {
			// the computer often can't keep up with the screen
			period = lastWait = 0L;
			late = 0;
			measuredAt = shown;
			return;
		}

		long slowest = 0L;
		for(long time : work) {
			slowest = Math.max(slowest, time);
		}

		long wait = period - slowest - room;
		lastWait = 0L;
		if(wait < MILLISECOND) {
			return;
		}

		lastWait = wait;
		long until = shown + wait;

		try {
			// sleeping is only exact to about a millisecond
			long sleep = wait / MILLISECOND - 2L;
			if(sleep > 0L) {
				Thread.sleep(sleep);
			}
		} catch (InterruptedException problem) {
			Thread.currentThread().interrupt();
		}

		while(System.nanoTime() < until) {
			Thread.yield();
		}
	}
}
