package net.minecraft.src;

import java.util.Arrays;
import java.util.Random;

/**
 * Obsidian Edition: the shape of Beta 1.7.3's or Alpha 1.1.2's land for a seed: hills, cliffs, overhangs, seas and beaches. After
 * Moderner Beta (MIT, docs/licences/MODERNER-BETA.md). It only needs the seed, so it can also say how high the land will be
 * somewhere without making it. Alpha's land is made like Beta's from other numbers, without the climate, and has monoliths.
 */
final class BetaLand {
	/** The lowest height without water; one more than in 1.6.4. */
	static final int SEA = 64;
	private static final int HEIGHTS = 17;
	/** Differences this small could be rounding. */
	private static final double ROUNDING = 1.0E-6D;
	/** Below this, Alpha's noise for how wild the land is turns it upside down: solid up to the top of the world, empty below. */
	private static final double UPSIDE_DOWN = -512.0D;
	private final boolean alpha;
	/** The ones put into Alpha's land, or null. */
	private final BetaMonoliths monoliths;
	final BetaClimate climate;
	/** The islands put into the sea, or null. */
	BetaPatches patches;
	private final BetaNoise.Layers one;
	private final BetaNoise.Layers other;
	private final BetaNoise.Layers choice;
	private final BetaNoise.Layers beaches;
	private final BetaNoise.Layers depth;
	private final BetaNoise.Layers wildness;
	private final BetaNoise.Layers level;
	private final BetaNoise.Layers forests;
	private final Work chunk = new Work();
	private final Work column = new Work();
	private double[] sand;
	private double[] gravel;
	private double[] stone;

	/** Arrays used again and again. Asking for a height while a chunk is made must not disturb the chunk's. */
	private static final class Work {
		double[] density;
		double[] one;
		double[] other;
		double[] choice;
		double[] wildness;
		double[] level;
		double[] island;
		boolean[] needed;
	}

	BetaLand(long seed, int size, boolean alpha) {
		this.alpha = alpha;
		this.monoliths = alpha ? new BetaMonoliths(seed) : null;
		Random random = new Random(seed);
		this.one = new BetaNoise.Layers(random, 16);
		this.other = new BetaNoise.Layers(random, 16);
		this.choice = new BetaNoise.Layers(random, 8);
		this.beaches = new BetaNoise.Layers(random, 4);
		this.depth = new BetaNoise.Layers(random, 4);
		this.wildness = new BetaNoise.Layers(random, 10);
		this.level = new BetaNoise.Layers(random, 16);
		this.forests = new BetaNoise.Layers(random, 8);
		this.climate = new BetaClimate(seed, size);
	}

	/** The number of trees for a chunk, before what its biome adds. */
	int trees(int x, int z, Random random) {
		return (int)((this.forests.at((double)x * 0.5D, (double)z * 0.5D) / 8.0D + random.nextDouble() * 4.0D + 4.0D) / 3.0D);
	}

