package net.minecraft.src;

import java.io.File;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: the benchmark recorder. Typing /benchmark in chat starts recording every frame's time; typing it
 * again, leaving the world, quitting or a crash saves benchmarks/benchmark_&lt;date&gt;.txt: average FPS, 1% and 0.1%
 * lows, frame time percentiles, stutters, server tick times (single player and hosting), memory, the slowest frames
 * with what they spent their time on, and one line per second to find where it stuttered.
 *
 * The command is handled by the game itself, so it works on any server. The report follows Minecraft: Silver
 * Edition's benchmark (MIT licence); the code is our own. It also keeps the last frame times for the FPS graph
 * ({@link FpsDisplay}), so the graph and the recorder measure frames at the same moment.
 *
 * The report holds the game's settings, the Java version, the operating system's name, the graphics card's name and
 * the player's position, so it can be compared and shared. It holds no names, folders or addresses.
 */
public final class Benchmark {
	/** Parts of a frame, in nanoseconds: game ticks, server packets read (most of them during ticks), chunk rebuilds. */
	static final int TICKS = 0;
	static final int PACKETS = 1;
	static final int CHUNKS = 2;
	/** How many of the slowest frames the report lists. */
	private static final int SLOWEST = 15;

	/** The last 240 frame times (ns), for the FPS graph. Filled whether or not a benchmark runs. */
	static final long[] recent = new long[240];
	static int recentPos;
	private static long lastFrameNs;

	private static boolean on;
	private static Thread gameThread;
	private static long startNs;
	private static long secondStartNs;
	private static float[] frames = new float[1 << 16];
	private static int count;
	private static int secondFirst;
	private static int secondBuilds;
	private static long secondLate;
	private static MinecraftServer secondServer;
	private static int lastServerTick;
	private static long maxMemory;
	private static String startInfo;
	private static final List seconds = new ArrayList();
	private static final List serverTicks = new ArrayList();
	private static final long[] part = new long[3];
	/** Time and count per packet kind over the run, and time per kind in the current frame. */
	private static final long[] packetNs = new long[256];
	private static final long[] packetCount = new long[256];
	private static final long[] framePacketNs = new long[256];
	/** The slowest frames: frame ms, ticks ms, packets ms, chunks ms, seconds since the start, slowest packet kind, its ms. */
	private static final List slowest = new ArrayList();
	/** Chunk sections rebuilt (WorldRenderer.updateRenderer), counted for the per-second lines. */
	static int chunkBuilds;
	/** The last saved report: its summary line and file (the tests read them). */
	static String lastSummary = "";
	static File lastFile;

	private Benchmark() {
	}

	public static boolean running() {
		return on;
	}

	/** Seconds since the benchmark started, for the FPS display. */
	static int secondsRecorded() {
		return on ? (int)((System.nanoTime() - startNs) / 1000000000L) : 0;
	}

	/** Chat: true if the message was /benchmark, which then never goes to the server. */
	public static boolean command(Minecraft var0, String var1) {
		String var2 = var1.trim().toLowerCase(Locale.ROOT);
		if(!var2.equals("/benchmark") && !var2.startsWith("/benchmark ")) {
			return false;
		} else {
			if(on) {
				stop(var0);
			} else {
				start(var0);
			}

			return true;
		}
	}

	private static void start(Minecraft var0) {
		count = 0;
		seconds.clear();
		serverTicks.clear();
		slowest.clear();
		Arrays.fill(part, 0L);
		Arrays.fill(packetNs, 0L);
		Arrays.fill(packetCount, 0L);
		Arrays.fill(framePacketNs, 0L);
		maxMemory = 0L;
		secondFirst = 0;
		secondBuilds = chunkBuilds;
		secondLate = SinglePlayerTicks.ticksServerLate;
		secondServer = server(var0);
		lastServerTick = secondServer == null ? 0 : secondServer.getTickCounter() - 1;
		startInfo = settings(var0);
		gameThread = Thread.currentThread();
		startNs = secondStartNs = lastFrameNs = System.nanoTime();
		on = true;
		say(var0, "Benchmark started. Type /benchmark again (or leave the world) to save it.");
	}

	/** Start of a timed part of a frame: pass the result to {@link #end}. Free when no benchmark runs. */
	static long begin() {
		return on && Thread.currentThread() == gameThread ? System.nanoTime() : 0L;
	}

