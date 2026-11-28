package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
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
                    plugin.messages().send(sender, "profile.header", Placeholder.unparsed("player", offline.getName() == null ? name : offline.getName()));
                    plugin.messages().send(sender, "profile.wins", Placeholder.unparsed("wins", String.valueOf(stats.wins())));
                    plugin.messages().send(sender, "profile.losses", Placeholder.unparsed("losses", String.valueOf(stats.losses())));
                    plugin.messages().send(sender, "profile.kd", Placeholder.unparsed("kd", String.format("%.2f", stats.kd())));
                    plugin.messages().send(sender, "profile.playtime", Placeholder.unparsed("playtime", stats.playTime() / 60 + "m"));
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
