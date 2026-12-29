package net.minecraft.src;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.lwjgl.opengl.GL11;

/**
 * Obsidian Edition: the list of what can come next while a command is typed in the chat, or how the command is written if
 * there is nothing to choose. The idea is that of later versions and Minecraft: Silver Edition (docs/licences/SILVER.md).
 *
 * The answers come from the server through the packet that Tab always used, so this works on any server. A longer beginning of
 * the same word only shortens the list, so the server is asked about once a word, never more than one question at a time.
 */
final class CommandSuggestions {
	private static final int ROWS = 10;
	private static final int ROW_HEIGHT = 12;
	/** Ticks to wait for an answer before asking again. */
	private static final int PATIENCE = 60;
	private final Minecraft mc;
	private final GuiTextField field;
	/** What the last answer was for, up to the cursor, and its words; null if there is none yet. */
	private String answeredText;
	private List answered = Collections.emptyList();
	/** The questions on their way, oldest first; the original's own Tab (for names) is an empty text. */
	private final ArrayDeque asked = new ArrayDeque();
	private int waited;
	private List shown = Collections.emptyList();
	private String shownFor;
	private int selected;
	private int scroll;
	/** Where the list is on the screen, in pixels, while it glides to scroll. */
	private final ScrollGlide glide = new ScrollGlide();
	/** The text for which the player closed the list, or that came from the chat's history. */
	private String quietFor;
	/** The text after a word was taken from the list; the list stays, so Tab goes on to the next word. */
	private String takenText;
	private boolean takeAnswer;
	private int mouseX;
	private int mouseY;

	CommandSuggestions(Minecraft var1, GuiTextField var2) {
		this.mc = var1;
		this.field = var2;
	}

	/** Whether the text is a command and the setting is on. */
	boolean isActive() {
		return this.mc.gameSettings.commandSuggestions && this.field.getText().startsWith("/");
	}

	private String text() {
		return this.field.getText().substring(0, this.field.getCursorPosition());
	}

	/** Without looking for a list until something is typed: for texts from the history. */
	void quiet() {
		this.quietFor = this.text();
		this.takenText = null;
		this.shown = Collections.emptyList();
	}

	void tick() {
		if(!this.asked.isEmpty() && ++this.waited > PATIENCE) {
			this.asked.clear();
			this.takeAnswer = false;
			this.quietFor = this.text(); // this server doesn't answer; the next key may try again
		}

		this.update();
	}

	void update() {
		if(!this.isActive()) {
			this.shown = Collections.emptyList();
			this.shownFor = null;
			this.takenText = null;
			this.takeAnswer = false;
		} else {
			String var1 = this.text();
			if(!var1.equals(this.takenText) && !var1.equals(this.quietFor)) {
				this.takenText = null;
				this.quietFor = null;
				int var2 = var1.lastIndexOf(' ') + 1;
				if(this.answeredText != null && this.answeredText.lastIndexOf(' ') + 1 == var2 && var1.regionMatches(true, 0, this.answeredText, 0, this.answeredText.length())) {
					if(!var1.equals(this.shownFor)) {
						this.show(var1, var1.substring(var2));
					}
				} else {
					if(!var1.equals(this.shownFor)) {
						this.takeAnswer = false;
						this.shown = Collections.emptyList();
						this.shownFor = var1;
					}

					if(this.asked.isEmpty()) {
						this.ask(var1);
					}
				}
			}
		}
	}

	private void show(String var1, String var2) {
		ArrayList var3 = new ArrayList();

		for(int var4 = 0; var4 < this.answered.size(); ++var4) {
			String var5 = (String)this.answered.get(var4);
			if(CommandBase.doesStringStartWith(var2, var5)) {
				var3.add(var5);
			}
		}

		if(var3.size() == 1 && (((String)var3.get(0)).equalsIgnoreCase(var2) || "~".equals(var3.get(0)))) {
			var3.clear(); // it is written out already, or how the command is written says more
		}

		this.shown = var3;
		this.shownFor = var1;
		this.selected = 0;
		this.scroll = 0;
		this.glide.set(0.0F);
	}

	private void ask(String var1) {
		this.asked.add(var1);
		this.waited = 0;
		this.mc.thePlayer.sendQueue.addToSendQueue(new Packet203AutoComplete(var1));
	}