	/** Above 0 where the land is solid, for every 4 blocks to the side and 8 up. */
	private double[] density(Work work, int x, int z, int size, boolean islands) {
		if(work.island == null) {
			work.island = new double[size * size];
		}

		// first, as finding the islands asks for heights
		for(int i = 0; i < size * size; ++i) {
			work.island[i] = islands && this.patches != null ? this.patches.islandGround((x + i / size) * 4, (z + i % size) * 4) : 0.0D;
		}

		this.outline(work, x, z, size);
		work.choice = this.choice.block(work.choice, x, 0.0D, z, size, HEIGHTS, size, 684.412D / 80.0D, 684.412D / 160.0D, 684.412D / 80.0D, null);
		// the land is a mix of two noises, and in most places all of one and none of the other
		int count = size * size * HEIGHTS;
		if(work.needed == null) {
			work.needed = new boolean[count];
			work.density = new double[count];
		}

		for(int i = 0; i < count; ++i) {
			work.needed[i] = !((work.choice[i] / 10.0D + 1.0D) / 2.0D > 1.0D);
		}

		work.one = this.one.block(work.one, x, 0.0D, z, size, HEIGHTS, size, 684.412D, 684.412D, 684.412D, work.needed);
		for(int i = 0; i < count; ++i) {
			work.needed[i] = !((work.choice[i] / 10.0D + 1.0D) / 2.0D < 0.0D);
		}

		work.other = this.other.block(work.other, x, 0.0D, z, size, HEIGHTS, size, 684.412D, 684.412D, 684.412D, work.needed);
		BetaClimate.Chunk climate = size == 1 || this.alpha ? null : this.climate.chunk(x >> 2, z >> 2);
		int n = 0;
		for(int i = 0; i < size; ++i) {
			for(int k = 0; k < size; ++k) {
				double warm;
				double wet;
				if(this.alpha) {
					// no climate: everything is as wild as can be
					warm = 1.0D;
					wet = 1.0D;
				} else if(climate != null) {
					int place = (i * 3 + 1) * 16 + k * 3 + 1;
					warm = climate.warm[place];
					wet = climate.wet[place];
				} else {
					int blockX = (x >> 2) * 16 + (x & 3) * 3 + 1;
					int blockZ = (z >> 2) * 16 + (z & 3) * 3 + 1;
					warm = this.climate.warmAt(blockX, blockZ);
					wet = this.climate.wetAt(blockX, blockZ);
				}

				// dry land is flat, wet land is wild
				double flat = 1.0D - wet * warm;
				flat *= flat;
				flat *= flat;
				double wild = (work.wildness[i * size + k] + 256.0D) / 512.0D * (1.0D - flat);
				if(wild > 1.0D) {
					wild = 1.0D;
				}

				double level = work.level[i * size + k] / 8000.0D;
				if(level < 0.0D) {
					level = -level * (this.alpha ? 1.0D : 0.3D);
				}

				level = level * 3.0D - (this.alpha ? 3.0D : 2.0D);
				if(level < 0.0D) {
					level /= 2.0D;
					if(level < -1.0D) {
						level = -1.0D;
					}

					level /= 1.4D;
					level /= 2.0D;
					wild = 0.0D;
				} else {
					if(level > 1.0D) {
						level = 1.0D;
					}

					level /= this.alpha ? 6.0D : 8.0D;
				}

				if(wild < 0.0D && !this.alpha) {
					wild = 0.0D;
				}

				wild += 0.5D;
				double island = work.island[i * size + k];
				if(this.alpha && island <= 0.0D && this.monoliths.at((x + i) * 4, (z + k) * 4)) {
					// just below 0, like most of Alpha's own, and high enough to keep the air under them in the sea too
					wild = -0.04D;
					level = Math.max(level, 0.1D);
				}

				double middle = (double)HEIGHTS / 2.0D + level * (double)HEIGHTS / 16.0D * 4.0D;
				for(int j = 0; j < HEIGHTS; ++j, ++n) {
					double above = ((double)j - middle) * 12.0D / wild;
					if(above < 0.0D) {
						above *= 4.0D;
					}

					double choice = (work.choice[n] / 10.0D + 1.0D) / 2.0D;
					double solid;
					if(choice < 0.0D) {
						solid = work.one[n] / 512.0D;
					} else if(choice > 1.0D) {
						solid = work.other[n] / 512.0D;
					} else {
						solid = work.one[n] / 512.0D;
						solid += (work.other[n] / 512.0D - solid) * choice;
					}

					solid -= above;
					if(island > 0.0D) {
						solid = Math.max(solid, (island - (double)(j * 8)) * 1.5D);
					}

					if(j > HEIGHTS - 4) {
						double top = (double)((float)(j - (HEIGHTS - 4)) / 3.0F);
						solid = solid * (1.0D - top) + -10.0D * top;
					}

					work.density[n] = solid;
				}
			}
		}

		return work.density;
	}

