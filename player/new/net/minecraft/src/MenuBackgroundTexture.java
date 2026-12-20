package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;

/**
 * Obsidian Edition: the texture behind the menus, lists, loading screens and credits.
 * It takes the place of options_background.png, so every screen that used dirt now uses this.
 * If the chosen block cannot be loaded it goes back to obsidian, and it never stops the game.
 */
class MenuBackgroundTexture extends AbstractTexture {
	/** Menus draw this texture at a quarter of its brightness, so very dark blocks are raised to this first. */
	private static final float MIN_BRIGHTNESS = 72.0F;
	private static final float MAX_GAIN = 3.5F;
	private static final int PLAIN_COLOR = 0xFF3C3450;
	private final GameSettings settings;

	MenuBackgroundTexture(GameSettings settings) {
		this.settings = settings;
	}

	public void loadTexture(ResourceManager resources) {
		BufferedImage image = null;
		try {
			image = readBlock(resources, this.settings.menuBackground);
		} catch (Exception e) {
			Minecraft.getMinecraft().getLogAgent().logWarning("Menu background \"" + this.settings.menuBackground + "\" could not be loaded, using obsidian: " + e);
			this.settings.menuBackground = MenuBackground.DEFAULT;
		}

		if(image == null) {
			try {
				image = readBlock(resources, MenuBackground.DEFAULT);
			} catch (Exception e) {
				Minecraft.getMinecraft().getLogAgent().logWarning("Obsidian menu background could not be loaded, using a plain color: " + e);
				image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
				int[] plain = new int[256];
				Arrays.fill(plain, PLAIN_COLOR);
				image.setRGB(0, 0, 16, 16, plain, 0, 16);
			}
		}

		TextureUtil.uploadTextureImageAllocate(this.getGlTextureId(), image, false, false);
	}

	private static BufferedImage readBlock(ResourceManager resources, String texture) throws IOException {
		MenuBackground choice = MenuBackground.find(texture);
		if(choice == null) {
			throw new IOException("not a block in the list");
		}

		InputStream stream = resources.getResource(new ResourceLocation("textures/blocks/" + choice.texture + ".png")).getInputStream();
		try {
			BufferedImage image = ImageIO.read(stream);
			if(image == null) {
				throw new IOException("not a readable image");
			}

			return prepare(image, choice.tint);
		} finally {
			stream.close();
		}
	}

	/** Takes one square (the first frame, if a resource pack animates the block), tints it and brightens it if dark. */
	private static BufferedImage prepare(BufferedImage image, int tint) {
		int size = Math.min(image.getWidth(), image.getHeight());
		int[] pixels = image.getRGB(0, 0, size, size, (int[])null, 0, size);
		float total = 0.0F;
		for(int i = 0; i < pixels.length; ++i) {
			int red = (pixels[i] >> 16 & 255) * (tint >> 16 & 255) / 255;
			int green = (pixels[i] >> 8 & 255) * (tint >> 8 & 255) / 255;
			int blue = (pixels[i] & 255) * (tint & 255) / 255;
			pixels[i] = red << 16 | green << 8 | blue;
			total += 0.3F * (float)red + 0.59F * (float)green + 0.11F * (float)blue;
		}

		float brightness = Math.max(total / (float)pixels.length, 1.0F);
		float gain = Math.max(1.0F, Math.min(MAX_GAIN, MIN_BRIGHTNESS / brightness));
		for(int i = 0; i < pixels.length; ++i) {
			int red = Math.min(255, (int)((float)(pixels[i] >> 16 & 255) * gain));
			int green = Math.min(255, (int)((float)(pixels[i] >> 8 & 255) * gain));
			int blue = Math.min(255, (int)((float)(pixels[i] & 255) * gain));
			pixels[i] = 0xFF000000 | red << 16 | green << 8 | blue;
		}

		BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		result.setRGB(0, 0, size, size, pixels, 0, size);
		return result;
	}
}
