package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.embeddedt.embeddium.impl.render.viewport.Viewport;
import org.embeddedt.embeddium.impl.util.PositionUtil;

/**
 * Obsidian Edition: held and dropped torches, burning mobs, lit TNT and creepers about to explode light up what is around
 * them. This is only drawn: the world's own light never changes, so mobs still spawn and plants still grow as before.
 * The land is lit through the Celeritas renderer, so it needs Celeritas to be on.
 *
 * Ported from Angelica's DynamicLights (https://github.com/GTNewHorizons/Angelica, LGPL-3.0, see
 * docs/licences/ANGELICA.md), which is based on LambDynamicLights by LambdAurora and DynamicLightsReforged by anthxnymc:
 *
 *   MIT License. Copyright © 2020 LambdAurora (full text in docs/licences/LambDynamicLights-MIT.txt)
 *
 * Changes from Angelica: the lights are found once a tick from the client world's entities instead of through a hook in
 * every entity; each chunk build gets a copy of the lights near it, so no locks are needed; a far light's slower update
 * is counted from its last update; shaders and the per-mob list aren't ported. The
 * lights' colours are this project's own (ColouredLight).
 */
final class DynamicLights {
	static final String[] MODES = new String[]{"OFF", "Fastest", "Fast", "Fancy", "Realtime"};
	/** Milliseconds between updates for each mode. */
	private static final int[] DELAYS = new int[]{0, 500, 250, 50, 0};
	/** Not more than 7.75, so a light never reaches past the 8 sections nearest to it. */
	private static final double MAX_RADIUS = 6.5D;
	/** How bright a light is next to the same one placed in the world, which it is not to outshine. */
	private static final double STRENGTH = 0.85D;
	/** How much its colour counts where it meets the light of placed torches, lava and the like. */
	static final float COLOUR_SHARE = 0.6F;
	/** A little more than the radius, as a light may move a little without anything being built again. */
	private static final double REACH_SQUARED = (MAX_RADIUS + 0.25D) * (MAX_RADIUS + 0.25D);
	private static final double NEAR_SQUARED = (13.86D + MAX_RADIUS) * (13.86D + MAX_RADIUS);
	private static final double MAX_RADIUS_SQUARED = MAX_RADIUS * MAX_RADIUS;
	/** How long a section out of view waits before it is rebuilt anyway, in ticks. */
	private static final int MAX_WAIT_TICKS = 100;
	/** Numbers for each light in near(): x, y, z, strength, and its colour (red, green and blue, the brightest of them 1). */
	static final int STRIDE = 7;
	private static final Map<Entity, Source> SOURCES = new IdentityHashMap<Entity, Source>();
	/** Sections whose light changed, and the tick that happened. */
	private static final Long2IntOpenHashMap PENDING = new Long2IntOpenHashMap();
	private static final LongArrayList READY = new LongArrayList();
	private static int ticks;
	private static long lastUpdate;

	private DynamicLights() {
	}

	private static final class Source {
		final Entity entity;
		/** What it gives off: red | green << 4 | blue << 8 (ColouredLight.emitted); the luminance is the brightest of them. */
		int light;
		int lastLight;
		int luminance;
		double lastX;
		double lastY;
		double lastZ;
		int seenTick;
		int updateTick = Integer.MIN_VALUE / 2;
		LongOpenHashSet lit = new LongOpenHashSet();
		LongOpenHashSet spare = new LongOpenHashSet();

		Source(Entity entity) {
			this.entity = entity;
		}

		/** How much of a channel (0 red, 1 green, 2 blue) there is in its light, from 0 to 1. */
		float colour(int channel) {
			return ColouredLight.share(this.light >> channel * 4 & 15, this.luminance);
		}

		double y() {
			return this.entity.posY + (double)this.entity.getEyeHeight();
		}
	}

	static boolean isEnabled() {
		Minecraft mc = Minecraft.getMinecraft();
		return mc.gameSettings.dynamicLights > 0 && mc.renderGlobal != null && mc.renderGlobal.celeritasOn();
	}

