package net.minecraft.src;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReferenceArray;
import org.embeddedt.embeddium.impl.util.PositionUtil;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

/**
 * Obsidian Edition: coloured light. Torches, lava, redstone, portals and other light sources light what is around them in
 * their own colour. This is only drawn: the world's own light never changes, so mobs, plants, saves and servers are as
 * before. The land is coloured by the Celeritas renderer, so it needs Celeritas to be on.
 *
 * Next to the game's one block light level, each block here has a red, a green and a blue level (0 to 15). They spread as
 * block light does, from sources with a colour each. When Celeritas builds a section, every vertex gets the colour of the
 * light around it (vertexLight), and the terrain shader gives that colour to the part of the brightness that comes from
 * block light. Mobs, items, block entities, particles and the hand are tinted the same way (tintAt).
 *
 * The levels are worked out on one low-priority thread, which sleeps when there is nothing to do. Only that thread writes
 * them. It reads blocks while the main thread may change them, but every such change has its surroundings worked out again
 * afterwards, and every section whose colours changed is built again.
 *
 * The colours, the way they spread and how they are mixed come from Minecraft: Silver Edition's McplusColorLight and
 * McplusDynamicLight (MIT licence, see docs/licences/SILVER.md), rewritten for Celeritas.
 */
final class ColouredLight {
	/** Light given off by each block: red | green << 4 | blue << 8. */
	private static final int[] EMIT = new int[4096];
	private static final int WHITE = 0xFFFF;
	/** A change can only alter light this far away. */
	private static final int REACH = 15;
	/** Changes close together are worked out as one box, up to this many blocks. */
	private static final long MOST_CELLS_MERGED = 216000L;
	private static final long LONGEST_WAIT_NANOS = 2000000L;
	/** The one for the current world, or null while coloured light is off. */
	private static volatile ColouredLight current;

	static {
		for(int id = 1; id < EMIT.length; ++id) {
			int level = Block.lightValue[id];
			EMIT[id] = level <= 0 ? 0 : level | level << 4 | level << 8;
		}

		colour(Block.torchWood, 1.0F, 0.91F, 0.74F);
		colour(Block.fire, 1.0F, 0.75F, 0.45F);
		colour(Block.lavaMoving, 1.0F, 0.7F, 0.4F);
		colour(Block.lavaStill, 1.0F, 0.7F, 0.4F);
		colour(Block.glowStone, 1.0F, 0.92F, 0.7F);
		colour(Block.pumpkinLantern, 1.0F, 0.66F, 0.3F);
		colour(Block.redstoneLampActive, 1.0F, 0.88F, 0.62F);
		colour(Block.endPortal, 0.55F, 0.9F, 0.85F);
		colour(Block.beacon, 0.8F, 1.0F, 1.0F);
		colour(Block.enderChest, 0.55F, 0.9F, 0.85F);
		colour(Block.dragonEgg, 0.7F, 0.3F, 1.0F);
		colour(Block.brewingStand, 1.0F, 0.92F, 0.7F);
		// brighter than the game's own light, as in Silver Edition: a deep colour alone looks dark
		colour(Block.furnaceBurning, 15, 1.0F, 0.86F, 0.68F);
		colour(Block.torchRedstoneActive, 9, 1.0F, 0.5F, 0.45F);
		colour(Block.oreRedstoneGlowing, 11, 1.0F, 0.54F, 0.49F);
		colour(Block.redstoneRepeaterActive, 11, 1.0F, 0.5F, 0.45F);
		colour(Block.redstoneComparatorActive, 11, 1.0F, 0.5F, 0.45F);
		colour(Block.portal, 15, 0.68F, 0.15F, 1.0F);
		// gives no light in the game, or nothing would spawn: just enough to find it by, in a room that stays dark
		colour(Block.mobSpawner, LightTuning.SPAWNER_GLOW, 1.0F, 0.67F, 0.34F);
	}

	private static void colour(Block block, float red, float green, float blue) {
		colour(block, Block.lightValue[block.blockID], red, green, blue);
	}

	private static void colour(Block block, int level, float red, float green, float blue) {
		EMIT[block.blockID] = Math.round((float)level * red) | Math.round((float)level * green) << 4 | Math.round((float)level * blue) << 8;
	}

	/** The coloured light of one chunk in the game: a level for each block of each section, null where there is none. */
	static final class Levels {
		final ColouredLight owner;
		final Chunk chunk;
		final short[][] sections = new short[16][];
		/** The light thread's: what the chunk's blocks were when it was last worked out, or null. */
		volatile int[] hashes;

		Levels(ColouredLight owner, Chunk chunk) {
			this.owner = owner;
			this.chunk = chunk;
		}
	}

