package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: how warm and wet each place was in Beta 1.7.3, and which biome that gave. After Moderner Beta (MIT,
 * docs/licences/MODERNER-BETA.md).
 */
final class BetaClimate {
	static final int RAINFOREST = 0;
	static final int SWAMPLAND = 1;
	static final int SEASONAL_FOREST = 2;
	static final int FOREST = 3;
	static final int SAVANNA = 4;
	static final int SHRUBLAND = 5;
	static final int TAIGA = 6;
	static final int DESERT = 7;
	static final int PLAINS = 8;
	static final int ICE_DESERT = 9;
	static final int TUNDRA = 10;
	/** Beta looked its biome up in a table of 64 by 64. */
	private static final byte[] KINDS = new byte[4096];

	static {
		for(int warm = 0; warm < 64; ++warm) {
			for(int wet = 0; wet < 64; ++wet) {
				KINDS[warm + wet * 64] = (byte)kindFor((float)warm / 63.0F, (float)wet / 63.0F);
			}
		}
	}

	private final BetaNoise.Simplex warmth;
	private final BetaNoise.Simplex wetness;
	private final BetaNoise.Simplex detail;
	/** 4 for large biomes: as many times as wide, like in 1.6.4. */
	private final double size;
	private final Chunk[] known = new Chunk[16];

	BetaClimate(long seed, int size) {
		this.size = (double)size;
		this.warmth = new BetaNoise.Simplex(new Random(seed * 9871L), 4);
		this.wetness = new BetaNoise.Simplex(new Random(seed * 39811L), 4);
		this.detail = new BetaNoise.Simplex(new Random(seed * 543321L), 2);
	}

	private static int kindFor(float warm, float wet) {
		wet *= warm;
		if(warm < 0.1F) {
			return ICE_DESERT;
		} else if(wet < 0.2F) {
			return warm < 0.5F ? TUNDRA : (warm < 0.95F ? SAVANNA : DESERT);
		} else if(wet > 0.5F && warm < 0.7F) {
			return SWAMPLAND;
		} else if(warm < 0.5F) {
			return TAIGA;
		} else if(warm < 0.97F) {
			return wet < 0.35F ? SHRUBLAND : FOREST;
		} else {
			return wet < 0.45F ? PLAINS : (wet < 0.9F ? SEASONAL_FOREST : RAINFOREST);
		}
	}

	static int kind(double warm, double wet) {
		return KINDS[(int)(warm * 63.0D) + (int)(wet * 63.0D) * 64];
	}

	private static double limit(double v) {
		return v < 0.0D ? 0.0D : (v > 1.0D ? 1.0D : v);
	}

	private double detail(int x, int z) {
		return this.detail.at(x, z, 0.25D, 1.0D / 1.7D) * 1.1D + 0.5D;
	}

	private double warm(int x, int z, double detail) {
		double warm = (this.warmth.at(x, z, 0.025D / this.size, 0.25D) * 0.15D + 0.7D) * 0.99D + detail * 0.01D;
		return limit(1.0D - (1.0D - warm) * (1.0D - warm));
	}

	private double wet(int x, int z, double detail) {
		return limit((this.wetness.at(x, z, 0.05D / this.size, 1.0D / 3.0D) * 0.15D + 0.5D) * 0.998D + detail * 0.002D);
	}

	double warmAt(int x, int z) {
		return this.warm(x, z, this.detail(x, z));
	}

	double wetAt(int x, int z) {
		return this.wet(x, z, this.detail(x, z));
	}

	int kindAt(int x, int z) {
		double detail = this.detail(x, z);
		return kind(this.warm(x, z, detail), this.wet(x, z, detail));
	}

	/** The climate of a chunk; the last few are kept, as its biomes and its land are made at different times. */
	Chunk chunk(int cx, int cz) {
		int slot = cx & 3 | (cz & 3) << 2;
		Chunk chunk = this.known[slot];
		if(chunk == null || chunk.x != cx || chunk.z != cz) {
			chunk = this.known[slot] = new Chunk(cx, cz);
			for(int i = 0; i < 256; ++i) {
				int x = cx * 16 + (i >> 4);
				int z = cz * 16 + (i & 15);
				double detail = this.detail(x, z);
				chunk.warm[i] = this.warm(x, z, detail);
				chunk.wet[i] = this.wet(x, z, detail);
			}
		}

		return chunk;
	}

	/** By x * 16 + z. */
	static final class Chunk {
		private final int x;
		private final int z;
		final double[] warm = new double[256];
		final double[] wet = new double[256];

		private Chunk(int x, int z) {
			this.x = x;
			this.z = z;
		}
	}
}
