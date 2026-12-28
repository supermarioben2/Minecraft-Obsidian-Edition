package net.minecraft.src;

/**
 * Obsidian Edition: every number that shapes how light and darkness look, in one place. The compiler puts them straight
 * into Darkness, EyeEffects, NightSky, DynamicLights and ColouredLight and their shaders, so having them here costs nothing.
 */
final class LightTuning {
	// ---- how light the night and lamps are (Darkness)
	/** How light the land is under the stars alone, times the Starlight setting. */
	static final float STARLIGHT = 0.6F;
	/** How much moonlight colours the night, 0 to 1. */
	static final float MOON_TINT = 0.8F;
	/** How bright lamps are next to 1.6.4. */
	static final float LAMP_BRIGHTNESS = 1.5F;
	/** How much the weak far end of lamplight is lifted, so that it fades out instead of ending. */
	static final float LAMP_FADE = 0.8F;
	/** How light the Cave Light setting can make caves. */
	static final float CAVE_LIGHT = 0.15F;
	/** How much brighter all light looks to eyes used to the dark. */
	static final float EYE_GAIN = 0.45F;
	/** The glow of the End. */
	static final float END_GLOW_RED = 0.2F;
	static final float END_GLOW_GREEN = 0.17F;
	static final float END_GLOW_BLUE = 0.24F;

	// ---- what eyes make out in the dark (EyeEffects)
	/** How light it is, in steps of twice as light, when eyes start to get used to the dark, and when they fully are. */
	static final float DARK_START = -2.74F;
	static final float DARK_FULL = -5.0F;
	/** Lamps, lava and fire don't make eyes forget the dark around them: away from daylight they get used to no more light than this. */
	static final float LAMP_LIGHT = -3.6F;
	/** How much of the light map dark sight gives, at most, how far it reaches in blocks, and how much less it is under the open sky. */
	static final float DARK_SIGHT = 0.13F;
	static final float DARK_SIGHT_REACH = 8.0F;
	static final float DARK_SIGHT_LOST_OUTSIDE = 0.7F;
	/** How much a full moon helps to make out the land. */
	static final float MOON_SIGHT = 0.9F;
	/** Seconds eyes take: to notice a change, to get used to the dark, and to get used to light. */
	static final float NOTICE_SECONDS = 1.2F;
	static final float TO_DARK_SECONDS = 8.0F;
	static final float TO_LIGHT_SECONDS = 3.0F;
	/** How strongly light dazzles eyes used to the dark, and how strong the halo around lamps is. */
	static final float GLARE = 0.4F;
	static final float HALO = 0.08F;

	// ---- how the dark looks (EyeEffects)
	/** From a cave, what lies in daylight outside is seen as from outside. How light it has to be to count, and from how many blocks away anything does. */
	static final float OUTSIDE_FROM = 0.05F;
	static final float OUTSIDE_FULL = 0.2F;
	static final float OUTSIDE_BLOCKS = 16.0F;
	static final float OUTSIDE_BLOCKS_FULL = 40.0F;
	/** What is less bright than this starts to look dark: at night and in caves, and in daylight. */
	static final float DARK_BELOW = 0.34F;
	static final float DARK_BELOW_BY_DAY = 0.12F;
	/** How much colour the dark loses, 0 to 1. */
	static final float COLOUR_LOSS = 0.85F;
	/** How light the dark stays for eyes that aren't used to it. */
	static final float UNUSED_EYES = 0.8F;
	/** How far the blur reaches, as a share of the view's height. */
	static final float BLUR = 0.005F;
	/** How strong the grain is, times the Dark Noise setting: all of it, its fine grain and its slow clouds. */
	static final float NOISE = 0.1F;
	static final float NOISE_GRAIN = 1.1F;
	static final float NOISE_CLOUDS = 0.3F;

	// ---- Eerie Mist (EyeEffects)
	/** How thick the mist can get, how many blocks it takes to do so, and how bright lamplight is in it. */
	static final float MIST = 0.95F;
	static final float MIST_BLOCKS = 22.0F;
	static final float MIST_GLOW = 1.7F;

	// ---- fog (Darkness, EyeEffects)
	/** How much of the fog's colour is left deep in a cave. */
	static final float CAVE_FOG = 0.03F;
	/** How light the fog is on a night without a moon. */
	static final float NIGHT_FOG = 0.3F;
	/** How soon void fog is complete (smaller is sooner), how near it ends at least in blocks, and how fast it follows the player, 0 to 1. */
	static final float VOID_FOG_ONSET = 0.35F;
	static final float VOID_FOG_NEAREST = 5.0F;
	static final float VOID_FOG_SPEED = 0.05F;
	/** How much of the noise, the mist and the halo void fog swallows. */
	static final float VOID_HIDES_NOISE = 0.7F;
	static final float VOID_HIDES_MIST = 0.75F;
	static final float VOID_HIDES_HALO = 0.6F;
	/** How far one sees under water at first, and how much further later. */
	static final float WATER_SIGHT = 10.0F;
	static final float WATER_SIGHT_GROWTH = 14.0F;
	/** How fast the view follows the player in and out of caves, and in and out of daylight, 0 to 1. */
	static final float CAVE_SPEED = 0.08F;
	static final float DAYLIGHT_SPEED = 0.04F;
	/** Light levels of the sky: up to the first the player stands in a cave, from the second in daylight. */
	static final float DAYLIGHT_FROM = 3.0F;
	static final float DAYLIGHT_FULL = 10.0F;

	// ---- the dark edges of the view (GuiIngame)
	/** How dark it has to be where the player stands before they show (0 to 1; 0.7 is light level 9), how strong they get, and how many seconds they take. */
	static final float EDGES_FROM = 0.7F;
	static final float EDGES = 0.55F;
	static final float EDGES_SECONDS = 1.0F;

	// ---- the night sky (NightSky)
	/** The glow around the moon, and how much lamps nearby dim the stars and the Milky Way. */
	static final float MOON_GLOW = 0.22F;
	static final float LAMPS_DIM_STARS = 0.5F;
	static final float LAMPS_DIM_MILKY_WAY = 0.6F;
	/** Away from the middle the screen stretches the sun and the moon up to the first as in the original, and never more than the second (SkyShape). */
	static final float MOON_STRETCH_FREE = 1.0F;
	static final float MOON_STRETCH_MOST = 1.0F;
	/** The same for the stars and the Milky Way. */
	static final float SKY_STRETCH_FREE = 1.2F;
	static final float SKY_STRETCH_MOST = 1.4F;

	// ---- lights that move, and glows that are only drawn (DynamicLights, ColouredLight)
	/** How far a held light reaches in blocks. Not more than 7.75, so it never reaches past the 8 sections nearest to it. */
	static final double HELD_REACH = 6.5D;
	/** How bright it is next to the same one placed in the world, which it is not to outshine. */
	static final double HELD_BRIGHTNESS = 0.85D;
	/** How much its colour counts where it meets the light of placed torches, lava and the like. */
	static final float HELD_COLOUR = 0.6F;
	/** Light levels: a Blaze, one about to shoot, and a monster spawner. */
	static final int BLAZE_GLOW = 7;
	static final int BLAZE_CHARGED = 10;
	static final int SPAWNER_GLOW = 6;

	private LightTuning() {
	}
}