	/** The original's own Tab has asked too, so its answer isn't taken for ours. */
	void askedByTab() {
		this.asked.add("");
		this.waited = 0;
	}

	/** Returns false if the answer is for the original's own Tab. */
	boolean answer(String[] var1) {
		String var2 = (String)this.asked.poll();
		if(var2 == null || var2.length() == 0) {
			return false;
		} else {
			ArrayList var3 = new ArrayList(var1.length);

			for(int var4 = 0; var4 < var1.length; ++var4) {
				if(var1[var4].length() > 0) {
					var3.add(var1[var4]);
				}
			}

			if(var2.indexOf(' ') < 0) {
				Collections.sort(var3); // the commands; other lists come in an order that means something
			}

			this.answered = var3;
			this.answeredText = var2;
			this.shownFor = null;
			boolean var5 = this.takeAnswer;
			this.update();
			if(var5 && !this.shown.isEmpty()) {
				this.take();
			}

			this.takeAnswer = false;
			return true;
		}
	}

	private boolean isShown() {
		return !this.shown.isEmpty() && this.isActive();
	}

	private void select(int var1) {
		int var2 = this.shown.size();
		this.selected = (var1 % var2 + var2) % var2;
		int var3 = this.rows();
		this.scroll = Math.max(this.selected - var3 + 1, Math.min(this.scroll, this.selected));
	}

	/** Puts the chosen word in place of the one being typed. */
	private void take() {
		String var1 = this.field.getText();
		String var2 = this.text();
		int var3 = this.takenText != null ? this.shownFor.lastIndexOf(' ') + 1 : var2.lastIndexOf(' ') + 1;
		String var4 = var1.substring(0, var3) + this.shown.get(this.selected);
		String var5 = var4 + var1.substring(var2.length());
		if(var5.length() <= this.field.getMaxStringLength()) {
			this.field.setText(var5);
			this.field.setCursorPosition(var4.length());
			this.takenText = this.text();
			if(this.shown.size() == 1) {
				this.shown = Collections.emptyList();
				this.quietFor = this.takenText;
			}
		}
	}

	/** Returns true if the key was for the list. */
	boolean keyTyped(int var1) {
		if(!this.isActive()) {
			return false;
		} else if(var1 == 15) {
			if(this.isShown()) {
				if(this.takenText != null) {
					this.select(this.selected + (GuiScreen.isShiftKeyDown() ? -1 : 1));
				}

				this.take();
			} else {
				// typed quicker than the answer comes
				this.quietFor = null;
				this.shownFor = null;
				this.update();
				this.takeAnswer = !this.asked.isEmpty();
				if(this.isShown()) {
					this.take();
				}
			}

			return true;
		} else if(!this.isShown()) {
			return false;
		} else if(var1 == 200 || var1 == 208) {
			this.select(this.selected + (var1 == 200 ? -1 : 1));
			return true;
		} else if(var1 == 1) {
			this.quiet();
			return true;
		} else {
			return false;
		}
	}

	private int rows() {
		int var1 = this.mc.currentScreen == null ? ROWS : (this.mc.currentScreen.height - 20) / ROW_HEIGHT;
		return Math.max(1, Math.min(Math.min(ROWS, var1), this.shown.size()));
	}

	private int width(FontRenderer var1) {
		int var2 = 0;

		for(int var3 = this.scroll; var3 < this.scroll + this.rows(); ++var3) {
			var2 = Math.max(var2, var1.getStringWidth((String)this.shown.get(var3)));
		}

		return var2 + 4;
	}

	private int left(FontRenderer var1, int var2, int var3) {
		int var4 = this.shownFor == null ? 0 : this.shownFor.lastIndexOf(' ') + 1;
		return Math.max(2, Math.min(2 + var1.getStringWidth(this.shownFor == null ? "" : this.shownFor.substring(0, var4)), var2 - var3 - 2));
	}