	private final WorldClient world;
	/** The loaded chunks by position, as the world's own table can't be read from another thread. Wider than any view. */
	private final AtomicReferenceArray<Levels> loaded = new AtomicReferenceArray<Levels>(16384);
	/** Sections whose colours changed. */
	private final ConcurrentLinkedQueue<long[]> changedSections = new ConcurrentLinkedQueue<long[]>();
	/** The main thread's: blocks changed since the last frame. */
	private final List<int[]> changedBlocks = new ArrayList<int[]>();
	private final Object lock = new Object();
	// with the lock held
	private final LinkedHashSet<Levels> arrived = new LinkedHashSet<Levels>();
	private final ArrayDeque<int[]> changes = new ArrayDeque<int[]>();
	private long given;
	private long finished;
	private boolean stopped;
	private Thread thread;

	private ColouredLight(WorldClient world) {
		this.world = world;
	}

	// ---- on and off (main thread)

	static boolean isOn() {
		return current != null;
	}

	/** Coloured light for this world from now on, or none for null. Before the terrain renderer starts or reloads. */
	static void use(WorldClient world) {
		ColouredLight old = current;
		if(old == null ? world == null : old.world == world) {
			return;
		}

		current = null;
		if(old != null) {
			synchronized(old.lock) {
				old.stopped = true;
				old.lock.notifyAll();
			}

			for(int slot = 0; slot < old.loaded.length(); ++slot) {
				Levels levels = old.loaded.get(slot);
				if(levels != null) {
					levels.chunk.colouredLight = null;
				}
			}
		}

		if(world != null) {
			current = new ColouredLight(world);
			List chunks = ((ChunkProviderClient)world.getChunkProvider()).loadedChunks();

			for(int index = 0; index < chunks.size(); ++index) {
				chunkFilled((Chunk)chunks.get(index));
			}
		}

	}

	// ---- what happens in the game (main thread)

	/** The server sent this chunk, or sent it again. */
	static void chunkFilled(Chunk chunk) {
		ColouredLight light = current;
		if(light != null && chunk != null && chunk.worldObj == light.world && !chunk.isEmpty()) {
			Levels levels = chunk.colouredLight;
			if(levels == null || levels.owner != light) {
				levels = new Levels(light, chunk);
				chunk.colouredLight = levels;
			}

			light.loaded.set(slot(chunk.xPosition, chunk.zPosition), levels);
			synchronized(light.lock) {
				light.arrived.add(levels);
				light.wake();
			}
		}
	}

	static void chunkGone(Chunk chunk) {
		ColouredLight light = current;
		if(light != null && chunk.colouredLight != null) {
			light.loaded.compareAndSet(slot(chunk.xPosition, chunk.zPosition), chunk.colouredLight, null);
		}
	}

	static boolean isLitDifferently(int oldId, int newId) {
		return EMIT[oldId] != EMIT[newId] || opacity(oldId) != opacity(newId);
	}

	/** A block changed into one that shines differently, or lets less or more light through. */
	static void blockChanged(World world, int x, int y, int z) {
		ColouredLight light = current;
		if(light != null && light.world == world) {
			light.changedBlocks.add(new int[]{x, y, z});
		}
	}

	/** Once a frame, before the terrain is set up: hands over changed blocks, and has recoloured sections built again. */
	static void updateTerrain(CeleritasWorldRenderer renderer, Entity camera) {
		ColouredLight light = current;
		if(light != null) {
			light.update(renderer, camera);
		}
	}

	private void update(CeleritasWorldRenderer renderer, Entity camera) {
		if(!this.changedBlocks.isEmpty()) {
			// A torch put down close by should have its colour in the same frame, so that is waited for a moment.
			boolean near = false;

			for(int index = 0; index < this.changedBlocks.size() && index < 32 && !near; ++index) {
				int[] block = this.changedBlocks.get(index);
				near = camera.getDistanceSq((double)block[0], (double)block[1], (double)block[2]) < 64.0D;
			}

			synchronized(this.lock) {
				this.changes.addAll(this.changedBlocks);
				long mine = ++this.given;
				this.wake();
				long until = System.nanoTime() + LONGEST_WAIT_NANOS;

				while(near && this.finished < mine) {
					long left = until - System.nanoTime();
					if(left <= 0L) {
						break;
					}

					try {
						this.lock.wait(left / 1000000L, (int)(left % 1000000L));
					} catch (InterruptedException var12) {
						Thread.currentThread().interrupt();
						break;
					}
				}
			}

			this.changedBlocks.clear();
		}

		long[] sections;

		while((sections = this.changedSections.poll()) != null) {
			for(int index = 0; index < sections.length; ++index) {
				renderer.scheduleRebuildForChunk(PositionUtil.unpackBlockX(sections[index]), PositionUtil.unpackBlockY(sections[index]), PositionUtil.unpackBlockZ(sections[index]), false);
			}
		}

	}

	// ---- the light thread

	/** With the lock held. */
	private void wake() {
		if(this.thread == null) {
			this.thread = new Thread("Coloured light") {
				public void run() {
					ColouredLight.this.work();
				}
			};
			this.thread.setDaemon(true);
			this.thread.setPriority(Thread.NORM_PRIORITY - 1);
			this.thread.start();
		}

		this.lock.notifyAll();
	}

