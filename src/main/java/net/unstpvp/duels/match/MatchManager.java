package net.unstpvp.duels.match;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.arena.Arena;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class MatchManager {
    private final UnstDuelsPlugin plugin;
    private final Map<UUID, Match> byPlayer = new ConcurrentHashMap<>();
    private final Set<Match> matches = ConcurrentHashMap.newKeySet();
    private final AtomicInteger ids = new AtomicInteger();

    public MatchManager(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    public Match matchOf(Player player) {
        return byPlayer.get(player.getUniqueId());
    }

    public Set<Match> matches() {
        return matches;
    }

    public void start(Kit kit, Player first, Player second, int rounds, boolean spectators, boolean showHealth, boolean dropItems) {
        plugin.arenas().all().thenAccept(arenas -> plugin.getServer().getScheduler().runTask(plugin, () -> {
            Optional<Arena> chosen = arenas.stream()
                    .filter(arena -> arena.kits().isEmpty() || arena.kits().contains(kit.name()))
                    .findFirst();
            if (chosen.isEmpty()) {
                plugin.messages().send(first, "queue.no-kits");
                plugin.messages().send(second, "queue.no-kits");
                return;
            }
            Arena arena = chosen.get();
            int id = ids.incrementAndGet();
            org.bukkit.Location offset = plugin.copier().createInstance(arena, id);
            Match match = new Match(id, kit, first, second, arena, offset, rounds, spectators, showHealth, dropItems);
            matches.add(match);
            byPlayer.put(first.getUniqueId(), match);
            byPlayer.put(second.getUniqueId(), match);
            prepare(match);
            plugin.effects().kitPop(first, kit.icon());
            plugin.effects().kitPop(second, kit.icon());
            plugin.messages().send(first, "duel.accepted-broadcast",
                    Placeholder.unparsed("p1", first.getName()),
                    Placeholder.unparsed("p2", second.getName()),
                    Placeholder.unparsed("kit", kit.name()));
            match.state(MatchState.STARTING);
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (matches.contains(match)) {
                    match.state(MatchState.ACTIVE);
                    match.startedAt(System.currentTimeMillis());
                    plugin.messages().send(first, "duel.round", Placeholder.unparsed("round", "1"), Placeholder.unparsed("rounds", String.valueOf(rounds)));
                    plugin.messages().send(second, "duel.round", Placeholder.unparsed("round", "1"), Placeholder.unparsed("rounds", String.valueOf(rounds)));
                }
            }, 60L);
        }));
    }

    private void prepare(Match match) {
        for (Player player : List.of(match.first(), match.second())) {
            player.getInventory().clear();
            List<ItemStack> contents = match.kit().contents();
            for (int i = 0; i < 36 && i < contents.size(); i++) {
                ItemStack item = contents.get(i);
                if (item != null && !item.getType().isAir()) {
                    player.getInventory().addItem(item);
                }
            }
            if (contents.size() > 36) {
                player.getInventory().setHelmet(contents.get(36));
            }
            if (contents.size() > 37) {
                player.getInventory().setChestplate(contents.get(37));
            }
            if (contents.size() > 38) {
                player.getInventory().setLeggings(contents.get(38));
            }
            if (contents.size() > 39) {
                player.getInventory().setBoots(contents.get(39));
            }
            if (contents.size() > 40) {
                player.getInventory().setItemInOffHand(contents.get(40));
            }
        }
        match.first().teleport(match.spawnFirst());
        match.second().teleport(match.spawnSecond());
    }

    public void onDeath(Player victim) {
        Match match = byPlayer.get(victim.getUniqueId());
        if (match == null || match.state() != MatchState.ACTIVE) {
            return;
        }
        Player killer = match.winner(victim);
        plugin.stats().get(victim.getUniqueId()).thenAccept(stats -> {
            stats.death();
            plugin.stats().save(stats);
        });
        plugin.stats().get(killer.getUniqueId()).thenAccept(stats -> {
            stats.kill();
            plugin.stats().save(stats);
        });
        match.recordRound(victim);
        if (!match.dropItems()) {
            victim.getInventory().clear();
        }
        if (match.finished()) {
            Player winner = match.scoreFirst() > match.scoreSecond() ? match.first() : match.second();
            Player loser = winner.equals(match.first()) ? match.second() : match.first();
            plugin.stats().get(winner.getUniqueId()).thenAccept(stats -> {
                stats.win();
                plugin.stats().save(stats);
            });
            plugin.stats().get(loser.getUniqueId()).thenAccept(stats -> {
                stats.lose();
                plugin.stats().save(stats);
            });
            plugin.messages().send(winner, "duel.won", Placeholder.unparsed("opponent", loser.getName()));
            plugin.messages().send(loser, "duel.lost", Placeholder.unparsed("opponent", winner.getName()));
            end(match);
            return;
        }
        prepare(match);
        plugin.messages().send(match.first(), "duel.round",
                Placeholder.unparsed("round", String.valueOf(match.round())),
                Placeholder.unparsed("rounds", String.valueOf(match.rounds())));
        plugin.messages().send(match.second(), "duel.round",
                Placeholder.unparsed("round", String.valueOf(match.round())),
                Placeholder.unparsed("rounds", String.valueOf(match.rounds())));
    }

    public void end(Match match) {
        if (!matches.remove(match)) {
            return;
        }
        match.state(MatchState.ENDED);
        long seconds = match.startedAt() == 0 ? 0 : (System.currentTimeMillis() - match.startedAt()) / 1000;
        plugin.stats().get(match.first().getUniqueId()).thenAccept(stats -> {
            stats.addPlayTime((int) seconds);
            plugin.stats().save(stats);
        });
        plugin.stats().get(match.second().getUniqueId()).thenAccept(stats -> {
            stats.addPlayTime((int) seconds);
            plugin.stats().save(stats);
        });
        plugin.copier().destroyInstance(match.arena(), match.spawnFirst().clone().subtract(match.arena().spawn1()));
        for (Player player : List.of(match.first(), match.second())) {
            byPlayer.remove(player.getUniqueId());
            player.getInventory().clear();
            if (plugin.lobby() != null) {
                player.teleport(plugin.lobby());
            }
        }
        for (Player spectator : match.spectators()) {
            byPlayer.remove(spectator.getUniqueId());
            if (plugin.lobby() != null) {
                spectator.teleport(plugin.lobby());
            }
        }
        match.spectators().clear();
    }

    public void addSpectator(Match match, Player player) {
        match.spectators().add(player);
        byPlayer.put(player.getUniqueId(), match);
    }

    public void forceEnd(Player player) {
        Match match = byPlayer.get(player.getUniqueId());
        if (match != null) {
            end(match);
        }
    }

    public void onQuit(Player player) {
        Match match = byPlayer.get(player.getUniqueId());
        if (match == null) {
            return;
        }
        if (match.spectators().remove(player)) {
            byPlayer.remove(player.getUniqueId());
            return;
        }
        if (match.state() == MatchState.ACTIVE) {
            onDeath(player);
        } else {
            end(match);
        }
    }
}
