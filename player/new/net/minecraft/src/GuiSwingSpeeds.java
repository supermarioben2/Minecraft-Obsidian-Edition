package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/**
 * Obsidian Edition: how fast the arm swings, by kind of item and by potion effect, and below that for every single item.
 * After OSECA's settings and customise screens (docs/licences/OSECA.md), in one screen with a search box.
 */
public class GuiSwingSpeeds extends GuiSearchableOptions {
	static final EnumOptions[] OPTIONS = new EnumOptions[]{EnumOptions.SWING_ALL, EnumOptions.SWING_SWORD, EnumOptions.SWING_TOOL, EnumOptions.SWING_BLOCK, EnumOptions.SWING_OTHER, EnumOptions.SWING_HASTE, EnumOptions.SWING_FATIGUE};
	private static final int RESET = 201;
	private static final int FIRST_ITEM = 1000;
	private static final RenderItem itemRenderer = new RenderItem();
	private final GameSettings settings;
	private final SwingSpeeds speeds;
	private final List<ItemSlider> items = new ArrayList<ItemSlider>();

	public GuiSwingSpeeds(GuiScreen parentScreen, GameSettings settings) {
		super(parentScreen);
		this.settings = settings;
		this.speeds = settings.swingSpeeds;
	}

	public void initGui() {
		if(this.items.isEmpty()) {
			this.findItems();
		}

		this.updateSearch();
	}

	/** The hand, what the player holds, the items with a speed of their own, and then all others. */
	private void findItems() {
		ItemStack held = this.mc.thePlayer == null ? null : this.mc.thePlayer.inventory.getCurrentItem();
		List<ItemSlider> others = new ArrayList<ItemSlider>();
		this.items.add(new ItemSlider(SwingSpeeds.HAND, null, "Empty Hand", "empty hand fist arm"));

		for(Item item : Item.itemsList) {
			if(item != null) {
				boolean isHeld = held != null && held.itemID == item.itemID;
				boolean isOwn = this.speeds.getOwn(item.itemID) != SwingSpeeds.NOT_SET;
				if(isHeld || isOwn || item.getCreativeTab() != null) {
					List kinds = new ArrayList();
					item.getSubItems(item.itemID, item.getCreativeTab(), kinds);
					ItemStack stack = isHeld ? held.copy() : (kinds.isEmpty() ? new ItemStack(item) : (ItemStack)kinds.get(0));
					// a name given on an anvil says nothing about the item
					stack.setTagCompound((NBTTagCompound)null);
					stack.stackSize = 1;
					String name = stack.getDisplayName();
					StringBuilder names = new StringBuilder(name);
					for(Object kind : kinds) {
						names.append(' ').append(((ItemStack)kind).getDisplayName());
					}

					ItemSlider slider = new ItemSlider(item.itemID, stack, name, names.toString());
					if(isHeld) {
						this.items.add(1, slider);
					} else if(isOwn) {
						this.items.add(slider);
					} else {
						others.add(slider);
					}
				}
			}
		}

		this.items.addAll(others);
	}

	protected void updateSearch() {
		this.startLayout(true);
		this.entries.clear();
		String search = simplify(this.getSearch());

		for(EnumOptions option : OPTIONS) {
			String text = this.settings.getKeyBinding(option);
			if(matches(search, text.substring(0, text.indexOf(": ")) + " speed")) {
				this.entries.add(new GuiSlider(option.returnEnumOrdinal(), 0, 0, option, text, this.settings.getOptionFloatValue(option)));
			}
		}

		if(search.length() == 0) {
			this.entries.add(new GuiSmallButton(RESET, 0, 0, 150, 20, "Reset All Speeds"));
		}

		for(ItemSlider item : this.items) {
			if(matches(search, item.searchNames)) {
				this.entries.add(item);
			}
		}

		this.layoutEntries();
		this.updateButtons();
	}

	private static EnumOptions getOption(GuiButton button) {
		return button instanceof GuiSlider ? EnumOptions.getEnumOptions(button.id) : null;
	}

	/** Greys out what All Swings decides. */
	private void updateButtons() {
		boolean separate = this.speeds.all == SwingSpeeds.NOT_SET;
		for(GuiButton button : this.entries) {
			button.enabled = separate || button.id == RESET || getOption(button) == EnumOptions.SWING_ALL;
		}

	}

