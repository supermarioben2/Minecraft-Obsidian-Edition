package net.minecraft.src;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Obsidian Edition: /locate. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). */
public class CommandLocate extends LaterCommand {
	private static final String[] NAMES = new String[]{"village", "stronghold", "temple", "desert_temple", "jungle_temple", "witch_hut", "mineshaft", "fortress"};
	/** The name each has in the saved world. */
	private static final String[] KINDS = new String[]{"Village", "Stronghold", "Temple", "Temple", "Temple", "Temple", "Mineshaft", "Fortress"};
	/** Not a structure but a shape of the land. */
	private static final String MONOLITH = "monolith";
	private static final String[] SUGGESTIONS = Arrays.copyOf(NAMES, NAMES.length + 1);
	/** How far to look, in chunks. */
	private static final int RANGE = 1000;
	private static final Pattern PLACE = Pattern.compile("\\[(-?\\d+), (~|\\d+), (-?\\d+)\\]");

	static {
		SUGGESTIONS[NAMES.length] = MONOLITH;
	}

	public CommandLocate() {
		super("locate");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length != 1) {
			throw this.usage();
		} else {
			if(MONOLITH.equalsIgnoreCase(var2[0])) {
				this.monolith(var1);
				return;
			}

			int var3 = 0;

			while(!NAMES[var3].equalsIgnoreCase(var2[0])) {
				++var3;
				if(var3 == NAMES.length) {
					throw new CommandException("There is no structure called %s", new Object[]{var2[0]});
				}
			}

			World var4 = var1.getEntityWorld();
			MapGenStructure var5 = null;

			for(Object var7 : ((WorldServer)var4).theChunkProviderServer.structures()) {
				if(((MapGenStructure)var7).func_143025_a().equals(KINDS[var3])) {
					var5 = (MapGenStructure)var7;
				}
			}

			if(var5 == null || !var4.getWorldInfo().isMapFeaturesEnabled() && !"Fortress".equals(KINDS[var3])) {
				throw new CommandException("This dimension has no structure called %s", new Object[]{NAMES[var3]});
			} else {
				ChunkCoordinates var9 = var1.getCommandSenderPosition();
				Class var10 = var3 == 3 ? ComponentScatteredFeatureDesertPyramid.class : (var3 == 4 ? ComponentScatteredFeatureJunglePyramid.class : (var3 == 5 ? ComponentScatteredFeatureSwampHut.class : null));
				StructureStart var11 = var5.findNearest(var4, var9.posX, var9.posZ, RANGE, var10);
				if(var11 == null) {
					throw new CommandException("There is no %s nearby", new Object[]{NAMES[var3]});
				} else {
					ChunkPosition var8 = ((StructureComponent)var11.getComponents().get(0)).getCenter();
					// the height of a village or temple is only known once the land is there
					answer(var1, NAMES[var3], var8.x, "Village".equals(KINDS[var3]) || "Temple".equals(KINDS[var3]) ? "~" : "" + var8.y, var8.z, var9);
				}
			}
		}
	}

	/** The answer leads to its top, which is as high as that land goes. */
	private void monolith(ICommandSender var1) {
		World var2 = var1.getEntityWorld();
		WorldChunkManager var3 = var2.getWorldChunkManager();
		if(var2.provider.dimensionId != 0 || !(var3 instanceof BetaBiomes) || ((BetaBiomes)var3).alpha == null) {
			throw new CommandException("Monoliths are only in Alpha 1.1.2 worlds", new Object[0]);
		}

		ChunkCoordinates var4 = var1.getCommandSenderPosition();
		int[] var5 = ((BetaBiomes)var3).land.nearestMonolith(var4.posX, var4.posZ);
		if(var5 == null) {
			throw new CommandException("There is no %s nearby", new Object[]{MONOLITH});
		}

		answer(var1, MONOLITH, var5[0], "129", var5[1], var4);
	}

	/** Tells where something is; clicking the place types the command that goes there. */
	static void answer(ICommandSender var0, String var1, int var2, String var3, int var4, ChunkCoordinates var5) {
		double var6 = (double)(var2 - var5.posX);
		double var8 = (double)(var4 - var5.posZ);
		answer(var0, "The nearest " + var1 + " is at \u00a7a[" + var2 + ", " + var3 + ", " + var4 + "]\u00a7r (" + (int)Math.sqrt(var6 * var6 + var8 * var8) + " blocks away)");
	}

	/** The command for the place that was clicked in a line of chat, or null. */
	static String clicked(FontRenderer var0, String var1, int var2) {
		Matcher var3 = PLACE.matcher(var1);

		while(var3.find()) {
			if(var2 >= var0.getStringWidth(var1.substring(0, var3.start())) && var2 <= var0.getStringWidth(var1.substring(0, var3.end()))) {
				return "/tp " + var3.group(1) + " " + var3.group(2) + " " + var3.group(3);
			}
		}

		return null;
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length == 1 ? getListOfStringsMatchingLastWord(var2, SUGGESTIONS) : null;
	}
}
