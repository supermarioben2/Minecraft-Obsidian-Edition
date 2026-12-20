package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/** Obsidian Edition: the screen for choosing the menu background block. The screen itself is a live preview. */
public class GuiMenuBackground extends GuiScreen {
	private static final int PREVIEW_WIDTH = 82;
	private static final int PREVIEW_SIZE = 64;
	private final GuiScreen parentScreen;
	private final List shown = new ArrayList();
	private List choices;
	private GuiTextField searchField;
	private GuiMenuBackgroundSlot list;
	private GuiButton resetButton;

	public GuiMenuBackground(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		String search = this.searchField == null ? "" : this.searchField.getText();
		this.choices = MenuBackground.getChoices();
		this.searchField = new GuiTextField(this.fontRenderer, this.width / 2 - 100, 22, 200, 18);
		this.searchField.setMaxStringLength(40);
		this.searchField.setText(search);
		this.searchField.setFocused(true);
		this.searchField.setCanLoseFocus(false);
		this.i.add(this.resetButton = new GuiButton(1, this.width / 2 - 155, this.height - 28, 150, 20, "Reset to Default"));
		this.i.add(new GuiButton(0, this.width / 2 + 5, this.height - 28, 150, 20, I18n.getString("gui.done")));
		this.list = new GuiMenuBackgroundSlot(this, this.mc, this.width - PREVIEW_WIDTH, this.height, 48, this.height - 36);
		this.updateSearch();
		this.list.scrollTo(this.shown.indexOf(this.getSelected()));
	}

	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	public void updateScreen() {
		this.searchField.updateCursorCounter();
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
		super.mouseClicked(x, y, button);
		// A focused text box moves its cursor on any click, so only pass on clicks inside it.
		if(x >= this.width / 2 - 100 && x < this.width / 2 + 100 && y >= 22 && y < 40) {
			this.searchField.mouseClicked(x, y, button);
		}

	}

	protected void actionPerformed(GuiButton button) {
		if(button.id == 0) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if(button.id == 1) {
			this.searchField.setText("");
			this.updateSearch();
			this.select(MenuBackground.DEFAULT);
			this.list.scrollTo(this.shown.indexOf(this.getSelected()));
		}

	}

	/** Shows the blocks whose name contains every word typed, in any order. */
	private void updateSearch() {
		String[] words = this.searchField.getText().trim().toLowerCase().split("\\s+");
		this.shown.clear();
		for(int i = 0; i < this.choices.size(); ++i) {
			MenuBackground choice = (MenuBackground)this.choices.get(i);
			String name = choice.name.toLowerCase();
			boolean matches = true;
			for(int j = 0; j < words.length; ++j) {
				matches &= name.contains(words[j]);
			}

			if(matches) {
				this.shown.add(choice);
			}
		}

	}

	List getShown() {
		return this.shown;
	}

	void select(String texture) {
		if(!texture.equals(this.mc.gameSettings.menuBackground)) {
			MenuBackground.select(this.mc, texture);
		}

	}

	private MenuBackground getSelected() {
		for(int i = 0; i < this.choices.size(); ++i) {
			MenuBackground choice = (MenuBackground)this.choices.get(i);
			if(this.isSelected(choice)) {
				return choice;
			}
		}

		return null;
	}

	boolean isSelected(MenuBackground choice) {
		return choice.texture.equals(this.mc.gameSettings.menuBackground);
	}

	void drawBlock(MenuBackground choice, int x, int y, int size) {
		this.mc.getTextureManager().bindTexture(TextureMap.locationBlocksTexture);
		GL11.glColor4f((float)(choice.tint >> 16 & 255) / 255.0F, (float)(choice.tint >> 8 & 255) / 255.0F, (float)(choice.tint & 255) / 255.0F, 1.0F);
		this.drawTexturedModelRectFromIcon(x, y, choice.icon, size, size);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		MenuBackground selected = this.getSelected();
		this.resetButton.enabled = selected == null || !selected.texture.equals(MenuBackground.DEFAULT);
		this.drawBackground(0);
		this.list.drawScreen(mouseX, mouseY, partialTicks);
		if(this.shown.isEmpty()) {
			this.drawCenteredString(this.fontRenderer, "No blocks match your search", (this.width - PREVIEW_WIDTH) / 2 + 2, this.height / 2 - 4, 10526880);
		}

		this.drawCenteredString(this.fontRenderer, "Menu Background", this.width / 2, 8, 16777215);
		this.searchField.drawTextBox();
		if(this.searchField.getText().length() == 0) {
			this.drawString(this.fontRenderer, "Search blocks...", this.width / 2 - 90, 27, 7368816);
		}

		if(selected != null) {
			int x = this.width / 2 + 154 - PREVIEW_SIZE;
			drawRect(x - 1, 48, x + PREVIEW_SIZE + 1, 50 + PREVIEW_SIZE, -6250336);
			this.drawBlock(selected, x, 49, PREVIEW_SIZE);
			List lines = this.fontRenderer.listFormattedStringToWidth(selected.name, PREVIEW_SIZE + 8);
			for(int i = 0; i < lines.size(); ++i) {
				this.drawCenteredString(this.fontRenderer, (String)lines.get(i), x + PREVIEW_SIZE / 2, 55 + PREVIEW_SIZE + i * 10, 16777215);
			}
		}

		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
