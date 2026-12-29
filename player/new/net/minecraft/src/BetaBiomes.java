package net.minecraft.src;

import java.util.List;
import java.util.Random;

/**
 * Obsidian Edition: the biomes of a Beta 1.7.3 world: Beta's own by its climate, and here and there a piece of 1.6.4's
 * (BetaPatches).
 */
final class BetaBiomes extends WorldChunkManager {
	/** By the numbers in BetaClimate. Beta's Tundra is 1.6.4's Ice Plains. */
	private static final BiomeGenBase[] OF_KIND = {BiomeGenBase.rainforest, BiomeGenBase.swampland, BiomeGenBase.seasonalForest, BiomeGenBase.forest, BiomeGenBase.savanna, BiomeGenBase.shrubland, BiomeGenBase.taiga, BiomeGenBase.desert, BiomeGenBase.plains, BiomeGenBase.iceDesert, BiomeGenBase.icePlains};
	final BetaLand land;
	final BetaPatches patches;
	private final BiomeGenBase[] chunk = new BiomeGenBase[256];
	private int chunkX;
	private int chunkZ;
	private boolean chunkKnown;

	BetaBiomes(long seed, boolean large) {
		int size = large ? 4 : 1;
		this.land = new BetaLand(seed, size);
		this.patches = new BetaPatches(seed, this.land, size);
		this.land.patches = this.patches;
		List spawn = this.getBiomesToSpawnIn();
		spawn.add(BiomeGenBase.rainforest);
		spawn.add(BiomeGenBase.seasonalForest);
		spawn.add(BiomeGenBase.shrubland);
		spawn.add(BiomeGenBase.savanna);
	}

	/** Whether a biome can be in such a world at all. */
	static boolean canHave(int id) {
		return id != BiomeGenBase.river.biomeID && id != BiomeGenBase.frozenRiver.biomeID && id != BiomeGenBase.beach.biomeID && id != BiomeGenBase.hell.biomeID && id != BiomeGenBase.sky.biomeID;
	}

	/** The biome as the climate gives it: deep water only becomes ocean when the land is made. */
	private BiomeGenBase biomeAt(int x, int z) {
		BiomeGenBase biome = this.patches.at(x, z);
		return biome != null ? biome : OF_KIND[this.land.climate.kindAt(x, z)];
	}

	private BiomeGenBase[] chunk(int cx, int cz) {
		if(!this.chunkKnown || this.chunkX != cx || this.chunkZ != cz) {
			BetaClimate.Chunk climate = this.land.climate.chunk(cx, cz);
			for(int i = 0; i < 256; ++i) {
				int place = (i & 15) << 4 | i >> 4;
				BiomeGenBase biome = this.patches.at(cx * 16 + (i & 15), cz * 16 + (i >> 4));
				this.chunk[i] = biome != null ? biome : OF_KIND[BetaClimate.kind(climate.warm[place], climate.wet[place])];
			}

			this.chunkX = cx;
			this.chunkZ = cz;
			this.chunkKnown = true;
		}

		return this.chunk;
	}

	public float[] getRainfall(float[] out, int x, int z, int width, int depth) {
		BiomeGenBase[] biomes = this.getBiomeGenAt((BiomeGenBase[])null, x, z, width, depth, false);
		if(out == null || out.length < width * depth) {
			out = new float[width * depth];
		}

		for(int i = 0; i < width * depth; ++i) {
			out[i] = Math.min(1.0F, biomes[i].rainfall);
		}

		return out;
	}

	public float[] getTemperatures(float[] out, int x, int z, int width, int depth) {
		BiomeGenBase[] biomes = this.getBiomeGenAt((BiomeGenBase[])null, x, z, width, depth, false);
		if(out == null || out.length < width * depth) {
			out = new float[width * depth];
		}

		for(int i = 0; i < width * depth; ++i) {
			out[i] = Math.min(1.0F, biomes[i].temperature);
		}

		return out;
	}

	public BiomeGenBase[] getBiomesForGeneration(BiomeGenBase[] out, int x, int z, int width, int depth) {
		if(out == null || out.length < width * depth) {
			out = new BiomeGenBase[width * depth];
		}

		for(int i = 0; i < width * depth; ++i) {
			out[i] = this.biomeAt(x + i % width << 2, z + i / width << 2);
		}

		return out;
	}

