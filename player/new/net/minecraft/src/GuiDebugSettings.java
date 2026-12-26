package net.minecraft.src;

/** Obsidian Edition: the Debugging Settings screen, opened from Extra Features. */
public class GuiDebugSettings extends GuiScreen {
	private static final EnumOptions[] OPTIONS = new EnumOptions[]{EnumOptions.HUD_HIDES_DARKNESS};
	private final GuiScreen parentScreen;

	public GuiDebugSettings(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	public void initGui() {
		this.i.clear();

		for(int index = 0; index < OPTIONS.length; ++index) {
			this.i.add(new GuiSmallButton(OPTIONS[index].returnEnumOrdinal(), this.width / 2 - 155 + index % 2 * 160, this.height / 6 + 24 * (index >> 1), OPTIONS[index], this.mc.gameSettings.getKeyBinding(OPTIONS[index])));
		}

		this.i.add(new GuiButton(200, this.width / 2 - 100, this.height / 6 + 168, I18n.getString("gui.done")));
	}

	protected void actionPerformed(GuiButton button) {
		if(button.enabled) {
			if(button instanceof GuiSmallButton) {
				this.mc.gameSettings.setOptionValue(((GuiSmallButton)button).returnEnumOptions(), 1);
				button.f = this.mc.gameSettings.getKeyBinding(((GuiSmallButton)button).returnEnumOptions());
			}

			if(button.id == 200) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(this.parentScreen);
			}

		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRenderer, "Debugging Settings", this.width / 2, 20, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
