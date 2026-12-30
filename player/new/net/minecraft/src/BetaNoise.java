package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: the noise that the land of Beta 1.7.3 and Alpha 1.1.2 is made of, so that a seed gives the land it gave then. The formulas follow
 * Moderner Beta (MIT, docs/licences/MODERNER-BETA.md), and every number comes out the same to the last bit. Unlike 1.6.4's, it
 * doesn't repeat far away, so the Far Lands are where they were. What is the same for a whole row is worked out once per row,
 * and entries nobody needs are left out.
 */
final class BetaNoise {
	/** For each of the 16 directions what x, y and z are multiplied by. */
	private static final double[] DIRECTIONS = new double[64];

	static {
		for(int i = 0; i < 16; ++i) {
			DIRECTIONS[i * 4 + (i < 8 ? 0 : 1)] += (i & 1) == 0 ? 1.0D : -1.0D;
			DIRECTIONS[i * 4 + (i < 4 ? 1 : (i == 12 || i == 14 ? 0 : 2))] += (i & 2) == 0 ? 1.0D : -1.0D;
		}
	}

	private BetaNoise() {
	}

	private static int floor(double v) {
		int i = (int)v;
		return v < (double)i ? i - 1 : i;
	}

	private static double fade(double t) {
		return t * t * t * (t * (t * 6.0D - 15.0D) + 10.0D);
	}

	private static double mix(double t, double a, double b) {
		return a + t * (b - a);
	}

	private static double slope(int hash, double x, double y, double z) {
		int i = (hash & 15) << 2;
		return DIRECTIONS[i] * x + DIRECTIONS[i + 1] * y + DIRECTIONS[i + 2] * z;
	}

	private static int[] shuffled(Random random) {
		int[] order = new int[512];
		for(int i = 0; i < 256; ++i) {
			order[i] = i;
		}

		for(int i = 0; i < 256; ++i) {
			int j = random.nextInt(256 - i) + i;
			int k = order[i];
			order[i] = order[j];
			order[j] = k;
			order[i + 256] = order[i];
		}

		return order;
	}

	/** Perlin noise in layers, each twice as wide and twice as strong as the one before. */
	static final class Layers {
		private final int[][] orders;
		private final double[] moves;
		// for one row at a time; land is made by one thread
		private int[] cellZ = new int[0];
		private double[] restZ;
		private double[] fadeZ;
		private int[] cellY = new int[0];
		private double[] restY;
		private double[] fadeY;
		/** The first entry in the same step. */
		private int[] stepY;

		Layers(Random random, int count) {
			this.orders = new int[count][];
			this.moves = new double[count * 3];
			for(int i = 0; i < count; ++i) {
				this.moves[i * 3] = random.nextDouble() * 256.0D;
				this.moves[i * 3 + 1] = random.nextDouble() * 256.0D;
				this.moves[i * 3 + 2] = random.nextDouble() * 256.0D;
				this.orders[i] = shuffled(random);
			}
		}

		/** A flat piece, x by x and then z by z. */
		double[] flat(double[] out, int x, int z, int sizeX, int sizeZ, double scaleX, double scaleZ) {
			return this.make(out, (double)x, 0.0D, (double)z, sizeX, 1, sizeZ, scaleX, 1.0D, scaleZ, null, true);
		}

		/** A piece, x by x, then z by z, then y by y. Where needed is given, the other entries stay 0. */
		double[] block(double[] out, double x, double y, double z, int sizeX, int sizeY, int sizeZ, double scaleX, double scaleY, double scaleZ, boolean[] needed) {
			return this.make(out, x, y, z, sizeX, sizeY, sizeZ, scaleX, scaleY, scaleZ, needed, false);
		}

		private double[] make(double[] out, double x, double y, double z, int sizeX, int sizeY, int sizeZ, double scaleX, double scaleY, double scaleZ, boolean[] needed, boolean flat) {
			int size = sizeX * sizeY * sizeZ;
			if(out == null || out.length != size) {
				out = new double[size];
			} else {
				java.util.Arrays.fill(out, 0.0D);
			}

			if(this.cellZ.length < sizeZ) {
				this.cellZ = new int[sizeZ];
				this.restZ = new double[sizeZ];
				this.fadeZ = new double[sizeZ];
			}

			if(this.cellY.length < sizeY) {
				this.cellY = new int[sizeY];
				this.restY = new double[sizeY];
				this.fadeY = new double[sizeY];
				this.stepY = new int[sizeY];
			}

			double wide = 1.0D;
			for(int i = 0; i < this.orders.length; ++i) {
				this.row(i, 2, z, sizeZ, scaleZ * wide, this.cellZ, this.restZ, this.fadeZ);
				if(flat) {
					this.addFlat(i, out, x, sizeX, sizeZ, scaleX * wide, 1.0D / wide);
				} else {
					this.row(i, 1, y, sizeY, scaleY * wide, this.cellY, this.restY, this.fadeY);
					// the original keeps the height of the first entry in a step for all entries in that step
					for(int j = 1; j < sizeY; ++j) {
						boolean same = this.cellY[j] == this.cellY[j - 1];
						this.stepY[j] = same ? this.stepY[j - 1] : j;
						if(same) {
							this.restY[j] = this.restY[j - 1];
						}
					}

					this.addBlock(i, out, x, sizeX, sizeY, sizeZ, scaleX * wide, 1.0D / wide, needed);
				}

				wide /= 2.0D;
			}

			return out;
		}

