package net.unstpvp.duels.arena;

import org.bukkit.Location;

public interface ArenaCopier {
    Location createInstance(Arena arena, int matchId);

    void destroyInstance(Arena arena, Location offset);
}
