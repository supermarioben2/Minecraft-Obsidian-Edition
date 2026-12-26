package net.minecraft.src;

/**
 * Obsidian Edition: the Optimisation screen, opened from Video Settings. It is laid out like the vanilla option screens.
 * The switches for features ported from Angelica (LGPL-3.0) live here.
 */
public class GuiOptimisationSettings extends GuiScreen {
	private static final EnumOptions[] OPTIONS = new EnumOptions[]{EnumOptions.FPS_DISPLAY, EnumOptions.FPS_REDUCER, EnumOptions.ANIMATIONS, EnumOptions.ITEM_LIMIT, EnumOptions.SPAWNER_MOBS, EnumOptions.CACHED_CLOUDS, EnumOptions.CACHED_ITEMS, EnumOptions.BATCHED_TEXT, EnumOptions.CELERITAS, EnumOptions.CHUNK_THREADS, EnumOptions.CELERITAS_LIGHTING, EnumOptions.CAVE_CULLING, EnumOptions.ENTITY_CULLING};
	/** The Extra Features screen, opened from this one: additions that aren't about speed. */
	private static final EnumOptions[] EXTRAS = new EnumOptions[]{EnumOptions.COLOURED_LIGHT, EnumOptions.COLOUR_STRENGTH, EnumOptions.DYNAMIC_LIGHTS, EnumOptions.ZOOM, EnumOptions.ZOOM_SMOOTH, EnumOptions.ZOOM_CAMERA};
	private static final int EXTRAS_BUTTON = 203;
	private static final int FONT_BUTTON = 204;
	private static final int NIGHT_BUTTON = 205;
	private static final int DEBUG_BUTTON = 206;
	private final GuiScreen parentScreen;
	private final GameSettings settings;
	private final boolean extras;

	public GuiOptimisationSettings(GuiScreen parentScreen, GameSettings settings) {
		this(parentScreen, settings, false);
	}

	private GuiOptimisationSettings(GuiScreen parentScreen, GameSettings settings, boolean extras) {
		this.extras = extras;
		this.parentScreen = parentScreen;
		this.settings = settings;
	}

	public void initGui() {
		this.i.clear();
		EnumOptions[] options = this.extras ? EXTRAS : OPTIONS;

		for(int index = 0; index < options.length; ++index) {
			EnumOptions option = options[index];
			if(option.getEnumFloat()) {
				GuiSlider slider = new GuiSlider(option.returnEnumOrdinal(), this.width / 2 - 155 + index % 2 * 160, this.height / 6 + 24 * (index >> 1), option, this.settings.getKeyBinding(option), this.settings.getOptionFloatValue(option));
				slider.enabled = this.canSetColourStrength();
				this.i.add(slider);
				continue;
			}

			this.i.add(new GuiSmallButton(option.returnEnumOrdinal(), this.width / 2 - 155 + index % 2 * 160, this.height / 6 + 24 * (index >> 1), option, this.settings.getKeyBinding(option)));
			if((option == EnumOptions.DYNAMIC_LIGHTS || option == EnumOptions.COLOURED_LIGHT) && !(this.settings.celeritas && CeleritasSetup.isSupported())) {
				// the land is lit by Celeritas
				GuiButton button = (GuiButton)this.i.get(this.i.size() - 1);
				button.enabled = false;
				button.f = "Needs Celeritas Renderer";
			}
		}

		if(!this.extras) {
			this.i.add(new GuiButton(EXTRAS_BUTTON, this.width / 2 + 5, this.height / 6 + 24 * (options.length >> 1), 150, 20, "Extra Features..."));
		} else {
			this.i.add(new GuiButton(FONT_BUTTON, this.width / 2 - 155, this.height / 6 + 24 * (options.length + 1 >> 1), 150, 20, "Font..."));
			this.i.add(new GuiButton(NIGHT_BUTTON, this.width / 2 + 5, this.height / 6 + 24 * (options.length + 1 >> 1), 150, 20, "Night and Darkness..."));
			this.i.add(new GuiButton(DEBUG_BUTTON, this.width / 2 - 155, this.height / 6 + 24 * (options.length + 3 >> 1), 150, 20, "Debugging Settings..."));
		}

		this.i.add(new GuiButton(200, this.width / 2 - 100, this.height / 6 + 168, I18n.getString("gui.done")));
	}

	/** Obsidian Edition: the only slider here needs coloured light to be on. */
	private boolean canSetColourStrength() {
		return this.settings.colouredLight && this.settings.celeritas && CeleritasSetup.isSupported();
	}

	protected void actionPerformed(GuiButton button) {
		if(button.enabled) {
			if(button.id < 100 && button instanceof GuiSmallButton) {
				this.settings.setOptionValue(((GuiSmallButton)button).returnEnumOptions(), 1);
				button.f = this.settings.getKeyBinding(EnumOptions.getEnumOptions(button.id));

				for(int index = 0; index < this.i.size(); ++index) {
					if(this.i.get(index) instanceof GuiSlider) {
						((GuiSlider)this.i.get(index)).enabled = this.canSetColourStrength();
					}
				}
			}

			if(button.id == EXTRAS_BUTTON) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiOptimisationSettings(this, this.settings, true));
			}

			if(button.id == FONT_BUTTON) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiFontSettings(this));
			}

			if(button.id == NIGHT_BUTTON) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiNightSettings(this));
			}

			if(button.id == DEBUG_BUTTON) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(new GuiDebugSettings(this));
			}

			if(button.id == 200) {
				this.mc.gameSettings.saveOptions();
				this.mc.displayGuiScreen(this.parentScreen);
			}

		}
	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRenderer, this.extras ? "Extra Features" : "Optimisation Settings", this.width / 2, 20, 16777215);
		super.drawScreen(mouseX, mouseY, partialTicks);
	}
}
