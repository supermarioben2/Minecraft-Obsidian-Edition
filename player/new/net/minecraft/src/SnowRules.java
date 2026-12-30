package net.minecraft.src;

/**
 * Obsidian Edition: how snow behaves in a world, after Snow! Real Magic! (MIT licence, see docs/licences/SNOW-REAL-MAGIC.md),
 * Snow Under Trees (MIT licence, see docs/licences/SNOW-UNDER-TREES.md) and Simple Snowy Fix. They are the settings of whoever
 * runs the world (GameSettings.snowRules), and guests are told them (SnowPackets), as both sides work out where feet stand.
 */
final class SnowRules {
	static final String[] TREES = new String[]{"options.off", "Ground", "All"};
	static final String[] PILING = new String[]{"options.off", "Storms", "Always"};
	static final String[] MELTING = new String[]{"Never", "By Light", "Slowly", "Warm Biomes"};
	/** Snow may lie on this much block light, and melts above the other. */
	static final int MOST_LIGHT_TO_FALL = 9;
	static final int MOST_LIGHT_TO_STAY = 11;

	/** Snow lies on plants, fences, walls, gates, slabs and stairs, which stay what they are. */
	volatile boolean covers = true;
	/** An index of TREES. */
	volatile int underTrees = 1;
	/** Snow without ground falls like sand. */
	volatile boolean falls = true;
	/** Feet sink into deep snow, which slows them and softens falls. */
	volatile boolean soft = true;
	/** Blocks go straight into snow, and shovels and hands take a layer of it. */
	volatile boolean handy = true;
	/** An index of PILING: when snowfall adds layers. */
	volatile int piling = 1;
	/** The most layers snowfall adds up to, 1 to 8. */
	volatile int depth = 6;
	/** An index of MELTING. */
	volatile int melting = 2;

	/** The snow of the original game, for worlds of others that say nothing about it. */
	static SnowRules original() {
		SnowRules rules = new SnowRules();
		rules.read(1 << 10);
		return rules;
	}

	int write() {
		return (this.covers ? 1 : 0) | (this.falls ? 2 : 0) | (this.soft ? 4 : 0) | (this.handy ? 8 : 0) | this.underTrees << 4 | this.piling << 6 | this.melting << 10 | this.depth << 12;
	}

	void read(int bits) {
		this.covers = (bits & 1) != 0;
		this.falls = (bits & 2) != 0;
		this.soft = (bits & 4) != 0;
		this.handy = (bits & 8) != 0;
		this.underTrees = Math.min(bits >> 4 & 3, 2);
		this.piling = Math.min(bits >> 6 & 3, 2);
		this.melting = bits >> 10 & 3;
		this.depth = Math.max(1, Math.min(8, bits >> 12 & 15));
	}
}