	protected void actionPerformed(GuiButton button) {
		if(button.id == 200) {
			this.mc.displayGuiScreen(this.parentScreen);
		} else if(button.id == RESET) {
			this.speeds.reset();
			this.updateSearch();
		}

	}

	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		// a slider being dragged changes what can be used
		this.updateButtons();
		this.drawDefaultBackground();
		this.drawCenteredString(this.fontRenderer, "Swing Speeds", this.width / 2, this.titleY, 16777215);
		this.drawSearch("Search items...", "No items match your search");
		super.drawScreen(mouseX, mouseY, partialTicks);
		this.drawDescription(mouseX, mouseY);
	}

	protected List<String> describe(GuiButton button) {
		List<String> lines = new ArrayList<String>();
		if(!button.enabled) {
			this.addLine(lines, EnumChatFormatting.RED + "All Swings is set");
		}

		if(button instanceof ItemSlider) {
			ItemSlider slider = (ItemSlider)button;
			this.addLine(lines, slider.f);
			this.addLine(lines, EnumChatFormatting.GRAY + (slider.stack == null ? "The speed while you hold nothing." : "A speed for this item alone, in every kind and colour."));
			this.addLine(lines, EnumChatFormatting.GRAY + (this.speeds.getOwn(slider.itemId) == SwingSpeeds.NOT_SET ? "Not set, so it swings like the others of its sort." : "Drag it to the far left to clear it."));
		} else if(button.id == RESET) {
			this.addLine(lines, EnumChatFormatting.GRAY + "Gives everything on this screen its normal speed again, single items too.");
		} else {
			EnumOptions option = getOption(button);
			if(option != null) {
				this.addSetting(lines, SettingDescriptions.get(option), button.f);
			}
		}

		return lines;
	}

	/** Looks and works like GuiSlider, with the item's picture, its name and its speed: dark if it is that of its kind. */
	private class ItemSlider extends GuiButton {
		final int itemId;
		final ItemStack stack;
		final String searchNames;
		private boolean dragging;

		ItemSlider(int itemId, ItemStack stack, String name, String searchNames) {
			super(FIRST_ITEM + itemId, 0, 0, 150, 20, name);
			this.itemId = itemId;
			this.stack = stack;
			this.searchNames = searchNames;
		}

		protected int getHoverState(boolean hovering) {
			return 0;
		}

		private void moveTo(int x) {
			float position = (float)(x - (this.xPosition + 4)) / (float)(this.width - 8);
			GuiSwingSpeeds.this.speeds.setOwn(this.itemId, Math.round(Math.max(0.0F, Math.min(1.0F, position)) * (float)(SwingSpeeds.LONGEST + 1)) - 1);
		}

		protected void mouseDragged(Minecraft minecraft, int x, int y) {
			if(this.dragging) {
				this.moveTo(x);
			}

			int knob = this.xPosition + (GuiSwingSpeeds.this.speeds.getOwn(this.itemId) + 1) * (this.width - 8) / (SwingSpeeds.LONGEST + 1);
			GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
			this.drawTexturedModalRect(knob, this.yPosition, 0, 66, 4, 20);
			this.drawTexturedModalRect(knob + 4, this.yPosition, 196, 66, 4, 20);
		}

		public void drawButton(Minecraft minecraft, int x, int y) {
			if(this.drawButton) {
				String name = this.f;
				this.f = "";
				super.drawButton(minecraft, x, y);
				this.f = name;
				FontRenderer font = minecraft.fontRenderer;
				int own = GuiSwingSpeeds.this.speeds.getOwn(this.itemId);
				String speed = GameSettings.describeSwing(own == SwingSpeeds.NOT_SET ? GuiSwingSpeeds.this.speeds.getOfKind(this.itemId) : own);
				int speedX = this.xPosition + this.width - 5 - font.getStringWidth(speed);
				int colour = !this.enabled ? 10526880 : (this.field_82253_i ? 16777120 : 14737632);
				if(this.stack != null) {
					GL11.glPushAttrib(GL11.GL_ENABLE_BIT);
					GL11.glEnable(GL12.GL_RESCALE_NORMAL);
					RenderHelper.enableGUIStandardItemLighting();
					itemRenderer.renderItemAndEffectIntoGUI(font, minecraft.getTextureManager(), this.stack, this.xPosition + 3, this.yPosition + 2);
					RenderHelper.disableStandardItemLighting();
					GL11.glPopAttrib();
					GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
				}

				font.drawStringWithShadow(font.trimStringToWidth(name, speedX - this.xPosition - 26), this.xPosition + 22, this.yPosition + 6, colour);
				font.drawStringWithShadow(speed, speedX, this.yPosition + 6, own == SwingSpeeds.NOT_SET && this.enabled ? 10526880 : colour);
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
