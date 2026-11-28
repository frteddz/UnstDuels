package net.unstpvp.duels.effects;

import net.unstpvp.duels.player.SettingsService;
import org.bukkit.EntityEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class Effects {
    private final JavaPlugin plugin;
    private final SettingsService settings;

    public Effects(JavaPlugin plugin, SettingsService settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void sound(Player player, Sound sound, float volume, float pitch) {
        if (settings.current(player.getUniqueId()).sounds()) {
            player.playSound(player.getLocation(), sound, volume, pitch);
        }
    }

    public void particle(Player player, Particle particle, Location location, int count, double offset) {
        if (settings.current(player.getUniqueId()).particles()) {
            player.spawnParticle(particle, location, count, offset, offset, offset);
        }
    }

    public void request(Player player) {
        sound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.4F);
        particle(player, Particle.HEART, player.getLocation().add(0, 1.5, 0), 6, 0.3);
    }

    public void accept(Player player) {
        sound(player, Sound.ENTITY_PLAYER_LEVELUP, 0.8F, 1.2F);
        particle(player, Particle.END_ROD, player.getLocation().add(0, 1.2, 0), 20, 0.5);
    }

    public void save(Player player) {
        sound(player, Sound.BLOCK_ANVIL_USE, 0.6F, 1.1F);
        particle(player, Particle.HAPPY_VILLAGER, player.getLocation().add(0, 1, 0), 8, 0.3);
    }

    public void queue(Player player) {
        sound(player, Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6F, 1.6F);
        particle(player, Particle.CLOUD, player.getLocation().add(0, 1, 0), 10, 0.4);
    }

    public void kitPop(Player player, ItemStack icon) {
        ItemStack hand = player.getInventory().getItemInMainHand();
        player.getInventory().setItemInMainHand(icon);
        player.playEffect(EntityEffect.PROTECTED_FROM_DEATH);
        plugin.getServer().getScheduler().runTaskLater(plugin,
                () -> player.getInventory().setItemInMainHand(hand), 2L);
        accept(player);
    }
}
