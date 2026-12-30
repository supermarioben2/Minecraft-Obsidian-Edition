package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: pieces of 1.6.4's biomes in the land of Beta or Alpha: jungles, extreme hills, mushroom islands and so on. The idea,
 * the other way round, is from the "Modern Beta" worlds of Minecraft: Silver Edition (MIT, docs/licences/SILVER.md). There is at
 * most one in each square, and it never reaches the next square. With large biomes the squares and the pieces are 4 times as
 * wide. The sea is not, so mushroom islands keep their size and their own squares.
 */
final class BetaPatches {
	private static final int CELL = 640;
	private static final int MAX_CELLS = 8192;
	private final int size;
	/** How wide a square is. */
	final int cell;
	/** With large biomes: the mushroom islands, and nothing else. Null otherwise, as they are among the pieces then. */
	private final BetaPatches islands;
	private final boolean onlyIslands;
	/** Only pieces with snow, and still the islands. */
	private final boolean winter;
	private final long seed;
	private final BetaLand land;
	private final BetaNoise.Simplex edges;
	private LongHashMap cells = new LongHashMap();
	private Cell last;

	/** What a square has; biome is null if it has nothing. */
	static final class Cell {
		private final int x;
		private final int z;
		BiomeGenBase biome;
		int middleX;
		int middleZ;
		private int radius;

		private Cell(int x, int z) {
			this.x = x;
			this.z = z;
		}

		boolean isIsland() {
			return this.biome == BiomeGenBase.mushroomIsland;
		}
	}

	BetaPatches(long seed, BetaLand land, int size, boolean winter) {
		this(seed, land, size, winter, false);
	}

	private BetaPatches(long seed, BetaLand land, int size, boolean winter, boolean onlyIslands) {
		this.size = size;
		this.cell = CELL * size;
		this.onlyIslands = onlyIslands;
		this.winter = winter;
		this.islands = size == 1 ? null : new BetaPatches(seed, land, 1, winter, true);
		this.seed = seed;
		this.land = land;
		this.edges = new BetaNoise.Simplex(new Random(seed ^ 7146057691288625177L), 2);
	}

	Cell cellAt(int x, int z) {
		return this.cell(Math.floorDiv(x, this.cell), Math.floorDiv(z, this.cell));
	}

	Cell cell(int x, int z) {
		if(this.last != null && this.last.x == x && this.last.z == z) {
			return this.last;
		}

		long key = ChunkCoordIntPair.chunkXZ2Int(x, z);
		Cell cell = (Cell)this.cells.getValueByKey(key);
		if(cell == null) {
			cell = this.choose(x, z);
			if(this.cells.getNumHashElements() >= MAX_CELLS) {
				this.cells = new LongHashMap();
			}

			this.cells.add(key, cell);
		}

		return this.last = cell;
	}

	private Cell choose(int cellX, int cellZ) {
		Cell cell = new Cell(cellX, cellZ);
		Random random = new Random(this.seed ^ (long)cellX * 341873128712L ^ (long)cellZ * 132897987541L ^ 6028083L);
		if(this.islands == null && random.nextInt(3) == 0 && this.findSea(cell, random)) {
			cell.biome = BiomeGenBase.mushroomIsland;
			return cell;
		}

		if(this.onlyIslands || random.nextInt(10) == 0) {
			return cell;
		}

		for(int tries = 0; tries < 8; ++tries) {
			this.place(cell, (100 + random.nextInt(101)) * this.size, random);
			int wet = 0;
			int high = 0;
			for(int i = 0; i < 9; ++i) {
				int ground = this.ground(cell, i, 72 * this.size);
				high = Math.max(high, ground);
				if(ground < BetaLand.SEA) {
					++wet;
				}
			}

			if(wet <= 3) {
				cell.biome = this.biomeFor(cell.middleX, cell.middleZ, high >= 88, random);
				break;
			}
		}

		return cell;
	}

	/** Somewhere in the square, as far from its edges as the radius needs. */
	private void place(Cell cell, int radius, Random random) {
		int room = this.reach(radius);
		cell.radius = radius;
		cell.middleX = cell.x * this.cell + room + random.nextInt(this.cell - 2 * room);
		cell.middleZ = cell.z * this.cell + room + random.nextInt(this.cell - 2 * room);
	}

	/** The height at the middle or one of eight places around it. */
	private int ground(Cell cell, int i, int away) {
		return this.land.ground(cell.middleX + (i / 3 - 1) * away, cell.middleZ + (i % 3 - 1) * away, false);
	}

	/** Open sea for a mushroom island. */
	private boolean findSea(Cell cell, Random random) {
		for(int tries = 0; tries < 24; ++tries) {
			this.place(cell, 34 + random.nextInt(24), random);
			// the middle first, as most places fail there
			boolean sea = this.ground(cell, 4, 0) < BetaLand.SEA - 5;
			for(int i = 0; sea && i < 9; ++i) {
				sea = this.ground(cell, i, 60) < BetaLand.SEA - 3;
			}

			if(sea) {
				return true;
			}
		}

		return false;
	}

