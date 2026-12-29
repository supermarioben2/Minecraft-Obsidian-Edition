package net.minecraft.src;

/**
 * Obsidian Edition: real darkness. Caves without a lamp are black, and how dark a night is follows the moon (NightSky).
 *
 * Based on More Darkness by Payangar (https://github.com/payangar-dev/more-darkness), MIT licence, see
 * docs/licences/NIGHT.md: how the light map is worked out, its night and its murky water. It is all done in the light
 * map, which everything in the world is lit through, so coloured light, dynamic lights and both terrain renderers follow
 * by themselves. Only what is seen changes: light levels, mobs and the server are as they were.
 */
final class Darkness {
	private static float open = 1.0F, openBefore = 1.0F;
	private static float daylight = 1.0F;
	private static float waterLight = 1.0F, waterLightBefore = 1.0F;
	private static int underWater;
	private static float waterEnd, waterEndBefore;
	/** Void fog's own measure of depth: under 1 it closes in. */
	private static float depth = 1.2F, depthBefore = 1.2F;
	private static World lastWorld;
	private static final float[] sky = new float[3];

	private Darkness() {
	}

	static boolean isOn(World world) {
		GameSettings settings = Minecraft.getMinecraft().gameSettings;
		int dimension = world.provider.dimensionId;
		return settings.realisticDarkness && (dimension == -1 ? settings.darkNether : dimension != 1 || settings.darkEnd);
	}

	/** The light that is left where there is none (Beta Darkness): until Beta 1.8 every block kept 5% of its colour, and 10% in the Nether. */
	static float least(World world) {
		return !Minecraft.getMinecraft().gameSettings.betaDarkness || !isOn(world) ? 0.0F : (world.provider.dimensionId == -1 ? 0.1F : 0.05F);
	}

	/** How much of the night there is, 0 by day and 1 once the sun is well down. */
	private static float night(World world, float partialTicks) {
		if(world.provider.hasNoSky) {
			return 0.0F;
		}

		float angle = world.getCelestialAngle(partialTicks);
		if(angle <= 0.25F || angle >= 0.75F) {
			return 0.0F;
		}

		float day = Math.max(0.0F, Math.abs(angle - 0.5F) - 0.2F) * 20.0F;
		return 1.0F - day * day * day;
	}

	private static float nightLight(World world, float partialTicks) {
		return Math.max(Minecraft.getMinecraft().gameSettings.nightBrightness, NightSky.moonlight(world, partialTicks));
	}

	/** Darkens the light map 1.6.4 has just worked out, unless it is to be kept: for night vision and lightning. */
	static void apply(int[] lightmap, World world, float flicker, float bossDarkness, boolean keep) {
		if(keep || !isOn(world)) {
			return;
		}

		GameSettings settings = Minecraft.getMinecraft().gameSettings;
		float[] table = world.provider.lightBrightnessTable;
		float night = night(world, 1.0F);
		float moon = NightSky.moonlight(world, 1.0F);
		float dimSky = world.provider.hasNoSky ? 0.0F : 1.0F + (nightLight(world, 1.0F) - 1.0F) * night;
		float sun = world.getSunBrightness(1.0F);
		float gain = 1.0F + LightTuning.EYE_GAIN * EyeEffects.rods();
		float floor = Math.max(settings.caveBrightness * LightTuning.CAVE_LIGHT, EyeEffects.darkSight());
		floor += least(world) * (1.0F - floor);
		float[] moonColour = NightSky.moonColour(NightSky.moonHeight(world, 1.0F));
		float moonShare = moon / (moon + 0.05F);
		float hueRed = 0.7F + (moonColour[0] - 0.7F) * moonShare;
		float hueGreen = 0.78F + (moonColour[1] - 0.78F) * moonShare;
		float hueBlue = 1.0F + (moonColour[2] - 1.0F) * moonShare;
		float hueLight = brightness(hueRed, hueGreen, hueBlue);
		float hue = night * LightTuning.MOON_TINT;
		float stars = world.provider.hasNoSky ? 0.0F : settings.nightBrightness * LightTuning.STARLIGHT * night * (1.0F - 0.6F * world.getRainStrength(1.0F));

		for(int skyLevel = 0; skyLevel < 16; ++skyLevel) {
			float skyPart = curve(skyLevel) * dimSky;
			float least = skyPart * 0.05F;
			float day = sun * skyPart;
			float base = table[skyLevel] * (day * (1.0F - least) + least) * (1.0F - 0.3F * bossDarkness);
			least = 0.35F * skyPart;
			sky[0] = sky[1] = base * (day * (1.0F - least) + least);
			sky[2] = base;
			// starlight, so that land under the open sky never goes as black as a cave
			float starlight = stars * skyPlain(skyLevel);
			sky[0] += starlight * 0.75F;
			sky[1] += starlight * 0.9F;
			sky[2] += starlight * 1.2F;
			// the End has no lamps of its own, so a faint glow keeps the dragon's island in sight
			if(world.provider.dimensionId == 1) {
				sky[0] += LightTuning.END_GLOW_RED;
				sky[1] += LightTuning.END_GLOW_GREEN;
				sky[2] += LightTuning.END_GLOW_BLUE;
			}

			// at night the light of the sky has the colour of the moon
			float level = brightness(sky[0], sky[1], sky[2]) / hueLight;
			sky[0] = (sky[0] + (hueRed * level - sky[0]) * hue) * gain;
			sky[1] = (sky[1] + (hueGreen * level - sky[1]) * hue) * gain;
			sky[2] = (sky[2] + (hueBlue * level - sky[2]) * hue) * gain;

			for(int blockLevel = 0; blockLevel < 16; ++blockLevel) {
				float blockPart = curve(blockLevel);
				// the last few steps of lamplight are lifted, so that it fades into the dark instead of ending at an edge
				float faint = 1.0F - (float)blockLevel / 15.0F;
				float red = blockPart * table[blockLevel] * (1.0F + LightTuning.LAMP_FADE * faint * faint) * (flicker * 0.1F + 1.5F);
				least = 0.4F * blockPart;
				float green = red * ((red * (1.0F - least) + least) * (1.0F - least) + least);
				float blue = red * (red * red * (1.0F - least) + least);
				float scale = LightTuning.LAMP_BRIGHTNESS * gain * (world.provider.dimensionId == 1 ? 0.75F : 1.0F);
				// lamps are brighter than the light map can hold: rolled off towards its limit they keep their colour instead of ending in a flat patch
				scale *= rollOff(red * scale);
				red = red * scale + sky[0];
				green = green * scale + sky[1];
				blue = blue * scale + sky[2];
				float lit = Math.max(skyPart, blockPart);
				least = 0.03F * lit;
				red = red * (0.99F - least) + least;
				green = green * (0.99F - least) + least;
				blue = blue * (0.99F - least) + least;
				float rest = floor * Math.max(0.0F, 1.0F - brightness(red, green, blue));
				// brightness lifts what is lit, never what is dark
				float gamma = settings.gammaSetting * lit;
				int index = skyLevel << 4 | blockLevel;
				lightmap[index] = 255 << 24 | channel(red + rest, gamma) << 16 | channel(green + rest, gamma) << 8 | channel(blue + rest, gamma);
			}
		}
	}

