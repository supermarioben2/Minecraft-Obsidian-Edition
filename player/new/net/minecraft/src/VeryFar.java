package net.minecraft.src;

/**
 * Obsidian Edition: the render distance Very Far, which shows land up to 32 chunks away (Far has about 10). The idea is from
 * Minecraft Silver Edition (MIT licence), where the distance is the same for everyone in a world; here each player has their own.
 *
 * Only what is seen changes: the world goes on as far as it does with Far (PlayerManager.isOnlySeen).
 */
final class VeryFar {
	/** What the player of this game gets, 0 without Very Far. Set by the game's main thread, read by its server. */
	private static volatile int wanted;

	private VeryFar() {
	}

	/** Works out the distance again. For the main thread only, as it may ask OpenGL what it can do. */
	static int update(GameSettings settings) {
		// The original renderer keeps an object and three display lists for each 16 blocks, far too much for this distance
		int now = settings.veryFar && settings.celeritas && CeleritasSetup.isSupported() ? most() : 0;
		wanted = now;
		return now;
	}

	static int wanted() {
		return wanted;
	}

	/** Each chunk takes up memory, in the world and in the game: with less than 2 GB for the game 24, with less than 1 GB 16. */
	static int most() {
		long megabytes = Runtime.getRuntime().maxMemory() >> 20;
		return megabytes >= 1700L ? 32 : (megabytes >= 850L ? 24 : 16);
	}

	/** The fog of the Nether and the End hides everything beyond 96 blocks, so there Very Far is the same as Far. */
	static boolean showsMoreIn(WorldProvider provider) {
		return !provider.doesXZShowFog(0, 0);
	}

	/** How many chunks away land is drawn in this world, or 0 to go by the other render distances. */
	static int chunksIn(World world) {
		int now = wanted;
		return now > 0 && world != null && showsMoreIn(world.provider) ? now : 0;
	}
}
