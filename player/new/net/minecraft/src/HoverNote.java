package net.minecraft.src;

import java.util.List;
import org.lwjgl.opengl.GL11;

/** Obsidian Edition: a note about the button the mouse rests on, for any screen. */
final class HoverNote {
	/** How long the mouse rests on a button before its description appears, in milliseconds. */
	private static final long DELAY = 400L;
	/** The button the mouse rests on, since when, and where the mouse was. */
	private int hoveredId = -1;
	private long hoveredSince;
	private int lastMouseX = -1;
	private int lastMouseY = -1;
	private boolean mouseMoved;

	/** The buttons are new: nothing is told until the mouse moves again. */
	void reset() {
		this.mouseMoved = false;
	}

	/** The button to tell about now, or null. Asked once for each frame, after the buttons are drawn. */
	GuiButton find(List buttons, int mouseX, int mouseY) {
		if(mouseX != this.lastMouseX || mouseY != this.lastMouseY) {
			this.mouseMoved = this.lastMouseX >= 0;
			this.lastMouseX = mouseX;
			this.lastMouseY = mouseY;
		}

		GuiButton hovered = null;
		for(Object object : buttons) {
			GuiButton button = (GuiButton)object;
			if(button.drawButton && button.func_82252_a()) {
				hovered = button;
			}
		}

		long now = Minecraft.getSystemTime();
		if(hovered == null || !this.mouseMoved || hovered.id != this.hoveredId) {
			this.hoveredId = hovered == null || !this.mouseMoved ? -1 : hovered.id;
			this.hoveredSince = now;
			return null;
		}

		return now - this.hoveredSince >= DELAY ? hovered : null;
	}

	/** Below the button, or above it if there is no room, so that the button can still be seen. Looks like the vanilla tooltips. */
	static void draw(GuiScreen screen, FontRenderer font, List<String> lines, GuiButton button) {
		int width = 0;
		for(String line : lines) {
			width = Math.max(width, font.getStringWidth(line));
		}

		int height = lines.size() * 10 - 2;
		int x = Math.max(5, Math.min(button.xPosition + 4, screen.width - width - 5));
		int below = button.yPosition + 26;
		int above = button.yPosition - 6 - height;
		int y = below + height + 5 <= screen.height || above < 5 ? below : above;
		y = Math.max(5, Math.min(y, screen.height - height - 5));
		// in front of the items' pictures (GuiSwingSpeeds)
		GL11.glPushMatrix();
		GL11.glTranslatef(0.0F, 0.0F, 300.0F);
		TooltipBox.draw(screen, x, y, width, height);

		for(String line : lines) {
			font.drawStringWithShadow(line, x, y, -1);
			y += 10;
		}

		GL11.glPopMatrix();
	}
}
