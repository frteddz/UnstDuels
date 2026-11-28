package net.unstpvp.duels.player;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import net.unstpvp.duels.util.ItemCodec;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;


public final class LoadoutService {
    private final JavaPlugin plugin;
    private final Database database;

    public LoadoutService(JavaPlugin plugin, Database database) {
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

    public CompletableFuture<Optional<List<ItemStack>>> get(UUID uuid, String kit) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT items FROM loadouts WHERE uuid = ? AND kit = ?")) {
                statement.setString(1, uuid.toString());
                statement.setString(2, kit);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return Optional.of(ItemCodec.decode(result.getString("items")));
                    }
                }
            }
            return Optional.empty();
        });
    }

    public void save(UUID uuid, String kit, List<ItemStack> items) {
        async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO loadouts (uuid, kit, items) VALUES (?, ?, ?)")) {
                statement.setString(1, uuid.toString());
                statement.setString(2, kit);
                statement.setString(3, ItemCodec.encode(items));
                statement.executeUpdate();
            }
            return null;
        });
    }
}
