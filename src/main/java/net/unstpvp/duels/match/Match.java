package net.unstpvp.duels.match;

import net.unstpvp.duels.arena.Arena;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class Match {
    private final int id;
    private final Kit kit;
    private final Player first;
    private final Player second;
    private final Arena arena;
    private final Location offset;
    private final List<Player> spectators = new ArrayList<>();
    private final int rounds;
    private final boolean allowSpectators;
    private final boolean showHealth;
    private final boolean dropItems;
    private MatchState state = MatchState.QUEUED;
    private int scoreFirst;
    private int scoreSecond;
    private int round = 1;
    private long startedAt;

    public Match(int id, Kit kit, Player first, Player second, Arena arena, Location offset, int rounds,
                 boolean allowSpectators, boolean showHealth, boolean dropItems) {
        this.id = id;
        this.kit = kit;
        this.first = first;
        this.second = second;
        this.arena = arena;
        this.offset = offset;
        this.rounds = rounds;
        this.allowSpectators = allowSpectators;
        this.showHealth = showHealth;
        this.dropItems = dropItems;
    }

    public int id() {
        return id;
    }

    public Kit kit() {
        return kit;
    }

    public Player first() {
        return first;
    }

    public Player second() {
        return second;
    }

    public Arena arena() {
        return arena;
    }

    public MatchState state() {
        return state;
    }

    public void state(MatchState state) {
        this.state = state;
    }

    public int rounds() {
        return rounds;
    }

    public boolean allowSpectators() {
        return allowSpectators;
    }

    public boolean showHealth() {
        return showHealth;
    }

    public boolean dropItems() {
        return dropItems;
    }

    public int scoreFirst() {
        return scoreFirst;
    }

    public int scoreSecond() {
        return scoreSecond;
    }

    public int round() {
        return round;
    }

    public long startedAt() {
        return startedAt;
    }

    public void startedAt(long startedAt) {
        this.startedAt = startedAt;
    }

    public List<Player> spectators() {
        return spectators;
    }

    public boolean involves(Player player) {
        return first.equals(player) || second.equals(player);
    }

    public Location spawnFirst() {
        return arena.spawn1().clone().add(offset);
    }

    public Location spawnSecond() {
        return arena.spawn2().clone().add(offset);
    }

    public boolean contains(Location location) {
        if (location == null || arena.spawn1() == null) {
            return true;
        }
        Location min = arena.min().clone().add(offset);
        Location max = arena.max().clone().add(offset);
        return location.getX() >= min.getX() && location.getX() <= max.getX()
                && location.getY() >= min.getY() && location.getY() <= max.getY()
                && location.getZ() >= min.getZ() && location.getZ() <= max.getZ();
    }

    public Player winner(Player dead) {
        return dead.equals(first) ? second : first;
    }

    public void recordRound(Player dead) {
        if (dead.equals(first)) {
            scoreSecond++;
        } else {
            scoreFirst++;
        }
        round++;
    }

    public boolean finished() {
        return scoreFirst >= rounds || scoreSecond >= rounds;
    }
}
