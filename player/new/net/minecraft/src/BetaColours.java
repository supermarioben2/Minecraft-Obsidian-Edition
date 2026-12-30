package net.minecraft.src;

/**
 * Obsidian Edition: the rich greens of old versions for grass, leaves and vines. How a biome's green is chosen follows Minecraft:
 * Silver Edition's Beta Grass Colours (MIT, docs/licences/SILVER.md). Birch and spruce leaves, water and items in menus stay
 * as they are. Each biome's colours are worked out once, so drawing land is no slower than without.
 */
final class BetaColours {
	static final String[] NAMES = {"options.off", "Beta", "Alpha"};
	private static final int BETA = 1;
	/** Per biome, or null if this is off. Land is drawn by several threads, so they are only ever replaced as a whole. */
	private static volatile int[] grass;
	private static volatile int[] leaves;

	private BetaColours() {
	}

	/** After the setting or the resource pack's colour maps have changed. */
	static void update(int mode) {
		if(mode <= 0 || mode >= NAMES.length) {
			grass = null;
			leaves = null;
		} else {
			grass = makeColours(mode, false);
			leaves = makeColours(mode, true);
		}
	}

	private static int[] makeColours(int mode, boolean ofLeaves) {
		int[] colours = new int[BiomeGenBase.biomeList.length];
		for(int id = 0; id < colours.length; ++id) {
			BiomeGenBase biome = BiomeGenBase.biomeList[id];
			if(biome != null) {
				colours[id] = makeColour(biome, mode, ofLeaves);
			}
		}

		return colours;
	}

	private static int makeColour(BiomeGenBase biome, int mode, boolean ofLeaves) {
		if(biome == BiomeGenBase.hell || biome == BiomeGenBase.sky) {
			return ofLeaves ? biome.getBiomeFoliageColor() : biome.getBiomeGrassColor();
		}

		if(mode != BETA) {
			// Alpha had no biome colours: one fresh green everywhere
			return pick(0.95D, 0.8D, ofLeaves);
		}

		if(biome == BiomeGenBase.alpha || biome == BiomeGenBase.alphaWinter) {
			// its own green here too
			return pick(0.95D, 0.8D, ofLeaves);
		}

		if(biome == BiomeGenBase.swampland) {
			// a forest's colour instead of the murky one
			return ofLeaves ? BiomeGenBase.forest.getBiomeFoliageColor() : BiomeGenBase.forest.getBiomeGrassColor();
		}

		float warmth = biome.temperature;
		float wetness = biome.rainfall;
		if(biome == BiomeGenBase.extremeHills || biome == BiomeGenBase.extremeHillsEdge) {
			// their cold, dry climate would give a dull green
			warmth = 0.7F;
			wetness = 0.6F;
		} else if(wetness < 0.1F && warmth > 1.0F) {
			// deserts stay brown
			return ofLeaves ? biome.getBiomeFoliageColor() : biome.getBiomeGrassColor();
		}

		// Beta's land lay in the warm, wet part of the colour map. Squeezed into it, biomes still differ a little.
		return pick(0.68D + 0.32D * (double)Math.min(1.0F, warmth), 0.4D + 0.58D * (double)Math.min(1.0F, wetness), ofLeaves);
	}

	private static int pick(double warmth, double wetness, boolean ofLeaves) {
		return ofLeaves ? ColorizerFoliage.getFoliageColor(warmth, wetness) : ColorizerGrass.getGrassColor(warmth, wetness);
	}

	static int getGrass(BiomeGenBase biome) {
		int[] colours = grass;
		return colours == null ? biome.getBiomeGrassColor() : colours[biome.biomeID];
	}

	static int getLeaves(BiomeGenBase biome) {
		int[] colours = leaves;
		return colours == null ? biome.getBiomeFoliageColor() : colours[biome.biomeID];
	}

	/** The colour that what someone holds would have if it were placed where they stand, or -1 for its usual one. */
	static int getHeld(EntityLivingBase holder, ItemStack stack) {
		if(grass == null || holder.worldObj == null) {
			return -1;
		}

		int id = stack.itemID;
		int kind = stack.getItemDamage();
		boolean isGrass = id == Block.grass.blockID;
		boolean isLeaves = id == Block.leaves.blockID && (kind & 3) % 3 == 0;
		if(!isGrass && !isLeaves && id != Block.vine.blockID && (id != Block.tallGrass.blockID || kind == 0)) {
			return -1;
		}

		int x = MathHelper.floor_double(holder.posX);
		int z = MathHelper.floor_double(holder.posZ);
		if(id == Block.vine.blockID) {
			return getLeaves(holder.worldObj.getBiomeGenForCoords(x, z));
		} else if(id == Block.tallGrass.blockID) {
			return getGrass(holder.worldObj.getBiomeGenForCoords(x, z));
		}

		// these two blend with the land around them
		int red = 0;
		int green = 0;
		int blue = 0;
		for(int i = 0; i < 9; ++i) {
			BiomeGenBase biome = holder.worldObj.getBiomeGenForCoords(x + i % 3 - 1, z + i / 3 - 1);
			int colour = isLeaves ? getLeaves(biome) : getGrass(biome);
			red += colour >> 16 & 255;
			green += colour >> 8 & 255;
			blue += colour & 255;
		}

		return red / 9 << 16 | green / 9 << 8 | blue / 9;
	}
}
