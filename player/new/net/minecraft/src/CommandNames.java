package net.minecraft.src;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Obsidian Edition: names for blocks, items and entities in commands. They are the ones of Minecraft 1.7 and later
 * (diamond_sword, magma_cube), since 1.6.4 only has numbers and a mixture of its own ("LavaSlime", "Ozelot"). Numbers and
 * the names of 1.6.4 work too.
 */
final class CommandNames {
	/** By number from 0; the numbers 160 to 169 have no block in 1.6.4. */
	private static final String BLOCKS = "air stone grass dirt cobblestone planks sapling bedrock flowing_water water flowing_lava lava sand gravel gold_ore iron_ore coal_ore log leaves sponge "
		+ "glass lapis_ore lapis_block dispenser sandstone noteblock bed golden_rail detector_rail sticky_piston web tallgrass deadbush piston piston_head wool piston_extension yellow_flower red_flower brown_mushroom "
		+ "red_mushroom gold_block iron_block double_stone_slab stone_slab brick_block tnt bookshelf mossy_cobblestone obsidian torch fire mob_spawner oak_stairs chest redstone_wire diamond_ore diamond_block crafting_table wheat "
		+ "farmland furnace lit_furnace standing_sign wooden_door ladder rail stone_stairs wall_sign lever stone_pressure_plate iron_door wooden_pressure_plate redstone_ore lit_redstone_ore unlit_redstone_torch redstone_torch stone_button snow_layer ice "
		+ "snow cactus clay reeds jukebox fence pumpkin netherrack soul_sand glowstone portal lit_pumpkin cake unpowered_repeater powered_repeater locked_chest trapdoor monster_egg stonebrick brown_mushroom_block "
		+ "red_mushroom_block iron_bars glass_pane melon_block pumpkin_stem melon_stem vine fence_gate brick_stairs stone_brick_stairs mycelium waterlily nether_brick nether_brick_fence nether_brick_stairs nether_wart enchanting_table brewing_stand cauldron end_portal "
		+ "end_portal_frame end_stone dragon_egg redstone_lamp lit_redstone_lamp double_wooden_slab wooden_slab cocoa sandstone_stairs emerald_ore ender_chest tripwire_hook tripwire emerald_block spruce_stairs birch_stairs jungle_stairs command_block beacon cobblestone_wall "
		+ "flower_pot carrots potatoes wooden_button skull anvil trapped_chest light_weighted_pressure_plate heavy_weighted_pressure_plate unpowered_comparator powered_comparator daylight_detector redstone_block quartz_ore hopper quartz_block quartz_stairs activator_rail dropper stained_hardened_clay "
		+ "- - - - - - - - - - hay_block carpet hardened_clay coal_block";
	/** By number from 256. */
	private static final String ITEMS = "iron_shovel iron_pickaxe iron_axe flint_and_steel apple bow arrow coal diamond iron_ingot gold_ingot iron_sword wooden_sword wooden_shovel wooden_pickaxe wooden_axe stone_sword stone_shovel stone_pickaxe stone_axe "
		+ "diamond_sword diamond_shovel diamond_pickaxe diamond_axe stick bowl mushroom_stew golden_sword golden_shovel golden_pickaxe golden_axe string feather gunpowder wooden_hoe stone_hoe iron_hoe diamond_hoe golden_hoe wheat_seeds "
		+ "wheat bread leather_helmet leather_chestplate leather_leggings leather_boots chainmail_helmet chainmail_chestplate chainmail_leggings chainmail_boots iron_helmet iron_chestplate iron_leggings iron_boots diamond_helmet diamond_chestplate diamond_leggings diamond_boots "
		+ "golden_helmet golden_chestplate golden_leggings golden_boots flint porkchop cooked_porkchop painting golden_apple sign wooden_door bucket water_bucket lava_bucket minecart saddle iron_door redstone snowball boat leather milk_bucket "
		+ "brick clay_ball reeds paper book slime_ball chest_minecart furnace_minecart egg compass fishing_rod clock glowstone_dust fish cooked_fish dye bone sugar cake bed "
		+ "repeater cookie filled_map shears melon pumpkin_seeds melon_seeds beef cooked_beef chicken cooked_chicken rotten_flesh ender_pearl blaze_rod ghast_tear gold_nugget nether_wart potion glass_bottle spider_eye "
		+ "fermented_spider_eye blaze_powder magma_cream brewing_stand cauldron ender_eye speckled_melon spawn_egg experience_bottle fire_charge writable_book written_book emerald item_frame flower_pot carrot potato baked_potato poisonous_potato map "
		+ "golden_carrot skull carrot_on_a_stick nether_star pumpkin_pie fireworks firework_charge enchanted_book comparator netherbrick quartz tnt_minecart hopper_minecart - - - - - - - - iron_horse_armor golden_horse_armor diamond_horse_armor lead name_tag";
	/** By number from 2256. */
	private static final String RECORDS = "record_13 record_cat record_blocks record_chirp record_far record_mall record_mellohi record_stal record_strad record_ward record_11 record_wait";
	/** Name in later versions, then the name in EntityList; the others are the same but for capitals. */
	private static final String[] ENTITIES = new String[]{"xp_orb", "XPOrb", "leash_knot", "LeashKnot", "small_fireball", "SmallFireball", "ender_pearl", "ThrownEnderpearl", "eye_of_ender", "EyeOfEnderSignal", "potion", "ThrownPotion", "xp_bottle", "ThrownExpBottle", "item_frame", "ItemFrame", "wither_skull", "WitherSkull", "tnt", "PrimedTnt", "falling_block", "FallingSand", "fireworks_rocket", "FireworksRocketEntity", "minecart", "MinecartRideable", "chest_minecart", "MinecartChest", "furnace_minecart", "MinecartFurnace", "tnt_minecart", "MinecartTNT", "hopper_minecart", "MinecartHopper", "spawner_minecart", "MinecartSpawner", "zombie_pigman", "PigZombie", "cave_spider", "CaveSpider", "magma_cube", "LavaSlime", "ender_dragon", "EnderDragon", "wither", "WitherBoss", "mooshroom", "MushroomCow", "snow_golem", "SnowMan", "ocelot", "Ozelot", "iron_golem", "VillagerGolem", "horse", "EntityHorse", "ender_crystal", "EnderCrystal"};
	private static Map blocks;
	private static Map items;
	private static Map entities;
	private static Map entityNames;

