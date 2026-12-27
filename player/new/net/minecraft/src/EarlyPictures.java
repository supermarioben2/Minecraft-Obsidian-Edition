package net.minecraft.src;

/**
 * Loads the pictures of mobs, menus, weather and effects while a world loads. The game read each of them from disk the
 * first time it was needed, in the middle of a frame: up to 8 ms each with the ordinary pictures, and more with a
 * detailed resource pack.
 *
 * Obsidian Edition: the idea comes from Minecraft Silver Edition's McplusMobPictures (MIT licence, see
 * docs/licences/SILVER.md).
 */
final class EarlyPictures {
	private static final String[] ENTITIES = {
		"arrow", "bat", "beacon_beam", "blaze", "boat", "cat/black", "cat/ocelot", "cat/red", "cat/siamese", "chest/ender", "chest/normal",
		"chest/normal_double", "chest/trapped", "chest/trapped_double", "chicken", "cow/cow", "cow/mooshroom", "creeper/creeper", "creeper/creeper_armor",
		"enchanting_table_book", "end_portal", "endercrystal/endercrystal", "endercrystal/endercrystal_beam", "enderdragon/dragon", "enderdragon/dragon_exploding",
		"enderdragon/dragon_eyes", "enderman/enderman", "enderman/enderman_eyes", "experience_orb", "explosion", "ghast/ghast", "ghast/ghast_shooting",
		"horse/donkey", "horse/horse_skeleton", "horse/horse_zombie", "horse/mule", "iron_golem", "lead_knot", "minecart", "pig/pig", "pig/pig_saddle", "sheep/sheep",
		"sheep/sheep_fur", "sign", "silverfish", "skeleton/skeleton", "skeleton/wither_skeleton", "slime/magmacube", "slime/slime", "snowman", "spider/cave_spider",
		"spider/spider", "spider_eyes", "squid", "steve", "villager/butcher", "villager/farmer", "villager/librarian", "villager/priest", "villager/smith",
		"villager/villager", "witch", "wither/wither", "wither/wither_invulnerable", "wolf/wolf", "wolf/wolf_angry", "wolf/wolf_collar", "wolf/wolf_tame",
		"zombie/zombie", "zombie/zombie_villager", "zombie_pigman"
	};
	private static final String[] OTHERS = {
		"environment/clouds", "environment/end_sky", "environment/moon_phases", "environment/rain", "environment/snow", "environment/sun",
		"gui/achievement/achievement_background", "gui/book", "gui/container/anvil", "gui/container/beacon", "gui/container/brewing_stand",
		"gui/container/crafting_table", "gui/container/creative_inventory/tab_inventory", "gui/container/creative_inventory/tab_item_search",
		"gui/container/creative_inventory/tab_items", "gui/container/creative_inventory/tabs", "gui/container/dispenser", "gui/container/enchanting_table",
		"gui/container/furnace", "gui/container/generic_54", "gui/container/hopper", "gui/container/horse", "gui/container/inventory",
		"gui/container/stats_icons", "gui/container/villager", "gui/icons", "gui/widgets", "map/map_background", "map/map_icons", "misc/enchanted_item_glint",
		"misc/pumpkinblur", "misc/shadow", "misc/underwater", "misc/vignette", "particle/footprint", "particle/particles"
	};
	private static boolean done;

	private EarlyPictures() {
	}

	/** Once per run of the game: pictures stay loaded, and a change of resource pack loads all of them again. */
	static void load(TextureManager var0, World var1) {
		if(!done) {
			done = true;

			for(String var4 : ENTITIES) {
				var0.bindTexture(new ResourceLocation("textures/entity/" + var4 + ".png"));
			}

			for(String var8 : OTHERS) {
				var0.bindTexture(new ResourceLocation("textures/" + var8 + ".png"));
			}

			for(Item var12 : Item.itemsList) {
				if(var12 instanceof ItemArmor) {
					for(int var13 = 1; var13 <= 2; ++var13) {
						var0.bindTexture(RenderBiped.func_110857_a((ItemArmor)var12, var13));
						if(((ItemArmor)var12).getArmorMaterial() == EnumArmorMaterial.CLOTH) {
							var0.bindTexture(RenderBiped.func_110858_a((ItemArmor)var12, var13, "overlay"));
						}
					}
				}
			}

			// The coats of horses, seven colours with five markings each, are put together from two pictures.
			EntityHorse var16 = new EntityHorse(var1);
			Render var17 = RenderManager.instance.getEntityRenderObject(var16);

			for(int var18 = 0; var18 < 35; ++var18) {
				var16.setHorseVariant(var18 % 7 | var18 / 7 << 8);
				var17.getEntityTexture(var16);
			}
		}
	}
}
