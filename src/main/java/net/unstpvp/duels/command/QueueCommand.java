package net.unstpvp.duels.command;

import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.chest.Menus;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

public final class QueueCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public QueueCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("leave")) {
            plugin.queue().leave(player);
            plugin.messages().send(player, "queue.left");
            return true;
        }
        plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            List<net.unstpvp.duels.kit.Kit> enabled = kits.stream().filter(net.unstpvp.duels.kit.Kit::enabled).toList();
            if (enabled.isEmpty()) {
                plugin.messages().send(player, "queue.empty");
                return;
            }
            player.openInventory(Menus.kitSelector(plugin.messages(), enabled, kit -> plugin.queue().join(player, kit)));
            plugin.messages().send(player, "queue.opened");
        }));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of("leave");
    }
}