	/** The two noises that say how wild and how high the land is. Alpha cut them out of noise with a height. */
	private void outline(Work work, int x, int z, int size) {
		if(this.alpha) {
			work.wildness = this.wildness.block(work.wildness, x, 0.0D, z, size, 1, size, 1.0D, 0.0D, 1.0D, null);
			work.level = this.level.block(work.level, x, 0.0D, z, size, 1, size, 100.0D, 0.0D, 100.0D, null);
		} else {
			work.wildness = this.wildness.flat(work.wildness, x, z, size, size, 1.121D, 1.121D);
			work.level = this.level.flat(work.level, x, z, size, size, 200.0D, 200.0D);
		}
	}

	/** Whether a monolith stands here (to 4 blocks), one of Alpha's own or a placed one. */
	boolean isMonolith(int x, int z) {
		if(!this.alpha) {
			return false;
		}

		if(this.monoliths.at(x & -4, z & -4)) {
			return this.patches == null || this.patches.islandGround(x & -4, z & -4) <= 0.0D;
		}

		this.outline(this.column, x >> 2, z >> 2, 1);
		return this.column.wildness[0] < UPSIDE_DOWN && Math.abs(this.column.level[0]) >= 8000.0D;
	}

	/** The nearest monolith, for /locate, or null: a placed one, or one of Alpha's own within about 16000 blocks. */
	int[] nearestMonolith(int x, int z) {
		int[] best = null;
		double nearest = 1.0E18D;
		if(this.alpha) {
			int cellX = Math.floorDiv(x, BetaMonoliths.CELL);
			int cellZ = Math.floorDiv(z, BetaMonoliths.CELL);
			for(int i = 0; i < 81; ++i) {
				int[] middle = this.monoliths.middle(cellX + i / 9 - 4, cellZ + i % 9 - 4);
				if(middle != null && away(middle[0], middle[1], x, z) < nearest && this.isMonolith(middle[0], middle[1])) {
					nearest = away(middle[0], middle[1], x, z);
					best = middle;
				}
			}

			// Alpha's own: rings of squares of 1024 blocks, one place in 32 blocks
			double[] wild = null;
			for(int ring = 0; ring <= 16 && ((double)ring - 0.5D) * 1024.0D <= Math.sqrt(nearest); ++ring) {
				for(int i = -ring; i <= ring; ++i) {
					for(int k = -ring; k <= ring; k += Math.abs(i) == ring ? 1 : 2 * ring) {
						int fromX = (x >> 5) + i * 32 - 16;
						int fromZ = (z >> 5) + k * 32 - 16;
						wild = this.wildness.block(wild, fromX, 0.0D, fromZ, 32, 1, 32, 8.0D, 0.0D, 8.0D, null);
						for(int n = 0; n < 1024; ++n) {
							int atX = fromX + n / 32 << 5;
							int atZ = fromZ + n % 32 << 5;
							if(wild[n] < UPSIDE_DOWN && away(atX, atZ, x, z) < nearest && this.isMonolith(atX, atZ)) {
								nearest = away(atX, atZ, x, z);
								best = new int[]{atX, atZ};
							}
						}
					}
				}
			}
		}

		return best == null ? null : new int[]{best[0] & -4, best[1] & -4};
	}

	private static double away(int x, int z, int fromX, int fromZ) {
		return (double)(x - fromX) * (double)(x - fromX) + (double)(z - fromZ) * (double)(z - fromZ);
	}

	/** How high the ground is about here (to 4 blocks), under water too. */
	int ground(int x, int z, boolean islands) {
		double[] density = this.density(this.column, x >> 2, z >> 2, 1, islands);
		for(int j = HEIGHTS - 2; j >= 0; --j) {
			if(density[j] > 0.0D) {
				double over = density[j + 1];
				return j * 8 + (int)(over > 0.0D ? 7.0D : 8.0D * density[j] / (density[j] - over));
			}
		}

		return 0;
	}

	/** Whether there is sand at the shore here. */
	boolean sandyShore(int x, int z) {
		if(this.alpha) {
			// see cover
			int inChunk = x & 15;
			x = x & -16 | z & 15;
			z = z & -16 | inChunk;
		}

		return this.beaches.at((double)x * 0.03125D, (double)z * 0.03125D) > 0.0D;
	}

