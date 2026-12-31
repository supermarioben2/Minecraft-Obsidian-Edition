package net.minecraft.src;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.apache.commons.io.IOUtils;

/**
 * Obsidian Edition: proves to a server that a player owns their account, through Mojang's current service and always encrypted.
 * The original sent the session token, which is as good as a password, over an unencrypted connection.
 *
 * The token goes to Mojang only, never to the server or a relay. The proof also covers the encryption keys of both sides, so
 * it fails if anyone in between replaced them to listen in.
 */
final class MojangLogin {
	/** Tests put a stand-in service here. */
	static String service = "https://sessionserver.mojang.com/session/minecraft/";
	private static final int TIMEOUT_MS = 10000;
	private static final int LONGEST_ANSWER = 65536;

	private MojangLogin() {
	}

	/** The guest's side. Returns null if it worked, or else why not, in words for the player. */
	static String join(String var0, String var1, Proxy var2) {
		String[] var3 = var0 == null ? new String[0] : var0.split(":");
		if(var3.length != 3 || !"token".equals(var3[0]) || var3[1].length() == 0 || !var3[2].matches("[0-9a-fA-F-]{32,36}")) {
			return "You need to be logged in to your Minecraft account.";
		}

		JsonObject var4 = new JsonObject();
		var4.addProperty("accessToken", var3[1]);
		var4.addProperty("selectedProfile", var3[2].replace("-", ""));
		var4.addProperty("serverId", var1);

		try {
			HttpURLConnection var5 = open(service + "join", var2);

			try {
				byte[] var6 = var4.toString().getBytes(StandardCharsets.UTF_8);
				var5.setRequestMethod("POST");
				var5.setDoOutput(true);
				var5.setFixedLengthStreamingMode(var6.length);
				var5.setRequestProperty("Content-Type", "application/json; charset=utf-8");
				OutputStream var7 = var5.getOutputStream();
				var7.write(var6);
				var7.close();
				int var8 = var5.getResponseCode();
				return var8 / 100 == 2 ? null : (var8 == 403 || var8 == 401 ? "Your login has expired. Restart the game and try again." : "Mojang\'s login service has a problem (" + var8 + "). Try again later.");
			} finally {
				var5.disconnect();
			}
		} catch (IOException var13) {
			return "Mojang\'s login service can\'t be reached. Try again later.";
		}
	}

	/** The host's side: the account's name as Mojang writes it, or null if this player didn't prove that it's theirs. */
	static String joined(String var0, String var1, Proxy var2) throws IOException {
		String var3 = get(service + "hasJoined?username=" + URLEncoder.encode(var0, "UTF-8") + "&serverId=" + URLEncoder.encode(var1, "UTF-8"), var2);
		if(var3 == null) {
			return null;
		}

		try {
			String var4 = new JsonParser().parse(var3).getAsJsonObject().get("name").getAsString();
			return var4.equalsIgnoreCase(var0) && isName(var4) ? var4 : null;
		} catch (RuntimeException var5) {
			throw new IOException("Unexpected answer");
		}
	}

	static boolean isName(String var0) {
		return var0.matches("[A-Za-z0-9_]{1,16}");
	}

	/** What an address answers, or null if it has nothing to say (204). */
	static String get(String var0, Proxy var1) throws IOException {
		HttpURLConnection var2 = open(var0, var1);

		try {
			var2.setRequestProperty("Accept", "application/json");
			int var3 = var2.getResponseCode();
			if(var3 == 204) {
				return null;
			} else if(var3 != 200) {
				throw new IOException("Answer " + var3);
			}

			InputStream var4 = var2.getInputStream();
			byte[] var5 = new byte[LONGEST_ANSWER];
			int var6 = IOUtils.read(var4, var5);
			var4.close();
			return new String(var5, 0, var6, StandardCharsets.UTF_8);
		} finally {
			var2.disconnect();
		}
	}

	private static HttpURLConnection open(String var0, Proxy var1) throws IOException {
		HttpURLConnection var2 = (HttpURLConnection)(new URL(var0)).openConnection(var1 == null ? Proxy.NO_PROXY : var1);
		var2.setConnectTimeout(TIMEOUT_MS);
		var2.setReadTimeout(TIMEOUT_MS);
		var2.setInstanceFollowRedirects(false);
		var2.setUseCaches(false);
		// Java would otherwise tell its exact version
		var2.setRequestProperty("User-Agent", "Minecraft");
		return var2;
	}
}
