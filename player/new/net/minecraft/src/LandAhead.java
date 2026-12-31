package net.minecraft.src;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Obsidian Edition: makes or reads chunks ahead on other threads while the world's thread goes on. Only what doesn't touch the
 * world is done here: the bare land (LandMaker.beginChunk), or reading a saved chunk and unpacking it. The rest still happens on
 * the world's thread and in the same order, so the land is the same. The idea is from C2ME (LGPL-3.0, docs/licences/C2ME.md).
 *
 * Everything but the jobs themselves is used by the world's thread only.
 */
final class LandAhead {
	/** So many chunks are kept ready at most. */
	static final int MOST = 96;
	private static final int THREADS = Math.max(1, Math.min(2, Runtime.getRuntime().availableProcessors() / 2 - 1));
	private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(THREADS, THREADS, 20L, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(), new ThreadFactory() {
		public Thread newThread(Runnable work) {
			Thread thread = new Thread(work, "Land");
			thread.setDaemon(true);
			thread.setPriority(3);
			return thread;
		}
	});

	static {
		POOL.allowCoreThreadTimeOut(true);
	}

	private static final int WAITS = 0;
	private static final int RUNS = 1;
	private static final int READY = 2;
	/** Taken by the world's thread, or not needed any more. */
	private static final int GONE = 3;

	private final World world;
	private final AnvilChunkLoader loader;
	private final LandMaker maker;
	/** Makers that no thread uses just now. */
	private final ConcurrentLinkedQueue<LandMaker> makers = new ConcurrentLinkedQueue<LandMaker>();
	private final LongHashMap jobs = new LongHashMap();
	private final ArrayList<Job> list = new ArrayList<Job>();
	private int round;
	private boolean closed;

	private final class Job extends AtomicInteger implements Runnable {
		private final int x;
		private final int z;
		private int round;
		/** The chunk, still without what lives and stands in it if it was saved. Null if this couldn't be done here. */
		private Chunk chunk;
		/** What was saved of it, or null for new land. */
		private NBTTagCompound saved;

		private Job(int x, int z) {
			this.x = x;
			this.z = z;
		}

		public void run() {
			if(!this.compareAndSet(WAITS, RUNS)) {
				return;
			}

			try {
				this.saved = LandAhead.this.loader.readSaved(this.x, this.z);
				if(this.saved != null) {
					this.chunk = LandAhead.this.loader.beginChunk(LandAhead.this.world, this.x, this.z, this.saved);
				} else {
					LandMaker own = LandAhead.this.makers.poll();
					if(own == null) {
						own = LandAhead.this.maker.another();
					}

					this.chunk = own.beginChunk(this.x, this.z);
					LandAhead.this.makers.add(own);
				}
			} catch (Throwable problem) {
				// the world's thread does it again in the usual way, which also reports what is wrong
				this.chunk = null;
			}

			synchronized(this) {
				this.set(READY);
				this.notifyAll();
			}
		}

		private void await() {
			boolean interrupted = false;
			synchronized(this) {
				while(this.get() == RUNS) {
					try {
						this.wait();
					} catch (InterruptedException e) {
						interrupted = true;
					}
				}
			}

			if(interrupted) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private LandAhead(World world, AnvilChunkLoader loader, LandMaker maker) {
		this.world = world;
		this.loader = loader;
		this.maker = maker;
	}

	/** Null where it can't be used. */
	static LandAhead of(World world, IChunkLoader loader, IChunkProvider maker) {
		return loader instanceof AnvilChunkLoader && maker instanceof LandMaker ? new LandAhead(world, (AnvilChunkLoader)loader, (LandMaker)maker) : null;
	}

	/** A new round of asking: what isn't asked for again until forgetOthers is dropped then. */
	void begin() {
		++this.round;
	}

	/** This chunk, which isn't loaded, will be needed soon. */
	void ask(int x, int z) {
		if(this.closed) {
			return;
		}

		long key = ChunkCoordIntPair.chunkXZ2Int(x, z);
		Job job = (Job)this.jobs.getValueByKey(key);
		if(job == null) {
			job = new Job(x, z);
			this.jobs.add(key, job);
			this.list.add(job);
			POOL.execute(job);
		}

		job.round = this.round;
	}

	boolean isReady(int x, int z) {
		Job job = (Job)this.jobs.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(x, z));
		return job != null && job.get() == READY;
	}

	/** Whether a thread is at it just now, so that starting it again would be work for nothing. */
	boolean isRunning(int x, int z) {
		Job job = (Job)this.jobs.getValueByKey(ChunkCoordIntPair.chunkXZ2Int(x, z));
		return job != null && job.get() == RUNS;
	}

	void forgetOthers() {
		if(this.list.isEmpty()) {
			return;
		}

		int kept = 0;
		for(int i = 0; i < this.list.size(); ++i) {
			Job job = this.list.get(i);
			if(job.round == this.round && job.get() != GONE) {
				this.list.set(kept++, job);
			} else if(job.get() != GONE) {
				this.jobs.remove(ChunkCoordIntPair.chunkXZ2Int(job.x, job.z));
				this.drop(job);
			}
		}

		this.list.subList(kept, this.list.size()).clear();
	}

	private void drop(Job job) {
		if(job.compareAndSet(WAITS, GONE)) {
			POOL.remove(job);
		}
	}

	/** The finished chunk, or null if it has to be loaded or made in the usual way. */
	Chunk take(int x, int z) {
		if(this.list.isEmpty()) {
			return null;
		}

		Job job = (Job)this.jobs.remove(ChunkCoordIntPair.chunkXZ2Int(x, z));
		if(job == null) {
			return null;
		}

		if(job.compareAndSet(WAITS, GONE)) {
			POOL.remove(job);
			this.list.remove(job);
			return null;
		}

		job.await();
		job.set(GONE);
		this.list.remove(job);
		if(job.chunk == null) {
			return null;
		}

		if(job.saved != null) {
			this.loader.finishChunk(this.world, job.chunk, job.saved);
			job.chunk.lastSaveTime = this.world.getTotalWorldTime();
			this.maker.recreateStructures(x, z);
			return job.chunk;
		}

		job.chunk.unseen = true;
		return this.maker.finishChunk(job.chunk);
	}

	/** Before the world's files are closed: nothing may read them any more afterwards. */
	void close() {
		this.closed = true;
		for(Job job : this.list) {
			this.drop(job);
			job.await();
		}

		Iterator<Job> all = this.list.iterator();
		while(all.hasNext()) {
			Job job = all.next();
			this.jobs.remove(ChunkCoordIntPair.chunkXZ2Int(job.x, job.z));
		}

		this.list.clear();
	}
}
