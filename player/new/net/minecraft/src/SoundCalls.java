package net.minecraft.src;

import java.net.URL;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import paulscode.sound.SoundSystem;

/**
 * Passes the game's calls to the sound system on from a thread of their own, in the order they were made.
 *
 * Any call to the sound system may have to wait while it reads and unpacks a sound file, and it was the game that
 * waited: up to 70 ms the first time a mob made its sound. Now no call waits. Whether something is playing is answered
 * from what the sound system last said, and asked again in the background.
 *
 * Obsidian Edition: the idea and the outline come from Minecraft Silver Edition's McplusSoundThread (MIT licence, see
 * docs/licences/SILVER.md).
 */
final class SoundCalls {
	private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(var0 -> {
		Thread var1 = new Thread(var0, "Sound calls");
		var1.setDaemon(true);
		return var1;
	});
	/** A long file (music, a record) takes a moment to begin, and the sound system says it isn't playing until then. */
	private static final long STARTING_NANOS = 1000000000L;
	private static final long LONGEST_CLEANUP_SECONDS = 10L;

	/** What is known about a sound with a lasting name: music, a record, or a minecart. */
	private static final class State {
		volatile boolean playing;
		volatile boolean asked;
		/** How often it was started or stopped: an answer from before the last time no longer counts. */
		volatile int changes;
		volatile long since;
	}

	private final SoundSystem sound;
	private final ConcurrentHashMap<String, State> states = new ConcurrentHashMap<String, State>();
	private final AtomicReference<float[]> newestListener = new AtomicReference<float[]>();
	private float[] lastListener;

	SoundCalls(SoundSystem var1) {
		this.sound = var1;
	}

	private static void later(Runnable var0) {
		THREAD.execute(() -> {
			try {
				var0.run();
			} catch (Throwable var2) {
				Minecraft.getMinecraft().getLogAgent().logWarning("Sound: " + var2);
			}
		});
	}

	private void started(String var1) {
		// The hundreds of one-off sounds are never asked about.
		if(!var1.startsWith("sound_")) {
			State var2 = this.states.computeIfAbsent(var1, var0 -> new State());
			++var2.changes;
			var2.since = System.nanoTime();
			var2.playing = true;
		}
	}

	private void stopped(String var1) {
		State var2 = this.states.remove(var1);
		if(var2 != null) {
			++var2.changes;
			var2.playing = false;
		}
	}

	/** Whether it was playing a moment ago. One that has just been started counts as playing. */
	boolean playing(String var1) {
		State var2 = this.states.get(var1);
		if(var2 == null) {
			return false;
		}

		if(!var2.asked && System.nanoTime() - var2.since > STARTING_NANOS) {
			int var3 = var2.changes;
			var2.asked = true;
			later(() -> {
				boolean var4 = true;

				try {
					var4 = this.sound.playing(var1);
				} finally {
					if(!var4 && var2.changes == var3) {
						var2.playing = false;
					}

					var2.asked = false;
				}
			});
		}

		return var2.playing;
	}

	void newSource(boolean var1, String var2, URL var3, String var4, boolean var5, float var6, float var7, float var8, int var9, float var10) {
		later(() -> this.sound.newSource(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10));
	}

	void newStreamingSource(boolean var1, String var2, URL var3, String var4, boolean var5, float var6, float var7, float var8, int var9, float var10) {
		later(() -> this.sound.newStreamingSource(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10));
	}

	void backgroundMusic(String var1, URL var2, String var3, boolean var4) {
		this.started(var1);
		later(() -> this.sound.backgroundMusic(var1, var2, var3, var4));
	}

	void play(String var1) {
		this.started(var1);
		later(() -> this.sound.play(var1));
	}

	void stop(String var1) {
		this.stopped(var1);
		later(() -> this.sound.stop(var1));
	}

	void pause(String var1) {
		this.stopped(var1);
		later(() -> this.sound.pause(var1));
	}

	void setPitch(String var1, float var2) {
		later(() -> this.sound.setPitch(var1, var2));
	}

	void setVolume(String var1, float var2) {
		later(() -> this.sound.setVolume(var1, var2));
	}

	void setLooping(String var1, boolean var2) {
		later(() -> this.sound.setLooping(var1, var2));
	}

	void setPosition(String var1, float var2, float var3, float var4) {
		later(() -> this.sound.setPosition(var1, var2, var3, var4));
	}

	void setVelocity(String var1, float var2, float var3, float var4) {
		later(() -> this.sound.setVelocity(var1, var2, var3, var4));
	}

	/** Every frame: where the player's ears are, which way they face and which way is up. Only the newest is passed on, and only a new one. */
	void setListener(float... var1) {
		if(!Arrays.equals(var1, this.lastListener)) {
			this.lastListener = var1;
			if(this.newestListener.getAndSet(var1) == null) {
				later(() -> {
					float[] var2 = this.newestListener.getAndSet(null);
					this.sound.setListenerPosition(var2[0], var2[1], var2[2]);
					this.sound.setListenerOrientation(var2[3], var2[4], var2[5], var2[6], var2[7], var2[8]);
				});
			}
		}
	}

	/** Shuts the sound system down. Waits until it has, since another may only start after that. */
	void cleanup() {
		CountDownLatch var1 = new CountDownLatch(1);
		later(() -> {
			try {
				this.sound.cleanup();
			} finally {
				var1.countDown();
			}
		});

		try {
			var1.await(LONGEST_CLEANUP_SECONDS, TimeUnit.SECONDS);
		} catch (InterruptedException var3) {
			Thread.currentThread().interrupt();
		}
	}
}