	static void end(int var0, long var1) {
		if(var1 != 0L) {
			part[var0] += System.nanoTime() - var1;
		}

	}

	/** One packet from the server handled by the game (other threads, such as the built-in server's, are ignored). */
	static void packet(int var0, long var1) {
		if(var1 != 0L) {
			long var3 = System.nanoTime() - var1;
			packetNs[var0 & 255] += var3;
			++packetCount[var0 & 255];
			framePacketNs[var0 & 255] += var3;
		}

	}

	/** The game's own thread, once at the very end of every frame. */
	public static void frame(Minecraft var0) {
		long var1 = System.nanoTime();
		recent[recentPos] = var1 - lastFrameNs;
		recentPos = (recentPos + 1) % recent.length;
		long var3 = var1 - lastFrameNs;
		lastFrameNs = var1;
		if(on) {
			if(count == frames.length) {
				frames = Arrays.copyOf(frames, frames.length * 2);
			}

			float var5 = (float)var3 / 1000000.0F;
			frames[count++] = var5;
			if(slowest.size() < SLOWEST || var5 > ((float[])slowest.get(slowest.size() - 1))[0]) {
				int var6 = 0;

				for(int var7 = 1; var7 < 256; ++var7) {
					if(framePacketNs[var7] > framePacketNs[var6]) {
						var6 = var7;
					}
				}

				float[] var9 = new float[]{var5, (float)part[TICKS] / 1000000.0F, (float)part[PACKETS] / 1000000.0F, (float)part[CHUNKS] / 1000000.0F, (float)(var1 - startNs) / 1.0E9F, (float)var6, (float)framePacketNs[var6] / 1000000.0F};
				int var8 = 0;

				while(var8 < slowest.size() && ((float[])slowest.get(var8))[0] >= var5) {
					++var8;
				}

				slowest.add(var8, var9);
				if(slowest.size() > SLOWEST) {
					slowest.remove(SLOWEST);
				}
			}

			Arrays.fill(part, 0L);
			Arrays.fill(framePacketNs, 0L);
			if(var1 - secondStartNs >= 1000000000L) {
				second(var0, var1);
			}

		}
	}

	private static MinecraftServer server(Minecraft var0) {
		// The built-in server of this game only: MinecraftServer.getServer() still names an old one after leaving it.
		return var0.isIntegratedServerRunning() ? var0.getIntegratedServer() : null;
	}

	private static void second(Minecraft var0, long var1) {
		int var3 = count - secondFirst;
		float var4 = 0.0F;

		for(int var5 = secondFirst; var5 < count; ++var5) {
			var4 = Math.max(var4, frames[var5]);
		}

		// Server ticks finished this second. The one being counted may still run, so read up to the tick before it.
		float var13 = -1.0F;
		float var6 = -1.0F;
		MinecraftServer var7 = server(var0);
		if(var7 != secondServer) {
			secondServer = var7;
			lastServerTick = var7 == null ? 0 : var7.getTickCounter() - 1;
		} else if(var7 != null) {
			int var8 = var7.getTickCounter() - 1;
			int var9 = Math.min(var8 - lastServerTick, 100);
			float var10 = 0.0F;

			for(int var11 = var8 - var9 + 1; var11 <= var8; ++var11) {
				float var12 = (float)var7.tickTimeArray[var11 % 100] / 1000000.0F;
				var10 += var12;
				var6 = Math.max(var6, var12);
				serverTicks.add(Float.valueOf(var12));
			}

			var13 = var9 > 0 ? var10 / (float)var9 : -1.0F;
			lastServerTick = var8;
		}

		Runtime var14 = Runtime.getRuntime();
		long var15 = var14.totalMemory() - var14.freeMemory() >> 20;
		maxMemory = Math.max(maxMemory, var15);
		EntityLivingBase var17 = var0.renderViewEntity;
		seconds.add(String.format(Locale.ROOT, "%5d %7.1f %8.1f %8.1f %8.1f %6d %6d %8d %7d %5s %8.0f %5.0f %8.0f", new Object[]{Integer.valueOf(seconds.size() + 1), Double.valueOf((double)var3 * 1.0E9D / (double)(var1 - secondStartNs)), Float.valueOf(var4), Float.valueOf(var13), Float.valueOf(var6), Long.valueOf(SinglePlayerTicks.ticksServerLate - secondLate), Integer.valueOf(chunkBuilds - secondBuilds), Integer.valueOf(var0.theWorld == null ? 0 : var0.theWorld.e.size()), Long.valueOf(var15), var0.theWorld == null ? "-" : dimension(var0.theWorld.provider.dimensionId), Double.valueOf(var17 == null ? 0.0D : var17.posX), Double.valueOf(var17 == null ? 0.0D : var17.posY), Double.valueOf(var17 == null ? 0.0D : var17.posZ)}));
		secondFirst = count;
		secondBuilds = chunkBuilds;
		secondLate = SinglePlayerTicks.ticksServerLate;
		secondStartNs = var1;
	}

