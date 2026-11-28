package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.chest.ItemPickerGui;
import net.unstpvp.duels.gui.chest.KitItemEditor;
import net.unstpvp.duels.gui.chest.KitManagerGui;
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
            player.showDialog(Dialogs.createKit(plugin.messages(), name -> {
                Kit kit = new Kit(name, new ItemStack(Material.DIAMOND_SWORD), List.of(), true, 0, 0.4);
                plugin.kits().save(kit);
                plugin.messages().send(player, "gui.manager-created", Placeholder.unparsed("kit", name));
                Sfx.save(player);
                manager(player, kit);
            }));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "list" -> list(player);
            case "add" -> {
                if (args.length < 2) {
                    usage(player, "/akd add <name>");
                    return true;
                }
                Kit kit = new Kit(args[1], new ItemStack(Material.DIAMOND_SWORD), List.of(), true, 0, 0.4);
                saveAndSend(player, kit, "kit.created", Placeholder.unparsed("kit", args[1]));
                manager(player, kit);
            }
            case "delete" -> withKit(player, args, kit -> confirmDelete(player, kit));
            case "icon" -> withKit(player, args, kit -> icon(player, kit));
            case "toggle" -> withKit(player, args, kit -> {
                if (args.length > 2 && args[2].equalsIgnoreCase("enabled")) {
                    kit.enabled(!kit.enabled());
                    saveAndSend(player, kit, "kit.saved", Placeholder.unparsed("kit", kit.name()));
                    manager(player, kit);
                } else {
                    usage(player, "/akd toggle <kit> enabled");
                }
            });
            case "settings" -> withKit(player, args, kit -> settings(player, kit));
            case "contents" -> withKit(player, args, kit -> items(player, kit));
            case "rename" -> withKit(player, args, kit -> rename(player, kit));
            case "clone" -> withKit(player, args, kit -> {
                if (args.length < 3) {
                    usage(player, "/akd clone <kit> <newname>");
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
            default -> usage(player, "/akd [list|add|delete|icon|toggle|settings|contents|rename|clone|give]");
        }
        return true;
    }

    private void manager(Player player, Kit kit) {
        new KitManagerGui(plugin, player, kit, action -> managerAction(player, kit, action)).open();
    }

    private void managerAction(Player player, Kit kit, String action) {
        switch (action) {
            case "icon" -> icon(player, kit);
            case "rename" -> rename(player, kit);
            case "delete" -> confirmDelete(player, kit);
            case "settings" -> settings(player, kit);
            case "toggle" -> {
                kit.enabled(!kit.enabled());
                plugin.kits().save(kit);
                manager(player, kit);
            }
            case "items" -> items(player, kit);
            case "close" -> player.closeInventory();
            default -> {
            }
        }
    }

    private void icon(Player player, Kit kit) {
        new ItemPickerGui(plugin, player, item -> {
            kit.icon(item);
            plugin.kits().save(kit);
            Sfx.save(player);
            manager(player, kit);
        }).open();
    }

    private void rename(Player player, Kit kit) {
        player.showDialog(Dialogs.text(plugin.messages(), "gui.editor-rename", "kit_name", name -> {
            Kit renamed = new Kit(name, kit.icon(), kit.contents(), kit.enabled(), kit.hitDelay(), kit.knockback());
            plugin.kits().delete(kit.name());
            saveAndSend(player, renamed, "kit.saved", Placeholder.unparsed("kit", name));
            manager(player, renamed);
        }));
    }

    private void confirmDelete(Player player, Kit kit) {
        player.showDialog(Dialogs.confirm(plugin.messages(), () -> {
            plugin.kits().delete(kit.name());
            plugin.messages().send(player, "kit.deleted", Placeholder.unparsed("kit", kit.name()));
            Sfx.error(player);
            player.closeInventory();
        }));
    }

    private void items(Player player, Kit kit) {
        new KitItemEditor(plugin, player, kit, action -> managerAction(player, kit, action)).open();
    }

    private void settings(Player player, Kit kit) {
        player.showDialog(Dialogs.kit(plugin.messages(), kit, updated -> {
            plugin.kits().save(updated);
            Sfx.save(player);
            plugin.messages().send(player, "kit.saved", Placeholder.unparsed("kit", updated.name()));
            manager(player, updated);
        }));
    }

    private void withKit(Player player, String[] args, Consumer<Kit> consumer) {
        if (args.length < 2) {
            usage(player, "/akd <action> <kit>");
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
        Sfx.save(player);
        plugin.messages().send(player, key, placeholders);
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

    private void usage(Player player, String text) {
        plugin.messages().send(player, "usage", Placeholder.unparsed("usage", text));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("list", "add", "delete", "icon", "toggle", "settings", "contents", "rename", "clone", "give");
        }
        return List.of();
    }
}