	private void work() {
		while(true) {
			int[][] blocks = null;
			Levels levels = null;
			long ticket;
			synchronized(this.lock) {
				while(!this.stopped && this.changes.isEmpty() && this.arrived.isEmpty()) {
					try {
						this.lock.wait();
					} catch (InterruptedException var9) {
						// nothing interrupts this thread: look again
					}
				}

				if(this.stopped) {
					return;
				}

				ticket = this.given;
				if(!this.changes.isEmpty()) {
					blocks = this.changes.toArray(new int[0][]);
					this.changes.clear();
				} else {
					Iterator<Levels> iterator = this.arrived.iterator();
					levels = iterator.next();
					iterator.remove();
				}
			}

			try {
				if(blocks != null) {
					this.blocksChanged(blocks);
				} else if(this.loaded.get(slot(levels.chunk.xPosition, levels.chunk.zPosition)) == levels) {
					this.chunkArrived(levels);
				}
			} catch (Throwable var8) {
				// colours missing somewhere is no reason to stop the game
				var8.printStackTrace();
				this.queueLength = 0;
				this.touched.clear();
			}

			if(blocks != null) {
				synchronized(this.lock) {
					this.finished = ticket;
					this.lock.notifyAll();
				}
			}
		}
	}

	// from here on, until the main thread's part: only the light thread
	private int[] queue = new int[12288];
	private int queueLength;
	/** What each chunk's blocks were when last here: one that comes back changed may have left light in its neighbours. */
	private final Long2IntOpenHashMap seen = new Long2IntOpenHashMap();
	private static final int CHANGED = 0x5EED;
	private final LongOpenHashSet touched = new LongOpenHashSet();
	private long lastTouched = Long.MIN_VALUE;

	private static int slot(int chunkX, int chunkZ) {
		return (chunkX & 127) << 7 | chunkZ & 127;
	}

	/**
	 * The chunk's levels, or null if it isn't here or hasn't been worked out yet. Light doesn't enter such a chunk: it is
	 * let in when the chunk's turn comes, so the levels are always right for all the chunks that had theirs.
	 */
	private Levels levels(int chunkX, int chunkZ) {
		Levels levels = this.loaded.get(slot(chunkX, chunkZ));
		return levels != null && levels.hashes != null && levels.chunk.xPosition == chunkX && levels.chunk.zPosition == chunkZ ? levels : null;
	}

	private int get(int x, int y, int z) {
		if(y < 0 || y > 255) {
			return 0;
		}

		Levels levels = this.levels(x >> 4, z >> 4);
		short[] section = levels == null ? null : levels.sections[y >> 4];
		return section == null ? 0 : section[(y & 15) << 8 | (z & 15) << 4 | x & 15];
	}

	private void set(Levels levels, int x, int y, int z, int value) {
		short[] section = levels.sections[y >> 4];
		if(section == null) {
			section = levels.sections[y >> 4] = new short[4096];
		}

		section[(y & 15) << 8 | (z & 15) << 4 | x & 15] = (short)value;
		this.touch(x, y, z);
	}

	/** Notes the sections that show this block's light: its own, and for a block at the edge also those next to it. */
	private void touch(int x, int y, int z) {
		long section = PositionUtil.packBlock(x >> 4, y >> 4, z >> 4);
		if((x + 1 & 15) > 1 && (y + 1 & 15) > 1 && (z + 1 & 15) > 1) {
			if(section != this.lastTouched) {
				this.lastTouched = section;
				this.touched.add(section);
			}

			return;
		}

		for(int sectionY = Math.max(0, y - 1 >> 4); sectionY <= Math.min(15, y + 1 >> 4); ++sectionY) {
			for(int sectionZ = z - 1 >> 4; sectionZ <= z + 1 >> 4; ++sectionZ) {
				for(int sectionX = x - 1 >> 4; sectionX <= x + 1 >> 4; ++sectionX) {
					this.touched.add(PositionUtil.packBlock(sectionX, sectionY, sectionZ));
				}
			}
		}

	}

	private void publish() {
		this.lastTouched = Long.MIN_VALUE;
		if(!this.touched.isEmpty()) {
			this.changedSections.add(this.touched.toLongArray());
			this.touched.clear();
		}
	}

	private static int most(int one, int two) {
		return Math.max(one & 15, two & 15) | Math.max(one & 240, two & 240) | Math.max(one & 3840, two & 3840);
	}

	/** The same with the game's own block light << 12. */
	static int mostWithBlock(int one, int two) {
		return most(one, two) | Math.max(one & 61440, two & 61440);
	}

