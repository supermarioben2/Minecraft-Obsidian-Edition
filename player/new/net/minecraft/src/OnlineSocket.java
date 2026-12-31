package net.minecraft.src;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.incubator.codec.quic.QuicStreamChannel;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketTimeoutException;
import java.util.ArrayDeque;
import java.util.concurrent.TimeUnit;

/**
 * Obsidian Edition: one guest of a world that is open online, as the socket TcpConnection expects. The bytes come from and go to
 * the relay's stream directly, so no port is ever opened on this computer, and little is kept waiting between the server and
 * the relay: TcpConnection.hasRoomForChunks can then tell how fast the guest's connection really is.
 *
 * The guest's own address is not known here, and nothing asks for it.
 */
final class OnlineSocket extends Socket {
	private static final int MOST_UNREAD = 65536;
	private static final int MOST_UNSENT = 65536;
	private static final int SEND_AT = 16384;
	private static final long LONGEST_WRITE_NS = 30000000000L;
	private static final SocketAddress NOWHERE = InetSocketAddress.createUnresolved("online", 0);
	private final QuicStreamChannel stream;
	private final Object lock = new Object();
	private final ArrayDeque received = new ArrayDeque();
	private int unread;
	private int readAt;
	private int unsent;
	private boolean ended;
	private boolean closed;
	private volatile int timeout;
	/** Until the host's game has let this player in, only the packets of logging in are read at all (Packet.readPacket). */
	private volatile boolean letIn;
	private final InputStream in = new In();
	private final OutputStream out = new Out();
	private final ChannelFutureListener sent = new ChannelFutureListener() {
		public void operationComplete(ChannelFuture var1) {
			if(!var1.isSuccess()) {
				OnlineSocket.this.end();
			}
		}
	};

	OnlineSocket(QuicStreamChannel var1) {
		this.stream = var1;
	}

	void letIn() {
		this.letIn = true;
	}

	/** Logging in needs six kinds of packets. Strangers can't make the game read any other, such as items with packed data. */
	boolean mayReceive(int var1) {
		return this.letIn || var1 == 0 || var1 == 2 || var1 == 205 || var1 == 250 || var1 == 252 || var1 == 254;
	}

	/** Network thread: bytes from the guest. */
	void receive(ByteBuf var1) {
		int var2 = var1.readableBytes();
		if(var2 > 0) {
			byte[] var3 = new byte[var2];
			var1.readBytes(var3);
			synchronized(this.lock) {
				if(!this.closed) {
					this.received.add(var3);
					this.unread += var2;
					if(this.unread > MOST_UNREAD) {
						this.stream.config().setAutoRead(false);
					}

					this.lock.notifyAll();
				}
			}
		}
	}

	/** Network thread: the guest or the relay closed the connection. */
	void end() {
		synchronized(this.lock) {
			this.ended = true;
			this.lock.notifyAll();
		}
	}

	private int read(byte[] var1, int var2, int var3) throws IOException {
		if(var3 == 0) {
			return 0;
		}

		boolean var4 = false;
		long var5 = this.timeout > 0 ? System.nanoTime() + (long)this.timeout * 1000000L : 0L;

		try {
			synchronized(this.lock) {
				while(this.received.isEmpty()) {
					if(this.closed) {
						throw new IOException("Connection closed");
					} else if(this.ended) {
						return -1;
					}

					var4 |= this.waitForNews(var5, "Read timed out");
				}

				byte[] var7 = (byte[])this.received.peek();
				int var8 = Math.min(var3, var7.length - this.readAt);
				System.arraycopy(var7, this.readAt, var1, var2, var8);
				this.readAt += var8;
				if(this.readAt == var7.length) {
					this.received.poll();
					this.readAt = 0;
				}

				if(this.unread > MOST_UNREAD && this.unread - var8 <= MOST_UNREAD) {
					this.stream.config().setAutoRead(true);
				}

				this.unread -= var8;
				return var8;
			}
		} finally {
			if(var4) {
				Thread.currentThread().interrupt();
			}
		}
	}

