package net.unstpvp.duels.queue;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class QueueManager {
    private final UnstDuelsPlugin plugin;
    private final Map<String, Set<UUID>> queues = new ConcurrentHashMap<>();
    private final Map<UUID, ItemDisplay> hats = new ConcurrentHashMap<>();
    private final Map<UUID, String> kits = new ConcurrentHashMap<>();

    public QueueManager(UnstDuelsPlugin plugin) {
        this.plugin = plugin;
    }

    public void join(Player player, Kit kit) {
        leave(player);
        Set<UUID> queue = queues.computeIfAbsent(kit.name(), key -> ConcurrentHashMap.newKeySet());
        queue.add(player.getUniqueId());
        kits.put(player.getUniqueId(), kit.name());
        spawnHat(player, kit);
        plugin.effects().queue(player);
        plugin.messages().send(player, "queue.joined", Placeholder.unparsed("kit", kit.name()));

        if (queue.size() >= 2) {
            List<UUID> pair = new ArrayList<>(queue).subList(0, 2);
            Player first = plugin.getServer().getPlayer(pair.get(0));
            Player second = plugin.getServer().getPlayer(pair.get(1));
            if (first == null || second == null) {
                return;
            }
            leave(first);
            leave(second);
            plugin.messages().send(first, "queue.found", Placeholder.unparsed("opponent", second.getName()));
            plugin.messages().send(second, "queue.found", Placeholder.unparsed("opponent", first.getName()));
            plugin.matches().start(kit, first, second, 3, true, true, false);
        }
    }

    private void spawnHat(Player player, Kit kit) {
        Location location = player.getLocation().add(0, 2.2, 0);
        ItemDisplay display = player.getWorld().spawn(location, ItemDisplay.class, entity -> {
            entity.setItemStack(kit.icon());
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            entity.setBillboard(org.bukkit.entity.Display.Billboard.FIXED);
            entity.setDisplayWidth(0.4F);
            entity.setDisplayHeight(0.4F);
            entity.setInvulnerable(true);
        });
        hats.put(player.getUniqueId(), display);
    }

    public void leave(Player player) {
        UUID uuid = player.getUniqueId();
        String kitName = kits.remove(uuid);
        if (kitName != null) {
            Set<UUID> queue = queues.get(kitName);
            if (queue != null) {
                queue.remove(uuid);
                if (queue.isEmpty()) {
                    queues.remove(kitName);
                }
            }
        }
        ItemDisplay display = hats.remove(uuid);
        if (display != null) {
            display.remove();
        }
    }

    public void tick() {
        for (Map.Entry<UUID, ItemDisplay> entry : hats.entrySet()) {
            Player player = plugin.getServer().getPlayer(entry.getKey());
            ItemDisplay display = entry.getValue();
            if (player == null || !player.isOnline()) {
                display.remove();
                hats.remove(entry.getKey());
                continue;
            }
            Location location = player.getLocation().add(0, 2.2, 0);
            location.setYaw((display.getLocation().getYaw() + 4F) % 360F);
            display.teleport(location);
        }
    }

    public int size() {
        return hats.size();
    }

    public void clear(String kitName) {
        List<UUID> remove = new ArrayList<>();
        for (Map.Entry<UUID, String> entry : kits.entrySet()) {
            if (kitName == null || entry.getValue().equals(kitName)) {
                remove.add(entry.getKey());
            }
        }
        for (UUID uuid : remove) {
            Player player = plugin.getServer().getPlayer(uuid);
            if (player != null) {
                leave(player);
            }
        }
    }

    public void clearAll() {
        clear(null);
    }
}
