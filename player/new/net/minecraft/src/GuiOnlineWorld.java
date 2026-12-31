package net.minecraft.src;

import java.util.List;

/** Obsidian Edition: the host's screen for a world that is open online: its address, who waits to join, and closing it. */
public class GuiOnlineWorld extends GuiScreen {
	private static final int ROWS = 3;
	private final GuiScreen parentScreen;
	private GuiButton copyButton;
	private GuiButton showButton;
	private boolean shown;
	private int copiedFor;
	private List waiting;
	private OnlineWorld.State state;

	public GuiOnlineWorld(GuiScreen var1) {
		this.parentScreen = var1;
	}

	public void initGui() {
		this.i.clear();
		this.waiting = OnlineWorld.waiting();
		this.state = OnlineWorld.state();
		int var1 = this.width / 2;
		this.i.add(this.copyButton = new GuiButton(1, var1 - 155, 64, 150, 20, ""));
		this.i.add(this.showButton = new GuiButton(2, var1 + 5, 64, 150, 20, this.shown ? "Hide Address" : "Show Address"));

		for(int var2 = 0; var2 < Math.min(ROWS, this.waiting.size()); ++var2) {
			this.i.add(new GuiButton(10 + var2, var1 + 5, 112 + var2 * 22, 72, 20, "Accept"));
			this.i.add(new GuiButton(20 + var2, var1 + 83, 112 + var2 * 22, 72, 20, "Decline"));
		}

		this.i.add(new GuiButton(3, var1 - 155, this.height - 28, 150, 20, "Close to Others"));
		this.i.add(new GuiButton(0, var1 + 5, this.height - 28, 150, 20, I18n.getString("gui.done")));
		this.updateButtons();
	}

	private void updateButtons() {
		boolean var1 = this.state == OnlineWorld.State.FAILED;
		this.copyButton.f = var1 ? "Try Again" : this.copiedFor > 0 ? "Copied" : "Copy Address";
		this.copyButton.enabled = var1 || OnlineWorld.address() != null;
		this.showButton.enabled = OnlineWorld.address() != null;
	}

	public void updateScreen() {
		if(this.copiedFor > 0) {
			--this.copiedFor;
		}

		if(!OnlineWorld.waiting().equals(this.waiting) || OnlineWorld.state() != this.state) {
			this.initGui();
		} else {
			this.updateButtons();
		}
	}

	protected void actionPerformed(GuiButton var1) {
		if(var1.enabled) {
			if(var1.id == 0) {
				this.mc.displayGuiScreen(this.parentScreen);
			} else if(var1.id == 1) {
				if(this.state == OnlineWorld.State.FAILED) {
					OnlineWorld.retry();
				} else if(OnlineWorld.address() != null) {
					setClipboardString(OnlineWorld.address());
					this.copiedFor = 40;
				}
			} else if(var1.id == 2) {
				this.shown = !this.shown;
				this.showButton.f = this.shown ? "Hide Address" : "Show Address";
			} else if(var1.id == 3) {
				this.mc.getIntegratedServer().stopOnline();
				this.mc.displayGuiScreen((GuiScreen)null);
			} else {
				int var2 = var1.id % 10;
				if(var2 < this.waiting.size()) {
					OnlineWorld.answer((String)this.waiting.get(var2), var1.id < 20);
				}
			}
		}
	}

	public void drawScreen(int var1, int var2, float var3) {
		this.drawDefaultBackground();
		int var4 = this.width / 2;
		this.drawCenteredString(this.fontRenderer, "Online World", var4, 15, 16777215);
		this.drawCenteredString(this.fontRenderer, OnlineWorld.describe(this.state), var4, 32, 16777215);
		String var5 = OnlineWorld.address();
		if(var5 != null) {
			this.drawCenteredString(this.fontRenderer, this.shown ? var5 : "Give the address only to people you want to play with", var4, 48, this.shown ? 16777215 : 10526880);
		}

		this.drawString(this.fontRenderer, this.waiting.isEmpty() ? "Nobody is waiting to join" : "Waiting to join:", var4 - 154, 98, 10526880);

		for(int var6 = 0; var6 < Math.min(ROWS, this.waiting.size()); ++var6) {
			this.drawString(this.fontRenderer, (String)this.waiting.get(var6), var4 - 154, 118 + var6 * 22, 16777215);
		}

		if(this.waiting.size() > ROWS) {
			this.drawString(this.fontRenderer, "and " + (this.waiting.size() - ROWS) + " more", var4 - 154, 114 + ROWS * 22, 10526880);
		}

		super.drawScreen(var1, var2, var3);
	}
}
