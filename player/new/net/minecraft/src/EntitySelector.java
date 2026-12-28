package net.minecraft.src;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Obsidian Edition: what &#64;e (any entity) and &#64;s (whoever runs the command) mean. After McplusCommands and the
 * PlayerSelector changes of Minecraft: Silver Edition, MIT licence (docs/licences/SILVER.md).
 *
 * Arguments: type (type=!pig for all but pigs), name, r and rm (furthest and nearest distance), c (how many; below 0 counts
 * from the furthest) and x, y, z (measure from there). With those only players have (m, l, lm, team, score_...), only
 * players match.
 */
final class EntitySelector {
	/** Up to this distance the entities are looked up by chunk instead of going through the whole world. */
	private static final int NEAR = 64;

	private EntitySelector() {
	}

	/** The entities a name or selector means; may be empty. The nearest come first, unless c is below 0. */
	static List find(ICommandSender var0, String var1) {
		if(!var1.startsWith("@")) {
			ArrayList var2 = new ArrayList(1);
			var2.add(CommandBase.getPlayer(var0, var1));
			return var2;
		} else {
			Map var22 = PlayerSelector.argumentsOf(var1);
			if(var22 == null) {
				throw new CommandException("%s isn't written correctly", new Object[]{var1});
			} else {
				boolean var3 = var1.startsWith("@s");
				if(!var3 && !var1.startsWith("@e")) {
					EntityPlayerMP[] var23 = PlayerSelector.matchPlayers(var0, var1);
					return var23 == null ? new ArrayList() : new ArrayList(Arrays.asList(var23));
				} else {
					ChunkCoordinates var4 = var0.getCommandSenderPosition();
					Entity var5 = var0 instanceof Entity ? (Entity)var0 : null;
					double var6 = var22.containsKey("x") ? (double)number(var22, "x", var4.posX) + 0.5D : (var5 != null ? var5.posX : (double)var4.posX + 0.5D);
					double var8 = var22.containsKey("y") ? (double)number(var22, "y", var4.posY) : (var5 != null ? var5.posY : (double)var4.posY);
					double var10 = var22.containsKey("z") ? (double)number(var22, "z", var4.posZ) + 0.5D : (var5 != null ? var5.posZ : (double)var4.posZ + 0.5D);
					int var12 = Math.max(0, number(var22, "r", 0));
					int var13 = Math.max(0, number(var22, "rm", 0));
					int var14 = number(var22, "c", 0);
					String var15 = (String)var22.get("type");
					boolean var16 = var15 != null && var15.startsWith("!");
					Class var17 = var15 == null ? null : CommandNames.entity(var16 ? var15.substring(1) : var15);
					String var18 = (String)var22.get("name");
					boolean var19 = var18 != null && var18.startsWith("!");
					if(var19) {
						var18 = var18.substring(1);
					}

					ArrayList var20 = new ArrayList();
					List var21 = candidates(var0, var1, var22, var3 ? var5 : null, var3, var6, var8, var10, var12, var17 == EntityPlayerMP.class && !var16);

					for(int var24 = 0; var24 < var21.size(); ++var24) {
						Entity var25 = (Entity)var21.get(var24);
						if(!var25.isDead && !(var25 instanceof EntityDragonPart) && (var17 == null || var25.getClass() == var17 != var16)) {
							double var26 = var25.getDistanceSq(var6, var8, var10);
							if((var12 == 0 || var26 <= (double)var12 * (double)var12) && (var13 == 0 || var26 >= (double)var13 * (double)var13) && (var18 == null || var18.equalsIgnoreCase(var25.getEntityName().replace(' ', '_')) != var19)) {
								var20.add(new Found(var25, var26));
							}
						}
					}

					return nearest(var20, var14);
				}
			}
		}
	}

