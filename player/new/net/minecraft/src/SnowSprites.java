package net.minecraft.src;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Obsidian Edition: the pictures of snow on things (RenderBlocks.renderSnowOn). They are made from the grass, fern and snow of
 * the resource pack in use whenever the block textures are put together, so they always fit its shapes, colours and size.
 */
final class SnowSprites {
	/** Snow that hangs over an edge. */
	static Icon edge;
	/** Snow on the tips of tall grass and ferns. */
	static Icon grass;
	static Icon fern;
	private static final String EDGE = "obsidian_snow_edge";
	private static final String GRASS = "obsidian_snow_tallgrass";
	private static final String FERN = "obsidian_snow_fern";
	/** How far the snow hangs down in each column, in sixteenths. */
	private static final int[] HANGS = new int[]{3, 4, 4, 3, 5, 4, 3, 4, 5, 6, 4, 3, 4, 5, 4, 3};

	private SnowSprites() {
	}

	static void register(IconRegister register) {
		edge = register.registerIcon(EDGE);
		grass = register.registerIcon(GRASS);
		fern = register.registerIcon(FERN);
	}

	/** Fills one of these pictures in. False if it is an ordinary one, which is loaded from its file. */
	static boolean make(TextureAtlasSprite sprite, ResourceManager resources) throws IOException {
		String name = sprite.getIconName();
		if(!EDGE.equals(name) && !GRASS.equals(name) && !FERN.equals(name)) {
			return false;
		}

		BufferedImage snow = read(resources, "snow");
		BufferedImage plant = EDGE.equals(name) ? snow : read(resources, GRASS.equals(name) ? "tallgrass" : "fern");
		int size = plant.getWidth();
		int step = Math.max(1, size / 16);
		int[] pixels = new int[size * size];
		for(int x = 0; x < size; ++x) {
			int hang = HANGS[x * 16 / size] * step;
			int depth = plant == snow ? 0 : 2 * step;
			for(int y = 0; y < size; ++y) {
				boolean last;
				if(plant == snow) {
					if(y >= hang) {
						break;
					}

					last = y >= hang - step;
				} else {
					// the first pixels below nothing are a tip that snow lies on
					depth = plant.getRGB(x, y) >>> 24 < 128 ? 0 : depth + 1;
					if(y == 0 && depth > 0) {
						depth = 1;
					}

					if(depth == 0 || depth > 2 * step) {
						continue;
					}

					last = depth > step;
				}

				int colour = snow.getRGB(x * snow.getWidth() / size, y * snow.getWidth() / size);
				pixels[y * size + x] = 0xFF000000 | (last ? shade(colour) : colour & 0xFFFFFF);
			}
		}

		List<int[]> frames = new ArrayList<int[]>();
		frames.add(pixels);
		sprite.setIconWidth(size);
		sprite.setIconHeight(size);
		sprite.setFramesTextureData(frames);
		return true;
	}

	private static int shade(int colour) {
		return (colour >> 16 & 255) * 200 / 255 << 16 | (colour >> 8 & 255) * 222 / 255 << 8 | (colour & 255) * 228 / 255;
	}

	private static BufferedImage read(ResourceManager resources, String name) throws IOException {
		InputStream in = resources.getResource(new ResourceLocation("textures/blocks/" + name + ".png")).getInputStream();
		try {
			return ImageIO.read(in);
		} finally {
			in.close();
		}
	}
}
