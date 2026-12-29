package net.minecraft.src;

/** Obsidian Edition: the scrolling block list in GuiMenuBackground. */
class GuiMenuBackgroundSlot extends GuiSlot {
	private final GuiMenuBackground screen;
	private final Minecraft mc;
	private final int listWidth;

	GuiMenuBackgroundSlot(GuiMenuBackground screen, Minecraft mc, int width, int height, int top, int bottom) {
		super(mc, width, height, top, bottom, 24);
		this.screen = screen;
		this.mc = mc;
		this.listWidth = width;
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
		return this.screen.getShown().size();
	}

	protected void elementClicked(int index, boolean doubleClicked) {
		this.screen.select(((MenuBackground)this.screen.getShown().get(index)).texture);
	}

	protected boolean isSelected(int index) {
		return this.screen.isSelected((MenuBackground)this.screen.getShown().get(index));
	}

	protected void drawBackground() {
	}

	protected int getBoxLeft() {
		return this.listWidth / 2 - 114;
	}

	protected int getScrollBarX() {
		return this.listWidth / 2 + 111;
	}

	protected void drawSlot(int index, int x, int y, int height, Tessellator tessellator) {
		MenuBackground choice = (MenuBackground)this.screen.getShown().get(index);
		this.screen.drawBlock(choice, x + 2, y + 2, 16);
		this.screen.drawString(this.mc.fontRenderer, choice.name, x + 24, y + 6, 16777215);
	}
}
