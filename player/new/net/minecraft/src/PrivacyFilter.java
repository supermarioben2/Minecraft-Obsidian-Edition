package net.minecraft.src;

import java.io.PrintStream;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obsidian Edition: removes session tokens and personal details from text before it is
 * logged, printed or written to a crash report. See docs/privacy.md.
 */
public class PrivacyFilter {
	private static final String TOKEN = "[session-token-removed]";
	private static final String ADDRESS = "[address]";
	private static final String PLAYER = "[player]";
	private static final Pattern SESSION_TOKEN = Pattern.compile("token(?::|%3A)[^\\s:%)&]+(?:(?::|%3A)[0-9a-fA-F-]+)?");
	private static final Pattern WEB_TOKEN = Pattern.compile("eyJ[A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)+");
	private static final Pattern TOKEN_PARAMETER = Pattern.compile("(?i)\\b(session_?id|access_?token|sid)=[^&;\\s]+");
	private static final Pattern USER_FOLDER = Pattern.compile("(?i)([/\\\\](?:home|Users)[/\\\\])[^/\\\\\\s:]+");
	private static final Pattern UNKNOWN_HOST = Pattern.compile("(UnknownHostException: )\\S+");
	private static final Pattern IPV4 = Pattern.compile("(?:[A-Za-z0-9._-]*/)?(?<![0-9.])(?:[0-9]{1,3}\\.){3}[0-9]{1,3}(?![0-9]|\\.[0-9])(?::[0-9]+)?");
	private static final Pattern IPV6 = Pattern.compile("(?:[A-Za-z0-9._-]*/)?(?<![0-9A-Za-z:])[0-9a-fA-F]{1,4}(?::[0-9a-fA-F]{1,4}){7}(?:%\\w+)?(?::[0-9]+)?");
	/** Whoever has the address of an online world can knock at its door. */
	private static final Pattern ONLINE_WORLD = Pattern.compile("(?i)[a-z0-9.-]+\\.e4mc\\.link(?::[0-9]+)?");
	private static final Set secrets = new CopyOnWriteArraySet();
	private static final Set playerNames = new CopyOnWriteArraySet();
	private static final List playerPatterns = new CopyOnWriteArrayList();

	/** Remembers the parts of a session ID so that they are removed wherever they appear. */
	public static void addSessionId(String var0) {
		if(var0 != null) {
			String[] var1 = var0.split(":");

			for(int var2 = 0; var2 < var1.length; ++var2) {
				if(var1[var2].length() >= 8) {
					secrets.add(var1[var2]);
				}
			}
		}
	}

	public static void addPlayerName(String var0) {
		if(var0 != null && var0.length() >= 2 && playerNames.add(var0)) {
			playerPatterns.add(Pattern.compile("(?<![A-Za-z0-9.])" + Pattern.quote(var0) + "(?![A-Za-z0-9])", Pattern.CASE_INSENSITIVE));
		}
	}

	public static String clean(String var0) {
		if(var0 == null || var0.length() == 0) {
			return var0;
		} else {
			String var1 = SESSION_TOKEN.matcher(var0).replaceAll(TOKEN);
			var1 = WEB_TOKEN.matcher(var1).replaceAll(TOKEN);

			Iterator var2;
			for(var2 = secrets.iterator(); var2.hasNext(); var1 = var1.replace((String)var2.next(), TOKEN)) {
			}

			var1 = TOKEN_PARAMETER.matcher(var1).replaceAll("$1=" + Matcher.quoteReplacement(TOKEN));
			String var3 = System.getProperty("user.home");
			if(var3 != null && var3.length() > 1) {
				var1 = var1.replace(var3, "~");
			}

			var1 = USER_FOLDER.matcher(var1).replaceAll("$1[user]");
			var1 = UNKNOWN_HOST.matcher(var1).replaceAll("$1" + Matcher.quoteReplacement(ADDRESS));
			var1 = ONLINE_WORLD.matcher(var1).replaceAll(ADDRESS);
			var1 = IPV4.matcher(var1).replaceAll(ADDRESS);
			var1 = IPV6.matcher(var1).replaceAll(ADDRESS);

			for(var2 = playerPatterns.iterator(); var2.hasNext(); var1 = ((Pattern)var2.next()).matcher(var1).replaceAll(PLAYER)) {
			}

			return var1;
		}
	}

	/** Makes everything printed to the console, including error traces, go through the filter. */
	public static void installOnConsole() {
		System.setOut(new FilteredStream(System.out));
		System.setErr(new FilteredStream(System.err));
	}

	private static class FilteredStream extends PrintStream {
		FilteredStream(PrintStream var1) {
			super(var1, true);
		}

		public void print(String var1) {
			super.print(clean(String.valueOf(var1)));
		}

		public void print(Object var1) {
			super.print(clean(String.valueOf(var1)));
		}
	}
}
