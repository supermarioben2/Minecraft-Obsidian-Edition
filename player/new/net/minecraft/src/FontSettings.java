package net.minecraft.src;

import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Obsidian Edition: the player's text settings. With no font chosen (the default) text is the game's own, untouched.
 * The settings are those of Angelica's FontConfig (LGPL-3.0), changed to fit the game's option screens.
 */
public class FontSettings {
	public static final int SMOOTH_OFF = 0;
	public static final int SMOOTH_CUSTOM = 1;
	public static final int SMOOTH_ALL = 2;

	/** One number with a range. */
	public static class Option {
		final String key;
		final String name;
		final float min;
		final float max;
		final float step;
		final float standard;
		private float value;

		Option(String key, String name, float min, float max, float step, float standard) {
			this.key = key;
			this.name = name;
			this.min = min;
			this.max = max;
			this.step = step;
			this.standard = standard;
			this.value = standard;
		}

		float get() {
			return this.value;
		}

		int asInt() {
			return Math.round(this.value);
		}

		/** Keeps the value in range and on a step. */
		void set(float value) {
			if(!Float.isNaN(value)) {
				value = this.min + (float)Math.round((value - this.min) / this.step) * this.step;
				this.value = Math.max(this.min, Math.min(this.max, value));
			}
		}
	}

	public final Option smoothing = new Option("fontSmoothing", "Smoothing", 0.0F, 2.0F, 1.0F, 1.0F);
	public final Option samples = new Option("fontSmoothingSamples", "Smoothing Quality", 1.0F, 2.0F, 1.0F, 2.0F);
	public final Option strength = new Option("fontSmoothingStrength", "Smoothing Strength", 1.0F, 24.0F, 1.0F, 7.0F);
	public final Option quality = new Option("fontQuality", "Font Quality", 6.0F, 72.0F, 6.0F, 30.0F);
	public final Option size = new Option("fontSize", "Font Size", 0.5F, 1.5F, 0.05F, 1.0F);
	public final Option width = new Option("fontLetterWidth", "Letter Width", 0.5F, 1.5F, 0.05F, 1.0F);
	public final Option spacing = new Option("fontLetterSpacing", "Letter Spacing", -1.0F, 2.0F, 0.1F, 0.0F);
	public final Option wordSpacing = new Option("fontWordSpacing", "Word Spacing", 0.5F, 3.0F, 0.1F, 1.0F);
	public final Option shadowDistance = new Option("fontShadowDistance", "Shadow Distance", 0.0F, 2.0F, 0.1F, 1.0F);
	public final Option shadowCopies = new Option("fontShadowCopies", "Shadow Depth", 1.0F, 8.0F, 1.0F, 1.0F);
	public final Option boldCopies = new Option("fontBoldCopies", "Bold Strength", 1.0F, 8.0F, 1.0F, 2.0F);
	public final Option[] options = new Option[]{this.smoothing, this.samples, this.strength, this.quality, this.size, this.width, this.spacing, this.wordSpacing, this.shadowDistance, this.shadowCopies, this.boldCopies};
	/** The chosen font's name; empty for the Minecraft font. */
	private String fontName = "";
	private volatile CustomFont font;
	/** Every font on the computer by name, or null while they are being looked up. */
	private static volatile Map fonts;
	private static boolean lookingUp;

	/** The chosen font, or null for the Minecraft font (also when the chosen one isn't on this computer). */
	CustomFont getFont() {
		return this.font;
	}

	String getFontName() {
		return this.fontName;
	}

	/** Uses a font from getFonts(), or the Minecraft font for null. Call it from the game's main thread. */
	void select(String name) {
		Font chosen = name == null || fonts == null ? null : (Font)fonts.get(name);
		this.fontName = chosen == null ? "" : name;
		this.use(chosen == null ? null : new CustomFont(this, chosen));
	}

	/** Draws the letters again after the quality changed. */
	void rebuild() {
		CustomFont old = this.font;
		if(old != null) {
			this.use(new CustomFont(this, old.getFont()));
		}
	}

	private void use(CustomFont next) {
		CustomFont old = this.font;
		this.font = next;
		if(old != null) {
			old.delete();
		}
	}

	void resetStyle() {
		for(int i = 0; i < this.options.length; ++i) {
			this.options[i].set(this.options[i].standard);
		}

		this.rebuild();
	}

	boolean smooths(boolean customFont) {
		int mode = this.smoothing.asInt();
		return mode == SMOOTH_ALL || mode == SMOOTH_CUSTOM && customFont;
	}

	/** Reads a line of options.txt. */
	boolean load(String line) {
		int colon = line.indexOf(58);
		if(colon < 0) {
			return false;
		}

		String key = line.substring(0, colon);
		String value = line.substring(colon + 1);
		if(key.equals("fontName")) {
			this.fontName = value;
			this.findSaved(value);
			return true;
		}

		for(int i = 0; i < this.options.length; ++i) {
			if(this.options[i].key.equals(key)) {
				this.options[i].set(Float.parseFloat(value));
				return true;
			}
		}

		return false;
	}

	void save(PrintWriter writer) {
		for(int i = 0; i < this.options.length; ++i) {
			writer.println(this.options[i].key + ":" + this.options[i].get());
		}

		// last, because loading it uses the quality above
		writer.println("fontName:" + this.fontName);
	}

	/** Loads the saved font without holding up the game: Java can take a while to find the first one. */
	private void findSaved(final String name) {
		if(name.length() == 0) {
			return;
		}

		run("Font loader", new Runnable() {
			public void run() {
				Font found = new Font(name, Font.PLAIN, 1);
				// Java hands out a stand-in for a font it doesn't have
				if(nameOf(found).equals(name) && name.equals(FontSettings.this.fontName)) {
					FontSettings.this.font = new CustomFont(FontSettings.this, found);
				}
			}
		});
	}

	private static String nameOf(Font font) {
		return font.getFontName(Locale.ENGLISH);
	}

	/** The names of every font, sorted, or null while they are still being looked up. */
	static List getFonts() {
		Map found = fonts;
		if(found != null) {
			return new ArrayList(found.keySet());
		}

		if(!lookingUp) {
			lookingUp = true;
			run("Font list", new Runnable() {
				public void run() {
					Map names = new TreeMap(String.CASE_INSENSITIVE_ORDER);
					try {
						Font[] all = GraphicsEnvironment.getLocalGraphicsEnvironment().getAllFonts();
						for(int i = 0; i < all.length; ++i) {
							String name = nameOf(all[i]);
							if(name.length() > 0 && !names.containsKey(name)) {
								names.put(name, all[i]);
							}
						}
					} finally {
						fonts = names;
					}
				}
			});
		}

		return null;
	}

	/** A computer without usable fonts keeps the Minecraft font. */
	private static void run(String name, final Runnable task) {
		Thread thread = new Thread(name) {
			public void run() {
				try {
					task.run();
				} catch (Throwable error) {
					System.err.println("Custom fonts can't be used: " + error.getClass().getSimpleName());
				}
			}
		};
		thread.setDaemon(true);
		thread.start();
	}
}
