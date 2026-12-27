package net.minecraft.src;

import net.minecraft.server.MinecraftServer;

/**
 * Smooth single player: in a single player world that is not open to LAN, the game and its built-in server tick in step,
 * as single player did before 1.3.
 *
 * Since 1.3 the server ran on its own clock beside the game. The two clocks drift apart, so one tick of the game showed
 * the moves of zero, one or two server ticks, and mobs, items and projectiles stuttered three to five ticks behind.
 * Now:
 * - each game tick lets the server run one tick (clientTickDone, serverMayTick). The server never waits more than a
 *   quarter of a second: if the game stops ticking (a window being dragged, a long load), the server goes back to its
 *   own clock until the game ticks again;
 * - the game reads what that server tick sent just before it moves entities (readServerTick), and only whole server
 *   ticks (readLimit), so every tick shows exactly one server tick;
 * - the game never waits for the server, so it never runs in slow motion. The one exception: when a frame runs two or
 *   more ticks in a row (low frame rates), a tick waits up to 10 ms for the server tick the last one allowed;
 * - the server reads the player's packets before it ticks the world, so a hit or a step shows one tick sooner;
 * - entities are sent every tick at their exact position (EntityTrackerEntry), and drawn one tick behind
 *   (NetClientHandler, serverMoved).
 * Hosted worlds and servers keep vanilla timing. -Dobsidian.vanillaTicks=true turns this off, for comparisons.
 *
 * The idea comes from Minecraft Silver Edition (MIT licence); this is written for this project.
 */
public final class SinglePlayerTicks {
	static final boolean OFF = Boolean.getBoolean("obsidian.vanillaTicks");
	private static final long SERVER_PATIENCE_NS = 250000000L;
	private static final long GAME_PATIENCE_NS = 10000000L;
	private static final long LOOK_AGAIN_NS = 5000000L;
	private static final int MOST_TICKS_TO_CATCH_UP = 10;
	private static final Object lock = new Object();
	/** Game ticks done in step (each allows the server one tick), server ticks begun for them, and finished. */
	private static long ticksAllowed;
	private static long ticksBegun;
	private static long ticksDone;
	private static volatile boolean gameInStep;
	private static volatile boolean serverInStep;
	/** The connection the game reads in single player, and how many packets it had been sent at the end of the last server tick. */
	private static volatile MemoryConnection gameConnection;
	private static long packetsAtTickEnd;
	/** For tests: game ticks that found the server tick not finished yet, and game ticks that waited for it. */
	static long ticksServerLate;
	static long ticksWaited;

	private SinglePlayerTicks() {
	}

	/** Game thread: this game is in step with its own server. */
	public static boolean inStep() {
		return gameInStep;
	}

	/** Server thread: the server is following the game's ticks. */
	public static boolean serverInStep() {
		return serverInStep;
	}

	/** Game thread, at the end of every tick: lets the server run its tick. */
	static void clientTickDone(Minecraft var0) {
		boolean var1 = !OFF && var0.theWorld != null && var0.isIntegratedServerRunning() && var0.getIntegratedServer() != null && !var0.getIntegratedServer().getPublic();
		synchronized(lock) {
			gameInStep = var1;
			if(var1) {
				++ticksAllowed;
			}

			lock.notifyAll();
		}
	}

	/** Game thread, before a tick: only when another tick ran just before it in the same frame, gives the server up to 10 ms to catch up. */
	static void waitForServer(boolean var0) {
		synchronized(lock) {
			if(gameInStep && serverInStep && ticksDone < ticksAllowed) {
				if(var0) {
					long var1 = System.nanoTime() + GAME_PATIENCE_NS;

					while(serverInStep && ticksDone < ticksAllowed) {
						long var3 = var1 - System.nanoTime();
						if(var3 <= 0L) {
							break;
						}

						waitUpTo(var3);
					}

					++ticksWaited;
				}

				if(ticksDone < ticksAllowed) {
					++ticksServerLate;
				}
			}
		}
	}

