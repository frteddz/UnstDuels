package net.unstpvp.duels.stats;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;


public final class StatsService {
    private final JavaPlugin plugin;
    private final Database database;
    private final Map<UUID, PlayerStats> cache = new ConcurrentHashMap<>();

    public StatsService(JavaPlugin plugin, Database database) {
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

    public CompletableFuture<PlayerStats> get(UUID uuid) {
        PlayerStats stats = cache.get(uuid);
        if (stats != null) {
            return CompletableFuture.completedFuture(stats);
        }
        return async(() -> {
            PlayerStats loaded = new PlayerStats(uuid);
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM stats WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        loaded.winCount(result.getInt("wins"));
                        loaded.lossCount(result.getInt("losses"));
                        loaded.killCount(result.getInt("kills"));
                        loaded.deathCount(result.getInt("deaths"));
                        loaded.playTime(result.getInt("play_time"));
                    }
                }
            }
            cache.put(uuid, loaded);
            return loaded;
        });
    }

    public void save(PlayerStats stats) {
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO stats (uuid, wins, losses, kills, deaths, play_time) VALUES (?, ?, ?, ?, ?, ?)")) {
                statement.setString(1, stats.uuid().toString());
                statement.setInt(2, stats.wins());
                statement.setInt(3, stats.losses());
                statement.setInt(4, stats.kills());
                statement.setInt(5, stats.deaths());
                statement.setInt(6, stats.playTime());
                statement.executeUpdate();
            }
            return null;
        });
    }

    public void clear(UUID uuid) {
        cache.remove(uuid);
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM stats WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                statement.executeUpdate();
            }
            return null;
        });
    }
}
