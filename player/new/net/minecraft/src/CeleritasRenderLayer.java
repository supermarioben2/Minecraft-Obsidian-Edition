package net.minecraft.src;

/**
 * The terrain layers Celeritas draws, and how they map to 1.6.4's two render passes (0: solid and cut-out, 1: water and
 * ice).
 *
 * Obsidian Edition: ported from Angelica's BlockRenderLayer (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
enum CeleritasRenderLayer {
	SOLID,
	CUTOUT,
	CUTOUT_MIPPED,
	TRANSLUCENT;

	int toVanillaPass() {
		return this == TRANSLUCENT ? 1 : 0;
	}

	static CeleritasRenderLayer fromVanillaPass(int var0) {
		return var0 == 0 ? CUTOUT_MIPPED : TRANSLUCENT;
	}
}