	/** What to multiply a light by (red is the brightest part of lamplight), so that it nears 1 without ever reaching it. */
	private static float rollOff(float light) {
		return light <= 0.5F ? 1.0F : (1.0F - 0.5F * (float)Math.exp((double)(1.0F - 2.0F * light))) / light;
	}

	private static float skyPlain(int level) {
		float part = (float)level / 15.0F;
		return part * part;
	}

	/** 1 where the player sees the sky, 0 deep in a cave. */
	static float open() {
		return open;
	}

	/** 1 by day and 0 at night and in worlds without a sky, wherever the player stands. */
	static float dayOutside(World world) {
		return world.provider.hasNoSky ? 0.0F : 1.0F - night(world, 1.0F);
	}

	/** 1 where the player stands in daylight, be it in the shade of trees, 0 in caves, at night and in worlds without a sky. */
	static float sunlit(World world) {
		return daylight * dayOutside(world);
	}

	private static float curve(int level) {
		float dark = 1.0F - (float)level / 15.0F;
		return 1.0F - dark * dark * dark * dark;
	}

	private static float brightness(float red, float green, float blue) {
		return red * 0.2126F + green * 0.7152F + blue * 0.0722F;
	}

	private static int channel(float value, float gamma) {
		value = Math.max(0.0F, Math.min(1.0F, value));
		float dark = 1.0F - value;
		return (int)((value * (1.0F - gamma) + (1.0F - dark * dark * dark * dark) * gamma) * 255.0F + 0.5F);
	}

	/** The world was left: it must not stay in memory. The next tick in a world starts afresh. */
	static void forgetWorld() {
		lastWorld = null;
	}

