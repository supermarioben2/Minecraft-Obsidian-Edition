package net.minecraft.src;

import java.nio.ByteBuffer;
import java.util.Random;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;

/**
 * Obsidian Edition: the night sky: a moon that goes round the Earth in eight days, coloured stars and the Milky Way.
 *
 * Based on Stellar View by Povstalec (https://github.com/Povstalec/StellarView), MIT licence, see
 * docs/licences/NIGHT.md: its moon orbit, spiral galaxy, kinds of stars, dust clouds and light pollution. The stars are
 * kept in display lists and the pictures are made here, so nothing is worked out again while playing. The moon itself is
 * the game's own picture. Only what is seen changes: moon phases, mobs and the server are as they were.
 */
final class NightSky {
	/** Ticks from one full moon to the next: the same eight days as the phases. */
	private static final long MONTH = 192000L;
	private static final long YEAR = 2304000L;
	/** Light years. */
	private static final double DIAMETER = 90000.0D;
	private static final double TO_CENTRE = 26996.0D;
	private static final double[][] ARMS = new double[][]{{0.0D, 1.6298770314100501D}, {90.0D, 1.6941251689586823D}, {180.0D, 1.9660513834462778D}, {270.0D, 1.8086568638593041D}};
	/** Red, green, blue, smallest and largest size, dimmest and brightest, how common. */
	private static final float[][] STARS = new float[][]{{207, 207, 255, 0.25F, 0.35F, 255, 255, 1}, {223, 223, 255, 0.2F, 0.3F, 225, 255, 1}, {239, 239, 255, 0.15F, 0.25F, 210, 240, 1}, {255, 255, 255, 0.15F, 0.25F, 190, 230, 3}, {255, 255, 223, 0.1F, 0.25F, 180, 210, 7}, {255, 239, 223, 0.1F, 0.25F, 120, 200, 12}, {255, 223, 223, 0.1F, 0.15F, 100, 150, 74}};
	private static final float[] HAZE = new float[]{1.0F, 1.0F, 0.5F, 0.0F};
	private static final double[] HAZE_HEIGHT = new double[]{-30.0D, 0.0D, 10.0D, 28.0D};
	private static int starList;
	private static int dustList;
	private static int starPicture;
	private static int glowPicture;
	private static float starsNow = 1.0F, starsBefore = 1.0F;
	private static float dustNow = 1.0F, dustBefore = 1.0F;
	private static final float[] colour = new float[3];

	private NightSky() {
	}

	static boolean isOn() {
		return Minecraft.getMinecraft().gameSettings.nightSky;
	}

	/** How far the moon has fallen behind the place opposite the sun, in turns: 0 when full, a half when new. */
	static float moonLag(World world, float partialTicks) {
		if(!isOn()) {
			return 0.0F;
		}

		long time = world.getWorldTime() % MONTH;
		return ((float)(time < 0L ? time + MONTH : time) + partialTicks - 12000.0F) / (float)MONTH;
	}

	/** 1 straight up, 0 on the horizon, -1 straight down. */
	static float moonHeight(World world, float partialTicks) {
		return -MathHelper.cos((world.getCelestialAngle(partialTicks) - moonLag(world, partialTicks)) * (float)Math.PI * 2.0F);
	}

	/** How much light the moon gives here and now, 0 to 1, from its phase, its height and the weather. */
	static float moonlight(World world, float partialTicks) {
		float lit;
		if(isOn()) {
			float lag = moonLag(world, partialTicks);
			lit = 1.0F - 2.0F * Math.abs(lag > 0.5F ? lag - 1.0F : lag);
		} else {
			lit = world.getCurrentMoonPhaseFactor();
		}

		return lit * lit * smooth(-0.05F, 0.35F, moonHeight(world, partialTicks)) * (1.0F - 0.8F * world.getRainStrength(partialTicks));
	}

	/** Amber as it rises and sets, silver blue when it is high. */
	static float[] moonColour(float height) {
		float high = smooth(0.0F, 0.45F, height);
		colour[0] = 1.0F + (0.74F - 1.0F) * high;
		colour[1] = 0.8F + (0.86F - 0.8F) * high;
		colour[2] = 0.56F + (1.0F - 0.56F) * high;
		return colour;
	}

