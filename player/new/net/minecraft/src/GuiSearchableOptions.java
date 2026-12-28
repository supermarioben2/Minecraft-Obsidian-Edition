package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: what Video Settings and Controls share: a search box and buttons in two columns, laid out like the
 * vanilla option screens. If they don't fit, they scroll, gliding from row to row. After Silver Edition's GuiMcplusOptions.
 */
public abstract class GuiSearchableOptions extends GuiScreen {
	/** How long the mouse rests on a button before its description appears, in milliseconds. */
	private static final long DESCRIPTION_DELAY = 400L;
	protected final GuiScreen parentScreen;
	/** Null on screens without a search box. */
	protected GuiTextField searchField;
	/** The buttons in the two columns, from left to right and top to bottom. */
	protected final List<GuiButton> entries = new ArrayList<GuiButton>();
	/** Where the title is drawn; everything else hangs below it. */
	protected int titleY;
	protected int listTop;
	protected int listBottom;
	private int rowHeight;
	/** How far the list has moved up, in GUI pixels, and where it is gliding to. */
	private float scroll;
	private float scrollTarget;
	private long lastGlide;
	private boolean draggingBar;
	/** The button the mouse rests on, since when, and where the mouse was. */
	private int hoveredId = -1;
	private long hoveredSince;
	private int lastMouseX = -1;
	private int lastMouseY = -1;
	private boolean mouseMoved;

	protected GuiSearchableOptions(GuiScreen parentScreen) {
		this.parentScreen = parentScreen;
	}

	/** Works out where everything goes, and adds the search box and Done. */
	protected void startLayout(boolean search) {
		this.mouseMoved = false;
		this.i.clear();
		int offset = Math.max(0, this.height / 6 - 40);
		int doneY = Math.min(this.height - 24, offset + 244);
		this.titleY = offset + 8;
		this.listTop = offset + (search ? 46 : 24);
		this.listBottom = doneY - 3;
		if(search) {
			Keyboard.enableRepeatEvents(true);
			String text = this.searchField == null ? "" : this.searchField.getText();
			this.searchField = new GuiTextField(this.fontRenderer, this.width / 2 - 100, offset + 22, 200, 18);
			this.searchField.setMaxStringLength(40);
			this.searchField.setText(text);
			this.searchField.setFocused(true);
			this.searchField.setCanLoseFocus(false);
		}

		this.i.add(new GuiButton(200, this.width / 2 - 100, doneY, I18n.getString("gui.done")));
	}

	/** Puts the entries in two columns, closer together if there are many. */
	protected void layoutEntries() {
		int rows = this.entries.size() + 1 >> 1;
		int space = this.listBottom - this.listTop;
		this.rowHeight = rows * 24 - 4 <= space ? 24 : (rows * 22 - 2 <= space ? 22 : (rows * 21 - 1 <= space ? 21 : 22));
		this.i.addAll(this.entries);
		this.scrollTo(this.scrollTarget);
	}

	/** Moves the list there at once. */
	private void scrollTo(float distance) {
		this.scroll = this.scrollTarget = this.limitScroll(distance);
		this.placeEntries();
	}

	private float limitScroll(float distance) {
		return Math.max(0.0F, Math.min(distance, (float)this.getMaxScroll()));
	}

	private void placeEntries() {
		int top = this.listTop - (int)this.scroll;

		for(int index = 0; index < this.entries.size(); ++index) {
			GuiButton button = this.entries.get(index);
			button.xPosition = this.width / 2 - 155 + index % 2 * 160;
			button.yPosition = top + (index >> 1) * this.rowHeight;
			button.drawButton = button.yPosition + 20 > this.listTop && button.yPosition < this.listBottom;
		}

	}

	/** Brings the list closer to where the mouse wheel sent it, equally fast at any frame rate. */
	private void glide() {
		long now = Minecraft.getSystemTime();
		long passed = Math.min(now - this.lastGlide, 100L);
		this.lastGlide = now;
		if(this.scroll != this.scrollTarget) {
			this.scroll += (this.scrollTarget - this.scroll) * (1.0F - (float)Math.exp((double)(-passed) / 60.0D));
			if(Math.abs(this.scrollTarget - this.scroll) < 0.25F) {
				this.scroll = this.scrollTarget;
			}

			this.placeEntries();
		}

	}

	/** How much of the list doesn't fit, in GUI pixels. */
	private int getMaxScroll() {
		return this.entries.isEmpty() ? 0 : Math.max(0, (this.entries.size() + 1 >> 1) * this.rowHeight - this.rowHeight + 20 - (this.listBottom - this.listTop));
	}

	protected String getSearch() {
		return this.searchField == null ? "" : this.searchField.getText().trim();
	}

	/** Called when what is typed has changed. */
	protected abstract void updateSearch();

