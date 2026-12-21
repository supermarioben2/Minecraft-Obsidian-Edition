package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Minecraft 1.6.4 comes with the oak log's top saved under all four names, so spruce, birch and jungle logs showed
 * oak wood inside. While loading, the game's own copy is coloured like the tree's own planks and bark. The picture
 * of a resource pack is never touched. No Mojang picture is shipped or changed on disk.
 */
class LogTops {
	private static final String FOLDER = "textures/blocks/";

	/** The pixels to use for this texture: the ones given, unless it is a log top that is really oak's. */
	static int[] fix(String var0, int[] var1, int var2, int var3) {
		if(!var0.startsWith("log_") || !var0.endsWith("_top") || var0.equals("log_oak_top")) {
			return var1;
		}

		try {
			BufferedImage var4 = read("log_oak_top");
			if(var4.getWidth() != var2 || var4.getHeight() != var3 || !Arrays.equals(pixels(var4), var1)) {
				return var1;
			}

			String var5 = var0.substring(4, var0.length() - 4);
			float[] var6 = change("planks_oak", "planks_" + var5);
			float[] var7 = change("log_oak", "log_" + var5);
			int[] var8 = new int[var1.length];

			for(int var9 = 0; var9 < var1.length; ++var9) {
				int var10 = var9 % var2;
				int var11 = var9 / var2;
				boolean var12 = var10 == 0 || var11 == 0 || var10 == var2 - 1 || var11 == var3 - 1;
				float[] var13 = var12 ? var7 : var6;
				int var14 = var1[var9];
				var8[var9] = var14 & -16777216 | scale(var14 >> 16 & 255, var13[0]) << 16 | scale(var14 >> 8 & 255, var13[1]) << 8 | scale(var14 & 255, var13[2]);
			}

			return var8;
		} catch (IOException var15) {
			return var1;
		}
	}

	private static int scale(int var0, float var1) {
		return Math.min(255, Math.round((float)var0 * var1));
	}

	/** How much redder, greener and bluer the second texture is than the first, on average. */
	private static float[] change(String var0, String var1) throws IOException {
		float[] var2 = average(read(var0));
		float[] var3 = average(read(var1));

		for(int var4 = 0; var4 < 3; ++var4) {
			var3[var4] /= Math.max(1.0F, var2[var4]);
		}

		return var3;
	}

	private static float[] average(BufferedImage var0) {
		int[] var1 = pixels(var0);
		float[] var2 = new float[3];

		for(int var3 = 0; var3 < var1.length; ++var3) {
			for(int var4 = 0; var4 < 3; ++var4) {
				var2[var4] += (float)(var1[var3] >> 16 - var4 * 8 & 255) / (float)var1.length;
			}
		}

		return var2;
	}

	private static int[] pixels(BufferedImage var0) {
		return var0.getRGB(0, 0, var0.getWidth(), var0.getHeight(), (int[])null, 0, var0.getWidth());
	}

	/** One of the game's own block textures, whatever resource pack is in use. */
	private static BufferedImage read(String var0) throws IOException {
		InputStream var1 = Minecraft.getMinecraft().getDefaultResourcePack().getInputStream(new ResourceLocation(FOLDER + var0 + ".png"));

		try {
			BufferedImage var2 = ImageIO.read(var1);
			if(var2 == null) {
				throw new IOException("Not a picture: " + var0);
			}

			return var2;
		} finally {
			var1.close();
		}
	}
}
