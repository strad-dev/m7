package commands;

import instructions.Server;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;
import plugin.Utils;

public class Reset implements CommandExecutor {
	public boolean onCommand(@NonNull CommandSender sender, @NonNull Command cmd, @NonNull String label, String @NonNull [] args) {
		if(!(sender instanceof Player p)) {
			sender.sendMessage(Utils.msg("Only players can run this"));
			return true;
		}

		World world = Bukkit.getWorld("world");
		// The full run teardown first: mobs and blocks alone left the boss tickers and state running.
		Practice.endPractice(world);
		// Cleanup before serverSetup respawns minibosses so it never nukes the fresh spawns.
		Server.hardMobCleanup();
		Server.serverSetup(world);
		p.sendMessage(Utils.msg("Reset the dungeon"));
		return true;
	}
}
