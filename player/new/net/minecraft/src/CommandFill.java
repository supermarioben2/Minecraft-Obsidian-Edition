package net.minecraft.src;

import java.util.Arrays;
import java.util.List;

/** Obsidian Edition: /fill, as in later versions. */
public class CommandFill extends LaterCommand {
	private static final String[] MODES = new String[]{"replace", "keep", "outline", "hollow", "destroy", "strict"};

	public CommandFill() {
		super("fill");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length < 7) {
			throw this.usage();
		} else {
			int[] var3 = place(var1, var2, 0);
			int[] var4 = place(var1, var2, 3);
			int var5 = CommandNames.block(var2[6]);
			int var6 = BlockPlacer.isNumber(var2, 7) ? BlockPlacer.data(var1, var2[7]) : 0;
			int var7 = BlockPlacer.isNumber(var2, 7) ? 8 : 7;
			String var8 = var2.length > var7 ? var2[var7] : "replace";
			int var9 = -1;
			int var10 = -1;
			if(!Arrays.asList(MODES).contains(var8) || var2.length > var7 + (var8.equals("replace") ? 3 : 1)) {
				throw this.usage();
			} else {
				if(var2.length > var7 + 1) {
					var9 = CommandNames.block(var2[var7 + 1]);
				}

				if(var2.length > var7 + 2) {
					var10 = BlockPlacer.data(var1, var2[var7 + 2]);
				}

				BlockPlacer var11 = new BlockPlacer(var1, var8.equals("strict"));
				World var12 = var11.world;
				int[] var13 = new int[BlockPlacer.check(var12, var3, var4)];
				int var14 = 0;
				boolean var15 = var8.equals("keep");
				boolean var16 = var8.equals("hollow");
				boolean var17 = var8.equals("outline");
				boolean var18 = var8.equals("destroy");
				int var19 = var4[0] - var3[0] + 1;
				int var20 = var4[2] - var3[2] + 1;

				for(int var21 = 0; var21 < var13.length; ++var21) {
					int var22 = var3[0] + var21 % var19;
					int var23 = var3[2] + var21 / var19 % var20;
					int var24 = var3[1] + var21 / var19 / var20;
					boolean var25 = (var16 || var17) && var22 != var3[0] && var22 != var4[0] && var23 != var3[2] && var23 != var4[2] && var24 != var3[1] && var24 != var4[1];
					if(!var25 || var16) {
						if(var15 || var9 >= 0) {
							int var26 = var12.getBlockId(var22, var24, var23);
							if(var15 && var26 != 0 || var9 >= 0 && (var26 != var9 || var10 >= 0 && var12.getBlockMetadata(var22, var24, var23) != var10)) {
								continue;
							}
						}

						boolean var28 = false;
						if(var18) {
							int var27 = var12.getBlockId(var22, var24, var23);
							if(var27 > 0) {
								Block.blocksList[var27].dropBlockAsItem(var12, var22, var24, var23, var12.getBlockMetadata(var22, var24, var23), 0);
								var28 = var12.setBlock(var22, var24, var23, 0, 0, 2);
							}
						}

						if(var11.place(var22, var24, var23, var25 ? 0 : var5, var25 ? 0 : var6) || var28) {
							var13[var14++] = var21;
						}
					}
				}

				if(var14 == 0) {
					throw new CommandException("No blocks were changed", new Object[0]);
				} else {
					// all of them are there now, so nothing falls or pops off because its support comes later
					for(int var29 = 0; var29 < var14 && !var11.strict; ++var29) {
						int var30 = var13[var29];
						var11.tellNeighbours(var3[0] + var30 % var19, var3[1] + var30 / var19 / var20, var3[2] + var30 / var19 % var20);
					}

					notifyAdmins(var1, "Changed %s blocks", new Object[]{Integer.valueOf(var14)});
				}
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		if(var2.length <= 6) {
			return coordinates(var1, var2, var2.length <= 3 ? 0 : 3);
		} else if(var2.length == 7 || var2.length > 8 && var2[var2.length - 2].equals("replace")) {
			return BlockPlacer.blocks(var2);
		} else {
			return BlockPlacer.modes(var2, 7, MODES);
		}
	}
}
