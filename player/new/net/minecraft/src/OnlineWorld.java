package net.minecraft.src;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.Proxy;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Obsidian Edition: a player's world that friends can join over the internet, through an e4mc relay (E4mcSession).
 *
 * What keeps the players safe, all of it without a setting to turn it off except the last:
 * - neither player learns the other's internet address: both only talk to the relay;
 * - no port is opened on the host's computer, and nothing is announced on the local network;
 * - guests prove to the host's game, through Mojang, that the account is theirs (MojangLogin), so nobody can pose as a friend;
 * - what the players send each other is encrypted between their games, and the proof covers the keys. A guest's name is
 *   sent only once that is on, so the relay doesn't pass it in readable form;
 * - whoever finds the address in a server list sees neither the host's name nor the world's;
 * - the address is random, is hidden until asked for, stays out of logs, and stops working when the world is closed;
 * - someone new waits until the host lets them in ("Ask Before Joining").
 */
final class OnlineWorld {
	enum State { OFF, STARTING, ONLINE, RETRYING, FAILED }

	/** What a session tells its world, on the session's threads. */
	interface Listener {
		void online(String var1);

		void notice(String var1);

		void failed(Throwable var1);

		boolean joined(OnlineSocket var1);
	}

	static final int WAIT = 0;
	static final int YES = 1;
	static final int NO = 2;
	/** Both players' games must speak the same version of what is particular to online worlds. */
	static final int VERSION = 1;
	static final String NAME_CHANNEL = "OE|Name";
	static final String WAIT_CHANNEL = "OE|Wait";
	private static final int MOST_WAITING = 8;
	private static final int MOST_RETRIES = 8;
	private static final ConcurrentLinkedQueue messages = new ConcurrentLinkedQueue();
	private static OnlineWorld current;
	private final IntegratedServer server;
	private final Proxy proxy;
	private final boolean ask;
	private final Map waiting = new LinkedHashMap();
	private final Set welcome = new HashSet();
	private final Set refused = new HashSet();
	private State state = State.STARTING;
	private String address;
	private E4mcSession session;
	private int retries;

	private OnlineWorld(IntegratedServer var1, boolean var2) {
		this.server = var1;
		this.proxy = var1.getServerProxy();
		this.ask = var2;
	}

	// ---- the guest's side ----

	static boolean isOnlineAddress(String var0) {
		return var0 != null && var0.toLowerCase(Locale.ROOT).endsWith(E4mcSession.domain);
	}

	/** The relay finds the world by the first message of newer Minecraft versions, which 1.6.4 doesn't have. It holds only the address. */
	static void greet(Socket var0, String var1, int var2) throws IOException {
		if(isOnlineAddress(var1)) {
			var0.setTcpNoDelay(true);
			byte[] var3 = var1.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
			ByteArrayOutputStream var4 = new ByteArrayOutputStream();
			var4.write(0);
			writeVarInt(var4, 763);
			writeVarInt(var4, var3.length);
			var4.write(var3);
			var4.write(var2 >> 8);
			var4.write(var2);
			writeVarInt(var4, 2);
			ByteArrayOutputStream var5 = new ByteArrayOutputStream();
			writeVarInt(var5, var4.size());
			var4.writeTo(var5);
			var0.getOutputStream().write(var5.toByteArray());
		}
	}

	private static void writeVarInt(ByteArrayOutputStream var0, int var1) {
		while(var1 > 127) {
			var0.write(var1 & 127 | 128);
			var1 >>>= 7;
		}

		var0.write(var1);
	}

	static Packet250CustomPayload namePacket(String var0) {
		byte[] var1 = var0.getBytes(StandardCharsets.UTF_8);
		byte[] var2 = new byte[var1.length + 1];
		var2[0] = VERSION;
		System.arraycopy(var1, 0, var2, 1, var1.length);
		return new Packet250CustomPayload(NAME_CHANNEL, var2);
	}

	// ---- the host's side ----

	static synchronized void open(IntegratedServer var0, boolean var1) {
		close();
		current = new OnlineWorld(var0, var1);
		say(EnumChatFormatting.GRAY + "Getting an address for your world...");
		current.start(0L);
	}

	/** The address stops working. Players who are in the world are up to the server. */
	static synchronized void close() {
		if(current != null) {
			OnlineWorld var0 = current;
			current = null;
			if(var0.session != null) {
				var0.session.stop();
			}
		}
	}

	static synchronized void closeFor(IntegratedServer var0) {
		if(current != null && current.server == var0) {
			close();
		}
	}

	static synchronized boolean retry() {
		if(current != null && current.state == State.FAILED) {
			current.retries = 0;
			current.state = State.STARTING;
			current.start(0L);
			return true;
		} else {
			return false;
		}
	}

	private static synchronized boolean isCurrent(OnlineWorld var0, E4mcSession var1) {
		return current == var0 && var0.session == var1;
	}

