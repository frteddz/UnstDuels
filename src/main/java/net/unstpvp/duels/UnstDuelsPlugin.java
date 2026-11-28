package net.unstpvp.duels;

import net.unstpvp.duels.arena.ArenaCopier;
import net.unstpvp.duels.arena.ArenaService;
import net.unstpvp.duels.arena.SimpleArenaCopier;
import net.unstpvp.duels.command.AkdCommand;
import net.unstpvp.duels.command.DuelAdminCommand;
import net.unstpvp.duels.command.DuelCommand;
import net.unstpvp.duels.command.DuelSettingsCommand;
import net.unstpvp.duels.command.KitEditorCommand;
import net.unstpvp.duels.command.ProfileCommand;
import net.unstpvp.duels.command.QueueCommand;
import net.unstpvp.duels.command.SpectateCommand;
import net.unstpvp.duels.config.Messages;
import net.unstpvp.duels.effects.Effects;
import net.unstpvp.duels.kit.KitRepository;
import net.unstpvp.duels.kit.SQLiteKitRepository;
import net.unstpvp.duels.listener.PluginListener;
import net.unstpvp.duels.match.Match;
import net.unstpvp.duels.match.MatchManager;
import net.unstpvp.duels.moderation.BanService;
import net.unstpvp.duels.player.LoadoutService;
import net.unstpvp.duels.player.SettingsService;
import net.unstpvp.duels.queue.QueueManager;
import net.unstpvp.duels.stats.StatsService;
import net.unstpvp.duels.storage.Database;
import org.bukkit.Location;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;

public final class UnstDuelsPlugin extends JavaPlugin {
    private Messages messages;
    private Database database;
    private KitRepository kits;
    private SettingsService settings;
    private StatsService stats;
    private BanService bans;
    private LoadoutService loadouts;
    private ArenaService arenas;
    private ArenaCopier copier;
    private Effects effects;
    private MatchManager matches;
    private QueueManager queue;
    private DuelCommand duelCommand;
    private ProfileCommand profile;
    private Location lobby;

    @Override
    public void onEnable() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        messages = new Messages(this);
        database = new Database(this);
        getServer().getScheduler().runTaskAsynchronously(this, () -> {
            try {
                database.init();
            } catch (Exception exception) {
                getLogger().severe("Could not open the SQLite database: " + exception.getMessage());
            }
        });
        kits = new SQLiteKitRepository(this, database);
        settings = new SettingsService(this, database);
        stats = new StatsService(this, database);
        bans = new BanService(this, database);
        loadouts = new LoadoutService(this, database);
        arenas = new ArenaService(this, database);
        copier = new SimpleArenaCopier();
        effects = new Effects(this, settings);
        matches = new MatchManager(this);
        queue = new QueueManager(this);
        duelCommand = new DuelCommand(this);
        profile = new ProfileCommand(this);

        register("duel", duelCommand);
        register("akd", new AkdCommand(this));
        register("duelsettings", new DuelSettingsCommand(this));
        register("profile", profile);
        register("queue", new QueueCommand(this));
        register("spectate", new SpectateCommand(this));
        register("kiteditor", new KitEditorCommand(this));
        DuelAdminCommand admin = new DuelAdminCommand(this);
        List.of("dueladmin", "duelreload", "duelconfig", "dueldebug", "duelsaveall", "arenacreate", "arenadelete",
                "arenalist", "arenainfo", "arenasetspawn", "arenawand", "arenasave", "arenatest", "arenasetkits",
                "duelsetlobby", "duelqueueadmin", "duelclearqueue", "duelcancel", "duelforce", "duelend", "duelban",
                "duelunban", "duelbanlist", "duelresetstats", "dueltp", "duelannounce")
                .forEach(name -> register(name, admin));

        getServer().getPluginManager().registerEvents(new PluginListener(this), this);
        getServer().getScheduler().runTaskTimer(this, () -> queue.tick(), 1L, 1L);
    }

    @Override
    public void onDisable() {
        queue.clearAll();
        for (Match match : List.copyOf(matches.matches())) {
            matches.end(match);
        }
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
    }

    public Messages messages() {
        return messages;
    }

    public KitRepository kits() {
        return kits;
    }

    public SettingsService settings() {
        return settings;
    }

    public StatsService stats() {
        return stats;
    }

    public BanService bans() {
        return bans;
    }

    public LoadoutService loadouts() {
        return loadouts;
    }

    public ArenaService arenas() {
        return arenas;
    }

    public ArenaCopier copier() {
        return copier;
    }

    public Effects effects() {
        return effects;
    }

    public MatchManager matches() {
        return matches;
    }

    public QueueManager queue() {
        return queue;
    }

    public DuelCommand duelCommand() {
        return duelCommand;
    }

    public ProfileCommand profile() {
        return profile;
    }

    public Location lobby() {
        return lobby;
    }

    public void lobby(Location lobby) {
        this.lobby = lobby;
    }
}
