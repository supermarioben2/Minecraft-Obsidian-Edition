package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: the monoliths put into Alpha 1.1.2 worlds. In Alpha they came where a noise went so low that the land turned
 * upside down, a handful in 49000 by 49000 blocks. Those still come by themselves (BetaLand). These are like them, but placed, so
 * that one can be found: the idea, how often and how large are from the "Modern Alpha" worlds of Minecraft: Silver Edition (MIT,
 * docs/licences/SILVER.md).
 */
final class BetaMonoliths {
	/** At most one in each square of this many blocks. */
	static final int CELL = 1400;
	private final long seed;
	private final BetaNoise.Simplex edges;
	private Place last;

	/** What a square has; the radii are 0 if it has nothing. */
	private static final class Place {
		private final int cellX;
		private final int cellZ;
		private int x;
		private int z;
		private int radiusX;
		private int radiusZ;

		private Place(int cellX, int cellZ) {
			this.cellX = cellX;
			this.cellZ = cellZ;
		}
	}

	BetaMonoliths(long seed) {
		this.seed = seed;
		this.edges = new BetaNoise.Simplex(new Random(seed ^ 7881706478447L), 1);
	}

	private Place place(int cellX, int cellZ) {
		Place place = this.last;
		if(place == null || place.cellX != cellX || place.cellZ != cellZ) {
			place = new Place(cellX, cellZ);
			Random random = new Random(this.seed ^ (long)cellX * 341873128712L ^ (long)cellZ * 132897987541L ^ 1835101551L);
			if(random.nextInt(3) != 0) {
				place.x = cellX * CELL + 150 + random.nextInt(CELL - 300);
				place.z = cellZ * CELL + 150 + random.nextInt(CELL - 300);
				place.radiusX = 25 + random.nextInt(50);
				place.radiusZ = 25 + random.nextInt(50);
			}

			this.last = place;
		}

		return place;
	}

	/** The middle of a square's monolith, or null. */
	int[] middle(int cellX, int cellZ) {
		Place place = this.place(cellX, cellZ);
		return place.radiusX == 0 ? null : new int[]{place.x, place.z};
	}

	boolean at(int x, int z) {
		Place place = this.place(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL));
		if(Math.abs(x - place.x) >= place.radiusX * 2 || Math.abs(z - place.z) >= place.radiusZ * 2) {
			return false;
		}

		double dx = (double)(x - place.x) / (double)place.radiusX;
		double dz = (double)(z - place.z) / (double)place.radiusZ;
		// wide bends, smaller ones, and a rough edge
		return Math.sqrt(dx * dx + dz * dz) < 1.0D + this.edges.at(x, z, 0.025D, 1.0D) * 0.8D + this.edges.at(x + 3000, z, 0.054D, 1.0D) * 0.9D + this.edges.at(x, z + 3000, 0.15D, 1.0D) * 0.25D;
	}
}
