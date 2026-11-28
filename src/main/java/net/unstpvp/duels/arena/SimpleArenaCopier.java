package net.unstpvp.duels.arena;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

public final class SimpleArenaCopier implements ArenaCopier {
    @Override
    public Location createInstance(Arena arena, int matchId) {
        World world = arena.min().getWorld();
        int offsetY = 300 + matchId * 40;
        int minX = arena.min().getBlockX();
        int minY = arena.min().getBlockY();
        int minZ = arena.min().getBlockZ();
        int maxX = arena.max().getBlockX();
        int maxY = arena.max().getBlockY();
        int maxZ = arena.max().getBlockZ();
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block source = world.getBlockAt(x, y, z);
                    world.getBlockAt(x, y + offsetY, z).setBlockData(source.getBlockData());
                }
            }
        }
        return new Location(world, 0, offsetY, 0);
    }

    @Override
    public void destroyInstance(Arena arena, Location offset) {
        World world = arena.min().getWorld();
        int offsetY = offset.getBlockY();
        for (int x = arena.min().getBlockX(); x <= arena.max().getBlockX(); x++) {
            for (int y = arena.min().getBlockY(); y <= arena.max().getBlockY(); y++) {
                for (int z = arena.min().getBlockZ(); z <= arena.max().getBlockZ(); z++) {
                    world.getBlockAt(x, y + offsetY, z).setType(org.bukkit.Material.AIR);
                }
            }
        }
    }
}
