package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: the land of Beta 1.7.3, for the world type of that name. Its shape, ground, caves, ores, trees and plants
 * are Beta's, after Moderner Beta (MIT, docs/licences/MODERNER-BETA.md) and Minecraft: Silver Edition (MIT,
 * docs/licences/SILVER.md). Structures, animals and ravines are 1.6.4's, and so is what grows in the pieces of 1.6.4's biomes.
 * The land of Alpha 1.1.2 is made here too, as most of it is the same.
 */
public class ChunkProviderBeta extends ChunkProviderGenerate {
	/** Beta put veins four blocks higher than 1.6.4 does. */
	private static final int VEIN_LIFT = 4;
	/** Stands beside the kinds of BetaClimate for Alpha's one biome. */
	private static final int ALPHA = -1;
	private final World world;
	private final BetaBiomes biomes;
	private final long seed;
	private final boolean structures;
	private final WorldGenerator clay = new WorldGenMinable(Block.blockClay.blockID, 32, Block.sand.blockID);
	private final WorldGenerator dirt = new WorldGenMinable(Block.dirt.blockID, 32);
	private final WorldGenerator gravel = new WorldGenMinable(Block.gravel.blockID, 32);
	private final WorldGenerator coal = new WorldGenMinable(Block.oreCoal.blockID, 16);
	private final WorldGenerator iron = new WorldGenMinable(Block.oreIron.blockID, 8);
	private final WorldGenerator gold = new WorldGenMinable(Block.oreGold.blockID, 8);
	private final WorldGenerator redstone = new WorldGenMinable(Block.oreRedstone.blockID, 7);
	private final WorldGenerator diamond = new WorldGenMinable(Block.oreDiamond.blockID, 7);
	private final WorldGenerator lapis = new WorldGenMinable(Block.oreLapis.blockID, 6);
	private final WorldGenerator oak = new WorldGenTrees(false);
	private final WorldGenerator bigOak = new WorldGenBigTree(false);
	private final WorldGenerator birch = new WorldGenForest(false);
	private final WorldGenerator pine = new WorldGenTaiga1();
	private final WorldGenerator spruce = new WorldGenTaiga2(false);
	private final WorldGenerator dandelion = new WorldGenFlowers(Block.plantYellow.blockID);
	private final WorldGenerator rose = new WorldGenFlowers(Block.plantRed.blockID);
	private final WorldGenerator brownMushroom = new WorldGenFlowers(Block.mushroomBrown.blockID);
	private final WorldGenerator redMushroom = new WorldGenFlowers(Block.mushroomRed.blockID);
	private final WorldGenerator tallGrass = new WorldGenTallGrass(Block.tallGrass.blockID, 1);
	private final WorldGenerator fern = new WorldGenTallGrass(Block.tallGrass.blockID, 2);
	private final WorldGenerator deadBush = new WorldGenDeadBush(Block.deadBush.blockID);
	private final WorldGenerator reeds = new WorldGenReed();
	private final WorldGenerator pumpkins = new WorldGenPumpkin();
	private final WorldGenerator cactus = new WorldGenCactus();
	private final WorldGenerator water = new WorldGenLiquids(Block.waterMoving.blockID);
	private final WorldGenerator lava = new WorldGenLiquids(Block.lavaMoving.blockID);
	/** The chunk's corner, while it is decorated. */
	private int x;
	private int z;

	public ChunkProviderBeta(World world, long seed, boolean structures) {
		this(world, seed, structures, world.getWorldChunkManager());
	}

	private ChunkProviderBeta(World world, long seed, boolean structures, WorldChunkManager biomes) {
		super(world, seed, structures, biomes);
		this.world = world;
		this.seed = seed;
		this.structures = structures;
		this.biomes = (BetaBiomes)biomes;
		this.villageGenerator = new MapGenVillage() {
			protected boolean canSpawnStructureAtCoords(int cx, int cz) {
				return super.canSpawnStructureAtCoords(cx, cz) && ChunkProviderBeta.this.biomes.isFirm(cx * 16 + 8, cz * 16 + 8);
			}
		};
		this.scatteredFeatureGenerator = new MapGenScatteredFeature() {
			protected boolean canSpawnStructureAtCoords(int cx, int cz) {
				return super.canSpawnStructureAtCoords(cx, cz) && ChunkProviderBeta.this.biomes.isFirm(cx * 16 + 8, cz * 16 + 8);
			}
		};
	}