	/** On the main thread, without a copy of the world: what CeleritasWorldSlice.colouredLightAround answers. */
	static int around(World world, int x, int y, int z) {
		ColouredLight light = current;
		int levels = 0;

		for(int corner = 0; corner < 8 && light != null; ++corner) {
			int blockX = x + (corner & 1);
			int blockY = y + (corner >> 1 & 1);
			int blockZ = z + (corner >> 2);
			if(blockY >= 0 && blockY < 256) {
				levels = mostWithBlock(levels, light.get(blockX, blockY, blockZ) | world.getSavedLightValue(EnumSkyBlock.Block, blockX, blockY, blockZ) << 12);
			}
		}

		return levels;
	}

	/** What is left of a level after a step into a block with this opacity. */
	private static int dim(int value, int opacity) {
		int red = (value & 15) - opacity;
		int green = (value >> 4 & 15) - opacity;
		int blue = (value >> 8 & 15) - opacity;
		return (red > 0 ? red : 0) | (green > 0 ? green << 4 : 0) | (blue > 0 ? blue << 8 : 0);
	}

	private static int opacity(int id) {
		return Math.max(1, Block.lightOpacity[id]);
	}

	private void push(int x, int y, int z) {
		if(this.queueLength + 3 > this.queue.length) {
			this.queue = Arrays.copyOf(this.queue, this.queue.length * 2);
		}

		this.queue[this.queueLength++] = x;
		this.queue[this.queueLength++] = y;
		this.queue[this.queueLength++] = z;
	}

	/** A chunk that is new, or was sent again. Light alone being sent again changes no blocks, and so nothing here. */
	private void chunkArrived(Levels levels) {
		int[] hashes = new int[16];
		ExtendedBlockStorage[] storage = levels.chunk.getBlockStorageArray();
		int lowest = 16;
		int highest = -1;

		for(int section = 0; section < 16; ++section) {
			ExtendedBlockStorage blocks = storage[section];
			if(blocks != null) {
				NibbleArray extra = blocks.getBlockMSBArray();
				hashes[section] = Arrays.hashCode(blocks.getBlockLSBArray()) * 31 + (extra == null ? 0 : Arrays.hashCode(extra.getData()));
			}

			if(levels.hashes == null || levels.hashes[section] != hashes[section]) {
				lowest = Math.min(lowest, section);
				highest = section;
			}
		}

		long position = ChunkCoordIntPair.chunkXZ2Int(levels.chunk.xPosition, levels.chunk.zPosition);
		int all = Arrays.hashCode(hashes);
		boolean again = levels.hashes != null || this.seen.containsKey(position) && this.seen.get(position) != all;
		this.seen.put(position, all);
		levels.hashes = hashes;
		if(highest >= 0) {
			int x = levels.chunk.xPosition << 4;
			int z = levels.chunk.zPosition << 4;
			if(again) {
				this.workOut(x - REACH, Math.max(0, (lowest << 4) - REACH), z - REACH, x + 15 + REACH, Math.min(255, (highest << 4) + 15 + REACH), z + 15 + REACH);
			} else {
				this.lightNewChunk(levels, storage, x, z);
			}

			this.publish();
		}
	}

	/** A new chunk only adds light: its own, and what its neighbours shine into it. */
	private void lightNewChunk(Levels levels, ExtendedBlockStorage[] storage, int chunkX, int chunkZ) {
		for(int section = 0; section < 16; ++section) {
			ExtendedBlockStorage blocks = storage[section];
			if(blocks == null) {
				continue;
			}

			byte[] ids = blocks.getBlockLSBArray();
			NibbleArray extra = blocks.getBlockMSBArray();

			for(int index = 0; index < 4096; ++index) {
				int x = index & 15;
				int y = index >> 8;
				int z = index >> 4 & 15;
				int id = ids[index] & 255 | (extra == null ? 0 : extra.get(x, y, z) << 8);
				int emitted = EMIT[id];
				if(emitted != 0) {
					int worldX = chunkX + x;
					int worldY = (section << 4) + y;
					int worldZ = chunkZ + z;
					this.set(levels, worldX, worldY, worldZ, most(this.get(worldX, worldY, worldZ), emitted));
					byte same = ids[index];
					// the inside of a lava lake lights nothing its edge doesn't
					if(extra != null || x == 0 || x == 15 || y == 0 || y == 15 || z == 0 || z == 15 || ids[index - 1] != same || ids[index + 1] != same || ids[index - 16] != same || ids[index + 16] != same || ids[index - 256] != same || ids[index + 256] != same) {
						this.push(worldX, worldY, worldZ);
					}
				}
			}
		}

		for(int side = 0; side < 16; ++side) {
			this.pushColumn(chunkX - 1, chunkZ + side);
			this.pushColumn(chunkX + 16, chunkZ + side);
			this.pushColumn(chunkX + side, chunkZ - 1);
			this.pushColumn(chunkX + side, chunkZ + 16);
		}

		for(int index = 0; index < this.queueLength; index += 3) {
			int x = this.queue[index];
			int y = this.queue[index + 1];
			int z = this.queue[index + 2];
			int value = this.get(x, y, z);
			if((value & 3822) != 0) {
				this.spread(value, x - 1, y, z);
				this.spread(value, x + 1, y, z);
				this.spread(value, x, y - 1, z);
				this.spread(value, x, y + 1, z);
				this.spread(value, x, y, z - 1);
				this.spread(value, x, y, z + 1);
			}
		}

		this.queueLength = 0;
	}