	void draw(FontRenderer var1, int var2, int var3, int var4, int var5) {
		if(this.isActive()) {
			int var6 = var3 - 15;
			if(!this.isShown()) {
				this.drawHint(var1, var2, var6);
			} else {
				int var7 = this.rows();
				int var8 = this.width(var1);
				int var9 = this.left(var1, var2, var8);
				int var10 = var6 - var7 * ROW_HEIGHT;
				int var11 = this.rowAt(var1, var2, var3, var4, var5);
				if(var11 >= 0 && (var4 != this.mouseX || var5 != this.mouseY)) {
					this.selected = var11; // only while the mouse moves, so the arrow keys work too
				}

				this.mouseX = var4;
				this.mouseY = var5;

				Gui.drawRect(var9, var10, var9 + var8, var6, 0xD0000000);

				float top = this.glide.follow((float)(this.scroll * ROW_HEIGHT), this.mc.gameSettings.scrollChat);
				boolean slides = top != (float)(this.scroll * ROW_HEIGHT);
				int first = slides ? MathHelper.floor_float(top / (float)ROW_HEIGHT) : this.scroll;
				if(slides) {
					ScrollGlide.clip(this.mc, (float)var9, (float)var10, (float)(var9 + var8), (float)var6);
					GL11.glPushMatrix();
					GL11.glTranslatef(0.0F, ScrollGlide.sharp((float)(first * ROW_HEIGHT) - top, (float)ScrollGlide.getScale(this.mc)), 0.0F);
				}

				for(int var12 = 0; var12 < (slides ? var7 + 1 : var7) && first + var12 < this.shown.size(); ++var12) {
					var1.drawStringWithShadow((String)this.shown.get(first + var12), var9 + 2, var10 + var12 * ROW_HEIGHT + 2, first + var12 == this.selected ? 0xFFFF55 : 0xAAAAAA);
				}

				if(slides) {
					GL11.glPopMatrix();
					ScrollGlide.endClip();
				}

				// a line where the list goes on
				if(this.scroll > 0) {
					Gui.drawRect(var9, var10 - 1, var9 + var8, var10, 0xFFA0A0A0);
				}

				if(this.scroll + var7 < this.shown.size()) {
					Gui.drawRect(var9, var6, var9 + var8, var6 + 1, 0xFFA0A0A0);
				}
			}
		}
	}

	private void drawHint(FontRenderer var1, int var2, int var3) {
		String var4 = this.field.getText();
		int var5 = var4.indexOf(' ');
		if(var5 > 1) {
			String var6 = CommandUsages.of(var4.substring(1, var5));
			if(var6 != null) {
				List var7 = var1.listFormattedStringToWidth(var6, var2 - 8);
				int var8 = var3 - var7.size() * ROW_HEIGHT;
				int var9 = 0;

				int var10;
				for(var10 = 0; var10 < var7.size(); ++var10) {
					var9 = Math.max(var9, var1.getStringWidth((String)var7.get(var10)));
				}

				Gui.drawRect(2, var8, var9 + 6, var3, 0xD0000000);

				for(var10 = 0; var10 < var7.size(); ++var10) {
					var1.drawStringWithShadow((String)var7.get(var10), 4, var8 + var10 * ROW_HEIGHT + 2, 0xAAAAAA);
				}
			}
		}
	}

	private int rowAt(FontRenderer var1, int var2, int var3, int var4, int var5) {
		if(!this.isShown()) {
			return -1;
		} else {
			int var6 = this.width(var1);
			int var7 = this.left(var1, var2, var6);
			int var8 = var3 - 15 - this.rows() * ROW_HEIGHT;
			return var4 >= var7 && var4 < var7 + var6 && var5 >= var8 && var5 < var3 - 15 ? this.scroll + (var5 - var8) / ROW_HEIGHT : -1;
		}
	}

	/** Returns true if the click was on the list. */
	boolean clicked(FontRenderer var1, int var2, int var3, int var4, int var5) {
		int var6 = this.rowAt(var1, var2, var3, var4, var5);
		if(var6 < 0) {
			return false;
		} else {
			this.selected = var6;
			this.take();
			return true;
		}
	}

	/** Returns true if the mouse is on the list, which then moves instead of the chat. */
	boolean wheel(FontRenderer var1, int var2, int var3, int var4, int var5, int var6) {
		if(this.rowAt(var1, var2, var3, var4, var5) < 0) {
			return false;
		} else {
			this.scroll = Math.max(0, Math.min(this.shown.size() - this.rows(), this.scroll - var6));
			this.selected = Math.max(this.scroll, Math.min(this.selected, this.scroll + this.rows() - 1));
			return true;
		}
	}
}