	/** One that suits Beta's climate there. Alpha had none, but this way what is cold and what is hot are not side by side. */
	private BiomeGenBase biomeFor(int x, int z, boolean high, Random random) {
		double warm = this.land.climate.warmAt(x, z);
		int kind = BetaClimate.kind(warm, this.land.climate.wetAt(x, z));
		BiomeGenBase[] biomes;
		if(warm < 0.5D || this.winter) {
			biomes = high ? new BiomeGenBase[]{BiomeGenBase.iceMountains, BiomeGenBase.taigaHills} : new BiomeGenBase[]{BiomeGenBase.taiga, BiomeGenBase.icePlains};
		} else if(kind == BetaClimate.DESERT || kind == BetaClimate.SAVANNA) {
			biomes = high ? new BiomeGenBase[]{BiomeGenBase.extremeHills, BiomeGenBase.desertHills} : new BiomeGenBase[]{BiomeGenBase.desert, BiomeGenBase.plains};
		} else if(kind == BetaClimate.RAINFOREST || kind == BetaClimate.SEASONAL_FOREST) {
			biomes = high ? new BiomeGenBase[]{BiomeGenBase.jungle, BiomeGenBase.extremeHills} : new BiomeGenBase[]{BiomeGenBase.jungle, BiomeGenBase.jungle, BiomeGenBase.swampland, BiomeGenBase.plains};
		} else {
			biomes = high ? new BiomeGenBase[]{BiomeGenBase.extremeHills, BiomeGenBase.extremeHills, BiomeGenBase.forest, BiomeGenBase.jungle} : new BiomeGenBase[]{BiomeGenBase.swampland, BiomeGenBase.plains, BiomeGenBase.forest, BiomeGenBase.extremeHills, BiomeGenBase.jungle};
		}

		return biomes[random.nextInt(biomes.length)];
	}

	/** Further than its ragged edge can be from the middle. */
	private int reach(int radius) {
		return radius + 60 * this.size;
	}

	/** How far inside the edge of the square's piece this place is; below 0 outside. */
	private double inside(Cell cell, int x, int z) {
		double dx = (double)(x - cell.middleX);
		double dz = (double)(z - cell.middleZ);
		double away = dx * dx + dz * dz;
		int reach = this.reach(cell.radius);
		if(away >= (double)(reach * reach)) {
			return -1000.0D;
		}

		away = Math.sqrt(away);
		double calm = cell.isIsland() ? 0.4D : 1.0D;
		// wide bends and a rough edge
		return (double)cell.radius + calm * (this.edges.at(x, z, 0.02D / (double)this.size, 1.0D) * 22.0D * (double)this.size + this.edges.at(x, z, 0.3D, 1.0D) * 5.0D) - away;
	}

	/** The biome of 1.6.4 here, or null where it is Beta's. */
	BiomeGenBase at(int x, int z) {
		BiomeGenBase island = this.islands == null ? null : this.islands.at(x, z);
		if(island != null) {
			return island;
		}

		Cell cell = this.cellAt(x, z);
		if(cell.biome == null) {
			return null;
		}

		double inside = this.inside(cell, x, z);
		if(cell.isIsland()) {
			return inside > 3.0D ? BiomeGenBase.mushroomIsland : (inside > -4.0D ? BiomeGenBase.mushroomIslandShore : null);
		} else if(inside <= 0.0D) {
			return null;
		} else if(cell.biome == BiomeGenBase.extremeHills) {
			return inside < 16.0D * (double)this.size ? BiomeGenBase.extremeHillsEdge : cell.biome;
		} else if(inside > 30.0D * (double)this.size && this.edges.at(x + 5000, z, 0.02D / (double)this.size, 1.0D) > 0.35D) {
			return withHills(cell.biome);
		} else {
			return cell.biome;
		}
	}

	/** Whether any piece can have this biome in it. */
	boolean canHave(BiomeGenBase biome) {
		if(this.winter) {
			return biome == BiomeGenBase.taiga || biome == BiomeGenBase.taigaHills || biome == BiomeGenBase.icePlains || biome == BiomeGenBase.iceMountains || biome == BiomeGenBase.mushroomIsland || biome == BiomeGenBase.mushroomIslandShore;
		}

		return biome != null && biome.biomeID <= BiomeGenBase.jungleHills.biomeID && biome != BiomeGenBase.river && biome != BiomeGenBase.frozenRiver && biome != BiomeGenBase.beach && biome != BiomeGenBase.hell && biome != BiomeGenBase.sky;
	}

	/** Whether the piece near here can have this biome in it; false is certain. */
	boolean mayHave(int id, int x, int z) {
		if(this.islands != null && this.islands.mayHave(id, x, z)) {
			return true;
		}

		BiomeGenBase biome = this.cellAt(x, z).biome;
		return biome != null && (biome.biomeID == id || biome == BiomeGenBase.mushroomIsland && id == BiomeGenBase.mushroomIslandShore.biomeID || biome == BiomeGenBase.extremeHills && id == BiomeGenBase.extremeHillsEdge.biomeID || withHills(biome).biomeID == id);
	}

	/** What 1.6.4 has here and there within its biomes. */
	private static BiomeGenBase withHills(BiomeGenBase biome) {
		return biome == BiomeGenBase.jungle ? BiomeGenBase.jungleHills : (biome == BiomeGenBase.forest ? BiomeGenBase.forestHills : (biome == BiomeGenBase.taiga ? BiomeGenBase.taigaHills : (biome == BiomeGenBase.desert ? BiomeGenBase.desertHills : (biome == BiomeGenBase.icePlains ? BiomeGenBase.iceMountains : biome))));
	}

	/** How high a mushroom island's ground is here, or 0 if there is none. */
	double islandGround(int x, int z) {
		if(this.islands != null) {
			return this.islands.islandGround(x, z);
		}

		Cell cell = this.cellAt(x, z);
		if(!cell.isIsland()) {
			return 0.0D;
		}

		double inside = this.inside(cell, x, z);
		return inside < -40.0D ? 0.0D : (inside < 0.0D ? 64.0D + inside : 64.0D + Math.min(9.0D, inside * 0.4D) * (1.0D + this.edges.at(x, z, 0.08D, 1.0D) * 0.4D));
	}
}