		private void row(int layer, int axis, double from, int size, double scale, int[] cells, double[] rests, double[] fades) {
			double move = this.moves[layer * 3 + axis];
			for(int i = 0; i < size; ++i) {
				double at = (from + (double)i) * scale + move;
				int cell = floor(at);
				at -= (double)cell;
				cells[i] = cell & 255;
				rests[i] = at;
				fades[i] = fade(at);
			}
		}

		private void addFlat(int layer, double[] out, double fromX, int sizeX, int sizeZ, double scaleX, double strength) {
			int[] order = this.orders[layer];
			int n = 0;
			for(int i = 0; i < sizeX; ++i) {
				double x = (fromX + (double)i) * scaleX + this.moves[layer * 3];
				int cell = floor(x);
				x -= (double)cell;
				double u = fade(x);
				int a = order[order[cell & 255]];
				int b = order[order[(cell & 255) + 1]];
				for(int k = 0; k < sizeZ; ++k) {
					double z = this.restZ[k];
					int aa = a + this.cellZ[k];
					int ba = b + this.cellZ[k];
					out[n++] += mix(this.fadeZ[k],
						mix(u, slope(order[aa], x, 0.0D, z), slope(order[ba], x - 1.0D, 0.0D, z)),
						mix(u, slope(order[aa + 1], x, 0.0D, z - 1.0D), slope(order[ba + 1], x - 1.0D, 0.0D, z - 1.0D))) * strength;
				}
			}
		}

		private void addBlock(int layer, double[] out, double fromX, int sizeX, int sizeY, int sizeZ, double scaleX, double strength, boolean[] needed) {
			int[] order = this.orders[layer];
			int[] cellY = this.cellY;
			int[] stepY = this.stepY;
			double[] restY = this.restY;
			double[] fadeY = this.fadeY;
			int n = 0;
			for(int i = 0; i < sizeX; ++i) {
				double x = (fromX + (double)i) * scaleX + this.moves[layer * 3];
				int cell = floor(x);
				x -= (double)cell;
				double u = fade(x);
				int a = order[cell & 255];
				int b = order[(cell & 255) + 1];
				for(int k = 0; k < sizeZ; ++k) {
					double z = this.restZ[k];
					double w = this.fadeZ[k];
					int cz = this.cellZ[k];
					int known = -1;
					double low = 0.0D;
					double high = 0.0D;
					double lowBack = 0.0D;
					double highBack = 0.0D;
					for(int j = 0; j < sizeY; ++j, ++n) {
						if(needed != null && !needed[n]) {
							continue;
						}

						if(stepY[j] != known) {
							known = stepY[j];
							int cy = cellY[j];
							double y = restY[j];
							int aa = order[a + cy] + cz;
							int ab = order[a + cy + 1] + cz;
							int ba = order[b + cy] + cz;
							int bb = order[b + cy + 1] + cz;
							low = mix(u, slope(order[aa], x, y, z), slope(order[ba], x - 1.0D, y, z));
							high = mix(u, slope(order[ab], x, y - 1.0D, z), slope(order[bb], x - 1.0D, y - 1.0D, z));
							lowBack = mix(u, slope(order[aa + 1], x, y, z - 1.0D), slope(order[ba + 1], x - 1.0D, y, z - 1.0D));
							highBack = mix(u, slope(order[ab + 1], x, y - 1.0D, z - 1.0D), slope(order[bb + 1], x - 1.0D, y - 1.0D, z - 1.0D));
						}

						double v = fadeY[j];
						out[n] += mix(w, mix(v, low, high), mix(v, lowBack, highBack)) * strength;
					}
				}
			}
		}

