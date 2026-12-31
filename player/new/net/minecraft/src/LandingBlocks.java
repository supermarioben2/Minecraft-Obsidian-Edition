package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Landing blocks: falling sand, gravel and anvils no longer vanish for a moment as they land.
 *
 * A falling block stopped being drawn as soon as its block arrived in the world, or when the server removed it,
 * but the chunk is only redrawn with the new block a frame or more later. For that moment nothing was there.
 * Now the falling block is drawn until the chunk shows its block: at most a second, and at most half a second
 * if the block hasn't arrived. A block that will break into an item when it lands (on a torch, say) is let go
 * at once. Client only. Idea from Minecraft Silver Edition (MIT licence); our own code.
 */
final class LandingBlocks {
	private static final List<EntityFallingSand> landed = new ArrayList<EntityFallingSand>();
	private static final List<Long> landedAt = new ArrayList<Long>();
	/** The chunk rebuild that will show each block, noted when the block arrives (later rebuilds may be for other reasons). */
	private static final Map<EntityFallingSand, Integer> waitFor = new WeakHashMap<EntityFallingSand, Integer>();

	private LandingBlocks() {
	}

	/** Whether the block this falling block turns into is in the world and the chunk has been redrawn with it. */
	static boolean shown(EntityFallingSand var0) {
		World var1 = var0.worldObj;
		int var2 = MathHelper.floor_double(var0.posX);
		int var3 = MathHelper.floor_double(var0.posY);
		int var4 = MathHelper.floor_double(var0.posZ);
		if(var1.getBlockId(var2, var3, var4) != var0.blockID && (var0.blockID != Block.snow.blockID || var1.getSnowOn(var2, var3, var4) == 0)) {
			waitFor.remove(var0);
			return false;
		}

		int[] var5 = Minecraft.getMinecraft().renderGlobal.chunkBuildProgress(var2, var3, var4);
		if(var5 == null) {
			return true;
		}

		Integer var6 = (Integer)waitFor.get(var0);
		if(var6 == null) {
			// The block's arrival marked the chunk for a rebuild; if it is already rebuilt, the block is in it.
			var6 = Integer.valueOf(var5[1]);
			waitFor.put(var0, var6);
		}

		return var5[0] >= var6.intValue();
	}

	/** The server removed this falling block: keep drawing it while its block isn't drawn yet. */
	static void removed(EntityFallingSand var0) {
		World var1 = var0.worldObj;
		int var2 = MathHelper.floor_double(var0.posX);
		int var3 = MathHelper.floor_double(var0.posY);
		int var4 = MathHelper.floor_double(var0.posZ);
		boolean var5 = var1.getBlockId(var2, var3, var4) == var0.blockID;
		// The same test the server makes before it places the block.
		boolean var6 = var5 || var1.canPlaceEntityOnSide(var0.blockID, var2, var3, var4, true, 1, (Entity)null, (ItemStack)null) && !BlockSand.canFallBelow(var1, var2, var3 - 1, var4);
		if(var6 && !shown(var0)) {
			var0.lastTickPosX = var0.prevPosX = var0.posX;
			var0.lastTickPosY = var0.prevPosY = var0.posY;
			var0.lastTickPosZ = var0.prevPosZ = var0.posZ;
			landed.add(var0);
			landedAt.add(Long.valueOf(var1.getTotalWorldTime()));
		}
	}

	/** Draws the landed blocks whose chunk doesn't show them yet; called with the other entities. */
	static void render(World var0, float var1, Vec3 var7, ICamera var8) {
		for(int var2 = landed.size() - 1; var2 >= 0; --var2) {
			EntityFallingSand var3 = (EntityFallingSand)landed.get(var2);
			long var4 = var0.getTotalWorldTime() - ((Long)landedAt.get(var2)).longValue();
			boolean var6 = var3.worldObj.getBlockId(MathHelper.floor_double(var3.posX), MathHelper.floor_double(var3.posY), MathHelper.floor_double(var3.posZ)) == var3.blockID;
			if(var3.worldObj != var0 || shown(var3) || var4 > (long)(var6 ? 20 : 10) || var4 < 0L) {
				landed.remove(var2);
				landedAt.remove(var2);
				waitFor.remove(var3);
			} else if(var3.isInRangeToRenderVec3D(var7) && var8.isBoundingBoxInFrustum(var3.boundingBox)) {
				// only where it can be seen, as other entities
				RenderManager.instance.renderEntity(var3, var1);
			}
		}
	}

	/** The side of this block with the most light in front of it: in a column, the space above is filled as well. */
	static int brightestSide(World var0, int var1, int var2, int var3) {
		int var4 = 1;
		int var5 = -1;
		for(int var6 = 0; var6 < 6; ++var6) {
			int var7 = var0.getBlockLightValue_do(var1 + Facing.offsetsXForSide[var6], var2 + Facing.offsetsYForSide[var6], var3 + Facing.offsetsZForSide[var6], false);
			if(var7 > var5) {
				var5 = var7;
				var4 = var6;
			}
		}

		return var4;
	}

	static int count() {
		return landed.size();
	}
}
