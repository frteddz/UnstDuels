package net.unstpvp.duels.util;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

public final class LocationCodec {
    private LocationCodec() {
    }

    public static String encode(Location location) {
        if (location == null) {
            return "";
        }
        return location.getX() + "," + location.getY() + "," + location.getZ() + ","
                + location.getYaw() + "," + location.getPitch();
    }

    public static Location decode(String value, String worldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            String[] parts = value.split(",");
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                return null;
            }
            double x = Double.parseDouble(parts[0]);
            double y = Double.parseDouble(parts[1]);
            double z = Double.parseDouble(parts[2]);
            float yaw = parts.length > 3 ? Float.parseFloat(parts[3]) : 0F;
            float pitch = parts.length > 4 ? Float.parseFloat(parts[4]) : 0F;
            return new Location(world, x, y, z, yaw, pitch);
        } catch (Exception exception) {
            return null;
        }
    }
}
