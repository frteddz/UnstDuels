package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.GuiItems;
import net.unstpvp.duels.stats.PlayerStats;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;

public final class ProfileGui {
    private final UnstDuelsPlugin plugin;
    private final Player player;
    private final String targetName;
    private final PlayerStats stats;

    public ProfileGui(UnstDuelsPlugin plugin, Player player, String targetName, PlayerStats stats) {
        this.plugin = plugin;
        this.player = player;
        this.targetName = targetName;
        this.stats = stats;
    }

    public void open() {
        Inventory inventory = Bukkit.createInventory(new GuiHolder(event -> {
            event.setCancelled(true);
            if (event.getRawSlot() >= 0 && event.getRawSlot() < 27) {
                Sfx.open(player);
            }
        }), 27, plugin.messages().get("gui.profile-title", Placeholder.unparsed("player", targetName)));

        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, GuiItems.pane(Material.BLACK_STAINED_GLASS_PANE));
        }
        Player target = Bukkit.getPlayerExact(targetName);
        inventory.setItem(13, target != null
                ? GuiItems.head(target)
                : GuiItems.button(Material.PLAYER_HEAD, plugin.messages().get("gui.profile-title",
                        Placeholder.unparsed("player", targetName)), List.of()));

        inventory.setItem(10, GuiItems.button(Material.GOLD_INGOT, plugin.messages().get("gui.profile-wins"),
                List.of(GuiItems.line(String.valueOf(stats.wins())))));
        inventory.setItem(16, GuiItems.button(Material.REDSTONE, plugin.messages().get("gui.profile-losses"),
                List.of(GuiItems.line(String.valueOf(stats.losses())))));
        inventory.setItem(12, GuiItems.button(Material.DIAMOND_SWORD, plugin.messages().get("gui.profile-kd"),
                List.of(GuiItems.line(String.format("%.2f", stats.kd())))));
        inventory.setItem(14, GuiItems.button(Material.CLOCK, plugin.messages().get("gui.profile-playtime"),
                List.of(GuiItems.line(stats.playTime() / 60 + "m"))));

        player.openInventory(inventory);
        Sfx.open(player);
    }
}
