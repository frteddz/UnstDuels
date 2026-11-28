package net.unstpvp.duels.command;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.gui.dialog.Dialogs;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DuelCommand implements TabExecutor {
    private final UnstDuelsPlugin plugin;
    private final Map<UUID, Request> requests = new ConcurrentHashMap<>();

    public record Request(UUID from, UUID to, String kit, int rounds, boolean spectators, boolean showHealth,
                          boolean dropItems) {
    }

    public DuelCommand(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            plugin.messages().send(sender, "player-only");
            return true;
        }
        if (args.length == 0) {
            plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/duel <player>"));
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "accept" -> accept(player);
            case "deny" -> deny(player);
            case "cancel" -> cancel(player);
            case "leave" -> {
                plugin.queue().leave(player);
                plugin.messages().send(player, "queue.left");
            }
            case "stats" -> plugin.profile().show(player, args.length > 1 ? args[1] : player.getName());
            case "help" -> plugin.messages().send(player, "usage", Placeholder.unparsed("usage", "/duel <player>"));
            default -> challenge(player, args[0]);
        }
        return true;
    }

    private void challenge(Player player, String targetName) {
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            plugin.messages().send(player, "player-not-found", Placeholder.unparsed("name", targetName));
            return;
        }
        if (target.equals(player)) {
            plugin.messages().send(player, "duel.self");
            return;
        }
        plugin.bans().isBanned(player.getUniqueId()).thenAccept(banned -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (banned) {
                plugin.messages().send(player, "no-permission");
            } else {
                openKitDialog(player, target);
            }
        }));
    }

    private void openKitDialog(Player player, Player target) {
        plugin.settings().get(target.getUniqueId()).thenAccept(settings -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!settings.requests()) {
                plugin.messages().send(player, "duel.requests-off");
                return;
            }
            plugin.kits().findAll().thenAccept(kits -> plugin.getServer().getScheduler().runTask(plugin, () -> {
                List<Kit> enabled = kits.stream().filter(Kit::enabled).toList();
                if (enabled.isEmpty()) {
                    plugin.messages().send(player, "queue.empty");
                    return;
                }
                player.showDialog(Dialogs.duelRequest(plugin.messages(), enabled, choice -> {
                    requests.put(player.getUniqueId(), new Request(player.getUniqueId(), target.getUniqueId(),
                            choice.kit(), choice.rounds(), choice.spectators(), choice.showHealth(), choice.dropItems()));
                    plugin.effects().request(player);
                    plugin.effects().request(target);
                    plugin.messages().send(player, "duel.sent", Placeholder.unparsed("target", target.getName()));
                    plugin.messages().send(target, "duel.received", Placeholder.unparsed("sender", player.getName()),
                            Placeholder.unparsed("kit", choice.kit()));
                }));
            }));
        }));
    }

    private void accept(Player player) {
        Request request = requests.values().stream()
                .filter(value -> value.to().equals(player.getUniqueId()))
                .findFirst().orElse(null);
        if (request == null) {
            plugin.messages().send(player, "duel.no-request");
            return;
        }
        requests.remove(request.from());
        Player challenger = Bukkit.getPlayer(request.from());
        if (challenger == null || !challenger.isOnline()) {
            plugin.messages().send(player, "duel.target-offline");
            return;
        }
        plugin.kits().find(request.kit()).thenAccept(optional -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (optional.isEmpty()) {
                plugin.messages().send(player, "kit.not-found", Placeholder.unparsed("kit", request.kit()));
                return;
            }
            plugin.messages().send(challenger, "duel.accepted", Placeholder.unparsed("target", player.getName()));
            plugin.matches().start(optional.get(), challenger, player, request.rounds(), request.spectators(),
                    request.showHealth(), request.dropItems());
        }));
    }

    private void deny(Player player) {
        Request request = requests.values().stream()
                .filter(value -> value.to().equals(player.getUniqueId()))
                .findFirst().orElse(null);
        if (request == null) {
            plugin.messages().send(player, "duel.no-request");
            return;
        }
        requests.remove(request.from());
        Player challenger = Bukkit.getPlayer(request.from());
        if (challenger != null) {
            plugin.messages().send(challenger, "duel.denied", Placeholder.unparsed("target", player.getName()));
        }
    }

    private void cancel(Player player) {
        Request request = requests.remove(player.getUniqueId());
        if (request == null) {
            plugin.messages().send(player, "duel.no-request");
            return;
        }
        Player target = Bukkit.getPlayer(request.to());
        if (target != null) {
            plugin.messages().send(target, "duel.denied", Placeholder.unparsed("target", player.getName()));
        }
        plugin.messages().send(player, "duel.ended");
    }

    public void cancelFor(Player player) {
        requests.remove(player.getUniqueId());
        requests.values().removeIf(request -> request.to().equals(player.getUniqueId()));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("accept", "deny", "cancel", "leave", "stats", "help");
        }
        return List.of();
    }
}
