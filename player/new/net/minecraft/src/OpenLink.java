package net.minecraft.src;

import java.net.URI;

/**
 * Obsidian Edition: opens a link in the player's browser, or a folder. On many Linux desktops Java can't do that, and nothing
 * happened (from FoamFix by Adrian "asie" Siekierka, docs/licences/FOAMFIX.md).
 */
final class OpenLink {
	static void open(URI var0) throws Exception {
		if(Util.getOSType() == EnumOS.LINUX) {
			try {
				new ProcessBuilder(new String[]{"xdg-open", var0.toString()}).redirectErrorStream(true).redirectOutput(new java.io.File("/dev/null")).start();
				return;
			} catch (java.io.IOException var2) {
				// not there, so Java may try
			}
		}

		java.awt.Desktop.getDesktop().browse(var0);
	}
}
