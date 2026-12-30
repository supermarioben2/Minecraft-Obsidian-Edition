package net.minecraft.src;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Obsidian Edition: the caves of Beta 1.7.3, after Moderner Beta (MIT, docs/licences/MODERNER-BETA.md).
 *
 * Tunnels begin in a chunk and run up to 8 chunks far. The original follows each of them again for all 289 chunks it might
 * reach. Here it is followed once, and its way is kept for the chunks around. Beta also gave a tunnel's branches another way
 * depending on which chunk was being made, and stopped following it a little early, so caves could end in a flat wall at the
 * border of a chunk. Here every chunk sees the same whole tunnel: the caves are Beta's, without those walls.
 */
public class MapGenBetaCaves extends MapGenBase {
	private static final Tunnel[] NONE = new Tunnel[0];
	/** For 32 by 32 chunks. */
	private final Start[] starts = new Start[1024];
	private final Random way = new FastRandom();
	private long seed;
	private long seedX;
	private long seedZ;

	/** The tunnels that begin in a chunk. */
	private static final class Start {
		private final int x;
		private final int z;
		private final Tunnel[] tunnels;

		private Start(int x, int z, Tunnel[] tunnels) {
			this.x = x;
			this.z = z;
			this.tunnels = tunnels;
		}
	}

	/** A row of hollows: for each its middle and how wide it is to the side. */
	private static final class Tunnel {
		private double[] hollows = new double[112 * 4];
		private int count;
		/** The height of a hollow as a part of its width. */
		private double flatness = 1.0D;
		/** A room: only the first hollow that has a place in a chunk is made there. */
		private boolean room;
		private double minX = Double.MAX_VALUE;
		private double minZ = Double.MAX_VALUE;
		private double maxX = -Double.MAX_VALUE;
		private double maxZ = -Double.MAX_VALUE;

		private void add(double x, double y, double z, double wide) {
			int i = this.count++ * 4;
			this.hollows[i] = x;
			this.hollows[i + 1] = y;
			this.hollows[i + 2] = z;
			this.hollows[i + 3] = wide;
			double reach = wide + 1.0D;
			this.minX = Math.min(this.minX, x - reach);
			this.minZ = Math.min(this.minZ, z - reach);
			this.maxX = Math.max(this.maxX, x + reach);
			this.maxZ = Math.max(this.maxZ, z + reach);
		}
	}

	public void generate(IChunkProvider provider, World world, int cx, int cz, byte[] blocks) {
		if(this.worldObj != world) {
			this.worldObj = world;
			this.seed = world.getSeed();
			this.b.setSeed(this.seed);
			this.seedX = this.b.nextLong() / 2L * 2L + 1L;
			this.seedZ = this.b.nextLong() / 2L * 2L + 1L;
			Arrays.fill(this.starts, null);
		}

		double minX = (double)(cx * 16);
		double minZ = (double)(cz * 16);
		for(int x = cx - this.range; x <= cx + this.range; ++x) {
			for(int z = cz - this.range; z <= cz + this.range; ++z) {
				int slot = x & 31 | (z & 31) << 5;
				Start start = this.starts[slot];
				if(start == null || start.x != x || start.z != z) {
					start = this.starts[slot] = this.plan(x, z);
				}

				for(Tunnel tunnel : start.tunnels) {
					if(tunnel.maxX >= minX && tunnel.minX <= minX + 16.0D && tunnel.maxZ >= minZ && tunnel.minZ <= minZ + 16.0D) {
						dig(tunnel, cx, cz, blocks);
					}
				}
			}
		}

	}

	private Start plan(int x, int z) {
		Random random = this.b;
		random.setSeed((long)x * this.seedX + (long)z * this.seedZ ^ this.seed);
		int count = random.nextInt(random.nextInt(random.nextInt(40) + 1) + 1);
		if(random.nextInt(15) != 0 || count == 0) {
			return new Start(x, z, NONE);
		}

		List tunnels = new ArrayList();
		for(int i = 0; i < count; ++i) {
			double startX = (double)(x * 16 + random.nextInt(16));
			double startY = (double)random.nextInt(random.nextInt(120) + 8);
			double startZ = (double)(z * 16 + random.nextInt(16));
			int ways = 1;
			if(random.nextInt(4) == 0) {
				this.follow(tunnels, startX, startY, startZ, 1.0F + random.nextFloat() * 6.0F, 0.0F, 0.0F, -1, -1, 0.5D);
				ways += random.nextInt(4);
			}

			for(int j = 0; j < ways; ++j) {
				float turn = random.nextFloat() * 3.141593F * 2.0F;
				float slope = (random.nextFloat() - 0.5F) * 2.0F / 8.0F;
				float wide = random.nextFloat() * 2.0F + random.nextFloat();
				this.follow(tunnels, startX, startY, startZ, wide, turn, slope, 0, 0, 1.0D);
			}
		}

		return new Start(x, z, (Tunnel[])tunnels.toArray(new Tunnel[tunnels.size()]));
	}