	/** Game thread, before entities move: reads the server tick that the last game tick allowed. */
	static void readServerTick(Minecraft var0) {
		if(gameInStep && var0.getNetHandler() != null) {
			var0.getNetHandler().processReadPackets();
		}
	}

	/**
	 * Server thread, in the main loop: waits for the game's next tick. True: run one tick now, then call serverTickDone.
	 * False: tick by the server's own clock.
	 */
	public static boolean serverMayTick(MinecraftServer var0) {
		synchronized(lock) {
			if(gameInStep && var0 instanceof IntegratedServer) {
				if(!serverInStep) {
					serverInStep = true;
					ticksBegun = ticksDone = ticksAllowed;
					markTickEnd();
				}

				long var1 = System.nanoTime() + SERVER_PATIENCE_NS;

				while(ticksBegun >= ticksAllowed) {
					long var3 = var1 - System.nanoTime();
					if(var3 <= 0L || !gameInStep || !var0.isServerRunning()) {
						return false;
					}

					waitUpTo(Math.min(var3, LOOK_AGAIN_NS));
				}

				ticksBegun = Math.max(ticksBegun + 1L, ticksAllowed - (long)MOST_TICKS_TO_CATCH_UP);
				return true;
			} else {
				if(serverInStep) {
					serverInStep = false;
					lock.notifyAll();
				}

				return false;
			}
		}
	}

	/** Server thread: the tick serverMayTick allowed is finished. */
	public static void serverTickDone() {
		synchronized(lock) {
			ticksDone = ticksBegun;
			markTickEnd();
			lock.notifyAll();
		}
	}

	private static void markTickEnd() {
		MemoryConnection var0 = gameConnection;
		packetsAtTickEnd = var0 == null ? 0L : var0.packetsQueued();
	}

	/** The connection the single player game reads from was made. */
	static void setGameConnection(MemoryConnection var0) {
		gameConnection = var0;
	}

	/** Game thread: how many packets in all this connection may have read by now, so that it reads only whole server ticks. */
	static long readLimit(MemoryConnection var0) {
		synchronized(lock) {
			return gameInStep && serverInStep && var0 == gameConnection ? packetsAtTickEnd : Long.MAX_VALUE;
		}
	}

	/**
	 * Game thread: the server moved an entity. Mobs and vehicles glide there over the next tick (in step), or three as
	 * before. Items, arrows, fireballs and the like move by themselves on the client as well, so in step they are put
	 * where the server had them after their own update (Entity.placeAtServerMove), and drawn one tick behind instead of
	 * a tick ahead on their own guess.
	 */
	static void serverMoved(Entity var0, double var1, double var3, double var5, float var7, float var8) {
		if(Riding.isMovedHere(var0)) {
			return;
		}

		if(gameInStep && movesByItself(var0)) {
			var0.setServerMove(var1, var3, var5, var7, var8);
		} else {
			var0.setPositionAndRotation2(var1, var3, var5, var7, var8, gameInStep ? 1 : 3);
		}
	}

	/**
	 * Game thread: the server made an item, arrow or the like. In step it stays where the server made it until the
	 * server's next move, instead of running a tick ahead on its own on its first tick.
	 */
	static void spawned(Entity var0) {
		if(gameInStep && movesByItself(var0)) {
			var0.setServerMove(var0.posX, var0.posY, var0.posZ, var0.rotationYaw, var0.rotationPitch);
		}

	}

	/** Entities that move by themselves on the client too, rather than glide to where the server sends them. */
	private static boolean movesByItself(Entity var0) {
		return !(var0 instanceof EntityLivingBase) && !(var0 instanceof EntityMinecart) && !(var0 instanceof EntityBoat) && !(var0 instanceof EntityFishHook) && !(var0 instanceof EntityHanging);
	}

	private static void waitUpTo(long var0) {
		try {
			lock.wait(Math.max(1L, var0 / 1000000L));
		} catch (InterruptedException var3) {
			Thread.currentThread().interrupt();
		}
	}
}
