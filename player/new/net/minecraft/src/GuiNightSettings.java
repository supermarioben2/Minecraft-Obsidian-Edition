package net.minecraft.src;

/** Obsidian Edition: the Night and Darkness screen, opened from Extra Features (NightSky, Darkness and EyeEffects). */
public class GuiNightSettings extends GuiScreen {
	private static final EnumOptions[] OPTIONS = new EnumOptions[]{EnumOptions.REALISTIC_DARKNESS, EnumOptions.NIGHT_SKY, EnumOptions.EYE_ADAPTATION, EnumOptions.DARKEST_COLOUR, EnumOptions.DARK_NOISE, EnumOptions.MURKY_WATER, EnumOptions.NIGHT_BRIGHTNESS, EnumOptions.CAVE_BRIGHTNESS, EnumOptions.DARK_NETHER, EnumOptions.DARK_END, EnumOptions.EERIE_MIST};
	private final GuiScreen parentScreen;

	public GuiNightSettings(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	public void initGui() {
		this.i.clear();
		GameSettings settings = this.mc.gameSettings;

		for(int index = 0; index < OPTIONS.length; ++index) {
			EnumOptions option = OPTIONS[index];
			int x = this.width / 2 - 155 + index % 2 * 160;
			int y = this.height / 6 + 24 * (index >> 1);
			if(option.getEnumFloat()) {
				this.i.add(new GuiSlider(option.returnEnumOrdinal(), x, y, option, settings.getKeyBinding(option), settings.getOptionFloatValue(option)));
			} else {
				this.i.add(new GuiSmallButton(option.returnEnumOrdinal(), x, y, option, settings.getKeyBinding(option)));
			}
		}

		this.i.add(new GuiButton(200, this.width / 2 - 100, this.height / 6 + 168, I18n.getString("gui.done")));
		this.enableButtons();
	}

	/** All but the sky are parts of Realistic Darkness. */
	private void enableButtons() {
		for(int index = 0; index < OPTIONS.length; ++index) {
			((GuiButton)this.i.get(index)).enabled = index < 2 || this.mc.gameSettings.realisticDarkness;
		}
	}

	protected void actionPerformed(GuiButton button) {
		if(button.enabled) {
			if(button instanceof GuiSmallButton) {
				this.mc.gameSettings.setOptionValue(((GuiSmallButton)button).returnEnumOptions(), 1);
				button.f = this.mc.gameSettings.getKeyBinding(((GuiSmallButton)button).returnEnumOptions());
				this.enableButtons();
			}

			if(button.id == 200) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(this.parentScreen);
			}

		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRenderer, "Night and Darkness", this.width / 2, 20, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
