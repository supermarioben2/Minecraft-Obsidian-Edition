package net.minecraft.src;

import org.embeddedt.embeddium.api.util.ColorABGR;
import org.embeddedt.embeddium.impl.model.light.DiffuseProvider;
import org.embeddedt.embeddium.impl.model.quad.properties.ModelQuadFacing;

/**
 * Vanilla's side shading for Celeritas smooth lighting: the bottom at half brightness, north and south at 0.8, east and
 * west at 0.6, the top at full, as RenderBlocks shades them.
 *
 * Obsidian Edition: ported from Angelica's VanillaDiffuseProvider (https://github.com/GTNewHorizons/Angelica), licensed
 * under the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasDiffuse implements DiffuseProvider {
	static final CeleritasDiffuse INSTANCE = new CeleritasDiffuse();
	private static final float DOWN = 0.5F;
	private static final float UP = 1.0F;
	private static final float NORTH_SOUTH = 0.8F;
	private static final float EAST_WEST = 0.6F;

	private CeleritasDiffuse() {
	}

	public float getDiffuse(float var1, float var2, float var3, boolean var4) {
		return !var4 ? 1.0F : Math.min(var1 * var1 * EAST_WEST + var2 * var2 * (var2 >= 0.0F ? UP : DOWN) + var3 * var3 * NORTH_SOUTH, 1.0F);
	}

	public float getDiffuse(ModelQuadFacing var1, boolean var2) {
		return !var2 ? 1.0F : diffuse(var1);
	}

	private static float diffuse(ModelQuadFacing var0) {
		switch(var0) {
		case NEG_Y:
			return DOWN;
		case POS_Y:
			return UP;
		case NEG_Z:
		case POS_Z:
			return NORTH_SOUTH;
		case NEG_X:
		case POS_X:
			return EAST_WEST;
		default:
			return 1.0F;
		}
	}

	float getInverseDiffuse(ModelQuadFacing var1) {
		return 1.0F / diffuse(var1);
	}

	static int multiplyColor(int var0, float var1) {
		if(var1 == 1.0F) {
			return var0;
		} else {
			int var2 = Math.min(255, (int)((float)ColorABGR.unpackRed(var0) * var1));
			int var3 = Math.min(255, (int)((float)ColorABGR.unpackGreen(var0) * var1));
			int var4 = Math.min(255, (int)((float)ColorABGR.unpackBlue(var0) * var1));
			return ColorABGR.pack(var2, var3, var4, ColorABGR.unpackAlpha(var0));
		}
	}
}