	/** Stone, water and, in cold biomes, ice (by z * 16 + x). */
	void shape(int cx, int cz, byte[] blocks, BiomeGenBase[] biomes) {
		double[] density = this.density(this.chunk, cx * 4, cz * 4, 5, true);
		byte rock = (byte)Block.stone.blockID;
		byte water = (byte)Block.waterStill.blockID;
		for(int i = 0; i < 4; ++i) {
			for(int k = 0; k < 4; ++k) {
				int place = (i * 5 + k) * HEIGHTS;
				for(int j = 0; j < HEIGHTS - 1; ++j, ++place) {
					double a = density[place];
					double b = density[place + HEIGHTS];
					double c = density[place + 5 * HEIGHTS];
					double d = density[place + 6 * HEIGHTS];
					double a1 = density[place + 1];
					double b1 = density[place + HEIGHTS + 1];
					double c1 = density[place + 5 * HEIGHTS + 1];
					double d1 = density[place + 6 * HEIGHTS + 1];
					int from = i << 13 | k << 9 | j << 3;
					// between eight corners that are all solid or all empty there is nothing to work out
					double least = Math.min(Math.min(Math.min(a, b), Math.min(c, d)), Math.min(Math.min(a1, b1), Math.min(c1, d1)));
					double most = Math.max(Math.max(Math.max(a, b), Math.max(c, d)), Math.max(Math.max(a1, b1), Math.max(c1, d1)));
					if(least > ROUNDING || most < -ROUNDING) {
						byte fill = least > ROUNDING ? rock : (j * 8 < SEA ? water : 0);
						if(fill != 0) {
							for(int side = 0; side < 16; ++side) {
								int start = from + ((side >> 2) << 11 | (side & 3) << 7);
								Arrays.fill(blocks, start, start + 8, fill);
							}
						}

						continue;
					}

					a1 = (a1 - a) * 0.125D;
					b1 = (b1 - b) * 0.125D;
					c1 = (c1 - c) * 0.125D;
					d1 = (d1 - d) * 0.125D;
					for(int y = 0; y < 8; ++y) {
						byte empty = j * 8 + y < SEA ? water : 0;
						double left = a;
						double right = b;
						double leftStep = (c - a) * 0.25D;
						double rightStep = (d - b) * 0.25D;
						for(int x = 0; x < 4; ++x) {
							double solid = left;
							double step = (right - left) * 0.25D;
							int at = from + (x << 11) + y;
							for(int z = 0; z < 4; ++z) {
								blocks[at] = solid > 0.0D ? rock : empty;
								at += 128;
								solid += step;
							}

							left += leftStep;
							right += rightStep;
						}

						a += a1;
						b += b1;
						c += c1;
						d += d1;
					}
				}
			}
		}

		for(int i = 0; i < 256; ++i) {
			int at = ((i & 15) << 4 | i >> 4) << 7 | SEA - 1;
			if(blocks[at] == water && isCold(biomes[i])) {
				blocks[at] = (byte)Block.ice.blockID;
			}
		}
	}

	/** Where water freezes; in Beta's own biomes this is where Beta had ice. */
	static boolean isCold(BiomeGenBase biome) {
		return biome.temperature <= 0.15F;
	}

	/** java.util.Random's next number, but not made for several threads: the surface needs 33,000 for each chunk. */
	private static long next(long seed) {
		return seed * 25214903917L + 11L & 281474976710655L;
	}

