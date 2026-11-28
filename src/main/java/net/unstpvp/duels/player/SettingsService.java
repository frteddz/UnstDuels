package net.unstpvp.duels.player;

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

public final class SettingsService {
    private final JavaPlugin plugin;
    private final Database database;
    private final Map<UUID, PlayerSettings> cache = new ConcurrentHashMap<>();

    public SettingsService(JavaPlugin plugin, Database database) {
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

    public PlayerSettings current(UUID uuid) {
        return cache.getOrDefault(uuid, PlayerSettings.defaults());
    }

    public CompletableFuture<PlayerSettings> get(UUID uuid) {
        PlayerSettings settings = cache.get(uuid);
        if (settings != null) {
            return CompletableFuture.completedFuture(settings);
        }
        return async(() -> {
            PlayerSettings loaded = PlayerSettings.defaults();
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM settings WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        loaded = new PlayerSettings(
                                result.getInt("spectators") == 1,
                                result.getInt("requests") == 1,
                                result.getInt("sounds") == 1,
                                result.getInt("particles") == 1
                        );
                    }
                }
            }
            cache.put(uuid, loaded);
            return loaded;
        });
    }

    public void set(UUID uuid, PlayerSettings settings) {
        cache.put(uuid, settings);
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO settings (uuid, spectators, requests, sounds, particles) VALUES (?, ?, ?, ?, ?)")) {
                statement.setString(1, uuid.toString());
                statement.setInt(2, settings.spectators() ? 1 : 0);
                statement.setInt(3, settings.requests() ? 1 : 0);
                statement.setInt(4, settings.sounds() ? 1 : 0);
                statement.setInt(5, settings.particles() ? 1 : 0);
                statement.executeUpdate();
            }
            return null;
        });
    }
}
