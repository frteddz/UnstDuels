package net.unstpvp.duels.kit;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import net.unstpvp.duels.util.ItemCodec;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;


public final class SQLiteKitRepository implements KitRepository {
    private final JavaPlugin plugin;
    private final Database database;

    public SQLiteKitRepository(JavaPlugin plugin, Database database) {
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

    @Override
    public CompletableFuture<List<Kit>> findAll() {
        return async(() -> {
            List<Kit> kits = new ArrayList<>();
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM kits");
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    kits.add(read(result));
                }
            }
            return kits;
        });
    }

    @Override
    public CompletableFuture<Optional<Kit>> find(String name) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("SELECT * FROM kits WHERE name = ?")) {
                statement.setString(1, name);
                try (ResultSet result = statement.executeQuery()) {
                    if (result.next()) {
                        return Optional.of(read(result));
                    }
                }
            }
            return Optional.empty();
        });
    }

    @Override
    public CompletableFuture<Void> save(Kit kit) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO kits (name, icon, contents, enabled, hit_delay, knockback) VALUES (?, ?, ?, ?, ?, ?)")) {
                statement.setString(1, kit.name());
                statement.setString(2, ItemCodec.encode(kit.icon()));
                statement.setString(3, ItemCodec.encodeSlots(kit.contents()));
                statement.setInt(4, kit.enabled() ? 1 : 0);
                statement.setInt(5, kit.hitDelay());
                statement.setDouble(6, kit.knockback());
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public CompletableFuture<Void> delete(String name) {
        return async(() -> {
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("DELETE FROM kits WHERE name = ?")) {
                statement.setString(1, name);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private Kit read(ResultSet result) throws Exception {
        String name = result.getString("name");
        ItemStack icon = ItemCodec.decodeOne(result.getString("icon"));
        List<ItemStack> contents = ItemCodec.decodeSlots(result.getString("contents"));
        boolean enabled = result.getInt("enabled") == 1;
        int hitDelay = result.getInt("hit_delay");
        double knockback = result.getDouble("knockback");
        return new Kit(name, icon, contents, enabled, hitDelay, knockback);
    }
}
