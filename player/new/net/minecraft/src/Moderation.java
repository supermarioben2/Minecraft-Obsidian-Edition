package net.minecraft.src;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.server.MinecraftServer;

/**
 * Obsidian Edition: who may moderate a world that a player opened to others from their own game. A dedicated server keeps the
 * rules of the original.
 *
 * Everything about it is in one place so that other ways of opening a world can use it: they only have to call opened() once
 * strangers can join, as IntegratedServer.shareToLAN does, and to give the player's own address in
 * INetworkManager.getRemoteAddress. A tunnel that can't do that hands over an address of this computer, which can't be banned
 * here, because that would shut out everyone.
 *
 * - Everyone: /list
 * - The host and the operators they chose with /op: /kick, /ban, /pardon, /banlist
 * - The host: /e4mc, /ban-ip and /pardon-ip (they show addresses), and with cheats /op and /deop
 *
 * "Allow Cheats: ON" in the menu gives everyone commands, but doesn't make them moderators. Operators last until the world is
 * closed; bans are kept in the game's folder, for all worlds.
 */
final class Moderation {
	private static final Set COMMANDS = new HashSet(Arrays.asList(new String[]{"kick", "ban", "ban-ip", "pardon", "pardon-ip", "banlist", "list", "op", "deop", "e4mc"}));

	private Moderation() {
	}

	/** Whether this is a player's own game rather than a dedicated server. */
	static boolean isHosted(MinecraftServer var0) {
		return !var0.isDedicatedServer();
	}

	static boolean decides(MinecraftServer var0, String var1) {
		return COMMANDS.contains(var1) && isHosted(var0);
	}

	private static boolean isOpen(MinecraftServer var0) {
		return var0 instanceof IntegratedServer && ((IntegratedServer)var0).getPublic();
	}

	static boolean isHost(MinecraftServer var0, String var1) {
		return var1.equalsIgnoreCase(var0.getServerOwner());
	}

	private static boolean isOperator(MinecraftServer var0, String var1) {
		return var0.getConfigurationManager().getOps().contains(var1.trim().toLowerCase());
	}

	static boolean mayUse(EntityPlayerMP var0, String var1) {
		MinecraftServer var2 = MinecraftServer.getServer();
		String var3 = var0.getCommandSenderName();
		if(!isOpen(var2)) {
			return false;
		} else if("list".equals(var1)) {
			return true;
		} else if("op".equals(var1) || "deop".equals(var1)) {
			return isHost(var2, var3) && var2.getConfigurationManager().isPlayerOpped(var3);
		} else {
			return isHost(var2, var3) || !"ban-ip".equals(var1) && !"pardon-ip".equals(var1) && !"e4mc".equals(var1) && isOperator(var2, var3);
		}
	}

	/** Refuses to act on the host, and on another operator unless the host asks. */
	static void checkTarget(ICommandSender var0, String var1) {
		MinecraftServer var2 = MinecraftServer.getServer();
		if(isHosted(var2)) {
			if(isHost(var2, var1)) {
				throw new CommandException("%s is the host of this world", new Object[]{var1});
			} else if(isOperator(var2, var1) && !isHost(var2, var0.getCommandSenderName())) {
				throw new CommandException("%s is an operator, so only the host can do that", new Object[]{var1});
			}
		}
	}

	static void checkAddress(String var0) {
		if(isHosted(MinecraftServer.getServer()) && (var0.startsWith("127.") || var0.equals("0:0:0:0:0:0:0:1") || var0.equals("local"))) {
			throw new CommandException("That address is this computer\'s own. Use /ban with the player\'s name", new Object[0]);
		}
	}

	/** Without the port, and right for IPv6 too, whose addresses are full of colons. */
	static String addressOf(SocketAddress var0) {
		if(var0 instanceof InetSocketAddress) {
			InetAddress var1 = ((InetSocketAddress)var0).getAddress();
			if(var1 != null) {
				String var2 = var1.getHostAddress();
				return var1 instanceof Inet6Address && var2.indexOf('%') >= 0 ? var2.substring(0, var2.indexOf('%')) : var2;
			}
		}

		return "local";
	}

	/** Others can join this player's world from now on, by whatever way. */
	static void opened(MinecraftServer var0) {
		if(isHosted(var0)) {
			ServerConfigurationManager var1 = var0.getConfigurationManager();
			var1.getBannedPlayers().loadBanList();
			var1.getBannedIPs().loadBanList();
			var1.getBannedPlayers().setListActive(true);
			var1.getBannedIPs().setListActive(true);
		}
	}
}
