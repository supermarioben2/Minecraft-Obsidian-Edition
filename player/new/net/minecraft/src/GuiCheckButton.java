package net.minecraft.src;

import org.lwjgl.opengl.GL11;

/** Obsidian Edition: a small square button that is ticked or not, with the green tick of the beacon. */
class GuiCheckButton extends GuiButton {
	boolean ticked;

	GuiCheckButton(int id, int x, int y) {
		super(id, x, y, 20, 20, "");
	}

	public void drawButton(Minecraft mc, int mouseX, int mouseY) {
		super.drawButton(mc, mouseX, mouseY);
		if(this.drawButton && this.ticked) {
			mc.getTextureManager().bindTexture(GuiBeacon.getBeaconGuiTextures());
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			this.drawTexturedModalRect(this.xPosition + 1, this.yPosition + 1, 90, 220, 18, 18);
		}

	}
}