	public LandMaker another() {
		return new ChunkProviderBeta(this.world, this.seed, this.structures, WorldProvider.moreBiomes(this.world));
	}

	public void generateTerrain(int cx, int cz, byte[] blocks) {
		BiomeGenBase[] here = this.biomes.loadBlockGeneratorData((BiomeGenBase[])null, cx * 16, cz * 16, 16, 16);
		this.biomes.land.shape(cx, cz, blocks, here);
	}

	public void replaceBlocksForBiome(int cx, int cz, byte[] blocks, BiomeGenBase[] here) {
		this.biomes.land.cover(cx, cz, blocks, here, (long)cx * 341873128712L + (long)cz * 132897987541L);
	}

	/** Beta had lakes in deserts too. Alpha had none. */
	protected boolean canHaveLake(BiomeGenBase biome) {
		return this.biomes.alpha == null || this.canHaveLava(biome) && super.canHaveLake(biome);
	}

	protected boolean canHaveLava(BiomeGenBase biome) {
		return this.biomes.alpha == null || biome != this.biomes.alpha && biome != BiomeGenBase.ocean && biome != BiomeGenBase.frozenOcean;
	}

	protected void decorate(BiomeGenBase biome, int x, int z) {
		BiomeGenBase piece = this.biomes.patches.at(x + 16, z + 16);
		int kind = this.biomes.alpha != null ? ALPHA : this.biomes.land.climate.kindAt(x + 16, z + 16);
		if(piece == null && kind == BetaClimate.TUNDRA) {
			piece = BiomeGenBase.icePlains;
		}

		if(piece != null) {
			piece.decorate(this.world, this.k, x, z);
		} else {
			this.decorateAsBeta(kind, x, z);
		}
	}

	/** In Beta's order, so that a seed without structures gives nearly the same trees and ores as then. */
	private void decorateAsBeta(int kind, int x, int z) {
		this.x = x;
		this.z = z;
		Random random = this.k;
		for(int i = 0; i < 10; ++i) {
			int px = x + random.nextInt(16);
			int py = random.nextInt(128);
			int pz = z + random.nextInt(16);
			if(this.world.getBlockMaterial(px, py, pz) == Material.water) {
				this.clay.generate(this.world, random, px, py + VEIN_LIFT, pz);
			}
		}

		this.veins(this.dirt, 20, 128);
		this.veins(this.gravel, 10, 128);
		this.veins(this.coal, 20, 128);
		this.veins(this.iron, 20, 64);
		this.veins(this.gold, 2, 32);
		this.veins(this.redstone, 8, 16);
		this.veins(this.diamond, 1, 16);
		int px = x + random.nextInt(16);
		int py = random.nextInt(16) + random.nextInt(16);
		this.lapis.generate(this.world, random, px, py + VEIN_LIFT, z + random.nextInt(16));

		int forest = this.biomes.land.trees(x, z, random);
		int trees = random.nextInt(10) == 0 ? 1 : 0;
		if(kind == BetaClimate.FOREST || kind == BetaClimate.RAINFOREST || kind == BetaClimate.TAIGA) {
			trees += forest + 5;
		} else if(kind == BetaClimate.SEASONAL_FOREST) {
			trees += forest + 2;
		} else if(kind == ALPHA) {
			trees += Math.max(0, forest);
		} else if(kind == BetaClimate.DESERT || kind == BetaClimate.PLAINS) {
			trees = 0;
		}

		for(int i = 0; i < trees; ++i) {
			int tx = x + random.nextInt(16) + 8;
			int tz = z + random.nextInt(16) + 8;
			if(kind == ALPHA && this.world.getHeightValue(tx, tz) > 121) {
				// Alpha's world ended just above: nothing grew on the monoliths
				continue;
			}

			WorldGenerator tree = this.tree(kind, random);
			tree.setScale(1.0D, 1.0D, 1.0D);
			tree.generate(this.world, random, tx, this.world.getHeightValue(tx, tz), tz);
		}

		this.plants(this.dandelion, kind == BetaClimate.SEASONAL_FOREST ? 4 : (kind == BetaClimate.PLAINS ? 3 : (kind == BetaClimate.FOREST || kind == BetaClimate.TAIGA || kind == ALPHA ? 2 : 0)));
		int grass = kind == BetaClimate.RAINFOREST || kind == BetaClimate.PLAINS ? 10 : (kind == BetaClimate.FOREST || kind == BetaClimate.SEASONAL_FOREST ? 2 : (kind == BetaClimate.TAIGA ? 1 : 0));
		if(kind == ALPHA && random.nextInt(20) == 0) {
			// there was none, but in 1.6.4 it is where seeds come from
			grass = 1;
		}

		for(int i = 0; i < grass; ++i) {
			this.plants(kind == BetaClimate.RAINFOREST && random.nextInt(3) != 0 ? this.fern : this.tallGrass, 1);
		}

		this.plants(this.deadBush, kind == BetaClimate.DESERT ? 2 : 0);
		this.plants(this.rose, random.nextInt(2) == 0 ? 1 : 0);
		this.plants(this.brownMushroom, random.nextInt(4) == 0 ? 1 : 0);
		this.plants(this.redMushroom, random.nextInt(8) == 0 ? 1 : 0);
		this.plants(this.reeds, 10);
		this.plants(this.pumpkins, random.nextInt(32) == 0 ? 1 : 0);
		this.plants(this.cactus, kind == BetaClimate.DESERT ? 10 : (kind == ALPHA ? 1 : 0));

		for(int i = 0; i < 50; ++i) {
			int sx = x + random.nextInt(16) + 8;
			int sy = random.nextInt(random.nextInt(120) + 8);
			this.water.generate(this.world, random, sx, sy, z + random.nextInt(16) + 8);
		}

		for(int i = 0; i < 20; ++i) {
			int sx = x + random.nextInt(16) + 8;
			int sy = random.nextInt(random.nextInt(random.nextInt(112) + 8) + 8);
			this.lava.generate(this.world, random, sx, sy, z + random.nextInt(16) + 8);
		}

	}

