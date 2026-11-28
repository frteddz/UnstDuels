package net.unstpvp.duels.storage;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public final class Database {
    private final JavaPlugin plugin;
    private final File file;

    public Database(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.db");
    }

    public void init() throws SQLException {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        try (Connection connection = open(); Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS kits (name TEXT PRIMARY KEY, icon TEXT NOT NULL, contents TEXT NOT NULL, enabled INTEGER NOT NULL, hit_delay INTEGER NOT NULL, knockback REAL NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS settings (uuid TEXT PRIMARY KEY, spectators INTEGER NOT NULL, requests INTEGER NOT NULL, sounds INTEGER NOT NULL, particles INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS stats (uuid TEXT PRIMARY KEY, wins INTEGER NOT NULL, losses INTEGER NOT NULL, kills INTEGER NOT NULL, deaths INTEGER NOT NULL, play_time INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS bans (uuid TEXT PRIMARY KEY, reason TEXT NOT NULL, expires INTEGER NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS arenas (name TEXT PRIMARY KEY, world TEXT NOT NULL, min_x INTEGER NOT NULL, min_y INTEGER NOT NULL, min_z INTEGER NOT NULL, max_x INTEGER NOT NULL, max_y INTEGER NOT NULL, max_z INTEGER NOT NULL, spawn1 TEXT NOT NULL, spawn2 TEXT NOT NULL, kits TEXT NOT NULL)");
            statement.execute("CREATE TABLE IF NOT EXISTS loadouts (uuid TEXT NOT NULL, kit TEXT NOT NULL, items TEXT NOT NULL, PRIMARY KEY (uuid, kit))");
            statement.execute("CREATE TABLE IF NOT EXISTS picker_items (category TEXT NOT NULL, slot INTEGER NOT NULL, item TEXT NOT NULL, PRIMARY KEY (category, slot))");
        }
    }

    public Connection open() throws SQLException {
        return DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
    }
}