	private void start(final long var1) {
		final E4mcSession[] var3 = new E4mcSession[1];
		var3[0] = new E4mcSession(new Listener() {
			public void online(String var1) {
				OnlineWorld.this.online(var3[0], var1);
			}

			public void notice(String var1) {
				if(isCurrent(OnlineWorld.this, var3[0])) {
					String var2 = StringUtils.stripControlCodes(var1).replaceAll("[^ -~]", "");
					say(EnumChatFormatting.GRAY + "[e4mc] " + (var2.length() > 200 ? var2.substring(0, 200) : var2));
				}
			}

			public void failed(Throwable var1) {
				OnlineWorld.this.failed(var3[0], var1);
			}

			public boolean joined(OnlineSocket var1) {
				return isCurrent(OnlineWorld.this, var3[0]) && OnlineWorld.this.server.getServerListeningThread().addOnlineGuest(var1);
			}
		}, this.proxy);
		this.session = var3[0];
		Thread var4 = new Thread("Online world start") {
			public void run() {
				try {
					Thread.sleep(var1);
				} catch (InterruptedException var2) {
					return;
				}

				if(isCurrent(OnlineWorld.this, var3[0])) {
					OnlineWorld.this.server.useStrongKeys();
					var3[0].start();
				}
			}
		};
		var4.setDaemon(true);
		var4.start();
	}

	private void online(E4mcSession var1, String var2) {
		boolean var3;
		synchronized(OnlineWorld.class) {
			if(current != this || this.session != var1) {
				return;
			}

			var3 = this.state == State.RETRYING;
			this.address = var2;
			this.state = State.ONLINE;
			this.retries = 0;
		}

		GuiScreen.setClipboardString(var2);
		say(EnumChatFormatting.GREEN + (var3 ? "Your world is online again, with a new address." : "Your world is online."));
		say("Its address was copied: paste it to a friend. They join with Multiplayer > Direct Connect.");
	}

	private void failed(E4mcSession var1, Throwable var2) {
		synchronized(OnlineWorld.class) {
			if(current == this && this.session == var1) {
				boolean var3 = this.state == State.ONLINE;
				this.address = null;
				// The kind of problem only: its text can hold addresses
				this.server.getLogAgent().logWarning("Online world: no connection to the relay (" + var2.getClass().getSimpleName() + ")");
				if(var2 instanceof LinkageError) {
					this.state = State.FAILED;
					say(EnumChatFormatting.RED + "Online worlds don\'t work on this kind of computer.");
				} else if((var3 || this.state == State.RETRYING) && this.retries < MOST_RETRIES) {
					if(var3) {
						say(EnumChatFormatting.YELLOW + "The connection to e4mc was lost. Trying again...");
					}

					this.state = State.RETRYING;
					this.start(Math.min(60L, 2L << this.retries++) * 1000L);
				} else {
					this.state = State.FAILED;
					say(EnumChatFormatting.RED + "Your world couldn\'t be put online. Check your internet connection, or try again later with /e4mc retry.");
				}
			}
		}
	}

	/** Server thread, every tick for a player whose account is proven: whether they may come in. */
	static synchronized int knock(String var0) {
		if(current == null) {
			return NO;
		}

		String var1 = var0.toLowerCase(Locale.ROOT);
		if(current.refused.contains(var1)) {
			return NO;
		} else if(!current.ask || current.welcome.contains(var1)) {
			return YES;
		} else if(!current.waiting.containsKey(var1)) {
			if(current.waiting.size() >= MOST_WAITING) {
				return NO;
			}

			PrivacyFilter.addPlayerName(var0);
			current.waiting.put(var1, var0);
			say(EnumChatFormatting.YELLOW + var0 + " wants to join your world.");
			say("Type /e4mc accept or /e4mc decline, or open Online World in the game menu.");
		}

		return WAIT;
	}

	/** Someone who was waiting gave up. */
	static synchronized void left(String var0) {
		if(current != null && var0 != null) {
			current.waiting.remove(var0.toLowerCase(Locale.ROOT));
		}
	}

	/** The host's answer; it counts until the world is closed. Without a name it is for whoever waits, if that is one player. */
	static synchronized String answer(String var0, boolean var1) {
		if(current == null) {
			return null;
		} else if(var0 == null) {
			if(current.waiting.size() != 1) {
				return null;
			}

			var0 = (String)current.waiting.values().iterator().next();
		}

		String var2 = var0.toLowerCase(Locale.ROOT);
		(var1 ? current.welcome : current.refused).add(var2);
		(var1 ? current.refused : current.welcome).remove(var2);
		String var3 = (String)current.waiting.remove(var2);
		return var3 == null ? var0 : var3;
	}

	static synchronized List waiting() {
		return current == null ? new ArrayList() : new ArrayList(current.waiting.values());
	}

	static synchronized State state() {
		return current == null ? State.OFF : current.state;
	}

	/** Null unless the world is online now. */
	static synchronized String address() {
		return current == null ? null : current.address;
	}

	static String describe(State var0) {
		switch(var0) {
		case ONLINE:
			return EnumChatFormatting.GREEN + "Online";
		case STARTING:
			return EnumChatFormatting.YELLOW + "Getting an address...";
		case RETRYING:
			return EnumChatFormatting.YELLOW + "Connection lost. Trying again...";
		case FAILED:
			return EnumChatFormatting.RED + "Not online";
		default:
			return "Closed";
		}
	}

	/** Any thread: shown to the host only, at the next tick of the game. */
	static void say(String var0) {
		messages.add(var0);
	}

	static void clientTick(Minecraft var0) {
		while(!messages.isEmpty() && var0.ingameGUI != null) {
			var0.ingameGUI.getChatGUI().printChatMessage((String)messages.poll());
		}
	}
}
