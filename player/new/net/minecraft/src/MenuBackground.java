package net.minecraft.src;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.lwjgl.opengl.GL11;

/** Obsidian Edition: one block that can be used as the menu background, and the list of all of them. */
final class MenuBackground {
	static final String DEFAULT = "obsidian";

	/**
	 * How wide one block is drawn, in GUI pixels. 16 matches item icons, so blocks follow the GUI Scale setting.
	 * The original game used 32 in menus and 64 in the credits.
	 */
	static final float BLOCK_SIZE = 16.0F;

	/** The block's texture name, such as "planks_oak". This is what options.txt stores. */
	final String texture;
	final String name;
	final Icon icon;
	final int tint;

	private MenuBackground(String texture, String name, Icon icon, int tint) {
		this.texture = texture;
		this.name = name;
		this.icon = icon;
		this.tint = tint;
	}

	/**
	 * Draws the background of a scrolling list: the blocks, which stay still and line up with the rest of the screen,
	 * then a see-through black box behind the entries.
	 */
	static void drawList(Minecraft mc, int left, int right, int top, int bottom, int boxLeft, int boxRight) {
		mc.getTextureManager().bindTexture(Gui.optionsBackground);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
		Tessellator tessellator = Tessellator.instance;
		tessellator.startDrawingQuads();
		tessellator.setColorOpaque_I(4210752);
		tessellator.addVertexWithUV((double)left, (double)bottom, 0.0D, (double)((float)left / BLOCK_SIZE), (double)((float)bottom / BLOCK_SIZE));
		tessellator.addVertexWithUV((double)right, (double)bottom, 0.0D, (double)((float)right / BLOCK_SIZE), (double)((float)bottom / BLOCK_SIZE));
		tessellator.addVertexWithUV((double)right, (double)top, 0.0D, (double)((float)right / BLOCK_SIZE), (double)((float)top / BLOCK_SIZE));
		tessellator.addVertexWithUV((double)left, (double)top, 0.0D, (double)((float)left / BLOCK_SIZE), (double)((float)top / BLOCK_SIZE));
		tessellator.draw();
		Gui.drawRect(boxLeft, top, boxRight, bottom, 0xA0000000);
		GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
	}

	/** Every block offered in the picker, in block ID order, with each texture listed once. */
	static List getChoices() {
		List choices = new ArrayList();
		Set textures = new HashSet();
		for(int id = 0; id < Block.blocksList.length; ++id) {
			Block block = Block.blocksList[id];
			if(block == null || !isSuitable(block)) {
				continue;
			}

			// The top of these two is a better pattern than their dirt sides.
			int side = block == Block.grass || block == Block.mycelium ? 1 : 2;
			List variants = new ArrayList();
			block.getSubBlocks(id, (CreativeTabs)null, variants);
			for(int i = 0; i < variants.size(); ++i) {
				ItemStack stack = (ItemStack)variants.get(i);
				Icon icon = block.getIcon(side, stack.getItemDamage());
				if(icon != null && textures.add(icon.getIconName())) {
					choices.add(new MenuBackground(icon.getIconName(), stack.getDisplayName(), icon, block.getRenderColor(stack.getItemDamage())));
				}
			}
		}

		return choices;
	}

	/** Solid, full-size blocks from the creative menu that do not store data. */
	private static boolean isSuitable(Block block) {
		return block.getCreativeTabToDisplayOn() != null
			&& block.isOpaqueCube()
			&& block.renderAsNormalBlock()
			&& !(block instanceof ITileEntityProvider)
			&& !(block instanceof BlockLeavesBase)
			&& !(block instanceof BlockHalfSlab)
			&& !(block instanceof BlockSilverfish);
	}

	/** Returns null if the texture does not belong to a block in the list. */
	static MenuBackground find(String texture) {
		List choices = getChoices();
		for(int i = 0; i < choices.size(); ++i) {
			MenuBackground choice = (MenuBackground)choices.get(i);
			if(choice.texture.equals(texture)) {
				return choice;
			}
		}

		return null;
	}

	/** Changes the background everywhere at once and saves the choice. */
	static void select(Minecraft mc, String texture) {
		mc.gameSettings.menuBackground = texture;
		TextureManager textures = mc.getTextureManager();
		textures.loadTexture(Gui.optionsBackground, textures.getTexture(Gui.optionsBackground));
		mc.gameSettings.saveOptions();
	}
}
