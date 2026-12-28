package net.minecraft.src;

import java.util.List;

/** Obsidian Edition: /clone, as in later versions. */
public class CommandClone extends LaterCommand {
	private static final String[] MODES = new String[]{"replace", "masked", "normal", "force", "move", "strict"};

	public CommandClone() {
		super("clone");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length < 9 || var2.length > 12) {
			throw this.usage();
		} else {
			int[] var3 = place(var1, var2, 0);
			int[] var4 = place(var1, var2, 3);
			int[] var5 = place(var1, var2, 6);
			boolean var6 = false;
			boolean var7 = false;
			boolean var8 = false;
			boolean var9 = false;

			for(int var10 = 9; var10 < var2.length; ++var10) {
				String var11 = var2[var10];
				if(var11.equals("masked")) {
					var6 = true;
				} else if(var11.equals("force")) {
					var7 = true;
				} else if(var11.equals("move")) {
					var8 = true;
				} else if(var11.equals("strict")) {
					var9 = true;
				} else if(!var11.equals("replace") && !var11.equals("normal")) {
					throw this.usage();
				}
			}

			BlockPlacer var33 = new BlockPlacer(var1, var9);
			World var34 = var33.world;
			int var12 = BlockPlacer.check(var34, var3, var4);
			int var13 = var4[0] - var3[0] + 1;
			int var14 = var4[1] - var3[1] + 1;
			int var15 = var4[2] - var3[2] + 1;
			int[] var16 = new int[]{var5[0] + var13 - 1, var5[1] + var14 - 1, var5[2] + var15 - 1};
			if(var16[1] > 255) {
				throw new CommandException("The height must be between 0 and 255", new Object[0]);
			} else {
				BlockPlacer.check(var34, var5, var16);
				if(!var7 && !var8 && var5[0] <= var4[0] && var16[0] >= var3[0] && var5[1] <= var4[1] && var16[1] >= var3[1] && var5[2] <= var4[2] && var16[2] >= var3[2]) {
					throw new CommandException("The copy would cover the original; add force or move to allow that", new Object[0]);
				} else {
					short[] var17 = new short[var12];
					byte[] var18 = new byte[var12];
					NBTTagCompound[] var19 = new NBTTagCompound[var12];

					int var20;
					for(var20 = 0; var20 < var12; ++var20) {
						int var21 = var3[0] + var20 % var13;
						int var22 = var3[1] + var20 / var13 / var15;
						int var23 = var3[2] + var20 / var13 % var15;
						var17[var20] = (short)var34.getBlockId(var21, var22, var23);
						var18[var20] = (byte)var34.getBlockMetadata(var21, var22, var23);
						TileEntity var24 = Block.blocksList[var17[var20]] instanceof ITileEntityProvider ? var34.getBlockTileEntity(var21, var22, var23) : null;
						if(var24 != null) {
							var19[var20] = new NBTTagCompound();
							var24.writeToNBT(var19[var20]);
						}
					}

					if(var8) {
						// without telling the blocks, so torches don't drop off what moves with them
						BlockPlacer var35 = new BlockPlacer(var1, true);

						for(var20 = 0; var20 < var12; ++var20) {
							if(var17[var20] != 0) {
								var35.place(var3[0] + var20 % var13, var3[1] + var20 / var13 / var15, var3[2] + var20 / var13 % var15, 0, 0);
							}
						}
					}

					boolean[] var36 = new boolean[var12];
					int var37 = 0;

					// full blocks first, then what may stand on them or hang from them
					for(int var38 = 0; var38 < 2; ++var38) {
						for(var20 = 0; var20 < var12; ++var20) {
							boolean var25 = var17[var20] == 0 || Block.blocksList[var17[var20]].isOpaqueCube();
							if(var25 == (var38 == 0) && (!var6 || var17[var20] != 0)) {
								int var26 = var5[0] + var20 % var13;
								int var27 = var5[1] + var20 / var13 / var15;
								int var28 = var5[2] + var20 / var13 % var15;
								boolean var29 = var33.place(var26, var27, var28, var17[var20], var18[var20]);
								if(var34.getBlockMetadata(var26, var27, var28) != var18[var20] && var34.getBlockId(var26, var27, var28) == var17[var20]) {
									var34.setBlockMetadata(var26, var27, var28, var18[var20], 2); // some turn themselves when placed
								}

								if(var19[var20] != null) {
									TileEntity var30 = var34.getBlockTileEntity(var26, var27, var28);
									if(var30 != null) {
										NBTTagCompound var31 = var19[var20];
										var31.setInteger("x", var26);
										var31.setInteger("y", var27);
										var31.setInteger("z", var28);
										var30.readFromNBT(var31);
										var30.onInventoryChanged();
										var34.markBlockForUpdate(var26, var27, var28);
										var29 = true;
									}
								}

								if(var29) {
									var36[var20] = true;
									++var37;
								}
							}
						}
					}

					if(var37 == 0 && !var8) {
						throw new CommandException("No blocks were changed", new Object[0]);
					} else {
						for(var20 = 0; var20 < var12 && !var9; ++var20) {
							if(var8 && var17[var20] != 0) {
								var33.tellNeighbours(var3[0] + var20 % var13, var3[1] + var20 / var13 / var15, var3[2] + var20 / var13 % var15);
							}

							if(var36[var20]) {
								var33.tellNeighbours(var5[0] + var20 % var13, var5[1] + var20 / var13 / var15, var5[2] + var20 / var13 % var15);
							}
						}

						notifyAdmins(var1, var8 ? "Moved %s blocks" : "Copied %s blocks", new Object[]{Integer.valueOf(var37)});
					}
				}
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length <= 9 ? coordinates(var1, var2, (var2.length - 1) / 3 * 3) : (var2.length <= 12 ? getListOfStringsMatchingLastWord(var2, MODES) : null);
	}
}