	private void pushColumn(int x, int z) {
		Levels levels = this.levels(x >> 4, z >> 4);
		if(levels != null) {
			for(int y = 0; y < 256; ++y) {
				short[] section = levels.sections[y >> 4];
				if(section == null) {
					y |= 15;
				} else if(section[(y & 15) << 8 | (z & 15) << 4 | x & 15] != 0) {
					this.push(x, y, z);
				}
			}
		}
	}

	private void spread(int from, int x, int y, int z) {
		if(y >= 0 && y < 256) {
			Levels levels = this.levels(x >> 4, z >> 4);
			if(levels != null) {
				ExtendedBlockStorage blocks = levels.chunk.getBlockStorageArray()[y >> 4];
				int value = dim(from, blocks == null ? 1 : opacity(blocks.getExtBlockID(x & 15, y & 15, z & 15)));
				if(value != 0) {
					int old = this.get(x, y, z);
					int now = most(old, value);
					if(now != old) {
						this.set(levels, x, y, z, now);
						this.push(x, y, z);
					}
				}
			}
		}
	}

	private void blocksChanged(int[][] blocks) {
		boolean[] done = new boolean[blocks.length];

		for(int index = 0; index < blocks.length; ++index) {
			// in the dark, a block that doesn't shine changes nothing
			done[index] = this.isDark(blocks[index]);
			Levels levels = this.levels(blocks[index][0] >> 4, blocks[index][2] >> 4);
			if(levels != null) {
				this.seen.put(ChunkCoordIntPair.chunkXZ2Int(levels.chunk.xPosition, levels.chunk.zPosition), CHANGED);
				if(levels.hashes != null) {
					levels.hashes[blocks[index][1] >> 4] = CHANGED;
				}
			}
		}

		for(int index = 0; index < blocks.length; ++index) {
			if(!done[index]) {
				int[] box = new int[6];

				for(int axis = 0; axis < 3; ++axis) {
					box[axis] = blocks[index][axis] - REACH;
					box[axis + 3] = blocks[index][axis] + REACH;
				}

				for(int other = index + 1; other < blocks.length; ++other) {
					if(!done[other]) {
						int[] both = new int[6];
						long cells = 1L;

						for(int axis = 0; axis < 3; ++axis) {
							both[axis] = Math.min(box[axis], blocks[other][axis] - REACH);
							both[axis + 3] = Math.max(box[axis + 3], blocks[other][axis] + REACH);
							cells *= (long)(both[axis + 3] - both[axis] + 1);
						}

						if(cells <= MOST_CELLS_MERGED) {
							box = both;
							done[other] = true;
						}
					}
				}

				this.workOut(box[0], Math.max(0, box[1]), box[2], box[3], Math.min(255, box[4]), box[5]);
			}
		}

		this.publish();
	}

	private boolean isDark(int[] block) {
		int x = block[0];
		int y = block[1];
		int z = block[2];
		Levels levels = this.levels(x >> 4, z >> 4);
		if(levels == null) {
			return true;
		}

		ExtendedBlockStorage blocks = levels.chunk.getBlockStorageArray()[y >> 4];
		return (blocks == null || EMIT[blocks.getExtBlockID(x & 15, y & 15, z & 15)] == 0) && (this.get(x, y, z) | this.get(x - 1, y, z) | this.get(x + 1, y, z) | this.get(x, y - 1, z) | this.get(x, y + 1, z) | this.get(x, y, z - 1) | this.get(x, y, z + 1)) == 0;
	}