	/** A new world, or no world: forgets every light. */
	static void clear() {
		SOURCES.clear();
		PENDING.clear();
	}

	/** Once a client tick: finds what gives off light now. */
	static void tick(World world) {
		++ticks;
		boolean enabled = isEnabled();
		if(!enabled && SOURCES.isEmpty()) {
			return;
		}

		if(enabled) {
			List entities = world.getLoadedEntityList();

			for(int index = 0; index < entities.size(); ++index) {
				Entity entity = (Entity)entities.get(index);
				int light = entity.isDead ? 0 : emitted(entity);
				if(light > 0) {
					Source source = SOURCES.get(entity);
					if(source == null) {
						source = new Source(entity);
						SOURCES.put(entity, source);
					}

					source.light = light;
					source.luminance = brightest(light);
					source.seenTick = ticks;
				}
			}
		}

		CeleritasWorldRenderer renderer = Minecraft.getMinecraft().renderGlobal.celeritas;
		Iterator<Source> iterator = SOURCES.values().iterator();

		while(iterator.hasNext()) {
			Source source = iterator.next();
			if(source.seenTick != ticks) {
				iterator.remove();
				if(renderer.isActive()) {
					rebuildAll(renderer, source.lit);
				}
			}
		}
	}

	private static int brightest(int light) {
		return Math.max(light & 15, Math.max(light >> 4 & 15, light >> 8 & 15));
	}

	/** The brighter of two lights. */
	private static int brighter(int one, int two) {
		return brightest(two) > brightest(one) ? two : one;
	}

	private static int white(int level) {
		return level | level << 4 | level << 8;
	}

	/** The light an item gives off, which is that of its block in the world: red | green << 4 | blue << 8. */
	static int emitted(ItemStack stack) {
		if(stack == null) {
			return 0;
		} else if(stack.itemID == Item.bucketLava.itemID) {
			return ColouredLight.emitted(Block.lavaStill.blockID);
		} else {
			return stack.itemID > 0 && stack.itemID < Block.lightValue.length && Item.itemsList[stack.itemID] instanceof ItemBlock ? ColouredLight.emitted(stack.itemID) : 0;
		}
	}

	private static int emitted(Entity entity) {
		int fire = ColouredLight.emitted(Block.fire.blockID);
		if(entity instanceof EntityItem) {
			int light = emitted(((EntityItem)entity).getEntityItem());
			return light == 0 ? 0 : entity.isBurning() ? fire : entity.isInsideOfMaterial(Material.water) ? 0 : light;
		} else if(entity instanceof EntityBlaze) {
			// too faint to look like a place where mobs can't spawn; it burns brighter before it shoots
			return ColouredLight.ember(entity.isBurning() ? 10 : 7);
		} else if(entity.isBurning()) {
			return fire;
		} else if(entity instanceof EntityLivingBase) {
			int light = 0;

			for(int slot = 0; slot < 5; ++slot) {
				light = brighter(light, emitted(((EntityLivingBase)entity).getEquipmentInSlot(slot)));
			}

			if(entity instanceof EntityCreeper && ((EntityCreeper)entity).getCreeperState() == 1) {
				light = brighter(light, white(Math.min(15, (int)(((EntityCreeper)entity).getCreeperFlashIntensity(1.0F) * 7.0F))));
			}

			return light > 0 && entity.isInsideOfMaterial(Material.water) ? 0 : light;
		} else if(entity instanceof EntityTNTPrimed) {
			// 80 is the usual fuse length
			return ColouredLight.warm(Math.max(0, Math.min(7, (int)(7.0F * (1.0F - (float)((EntityTNTPrimed)entity).fuse / 80.0F)))));
		} else {
			return 0;
		}
	}

