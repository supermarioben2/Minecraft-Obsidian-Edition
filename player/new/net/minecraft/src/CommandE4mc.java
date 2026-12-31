package net.minecraft.src;

import java.util.List;
import net.minecraft.server.MinecraftServer;

/** Obsidian Edition: the host's command for a world that is open online. Only the host can use it (Moderation). */
public class CommandE4mc extends CommandBase {
	private static final String[] WORDS = new String[]{"accept", "decline", "copy", "status", "retry", "stop"};

	public String getCommandName() {
		return "e4mc";
	}

	public int getRequiredPermissionLevel() {
		return 4;
	}

	public String getCommandUsage(ICommandSender var1) {
		return "/e4mc <accept|decline> [player] OR /e4mc <copy|status|retry|stop>";
	}

	public void processCommand(ICommandSender var1, String[] var2) {
		MinecraftServer var3 = MinecraftServer.getServer();
		if(!(var3 instanceof IntegratedServer) || !((IntegratedServer)var3).isOnline()) {
			throw new CommandException("This world isn\'t online. Open it with Play with Friends in the game menu.", new Object[0]);
		}

		String var4 = var2.length == 0 ? "status" : var2[0].toLowerCase();
		if(var4.equals("accept") || var4.equals("decline")) {
			boolean var5 = var4.equals("accept");
			String var6 = var2.length > 1 ? var2[1] : null;
			if(var6 != null && !MojangLogin.isName(var6)) {
				throw new CommandException("That isn\'t a player\'s name", new Object[0]);
			}

			if(var6 != null && Moderation.isHost(var3, var6)) {
				throw new CommandException("That\'s you", new Object[0]);
			}

			String var7 = OnlineWorld.answer(var6, var5);
			if(var7 == null) {
				throw new CommandException(OnlineWorld.waiting().isEmpty() ? "Nobody is waiting to join" : "More than one player is waiting. Say which one", new Object[0]);
			}

			say(var1, var5 ? var7 + " may join until you close this world." : var7 + " can\'t join until you close this world.");
		} else if(var4.equals("copy")) {
			String var8 = OnlineWorld.address();
			if(var8 == null) {
				throw new CommandException("Your world has no address right now", new Object[0]);
			}

			GuiScreen.setClipboardString(var8);
			say(var1, "The address was copied.");
		} else if(var4.equals("status")) {
			say(var1, "Online world: " + OnlineWorld.describe(OnlineWorld.state()));
		} else if(var4.equals("retry")) {
			if(!OnlineWorld.retry()) {
				throw new CommandException("There is nothing to retry", new Object[0]);
			}

			say(var1, "Trying again...");
		} else if(var4.equals("stop")) {
			((IntegratedServer)var3).stopOnline();
			say(var1, "Your world is closed to others.");
		} else {
			throw new WrongUsageException(this.getCommandUsage(var1), new Object[0]);
		}
	}

	private static void say(ICommandSender var0, String var1) {
		var0.sendChatToPlayer(ChatMessageComponent.createFromText(var1));
	}

	public List addTabCompletionOptions(ICommandSender var1, String[] var2) {
		if(var2.length == 1) {
			return getListOfStringsMatchingLastWord(var2, WORDS);
		} else {
			return var2.length == 2 && (var2[0].equalsIgnoreCase("accept") || var2[0].equalsIgnoreCase("decline")) ? getListOfStringsMatchingLastWord(var2, (String[])OnlineWorld.waiting().toArray(new String[0])) : null;
		}
	}
}