	private void follow(List tunnels, double x, double y, double z, float wide, float turn, float slope, int step, int steps, double flatness) {
		Random random = step > 0 ? new FastRandom() : this.way;
		random.setSeed(this.b.nextLong());
		int most = this.range * 16 - 16;
		if(steps <= 0) {
			steps = most - random.nextInt(most / 4);
		}

		Tunnel tunnel = new Tunnel();
		tunnel.flatness = flatness;
		// before its branches: what is dug first can matter for the grass
		tunnels.add(tunnel);
		if(step == -1) {
			step = steps / 2;
			tunnel.room = true;
		}

		int fork = random.nextInt(steps / 2) + steps / 4;
		boolean steady = random.nextInt(6) == 0;
		float turning = 0.0F;
		float sloping = 0.0F;
		for(; step < steps; ++step) {
			double side = 1.5D + (double)(MathHelper.sin((float)step * 3.141593F / (float)steps) * wide * 1.0F);
			float level = MathHelper.cos(slope);
			x += (double)(MathHelper.cos(turn) * level);
			y += (double)MathHelper.sin(slope);
			z += (double)(MathHelper.sin(turn) * level);
			slope *= steady ? 0.92F : 0.7F;
			slope += sloping * 0.1F;
			turn += turning * 0.1F;
			sloping *= 0.9F;
			turning *= 0.75F;
			sloping += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 2.0F;
			turning += (random.nextFloat() - random.nextFloat()) * random.nextFloat() * 4.0F;
			if(!tunnel.room && step == fork && wide > 1.0F) {
				// it becomes two smaller ones to the left and right
				this.follow(tunnels, x, y, z, random.nextFloat() * 0.5F + 0.5F, turn - 1.570796F, slope / 3.0F, step, steps, 1.0D);
				this.follow(tunnels, x, y, z, random.nextFloat() * 0.5F + 0.5F, turn + 1.570796F, slope / 3.0F, step, steps, 1.0D);
				break;
			}

			if(tunnel.room || random.nextInt(4) != 0) {
				tunnel.add(x, y, z, side);
			}
		}

		tunnel.hollows = Arrays.copyOf(tunnel.hollows, tunnel.count * 4);
	}

	private static void dig(Tunnel tunnel, int cx, int cz, byte[] blocks) {
		double[] hollows = tunnel.hollows;
		double middleX = (double)(cx * 16 + 8);
		double middleZ = (double)(cz * 16 + 8);
		for(int i = 0; i < hollows.length; i += 4) {
			double wide = hollows[i + 3];
			double reach = 16.0D + wide * 2.0D;
			if(Math.abs(hollows[i] - middleX) <= reach && Math.abs(hollows[i + 2] - middleZ) <= reach && hollow(cx * 16, cz * 16, hollows[i], hollows[i + 1], hollows[i + 2], wide, wide * tunnel.flatness, blocks) && tunnel.room) {
				return;
			}
		}

	}

	/** Makes one hollow, unless there is water around it. */
	private static boolean hollow(int fromX, int fromZ, double x, double y, double z, double wide, double high, byte[] blocks) {
		int minX = Math.max(0, MathHelper.floor_double(x - wide) - fromX - 1);
		int maxX = Math.min(16, MathHelper.floor_double(x + wide) - fromX + 1);
		int minY = Math.max(1, MathHelper.floor_double(y - high) - 1);
		int maxY = Math.min(120, MathHelper.floor_double(y + high) + 1);
		int minZ = Math.max(0, MathHelper.floor_double(z - wide) - fromZ - 1);
		int maxZ = Math.min(16, MathHelper.floor_double(z + wide) - fromZ + 1);
		byte water = (byte)Block.waterStill.blockID;
		for(int i = minX; i < maxX; ++i) {
			for(int k = minZ; k < maxZ; ++k) {
				int column = (i * 16 + k) * 128;
				boolean inner = i != minX && i != maxX - 1 && k != minZ && k != maxZ - 1;
				for(int j = maxY + 1; j >= minY - 1; --j) {
					if(blocks[column + j] == water) {
						return false;
					}

					// inside, only the top and the bottom are looked at
					if(inner && j != minY - 1 && j > minY) {
						j = minY;
					}
				}
			}
		}

		byte rock = (byte)Block.stone.blockID;
		byte dirt = (byte)Block.dirt.blockID;
		byte grass = (byte)Block.grass.blockID;
		for(int i = minX; i < maxX; ++i) {
			double dx = ((double)(i + fromX) + 0.5D - x) / wide;
			for(int k = minZ; k < maxZ; ++k) {
				double dz = ((double)(k + fromZ) + 0.5D - z) / wide;
				double away = dx * dx + dz * dz;
				if(away >= 1.0D) {
					continue;
				}

				int column = (i * 16 + k) * 128;
				boolean open = false;
				for(int j = maxY; j > minY; --j) {
					// the floor is flat, and everything is one block higher than it was worked out, as in Beta
					double dy = ((double)(j - 1) + 0.5D - y) / high;
					if(dy > -0.7D && away + dy * dy < 1.0D) {
						byte block = blocks[column + j];
						open |= block == grass;
						if(block == rock || block == dirt || block == grass) {
							if(j <= 10) {
								blocks[column + j] = (byte)Block.lavaMoving.blockID;
							} else {
								blocks[column + j] = 0;
								if(open && blocks[column + j - 1] == dirt) {
									blocks[column + j - 1] = grass;
								}
							}
						}
					}
				}
			}
		}

		return true;
	}
}
