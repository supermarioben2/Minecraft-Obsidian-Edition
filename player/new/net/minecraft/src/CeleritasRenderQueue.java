package net.minecraft.src;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.LockSupport;

/**
 * Work a chunk-building thread hands to the main thread: blocks that can only be drawn there. The main thread runs it
 * between frames (RenderGlobal.updateRenderers), and while it waits for chunk builds.
 *
 * Obsidian Edition: ported from Angelica's AngelicaRenderQueue (https://github.com/GTNewHorizons/Angelica), licensed under
 * the GNU Lesser General Public License v3.0. See docs/licences/ANGELICA.md.
 */
final class CeleritasRenderQueue {
	private static volatile Thread mainThread;
	private static final Queue<Runnable> TASKS = new ConcurrentLinkedQueue<Runnable>();
	private static volatile int lastFrameTasksRan;
	private static volatile long lastFrameTimeNs;

	private CeleritasRenderQueue() {
	}

	/** Called on the main thread when Celeritas starts. */
	static void setMainThread() {
		mainThread = Thread.currentThread();
	}

	static boolean isMainThread() {
		return Thread.currentThread() == mainThread;
	}

	static int getQueueDepth() {
		return TASKS.size();
	}

	static int getLastFrameTasksRan() {
		return lastFrameTasksRan;
	}

	static long getLastFrameTimeNs() {
		return lastFrameTimeNs;
	}

	static void recordFrameStats(int var0, long var1) {
		lastFrameTasksRan = var0;
		lastFrameTimeNs = var1;
	}

	static final Executor EXECUTOR = new Executor() {
		public void execute(Runnable var1) {
			if(CeleritasRenderQueue.isMainThread()) {
				var1.run();
			} else {
				CeleritasRenderQueue.TASKS.add(var1);
				Thread var2 = CeleritasRenderQueue.mainThread;
				if(var2 != null) {
					LockSupport.unpark(var2);
				}
			}
		}
	};

	static int processTasks(int var0) {
		int var1;
		for(var1 = 0; var1 < var0; ++var1) {
			Runnable var2 = (Runnable)TASKS.poll();
			if(var2 == null) {
				break;
			}

			var2.run();
		}

		return var1;
	}
}