	/**
	 * Grass, sand, gravel, stone where the soil is thin, and bedrock. Deep water becomes ocean, which Beta didn't have, for the
	 * animals and structures of 1.6.4. seed is what Beta gave its random numbers for this chunk. Alpha took x for z within a
	 * chunk here, had no sandstone, and left holes in the bedrock.
	 */
	void cover(int cx, int cz, byte[] blocks, BiomeGenBase[] biomes, long seed) {
		this.sand = this.beaches.block(this.sand, cx * 16, cz * 16, 0.0D, 16, 16, 1, 0.03125D, 0.03125D, 1.0D, null);
		if(this.alpha) {
			this.gravel = this.beaches.block(this.gravel, cx * 16, 109.0134D, cz * 16, 16, 1, 16, 0.03125D, 1.0D, 0.03125D, null);
		} else {
			this.gravel = this.beaches.flat(this.gravel, cx * 16, cz * 16, 16, 16, 0.03125D, 0.03125D);
		}

		this.stone = this.depth.block(this.stone, cx * 16, cz * 16, 0.0D, 16, 16, 1, 0.0625D, 0.0625D, 0.0625D, null);
		byte rock = (byte)Block.stone.blockID;
		byte water = (byte)Block.waterStill.blockID;
		byte sandy = (byte)Block.sand.blockID;
		// Random.nextInt of this, which takes another number where the last few would come up more often
		int bedrock = this.alpha ? 6 : 5;
		int bedrockLift = this.alpha ? 1 : 0;
		int fair = this.alpha ? 2147483645 : 2147483644;
		seed = (seed ^ 25214903917L) & 281474976710655L;
		for(int z = 0; z < 16; ++z) {
			for(int x = 0; x < 16; ++x) {
				BiomeGenBase biome = biomes[z * 16 + x];
				int column = (x * 16 + z) * 128;
				int place = this.alpha ? z * 16 + x : x * 16 + z;
				long a = seed = next(seed);
				seed = next(seed);
				boolean hasSand = this.sand[place] + real(a, seed) * 0.2D > 0.0D;
				a = seed = next(seed);
				seed = next(seed);
				boolean hasGravel = this.gravel[place] + real(a, seed) * 0.2D > 3.0D;
				a = seed = next(seed);
				seed = next(seed);
				int soil = (int)(this.stone[place] / 3.0D + 3.0D + real(a, seed) * 0.25D);
				if(biome == BiomeGenBase.mushroomIsland || biome == BiomeGenBase.mushroomIslandShore) {
					// their ground reaches the water
					hasSand = hasGravel = false;
				}

				byte top = biome.topBlock;
				byte under = biome.fillerBlock;
				int left = -1;
				int floor = -1;
				boolean sandstone = biome != BiomeGenBase.alpha && biome != BiomeGenBase.alphaWinter;
				for(int y = 127; y >= 0; --y) {
					int random;
					do {
						seed = next(seed);
						random = (int)(seed >>> 17);
					} while(random > fair);

					if(y < 5 && y <= random % bedrock - bedrockLift) {
						blocks[column + y] = (byte)Block.bedrock.blockID;
						continue;
					}

					byte block = blocks[column + y];
					if(block == 0) {
						left = -1;
					} else if(block == rock) {
						if(floor < 0) {
							floor = y;
						}

						if(left == -1) {
							if(soil <= 0) {
								top = 0;
								under = rock;
							} else if(y >= SEA - 4 && y <= SEA + 1) {
								top = biome.topBlock;
								under = biome.fillerBlock;
								if(hasGravel) {
									top = 0;
									under = (byte)Block.gravel.blockID;
								}

								if(hasSand) {
									top = sandy;
									under = sandy;
								}
							}

							if(y < SEA && top == 0) {
								top = water;
							}

							left = soil;
							blocks[column + y] = y >= SEA - 1 ? top : under;
						} else if(left > 0) {
							--left;
							blocks[column + y] = under;
							if(left == 0 && under == sandy && sandstone) {
								seed = next(seed);
								left = (int)(4L * (seed >>> 17) >> 31);
								under = (byte)Block.sandStone.blockID;
							}
						}
					}
				}

				if(floor < SEA - 8 && biome != BiomeGenBase.mushroomIsland) {
					biomes[z * 16 + x] = isCold(biome) ? BiomeGenBase.frozenOcean : BiomeGenBase.ocean;
				}
			}
		}
	}

	/** Random.nextDouble from two of its numbers. */
	private static double real(long a, long b) {
		return (double)((a >>> 22 << 27) + (b >>> 21)) * 1.1102230246251565E-16D;
	}
}
