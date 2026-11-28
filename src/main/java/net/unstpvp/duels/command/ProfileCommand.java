package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.chest.ProfileGui;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

public final class ProfileCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public ProfileCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    public void show(CommandSender sender, String name) {
        Player target = Bukkit.getPlayerExact(name);
        var offline = target == null ? Bukkit.getOfflinePlayer(name) : target;
        plugin.stats().get(offline.getUniqueId()).thenAccept(stats ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (!(sender instanceof Player player)) {
                        return;
                    }
                    new ProfileGui(plugin, player, offline.getName() == null ? name : offline.getName(), stats).open();
                }));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        show(player, args.length > 0 ? args[0] : player.getName());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        return List.of();
    }
}
