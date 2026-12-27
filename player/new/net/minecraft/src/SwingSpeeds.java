package net.minecraft.src;

import java.util.Arrays;

/**
 * Obsidian Edition: how long the player's arm takes for a swing, by kind of item, by single item and by potion effect.
 * After OSECA by Adrenix (MMPL-2.0.3, docs/licences/OSECA.md). Only what is seen changes, and only on this computer:
 * mining, fighting and what the server is told stay the same.
 */
public final class SwingSpeeds {
	/** Ticks for one swing in Alpha and Beta. The original 1.6.4 has 6. */
	static final int OLD = 8;
	static final int LONGEST = 16;
	/** Nothing chosen: something else decides. */
	static final int NOT_SET = -1;
	/** Stands for the empty hand where items are told apart by number. */
	static final int HAND = 0;

	/** Instead of all others, if set. */
	public int all;
	public int sword;
	public int tool;
	public int block;
	public int other;
	/** While the effect lasts. If not set, the swing gets faster or slower with the level of the effect. */
	public int haste;
	public int fatigue;
	/** By item number. As many as Item.itemsList has, which must not be loaded yet when the settings are. */
	private final byte[] items = new byte[32000];

	SwingSpeeds() {
		this.reset();
	}

	void reset() {
		this.all = this.haste = this.fatigue = NOT_SET;
		this.sword = this.tool = this.block = this.other = OLD;
		Arrays.fill(this.items, (byte)NOT_SET);
	}

	/** The speed chosen for this very item, or NOT_SET. */
	int getOwn(int itemId) {
		return this.items[itemId];
	}

	void setOwn(int itemId, int speed) {
		this.items[itemId] = (byte)limit(speed);
	}

	static int limit(int speed) {
		return Math.max(NOT_SET, Math.min(LONGEST, speed));
	}

	/** The speed of the kind of item this one is. */
	int getOfKind(int itemId) {
		Item item = Item.itemsList[itemId];
		if(item instanceof ItemSword) {
			return this.sword;
		} else if(item instanceof ItemTool || item instanceof ItemHoe) {
			return this.tool;
		} else {
			return isPlaced(item) ? this.block : this.other;
		}
	}

	/** Blocks, and the items that become one, such as doors, repeaters and seeds. */
	private static boolean isPlaced(Item item) {
		return item instanceof ItemBlock || item instanceof ItemReed || item instanceof ItemDoor || item instanceof ItemBed || item instanceof ItemSign || item instanceof ItemSkull || item instanceof ItemRedstone || item instanceof ItemSeeds || item instanceof ItemSeedFood;
	}

	/** Ticks for one swing of what the player holds; 0 is no swing at all. */
	int get(EntityPlayer player) {
		if(this.all != NOT_SET) {
			return this.all;
		}

		PotionEffect effect = player.getActivePotionEffect(Potion.digSpeed);
		if(effect != null && this.haste != NOT_SET) {
			return this.haste;
		}

		PotionEffect slowness = effect == null ? player.getActivePotionEffect(Potion.digSlowdown) : null;
		if(slowness != null && this.fatigue != NOT_SET) {
			return this.fatigue;
		}

		ItemStack held = player.inventory.getCurrentItem();
		int id = held == null ? HAND : held.itemID;
		int speed = this.items[id] != NOT_SET ? this.items[id] : this.getOfKind(id);
		if(speed > 0 && effect != null) {
			return Math.max(1, speed - (1 + effect.getAmplifier()));
		} else {
			// what is turned off stays off
			return speed > 0 && slowness != null ? speed + (1 + slowness.getAmplifier()) * 2 : speed;
		}
	}

	/** Whether the hand is to be kept still altogether, so that it doesn't dip either when a block is placed. */
	boolean isHandStill() {
		return this.all == 0;
	}

	/** The items with a speed of their own, as kept in options.txt: 276=4,257=10. */
	String saveItems() {
		StringBuilder text = new StringBuilder();
		for(int id = 0; id < this.items.length; ++id) {
			if(this.items[id] != NOT_SET) {
				text.append(text.length() == 0 ? "" : ",").append(id).append('=').append(this.items[id]);
			}
		}

		return text.toString();
	}

	void loadItems(String text) {
		Arrays.fill(this.items, (byte)NOT_SET);
		for(String entry : text.split(",")) {
			int equals = entry.indexOf('=');
			if(equals > 0) {
				int id = Integer.parseInt(entry.substring(0, equals).trim());
				if(id >= 0 && id < this.items.length) {
					this.setOwn(id, Integer.parseInt(entry.substring(equals + 1).trim()));
				}
			}
		}

	}
}
