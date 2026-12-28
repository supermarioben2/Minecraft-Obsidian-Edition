package net.minecraft.src;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Obsidian Edition: /item replace. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). */
public class CommandItem extends LaterCommand {
	private static final List ARMOUR = Arrays.asList(new String[]{"armor.feet", "armor.legs", "armor.chest", "armor.head"});

	public CommandItem() {
		super("item");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		boolean var3 = var2.length >= 6 && var2[0].equals("replace") && var2[1].equals("entity");
		boolean var4 = var2.length >= 8 && var2[0].equals("replace") && var2[1].equals("block");
		int var5 = var3 ? 3 : 5;
		if(!var3 && !var4 || !var2[var5 + 1].equals("with") || var2.length > var5 + 5) {
			throw this.usage();
		} else {
			String var6 = var2[var5];
			int var7 = CommandNames.item(var2[var5 + 2]);
			ItemStack var8 = null;
			if(var7 > 0) {
				int var9 = var2.length > var5 + 3 ? parseIntBounded(var1, var2[var5 + 3], 1, Item.itemsList[var7].getItemStackLimit()) : 1;
				var8 = new ItemStack(var7, var9, var2.length > var5 + 4 ? parseIntWithMin(var1, var2[var5 + 4], 0) : 0);
			}

			if(var3) {
				this.intoEntities(var1, var2[2], var6, var8);
			} else {
				this.intoBlock(var1, var2, var6, var8);
			}
		}
	}

	private static int slot(String var0, String var1, int var2) {
		if(var0.startsWith(var1)) {
			int var3 = MathHelper.parseIntWithDefault(var0.substring(var1.length()), -1);
			if(var3 < var2) {
				return var3;
			}
		}

		return -1;
	}

	private void intoEntities(ICommandSender var1, String var2, String var3, ItemStack var4) {
		int var5 = ARMOUR.indexOf(var3);
		int var6 = slot(var3, "hotbar.", 9);
		if(var6 < 0) {
			var6 = slot(var3, "inventory.", 27);
			var6 = var6 < 0 ? -1 : var6 + 9;
		}

		boolean var7 = var3.equals("weapon");
		if(var5 < 0 && var6 < 0 && !var7) {
			throw new CommandException("There is no slot called %s", new Object[]{var3});
		} else {
			ArrayList var8 = new ArrayList();

			for(Object var10 : EntitySelector.entities(var1, var2)) {
				ItemStack var11 = var4 == null ? null : var4.copy();
				if(var10 instanceof EntityPlayerMP) {
					EntityPlayerMP var12 = (EntityPlayerMP)var10;
					if(var5 >= 0) {
						var12.inventory.armorInventory[var5] = var11;
					} else {
						var12.inventory.mainInventory[var7 ? var12.inventory.currentItem : var6] = var11;
					}

					var12.inventoryContainer.detectAndSendChanges();
					var8.add(var10);
				} else if(var10 instanceof EntityLiving && var6 < 0) {
					((EntityLiving)var10).setCurrentItemOrArmor(var5 + 1, var11);
					var8.add(var10);
				}
			}

			if(var8.isEmpty()) {
				throw new CommandException("%s has no slot called %s", new Object[]{var2, var3});
			} else {
				notifyAdmins(var1, "Replaced %s of %s", new Object[]{var3, EntitySelector.describe(var8)});
			}
		}
	}

	private void intoBlock(ICommandSender var1, String[] var2, String var3, ItemStack var4) {
		int[] var5 = place(var1, var2, 2);
		World var6 = var1.getEntityWorld();
		if(!isLoaded(var6, (double)var5[0], (double)var5[2])) {
			throw new CommandException("That place isn\'t loaded", new Object[0]);
		} else {
			TileEntity var7 = var6.getBlockTileEntity(var5[0], var5[1], var5[2]);
			if(!(var7 instanceof IInventory)) {
				throw new CommandException("There is no container there", new Object[0]);
			} else {
				IInventory var8 = (IInventory)var7;
				int var9 = slot(var3, "container.", var8.getSizeInventory());
				if(var9 < 0) {
					throw new CommandException("There is no slot called %s; they go from container.0 to container.%s", new Object[]{var3, Integer.valueOf(var8.getSizeInventory() - 1)});
				} else {
					var8.setInventorySlotContents(var9, var4);
					var8.onInventoryChanged();
					notifyAdmins(var1, "Replaced %s of the container", new Object[]{var3});
				}
			}
		}
	}

	private static List slots() {
		ArrayList var0 = new ArrayList();
		var0.add("weapon");
		var0.addAll(ARMOUR);

		int var1;
		for(var1 = 0; var1 < 9; ++var1) {
			var0.add("hotbar." + var1);
		}

		for(var1 = 0; var1 < 27; ++var1) {
			var0.add("inventory." + var1);
		}

		return var0;
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		if(var2.length == 1) {
			return getListOfStringsMatchingLastWord(var2, new String[]{"replace"});
		} else if(var2.length == 2) {
			return getListOfStringsMatchingLastWord(var2, new String[]{"entity", "block"});
		} else {
			boolean var3 = var2[1].equals("entity");
			int var4 = var2.length - (var3 ? 4 : 6);
			return var4 < 0 ? (var3 ? targets(var2) : coordinates(var1, var2, 2)) : (var4 == 0 ? (var3 ? getListOfStringsFromIterableMatchingLastWord(var2, slots()) : this.containerSlots(var1, var2)) : (var4 == 1 ? getListOfStringsMatchingLastWord(var2, new String[]{"with"}) : (var4 == 2 ? getListOfStringsFromIterableMatchingLastWord(var2, CommandNames.itemNames()) : null)));
		}
	}

	private List containerSlots(ICommandSender var1, String[] var2) {
		ArrayList var3 = new ArrayList();

		try {
			int[] var4 = place(var1, var2, 2);
			World var5 = var1.getEntityWorld();
			TileEntity var6 = isLoaded(var5, (double)var4[0], (double)var4[2]) ? var5.getBlockTileEntity(var4[0], var4[1], var4[2]) : null;

			for(int var7 = 0; var6 instanceof IInventory && var7 < ((IInventory)var6).getSizeInventory(); ++var7) {
				var3.add("container." + var7);
			}
		} catch (CommandException var8) {
			// not a place yet
		}

		return getListOfStringsFromIterableMatchingLastWord(var2, var3);
	}
}