	/** Once a frame, before the terrain is set up: has the sections around lights that moved or changed built again. */
	static void updateTerrain(CeleritasWorldRenderer renderer, Viewport viewport, Entity camera) {
		if(!isEnabled()) {
			PENDING.clear();
			return;
		}

		long now = System.currentTimeMillis();
		if(!SOURCES.isEmpty() && (now < lastUpdate || now >= lastUpdate + (long)DELAYS[Minecraft.getMinecraft().gameSettings.dynamicLights])) {
			lastUpdate = now;
			double yaw = Math.toRadians((double)camera.rotationYaw);
			double lookX = -Math.sin(yaw);
			double lookZ = Math.cos(yaw);

			for(Source source : SOURCES.values()) {
				double x = source.entity.posX - camera.posX;
				double y = source.y() - camera.posY - (double)camera.getEyeHeight();
				double z = source.entity.posZ - camera.posZ;
				if(ticks - source.updateTick >= updateDelay(x * x + y * y + z * z, x * lookX + z * lookZ < 0.0D)) {
					update(renderer, source);
				}
			}
		}

		if(!PENDING.isEmpty()) {
			READY.clear();
			LongIterator sections = PENDING.keySet().iterator();

			while(sections.hasNext()) {
				long section = sections.nextLong();
				int x = PositionUtil.unpackBlockX(section) << 4;
				int y = PositionUtil.unpackBlockY(section) << 4;
				int z = PositionUtil.unpackBlockZ(section) << 4;
				if(ticks - PENDING.get(section) >= MAX_WAIT_TICKS || viewport.isBoxVisible(x + 8, y + 8, z + 8, 8.0F)) {
					READY.add(section);
				}
			}

			for(int index = 0; index < READY.size(); ++index) {
				long section = READY.getLong(index);
				PENDING.remove(section);
				rebuild(renderer, section);
			}
		}
	}

	/** Lights far away or behind the camera are updated less often, in ticks. */
	private static int updateDelay(double distanceSquared, boolean behind) {
		return behind || distanceSquared > 16384.0D ? 20 : distanceSquared > 4096.0D ? 10 : distanceSquared > 1024.0D ? 5 : 0;
	}

	private static void update(CeleritasWorldRenderer renderer, Source source) {
		Entity entity = source.entity;
		double eyeY = source.y();
		if(Math.abs(entity.posX - source.lastX) <= 0.1D && Math.abs(eyeY - source.lastY) <= 0.1D && Math.abs(entity.posZ - source.lastZ) <= 0.1D && source.light == source.lastLight) {
			return;
		}

		source.lastX = entity.posX;
		source.lastY = eyeY;
		source.lastZ = entity.posZ;
		source.lastLight = source.light;
		source.updateTick = ticks;
		LongOpenHashSet before = source.lit;
		LongOpenHashSet after = source.spare;
		after.clear();
		// the 8 sections nearest to the light
		int x = MathHelper.floor_double(entity.posX) - 8 >> 4;
		int y = MathHelper.floor_double(eyeY) - 8 >> 4;
		int z = MathHelper.floor_double(entity.posZ) - 8 >> 4;

		for(int corner = 0; corner < 8; ++corner) {
			int sectionY = y + (corner >> 2);
			int sectionX = x + (corner & 1);
			int sectionZ = z + (corner >> 1 & 1);
			// those out of its reach have nothing to be built again for
			if(sectionY >= 0 && sectionY < 16 && away(entity.posX, sectionX) + away(eyeY, sectionY) + away(entity.posZ, sectionZ) <= REACH_SQUARED) {
				long section = PositionUtil.packBlock(sectionX, sectionY, sectionZ);
				after.add(section);
				before.remove(section);
				if(!PENDING.containsKey(section)) {
					PENDING.put(section, ticks);
				}
			}
		}

		rebuildAll(renderer, before);
		source.lit = after;
		source.spare = before;
	}

	/** How far a place is from a section along one axis, squared. */
	private static double away(double place, int section) {
		double beyond = Math.max(0.0D, Math.max((double)(section * 16) - place, place - (double)(section * 16 + 16)));
		return beyond * beyond;
	}

	private static void rebuildAll(CeleritasWorldRenderer renderer, LongOpenHashSet sections) {
		LongIterator iterator = sections.iterator();

		while(iterator.hasNext()) {
			rebuild(renderer, iterator.nextLong());
		}
	}

