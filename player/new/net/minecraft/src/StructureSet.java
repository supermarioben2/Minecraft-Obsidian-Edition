package net.minecraft.src;

/** Obsidian Edition: which structures a world gets, chosen when it is made (GuiCreateWorld). */
public enum StructureSet {
	/** None at all. */
	OFF(false, false),
	/** Beta 1.7.3 had only dungeons. */
	BETA(true, false),
	/** Everything 1.6.4 has. */
	FULL(true, true),
	/** What "off" is in 1.6.4 itself, for worlds made before there was a choice: only the large structures of the Overworld are missing. */
	OLD_OFF(true, true);

	final boolean dungeons;
	/** Nether fortresses and desert wells, which 1.6.4 makes even when structures are off. */
	final boolean fortresses;

	private StructureSet(boolean dungeons, boolean fortresses) {
		this.dungeons = dungeons;
		this.fortresses = fortresses;
	}

	/** Reads it from a saved world. The original's own tag comes first, as other programs only know that one. */
	static StructureSet read(NBTTagCompound world) {
		if(!world.hasKey("MapFeatures") || world.getBoolean("MapFeatures")) {
			return FULL;
		}

		String name = world.getString("StructureSet");
		return name.equals("off") ? OFF : (name.equals("beta") ? BETA : OLD_OFF);
	}

	void write(NBTTagCompound world) {
		world.setBoolean("MapFeatures", this == FULL);
		if(this == OFF || this == BETA) {
			world.setString("StructureSet", this == OFF ? "off" : "beta");
		}

	}
}
