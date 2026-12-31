package net.minecraft.src;

import java.util.Random;

/**
 * Obsidian Edition: gives exactly the numbers of java.util.Random, whose way is laid down in its documentation, but without
 * its safety for use by several threads at once, which costs most of its time. For making land, by one thread.
 */
final class FastRandom extends Random {
	private static final long MULTIPLIER = 25214903917L;
	private static final long MASK = (1L << 48) - 1L;
	private long state;

	FastRandom() {
		this.setSeed(System.nanoTime() ^ (long)System.identityHashCode(this) << 20);
	}

	FastRandom(long var1) {
		super(0L);
		this.setSeed(var1);
	}

	public void setSeed(long var1) {
		// also makes nextGaussian forget the number it holds
		super.setSeed(var1);
		this.state = (var1 ^ MULTIPLIER) & MASK;
	}

	/** Where it is in its row of numbers, so that another one can go on from there. */
	long where() {
		return this.state;
	}

	void goOnFrom(long var1) {
		this.state = var1;
	}

	protected int next(int var1) {
		long var2 = this.state * MULTIPLIER + 11L & MASK;
		this.state = var2;
		return (int)(var2 >>> 48 - var1);
	}

	public int nextInt() {
		return this.next(32);
	}

	public int nextInt(int var1) {
		if(var1 <= 0) {
			throw new IllegalArgumentException("bound must be positive");
		}

		int var2 = this.next(31);
		if((var1 & var1 - 1) == 0) {
			return (int)((long)var1 * (long)var2 >> 31);
		}

		int var3 = var2 % var1;

		while(var2 - var3 + (var1 - 1) < 0) {
			var2 = this.next(31);
			var3 = var2 % var1;
		}

		return var3;
	}

	public long nextLong() {
		return ((long)this.next(32) << 32) + (long)this.next(32);
	}

	public boolean nextBoolean() {
		return this.next(1) != 0;
	}

	public float nextFloat() {
		return (float)this.next(24) / (float)(1 << 24);
	}

	public double nextDouble() {
		return (double)(((long)this.next(26) << 27) + (long)this.next(27)) * (1.0D / (double)(1L << 53));
	}
}
