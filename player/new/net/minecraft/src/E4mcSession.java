package net.minecraft.src;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.ChannelInputShutdownEvent;
import io.netty.channel.socket.ChannelInputShutdownReadComplete;
import io.netty.channel.socket.nio.NioDatagramChannel;
import io.netty.handler.codec.ByteToMessageDecoder;
import io.netty.incubator.codec.quic.QuicChannel;
import io.netty.incubator.codec.quic.QuicClientCodecBuilder;
import io.netty.incubator.codec.quic.QuicSslContext;
import io.netty.incubator.codec.quic.QuicSslContextBuilder;
import io.netty.incubator.codec.quic.QuicStreamChannel;
import io.netty.incubator.codec.quic.QuicStreamType;
import io.netty.util.concurrent.DefaultThreadFactory;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.TrustManager;

/**
 * Obsidian Edition: the host's connection to an e4mc relay, which gives the world an address on the internet and passes on each
 * guest who joins it. The conversation with the relay follows e4mc by Skye (MIT licence) and Minecraft Silver Edition's port of
 * it (MIT licence); see docs/licences/E4MC.md.
 *
 * What differs, for safety: the relay must prove with its certificate who it is, only relays and addresses of e4mc.link are
 * accepted, guests reach the server without a port on this computer (OnlineSocket), and nothing is sent to the relay about the
 * player or the world. All of it runs on one thread that exists only while a world is open.
 */
final class E4mcSession {
	/** Tests put a stand-in relay here. */
	static String broker = "https://broker.e4mc.link/getBestRelay";
	static String domain = ".e4mc.link";
	static TrustManager trust;
	private static final int MOST_STREAMS = 64;
	private static final int LONGEST_GREETING = 1024;
	private final OnlineWorld.Listener listener;
	private final Proxy proxy;
	private NioEventLoopGroup thread;
	private Channel datagrams;
	private QuicChannel relay;
	private boolean stopped;
	private boolean reported;

	static {
		// Netty would otherwise put this computer's network card number into the names it gives its connections
		if(System.getProperty("io.netty.machineId") == null) {
			System.setProperty("io.netty.machineId", UUID.randomUUID().toString().replaceAll("-", "").substring(0, 16).replaceAll("(..)(?!$)", "$1:"));
		}
	}

	E4mcSession(OnlineWorld.Listener var1, Proxy var2) {
		this.listener = var1;
		this.proxy = var2;
	}

	/** Blocks while it asks for a relay; call it from its own thread. */
	void start() {
		try {
			JsonObject var1 = new JsonParser().parse(MojangLogin.get(broker, this.proxy)).getAsJsonObject();
			final String var2 = var1.get("host").getAsString();
			final int var3 = var1.get("port").getAsInt();
			if(!isAddress(var2) || var3 < 1 || var3 > 65535) {
				throw new IOException("Unexpected relay");
			}

			InetSocketAddress var4 = new InetSocketAddress(InetAddress.getByName(var2), var3);
			QuicSslContextBuilder var5 = QuicSslContextBuilder.forClient().applicationProtocols("quiclime");
			if(trust != null) {
				var5.trustManager(trust);
			}

			final QuicSslContext var6 = var5.build();
			synchronized(this) {
				if(!this.stopped) {
					this.thread = new NioEventLoopGroup(1, new DefaultThreadFactory("Online world", true));
					this.connect(var6, var2, var3, var4);
				}
			}
		} catch (Throwable var9) {
			this.fail(var9);
		}
	}

	static boolean isAddress(String var0) {
		return var0.length() <= 253 && var0.endsWith(domain) && var0.matches("[a-z0-9]([a-z0-9.-]*[a-z0-9])?");
	}

