package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.arena.Arena;
import net.unstpvp.duels.gui.dialog.Dialogs;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.Arrays;
import java.util.List;

public final class DuelAdminCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;

    public DuelAdminCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        switch (label.toLowerCase()) {
            case "dueladmin" -> player.showDialog(Dialogs.adminHub(plugin.messages()));
            case "duelreload" -> {
                plugin.messages().reload();
                plugin.messages().send(player, "admin.reload");
            }
            case "duelconfig" -> player.showDialog(Dialogs.adminHub(plugin.messages()));
            case "dueldebug" -> plugin.messages().send(player, "admin.debug",
                    Placeholder.unparsed("matches", String.valueOf(plugin.matches().matches().size())),
                    Placeholder.unparsed("queues", String.valueOf(plugin.queue().size())),
                    Placeholder.unparsed("kits", "0"));
            case "duelsaveall" -> plugin.messages().send(player, "admin.saved");
            case "arenacreate" -> createArena(player, args);
            case "arenadelete" -> {
                if (args.length < 2) {
                    usage(player, "/arenadelete <name>");
                    return true;
                }
                plugin.arenas().delete(args[1]);
                plugin.messages().send(player, "arena.deleted", Placeholder.unparsed("arena", args[1]));
            }
            case "arenalist" -> plugin.arenas().all().thenAccept(arenas -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.messages().send(player, "arena.list-header");
                arenas.forEach(arena -> plugin.messages().send(player, "arena.list-entry", Placeholder.unparsed("arena", arena.name())));
            }));
            case "arenainfo" -> {
                if (args.length < 2) {
                    usage(player, "/arenainfo <name>");
                    return true;
                }
                plugin.arenas().find(args[1]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (optional.isEmpty()) {
                        plugin.messages().send(player, "arena.not-found", Placeholder.unparsed("arena", args[1]));
                        return;
                    }
                    Arena arena = optional.get();
                    plugin.messages().send(player, "arena.info",
                            Placeholder.unparsed("arena", arena.name()),
                            Placeholder.unparsed("world", arena.world()),
                            Placeholder.unparsed("bounds", arena.min().getBlockX() + "," + arena.min().getBlockY() + "," + arena.min().getBlockZ()
                                    + " to " + arena.max().getBlockX() + "," + arena.max().getBlockY() + "," + arena.max().getBlockZ()));
                }));
            }
            case "arenasetspawn" -> setSpawn(player, args);
            case "arenawand" -> giveWand(player);
            case "arenasave" -> createArena(player, args);
            case "arenatest" -> {
                if (args.length < 2) {
                    usage(player, "/arenatest <name>");
                    return true;
                }
                plugin.arenas().find(args[1]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (optional.isEmpty() || optional.get().spawn1() == null) {
                        plugin.messages().send(player, "arena.not-found", Placeholder.unparsed("arena", args[1]));
                        return;
                    }
                    player.teleport(optional.get().spawn1());
                }));
            }
            case "arenasetkits" -> setKits(player, args);
            case "duelsetlobby" -> {
                plugin.lobby(player.getLocation());
                plugin.messages().send(player, "admin.lobby");
            }
            case "duelqueueadmin" -> player.showDialog(Dialogs.adminHub(plugin.messages()));
            case "duelclearqueue" -> {
                plugin.queue().clear(args.length > 1 ? args[1] : null);
                plugin.messages().send(player, "admin.queue-cleared");
            }
            case "duelcancel" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    usage(player, "/duelcancel <player>");
                    return true;
                }
                plugin.matches().forceEnd(target);
                plugin.duelCommand().cancelFor(target);
                plugin.messages().send(player, "admin.duel-cancelled", Placeholder.unparsed("player", target.getName()));
            }
            case "duelforce" -> forceDuel(player, args);
            case "duelend" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    usage(player, "/duelend <player>");
                    return true;
                }
                plugin.matches().forceEnd(target);
                plugin.messages().send(player, "admin.match-ended", Placeholder.unparsed("player", target.getName()));
            }
            case "duelban" -> {
                if (args.length < 2) {
                    usage(player, "/duelban <player> [duration] [reason]");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    plugin.messages().send(player, "player-not-found", Placeholder.unparsed("name", args[1]));
                    return true;
                }
                long expires = args.length > 2 && !args[2].equalsIgnoreCase("forever")
                        ? System.currentTimeMillis() + parseDuration(args[2]) : 0;
                String reason = args.length > 3 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : "Duel ban";
                plugin.bans().ban(target.getUniqueId(), expires, reason);
                plugin.messages().send(player, "admin.banned", Placeholder.unparsed("player", target.getName()));
            }
            case "duelunban" -> {
                if (args.length < 2) {
                    usage(player, "/duelunban <player>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    plugin.messages().send(player, "player-not-found", Placeholder.unparsed("name", args[1]));
                    return true;
                }
                plugin.bans().unban(target.getUniqueId());
                plugin.messages().send(player, "admin.unbanned", Placeholder.unparsed("player", target.getName()));
            }
            case "duelbanlist" -> plugin.bans().list().thenAccept(entries -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.messages().send(player, "admin.banlist-header");
                entries.forEach(entry -> plugin.messages().send(player, "admin.banlist-entry", Placeholder.unparsed("player", entry)));
            }));
            case "duelresetstats" -> {
                if (args.length < 2) {
                    usage(player, "/duelresetstats <player>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                if (target == null) {
                    plugin.messages().send(player, "player-not-found", Placeholder.unparsed("name", args[1]));
                    return true;
                }
                plugin.stats().clear(target.getUniqueId());
                plugin.messages().send(player, "admin.stats-reset", Placeholder.unparsed("player", target.getName()));
            }
            case "dueltp" -> {
                if (args.length < 3) {
                    usage(player, "/dueltp <player> <arena>");
                    return true;
                }
                Player target = Bukkit.getPlayerExact(args[1]);
                plugin.arenas().find(args[2]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (target == null || optional.isEmpty() || optional.get().spawn1() == null) {
                        usage(player, "/dueltp <player> <arena>");
                        return;
                    }
                    target.teleport(optional.get().spawn1());
                    plugin.messages().send(player, "admin.teleported",
                            Placeholder.unparsed("player", target.getName()), Placeholder.unparsed("arena", args[2]));
                }));
            }
            case "duelannounce" -> {
                if (args.length < 2) {
                    usage(player, "/duelannounce <message>");
                    return true;
                }
                Bukkit.broadcast(plugin.messages().get("admin.announce", Placeholder.unparsed("message", String.join(" ", args))));
            }
            default -> usage(player, "/dueladmin");
        }
        return true;
    }

    private void usage(Player player, String text) {
        plugin.messages().send(player, "usage", Placeholder.unparsed("usage", text));
    }

    private long parseDuration(String value) {
        try {
            long amount = Long.parseLong(value.substring(0, value.length() - 1));
            char unit = value.charAt(value.length() - 1);
            return switch (unit) {
                case 'd' -> amount * 86400000L;
                case 'h' -> amount * 3600000L;
                default -> amount * 60000L;
            };
        } catch (Exception exception) {
            return 60000L;
        }
    }

    private void giveWand(Player player) {
        ItemStack axe = new ItemStack(org.bukkit.Material.GOLDEN_AXE);
        ItemMeta meta = axe.getItemMeta();
        meta.displayName(plugin.messages().get("arena.wand-name"));
        meta.getPersistentDataContainer().set(new NamespacedKey(plugin, "arena_wand"), PersistentDataType.BYTE, (byte) 1);
        axe.setItemMeta(meta);
        player.getInventory().addItem(axe);
        plugin.effects().save(player);
    }

    private void createArena(Player player, String[] args) {
        if (args.length < 2) {
            usage(player, "/arenacreate <name>");
            return;
        }
        Location[] selection = plugin.arenas().selection(player.getUniqueId());
        if (selection[0] == null || selection[1] == null) {
            plugin.messages().send(player, "arena.selection-missing");
            return;
        }
        Location min = new Location(selection[0].getWorld(),
                Math.min(selection[0].getBlockX(), selection[1].getBlockX()),
                Math.min(selection[0].getBlockY(), selection[1].getBlockY()),
                Math.min(selection[0].getBlockZ(), selection[1].getBlockZ()));
        Location max = new Location(selection[0].getWorld(),
                Math.max(selection[0].getBlockX(), selection[1].getBlockX()),
                Math.max(selection[0].getBlockY(), selection[1].getBlockY()),
                Math.max(selection[0].getBlockZ(), selection[1].getBlockZ()));
        Arena arena = new Arena(args[1], min.getWorld().getName(), min, max, min, max, List.of());
        plugin.arenas().save(arena);
        plugin.arenas().clearSelection(player.getUniqueId());
        plugin.effects().save(player);
        plugin.messages().send(player, "arena.created", Placeholder.unparsed("arena", args[1]));
    }

    private void setSpawn(Player player, String[] args) {
        if (args.length < 3) {
            usage(player, "/arenasetspawn <arena_name> <player1|player2> <delete_spawn>");
            return;
        }
        plugin.arenas().find(args[1]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (optional.isEmpty()) {
                plugin.messages().send(player, "arena.not-found", Placeholder.unparsed("arena", args[1]));
                return;
            }
            Arena arena = optional.get();
            boolean remove = args.length > 3 && args[3].equalsIgnoreCase("delete_spawn");
            Location spawn = remove ? null : player.getLocation().clone();
            Arena updated = args[2].equalsIgnoreCase("player2")
                    ? new Arena(arena.name(), arena.world(), arena.min(), arena.max(), arena.spawn1(), spawn, arena.kits())
                    : new Arena(arena.name(), arena.world(), arena.min(), arena.max(), spawn, arena.spawn2(), arena.kits());
            plugin.arenas().save(updated);
            plugin.messages().send(player, remove ? "arena.spawn-deleted" : "arena.spawn-set",
                    Placeholder.unparsed("slot", args[2]), Placeholder.unparsed("arena", args[1]));
        }));
    }

    private void setKits(Player player, String[] args) {
        if (args.length < 2) {
            usage(player, "/arenasetkits <name> [kits...]");
            return;
        }
        plugin.arenas().find(args[1]).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (optional.isEmpty()) {
                plugin.messages().send(player, "arena.not-found", Placeholder.unparsed("arena", args[1]));
                return;
            }
            Arena arena = optional.get();
            Arena updated = new Arena(arena.name(), arena.world(), arena.min(), arena.max(), arena.spawn1(), arena.spawn2(),
                    Arrays.asList(Arrays.copyOfRange(args, 2, args.length)));
            plugin.arenas().save(updated);
            plugin.messages().send(player, "arena.saved", Placeholder.unparsed("arena", args[1]));
        }));
    }

    private void forceDuel(Player player, String[] args) {
        if (args.length < 3) {
            usage(player, "/duelforce <player1> <player2> [kit]");
            return;
        }
        Player first = Bukkit.getPlayerExact(args[1]);
        Player second = Bukkit.getPlayerExact(args[2]);
        if (first == null || second == null) {
            usage(player, "/duelforce <player1> <player2> [kit]");
            return;
        }
        plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            Kit kit = args.length > 3
                    ? kits.stream().filter(value -> value.name().equals(args[3])).findFirst().orElse(null)
                    : kits.stream().filter(Kit::enabled).findFirst().orElse(null);
            if (kit == null) {
                plugin.messages().send(player, "kit.not-found", Placeholder.unparsed("kit", args.length > 3 ? args[3] : "none"));
                return;
            }
            plugin.matches().start(kit, first, second, 3, true, true, false);
        }));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
