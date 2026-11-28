package net.unstpvp.duels;

import net.unstpvp.duels.arena.ArenaCopier;
import net.unstpvp.duels.arena.ArenaService;
import net.unstpvp.duels.arena.SimpleArenaCopier;
import net.unstpvp.duels.command.AkdCommand;
import net.unstpvp.duels.command.BasicCommandAdapter;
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
import net.unstpvp.duels.kit.PickerCatalogService;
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
import org.bukkit.command.TabExecutor;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class UnstDuelsPlugin extends JavaPlugin {
    private Messages messages;
    private Database database;
    private KitRepository kits;
    private PickerCatalogService pickerCatalog;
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
        pickerCatalog = new PickerCatalogService(this, database);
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

        register("duel", "Challenge a player or manage duels", List.of("unstduel"), "unstduels.duel", duelCommand);
        register("akd", "Open the admin kit editor", List.of("duelkit"), "unstduels.admin.kit.edit", new AkdCommand(this));
        register("duelsettings", "Edit your duel preferences", List.of(), "unstduels.duelsettings", new DuelSettingsCommand(this));
        register("profile", "View player stats", List.of(), "unstduels.profile", profile);
        register("queue", "Open the kit queue menu", List.of(), "unstduels.queue", new QueueCommand(this));
        register("spectate", "Spectate a live match", List.of(), "unstduels.spectate", new SpectateCommand(this));
        register("kiteditor", "Rearrange your kit loadout", List.of(), "unstduels.kiteditor", new KitEditorCommand(this));

        Map<String, String> adminCommands = new LinkedHashMap<>();
        adminCommands.put("dueladmin", "unstduels.admin.dueladmin");
        adminCommands.put("duelreload", "unstduels.admin.reload");
        adminCommands.put("duelconfig", "unstduels.admin.config");
        adminCommands.put("dueldebug", "unstduels.admin.debug");
        adminCommands.put("duelsaveall", "unstduels.admin.saveall");
        adminCommands.put("arenacreate", "unstduels.admin.arena.create");
        adminCommands.put("arenadelete", "unstduels.admin.arena.delete");
        adminCommands.put("arenalist", "unstduels.admin.arena.list");
        adminCommands.put("arenainfo", "unstduels.admin.arena.info");
        adminCommands.put("arenasetspawn", "unstduels.admin.arena.setspawn");
        adminCommands.put("arenawand", "unstduels.admin.arena.wand");
        adminCommands.put("arenasave", "unstduels.admin.arena.save");
        adminCommands.put("arenatest", "unstduels.admin.arena.test");
        adminCommands.put("arenasetkits", "unstduels.admin.arena.setkits");
        adminCommands.put("duelsetlobby", "unstduels.admin.setlobby");
        adminCommands.put("duelqueueadmin", "unstduels.admin.queue");
        adminCommands.put("duelclearqueue", "unstduels.admin.queue.clear");
        adminCommands.put("duelcancel", "unstduels.admin.cancel");
        adminCommands.put("duelforce", "unstduels.admin.force");
        adminCommands.put("duelend", "unstduels.admin.end");
        adminCommands.put("duelban", "unstduels.admin.ban");
        adminCommands.put("duelunban", "unstduels.admin.unban");
        adminCommands.put("duelbanlist", "unstduels.admin.banlist");
        adminCommands.put("duelresetstats", "unstduels.admin.resetstats");
        adminCommands.put("dueltp", "unstduels.admin.tp");
        adminCommands.put("duelannounce", "unstduels.admin.announce");
        DuelAdminCommand admin = new DuelAdminCommand(this);
        adminCommands.forEach((name, permission) -> register(name, name, List.of(), permission, admin));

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

    private void register(String label, String description, List<String> aliases, String permission, TabExecutor executor) {
        registerCommand(label, description, aliases, new BasicCommandAdapter(executor, label, permission));
    }

    public Messages messages() {
        return messages;
    }

    public KitRepository kits() {
        return kits;
    }

    public PickerCatalogService pickerCatalog() {
        return pickerCatalog;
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