	static float smooth(float from, float to, float value) {
		value = Math.max(0.0F, Math.min(1.0F, (value - from) / (to - from)));
		return value * value * (3.0F - 2.0F * value);
	}

	/** Light pollution: lamps nearby dim the stars a little, slowly enough not to be noticed. */
	static void tick(World world, Entity viewer) {
		starsBefore = starsNow;
		dustBefore = dustNow;
		int lamps = world.getSavedLightValue(EnumSkyBlock.Block, MathHelper.floor_double(viewer.posX), MathHelper.floor_double(viewer.posY), MathHelper.floor_double(viewer.posZ));
		starsNow += limit(2.0F - LightTuning.LAMPS_DIM_STARS * (float)lamps / 15.0F - starsNow, 0.005F);
		dustNow += limit(2.0F - LightTuning.LAMPS_DIM_MILKY_WAY * (float)lamps / 15.0F - dustNow, 0.005F);
	}

	private static float limit(float change, float most) {
		return Math.max(-most, Math.min(most, change));
	}

	/** Called while the sky turns with the sun, before the moon, with additive blending, between SkyShape.begin() and end(). */
	static void drawStars(World world, float partialTicks, float clear) {
		float brightness = world.getStarBrightness(partialTicks) * clear;
		if(brightness <= 0.0F) {
			return;
		}

		if(starList == 0) {
			make();
		}

		long time = world.getWorldTime() % YEAR;
		GL11.glPushMatrix();
		GL11.glRotatef(-360.0F * ((float)time + partialTicks) / (float)YEAR, 1.0F, 0.0F, 0.0F);
		GL11.glRotatef(-60.0F, 0.0F, 0.0F, 1.0F);
		// the lists hold the colours, so how bright they are now is set through the blending (32771: GL_CONSTANT_ALPHA)
		GL11.glBlendFunc(32771, GL11.GL_ONE);
		SkyShape.setStretch(LightTuning.SKY_STRETCH_FREE, LightTuning.SKY_STRETCH_MOST);
		float dust = brightness * (dustBefore + (dustNow - dustBefore) * partialTicks);
		if(dust > 0.0F) {
			GL14.glBlendColor(0.0F, 0.0F, 0.0F, Math.min(1.0F, dust));
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, glowPicture);
			SkyShape.setBand(true);
			GL11.glCallList(dustList);
			SkyShape.setBand(false);
		}

