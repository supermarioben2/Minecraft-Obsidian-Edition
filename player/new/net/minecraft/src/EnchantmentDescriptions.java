package net.minecraft.src;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Obsidian Edition: tells below the name of each enchantment what it does, on enchanted books and gear. With many
 * enchantments, only while Shift is held. After the mod Enchantment Descriptions by Darkhax; the code and texts are ours
 * (docs/licences/MENUS.md).
 */
final class EnchantmentDescriptions {
	/** With more enchantments than this, Shift must be held. */
	static final int MOST_WITHOUT_SHIFT = 3;
	private static final int WIDTH = 170;

	private EnchantmentDescriptions() {
	}

	static String get(Enchantment enchantment) {
		// by number, as in Enchantment
		switch(enchantment.effectId) {
		case 0: return "Reduces damage from most sources.";
		case 1: return "Reduces fire damage, and you burn for less time.";
		case 2: return "Reduces damage from falls and ender pearls.";
		case 3: return "Reduces damage and knockback from explosions.";
		case 4: return "Reduces damage from arrows and fireballs.";
		case 5: return "Lets you breathe longer and see further under water.";
		case 6: return "Lets you mine under water as fast as on land.";
		case 7: return "Sometimes hurts attackers, but the armour wears out faster.";
		case 16: return "Deals more damage to everything.";
		case 17: return "Deals more damage to the undead, such as zombies.";
		case 18: return "Deals more damage to spiders and silverfish.";
		case 19: return "Knocks enemies further back.";
		case 20: return "Sets enemies on fire.";
		case 21: return "Mobs drop more items, and rare ones more often.";
		case 32: return "Mines faster.";
		case 33: return "Blocks drop as they are, such as glass, ice and ores.";
		case 34: return "Makes the item last longer.";
		case 35: return "Some blocks drop more, such as coal and diamond ore.";
		case 48: return "Arrows deal more damage.";
		case 49: return "Arrows knock enemies further back.";
		case 50: return "Arrows set enemies on fire.";
		case 51: return "Shooting uses up no arrows, but you need at least one.";
		default: return null;
		}
	}

	/** Adds the descriptions to an item's tooltip, before its lines are coloured. */
	static void addTo(List tooltip, ItemStack stack, GuiScreen screen) {
		if(stack.hasTagCompound()) {
			int before = tooltip.size();
			List longer = new ArrayList(tooltip);
			add(longer, stack, screen.fontRenderer, WIDTH);
			if(longer.size() > before && longer.size() * 10 > screen.height - 8) {
				// large custom fonts on a small screen: use all of its width
				longer = new ArrayList(tooltip);
				add(longer, stack, screen.fontRenderer, Math.max(WIDTH, screen.width - 28));
			}

			tooltip.clear();
			tooltip.addAll(longer);
		}
	}

	private static void add(List tooltip, ItemStack stack, FontRenderer font, int width) {
		Map<Integer, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
		boolean show = enchantments.size() <= MOST_WITHOUT_SHIFT || GuiScreen.isShiftKeyDown();
		// dark grey can't be read on the see-through box
		String colour = (TooltipBox.isOld() ? EnumChatFormatting.GRAY : EnumChatFormatting.DARK_GRAY).toString();
		int last = 0;

		for(Map.Entry<Integer, Integer> entry : enchantments.entrySet()) {
			int id = entry.getKey().intValue();
			Enchantment enchantment = id >= 0 && id < Enchantment.enchantmentsList.length ? Enchantment.enchantmentsList[id] : null;
			String text = enchantment == null ? null : get(enchantment);
			// the first line is the item's name, which a player may have chosen
			int line = text == null ? -1 : tooltip.subList(1, tooltip.size()).indexOf(enchantment.getTranslatedName(entry.getValue().intValue())) + 1;
			if(line > 0) {
				if(show) {
					for(Object part : font.listFormattedStringToWidth(text, width)) {
						tooltip.add(++line, " " + colour + part);
					}
				}

				last = Math.max(last, line);
			}
		}

		if(!show && last > 0) {
			tooltip.add(last + 1, colour + "Hold Shift for descriptions");
		}

	}
}