	private static void rebuild(CeleritasWorldRenderer renderer, long section) {
		renderer.scheduleRebuildForChunk(PositionUtil.unpackBlockX(section), PositionUtil.unpackBlockY(section), PositionUtil.unpackBlockZ(section), false);
	}

	/** On the main thread: x, y, z and strength of each light that may reach the section, or null for none. */
	static double[] near(int sectionX, int sectionY, int sectionZ) {
		if(SOURCES.isEmpty() || !isEnabled()) {
			return null;
		}

		double centreX = (double)(sectionX * 16 + 8);
		double centreY = (double)(sectionY * 16 + 8);
		double centreZ = (double)(sectionZ * 16 + 8);
		List<Source> found = null;

		for(Source source : SOURCES.values()) {
			double x = source.entity.posX - centreX;
			double y = source.y() - centreY;
			double z = source.entity.posZ - centreZ;
			// from the centre to a corner is 13.86, plus the light's reach
			if(x * x + y * y + z * z <= NEAR_SQUARED) {
				if(found == null) {
					found = new ArrayList<Source>();
				}

				found.add(source);
			}
		}

		if(found == null) {
			return null;
		}

		double[] lights = new double[found.size() * STRIDE];

		for(int index = 0; index < found.size(); ++index) {
			Source source = found.get(index);
			int at = index * STRIDE;
			lights[at] = source.entity.posX;
			lights[at + 1] = source.y();
			lights[at + 2] = source.entity.posZ;
			lights[at + 3] = (double)source.luminance;

			for(int channel = 0; channel < 3; ++channel) {
				lights[at + 4 + channel] = (double)source.colour(channel);
			}
		}

		return lights;
	}

	static double level(double x, double y, double z, double strength) {
		double distanceSquared = x * x + y * y + z * z;
		return distanceSquared > MAX_RADIUS_SQUARED ? 0.0D : (1.0D - Math.sqrt(distanceSquared) / MAX_RADIUS) * strength * STRENGTH;
	}

	/** Raises a packed light value (sky << 20 | block << 4) to the lights from near(), at an exact place. Any thread. */
	static int light(double[] lights, double x, double y, double z, int packed) {
		double level = 0.0D;

		for(int index = 0; index < lights.length; index += STRIDE) {
			level = Math.max(level, level(x - lights[index], y - lights[index + 1], z - lights[index + 2], lights[index + 3]));
		}

		return raise(packed, level);
	}

	private static int raise(int packed, double level) {
		int block = (int)(Math.min(15.0D, level) * 16.0D);
		return block > (packed & '\uffff') ? packed & -65536 | block : packed;
	}

	/** Adds each light's colour here, weighed by its level, to red, green, blue and the levels' total (ColouredLight.findTint). */
	static void addColours(double x, double y, double z, float[] mix) {
		if(!SOURCES.isEmpty() && isEnabled()) {
			for(Source source : SOURCES.values()) {
				float level = (float)level(x - source.entity.posX, y - source.y(), z - source.entity.posZ, (double)source.luminance) * COLOUR_SHARE;
				if(level > 0.0F) {
					for(int channel = 0; channel < 3; ++channel) {
						float colour = source.colour(channel);
						mix[channel] += colour * colour * level;
					}

					mix[3] += level;
				}
			}
		}
	}

	/** Raises the light entities, items and particles in this block are drawn with. */
	static int lightBlock(World world, int x, int y, int z, int packed) {
		if(SOURCES.isEmpty() || !isEnabled()) {
			return packed;
		}

		double level = 0.0D;

		for(Source source : SOURCES.values()) {
			level = Math.max(level, level((double)x + 0.5D - source.entity.posX, (double)y + 0.5D - source.y(), (double)z + 0.5D - source.entity.posZ, (double)source.luminance));
		}

		return level > 0.0D && !world.isBlockOpaqueCube(x, y, z) ? raise(packed, level) : packed;
	}
}