		GL14.glBlendColor(0.0F, 0.0F, 0.0F, Math.min(1.0F, brightness * (starsBefore + (starsNow - starsBefore) * partialTicks)));
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, starPicture);
		GL11.glCallList(starList);
		SkyShape.setStretch(LightTuning.MOON_STRETCH_FREE, LightTuning.MOON_STRETCH_MOST);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
		GL11.glPopMatrix();
	}

	/** Turns the sky to where the moon is, hides the stars behind it, and gives it its glow and colour. */
	static void beforeMoon(World world, float partialTicks, float clear, float skyRed, float skyGreen, float skyBlue) {
		GL11.glRotatef(-360.0F * moonLag(world, partialTicks), 1.0F, 0.0F, 0.0F);
		float dark = world.getStarBrightness(partialTicks) * 2.0F;
		if(dark > 0.0F) {
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
			GL11.glColor4f(skyRed, skyGreen, skyBlue, Math.min(1.0F, dark));
			SkyShape.setPlain(true);
			SkyShape.quad(4.9D, -100.0D, 0.0D, 0.0D, 1.0D, 1.0D);
			SkyShape.setPlain(false);
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
		}

		float[] tint = moonColour(moonHeight(world, partialTicks));
		float glow = moonlight(world, partialTicks) * dark * LightTuning.MOON_GLOW;
		if(glow > 0.0F) {
			GL11.glBindTexture(GL11.GL_TEXTURE_2D, glowPicture);
			GL11.glColor4f(tint[0], tint[1], tint[2], Math.min(1.0F, glow) * clear);
			SkyShape.quad(26.0D, -100.0D, 0.0D, 0.0D, 1.0D, 1.0D);
		}

		GL11.glColor4f(0.35F + 0.65F * tint[0], 0.35F + 0.65F * tint[1], 0.35F + 0.65F * tint[2], clear);
	}

	/** Lets stars and moon fade into the distance at the horizon instead of ending at a line. */
	static void drawHaze(World world, float partialTicks) {
		// complete as soon as the first stars show, as the haze has the colour of the sky behind it
		float dark = Math.min(1.0F, world.getStarBrightness(partialTicks) * 16.0F);
		if(dark <= 0.0F) {
			return;
		}

		EntityRenderer renderer = Minecraft.getMinecraft().entityRenderer;
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
		GL11.glShadeModel(GL11.GL_SMOOTH);
		GL11.glDisable(GL11.GL_CULL_FACE);

		for(int band = 0; band < 3; ++band) {
			GL11.glBegin(GL11.GL_QUAD_STRIP);

			for(int side = 0; side <= 16; ++side) {
				double turn = (double)side * Math.PI / 8.0D;
				renderer.hazeColour(dark * HAZE[band]);
				GL11.glVertex3d(Math.sin(turn) * 90.0D, HAZE_HEIGHT[band], Math.cos(turn) * 90.0D);
				renderer.hazeColour(dark * HAZE[band + 1]);
				GL11.glVertex3d(Math.sin(turn) * 90.0D, HAZE_HEIGHT[band + 1], Math.cos(turn) * 90.0D);
			}

			GL11.glEnd();
		}

		GL11.glEnable(GL11.GL_CULL_FACE);
		GL11.glShadeModel(GL11.GL_FLAT);
		GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
	}

	private static void make() {
		starPicture = picture(true);
		glowPicture = picture(false);
		starList = GLAllocation.generateDisplayLists(2);
		dustList = starList + 1;
		Random random = new Random(10842L);
		GL11.glNewList(starList, GL11.GL_COMPILE);
		GL11.glBegin(GL11.GL_QUADS);

		for(int index = 0; index < 2000; ++index) {
			double[] at = ball(random, random.nextDouble() * DIAMETER);
			star(random, at[0], at[1] * 0.25D, at[2]);
		}

		for(int arm = 0; arm < ARMS.length; ++arm) {
			for(int index = 1; index < 1500; ++index) {
				double progress = (double)index / 1500.0D;
				double[] at = arm(arm, progress);
				double[] off = ball(random, random.nextDouble() * 2.0D);
				double spread = 2.0D / (progress * 1.5D);
				star(random, (at[0] + off[0] * spread) * DIAMETER / 30.0D, off[1] * spread * DIAMETER / 30.0D, (at[1] + off[2] * spread) * DIAMETER / 30.0D);
			}
		}

		GL11.glEnd();
		GL11.glEndList();
		random = new Random(10842L);
		GL11.glNewList(dustList, GL11.GL_COMPILE);
		GL11.glBegin(GL11.GL_QUADS);

		for(int index = 0; index < 5; ++index) {
			double[] at = ball(random, random.nextDouble() * DIAMETER * 0.25D);
			dust(random, at[0], at[1], at[2], 1.0D, 1.0F, 1.0F, 0.0F);
		}

		for(int arm = 0; arm < ARMS.length; ++arm) {
			for(int index = 0; index < 25; ++index) {
				double progress = (double)index / 25.0D;
				double[] at = arm(arm, progress);
				boolean grey = random.nextInt(5) == 0;
				dust(random, at[0] * DIAMETER / 30.0D, 0.0D, at[1] * DIAMETER / 30.0D, 1.0D / (progress + 1.0D) + 0.2D, grey ? 0.42F : 0.55F, grey ? 0.42F : 0.63F, grey ? 0.42F : 1.0F);
			}
		}

		GL11.glEnd();
		GL11.glEndList();
	}

	private static double[] ball(Random random, double distance) {
		double around = random.nextDouble() * Math.PI * 2.0D;
		double down = Math.acos(2.0D * random.nextDouble() - 1.0D);
		return new double[]{distance * Math.sin(down) * Math.sin(around), distance * Math.cos(down), distance * Math.sin(down) * Math.cos(around)};
	}

	private static double[] arm(int arm, double progress) {
		double along = ARMS[arm][1] * Math.PI * progress;
		double turn = along - Math.toRadians(ARMS[arm][0]);
		return new double[]{5.0D * along * Math.cos(turn), 5.0D * along * Math.sin(turn)};
	}

	private static void star(Random random, double x, double y, double z) {
		int pick = random.nextInt(99);
		int kind = 0;

		while(pick >= (int)STARS[kind][7]) {
			pick -= (int)STARS[kind++][7];
		}

		float[] type = STARS[kind];
		x += TO_CENTRE;
		double distance = Math.sqrt(x * x + y * y + z * z);
		double size = type[3] + random.nextFloat() * (type[4] - type[3]);
		double bright = (type[5] + random.nextFloat() * (type[6] - type[5])) / 255.0D;
		bright = Math.max(bright * 0.1D, bright - distance / 100000.0D);
		// four times as large, as the star is the middle quarter of its picture
		corners(x / distance, y / distance, z / distance, Math.max(0.08D, size * 4.0D * (1.0D - distance / 1000000.0D)), 1, random.nextDouble() * Math.PI * 2.0D, type[0] / 255.0D * bright, type[1] / 255.0D * bright, type[2] / 255.0D * bright);
	}

	private static void dust(Random random, double x, double y, double z, double scale, float red, float green, float blue) {
		x += TO_CENTRE;
		double distance = Math.sqrt(x * x + y * y + z * z);
		double size = Math.min(50.0D, 100000.0D * (2.0D + random.nextDouble() * 4.0D) * scale * 4.0D / distance);
		double bright = 0.025D;
		corners(x / distance, y / distance, z / distance, size, 4, random.nextDouble() * Math.PI * 2.0D, red * bright, green * bright, blue * bright);
	}

	/** A square facing the middle of the sky, in this many rows of this many parts. */
	private static void corners(double x, double y, double z, double size, int parts, double turn, double red, double green, double blue) {
		double flat = Math.sqrt(x * x + z * z);
		double sideX = flat < 1.0E-6D ? 1.0D : z / flat;
		double sideZ = flat < 1.0E-6D ? 0.0D : -x / flat;
		double upX = y * sideZ;
		double upY = z * sideX - x * sideZ;
		double upZ = -y * sideX;
		double sin = Math.sin(turn) * size;
		double cos = Math.cos(turn) * size;
		GL11.glColor3d(red, green, blue);

		for(int corner = 0; corner < 4 * parts * parts; ++corner) {
			double a = (double)(2 * (corner / 4 % parts) + (corner & 2)) / (double)parts - 1.0D;
			double b = (double)(2 * (corner / 4 / parts) + (corner + 1 & 2)) / (double)parts - 1.0D;
			double side = a * cos - b * sin;
			double up = b * cos + a * sin;
			GL11.glTexCoord2d((a + 1.0D) / 2.0D, (b + 1.0D) / 2.0D);
			SkyShape.vertex(x * 100.0D, y * 100.0D, z * 100.0D, sideX * side + upX * up, upY * up, sideZ * side + upZ * up);
		}
	}

	/** A star with a faint glow around it, or a soft round glow. */
	private static int picture(boolean star) {
		int size = star ? 16 : 32;
		ByteBuffer pixels = BufferUtils.createByteBuffer(size * size * 4);

		for(int index = 0; index < size * size; ++index) {
			double x = (double)(index % size) + 0.5D - (double)size / 2.0D;
			double y = (double)(index / size) + 0.5D - (double)size / 2.0D;
			double out = Math.max(0.0D, 1.0D - Math.sqrt(x * x + y * y) / (double)(size / 2));
			double light = star ? (Math.abs(x) < 2.0D && Math.abs(y) < 2.0D ? 1.0D : 0.2D * out * out) : out * out * (3.0D - 2.0D * out);
			byte level = (byte)(int)(light * 255.0D);
			pixels.put(level).put(level).put(level).put((byte)-1);
		}

		pixels.flip();
		int texture = GL11.glGenTextures();
		GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, star ? GL11.GL_NEAREST : GL11.GL_LINEAR);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
		GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);
		GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, size, size, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
		return texture;
	}
}
