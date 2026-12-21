package net.minecraft.src;

/**
 * Particles and water: finds the particles that may be seen through water, ice, a portal or another block drawn in
 * the see-through pass (Block.getRenderBlockPass() == 1).
 *
 * Particles don't write depth, so water drawn after them covered them all, also those in front of it. They are now
 * drawn after the water, where depth hides the ones behind it, and the ones this class finds are drawn before the
 * water as well, so that they still show through it. When in doubt the answer is yes: a particle drawn both times
 * looks right, one that is missed can't be seen through the water.
 */
final class BehindWater {
	private static final int FARTHEST = 64;
	/** Blocks looked at in one round; the particles left after that count as behind. */
	private static final int MOST_LOOKS = 60000;
	private static final boolean[] seeThrough = new boolean[4096];
	private static boolean known;
	/** The checks are redone every game tick, and when the camera has moved this far. */
	private static final double CAMERA_MOVED = 0.1D;
	/** Which round of checks this is; every particle is checked once a round. */
	final int round;
	private final World world;
	private final double camX;
	private final double camY;
	private final double camZ;
	private int looks;
	private Chunk chunk;
	private int chunkX;
	private int chunkZ;

	BehindWater(World var1, double var2, double var4, double var6, int var9) {
		this.round = var9;
		this.world = var1;
		this.camX = var2;
		this.camY = var4;
		this.camZ = var6;
		if(!known) {
			for(int var8 = 0; var8 < seeThrough.length; ++var8) {
				seeThrough[var8] = Block.blocksList[var8] != null && Block.blocksList[var8].getRenderBlockPass() == 1;
			}

			known = true;
		}
	}

	/** Whether these checks no longer hold for a camera at this place. */
	boolean cameraMoved(double var1, double var3, double var5) {
		double var7 = var1 - this.camX;
		double var9 = var3 - this.camY;
		double var11 = var5 - this.camZ;
		return var7 * var7 + var9 * var9 + var11 * var11 > CAMERA_MOVED * CAMERA_MOVED;
	}

	/** Whether to draw this particle before the water. It moves between two ticks' places, so either one counts. */
	boolean mayHide(EntityFX var1) {
		if(var1.waterRound != this.round) {
			var1.waterRound = this.round;
			var1.wasBehindWater = var1.behindWater;
			var1.behindWater = this.mayHide(var1.posX, var1.posY, var1.posZ);
		}

		return var1.behindWater || var1.wasBehindWater;
	}

	private boolean isSeeThrough(int var1, int var2, int var3) {
		if(var2 < 0 || var2 > 255) {
			return false;
		}

		int var4 = var1 >> 4;
		int var5 = var3 >> 4;
		if(this.chunk == null || var4 != this.chunkX || var5 != this.chunkZ) {
			this.chunk = this.world.getChunkFromChunkCoords(var4, var5);
			this.chunkX = var4;
			this.chunkZ = var5;
		}

		++this.looks;
		return seeThrough[this.chunk.getBlockID(var1 & 15, var2, var3 & 15)];
	}

	/** Whether the line from the camera to this place touches the space of a see-through block. */
	private boolean mayHide(double var1, double var3, double var5) {
		double var7 = var1 - this.camX;
		double var9 = var3 - this.camY;
		double var11 = var5 - this.camZ;
		int var13 = MathHelper.floor_double(this.camX);
		int var14 = MathHelper.floor_double(this.camY);
		int var15 = MathHelper.floor_double(this.camZ);
		// The number of block borders the line crosses
		int var16 = Math.abs(MathHelper.floor_double(var1) - var13) + Math.abs(MathHelper.floor_double(var3) - var14) + Math.abs(MathHelper.floor_double(var5) - var15);
		if(var16 > FARTHEST || this.looks > MOST_LOOKS) {
			return true;
		}

		int var17 = var7 > 0.0D ? 1 : -1;
		int var18 = var9 > 0.0D ? 1 : -1;
		int var19 = var11 > 0.0D ? 1 : -1;
		// How far along the line (0 to 1) the next border is in each direction, and from one border to the next
		double var20 = var7 == 0.0D ? Double.MAX_VALUE : ((double)(var17 > 0 ? var13 + 1 : var13) - this.camX) / var7;
		double var22 = var9 == 0.0D ? Double.MAX_VALUE : ((double)(var18 > 0 ? var14 + 1 : var14) - this.camY) / var9;
		double var24 = var11 == 0.0D ? Double.MAX_VALUE : ((double)(var19 > 0 ? var15 + 1 : var15) - this.camZ) / var11;
		double var26 = Math.abs(1.0D / var7);
		double var28 = Math.abs(1.0D / var9);
		double var30 = Math.abs(1.0D / var11);

		while(!this.isSeeThrough(var13, var14, var15)) {
			if(var16-- <= 0) {
				return false;
			}

			if(var20 <= var22 && var20 <= var24) {
				var13 += var17;
				var20 += var26;
			} else if(var22 <= var24) {
				var14 += var18;
				var22 += var28;
			} else {
				var15 += var19;
				var24 += var30;
			}
		}

		return true;
	}
}
