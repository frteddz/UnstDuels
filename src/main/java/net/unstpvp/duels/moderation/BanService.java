package net.unstpvp.duels.moderation;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;


public final class BanService {
    private final JavaPlugin plugin;
    private final Database database;

    public BanService(JavaPlugin plugin, Database database) {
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

    public CompletableFuture<Boolean> isBanned(UUID uuid) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT expires FROM bans WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        long expires = result.getLong("expires");
                        if (expires == 0 || expires > System.currentTimeMillis()) {
                            return true;
                        }
                    }
                }
            }
            return false;
        });
    }

    public CompletableFuture<Void> ban(UUID uuid, long expires, String reason) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO bans (uuid, reason, expires) VALUES (?, ?, ?)")) {
                statement.setString(1, uuid.toString());
                statement.setString(2, reason);
                statement.setLong(3, expires);
                statement.executeUpdate();
            }
            return null;
        });
    }

    public CompletableFuture<Void> unban(UUID uuid) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM bans WHERE uuid = ?")) {
                statement.setString(1, uuid.toString());
                statement.executeUpdate();
            }
            return null;
        });
    }

    public CompletableFuture<List<String>> list() {
        return async(() -> {
            List<String> entries = new ArrayList<>();
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT uuid, reason, expires FROM bans");
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    long expires = result.getLong("expires");
                    String until = expires == 0 ? "never" : new java.util.Date(expires).toString();
                    entries.add(result.getString("uuid") + " " + until + " " + result.getString("reason"));
                }
            }
            return entries;
        });
    }
}
