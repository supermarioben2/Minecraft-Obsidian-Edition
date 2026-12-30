package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: snow that lies on something else than a full block, piles up, falls and melts.
 *
 * A plant, fence, wall, gate, lower slab or lower stair stays the block it is. How many layers of snow lie on it is kept beside
 * it (ExtendedBlockStorage.snow), so nothing about the block itself changes, worlds still open in earlier versions, and
 * players with those simply don't see this snow.
 *
 * The rules follow Snow! Real Magic! by Snownee (https://github.com/Snownee/SnowRealMagic), MIT licence, see
 * docs/licences/SNOW-REAL-MAGIC.md. Snow below trees follows Snow Under Trees by bl4ckscor3
 * (https://github.com/bl4ckscor3/SnowUnderTrees), MIT licence, see docs/licences/SNOW-UNDER-TREES.md.
 */
final class SnowCover {
	static final int NONE = 0;
	/** Snow lies around it, one to eight layers deep. */
	static final int PLANT = 1;
	/** The same, and on top of it: fences, walls and gates. */
	static final int POST = 2;
	/** One thin layer on top. */
	static final int SLAB = 3;
	static final int STAIRS = 4;
	/** What each block is. Slabs and stairs only while they are the lower half (kind). */
	private static final byte[] KINDS = new byte[4096];

	static {
		for(Block block : new Block[]{Block.tallGrass, Block.deadBush, Block.plantYellow, Block.plantRed, Block.mushroomBrown, Block.mushroomRed, Block.sapling}) {
			KINDS[block.blockID] = PLANT;
		}

		for(Block block : Block.blocksList) {
			if(block instanceof BlockFence || block instanceof BlockWall || block instanceof BlockFenceGate) {
				KINDS[block.blockID] = POST;
			} else if(block instanceof BlockHalfSlab && !block.isOpaqueCube()) {
				KINDS[block.blockID] = SLAB;
			} else if(block instanceof BlockStairs) {
				KINDS[block.blockID] = STAIRS;
			}
		}
	}

	private SnowCover() {
	}

	/** Whether snow can lie on some blocks with this number. Quick, as it is asked for every block that is drawn or bumped into. */
	static boolean canCover(int id) {
		return KINDS[id] != NONE;
	}

	static int kind(int id, int meta) {
		int kind = KINDS[id];
		return kind == SLAB && (meta & 8) != 0 || kind == STAIRS && (meta & 4) != 0 ? NONE : kind;
	}

	/** How deep snow is here, 0 to 8 layers: a block of its own, or around a plant or post. Not what lies on slabs and stairs. */
	static int depth(IBlockAccess world, int x, int y, int z) {
		int id = world.getBlockId(x, y, z);
		if(id == Block.snow.blockID) {
			return (world.getBlockMetadata(x, y, z) & 7) + 1;
		}

		return KINDS[id] == PLANT || KINDS[id] == POST ? world.getSnowOn(x, y, z) : 0;
	}

	/** Whether the ground below shows snow at its edge, as under snow. */
	static boolean isSnowy(IBlockAccess world, int x, int y, int z) {
		int kind = KINDS[world.getBlockId(x, y, z)];
		return (kind == PLANT || kind == POST) && world.getSnowOn(x, y, z) > 0;
	}

	/** Whether the block below can carry snow, whatever is here now. */
	static boolean hasGround(World world, int x, int y, int z) {
		return Block.snow.canPlaceBlockAt(world, x, y, z);
	}

	// Putting it down

	/** One layer of new snow on what is here, if there is none yet: air, or a block that snow can lie on. */
	static boolean cover(World world, int x, int y, int z, int layers, int flags) {
		if(y < 1 || y > 255) {
			return false;
		}

		int id = world.getBlockId(x, y, z);
		if(id == 0) {
			return hasGround(world, x, y, z) && world.getBlockId(x, y - 1, z) != Block.ice.blockID && world.setBlock(x, y, z, Block.snow.blockID, layers - 1, flags);
		}

		if(!world.snowRules.covers || KINDS[id] == NONE) {
			return false;
		}

		int kind = kind(id, world.getBlockMetadata(x, y, z));
		if(kind == NONE || world.getSnowOn(x, y, z) > 0) {
			return false;
		}

		if(kind == SLAB || kind == STAIRS) {
			return world.setSnowOn(x, y, z, 1);
		}

		return hasGround(world, x, y, z) && world.setSnowOn(x, y, z, layers);
	}

	/** Adds layers to the snow here, and what doesn't fit to the block above. Whether any was added. */
	static boolean addLayers(World world, int x, int y, int z, int layers) {
		int had = depth(world, x, y, z);
		if(had == 0) {
			if(!cover(world, x, y, z, layers, 3)) {
				return false;
			}
		} else if(had >= 8) {
			return false;
		} else {
			setDepth(world, x, y, z, Math.min(8, had + layers));
		}

		int now = Math.max(1, depth(world, x, y, z));
		liftEntities(world, x, y, z, had, now);
		if(had + layers > 8 && y < 255) {
			addLayers(world, x, y + 1, z, had + layers - 8);
		}

		return true;
	}

	/** Changes how deep the snow is that already lies here. */
	private static void setDepth(World world, int x, int y, int z, int layers) {
		if(world.getBlockId(x, y, z) == Block.snow.blockID) {
			if(layers == 0) {
				world.setBlockToAir(x, y, z);
			} else {
				world.setBlockMetadata(x, y, z, layers - 1, 3);
			}
		} else {
			world.setSnowOn(x, y, z, layers);
		}

	}

	/** Takes one layer away, of snow of its own or on something. */
	static void takeLayer(World world, int x, int y, int z) {
		int depth = depth(world, x, y, z);
		if(depth > 0) {
			setDepth(world, x, y, z, depth - 1);
		} else {
			world.setSnowOn(x, y, z, 0);
		}
	}

	/** Whoever stands in snow that gets deeper stands on top of it afterwards. */
	private static void liftEntities(World world, int x, int y, int z, int before, int after) {
		double from = firmness(world.snowRules, before);
		double to = firmness(world.snowRules, after);
		if(to > from && !world.isRemote) {
			AxisAlignedBB box = AxisAlignedBB.getBoundingBox((double)x, (double)y + from, (double)z, (double)(x + 1), (double)y + to, (double)(z + 1));
			for(Object object : world.getEntitiesWithinAABBExcludingEntity((Entity)null, box)) {
				Entity entity = (Entity)object;
				double up = (double)y + to - entity.boundingBox.minY;
				if(up > 0.0D && up <= to - from + 0.001D && !(entity instanceof EntityPlayer) && !(entity instanceof EntityFallingSand)) {
					entity.setPosition(entity.posX, entity.posY + up, entity.posZ);
				}
			}
		}
	}

	// Snowfall

	/**
	 * What one flake does at the top of a column (WorldServer): a first layer where there is none, also through a fence or grass
	 * onto what is below it. The original only put snow on full blocks.
	 */
	static void snowfall(World world, int x, int y, int z, int flags) {
		// what stops the rain counts as the ground (getPrecipitationHeight), so a fence, slab or stair is one lower
		if(!canLieInLight(world, x, y, z)) {
			return;
		}

		if(!cover(world, x, y, z, 1, flags) && KINDS[world.getBlockId(x, y, z)] == NONE) {
			if(y < 1 || !cover(world, x, y - 1, z, 1, flags) && KINDS[world.getBlockId(x, y - 1, z)] != POST) {
				return;
			}

			--y;
		}

		coverBelow(world, x, y, z, flags);
	}

	/** Snow goes past fences and plants to what is under them, at most five blocks. */
	private static void coverBelow(World world, int x, int y, int z, int flags) {
		for(int i = 0; i < 5 && y > 0 && !stopsSnow(world, x, y, z); ++i) {
			--y;
			if(!canLieInLight(world, x, y, z)) {
				return;
			}

			cover(world, x, y, z, 1, flags);
		}
	}

	private static boolean stopsSnow(World world, int x, int y, int z) {
		int id = world.getBlockId(x, y, z);
		return id != 0 && KINDS[id] != PLANT && KINDS[id] != POST;
	}

	static boolean isCold(World world, int x, int z) {
		return world.getBiomeGenForCoords(x, z).getFloatTemperature() <= 0.15F;
	}

	static boolean canLieInLight(World world, int x, int y, int z) {
		return y >= 0 && y < 256 && world.getSavedLightValue(EnumSkyBlock.Block, x, y, z) <= SnowRules.MOST_LIGHT_TO_FALL;
	}

	/**
	 * Snow below the leaves at the top of this column: on the ground, and with the setting's last choice on lower leaves too.
	 * Y is the first block above the top leaves.
	 */
	static void snowUnderLeaves(World world, int x, int y, int z, int flags) {
		boolean leavesToo = world.snowRules.underTrees >= 2;
		boolean open = false;
		for(--y; y > 0; --y) {
			int id = world.getBlockId(x, y, z);
			if(id == 0 || KINDS[id] == PLANT || id == Block.snow.blockID) {
				open = true;
			} else if(id == Block.leaves.blockID) {
				if(leavesToo && open && canLieInLight(world, x, y + 1, z)) {
					cover(world, x, y + 1, z, 1, flags);
				}

				open = false;
			} else if(id == Block.wood.blockID) {
				open = false;
			} else {
				if(!open && KINDS[id] == NONE) {
					return;
				}

				if(canLieInLight(world, x, y + 1, z)) {
					cover(world, x, y + 1, z, 1, flags);
					if(cover(world, x, y, z, 1, flags) || KINDS[id] == POST) {
						coverBelow(world, x, y, z, flags);
					}
				}

				return;
			}
		}
	}

	// Growing and melting

	/** A random tick of snow (BlockSnow.updateTick, and WorldServer for snow on something). */
	static void tick(World world, int x, int y, int z, Random random) {
		growOrMelt(world, x, y, z, random, false);
	}

	/** Other than by light, it grows and melts one time in eight, unless it is sure to. */
	private static void growOrMelt(World world, int x, int y, int z, Random random, boolean sure) {
		SnowRules rules = world.snowRules;
		int depth = depth(world, x, y, z);
		boolean thin = depth == 0;
		if(thin) {
			depth = 1;
		}

		int above = y + (depth == 8 ? 1 : 0);
		if(depth == 8 && depth(world, x, y + 1, z) > 0) {
			return;
		}

		boolean lit = rules.melting > 0 && above < 256 && world.getSavedLightValue(EnumSkyBlock.Block, x, above, z) > SnowRules.MOST_LIGHT_TO_STAY;
		if(!lit && !sure && random.nextInt(8) != 0) {
			return;
		}

		if(!lit && !thin && depth < rules.depth && isSnowingHard(world) && isCold(world, x, z) && isUnderOpenSky(world, x, y, z)) {
			spread(world, x, y, z, depth, true, random);
		} else if(lit || melts(world, x, above, z, depth)) {
			if(thin) {
				world.setSnowOn(x, y, z, 0);
			} else {
				spread(world, x, y, z, depth, false, random);
			}
		}
	}

	private static boolean isSnowingHard(World world) {
		return world.isRaining() && (world.snowRules.piling == 2 || world.snowRules.piling == 1 && world.isThundering());
	}

	private static boolean melts(World world, int x, int y, int z, int depth) {
		int melting = world.snowRules.melting;
		return melting >= 2 && (depth > 1 || melting == 3 && !isCold(world, x, z)) && y < 256 && world.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) > 2;
	}

	private static boolean isUnderOpenSky(World world, int x, int y, int z) {
		int top = world.getPrecipitationHeight(x, z);
		return top <= y || top == y + 1 && KINDS[world.getBlockId(x, y, z)] == POST;
	}

	/** Adds or takes a layer here or, so that snow stays even, at a neighbour that has less or more than this. */
	private static void spread(World world, int x, int y, int z, int depth, boolean grow, Random random) {
		for(int i = 0; i < 8; ++i) {
			int far = (i & 1) + 1;
			int nx = x + Direction.offsetX[i >> 1] * far;
			int nz = z + Direction.offsetZ[i >> 1] * far;
			if(!world.blockExists(nx, y, nz) || !isUnderOpenSky(world, nx, y, nz) || !hasGround(world, nx, y, nz)) {
				continue;
			}

			int other = depth(world, nx, y, nz);
			if(grow) {
				if(other < depth && other < 8 && isCold(world, nx, nz) && canLieInLight(world, nx, y, nz) && addLayers(world, nx, y, nz, 1)) {
					return;
				}
			} else if(other > depth && depth(world, nx, y + 1, nz) == 0) {
				takeLayer(world, nx, y, nz);
				return;
			}
		}

		if(grow) {
			addLayers(world, x, y, z, 1);
		} else {
			takeLayer(world, x, y, z);
		}
	}

	/** What a warm place does to the top of a column now and then (WorldServer). */
	static void thaw(World world, int x, int y, int z, Random random) {
		if(world.snowRules.melting == 3 && !isCold(world, x, z)) {
			if(world.getBlockId(x, y - 1, z) == Block.ice.blockID) {
				if(world.getSavedLightValue(EnumSkyBlock.Sky, x, y, z) > 2) {
					((BlockIce)Block.ice).melt(world, x, y - 1, z);
				}

				return;
			}

			for(int at = y; at >= y - 1 && at > 0; --at) {
				if(world.getBlockId(x, at, z) == Block.snow.blockID || world.getSnowOn(x, at, z) > 0) {
					growOrMelt(world, x, at, z, random, true);
				}
			}
		}
	}

	/** The block here stays, but what the snow around it lay on may be gone. */
	static void checkGround(World world, int x, int y, int z, int id) {
		if(KINDS[id] == POST && world.getSnowOn(x, y, z) > 0 && !hasGround(world, x, y, z)) {
			world.setSnowOn(x, y, z, 0);
		}
	}

	// Feet and falls

	/** How high something stands in this much snow. In soft snow it sinks in, but not into a full block of it. */
	static double firmness(SnowRules rules, int layers) {
		return layers >= 8 ? (rules.soft ? 1.0D : 0.875D) : (layers < 1 ? 0.0D : (double)(layers - 1) * (rules.soft ? 0.0625D : 0.125D));
	}

	/** The nearer of what a look hits: the block, or the snow around it (World.rayTraceBlocks). */
	static MovingObjectPosition trace(World world, MovingObjectPosition hit, int id, int x, int y, int z, Vec3 from, Vec3 to) {
		int layers = KINDS[id] == PLANT || KINDS[id] == POST ? world.getSnowOn(x, y, z) : 0;
		if(layers == 0) {
			return hit;
		}

		MovingObjectPosition snow = box(x, y, z, layers).calculateIntercept(from, to);
		if(snow == null || hit != null && from.squareDistanceTo(hit.hitVec) <= from.squareDistanceTo(snow.hitVec)) {
			return hit;
		}

		return new MovingObjectPosition(x, y, z, snow.sideHit, snow.hitVec);
	}

	private static AxisAlignedBB box(int x, int y, int z, int layers) {
		return AxisAlignedBB.getAABBPool().getAABB((double)x, (double)y, (double)z, (double)(x + 1), (double)y + (double)layers / 8.0D, (double)(z + 1));
	}

	/** The outline of the block looked at, with its snow. */
	static AxisAlignedBB outline(World world, int id, int x, int y, int z, AxisAlignedBB box) {
		int layers = KINDS[id] == PLANT || KINDS[id] == POST ? world.getSnowOn(x, y, z) : 0;
		return layers == 0 ? box : box.func_111270_a(box(x, y, z, layers));
	}

	// Falling

	/** Whether snow falls into this place: nothing, a liquid, a plant, or snow with room on top. */
	static boolean canFallInto(World world, int x, int y, int z) {
		if(y < 0) {
			return false;
		}

		int depth = depth(world, x, y, z);
		return depth > 0 ? depth < 8 && KINDS[world.getBlockId(x, y, z)] != POST : BlockSand.canFallBelow(world, x, y, z) || world.snowRules.covers && KINDS[world.getBlockId(x, y, z)] == PLANT;
	}

	/** Falling snow on its way (EntityFallingSand). True when it ends here: in water, which freezes, or in lava. */
	static boolean fallsIntoLiquid(EntityFallingSand snow, int x, int y, int z) {
		World world = snow.worldObj;
		Material material = world.getBlockMaterial(x, y, z);
		if(material == Material.water) {
			if(world.snowRules.falls && world.getBlockMetadata(x, y, z) == 0) {
				world.setBlock(x, y, z, Block.ice.blockID);
			}
		} else if(material == Material.lava) {
			world.playSoundEffect((double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D, "random.fizz", 0.5F, 2.6F + (world.s.nextFloat() - world.s.nextFloat()) * 0.8F);
			for(int i = 0; i < 4; ++i) {
				world.spawnParticle("largesmoke", (double)x + Math.random(), (double)y + 1.2D, (double)z + Math.random(), 0.0D, 0.0D, 0.0D);
			}
		} else {
			return false;
		}

		return true;
	}

	/** Falling snow came down here. */
	static void land(World world, int x, int y, int z, int layers) {
		if(addLayers(world, x, y, z, layers) || addLayers(world, x, y - 1, z, 1)) {
			StepSound sound = Block.snow.stepSound;
			world.playSoundEffect((double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D, sound.getPlaceSound(), (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
		}
	}

	/** What stands in the way of an entity here because of snow around a plant (World.getCollidingBoundingBoxes). */
	static void addCollision(World world, int id, int x, int y, int z, AxisAlignedBB near, java.util.List boxes) {
		if(KINDS[id] == PLANT) {
			double top = firmness(world.snowRules, world.getSnowOn(x, y, z));
			if(top > 0.0D) {
				AxisAlignedBB box = AxisAlignedBB.getAABBPool().getAABB((double)x, (double)y, (double)z, (double)(x + 1), (double)y + top, (double)(z + 1));
				if(box.intersectsWith(near)) {
					boxes.add(box);
				}
			}
		}
	}

	/** The deeper the snow something walks in, the slower. Sneaking feet find their way. */
	static void slow(World world, int x, int y, int z, Entity entity) {
		if(world.snowRules.soft && entity instanceof EntityLivingBase && entity.onGround && !entity.isSneaking() && MathHelper.floor_double(entity.boundingBox.minY) == y && MathHelper.floor_double(entity.posX) == x && MathHelper.floor_double(entity.posZ) == z) {
			int layers = depth(world, x, y, z) - 2;
			if(layers > 0) {
				double part = 1.0D - (double)layers * 0.05D;
				entity.motionX *= part;
				entity.motionZ *= part;
			}
		}
	}

	/** How much of a fall is felt: less in soft snow, the deeper the less, and hardly anything on snow that lies on snow. */
	static float fallPart(Entity entity) {
		World world = entity.worldObj;
		if(world.snowRules.soft) {
			int x = MathHelper.floor_double(entity.posX);
			int y = MathHelper.floor_double(entity.boundingBox.minY + 0.001D);
			int z = MathHelper.floor_double(entity.posZ);
			int layers = depth(world, x, y, z);
			if(layers == 0 && depth(world, x, y - 1, z) == 8) {
				layers = 8;
				--y;
			}

			if(layers > 0) {
				int below = world.getBlockId(x, y - 1, z);
				return below == Block.blockSnow.blockID || depth(world, x, y - 1, z) == 8 ? 0.2F : 1.0F - (float)layers * 0.1F;
			}
		}

		return 1.0F;
	}

	/** Players standing in deep snow climb out of it without jumping. */
	static float stepHeight(Entity entity) {
		if(entity.worldObj.snowRules.soft && entity.onGround && (entity instanceof EntityPlayer || entity.riddenByEntity instanceof EntityPlayer) && entity.stepHeight > 0.0F && entity.stepHeight < 1.0F) {
			int y = MathHelper.floor_double(entity.boundingBox.minY - 0.00001D);
			if(depth(entity.worldObj, MathHelper.floor_double(entity.posX), y, MathHelper.floor_double(entity.posZ)) > 0) {
				return 1.0F;
			}
		}

		return entity.stepHeight;
	}

	// Hands

	/**
	 * A click on snow with a shovel, or sneaking with an empty hand, takes a layer of it as a snowball. The game asks this too,
	 * to swing the arm.
	 */
	static boolean collect(EntityPlayer player, World world, ItemStack held, int x, int y, int z) {
		if(!world.snowRules.handy) {
			return false;
		}

		boolean shovel = held != null && held.getItem() instanceof ItemSpade;
		if(!shovel && (held != null || !player.isSneaking())) {
			return false;
		}

		int id = world.getBlockId(x, y, z);
		if(id != Block.snow.blockID && world.getSnowOn(x, y, z) == 0 || !player.canPlayerEdit(x, y, z, 1, held)) {
			return false;
		}

		if(!world.isRemote) {
			world.playAuxSFX(2001, x, y, z, Block.snow.blockID);
			takeLayer(world, x, y, z);
			ItemStack ball = new ItemStack(Item.snowball);
			if(shovel) {
				if(!player.capabilities.isCreativeMode) {
					EntityItem item = new EntityItem(world, (double)x + 0.5D, (double)y + 0.5D, (double)z + 0.5D, ball);
					item.delayBeforeCanPickup = 10;
					world.spawnEntityInWorld(item);
					held.damageItem(1, player);
				}
			} else if(!player.capabilities.isCreativeMode || !player.inventory.hasItem(Item.snowball.itemID)) {
				if(!player.inventory.addItemStackToInventory(ball)) {
					player.dropPlayerItem(ball);
				} else if(player instanceof EntityPlayerMP) {
					((EntityPlayerMP)player).sendContainerToPlayer(player.inventoryContainer);
				}
			}
		}

		return true;
	}

	/** Whether a block being placed goes into the snow here and keeps it around itself. */
	static boolean takesIn(World world, int id, int meta) {
		return world.snowRules.handy && world.snowRules.covers && kind(id, meta) != NONE;
	}

	/** Whether another block may be put in place of the snow here. In the original only a single layer gives way. */
	static boolean givesWay(World world, int x, int y, int z) {
		int layers = (world.getBlockMetadata(x, y, z) & 7) + 1;
		return layers == 1 || world.snowRules.handy && layers < 8;
	}

	/** After a block went into snow that was this deep (ItemBlock). */
	static void surround(World world, int x, int y, int z, int layers) {
		int kind = kind(world.getBlockId(x, y, z), world.getBlockMetadata(x, y, z));
		if(kind != NONE) {
			world.setSnowOn(x, y, z, kind == SLAB || kind == STAIRS ? 1 : layers);
		}
	}

	/**
	 * A player breaks a block with snow on it: in Creative the snow goes first, otherwise a plant goes and its snow stays.
	 * Both the game and the world ask this. Returns whether the block was dealt with.
	 */
	static boolean breakSnowFirst(World world, int x, int y, int z) {
		return world.getSnowOn(x, y, z) > 0 && world.setSnowOn(x, y, z, 0);
	}

	/** Takes a block away. What lay around a plant becomes snow of its own. */
	static boolean remove(World world, int x, int y, int z) {
		int layers = KINDS[world.getBlockId(x, y, z)] == PLANT ? world.getSnowOn(x, y, z) : 0;
		return layers > 0 ? world.setBlock(x, y, z, Block.snow.blockID, layers - 1, 3) : world.setBlockToAir(x, y, z);
	}
}
