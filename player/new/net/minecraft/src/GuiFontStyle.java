package net.minecraft.src;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/** Obsidian Edition: how text is smoothed and custom fonts are drawn, with a live preview. */
public class GuiFontStyle extends GuiScreen {
	private static final String[] SMOOTHING = new String[]{"Off", "Custom Fonts", "All Text"};
	private final GuiScreen parentScreen;
	private FontSettings settings;

	public GuiFontStyle(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	public void initGui() {
		this.settings = this.mc.gameSettings.font;
		this.i.clear();
		for(int index = 0; index < this.settings.options.length; ++index) {
			int x = this.width / 2 - 155 + index % 2 * 160;
			int y = 58 + 22 * (index >> 1);
			FontSettings.Option option = this.settings.options[index];
			this.i.add(this.isChoice(option) ? new GuiButton(index, x, y, 150, 20, "") : new Slider(index, x, y, option));
		}

		this.i.add(new GuiButton(101, this.width / 2 - 155, this.height - 28, 150, 20, "Reset to Default"));
		this.i.add(new GuiButton(100, this.width / 2 + 5, this.height - 28, 150, 20, I18n.getString("gui.done")));
		this.updateButtons();
	}

	private boolean isChoice(FontSettings.Option option) {
		return option == this.settings.smoothing || option == this.settings.samples;
	}

	/** Greys out what has no effect at the moment. */
	private void updateButtons() {
		boolean custom = this.settings.getFont() != null;
		for(int index = 0; index < this.settings.options.length; ++index) {
			GuiButton button = (GuiButton)this.i.get(index);
			FontSettings.Option option = this.settings.options[index];
			button.f = option.name + ": " + this.describe(option);
			button.enabled = option == this.settings.smoothing || (option == this.settings.samples || option == this.settings.strength ? this.settings.smooths(custom) : custom);
		}

	}

	private String describe(FontSettings.Option option) {
		if(option == this.settings.smoothing) {
			return SMOOTHING[option.asInt()];
		} else if(option == this.settings.samples) {
			return option.asInt() == 1 ? "4x" : "16x";
		} else if(option == this.settings.size || option == this.settings.width || option == this.settings.wordSpacing) {
			return Math.round(option.get() * 100.0F) + "%";
		} else if(option.step < 1.0F) {
			return String.valueOf((float)Math.round(option.get() * 10.0F) / 10.0F);
		} else {
			return String.valueOf(option.asInt());
		}
	}

	private void change(FontSettings.Option option, float value) {
		float old = option.get();
		option.set(value);
		if(option.get() != old) {
			if(option == this.settings.quality) {
				this.settings.rebuild();
			}

			this.updateButtons();
		}

	}

	public void onGuiClosed() {
		this.mc.gameSettings.saveOptions();
	}

	protected void keyTyped(char character, int key) {
		if(key == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parentScreen);
		}

	}

	protected void actionPerformed(GuiButton button) {
		if(button.id == 100) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if(button.id == 101) {
			this.settings.resetStyle();
			this.initGui();
		} else if(this.isChoice(this.settings.options[button.id])) {
			FontSettings.Option option = this.settings.options[button.id];
			this.change(option, option.get() >= option.max ? option.min : option.get() + option.step);
		}

	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.fontRenderer.setPlain(true);

		try {
			this.drawBackground(0);
			this.drawCenteredString(this.fontRenderer, "Text Style", this.width / 2, 8, 16777215);
			super.drawScreen(mouseX, mouseY, partialTicks);
		} finally {
			this.fontRenderer.setPlain(false);
		}

		GuiFontSettings.drawPreview(this, this.fontRenderer, 27);
	}

	/** Looks and works like GuiSlider, for a FontSettings.Option. */
	private class Slider extends GuiButton {
		private final FontSettings.Option option;
		private boolean dragging;

		Slider(int id, int x, int y, FontSettings.Option option) {
			super(id, x, y, 150, 20, "");
			this.option = option;
		}

		protected int getHoverState(boolean hovering) {
			return 0;
		}

		private void moveTo(int x) {
			float position = (float)(x - (this.xPosition + 4)) / (float)(this.width - 8);
			GuiFontStyle.this.change(this.option, this.option.min + Math.max(0.0F, Math.min(1.0F, position)) * (this.option.max - this.option.min));
		}

		protected void mouseDragged(Minecraft minecraft, int x, int y) {
			if(this.dragging) {
				this.moveTo(x);
			}

			if(this.enabled) {
				float position = (this.option.get() - this.option.min) / (this.option.max - this.option.min);
				int knob = this.xPosition + (int)(position * (float)(this.width - 8));
				GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				minecraft.getTextureManager().bindTexture(buttonTextures);
				this.drawTexturedModalRect(knob, this.yPosition, 0, 66, 4, 20);
				this.drawTexturedModalRect(knob + 4, this.yPosition, 196, 66, 4, 20);
			}

		}

		public boolean mousePressed(Minecraft minecraft, int x, int y) {
			if(super.mousePressed(minecraft, x, y)) {
				this.dragging = true;
				this.moveTo(x);
				return true;
			} else {
				return false;
			}
		}

		public void mouseReleased(int x, int y) {
			this.dragging = false;
		}
	}
}