		/** One place, for the number of trees. */
		double at(double x, double y) {
			double sum = 0.0D;
			double wide = 1.0D;
			for(int i = 0; i < this.orders.length; ++i) {
				int[] order = this.orders[i];
				double px = x * wide + this.moves[i * 3];
				double py = y * wide + this.moves[i * 3 + 1];
				double pz = this.moves[i * 3 + 2];
				int cx = floor(px);
				int cy = floor(py);
				int cz = floor(pz);
				px -= (double)cx;
				py -= (double)cy;
				pz -= (double)cz;
				cy &= 255;
				cz &= 255;
				int a = order[cx & 255] + cy;
				int b = order[(cx & 255) + 1] + cy;
				int aa = order[a] + cz;
				int ab = order[a + 1] + cz;
				int ba = order[b] + cz;
				int bb = order[b + 1] + cz;
				double u = fade(px);
				double v = fade(py);
				sum += mix(fade(pz),
					mix(v, mix(u, slope(order[aa], px, py, pz), slope(order[ba], px - 1.0D, py, pz)),
						mix(u, slope(order[ab], px, py - 1.0D, pz), slope(order[bb], px - 1.0D, py - 1.0D, pz))),
					mix(v, mix(u, slope(order[aa + 1], px, py, pz - 1.0D), slope(order[ba + 1], px - 1.0D, py, pz - 1.0D)),
						mix(u, slope(order[ab + 1], px, py - 1.0D, pz - 1.0D), slope(order[bb + 1], px - 1.0D, py - 1.0D, pz - 1.0D)))) / wide;
				wide /= 2.0D;
			}

			return sum;
		}
	}

	/** Flat simplex noise in layers: the climate. */
	static final class Simplex {
		private static final double SKEW = 0.5D * (Math.sqrt(3.0D) - 1.0D);
		private static final double UNSKEW = (3.0D - Math.sqrt(3.0D)) / 6.0D;
		private static final double[] X = {1, -1, 1, -1, 1, -1, 1, -1, 0, 0, 0, 0};
		private static final double[] Y = {1, 1, -1, -1, 0, 0, 0, 0, 1, -1, 1, -1};
		private final int[][] orders;
		/** The direction for each entry of the order. */
		private final double[][] slopeX;
		private final double[][] slopeY;
		private final double[] moves;

		Simplex(Random random, int count) {
			this.orders = new int[count][];
			this.slopeX = new double[count][512];
			this.slopeY = new double[count][512];
			this.moves = new double[count * 2];
			for(int i = 0; i < count; ++i) {
				this.moves[i * 2] = random.nextDouble() * 256.0D;
				this.moves[i * 2 + 1] = random.nextDouble() * 256.0D;
				random.nextDouble();
				this.orders[i] = shuffled(random);
				for(int j = 0; j < 512; ++j) {
					this.slopeX[i][j] = X[this.orders[i][j] % 12];
					this.slopeY[i][j] = Y[this.orders[i][j] % 12];
				}
			}
		}

		/** One place; each layer is wide times as wide as the one before and twice as strong. */
		double at(int x, int z, double scale, double wide) {
			scale /= 1.5D;
			double sum = 0.0D;
			double strength = 1.0D;
			double width = 1.0D;
			for(int i = 0; i < this.orders.length; ++i) {
				sum += this.layer(i, (double)x, (double)z, scale * width) * (0.55D / strength);
				width *= wide;
				strength *= 0.5D;
			}

			return sum;
		}

		private double layer(int layer, double x, double y, double scale) {
			x = x * scale + this.moves[layer * 2];
			y = y * scale + this.moves[layer * 2 + 1];
			double skewed = (x + y) * SKEW;
			// Beta rounds whole negative numbers down by one more
			int i = x + skewed > 0.0D ? (int)(x + skewed) : (int)(x + skewed) - 1;
			int j = y + skewed > 0.0D ? (int)(y + skewed) : (int)(y + skewed) - 1;
			double t = (double)(i + j) * UNSKEW;
			double x0 = x - ((double)i - t);
			double y0 = y - ((double)j - t);
			int stepX = x0 > y0 ? 1 : 0;
			int stepY = 1 - stepX;
			double x1 = x0 - (double)stepX + UNSKEW;
			double y1 = y0 - (double)stepY + UNSKEW;
			double x2 = x0 - 1.0D + 2.0D * UNSKEW;
			double y2 = y0 - 1.0D + 2.0D * UNSKEW;
			i &= 255;
			j &= 255;
			int[] order = this.orders[layer];
			double[] sx = this.slopeX[layer];
			double[] sy = this.slopeY[layer];
			double sum = 0.0D;
			double d = 0.5D - x0 * x0 - y0 * y0;
			if(d >= 0.0D) {
				int k = i + order[j];
				d *= d;
				sum = d * d * (sx[k] * x0 + sy[k] * y0);
			}

			d = 0.5D - x1 * x1 - y1 * y1;
			if(d >= 0.0D) {
				int k = i + stepX + order[j + stepY];
				d *= d;
				sum += d * d * (sx[k] * x1 + sy[k] * y1);
			}

			d = 0.5D - x2 * x2 - y2 * y2;
			if(d >= 0.0D) {
				int k = i + 1 + order[j + 1];
				d *= d;
				sum += d * d * (sx[k] * x2 + sy[k] * y2);
			}

			return 70.0D * sum;
		}
	}
}