	/** The words of a text in small letters, with British and American spellings made the same. */
	static String simplify(String text) {
		return text.toLowerCase(Locale.ROOT).replace("colour", "color").replace("isation", "ization");
	}

	/** Whether the text contains every word of the search, in any order. The search must be simplified. */
	static boolean matches(String search, String text) {
		text = simplify(text);
		for(String word : search.split("\\s+")) {
			if(!text.contains(word)) {
				return false;
			}
		}

		return true;
	}

	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		this.mc.gameSettings.saveOptions();
	}

	public void updateScreen() {
		if(this.searchField != null) {
			this.searchField.updateCursorCounter();
		}

	}

	protected void keyTyped(char character, int key) {
		if(this.searchField != null && key != Keyboard.KEY_ESCAPE) {
			String before = this.searchField.getText();
			this.searchField.textboxKeyTyped(character, key);
			if(!before.equals(this.searchField.getText())) {
				this.scrollTarget = 0.0F;
				this.updateSearch();
			}
		} else {
			super.keyTyped(character, key);
		}

	}

	private int getBarX() {
		return Math.min(this.width / 2 + 158, this.width - 5);
	}

	protected void mouseClicked(int x, int y, int button) {
		if(button == 0 && this.getMaxScroll() > 0 && x >= this.getBarX() && x < this.getBarX() + 6 && y >= this.listTop && y < this.listBottom) {
			this.draggingBar = true;
			this.dragBar(y);
			return;
		}

		// A focused text box moves its cursor on any click, so only pass on clicks inside it.
		if(this.searchField != null && x >= this.width / 2 - 100 && x < this.width / 2 + 100 && y >= this.titleY + 14 && y < this.titleY + 32) {
			this.searchField.mouseClicked(x, y, button);
		}

		if(this.getMaxScroll() > 0 && (y < this.listTop || y >= this.listBottom)) {
			// what sticks out of the list can't be pressed there
			for(GuiButton entry : this.entries) {
				entry.drawButton = false;
			}

			super.mouseClicked(x, y, button);
			this.placeEntries();
		} else {
			super.mouseClicked(x, y, button);
		}

	}

	protected void mouseClickMove(int x, int y, int button, long time) {
		if(this.draggingBar) {
			this.dragBar(y);
		}

	}

	protected void mouseMovedOrUp(int x, int y, int button) {
		if(button == 0) {
			this.draggingBar = false;
		}

		super.mouseMovedOrUp(x, y, button);
	}

	private void dragBar(int y) {
		int track = this.listBottom - this.listTop - this.getThumbHeight();
		this.scrollTo((float)((y - this.listTop - this.getThumbHeight() / 2) * this.getMaxScroll()) / (float)Math.max(1, track));
	}

	private int getThumbHeight() {
		int space = this.listBottom - this.listTop;
		return Math.max(16, space * space / (space + this.getMaxScroll()));
	}

	public void handleMouseInput() {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if(wheel != 0) {
			// to the next row, so that the list comes to rest with whole rows at the top
			float half = (float)this.rowHeight / 2.0F;
			double row = wheel > 0 ? Math.floor((double)((this.scrollTarget - half) / (float)this.rowHeight)) : Math.ceil((double)((this.scrollTarget + half) / (float)this.rowHeight));
			float target = this.limitScroll((float)row * (float)this.rowHeight);
			this.scrollTarget = wheel < 0 && (float)this.getMaxScroll() - target < half ? (float)this.getMaxScroll() : target;
		}

	}

	/** What doesn't fit is cut off at the edges of the list, with the soft shadow of the vanilla lists. */
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		// the entries come last (layoutEntries)
		for(int index = 0; index < this.i.size() - this.entries.size(); ++index) {
			((GuiButton)this.i.get(index)).drawButton(this.mc, mouseX, mouseY);
		}

		int maxScroll = this.getMaxScroll();
		if(maxScroll == 0) {
			this.drawEntries(mouseX, mouseY);
			return;
		}

		int scale = new ScaledResolution(this.mc.gameSettings, this.mc.displayWidth, this.mc.displayHeight).getScaleFactor();
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(0, Math.max(0, this.mc.displayHeight - this.listBottom * scale), this.mc.displayWidth, (this.listBottom - this.listTop) * scale);
		GL11.glPushMatrix();
		// buttons lie on whole GUI pixels; the rest of the way is in pixels of the screen, so that they stay sharp
		GL11.glTranslatef(0.0F, (float)(-Math.round((this.scroll - (float)((int)this.scroll)) * (float)scale)) / (float)scale, 0.0F);
		this.drawEntries(mouseX, mouseY >= this.listTop && mouseY < this.listBottom ? mouseY : -1000);
		GL11.glPopMatrix();
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
		int left = this.width / 2 - 157;
		int right = this.width / 2 + 157;
		if(this.scroll > 0.0F) {
			this.drawGradientRect(left, this.listTop, right, this.listTop + 4, -16777216, 0);
		}

		if(this.scroll < (float)maxScroll) {
			this.drawGradientRect(left, this.listBottom - 4, right, this.listBottom, 0, -16777216);
		}

	}

	private void drawEntries(int mouseX, int mouseY) {
		for(GuiButton button : this.entries) {
			if(button.drawButton) {
				this.drawEntry(button, mouseX, mouseY);
			}
		}

	}

	protected void drawEntry(GuiButton button, int mouseX, int mouseY) {
		button.drawButton(this.mc, mouseX, mouseY);
	}

	/** The search box with its hint, and a scroll bar that looks like the one of the vanilla lists. */
	protected void drawSearch(String hint, String nothingFound) {
		this.glide();
		if(this.searchField != null) {
			this.searchField.drawTextBox();
			if(this.searchField.getText().length() == 0) {
				this.drawString(this.fontRenderer, hint, this.width / 2 - 90, this.titleY + 19, 7368816);
			} else if(this.entries.isEmpty()) {
				this.drawCenteredString(this.fontRenderer, nothingFound, this.width / 2, this.listTop + 24, 10526880);
			}
		}

		if(this.getMaxScroll() > 0) {
			int x = this.getBarX();
			int thumb = this.getThumbHeight();
			int y = this.listTop + (int)((float)(this.listBottom - this.listTop - thumb) * this.scroll / (float)this.getMaxScroll());
			drawRect(x, this.listTop, x + 6, this.listBottom, -16777216);
			drawRect(x, y, x + 6, y + thumb, -8355712);
			drawRect(x, y, x + 5, y + thumb - 1, -4144960);
		}

	}

	/** Waits until the mouse has rested on a button for a moment, and stays away while typing. */
	protected void drawDescription(int mouseX, int mouseY) {
		if(mouseX != this.lastMouseX || mouseY != this.lastMouseY) {
			this.mouseMoved = this.lastMouseX >= 0;
			this.lastMouseX = mouseX;
			this.lastMouseY = mouseY;
		}

		GuiButton hovered = null;
		for(Object object : this.i) {
			GuiButton button = (GuiButton)object;
			if(button.drawButton && button.func_82252_a()) {
				hovered = button;
			}
		}

		long now = Minecraft.getSystemTime();
		if(hovered == null || !this.mouseMoved || hovered.id != this.hoveredId) {
			this.hoveredId = hovered == null || !this.mouseMoved ? -1 : hovered.id;
			this.hoveredSince = now;
		} else if(now - this.hoveredSince >= DESCRIPTION_DELAY) {
			List<String> lines = this.describe(hovered);
			if(!lines.isEmpty()) {
				this.drawNote(lines, hovered);
			}
		}

	}

	/** What is told about a button; nothing if empty. */
	protected List<String> describe(GuiButton button) {
		return new ArrayList<String>();
	}

	/** What a setting changes and what its values mean, from SettingDescriptions. The one chosen now is yellow. */
	protected void addSetting(List<String> lines, String[] texts, String shown) {
		if(texts != null) {
			this.addLine(lines, EnumChatFormatting.GRAY + texts[0]);

			for(int index = 1; index < texts.length; index += 2) {
				String value = I18n.getString(texts[index]);
				this.addLine(lines, (shown.endsWith(": " + value) ? EnumChatFormatting.YELLOW : EnumChatFormatting.WHITE) + value + ": " + EnumChatFormatting.GRAY + texts[index + 1]);
			}
		}

	}

	protected void addLine(List<String> lines, String text) {
		for(Object part : this.fontRenderer.listFormattedStringToWidth(text, 300)) {
			lines.add((String)part);
		}

	}

	/** Below the button, or above it if there is no room, so that the button can still be seen. Looks like the vanilla tooltips. */
	private void drawNote(List<String> lines, GuiButton button) {
		int width = 0;
		for(String line : lines) {
			width = Math.max(width, this.fontRenderer.getStringWidth(line));
		}

		int height = lines.size() * 10 - 2;
		int x = Math.max(5, Math.min(button.xPosition + 4, this.width - width - 5));
		int below = button.yPosition + 26;
		int above = button.yPosition - 6 - height;
		int y = below + height + 5 <= this.height || above < 5 ? below : above;
		y = Math.max(5, Math.min(y, this.height - height - 5));
		// in front of the items' pictures (GuiSwingSpeeds)
		GL11.glPushMatrix();
		GL11.glTranslatef(0.0F, 0.0F, 300.0F);
		TooltipBox.draw(this, x, y, width, height);

		for(String line : lines) {
			this.fontRenderer.drawStringWithShadow(line, x, y, -1);
			y += 10;
		}

		GL11.glPopMatrix();
	}
}
