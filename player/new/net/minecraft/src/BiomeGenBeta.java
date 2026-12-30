package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: the biomes only Beta or Alpha had, for Beta 1.7.3 and Alpha 1.1.2 worlds. Their land is decorated by
 * ChunkProviderBeta; the numbers here are for Superflat worlds made of them.
 */
public class BiomeGenBeta extends BiomeGenBase {
	private final boolean lush;

	private BiomeGenBeta(int id, boolean lush, int trees, int flowers, int grass) {
		super(id);
		this.lush = lush;
		this.theBiomeDecorator.treesPerChunk = trees;
		this.theBiomeDecorator.flowersPerChunk = flowers;
		this.theBiomeDecorator.grassPerChunk = grass;
	}

	static BiomeGenBase rainforest(int id) {
		BiomeGenBase biome = new BiomeGenBeta(id, true, 7, 0, 10);
		biome.J.add(new SpawnListEntry(EntityOcelot.class, 2, 1, 1));
		return biome;
	}

	static BiomeGenBase seasonalForest(int id) {
		BiomeGenBase biome = new BiomeGenBeta(id, false, 4, 4, 2);
		biome.K.add(new SpawnListEntry(EntityWolf.class, 5, 4, 4));
		return biome;
	}

	/** Shrubland and savanna: open land with a tree here and there. */
	static BiomeGenBase openLand(int id) {
		BiomeGenBase biome = new BiomeGenBeta(id, false, 0, 0, 0);
		biome.K.add(new SpawnListEntry(EntityHorse.class, 5, 2, 6));
		return biome;
	}

	/** Green hills with groups of trees. */
	static BiomeGenBase alpha(int id) {
		return new BiomeGenBeta(id, false, 2, 2, 0);
	}

	/** Sand under snow. */
	static BiomeGenBase iceDesert(int id) {
		BiomeGenBase biome = new BiomeGenBeta(id, false, -999, 0, 0);
		biome.K.clear();
		biome.topBlock = (byte)Block.sand.blockID;
		biome.fillerBlock = (byte)Block.sand.blockID;
		return biome;
	}

	public WorldGenerator getRandomWorldGenForTrees(Random random) {
		return (WorldGenerator)(random.nextInt(this.lush ? 3 : 10) == 0 ? this.worldGeneratorBigTree : this.worldGeneratorTrees);
	}

	public WorldGenerator getRandomWorldGenForGrass(Random random) {
		return new WorldGenTallGrass(Block.tallGrass.blockID, this.lush && random.nextInt(3) != 0 ? 2 : 1);
	}
}