	public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int width, int depth, boolean cached) {
		if(width == 16 && depth == 16 && (x & 15) == 0 && (z & 15) == 0) {
			if(cached) {
				return super.getBiomeGenAt(out, x, z, width, depth, true);
			}

			if(out == null || out.length < 256) {
				out = new BiomeGenBase[256];
			}

			System.arraycopy(this.chunk(x >> 4, z >> 4), 0, out, 0, 256);
			return out;
		}

		if(out == null || out.length < width * depth) {
			out = new BiomeGenBase[width * depth];
		}

		for(int i = 0; i < width * depth; ++i) {
			out[i] = this.biomeAt(x + i % width, z + i / width);
		}

		return out;
	}

	public boolean areBiomesViable(int x, int z, int radius, List allowed) {
		for(int i = x - radius >> 2; i <= x + radius >> 2; ++i) {
			for(int k = z - radius >> 2; k <= z + radius >> 2; ++k) {
				if(!allowed.contains(this.biomeAt(i << 2, k << 2))) {
					return false;
				}
			}
		}

		return true;
	}

	public ChunkPosition findBiomePosition(int x, int z, int radius, List allowed, Random random) {
		ChunkPosition found = null;
		int count = 0;
		for(int k = z - radius >> 2; k <= z + radius >> 2; ++k) {
			for(int i = x - radius >> 2; i <= x + radius >> 2; ++i) {
				if(allowed.contains(this.biomeAt(i << 2, k << 2)) && (found == null || random.nextInt(count + 1) == 0)) {
					found = new ChunkPosition(i << 2, 0, k << 2);
					++count;
				}
			}
		}

		return found;
	}

	/** Whether a square of 128 blocks can have this biome; false is certain. */
	boolean mayHave(int id, int x, int z) {
		if(id == BiomeGenBase.ocean.biomeID || id == BiomeGenBase.frozenOcean.biomeID) {
			return true;
		}

		for(BiomeGenBase biome : OF_KIND) {
			if(biome.biomeID == id) {
				return true;
			}
		}

		return this.patches.mayHave(id, x, z) || this.patches.mayHave(id, x + 127, z) || this.patches.mayHave(id, x, z + 127) || this.patches.mayHave(id, x + 127, z + 127);
	}

	/** Whether this place will have this biome once its land is made. */
	boolean has(int id, int x, int z) {
		boolean frozen = id == BiomeGenBase.frozenOcean.biomeID;
		boolean ocean = frozen || id == BiomeGenBase.ocean.biomeID;
		BiomeGenBase biome = this.biomeAt(x, z);
		return ocean ? BetaLand.isCold(biome) == frozen && this.land.ground(x, z, true) < BetaLand.SEA - 11 : biome.biomeID == id && (this.patches.at(x, z) != null || this.land.ground(x, z, true) > BetaLand.SEA - 7);
	}

	/** Whether there is firm ground for a building about here: the biomes don't know where the sea is. */
	boolean isDry(int x, int z) {
		int wet = 0;
		for(int i = 0; i < 5; ++i) {
			int side = i == 0 ? 0 : 20;
			if(this.land.ground(x + (i < 3 ? side : -side), z + ((i & 1) == 0 ? side : -side), true) < BetaLand.SEA - 1) {
				++wet;
			}
		}

		return wet <= 1;
	}

	/** Beta let you begin on a beach: walks about from the middle of the world until there is one. Null if there is none. */
	ChunkPosition findBeach(Random random, World world) {
		int x = 0;
		int z = 0;
		int land = 0;
		for(int tries = 0; tries < 10000; ++tries) {
			if(this.land.sandyShore(x, z)) {
				int ground = this.land.ground(x, z, false);
				// only now is land made, to see whether there is really sand
				if(ground >= BetaLand.SEA - 2 && ground <= BetaLand.SEA + 2 && ++land <= 100 && world.getFirstUncoveredBlock(x, z) == Block.sand.blockID) {
					return new ChunkPosition(x, 0, z);
				}
			}

			x += random.nextInt(64) - random.nextInt(64);
			z += random.nextInt(64) - random.nextInt(64);
		}

		return null;
	}
}
