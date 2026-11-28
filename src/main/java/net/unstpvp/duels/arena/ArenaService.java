package net.unstpvp.duels.arena;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import net.unstpvp.duels.util.LocationCodec;
import org.bukkit.Location;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;


public final class ArenaService {
    private final JavaPlugin plugin;
    private final Database database;
    private final Map<String, Arena> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Location[]> selections = new ConcurrentHashMap<>();

    public ArenaService(JavaPlugin plugin, Database database) {
        this.plugin = plugin;
        this.database = database;
    }

    private <T> CompletableFuture<T> async(CheckedSupplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                future.complete(supplier.get());
            } catch (Exception exception) {
                future.completeExceptionally(exception);
            }
        });
        return future;
    }

    public CompletableFuture<List<Arena>> all() {
        return async(() -> {
            List<Arena> arenas = new ArrayList<>();
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM arenas");
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    arenas.add(read(result));
                }
            }
            arenas.forEach(arena -> cache.put(arena.name(), arena));
            return arenas;
        });
    }

    public CompletableFuture<Optional<Arena>> find(String name) {
        Arena cached = cache.get(name);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM arenas WHERE name = ?")) {
                statement.setString(1, name);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        Arena arena = read(result);
                        cache.put(name, arena);
                        return Optional.of(arena);
                    }
                }
            }
            return Optional.empty();
        });
    }

    public void save(Arena arena) {
        cache.put(arena.name(), arena);
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO arenas (name, world, min_x, min_y, min_z, max_x, max_y, max_z, spawn1, spawn2, kits) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                statement.setString(1, arena.name());
                statement.setString(2, arena.world());
                statement.setInt(3, (int) arena.min().getX());
                statement.setInt(4, (int) arena.min().getY());
                statement.setInt(5, (int) arena.min().getZ());
                statement.setInt(6, (int) arena.max().getX());
                statement.setInt(7, (int) arena.max().getY());
                statement.setInt(8, (int) arena.max().getZ());
                statement.setString(9, LocationCodec.encode(arena.spawn1()));
                statement.setString(10, LocationCodec.encode(arena.spawn2()));
                statement.setString(11, String.join(",", arena.kits()));
                statement.executeUpdate();
            }
            return null;
        });
    }

    public void delete(String name) {
        cache.remove(name);
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM arenas WHERE name = ?")) {
                statement.setString(1, name);
                statement.executeUpdate();
            }
            return null;
        });
    }

    public void select(UUID uuid, Location location) {
        Location[] points = selections.computeIfAbsent(uuid, key -> new Location[2]);
        if (points[0] == null || points[1] != null) {
            points[0] = location;
            points[1] = null;
        } else {
            points[1] = location;
        }
    }

    public Location[] selection(UUID uuid) {
        return selections.getOrDefault(uuid, new Location[2]);
    }

    public void clearSelection(UUID uuid) {
        selections.remove(uuid);
    }

    private Arena read(ResultSet result) throws Exception {
        String name = result.getString("name");
        String worldName = result.getString("world");
        org.bukkit.World world = plugin.getServer().getWorld(worldName);
        Location min = new Location(world, result.getInt("min_x"), result.getInt("min_y"), result.getInt("min_z"));
        Location max = new Location(world, result.getInt("max_x"), result.getInt("max_y"), result.getInt("max_z"));
        Location spawn1 = LocationCodec.decode(result.getString("spawn1"), worldName);
        Location spawn2 = LocationCodec.decode(result.getString("spawn2"), worldName);
        String kitsRaw = result.getString("kits");
        List<String> kits = kitsRaw == null || kitsRaw.isBlank() ? List.of() : Arrays.asList(kitsRaw.split(","));
        return new Arena(name, worldName, min, max, spawn1, spawn2, kits);
    }
}