	/** Leaving the world, quitting or a crash: save what was recorded. */
	public static void stopIfOn(Minecraft var0) {
		if(on) {
			stop(var0);
		}

	}

	private static void stop(Minecraft var0) {
		on = false;
		long var34 = System.nanoTime();
		double var1 = (double)(var34 - startNs) / 1.0E9D;
		if(count > secondFirst && count >= 2) {
			// the last, shorter second too, so every server tick while recording is in the report
			second(var0, var34);
		}

		if(count < 2) {
			say(var0, "Benchmark stopped (too short to save).");
		} else {
			float[] var3 = Arrays.copyOf(frames, count);
			float[] var4 = (float[])var3.clone();
			Arrays.sort(var4);
			double var5 = 0.0D;

			for(int var7 = 0; var7 < var3.length; ++var7) {
				var5 += (double)var3[var7];
			}

			double var8 = (double)count * 1000.0D / var5;
			double var10 = 1000.0D / slowMean(var4, 0.01D);
			double var12 = 1000.0D / slowMean(var4, 0.001D);
			float var14 = percentile(var4, 50.0D);
			int var15 = 0;
			int var16 = 0;
			int var17 = 0;
			int var18 = 0;

			for(int var19 = 0; var19 < var3.length; ++var19) {
				var15 += var3[var19] > 33.3F ? 1 : 0;
				var16 += var3[var19] > 50.0F ? 1 : 0;
				var17 += var3[var19] > 100.0F ? 1 : 0;
				var18 += var3[var19] > Math.max(2.5F * var14, var14 + 8.0F) ? 1 : 0;
			}

			float[] var35 = new float[serverTicks.size()];

			for(int var20 = 0; var20 < var35.length; ++var20) {
				var35[var20] = ((Float)serverTicks.get(var20)).floatValue();
			}

			Arrays.sort(var35);
			String var36 = (new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss")).format(new Date());
			File var21 = new File(var0.x, "benchmarks");
			File var22 = new File(var21, "benchmark_" + var36 + ".txt");
			PrintWriter var23 = null;

			try {
				var21.mkdirs();
				var23 = new PrintWriter(var22, "UTF-8");
				var23.println(Minecraft.OBSIDIAN_EDITION_TITLE + " benchmark, " + var36);
				var23.println(startInfo);
				var23.println();
				var23.println(String.format(Locale.ROOT, "Duration            %.1f s, %d frames", new Object[]{Double.valueOf(var1), Integer.valueOf(count)}));
				var23.println(String.format(Locale.ROOT, "Average FPS         %.1f", new Object[]{Double.valueOf(var8)}));
				var23.println(String.format(Locale.ROOT, "1%% low FPS          %.1f   (average of the slowest 1%% of frames)", new Object[]{Double.valueOf(var10)}));
				var23.println(String.format(Locale.ROOT, "0.1%% low FPS        %.1f", new Object[]{Double.valueOf(var12)}));
				var23.println(String.format(Locale.ROOT, "Frame time (ms)     median %.2f, 90%% %.2f, 99%% %.2f, 99.9%% %.2f, worst %.1f", new Object[]{Float.valueOf(var14), Float.valueOf(percentile(var4, 90.0D)), Float.valueOf(percentile(var4, 99.0D)), Float.valueOf(percentile(var4, 99.9D)), Float.valueOf(var4[var4.length - 1])}));
				var23.println(String.format(Locale.ROOT, "Stutters            %d frames over 2.5x the median (and 8 ms more); %d over 33 ms, %d over 50 ms, %d over 100 ms", new Object[]{Integer.valueOf(var18), Integer.valueOf(var15), Integer.valueOf(var16), Integer.valueOf(var17)}));
				double var24 = -1.0D;
				if(var35.length > 0) {
					var24 = 0.0D;
					int var26 = 0;

					for(int var27 = 0; var27 < var35.length; ++var27) {
						var24 += (double)var35[var27];
						var26 += var35[var27] > 50.0F ? 1 : 0;
					}

					var24 /= (double)var35.length;
					var23.println(String.format(Locale.ROOT, "Server tick (ms)    average %.2f, 99%% %.1f, worst %.1f, %d of %d ticks over 50 ms", new Object[]{Double.valueOf(var24), Float.valueOf(percentile(var35, 99.0D)), Float.valueOf(var35[var35.length - 1]), Integer.valueOf(var26), Integer.valueOf(var35.length)}));
				} else {
					var23.println("Server tick         - (playing on another server)");
				}

				var23.println(String.format(Locale.ROOT, "Memory              up to %d MB used of %d MB", new Object[]{Long.valueOf(maxMemory), Long.valueOf(Runtime.getRuntime().maxMemory() >> 20)}));
				var23.println();
				var23.println("Slowest frames (ms): game ticks (of which reading the server's packets), chunk rebuilds, and the rest (drawing, and waiting for the frame limit or the screen):");
				var23.println("  frame   ticks packets  chunks    rest   at s   slowest packet kind");

				for(int var37 = 0; var37 < slowest.size(); ++var37) {
					float[] var28 = (float[])slowest.get(var37);
					var23.println(String.format(Locale.ROOT, "%7.1f %7.1f %7.1f %7.1f %7.1f %6.1f   %s", new Object[]{Float.valueOf(var28[0]), Float.valueOf(var28[1]), Float.valueOf(var28[2]), Float.valueOf(var28[3]), Float.valueOf(Math.max(0.0F, var28[0] - var28[1] - var28[3])), Float.valueOf(var28[4]), var28[6] > 0.0F ? String.format(Locale.ROOT, "%s %.1f ms", new Object[]{packetName((int)var28[5]), Float.valueOf(var28[6])}) : "-"}));
				}

				var23.println();
				var23.println("Server packets handled, most time first:");
				Integer[] var38 = new Integer[256];

				for(int var29 = 0; var29 < 256; ++var29) {
					var38[var29] = Integer.valueOf(var29);
				}

				Arrays.sort(var38, new Comparator() {
					public int compare(Object var1, Object var2) {
						long var3 = packetNs[((Integer)var2).intValue()];
						long var5 = packetNs[((Integer)var1).intValue()];
						return var3 < var5 ? -1 : (var3 > var5 ? 1 : 0);
					}
				});

				for(int var39 = 0; var39 < 8 && packetNs[var38[var39].intValue()] > 0L; ++var39) {
					int var30 = var38[var39].intValue();
					var23.println(String.format(Locale.ROOT, "  %-26s %8.1f ms total, %7d packets, %.3f ms each", new Object[]{packetName(var30), Double.valueOf((double)packetNs[var30] / 1000000.0D), Long.valueOf(packetCount[var30]), Double.valueOf((double)packetNs[var30] / 1000000.0D / (double)packetCount[var30])}));
				}

				var23.println();
				var23.println("Per second (server late = game ticks that came before the server finished its tick, single player only; builds = chunk sections rebuilt):");
				var23.println("    s     FPS worst ms tick avg tick max   late builds entities  mem MB   dim        x     y        z");

				for(int var40 = 0; var40 < seconds.size(); ++var40) {
					var23.println((String)seconds.get(var40));
				}

				var23.flush();
				if(var23.checkError()) {
					throw new java.io.IOException("could not write the file");
				}

				lastFile = var22;
				lastSummary = String.format(Locale.ROOT, "%.0f FPS average, %.0f 1%% low, %.0f 0.1%% low, %d stutters (%d frames over 33 ms), worst frame %.0f ms, server tick avg %.1f / worst %.0f ms", new Object[]{Double.valueOf(var8), Double.valueOf(var10), Double.valueOf(var12), Integer.valueOf(var18), Integer.valueOf(var15), Float.valueOf(var4[var4.length - 1]), Double.valueOf(var24), Float.valueOf(var35.length == 0 ? -1.0F : var35[var35.length - 1])});
				say(var0, String.format(Locale.ROOT, "Benchmark saved: %.0f FPS average, %.0f 1%% low, %d stutters. File: benchmarks/%s", new Object[]{Double.valueOf(var8), Double.valueOf(var10), Integer.valueOf(var18), var22.getName()}));
			} catch (Exception var33) {
				say(var0, "Benchmark could not be saved: " + var33.getClass().getSimpleName());
			} finally {
				if(var23 != null) {
					var23.close();
				}

			}

		}
	}

	private static String settings(Minecraft var0) {
		GameSettings var1 = var0.gameSettings;
		Runtime var2 = Runtime.getRuntime();
		String[] var3 = new String[]{"far", "normal", "short", "tiny"};
		String[] var4 = new String[]{"off", "minimum", "maximum"};
		String[] var5 = new String[]{"all", "decreased", "minimal"};
		String var6 = var0.isIntegratedServerRunning() && var0.getIntegratedServer() != null ? (var0.getIntegratedServer().getPublic() ? "single player, open to LAN (vanilla timing)" : "single player (smooth single player " + (SinglePlayerTicks.OFF ? "off" : "on") + ")") : "multiplayer server";
		return String.format(Locale.ROOT, "Java %s (%s), %s, %d CPU threads, %d MB max memory%nGPU %s, OpenGL %s%nWindow %dx%d, %s%nRender distance %s, graphics %s, smooth lighting %s, max framerate %s, VSync %s, advanced OpenGL %s, clouds %s, particles %s, FPS display %s%nWorld: %s", new Object[]{System.getProperty("java.version"), System.getProperty("java.vm.name"), System.getProperty("os.name"), Integer.valueOf(var2.availableProcessors()), Long.valueOf(var2.maxMemory() >> 20), GL11.glGetString(GL11.GL_RENDERER), GL11.glGetString(GL11.GL_VERSION), Integer.valueOf(var0.displayWidth), Integer.valueOf(var0.displayHeight), Display.isFullscreen() ? "fullscreen" : "windowed", var1.veryFar ? "very far (" + VeryFar.wanted() + " chunks)" : var3[var1.renderDistance & 3], var1.fancyGraphics ? "fancy" : "fast", var4[Math.max(0, Math.min(2, var1.ambientOcclusion))], var1.limitFramerate == 0 ? "unlimited" : String.valueOf(EntityRenderer.performanceToFps(var1.limitFramerate)), var1.enableVsync ? "on" : "off", var1.advancedOpengl ? "on" : "off", var1.clouds ? "on" : "off", var5[Math.max(0, Math.min(2, var1.particleSetting))], FpsDisplay.NAMES[FpsDisplay.mode(var1)].toLowerCase(Locale.ROOT), var6});
	}

	private static String packetName(int var0) {
		switch(var0) {
		case 3:
			return "chat (3)";
		case 20:
			return "player appears (20)";
		case 23:
			return "object appears (23)";
		case 24:
			return "mob appears (24)";
		case 28:
			return "entity speed (28)";
		case 29:
			return "entities removed (29)";
		case 31:
		case 32:
		case 33:
			return "entity move (" + var0 + ")";
		case 34:
			return "entity teleport (34)";
		case 35:
			return "head turn (35)";
		case 40:
			return "entity data (40)";
		case 51:
			return "chunk (51)";
		case 52:
			return "block changes (52)";
		case 53:
			return "block change (53)";
		case 56:
			return "chunks (56)";
		case 60:
			return "explosion (60)";
		case 61:
			return "effect (61)";
		case 62:
			return "sound (62)";
		case 63:
			return "particles (63)";
		default:
			return "packet " + var0;
		}
	}

	private static String dimension(int var0) {
		return var0 == -1 ? "nether" : (var0 == 1 ? "end" : (var0 == 0 ? "over" : String.valueOf(var0)));
	}

	/** The mean of the slowest share of sorted frame times. */
	static double slowMean(float[] var0, double var1) {
		int var3 = Math.max(1, (int)((double)var0.length * var1));
		double var4 = 0.0D;

		for(int var6 = var0.length - var3; var6 < var0.length; ++var6) {
			var4 += (double)var0[var6];
		}

		return var4 / (double)var3;
	}

	static float percentile(float[] var0, double var1) {
		return var0[Math.min(var0.length - 1, (int)((double)var0.length * var1 / 100.0D))];
	}

	private static void say(Minecraft var0, String var1) {
		if(var0.ingameGUI != null) {
			var0.ingameGUI.getChatGUI().printChatMessage(var1);
		}

	}
}