	/**
	 * Works out a box again from its light sources and the light around it, which can't depend on what is inside: the box
	 * reaches past whatever changed. This happens beside the levels in use, so that only blocks whose light did change are
	 * written, and only what shows them is built again.
	 */
	private void workOut(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		int wide = maxX - minX + 3;
		int deep = maxZ - minZ + 3;
		int layer = wide * deep;
		int cells = layer * (maxY - minY + 3);
		short[] now = new short[cells];
		// 16 and more lets nothing through: the shell around the box only shines in
		byte[] opacities = new byte[cells];
		Arrays.fill(opacities, (byte)16);
		int[] waiting = new int[Math.max(4096, cells / 4)];
		int count = 0;

		for(int z = minZ - 1; z <= maxZ + 1; ++z) {
			for(int x = minX - 1; x <= maxX + 1; ++x) {
				Levels levels = this.levels(x >> 4, z >> 4);
				if(levels == null) {
					continue;
				}

				ExtendedBlockStorage[] storage = levels.chunk.getBlockStorageArray();
				boolean edge = x < minX || x > maxX || z < minZ || z > maxZ;

				for(int y = Math.max(0, minY - 1); y <= Math.min(255, maxY + 1); ++y) {
					int cell = (y - minY + 1) * layer + (z - minZ + 1) * wide + x - minX + 1;
					int value;
					if(edge || y < minY || y > maxY) {
						short[] section = levels.sections[y >> 4];
						value = section == null ? 0 : section[(y & 15) << 8 | (z & 15) << 4 | x & 15];
					} else {
						ExtendedBlockStorage blocks = storage[y >> 4];
						int id = blocks == null ? 0 : blocks.getExtBlockID(x & 15, y & 15, z & 15);
						opacities[cell] = (byte)Math.min(16, opacity(id));
						value = EMIT[id];
					}

					if(value != 0) {
						now[cell] = (short)value;
						if(count == waiting.length) {
							waiting = Arrays.copyOf(waiting, count * 2);
						}

						waiting[count++] = cell;
					}
				}
			}
		}

		int[] steps = new int[]{-1, 1, -wide, wide, -layer, layer};

		for(int index = 0; index < count; ++index) {
			int cell = waiting[index];
			int value = now[cell];
			if((value & 3822) != 0) {
				for(int side = 0; side < 6; ++side) {
					int next = cell + steps[side];
					if(next >= 0 && next < cells && opacities[next] < 16) {
						int old = now[next];
						int bright = most(old, dim(value, opacities[next]));
						if(bright != old) {
							now[next] = (short)bright;
							if(count == waiting.length) {
								waiting = Arrays.copyOf(waiting, count * 2);
							}

							waiting[count++] = next;
						}
					}
				}
			}
		}

		for(int z = minZ; z <= maxZ; ++z) {
			for(int x = minX; x <= maxX; ++x) {
				Levels levels = this.levels(x >> 4, z >> 4);
				if(levels != null) {
					for(int y = minY; y <= maxY; ++y) {
						int value = now[(y - minY + 1) * layer + (z - minZ + 1) * wide + x - minX + 1];
						short[] section = levels.sections[y >> 4];
						if(value != (section == null ? 0 : section[(y & 15) << 8 | (z & 15) << 4 | x & 15])) {
							this.set(levels, x, y, z, value);
						}
					}
				}
			}
		}

	}

	// ---- the land (chunk-building threads)

	/** Glowing blocks that are mostly stone are lit like the stone around them, not flat and white. */
	static boolean isLitLikeStone(int id) {
		return id == Block.oreRedstoneGlowing.blockID || id == Block.furnaceBurning.blockID;
	}

	/** The levels a section's copy shows, or null for none. They are read as they are when the section is built. */
	static short[] sectionLevels(Chunk chunk, int section) {
		Levels levels = chunk.colouredLight;
		return levels == null ? null : levels.sections[section];
	}

	/**
	 * How much of a channel there is (0 to 1) where the brightest has this level. Every channel loses one level a block, so
	 * the gap between them stays as it was at the source; reading it against 15 keeps the colour the same at any distance.
	 * Dim lights are read against their own level, or they would hardly have a colour.
	 */
	static float share(int level, int brightest) {
		return Math.max(0.0F, 1.0F - (float)(brightest - level) / (float)Math.max(brightest, 10));
	}

	/**
	 * The colour that goes with it. Squared, as in Silver Edition: light is mixed as it is seen, not as it is counted. The
	 * Colour Strength setting is a power on top of this, put on when things are drawn, so changing it builds nothing again.
	 */
	private static float hue(int level, int brightest) {
		float share = share(level, brightest);
		return share * share;
	}