	private static List candidates(ICommandSender var0, String var1, Map var2, Entity var3, boolean var4, double var5, double var7, double var9, int var11, boolean var12) {
		if(var4) {
			return var3 == null ? Collections.emptyList() : Collections.singletonList(var3);
		} else {
			World var13 = var0.getEntityWorld();
			boolean var14 = false;

			for(Object var16 : var2.keySet()) {
				var14 |= "m".equals(var16) || "l".equals(var16) || "lm".equals(var16) || "team".equals(var16) || ((String)var16).startsWith("score_");
			}

			if(var14) {
				// the rest is checked here again, and how many must be counted after that
				EntityPlayerMP[] var17 = PlayerSelector.matchPlayers(var0, "@a" + var1.substring(2).replaceAll("(^\\[|,)(c|r|rm|name)=[^,\\]]*", "$1"));
				ArrayList var18 = new ArrayList();

				for(int var19 = 0; var17 != null && var19 < var17.length; ++var19) {
					if(var17[var19].worldObj == var13) {
						var18.add(var17[var19]);
					}
				}

				return var18;
			} else if(var12) {
				return var13.h;
			} else if(var11 > 0 && var11 <= NEAR) {
				double var20 = (double)var11;
				return var13.getEntitiesWithinAABBExcludingEntity((Entity)null, AxisAlignedBB.getBoundingBox(var5 - var20, var7 - var20 - 1.0D, var9 - var20, var5 + var20, var7 + var20 + 1.0D, var9 + var20));
			} else {
				return var13.e;
			}
		}
	}

	private static List nearest(ArrayList var0, final int var1) {
		ArrayList var2 = new ArrayList(var1 == 0 ? var0.size() : Math.min(var0.size(), Math.abs(var1)));
		Comparator var3 = new Comparator() {
			public int compare(Object var1x, Object var2x) {
				int var3 = Double.compare(((Found)var1x).distance, ((Found)var2x).distance);
				return var1 < 0 ? -var3 : var3;
			}
		};
		if(var1 == 1 || var1 == -1) {
			if(!var0.isEmpty()) {
				var2.add(((Found)Collections.min(var0, var3)).entity);
			}
		} else {
			Collections.sort(var0, var3);

			for(int var4 = 0; var4 < var0.size() && (var1 == 0 || var4 < Math.abs(var1)); ++var4) {
				var2.add(((Found)var0.get(var4)).entity);
			}
		}

		return var2;
	}

	private static int number(Map var0, String var1, int var2) {
		return var0.containsKey(var1) ? MathHelper.parseIntWithDefault((String)var0.get(var1), var2) : var2;
	}

	/** The players among what a selector means. */
	static EntityPlayerMP[] players(ICommandSender var0, String var1) {
		ArrayList var2 = new ArrayList();

		for(Object var4 : find(var0, var1)) {
			if(var4 instanceof EntityPlayerMP) {
				var2.add(var4);
			}
		}

		return (EntityPlayerMP[])var2.toArray(new EntityPlayerMP[0]);
	}

	/** As find, but matching nothing is an error. */
	static List entities(ICommandSender var0, String var1) {
		List var2 = find(var0, var1);
		if(var2.isEmpty()) {
			throw new CommandException("Nothing matches %s", new Object[]{var1});
		} else {
			return var2;
		}
	}

	static Entity entity(ICommandSender var0, String var1) {
		List var2 = entities(var0, var1);
		if(var2.size() > 1) {
			throw new CommandException("%s matches more than one; add c=1 for the nearest", new Object[]{var1});
		} else {
			return (Entity)var2.get(0);
		}
	}

	/** What to call them in an answer: the name of one, or how many. */
	static String describe(List var0) {
		return var0.size() == 1 ? ((Entity)var0.get(0)).getEntityName() : var0.size() + " entities";
	}

	private static final class Found {
		final Entity entity;
		final double distance;

		Found(Entity var1, double var2) {
			this.entity = var1;
			this.distance = var2;
		}
	}
}
