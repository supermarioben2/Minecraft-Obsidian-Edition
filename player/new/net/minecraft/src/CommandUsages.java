package net.minecraft.src;

import java.util.HashMap;
import java.util.Map;

/** Obsidian Edition: how each command is written, for its error message and for the hint while typing. */
final class CommandUsages {
	private static final Map later = new HashMap();
	/** Commands whose text in the language file has another name than the command. */
	private static final Map keys = new HashMap();

	static {
		later.put("summon", "/summon <entity> [x] [y] [z]");
		later.put("kill", "/kill [player|selector]");
		later.put("tp", "/tp [target] <destination> OR /tp [target] <x> <y> <z>");
		later.put("teleport", later.get("tp"));
		later.put("time", "/time <set|add> <value> OR /time query <daytime|day|gametime>");
		later.put("locate", "/locate <structure>");
		later.put("locatebiome", "/locatebiome <biome>");
		later.put("item", "/item replace <entity <target>|block <x> <y> <z>> <slot> with <item> [count] [data]");
		later.put("damage", "/damage <target> <amount> [type] [by <entity>]");
		later.put("ride", "/ride <target> <mount <vehicle>|dismount>");
		later.put("experience", "/experience <add|set> <target> <amount> [points|levels] OR /experience query <player> <points|levels>");
		later.put("setblock", "/setblock <x> <y> <z> <block> [data] [replace|keep|destroy|strict]");
		later.put("fill", "/fill <x1> <y1> <z1> <x2> <y2> <z2> <block> [data] [replace [block] [data]|keep|outline|hollow|destroy|strict]");
		later.put("clone", "/clone <x1> <y1> <z1> <x2> <y2> <z2> <x> <y> <z> [replace|masked] [normal|force|move] [strict]");
		later.put("setworldspawn", "/setworldspawn [x] [y] [z]");
		keys.put("w", "message");
		keys.put("msg", "message");
		keys.put("tell", "message");
		keys.put("list", "players");
		keys.put("pardon", "unban");
		keys.put("pardon-ip", "unbanip");
		keys.put("ban-ip", "banip");
		keys.put("save-all", "save");
		keys.put("toggledownfall", "downfall");
		keys.put("?", "help");
	}

	private CommandUsages() {
	}

	static String ofLater(String var0) {
		return (String)later.get(var0);
	}

	/** For the player's own screen; null if this game doesn't know the command, which a server may add. */
	static String of(String var0) {
		String var1 = (String)later.get(var0);
		if(var1 == null) {
			String var2 = keys.containsKey(var0) ? (String)keys.get(var0) : var0;
			String var3 = "commands." + var2 + ".usage";
			var1 = I18n.getString(var3);
			if(var1.equals(var3)) {
				return null;
			}
		}

		return var1;
	}
}
