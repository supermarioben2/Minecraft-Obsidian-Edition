package net.minecraft.src;

import java.util.Locale;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: the optional FPS display in the top left corner (Video Settings, "Show FPS", off by default).
 * Counter: frames in the last second. Graph: the time of each of the last 120 frames, with lines at 60 and 30 FPS.
 * Counter + Graph: both in one panel, with the average frame time of the last second. The frame times come
 * from the benchmark recorder ({@link Benchmark}), and while a benchmark records, the display says so. The idea of a
 * counter and a frame time graph comes from Minecraft: Silver Edition (MIT licence); this is our own design.
 */
public final class FpsDisplay {
	public static final int OFF = 0;
	public static final int COUNTER = 1;
	public static final int GRAPH = 2;
	public static final int BOTH = 3;
	public static final String[] NAMES = new String[]{"Off", "Counter", "Graph", "Counter + Graph"};
	/** Frames shown in the graph, one GUI pixel each. */
	private static final int BARS = 120;
	/** Graph height in GUI pixels for a frame of 1/30 s; slower frames are cut at 1/15 s. */
	private static final int SCALE = 30;

	private FpsDisplay() {
	}

	static int mode(GameSettings var0) {
		return var0.fpsDisplay >= OFF && var0.fpsDisplay <= BOTH ? var0.fpsDisplay : OFF;
	}

	/** In game, after the rest of the overlay. Hidden while the debug screen (F3) shows its own count. */
	public static void draw(Minecraft var0, FontRenderer var1) {
		int var2 = mode(var0.gameSettings);
		if(var2 != OFF && !var0.gameSettings.showDebugInfo) {
			String var3 = Minecraft.getDebugFPS() + " FPS";
			String var4 = Benchmark.running() ? String.format(Locale.ROOT, "\u00a7cREC %d:%02d", new Object[]{Integer.valueOf(Benchmark.secondsRecorded() / 60), Integer.valueOf(Benchmark.secondsRecorded() % 60)}) : null;
			if(var2 == COUNTER) {
				var1.drawStringWithShadow(var3, 2, 2, 16777215);
				if(var4 != null) {
					var1.drawStringWithShadow(var4, 2 + var1.getStringWidth(var3) + 6, 2, 16777215);
				}

			} else {
				int var5 = var2 == BOTH ? 12 : 0;
				int var6 = 2 + var5;
				int var7 = var6 + SCALE * 2;
				drawGraph(2, var6, var7, var2 == BOTH ? 2 : var6);
				if(var2 == BOTH) {
					long var8 = 0L;
					int var12 = 0;

					// the frames of the last second (at most the 240 kept)
					for(int var13 = 1; var13 <= Benchmark.recent.length && var8 < 1000000000L; ++var13) {
						long var14 = Benchmark.recent[(Benchmark.recentPos - var13 + Benchmark.recent.length) % Benchmark.recent.length];
						if(var14 <= 0L) {
							break;
						}

						var8 += var14;
						++var12;
					}

					String var15 = var12 == 0 ? "" : String.format(Locale.ROOT, "%.1f ms", new Object[]{Double.valueOf((double)var8 / (double)var12 / 1000000.0D)});
					var1.drawStringWithShadow(var3, 4, 4, 16777215);
					var1.drawStringWithShadow(var15, 2 + BARS - 2 - var1.getStringWidth(var15), 4, 11184810);
				}

				if(var4 != null) {
					var1.drawStringWithShadow(var4, 2 + BARS + 4, var2 == BOTH ? 4 : var6 + 2, 16777215);
				}

			}
		}
	}

	/** A dark panel from top to bottom, and the frame bars standing on the bottom. */
	private static void drawGraph(int var0, int var1, int var2, int var3) {
		Tessellator var4 = Tessellator.instance;
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		var4.startDrawingQuads();
		quad(var4, var0, var3, var0 + BARS, var2, 0, 110);
		int var5 = Benchmark.recent.length;

		for(int var6 = 0; var6 < BARS; ++var6) {
			long var7 = Benchmark.recent[(Benchmark.recentPos - BARS + var6 + var5) % var5];
			if(var7 > 0L) {
				int var9 = (int)Math.min((long)(var2 - var1), var7 * (long)SCALE / 33333333L);
				int var10 = var7 <= 16666667L ? 4243520 : (var7 <= 33333333L ? 14729280 : 14696512);
				quad(var4, var0 + var6, var2 - Math.max(1, var9), var0 + var6 + 1, var2, var10, 220);
			}
		}

		// 60 and 30 FPS
		quad(var4, var0, var2 - SCALE / 2, var0 + BARS, var2 - SCALE / 2 + 1, 16777215, 90);
		quad(var4, var0, var2 - SCALE, var0 + BARS, var2 - SCALE + 1, 16777215, 90);
		var4.draw();
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	private static void quad(Tessellator var0, int var1, int var2, int var3, int var4, int var5, int var6) {
		var0.setColorRGBA_I(var5, var6);
		var0.addVertex((double)var1, (double)var4, 0.0D);
		var0.addVertex((double)var3, (double)var4, 0.0D);
		var0.addVertex((double)var3, (double)var2, 0.0D);
		var0.addVertex((double)var1, (double)var2, 0.0D);
	}
}