	/** Once a tick: how much sky there is where the player looks from, and how light and murky the water is. */
	static void tick(World world, EntityLivingBase viewer, int[] lightmap) {
		int x = MathHelper.floor_double(viewer.posX);
		int y = MathHelper.floor_double(viewer.posY + (double)viewer.getEyeHeight());
		int z = MathHelper.floor_double(viewer.posZ);
		int skyLevel = world.getSavedLightValue(EnumSkyBlock.Sky, x, y, z);
		int seen = lightmap[skyLevel << 4 | world.getSavedLightValue(EnumSkyBlock.Block, x, y, z)];
		float light = brightness((float)(seen >> 16 & 255), (float)(seen >> 8 & 255), (float)(seen & 255)) / 255.0F;
		float sky = Math.min(1.0F, (float)skyLevel / 5.0F);
		boolean fresh = world != lastWorld;
		lastWorld = world;
		openBefore = open;
		waterLightBefore = waterLight;
		waterEndBefore = waterEnd;
		open += (sky - open) * (fresh ? 1.0F : LightTuning.CAVE_SPEED);
		float outside = Math.max(0.0F, Math.min(1.0F, ((float)skyLevel - LightTuning.DAYLIGHT_FROM) / (LightTuning.DAYLIGHT_FULL - LightTuning.DAYLIGHT_FROM)));
		daylight += (outside - daylight) * (fresh ? 1.0F : LightTuning.DAYLIGHT_SPEED);
		daylight = Math.abs(outside - daylight) < 0.01F ? outside : daylight;
		waterLight += (light - waterLight) * (fresh ? 1.0F : 0.15F);
		depthBefore = depth;
		boolean creative = viewer instanceof EntityPlayer && ((EntityPlayer)viewer).capabilities.isCreativeMode;
		float deep = creative || !world.provider.getWorldHasVoidParticles() ? 1.2F : Math.max(0.0F, Math.min(1.2F, (float)skyLevel / 16.0F + (float)(viewer.posY + 4.0D) / 32.0F));
		depth += (deep - depth) * (fresh ? 1.0F : LightTuning.VOID_FOG_SPEED);
		if(!viewer.isInsideOfMaterial(Material.water)) {
			underWater = 0;
			return;
		}

		float seconds = (float)underWater++ / 20.0F;
		float used = seconds < 5.0F ? seconds * 0.12F : Math.min(1.0F, 0.6F + (seconds - 5.0F) * 0.016F);
		float murk = (murk(world, x, z) + murk(world, x + 4, z + 4) + murk(world, x - 4, z + 4) + murk(world, x + 4, z - 4) + murk(world, x - 4, z - 4)) / 5.0F;
		float end = LightTuning.WATER_SIGHT + LightTuning.WATER_SIGHT_GROWTH * used;
		end += (3.0F + 2.0F * used - end) * murk;
		end *= 1.0F + 0.3F * (float)EnchantmentHelper.getRespiration(viewer);
		if(viewer.isPotionActive(Potion.waterBreathing)) {
			end *= 1.5F;
		}

		if(underWater == 1) {
			waterEnd = waterEndBefore = end;
		} else {
			waterEnd += (end - waterEnd) * 0.02F;
		}
	}

	/** How much void fog there is where the player stands, 0 to 1. */
	static float voidFog(World world, float partialTicks) {
		return isOn(world) ? Math.max(0.0F, Math.min(1.0F, (1.0F - depthBefore - (depth - depthBefore) * partialTicks) / LightTuning.VOID_FOG_ONSET)) : 0.0F;
	}

	/** Where the fog ends, given where it would without void fog. Deep down it ends where it does in 1.6.4. */
	static float voidEnd(World world, float end, float partialTicks) {
		float share = voidFog(world, partialTicks);
		if(share <= 0.0F) {
			return end;
		}

		float light = depthBefore + (depth - depthBefore) * partialTicks;
		return Math.min(end, end + (Math.max(LightTuning.VOID_FOG_NEAREST, 100.0F * light * light) - end) * share);
	}

	private static float murk(World world, int x, int z) {
		return world.getBiomeGenForCoords(x, z) == BiomeGenBase.swampland ? 0.6F : 0.0F;
	}

	/** How far one can see under water, or 0 to leave the fog to 1.6.4. */
	static float waterEnd(World world, float partialTicks) {
		return isOn(world) && Minecraft.getMinecraft().gameSettings.murkyWater ? waterEndBefore + (waterEnd - waterEndBefore) * partialTicks : 0.0F;
	}

	/** What the fog's colour is multiplied by, so that the distance isn't lighter than what stands in front of it. */
	static float fogLevel(World world, boolean inWater, float partialTicks) {
		if(!isOn(world)) {
			return 1.0F;
		}

		if(inWater) {
			return Math.min(Minecraft.getMinecraft().gameSettings.murkyWater ? 2.2F : 1.0F, 0.03F + 3.5F * MathHelper.sqrt_float(Math.max(0.0F, waterLightBefore + (waterLight - waterLightBefore) * partialTicks)));
		}

		if(world.provider.hasNoSky || world.lastLightningBolt > 0) {
			return 1.0F;
		}

		return 1.0F + (LightTuning.NIGHT_FOG + (1.0F - LightTuning.NIGHT_FOG) * nightLight(world, partialTicks) - 1.0F) * night(world, partialTicks);
	}

	/** Whether the fog over land has the colour it has under the open sky, wherever the player stands: the sky seen from a cave is that of outside. */
	static boolean ownsFog(World world, boolean inWater) {
		return isOn(world) && !inWater && !world.provider.hasNoSky;
	}

	/** How much of that fog there is over what gets no light of the sky, so that the far end of a cave doesn't glow. */
	static float caveFog(World world, boolean inWater, float partialTicks) {
		return !ownsFog(world, inWater) || world.lastLightningBolt > 0 ? 1.0F : LightTuning.CAVE_FOG + (1.0F - LightTuning.CAVE_FOG) * (openBefore + (open - openBefore) * partialTicks);
	}
}
