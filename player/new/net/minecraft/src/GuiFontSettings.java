package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;

/**
 * Obsidian Edition: the screen for choosing the text font, laid out like the Menu Background screen. Everything but the
 * preview stays in the Minecraft font, so that it can be read whatever font is chosen. After Angelica's FontConfigScreen (LGPL-3.0).
 */
public class GuiFontSettings extends GuiScreen {
	static final String DEFAULT = "Minecraft (Default)";
	private final GuiScreen parentScreen;
	private final List shown = new ArrayList();
	private List fonts;
	private GuiTextField searchField;
	private Slot list;

	public GuiFontSettings(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		String search = this.searchField == null ? "" : this.searchField.getText();
		this.searchField = new GuiTextField(this.fontRenderer, this.width / 2 - 100, 22, 200, 18);
		this.searchField.setMaxStringLength(40);
		this.searchField.setText(search);
		this.searchField.setFocused(true);
		this.searchField.setCanLoseFocus(false);
		this.i.clear();
		this.i.add(new GuiButton(1, this.width / 2 - 155, this.height - 28, 150, 20, "Text Style..."));
		this.i.add(new GuiButton(0, this.width / 2 + 5, this.height - 28, 150, 20, I18n.getString("gui.done")));
		this.list = new Slot(this.width, this.height, 48, this.height - 72);
		this.updateSearch();
		this.scrollToChosen();
	}

	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		this.mc.gameSettings.saveOptions();
	}

	public void updateScreen() {
		this.searchField.updateCursorCounter();
		if(this.fonts == null) {
			this.updateSearch();
			if(this.fonts != null) {
				this.scrollToChosen();
			}
		}

	}

	protected void keyTyped(char character, int key) {
		if(key == Keyboard.KEY_ESCAPE) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if(this.searchField.textboxKeyTyped(character, key)) {
			this.updateSearch();
			this.list.scrollTo(0);
		}

	}

	protected void mouseClicked(int x, int y, int button) {
		this.fontRenderer.setPlain(true);

		try {
			super.mouseClicked(x, y, button);
			// A focused text box moves its cursor on any click, so only pass on clicks inside it.
			if(x >= this.width / 2 - 100 && x < this.width / 2 + 100 && y >= 22 && y < 40) {
				this.searchField.mouseClicked(x, y, button);
			}
		} finally {
			this.fontRenderer.setPlain(false);
		}

	}

	protected void actionPerformed(GuiButton button) {
		if(button.id == 0) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if(button.id == 1) {
			this.mc.displayGuiScreen(new GuiFontStyle(this));
		}

	}

	private String getChosen() {
		String name = this.mc.gameSettings.font.getFontName();
		return name.length() == 0 ? DEFAULT : name;
	}

	private void scrollToChosen() {
		this.list.scrollTo(this.shown.indexOf(this.getChosen()));
	}

	/** Shows the fonts whose name contains every word typed, in any order. The Minecraft font is always first. */
	private void updateSearch() {
		this.fonts = FontSettings.getFonts();
		String[] words = this.searchField.getText().trim().toLowerCase().split("\\s+");
		this.shown.clear();
		this.shown.add(DEFAULT);
		for(int i = 0; this.fonts != null && i < this.fonts.size(); ++i) {
			String name = ((String)this.fonts.get(i)).toLowerCase();
			boolean matches = true;
			for(int j = 0; j < words.length; ++j) {
				matches &= name.contains(words[j]);
			}

			if(matches) {
				this.shown.add(this.fonts.get(i));
			}
		}

	}

	/** Two lines that show the chosen font in all its styles. */
	static void drawPreview(GuiScreen screen, FontRenderer font, int y) {
		screen.drawCenteredString(font, "The quick brown fox jumps over the lazy dog. 0123456789", screen.width / 2, y, 16777215);
		screen.drawCenteredString(font, "\u00a7lBold\u00a7r \u00a7oItalic\u00a7r \u00a7nUnderlined\u00a7r \u00a7eYellow \u00a7aGreen \u00a7bAqua \u00a7cRed", screen.width / 2, y + 13, 16777215);
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.fontRenderer.setPlain(true);

		try {
			this.drawBackground(0);
			this.list.drawScreen(mouseX, mouseY, partialTicks);
			this.drawCenteredString(this.fontRenderer, "Font", this.width / 2, 8, 16777215);
			if(this.fonts == null) {
				this.drawCenteredString(this.fontRenderer, "Looking for fonts...", this.width / 2, this.height / 2 - 4, 10526880);
			} else if(this.shown.size() == 1) {
				this.drawCenteredString(this.fontRenderer, this.fonts.isEmpty() ? "No fonts found on this computer" : "No fonts match your search", this.width / 2, this.height / 2 - 4, 10526880);
			}

			this.searchField.drawTextBox();
			if(this.searchField.getText().length() == 0) {
				this.drawString(this.fontRenderer, "Search fonts...", this.width / 2 - 90, 27, 7368816);
			}

			super.drawScreen(mouseX, mouseY, partialTicks);
		} finally {
			this.fontRenderer.setPlain(false);
		}

		drawPreview(this, this.fontRenderer, this.height - 61);
	}

	private class Slot extends GuiSlot {
		Slot(int width, int height, int top, int bottom) {
			super(GuiFontSettings.this.mc, width, height, top, bottom, 18);
		}

		void scrollTo(int index) {
			this.func_77208_b(-1000000);
			this.func_77208_b(Math.max(0, index - 1) * this.slotHeight);
			this.jump();
		}

		/** Keeps short search results at the top instead of centering them. */
		public int func_77209_d() {
			return Math.max(0, super.func_77209_d());
		}

		protected int getSize() {
			return GuiFontSettings.this.shown.size();
		}

		protected void elementClicked(int index, boolean doubleClicked) {
			String name = (String)GuiFontSettings.this.shown.get(index);
			if(!this.isSelected(index)) {
				GuiFontSettings.this.mc.gameSettings.font.select(index == 0 ? null : name);
			}

		}

		protected boolean isSelected(int index) {
			return GuiFontSettings.this.shown.get(index).equals(GuiFontSettings.this.getChosen());
		}

		protected void drawBackground() {
		}

		protected void drawSlot(int index, int x, int y, int height, Tessellator tessellator) {
			FontRenderer font = GuiFontSettings.this.fontRenderer;
			GuiFontSettings.this.drawCenteredString(font, font.trimStringToWidth((String)GuiFontSettings.this.shown.get(index), 208), GuiFontSettings.this.width / 2, y + 3, 16777215);
		}
	}
}