	private void write(byte[] var1, int var2, int var3) throws IOException {
		boolean var4 = false;
		long var5 = System.nanoTime() + LONGEST_WRITE_NS;

		try {
			while(var3 > 0) {
				final int var7 = Math.min(var3, SEND_AT);
				synchronized(this.lock) {
					while(this.unsent >= MOST_UNSENT && !this.closed && !this.ended) {
						var4 |= this.waitForNews(var5, "Write timed out");
					}

					if(this.closed || this.ended) {
						throw new IOException("Connection closed");
					}

					this.unsent += var7;
				}

				this.stream.writeAndFlush(Unpooled.copiedBuffer(var1, var2, var7)).addListener(new ChannelFutureListener() {
					public void operationComplete(ChannelFuture var1) {
						synchronized(OnlineSocket.this.lock) {
							OnlineSocket.this.unsent -= var7;
							OnlineSocket.this.lock.notifyAll();
						}
					}
				}).addListener(this.sent);
				var2 += var7;
				var3 -= var7;
			}
		} finally {
			if(var4) {
				Thread.currentThread().interrupt();
			}
		}
	}

	/** TcpConnection interrupts its threads every tick to end their sleep; a real socket takes no notice, so neither does this. */
	private boolean waitForNews(long var1, String var3) throws IOException {
		long var4 = var1 == 0L ? 0L : (var1 - System.nanoTime() + 999999L) / 1000000L;
		if(var1 != 0L && var4 <= 0L) {
			throw new SocketTimeoutException(var3);
		}

		try {
			this.lock.wait(var4);
			return false;
		} catch (InterruptedException var7) {
			return true;
		}
	}

	/** What was written still goes out first, so that a guest sees why they were turned away. */
	public void close() {
		synchronized(this.lock) {
			if(this.closed) {
				return;
			}

			this.closed = true;
			this.received.clear();
			this.lock.notifyAll();
		}

		this.stream.writeAndFlush(Unpooled.EMPTY_BUFFER).addListener(new ChannelFutureListener() {
			public void operationComplete(ChannelFuture var1) {
				OnlineSocket.this.stream.shutdownOutput();
				OnlineSocket.this.stream.eventLoop().schedule(new Runnable() {
					public void run() {
						OnlineSocket.this.stream.close();
					}
				}, 2L, TimeUnit.SECONDS);
			}
		});
	}

	public boolean isClosed() {
		synchronized(this.lock) {
			return this.closed;
		}
	}

	public boolean isConnected() {
		return true;
	}

	public InputStream getInputStream() {
		return this.in;
	}

	public OutputStream getOutputStream() {
		return this.out;
	}

	public void setSoTimeout(int var1) {
		this.timeout = var1;
	}

	public int getSoTimeout() {
		return this.timeout;
	}

	public void setTrafficClass(int var1) {
	}

	public void setTcpNoDelay(boolean var1) {
	}

	public SocketAddress getRemoteSocketAddress() {
		return NOWHERE;
	}

	public InetAddress getInetAddress() {
		return null;
	}

	public String toString() {
		return "OnlineSocket";
	}

	private class In extends InputStream {
		public int read() throws IOException {
			byte[] var1 = new byte[1];
			return OnlineSocket.this.read(var1, 0, 1) < 0 ? -1 : var1[0] & 255;
		}

		public int read(byte[] var1, int var2, int var3) throws IOException {
			return OnlineSocket.this.read(var1, var2, var3);
		}

		public int available() {
			synchronized(OnlineSocket.this.lock) {
				return OnlineSocket.this.unread;
			}
		}

		public void close() {
			OnlineSocket.this.close();
		}
	}

	private class Out extends OutputStream {
		public void write(int var1) throws IOException {
			OnlineSocket.this.write(new byte[]{(byte)var1}, 0, 1);
		}

		public void write(byte[] var1, int var2, int var3) throws IOException {
			OnlineSocket.this.write(var1, var2, var3);
		}

		public void close() {
			OnlineSocket.this.close();
		}
	}
}
