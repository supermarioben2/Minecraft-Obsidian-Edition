package net.minecraft.src;

import org.embeddedt.embeddium.impl.model.light.data.LightDataAccess;

/**
 * The block facts Celeritas smooth lighting needs (light, opacity, shade), read through the chunk being built.
 *
 * Obsidian Edition: ported from Angelica's LightDataCache (https://github.com/GTNewHorizons/Angelica), licensed under the
 * GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md. Changed for 1.6.4: blocks are ids, and the
 * shade and cube checks use 1.6.4's Block methods, which give the same answers as the 1.7.10 ones Angelica uses.
 */
final class CeleritasLightCache extends LightDataAccess {
	private IBlockAccess world;

	void setWorld(IBlockAccess var1) {
		this.world = var1;
	}

	protected int compute(int var1, int var2, int var3) {
		IBlockAccess var4 = this.world;
		int var5 = var4.getBlockId(var1, var2, var3);
		Block var6 = Block.blocksList[var5];
		boolean var7 = var6 != null && var6.isOpaqueCube();
		boolean var8 = Block.isNormalCube(var5);
		int var9 = var6 == null ? 0 : Block.lightValue[var5];
		int var10;
		int var11;
		if(var7 && var9 == 0) {
			var10 = 0;
			var11 = 0;
		} else {
			int var12 = var4.getLightBrightnessForSkyBlocks(var1, var2, var3, 0);
			var10 = var12 >> 4 & 15;
			var11 = var12 >> 20 & 15;
		}

		float var13 = var9 == 0 && var6 != null ? var6.getAmbientOcclusionLightValue(var4, var1, var2, var3) : 1.0F;
		// Obsidian Edition: TNT and glowstone let no light through, but their material says they do. Light from behind them shone
		// through the corners of a room. As in the game's own smooth lighting, a block that stops all light always counts as solid.
		boolean var14 = var6 != null && (Block.lightOpacity[var5] == 255 || var6.blockMaterial.isOpaque() && Block.lightOpacity[var5] > 0);
		return packFC(var8) | packFO(var7) | packOP(var14) | packAO(var13) | packLU(var9) | packSL(var11) | packBL(var10);
	}
}
