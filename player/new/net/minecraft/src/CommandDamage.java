package net.minecraft.src;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Obsidian Edition: /damage. After Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md). */
public class CommandDamage extends LaterCommand {
	private static final List TYPES = Arrays.asList(new String[]{"generic", "in_fire", "on_fire", "lava", "in_wall", "drown", "fall", "magic", "starve", "wither", "cactus", "out_of_world", "falling_anvil"});
	private static final DamageSource[] SOURCES = new DamageSource[]{DamageSource.generic, DamageSource.inFire, DamageSource.onFire, DamageSource.lava, DamageSource.inWall, DamageSource.drown, DamageSource.fall, DamageSource.magic, DamageSource.starve, DamageSource.wither, DamageSource.cactus, DamageSource.outOfWorld, DamageSource.anvil};

	public CommandDamage() {
		super("damage");
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		int var3 = var2.length == 4 ? 2 : (var2.length == 5 ? 3 : -1);
		if(var2.length < 2 || var2.length > 5 || var3 > 0 && !var2[var3].equals("by")) {
			throw this.usage();
		} else {
			List var4 = EntitySelector.entities(var1, var2[0]);
			float var5 = (float)func_110661_a(var1, var2[1], 0.0D, 3.4028234663852886E38D);
			DamageSource var6 = DamageSource.generic;
			if(var2.length == 3 || var2.length == 5) {
				int var7 = TYPES.indexOf(var2[2]);
				if(var7 < 0) {
					throw new CommandException("There is no damage type called %s", new Object[]{var2[2]});
				}

				var6 = SOURCES[var7];
			}

			if(var3 > 0) {
				Entity var11 = EntitySelector.entity(var1, var2[var3 + 1]);
				if(!(var11 instanceof EntityLivingBase)) {
					throw new CommandException("Only players and mobs can deal damage", new Object[0]);
				}

				var6 = var11 instanceof EntityPlayer ? DamageSource.causePlayerDamage((EntityPlayer)var11) : DamageSource.causeMobDamage((EntityLivingBase)var11);
			}

			ArrayList var12 = new ArrayList();

			for(Object var9 : var4) {
				Entity var10 = (Entity)var9;
				// the dragon only takes damage through its parts
				if(var10 instanceof EntityDragon ? ((EntityDragon)var10).func_82195_e(var6, var5) : var10.attackEntityFrom(var6, var5)) {
					var12.add(var10);
				}
			}

			if(var12.isEmpty()) {
				throw new CommandException("Nothing was hurt. Creative mode protects players, and so does having been hurt a moment ago", new Object[0]);
			} else {
				notifyAdmins(var1, "Dealt %s damage to %s", new Object[]{var2[1], EntitySelector.describe(var12)});
			}
		}
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		return var2.length == 1 || var2.length > 3 && var2[var2.length - 2].equals("by") ? targets(var2) : (var2.length == 3 ? getListOfStringsFromIterableMatchingLastWord(var2, typesAndBy()) : (var2.length == 4 ? getListOfStringsMatchingLastWord(var2, new String[]{"by"}) : null));
	}

	private static List typesAndBy() {
		ArrayList var0 = new ArrayList(TYPES);
		var0.add("by");
		return var0;
	}
}
