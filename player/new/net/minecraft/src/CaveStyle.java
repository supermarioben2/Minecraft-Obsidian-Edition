package net.minecraft.src;

/**
 * Obsidian Edition: the ways to make caves. Any land that has caves asks here for its own, so another kind only needs a class
 * that extends MapGenBase and a line in this list, and which land gets which is decided in one place.
 */
enum CaveStyle {
	/** 1.6.4's. */
	RELEASE {
		MapGenBase make() {
			return new MapGenCaves();
		}
	},
	BETA {
		MapGenBase make() {
			return new MapGenBetaCaves();
		}
	};

	/** A new one for each world, as it keeps what it has worked out. */
	abstract MapGenBase make();

	/** For now each type of world has its own. */
	static CaveStyle of(World world) {
		return world.getWorldInfo().getTerrainType().isBeta() ? BETA : RELEASE;
	}
}
