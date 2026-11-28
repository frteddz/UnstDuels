package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.GuiItems;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.List;
import java.util.function.Consumer;

public final class KitManagerGui {
    private final UnstDuelsPlugin plugin;
    private final Player player;
    private final Kit kit;
    private final Consumer<String> action;

    public KitManagerGui(UnstDuelsPlugin plugin, Player player, Kit kit, Consumer<String> action) {
        this.plugin = plugin;
        this.player = player;
        this.kit = kit;
        this.action = action;
    }

    public void open() {
        Inventory inventory = Bukkit.createInventory(new GuiHolder(event -> {
            event.setCancelled(true);
            int slot = event.getRawSlot();
            if (slot < 0 || slot >= 27) {
                return;
            }
            String chosen = switch (slot) {
                case 11 -> "icon";
                case 12 -> "rename";
                case 13 -> "items";
                case 14 -> "delete";
                case 15 -> "settings";
                case 16 -> "toggle";
                case 22 -> "close";
                default -> null;
            };
            if (chosen != null) {
                Sfx.open(player);
                action.accept(chosen);
            }
        }), 27, plugin.messages().get("gui.manager-title", Placeholder.unparsed("kit", kit.name())));

        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, GuiItems.pane(Material.BLACK_STAINED_GLASS_PANE));
        }
        inventory.setItem(13, kit.icon());
        inventory.setItem(11, GuiItems.button(Material.DIAMOND_SWORD, plugin.messages().get("gui.editor-icon"), List.of()));
        inventory.setItem(12, GuiItems.button(Material.NAME_TAG, plugin.messages().get("gui.editor-rename"), List.of()));
        inventory.setItem(14, GuiItems.button(Material.BARRIER, plugin.messages().get("gui.editor-delete"), List.of()));
        inventory.setItem(15, GuiItems.button(Material.ENCHANTED_BOOK, plugin.messages().get("gui.editor-settings"), List.of()));
        inventory.setItem(16, GuiItems.button(Material.CHEST, plugin.messages().get("gui.editor-items"), List.of()));
        inventory.setItem(22, GuiItems.button(Material.GRAY_DYE, plugin.messages().get("gui.editor-close"), List.of()));
        player.openInventory(inventory);
    }
}
