package net.minecraft.src;

/** Obsidian Edition: the box behind a tooltip, as in 1.6.4 or, after OSECA (docs/licences/OSECA.md), as before Beta 1.8. */
final class TooltipBox {
	private TooltipBox() {
	}

	static boolean isOld() {
		return Minecraft.getMinecraft().gameSettings.oldTooltips;
	}

	/** Around a text of this place and size. */
	static void draw(Gui gui, int x, int y, int width, int height) {
		int right = x + width;
		int bottom = y + height;
		if(isOld()) {
			gui.drawGradientRect(x - 3, y - 3, right + 3, bottom + 3, 0xC0000000, 0xC0000000);
		} else {
			int fill = 0xF0100010;
			gui.drawGradientRect(x - 3, y - 4, right + 3, y - 3, fill, fill);
			gui.drawGradientRect(x - 3, bottom + 3, right + 3, bottom + 4, fill, fill);
			gui.drawGradientRect(x - 3, y - 3, right + 3, bottom + 3, fill, fill);
			gui.drawGradientRect(x - 4, y - 3, x - 3, bottom + 3, fill, fill);
			gui.drawGradientRect(right + 3, y - 3, right + 4, bottom + 3, fill, fill);
			int top = 0x505000FF;
			int low = 0x5028007F;
			gui.drawGradientRect(x - 3, y - 2, x - 2, bottom + 2, top, low);
			gui.drawGradientRect(right + 2, y - 2, right + 3, bottom + 2, top, low);
			gui.drawGradientRect(x - 3, y - 3, right + 3, y - 2, top, top);
			gui.drawGradientRect(x - 3, bottom + 2, right + 3, bottom + 3, low, low);
		}

	}
}