	private void veins(WorldGenerator vein, int count, int top) {
		for(int i = 0; i < count; ++i) {
			int vx = this.x + this.k.nextInt(16);
			int vy = this.k.nextInt(top);
			vein.generate(this.world, this.k, vx, vy + VEIN_LIFT, this.z + this.k.nextInt(16));
		}

	}

	private void plants(WorldGenerator plant, int count) {
		for(int i = 0; i < count; ++i) {
			int px = this.x + this.k.nextInt(16) + 8;
			int py = this.k.nextInt(128);
			plant.generate(this.world, this.k, px, py, this.z + this.k.nextInt(16) + 8);
		}

	}

	private WorldGenerator tree(int kind, Random random) {
		if(kind == BetaClimate.FOREST) {
			return random.nextInt(5) == 0 ? this.birch : (random.nextInt(3) == 0 ? this.bigOak : this.oak);
		} else if(kind == BetaClimate.RAINFOREST) {
			return random.nextInt(3) == 0 ? this.bigOak : this.oak;
		} else if(kind == BetaClimate.TAIGA) {
			return random.nextInt(3) == 0 ? this.pine : this.spruce;
		} else {
			return random.nextInt(10) == 0 ? this.bigOak : this.oak;
		}
	}

	/** In Beta it was colder higher up: mountains in mild land have snow on top. Pieces of 1.6.4 have 1.6.4's snow. */
	protected void finish(int x, int z) {
		if(this.biomes.alpha != null) {
			return;
		}

		for(int i = 0; i < 256; ++i) {
			int sx = x + (i & 15);
			int sz = z + (i >> 4);
			int y = this.world.getPrecipitationHeight(sx, sz);
			if(this.world.isAirBlock(sx, y, sz) && this.biomes.patches.at(sx, sz) == null && this.isCold(sx, y, sz)) {
				Material below = this.world.getBlockMaterial(sx, y - 1, sz);
				if(below.isSolid() && below != Material.ice) {
					this.world.setBlock(sx, y, sz, Block.snow.blockID, 0, 2);
				}
			}
		}

	}

	boolean isSnowy(int x, int y, int z) {
		return super.isSnowy(x, y, z) || this.biomes.alpha == null && this.biomes.patches.at(x, z) == null && this.isCold(x, y, z);
	}

	private boolean isCold(int x, int y, int z) {
		return y > 0 && y < 128 && this.biomes.land.climate.warmAt(x, z) - (double)(y - 64) / 64.0D * 0.3D < 0.5D;
	}

	public String makeString() {
		return this.biomes.alpha != null ? "AlphaLevelSource" : "BetaLevelSource";
	}
}
