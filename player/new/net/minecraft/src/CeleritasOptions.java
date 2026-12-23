package net.minecraft.src;

/**
 * Obsidian Edition: the Celeritas settings, in one place. Defaults are Angelica 2.0.0-alpha25's. Chunk-building threads
 * read these, so they only read GameSettings fields and never change them. Settings without a button keep Angelica's
 * default.
 */
final class CeleritasOptions {
	private CeleritasOptions() {
	}

	private static GameSettings settings() {
		return Minecraft.getMinecraft().gameSettings;
	}

	/** Celeritas smooth lighting: Celeritas lights blocks that Smooth Lighting would light (Angelica's default). */
	static boolean smoothLighting() {
		GameSettings var0 = settings();
		return var0.ambientOcclusion != 0 && var0.celeritasLighting;
	}

	/** Builds chunks on several threads. Read when the renderer starts. */
	static boolean threadedBuilding() {
		return settings().chunkThreads;
	}

	/** Chunk-building threads; 0 lets Celeritas choose from the processor count and memory. */
	static int builderThreads() {
		return 0;
	}

	/** Cave culling: skips terrain sections that can't be seen through the sections in front of them. */
	static boolean occlusionCulling() {
		return settings().caveCulling;
	}

	/** Skips terrain sections hidden by fog. */
	static boolean fogOcclusion() {
		return true;
	}

	/** Skips entities in terrain sections that can't be seen. */
	static boolean entityCulling() {
		return settings().entityCulling;
	}

	/** Draws textures with no see-through pixels in the cheaper solid pass. */
	static boolean renderPassOptimization() {
		return true;
	}

	/** A smaller vertex format for terrain (half the memory). */
	static boolean compactVertexFormat() {
		return true;
	}

	/** Lets chunk updates near the player wait for the next frame instead of stalling this one. */
	static boolean alwaysDeferChunkUpdates() {
		return true;
	}
}