	/**
	 * A vertex's light for the terrain shader: block | sky << 8 | colour << 16 (5 bits red, 6 green, 5 blue).
	 *
	 * packed: block | sky << 16, before dynamic lights. around: the most of each channel in the 8 blocks around the vertex,
	 * and the most of the game's own block light << 12. lights: DynamicLights.near, or null; the colour where lights meet is
	 * each light's colour, weighed by how bright it is there.
	 */
	static int vertexLight(int packed, int around, boolean glowing, double[] lights, double x, double y, double z) {
		int block = Math.min(240, packed & '\uffff');
		int sky = packed >>> 16 & 255;
		int levels = around & 4095;
		float red = 1.0F;
		float green = 1.0F;
		float blue = 1.0F;
		if(levels != 0 && !glowing) {
			int brightest = Math.max(levels & 15, Math.max(levels >> 4 & 15, levels >> 8));
			int vanilla = around >> 12 & 15;
			// the lights that are brighter here than in the game
			if(brightest > vanilla) {
				block = vanilla == 0 ? Math.max(block, brightest * 12) : Math.min(240, block * brightest / vanilla);
			}

			red = hue(levels & 15, brightest);
			green = hue(levels >> 4 & 15, brightest);
			blue = hue(levels >> 8, brightest);
		}

		if(lights != null) {
			float total = (float)block;
			float redLight = red * total;
			float greenLight = green * total;
			float blueLight = blue * total;

			for(int index = 0; index < lights.length; index += DynamicLights.STRIDE) {
				float level = (float)DynamicLights.level(x - lights[index], y - lights[index + 1], z - lights[index + 2], lights[index + 3]) * 16.0F;
				if(level > 0.0F) {
					block = Math.max(block, Math.min(240, (int)level));
					// lights that stand in the world count for more
					level *= LightTuning.HELD_COLOUR;
					redLight += (float)(lights[index + 4] * lights[index + 4]) * level;
					greenLight += (float)(lights[index + 5] * lights[index + 5]) * level;
					blueLight += (float)(lights[index + 6] * lights[index + 6]) * level;
					total += level;
				}
			}

			if(total > 0.0F && !glowing) {
				red = redLight / total;
				green = greenLight / total;
				blue = blueLight / total;
			}
		}

		int colour = glowing ? WHITE : Math.round(red * 31.0F) << 11 | Math.round(green * 63.0F) << 5 | Math.round(blue * 31.0F);
		return block | sky << 8 | colour << 16;
	}

	// ---- mobs, items, block entities, particles and the hand (main thread)

	private static final FloatBuffer TINT = BufferUtils.createFloatBuffer(4);
	private static final float[] tint = new float[3];
	private static final float[] mix = new float[4];
	private static int whiteTexture;
	private static boolean tinting;

	/** The light a block gives off (red | green << 4 | blue << 8), as a dynamic light too; the game's own level when off. */
	static int emitted(int id) {
		int level = Block.lightValue[id];
		return current != null ? EMIT[id] : level | level << 4 | level << 8;
	}

	/** Burning powder, for lit TNT. */
	static int warm(int level) {
		return current == null ? level | level << 4 | level << 8 : level | Math.round((float)level * 0.93F) << 4 | Math.round((float)level * 0.8F) << 8;
	}

	/** The glow of a Blaze. */
	static int ember(int level) {
		return current == null ? level | level << 4 | level << 8 : level | Math.round((float)level * 0.75F) << 4 | Math.round((float)level * 0.4F) << 8;
	}

	/** Raises packed light (block | sky << 16) at a block to our level, for the lights that are brighter here than in the game. */
	static int raise(World world, int x, int y, int z, int packed) {
		ColouredLight light = current;
		if(light != null && light.world == world) {
			int levels = light.get(x, y, z);
			int block = Math.max(levels & 15, Math.max(levels >> 4 & 15, levels >> 8 & 15)) << 4;
			if(block > (packed & '\uffff')) {
				return packed & -65536 | block;
			}
		}

		return packed;
	}

	/** Works out into tint what coloured light does to something drawn with this packed light; false for nothing. */
	private static boolean findTint(World world, double x, double y, double z, int packed) {
		ColouredLight light = current;
		int block = Math.min(240, packed & '\uffff');
		float strength = Minecraft.getMinecraft().gameSettings.colourStrength;
		if(light == null || light.world != world || block == 0 || strength <= 0.0F) {
			return false;
		}

		int minX = MathHelper.floor_double(x - 0.5D);
		int minY = MathHelper.floor_double(y - 0.5D);
		int minZ = MathHelper.floor_double(z - 0.5D);
		int levels = 0;

		for(int corner = 0; corner < 8; ++corner) {
			levels = most(levels, light.get(minX + (corner & 1), minY + (corner >> 1 & 1), minZ + (corner >> 2)));
		}

		int brightest = Math.max(levels & 15, Math.max(levels >> 4 & 15, levels >> 8));
		mix[0] = brightest == 0 ? 0.0F : hue(levels & 15, brightest) * (float)brightest;
		mix[1] = brightest == 0 ? 0.0F : hue(levels >> 4 & 15, brightest) * (float)brightest;
		mix[2] = brightest == 0 ? 0.0F : hue(levels >> 8, brightest) * (float)brightest;
		mix[3] = (float)brightest;
		DynamicLights.addColours(x, y, z, mix);
		if(mix[3] <= 0.0F) {
			return false;
		}

		// as the terrain shader does: only what block light adds to the sky's light has the colour
		int[] lightmap = Minecraft.getMinecraft().entityRenderer.lightmapColours();
		int row = Math.min(15, packed >>> 20) << 4;
		int low = block >> 4;
		int high = Math.min(15, low + 1);
		float part = (float)(block & 15) / 16.0F;
		boolean changes = false;

		for(int channel = 0; channel < 3; ++channel) {
			int shift = 16 - channel * 8;
			float skyOnly = (float)(lightmap[row] >> shift & 255);
			float all = (float)(lightmap[row + low] >> shift & 255) * (1.0F - part) + (float)(lightmap[row + high] >> shift & 255) * part;
			float colour = mix[channel] / mix[3];
			if(strength != 1.0F) {
				colour = (float)Math.pow((double)colour, (double)strength);
			}

			tint[channel] = all <= skyOnly ? 1.0F : 1.0F - (all - skyOnly) / all * (1.0F - colour);
			changes |= tint[channel] < 0.995F;
		}

		return changes;
	}

