package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;

/** Obsidian Edition: /summon. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). */
public class CommandSummon extends LaterCommand {
	/** These need more than a place, or aren't things of their own. */
	private static final Class[] NEVER = new Class[]{EntityItem.class, EntityXPOrb.class, EntityLeashKnot.class, EntityPainting.class, EntityItemFrame.class, EntityFallingSand.class, EntityFishHook.class, EntityPlayerMP.class};

	public CommandSummon() {
		super("summon");
	}

	private static boolean canSummon(Class var0) {
		for(int var1 = 0; var1 < NEVER.length; ++var1) {
			if(NEVER[var1] == var0) {
				return false;
			}
		}

		return true;
	}

	private static Entity create(Class var0, World var1) {
		try {
			return (Entity)var0.getConstructor(new Class[]{World.class}).newInstance(new Object[]{var1});
		} catch (Exception var3) {
			return null;
		}
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		if(var2.length != 1 && var2.length != 4) {
			throw this.usage();
		} else {
			Class var3 = CommandNames.entity(var2[0]);
			if(!canSummon(var3)) {
				throw new CommandException("%s can\'t be summoned", new Object[]{var2[0]});
			} else {
				ChunkCoordinates var4 = var1.getCommandSenderPosition();
				Entity var5 = var1 instanceof Entity ? (Entity)var1 : null;
				double var6 = var5 != null ? var5.posX : (double)var4.posX + 0.5D;
				double var8 = var5 != null ? var5.boundingBox.minY : (double)var4.posY;
				double var10 = var5 != null ? var5.posZ : (double)var4.posZ + 0.5D;
				if(var2.length == 4) {
					var6 = func_110666_a(var1, var6, var2[1]);
					// unlike x and z, a whole number is the height of the feet and not the middle of a block
					var8 = var2[2].startsWith("~") ? func_110665_a(var1, var8, var2[2], 0, 0) : parseDouble(var1, var2[2]);
					var10 = func_110666_a(var1, var10, var2[3]);
				}

				World var12 = var1.getEntityWorld();
				if(!isLoaded(var12, var6, var10)) {
					throw new CommandException("That place isn\'t loaded", new Object[0]);
				} else {
					if(var3 == EntityLightningBolt.class) {
						var12.addWeatherEffect(new EntityLightningBolt(var12, var6, var8, var10));
					} else {
						if(var12.difficultySetting == 0 && IMob.class.isAssignableFrom(var3)) {
							throw new CommandException("Monsters can\'t stay on Peaceful difficulty", new Object[0]);
						}

						Entity var13 = create(var3, var12);
						if(var13 == null) {
							throw new CommandException("%s can\'t be summoned", new Object[]{var2[0]});
						}

						var13.setLocationAndAngles(var6, var8, var10, var12.s.nextFloat() * 360.0F, 0.0F);
						if(var13 instanceof EntityLiving) {
							((EntityLiving)var13).onSpawnWithEgg((EntityLivingData)null);
						} else if(var13 instanceof EntityTNTPrimed) {
							((EntityTNTPrimed)var13).fuse = 80;
						} else if(var13 instanceof EntityPotion) {
							((EntityPotion)var13).setPotionDamage(0); // water; without anything in it, it would stop the game
						}

						var12.spawnEntityInWorld(var13);
					}

					notifyAdmins(var1, "Summoned %s", new Object[]{CommandNames.nameOf(var3)});
				}
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		if(var2.length > 1) {
			return coordinates(var1, var2, 1);
		} else {
			ArrayList var3 = new ArrayList();

			for(Object var5 : CommandNames.entityNames()) {
				if(canSummon(CommandNames.entity((String)var5))) {
					var3.add(var5);
				}
			}

			return getListOfStringsFromIterableMatchingLastWord(var2, var3);
		}
	}
}