	private CommandNames() {
	}

	private static void add(Map var0, String var1, int var2) {
		String[] var3 = var1.split(" ");

		for(int var4 = 0; var4 < var3.length; ++var4) {
			int var5 = var2 + var4;
			if(!"-".equals(var3[var4]) && (var5 == 0 || (var0 == blocks ? var5 < Block.blocksList.length && Block.blocksList[var5] != null : Item.itemsList[var5] != null))) {
				var0.put(var3[var4], Integer.valueOf(var5));
			}
		}
	}

	private static synchronized void load() {
		if(entityNames == null) {
			blocks = new LinkedHashMap();
			add(blocks, BLOCKS, 0);
			items = new LinkedHashMap();
			add(items, BLOCKS, 0); // the items after them take the names both have, such as cake
			add(items, ITEMS, 256);
			add(items, RECORDS, 2256);
			HashMap var0 = new HashMap();

			for(int var1 = 0; var1 < ENTITIES.length; var1 += 2) {
				var0.put(ENTITIES[var1 + 1], ENTITIES[var1]);
			}

			entities = new LinkedHashMap();
			HashMap var7 = new HashMap();

			for(int var2 = 0; var2 <= 200; ++var2) {
				String var3 = EntityList.getStringFromID(var2);
				// "Mob" and "Monster" are only the beginnings of others
				if(var3 != null && var2 != 48 && var2 != 49) {
					String var4 = (String)var0.get(var3);
					if(var4 == null) {
						var4 = var3.toLowerCase(Locale.ROOT);
					}

					entities.put(var4, EntityList.getClassFromID(var2));
					var7.put(EntityList.getClassFromID(var2), var4);
				}
			}

			entities.put("lightning_bolt", EntityLightningBolt.class);
			entities.put("player", EntityPlayerMP.class);
			entities.put("fishing_bobber", EntityFishHook.class);
			var7.put(EntityLightningBolt.class, "lightning_bolt");
			var7.put(EntityPlayerMP.class, "player");
			var7.put(EntityFishHook.class, "fishing_bobber");
			entityNames = var7;
		}
	}

	private static String plain(String var0) {
		var0 = var0.toLowerCase(Locale.ROOT);
		return var0.startsWith("minecraft:") ? var0.substring(10) : var0;
	}

	private static int number(Map var0, String var1, String var2) {
		Integer var3 = (Integer)var0.get(plain(var1));
		if(var3 != null) {
			return var3.intValue();
		} else {
			try {
				int var4 = Integer.parseInt(var1);
				if(var4 == 0 || var4 > 0 && (var0 == blocks ? var4 < Block.blocksList.length && Block.blocksList[var4] != null : var4 < Item.itemsList.length && Item.itemsList[var4] != null)) {
					return var4;
				}
			} catch (NumberFormatException var5) {
			}

			throw new CommandException("There is no " + var2 + " called %s", new Object[]{var1});
		}
	}

	/** The number of a block; air is 0. */
	static int block(String var0) {
		load();
		return number(blocks, var0, "block");
	}

	/** The number of an item; air is 0. */
	static int item(String var0) {
		load();
		return number(items, var0, "item");
	}

	/** The kind of entity with this name, of later versions or of 1.6.4. */
	static Class entity(String var0) {
		load();
		Class var1 = (Class)entities.get(plain(var0));
		if(var1 == null) {
			for(int var2 = 0; var2 <= 200 && var1 == null; ++var2) {
				if(var0.equalsIgnoreCase(EntityList.getStringFromID(var2))) {
					var1 = EntityList.getClassFromID(var2);
				}
			}

			if(var1 == null) {
				throw new CommandException("There is no entity called %s", new Object[]{var0});
			}
		}

		return var1;
	}

	static String nameOf(Class var0) {
		load();
		return (String)entityNames.get(var0);
	}

	static Collection blockNames() {
		load();
		return blocks.keySet();
	}

	static Collection itemNames() {
		load();
		return items.keySet();
	}

	static List entityNames() {
		load();
		return new ArrayList(entities.keySet());
	}
}