	/**
	 * Everything drawn from here to tintOff is multiplied by the colour of the light at this place: the third texture unit
	 * does it, so it works for every model, whatever colours it sets itself.
	 */
	static void tintAt(World world, double x, double y, double z, int packed) {
		if(!findTint(world, x, y, z, packed)) {
			tintOff();
			return;
		}

		OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE2);
		if(!tinting) {
			tinting = true;
			GL11.glEnable(GL11.GL_TEXTURE_2D);
			if(whiteTexture == 0) {
				whiteTexture = GL11.glGenTextures();
				GL11.glBindTexture(GL11.GL_TEXTURE_2D, whiteTexture);
				ByteBuffer white = BufferUtils.createByteBuffer(4);
				white.putInt(-1).flip();
				GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, 1, 1, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, white);
				GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
				GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
			} else {
				GL11.glBindTexture(GL11.GL_TEXTURE_2D, whiteTexture);
			}

			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL13.GL_COMBINE);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_RGB, GL11.GL_MODULATE);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_RGB, GL13.GL_PREVIOUS);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_RGB, GL11.GL_SRC_COLOR);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE1_RGB, GL13.GL_CONSTANT);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND1_RGB, GL11.GL_SRC_COLOR);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_COMBINE_ALPHA, GL11.GL_REPLACE);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_SOURCE0_ALPHA, GL13.GL_PREVIOUS);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL13.GL_OPERAND0_ALPHA, GL11.GL_SRC_ALPHA);
		}

		TINT.clear();
		TINT.put(tint[0]).put(tint[1]).put(tint[2]).put(1.0F).flip();
		GL11.glTexEnv(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_COLOR, TINT);
		OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
	}

	static void tintOff() {
		if(tinting) {
			tinting = false;
			OpenGlHelper.setActiveTexture(GL13.GL_TEXTURE2);
			GL11.glTexEnvi(GL11.GL_TEXTURE_ENV, GL11.GL_TEXTURE_ENV_MODE, GL11.GL_MODULATE);
			GL11.glDisable(GL11.GL_TEXTURE_2D);
			OpenGlHelper.setActiveTexture(OpenGlHelper.defaultTexUnit);
		}
	}

	/** Before a mob, item or other entity is drawn, unless it shines itself. */
	static void tintEntity(Entity entity, double x, double y, double z, int packed) {
		if(current != null && !entity.isBurning() && !(entity instanceof EntityLightningBolt) && !(entity instanceof EntityBlaze) && !(entity instanceof EntityItem && DynamicLights.emitted(((EntityItem)entity).getEntityItem()) != 0)) {
			if(entity instanceof EntityHanging) {
				// a painting's light is read above its top edge, which is often inside the ceiling
				packed = entity.worldObj.getLightBrightnessForSkyBlocks(MathHelper.floor_double(x), MathHelper.floor_double(y), MathHelper.floor_double(z), 0);
			} else {
				y += (double)entity.height * 0.5D;
			}

			tintAt(entity.worldObj, x, y, z, packed);
		}
	}

	/** Before a block entity is drawn, unless its block shines itself. */
	static void tintBlockEntity(TileEntity entity, World world, int packed) {
		if(current != null) {
			Block block = Block.blocksList[world.getBlockId(entity.xCoord, entity.yCoord, entity.zCoord)];
			if(block == null || Block.lightValue[block.blockID] == 0) {
				tintAt(world, (double)entity.xCoord + 0.5D, (double)entity.yCoord + 0.5D, (double)entity.zCoord + 0.5D, packed);
			}
		}
	}

	/** Draws a particle in the colour of the light around it, unless it shines itself. */
	static void renderParticle(EntityFX particle, Tessellator tessellator, float partialTicks, float x, float xz, float z, float yz, float xy, int packed) {
		if(current == null || particle instanceof EntityFlameFX || particle instanceof EntityLavaFX || particle instanceof EntityPortalFX || !findTint(particle.worldObj, particle.posX, particle.posY, particle.posZ, packed)) {
			particle.renderParticle(tessellator, partialTicks, x, xz, z, yz, xy);
			return;
		}

		float red = particle.particleRed;
		float green = particle.particleGreen;
		float blue = particle.particleBlue;
		particle.particleRed = red * tint[0];
		particle.particleGreen = green * tint[1];
		particle.particleBlue = blue * tint[2];
		particle.renderParticle(tessellator, partialTicks, x, xz, z, yz, xy);
		particle.particleRed = red;
		particle.particleGreen = green;
		particle.particleBlue = blue;
	}
}
