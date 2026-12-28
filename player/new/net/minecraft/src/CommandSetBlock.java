package net.minecraft.src;

import java.util.List;

/** Obsidian Edition: /setblock, as in later versions. */
public class CommandSetBlock extends LaterCommand {
	private static final String[] MODES = new String[]{"replace", "keep", "destroy", "strict"};

	public CommandSetBlock() {
		super("setblock");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length < 4 || var2.length > 6) {
			throw this.usage();
		} else {
			int[] var3 = place(var1, var2, 0);
			int var4 = CommandNames.block(var2[3]);
			int var5 = BlockPlacer.isNumber(var2, 4) ? BlockPlacer.data(var1, var2[4]) : 0;
			int var6 = BlockPlacer.isNumber(var2, 4) ? 5 : 4;
			String var7 = var2.length > var6 ? var2[var6] : "replace";
			if(var2.length > var6 + 1 || !java.util.Arrays.asList(MODES).contains(var7)) {
				throw this.usage();
			} else {
				BlockPlacer var8 = new BlockPlacer(var1, var7.equals("strict"));
				BlockPlacer.check(var8.world, var3, (int[])var3.clone());
				if(var7.equals("keep") && !var8.world.isAirBlock(var3[0], var3[1], var3[2])) {
					throw new CommandException("There is a block there already", new Object[0]);
				} else {
					boolean var9 = var7.equals("destroy") && var8.world.destroyBlock(var3[0], var3[1], var3[2], true);
					if(!var8.place(var3[0], var3[1], var3[2], var4, var5) && !var9) {
						throw new CommandException("That block is there already", new Object[0]);
					} else {
						if(!var8.strict) {
							var8.tellNeighbours(var3[0], var3[1], var3[2]);
						}

						notifyAdmins(var1, "Changed the block at %s, %s, %s", new Object[]{Integer.valueOf(var3[0]), Integer.valueOf(var3[1]), Integer.valueOf(var3[2])});
					}
				}
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length <= 3 ? coordinates(var1, var2, 0) : (var2.length == 4 ? BlockPlacer.blocks(var2) : BlockPlacer.modes(var2, 4, MODES));
	}
}
