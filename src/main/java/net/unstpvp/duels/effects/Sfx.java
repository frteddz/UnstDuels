package net.unstpvp.duels.effects;

import org.bukkit.Sound;
import org.bukkit.entity.Player;

public final class Sfx {
    private Sfx() {
    }

    public static void open(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.4F, 1.2F);
    }

    public static void pick(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.5F, 1.2F);
    }

    public static void save(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.4F, 1F);
    }

    public static void error(Player player) {
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.5F, 1F);
    }

    public static void enchant(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.6F, 1F);
    }

    public static void amount(Player player) {
        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5F, 1.1F);
    }
}
