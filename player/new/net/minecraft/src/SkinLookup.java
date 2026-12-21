package net.minecraft.src;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;
import org.bouncycastle.util.encoders.Base64;

/**
 * Obsidian Edition: finds skins and capes through Mojang's current public profile service.
 * The address 1.6.4 was built to use, skins.minecraft.net, no longer exists.
 * Only the player name and public account ID are sent, never the session token.
 */
final class SkinLookup {
	private static final String OLD_SKIN_ADDRESS = "http://skins.minecraft.net/MinecraftSkins/";
	private static final String OLD_CAPE_ADDRESS = "http://skins.minecraft.net/MinecraftCloaks/";
	private static final String ACCOUNT_ADDRESS = "https://api.mojang.com/users/profiles/minecraft/";
	private static final String PROFILE_ADDRESS = "https://sessionserver.mojang.com/session/minecraft/profile/";
	private static final String TEXTURE_HOST = "textures.minecraft.net";
	private static final int TIMEOUT_MS = 15000;
	private static final Map players = new HashMap();

	private SkinLookup() {
	}

	/** Turns an old skin or cape address into a working one. Returns null if the player has none. */
	static String getCurrentAddress(String address, Proxy proxy) throws IOException {
		String kind;
		String name;
		if(address.startsWith(OLD_SKIN_ADDRESS)) {
			kind = "SKIN";
			name = address.substring(OLD_SKIN_ADDRESS.length());
		} else if(address.startsWith(OLD_CAPE_ADDRESS)) {
			kind = "CAPE";
			name = address.substring(OLD_CAPE_ADDRESS.length());
		} else {
			return address;
		}

		if(name.endsWith(".png")) {
			name = name.substring(0, name.length() - 4);
		}

		if(!name.matches("[A-Za-z0-9_]{1,16}")) {
			return null;
		}

		return getTextureAddress(getTextures(name, proxy), kind);
	}

	/** Whether this is the address of a skin made for slim arms. Asks nothing: only knows players already looked up. */
	static boolean isSlimSkin(String address) {
		if(!address.startsWith(OLD_SKIN_ADDRESS) || !address.endsWith(".png")) {
			return false;
		}

		JsonObject[] result;
		synchronized(players) {
			result = (JsonObject[])players.get(address.substring(OLD_SKIN_ADDRESS.length(), address.length() - 4));
		}

		if(result == null) {
			return false;
		}

		synchronized(result) {
			try {
				return "slim".equals(result[0].getAsJsonObject("SKIN").getAsJsonObject("metadata").get("model").getAsString());
			} catch (RuntimeException e) {
				return false; // no such entry: a skin with normal arms
			}
		}
	}

	/** The skin and cape download at the same time, so they share one lookup per player. */
	private static JsonObject getTextures(String name, Proxy proxy) throws IOException {
		JsonObject[] result;
		synchronized(players) {
			result = (JsonObject[])players.get(name);
			if(result == null) {
				result = new JsonObject[1];
				players.put(name, result);
			}
		}

		synchronized(result) {
			if(result[0] == null) {
				result[0] = requestTextures(name, proxy);
			}

			return result[0];
		}
	}

	private static JsonObject requestTextures(String name, Proxy proxy) throws IOException {
		try {
			JsonObject account = requestJson(ACCOUNT_ADDRESS + name, proxy);
			if(account == null) {
				return new JsonObject();
			}

			String id = account.get("id").getAsString();
			if(!id.matches("[0-9a-fA-F]{32}")) {
				throw new IOException("Skin service sent an unexpected account ID");
			}

			JsonObject profile = requestJson(PROFILE_ADDRESS + id, proxy);
			if(profile == null) {
				return new JsonObject();
			}

			JsonArray properties = profile.getAsJsonArray("properties");
			for(int i = 0; i < properties.size(); ++i) {
				JsonObject property = properties.get(i).getAsJsonObject();
				if("textures".equals(property.get("name").getAsString())) {
					String json = new String(Base64.decode(property.get("value").getAsString()), Charsets.UTF_8);
					return new JsonParser().parse(json).getAsJsonObject().getAsJsonObject("textures");
				}
			}

			return new JsonObject();
		} catch (RuntimeException e) {
			throw new IOException("Skin service sent an answer the game could not read");
		}
	}

	/** Returns null if the service has no such player. */
	private static JsonObject requestJson(String address, Proxy proxy) throws IOException {
		HttpURLConnection connection = (HttpURLConnection)(new URL(address)).openConnection(proxy);
		connection.setConnectTimeout(TIMEOUT_MS);
		connection.setReadTimeout(TIMEOUT_MS);

		try {
			int code = connection.getResponseCode();
			if(code == 204 || code == 404) {
				return null;
			}

			if(code != 200) {
				throw new IOException("Skin service answered with code " + code);
			}

			return new JsonParser().parse(IOUtils.toString(connection.getInputStream(), "UTF-8")).getAsJsonObject();
		} finally {
			connection.disconnect();
		}
	}

	/** Only accepts images from Mojang's texture server, and always downloads them over https. */
	private static String getTextureAddress(JsonObject textures, String kind) throws IOException {
		JsonElement texture = textures == null ? null : textures.get(kind);
		if(texture == null) {
			return null;
		}

		URL url = new URL(texture.getAsJsonObject().get("url").getAsString());
		if(!TEXTURE_HOST.equals(url.getHost())) {
			throw new IOException("Skin service sent an unexpected image address");
		}

		return "https://" + TEXTURE_HOST + url.getPath();
	}
}
