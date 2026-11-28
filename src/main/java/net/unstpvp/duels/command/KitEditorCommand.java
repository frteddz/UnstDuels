package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.chest.Menus;
import net.unstpvp.duels.gui.dialog.Dialogs;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

public final class KitEditorCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public KitEditorCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            List<Kit> enabled = kits.stream().filter(Kit::enabled).toList();
            if (enabled.isEmpty()) {
                plugin.messages().send(player, "queue.empty");
                return;
            }
            player.showDialog(Dialogs.kitPicker(plugin.messages(), enabled, kit -> openEditor(player, kit)));
        }));
        return true;
    }

    private void openEditor(Player player, Kit kit) {
        UUID uuid = player.getUniqueId();
        plugin.loadouts().get(uuid, kit.name()).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            List<ItemStack> items = optional.orElse(kit.contents());
            Kit layout = new Kit(kit.name(), kit.icon(), items, kit.enabled(), kit.hitDelay(), kit.knockback());
            player.openInventory(Menus.loadoutEditor(plugin.messages(), layout, saved -> {
                plugin.loadouts().save(uuid, kit.name(), saved);
                plugin.effects().save(player);
                plugin.messages().send(player, "kiteditor.saved", Placeholder.unparsed("kit", kit.name()));
            }));
        }));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