	private void connect(final QuicSslContext var1, final String var2, final int var3, final InetSocketAddress var4) {
		(new Bootstrap()).group(this.thread).channel(NioDatagramChannel.class).handler((new QuicClientCodecBuilder())
			.sslContext(var1)
			.sslEngineProvider(var5 -> var1.newEngine(var5.alloc(), var2, var3))
			.initialMaxStreamsBidirectional(MOST_STREAMS)
			.maxIdleTimeout(30L, TimeUnit.SECONDS)
			.initialMaxData(16777216L)
			.initialMaxStreamDataBidirectionalRemote(262144L)
			.initialMaxStreamDataBidirectionalLocal(262144L)
			.build()).bind(0).addListener(new Then() {
				void next(Future var1) {
					E4mcSession.this.connectRelay(((ChannelFuture)var1).channel(), var4);
				}
			});
	}

	private void connectRelay(Channel var1, InetSocketAddress var2) {
		synchronized(this) {
			this.datagrams = var1;
			if(this.stopped) {
				var1.close();
				return;
			}
		}

		QuicChannel.newBootstrap(var1).option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Integer.valueOf(10000))
			.handler(new ChannelInboundHandlerAdapter() {
				public void channelInactive(ChannelHandlerContext var1) throws Exception {
					super.channelInactive(var1);
					E4mcSession.this.fail(new IOException("The relay closed the connection"));
				}

				public void exceptionCaught(ChannelHandlerContext var1, Throwable var2) {
					E4mcSession.this.fail(var2);
				}
			})
			.streamHandler(new ChannelInitializer<QuicStreamChannel>() {
				protected void initChannel(QuicStreamChannel var1) {
					var1.pipeline().addLast(E4mcSession.this.new Guest());
				}
			})
			.remoteAddress(var2).connect().addListener(new Then() {
				void next(Future var1) {
					E4mcSession.this.askForAddress((QuicChannel)var1.getNow());
				}
			});
	}

	private void askForAddress(QuicChannel var1) {
		synchronized(this) {
			this.relay = var1;
			if(this.stopped) {
				var1.close();
				return;
			}
		}

		var1.createStream(QuicStreamType.BIDIRECTIONAL, new ChannelInitializer<QuicStreamChannel>() {
			protected void initChannel(QuicStreamChannel var1) {
				var1.pipeline().addLast(E4mcSession.this.new Answers());
			}
		}).addListener(new Then() {
			void next(Future var1) {
				byte[] var2 = "{\"kind\":\"request_domain_assignment\"}".getBytes(StandardCharsets.UTF_8);
				((QuicStreamChannel)var1.getNow()).writeAndFlush(Unpooled.buffer().writeByte(var2.length).writeBytes(var2));
			}
		});
	}

	private void fail(Throwable var1) {
		synchronized(this) {
			if(this.stopped || this.reported) {
				return;
			}

			this.reported = true;
		}

		this.stop();
		this.listener.failed(var1);
	}

	/** Nobody new gets in from now on, and the address is gone half a second later. Safe to call from any thread, more than once. */
	synchronized void stop() {
		if(!this.stopped) {
			this.stopped = true;
			if(this.thread != null) {
				final NioEventLoopGroup var1 = this.thread;
				final QuicChannel var2 = this.relay;
				final Channel var3 = this.datagrams;
				// Leaves the last words to the guests, and then the goodbye to the relay, a moment to go out
				var1.schedule(new Runnable() {
					public void run() {
						if(var2 != null) {
							var2.close(true, 0, Unpooled.EMPTY_BUFFER);
						}
					}
				}, 500L, TimeUnit.MILLISECONDS);
				var1.schedule(new Runnable() {
					public void run() {
						if(var3 != null) {
							var3.close();
						}

						var1.shutdownGracefully(0L, 2L, TimeUnit.SECONDS);
					}
				}, 700L, TimeUnit.MILLISECONDS);
			}
		}
	}

	/** Goes on with the next step, or reports why the last one failed. */
	private abstract class Then implements GenericFutureListener<Future<Object>> {
		public void operationComplete(Future<Object> var1) {
			if(var1.isSuccess()) {
				this.next(var1);
			} else {
				E4mcSession.this.fail(var1.cause());
			}
		}

		abstract void next(Future var1);
	}

	/** The relay's own messages: a byte with the length, then JSON. */
	private class Answers extends ByteToMessageDecoder {
		protected void decode(ChannelHandlerContext var1, ByteBuf var2, List var3) {
			int var4 = var2.getUnsignedByte(var2.readerIndex());
			if(var2.readableBytes() > var4) {
				var2.skipBytes(1);
				JsonObject var5 = new JsonParser().parse(var2.readCharSequence(var4, StandardCharsets.UTF_8).toString()).getAsJsonObject();
				String var6 = var5.get("kind").getAsString();
				if("domain_assignment_complete".equals(var6)) {
					String var7 = var5.get("domain").getAsString();
					if(!isAddress(var7)) {
						throw new IllegalStateException("Unexpected address");
					}

					E4mcSession.this.listener.online(var7);
				} else if("request_message_broadcast".equals(var6)) {
					E4mcSession.this.listener.notice(var5.get("message").getAsString());
				}
			}
		}

		public void channelInactive(ChannelHandlerContext var1) throws Exception {
			super.channelInactive(var1);
			E4mcSession.this.fail(new IOException("The relay closed the connection"));
		}

		public void exceptionCaught(ChannelHandlerContext var1, Throwable var2) {
			E4mcSession.this.fail(var2);
		}
	}

	/**
	 * A guest. Each begins with a greeting in the format of newer Minecraft versions, which the relay needs to find the world
	 * (OnlineWorld.greet); it is taken off here, and what follows is a normal 1.6.4 connection.
	 */
	private class Guest extends ChannelInboundHandlerAdapter {
		private ByteBuf greeting = Unpooled.buffer(256, LONGEST_GREETING + 65536);
		private OnlineSocket socket;

		public void channelRead(ChannelHandlerContext var1, Object var2) {
			ByteBuf var3 = (ByteBuf)var2;

			try {
				if(this.socket != null) {
					this.socket.receive(var3);
				} else if(this.greeting != null) {
					this.greeting.writeBytes(var3);
					int var4 = greetingLength(this.greeting);
					if(var4 < 0) {
						this.drop();
						var1.close();
					} else if(var4 > 0) {
						this.greeting.skipBytes(var4);
						OnlineSocket var5 = new OnlineSocket((QuicStreamChannel)var1.channel());
						var5.receive(this.greeting);
						this.drop();
						if(E4mcSession.this.listener.joined(var5)) {
							this.socket = var5;
						} else {
							var5.close();
						}
					}
				}
			} finally {
				var3.release();
			}
		}

		private void drop() {
			if(this.greeting != null) {
				this.greeting.release();
				this.greeting = null;
			}
		}

		private void end() {
			this.drop();
			if(this.socket != null) {
				this.socket.end();
			}
		}

		public void userEventTriggered(ChannelHandlerContext var1, Object var2) throws Exception {
			if(var2 instanceof ChannelInputShutdownEvent || var2 instanceof ChannelInputShutdownReadComplete) {
				this.end();
			}

			super.userEventTriggered(var1, var2);
		}

		public void channelInactive(ChannelHandlerContext var1) throws Exception {
			this.end();
			super.channelInactive(var1);
		}

		public void exceptionCaught(ChannelHandlerContext var1, Throwable var2) {
			this.end();
			var1.close();
		}
	}

	/** How many bytes the greeting takes: 0 if it isn't complete yet, -1 if this is something else. */
	static int greetingLength(ByteBuf var0) {
		int var1 = 0;
		int var2 = var0.readerIndex();

		for(int var3 = 0; var3 < 2; ++var3) {
			if(var0.readableBytes() <= var3) {
				return 0;
			}

			int var4 = var0.getUnsignedByte(var2 + var3);
			var1 |= (var4 & 127) << 7 * var3;
			if(var4 < 128) {
				if(var1 < 5 || var1 > LONGEST_GREETING) {
					return -1;
				} else if(var0.readableBytes() < var3 + 1 + var1) {
					return 0;
				} else {
					return var0.getByte(var2 + var3 + 1) == 0 ? var3 + 1 + var1 : -1;
				}
			}
		}

		return -1;
	}
}
