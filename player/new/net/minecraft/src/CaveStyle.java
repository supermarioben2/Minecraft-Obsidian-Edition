package net.minecraft.src;

/**
 * Obsidian Edition: the ways to make caves. Any land that has caves asks here for its own, so another kind only needs a class
 * that extends MapGenBase and a line in this list. Which land gets which, and whether it has ravines, is decided here only.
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
	},
	/** Beta 1.7.3 still made its caves the way Alpha 1.1.2 did, as in Moderner Beta. */
	ALPHA {
		MapGenBase make() {
			return new MapGenBetaCaves();
		}
	};

	/** A new one for each world, as it keeps what it has worked out. */
	abstract MapGenBase make();

	/** For now each type of world has its own. */
	static CaveStyle of(World world) {
		WorldType type = world.getWorldInfo().getTerrainType();
		return type.isBeta() ? BETA : (type.isAlpha() ? ALPHA : RELEASE);
	}

	/** Whether the land has 1.6.4's ravines; for now all of it does. */
	static boolean hasRavines(World world) {
		return true;
	}
}
