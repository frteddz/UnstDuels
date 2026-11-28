package net.unstpvp.duels.command;

import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.dialog.Dialogs;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

public final class DuelSettingsCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public DuelSettingsCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        plugin.settings().get(player.getUniqueId()).thenAccept(settings ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    player.showDialog(Dialogs.preferences(plugin.messages(), settings, updated -> {
                        plugin.settings().set(player.getUniqueId(), updated);
                        plugin.effects().save(player);
                        plugin.messages().send(player, "settings.updated");
                    }));
                    plugin.messages().send(player, "settings.title");
                }));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
