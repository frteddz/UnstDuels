package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.chest.Menus;
import net.unstpvp.duels.gui.dialog.Dialogs;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class AkdCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public AkdCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        if (args.length == 0) {
            plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (kits.isEmpty()) {
                    plugin.messages().send(player, "queue.empty");
                    return;
                }
                player.openInventory(Menus.kitSelector(plugin.messages(), kits, kit -> settings(player, kit)));
            }));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "list" -> list(player);
            case "add" -> add(player, args.length > 1 ? args[1] : null);
            case "delete" -> delete(player, args.length > 1 ? args[1] : null);
            case "icon" -> withKit(player, args, kit -> {
                ItemStack item = player.getInventory().getItemInMainHand();
                if (item.getType().isAir()) {
                    plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd icon <kit> while holding an item"));
                    return;
                }
                kit.icon(item.clone());
                saveAndSend(player, kit, "kit.icon", Placeholder.unparsed("item", item.getType().name()));
            });
            case "toggle" -> withKit(player, args, kit -> {
                if (args.length > 2 && args[2].equalsIgnoreCase("enabled")) {
                    kit.enabled(!kit.enabled());
                    saveAndSend(player, kit, "kit.saved", Placeholder.unparsed("kit", kit.name()));
                } else {
                    plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd toggle <kit> enabled"));
                }
            });
            case "settings" -> withKit(player, args, kit -> settings(player, kit));
            case "contents" -> withKit(player, args, kit -> {
                player.openInventory(Menus.kitContents(plugin.messages(), kit, updated -> {
                    plugin.kits().save(updated);
                    plugin.effects().save(player);
                    plugin.messages().send(player, "kit.saved", Placeholder.unparsed("kit", updated.name()));
                }));
            });
            case "rename" -> withKit(player, args, kit -> {
                if (args.length < 3) {
                    plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd rename <kit> <name>"));
                    return;
                }
                Kit renamed = new Kit(args[2], kit.icon(), kit.contents(), kit.enabled(), kit.hitDelay(), kit.knockback());
                plugin.kits().delete(kit.name());
                saveAndSend(player, renamed, "kit.saved", Placeholder.unparsed("kit", renamed.name()));
            });
            case "clone" -> withKit(player, args, kit -> {
                if (args.length < 3) {
                    plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd clone <kit> <newname>"));
                    return;
                }
                Kit copy = new Kit(args[2], kit.icon(), kit.contents(), kit.enabled(), kit.hitDelay(), kit.knockback());
                saveAndSend(player, copy, "kit.clone", Placeholder.unparsed("source", kit.name()), Placeholder.unparsed("target", copy.name()));
            });
            case "give" -> withKit(player, args, kit -> {
                Player target = args.length > 2 ? Bukkit.getPlayerExact(args[2]) : null;
                if (target == null) {
                    plugin.messages().send(player, "player-not-found", Placeholder.unparsed("name", args.length > 2 ? args[2] : ""));
                    return;
                }
                kit.contents().forEach(item -> target.getInventory().addItem(item));
                plugin.messages().send(player, "kit.given", Placeholder.unparsed("kit", kit.name()), Placeholder.unparsed("player", target.getName()));
            });
            default -> plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd [list|add|delete|icon|toggle|settings|contents|rename|clone|give]"));
        }
        return true;
    }

    private void withKit(Player player, String[] args, Consumer<Kit> consumer) {
        if (args.length < 2) {
            plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd <action> <kit>"));
            return;
        }
        plugin.kits().find(args[1]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (optional.isEmpty()) {
                plugin.messages().send(player, "kit.not-found", Placeholder.unparsed("kit", args[1]));
                return;
            }
            consumer.accept(optional.get());
        }));
    }

    private void saveAndSend(Player player, Kit kit, String key, TagResolver... placeholders) {
        plugin.kits().save(kit);
        plugin.effects().save(player);
        plugin.messages().send(player, key, placeholders);
    }

    private void settings(Player player, Kit kit) {
        player.showDialog(Dialogs.kit(plugin.messages(), kit, updated -> {
            plugin.kits().save(updated);
            plugin.effects().save(player);
            plugin.messages().send(player, "kit.saved", Placeholder.unparsed("kit", updated.name()));
        }));
    }

    private void list(Player player) {
        plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            plugin.messages().send(player, "kit.list-header");
            kits.forEach(kit -> plugin.messages().send(player, "kit.list-entry",
                    Placeholder.unparsed("kit", kit.name()),
                    Placeholder.unparsed("enabled", String.valueOf(kit.enabled())),
                    Placeholder.unparsed("icon", kit.icon().getType().name())));
        }));
    }

    private void add(Player player, String name) {
        if (name == null || name.isBlank()) {
            plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd add <name>"));
            return;
        }
        Kit kit = new Kit(name, new ItemStack(Material.DIAMOND_SWORD), List.of(), true, 0, 0.4);
        saveAndSend(player, kit, "kit.created", Placeholder.unparsed("kit", name));
        settings(player, kit);
    }

    private void delete(Player player, String name) {
        if (name == null) {
            plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/akd delete <kit>"));
            return;
        }
        player.showDialog(Dialogs.confirm(plugin.messages(), () -> {
            plugin.kits().delete(name);
            plugin.messages().send(player, "kit.deleted", Placeholder.unparsed("kit", name));
        }));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("list", "add", "delete", "icon", "toggle", "settings", "contents", "rename", "clone", "give");
        }
        return List.of();
    }
}
