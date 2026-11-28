package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.GuiItems;
import net.unstpvp.duels.kit.PickerCatalogService;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class ItemPickerGui {
    private final UnstDuelsPlugin plugin;
    private final Player player;
    private final Consumer<ItemStack> onPick;
    private PickerCatalogService.Category category = PickerCatalogService.Category.MELEE;
    private List<ItemStack> items = new ArrayList<>();
    private Inventory inventory;

    public ItemPickerGui(UnstDuelsPlugin plugin, Player player, Consumer<ItemStack> onPick) {
        this.plugin = plugin;
        this.player = player;
        this.onPick = onPick;
    }

    public void open() {
        GuiHolder holder = new GuiHolder(this::click);
        inventory = Bukkit.createInventory(holder, 54, plugin.messages().get("gui.picker-title"));
        holder.inventory(inventory);
        player.openInventory(inventory);
        load();
    }

    private void load() {
        plugin.pickerCatalog().get(category).thenAccept(loaded ->
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    items = loaded;
                    render();
                }));
    }

    private void render() {
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, GuiItems.pane(Material.BLACK_STAINED_GLASS_PANE));
        }
        PickerCatalogService.Category[] categories = PickerCatalogService.Category.values();
        for (int i = 0; i < categories.length; i++) {
            PickerCatalogService.Category entry = categories[i];
            inventory.setItem(i, GuiItems.button(entry.icon(), plugin.messages().get("gui.category-" + entry.name().toLowerCase()), List.of()));
        }
        inventory.setItem(8, GuiItems.button(Material.CHEST, plugin.messages().get("gui.picker-add-held"),
                List.of(GuiItems.line("Stores your held item in this category"))));
        for (int i = 0; i < 27 && i < items.size(); i++) {
            ItemStack item = items.get(i);
            if (item != null && !item.getType().isAir()) {
                inventory.setItem(9 + i, item);
            }
        }
        inventory.setItem(53, GuiItems.button(Material.BARRIER, plugin.messages().get("dialog.cancel"), List.of()));
    }

    private void click(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }
        PickerCatalogService.Category[] categories = PickerCatalogService.Category.values();
        if (slot < categories.length) {
            category = categories[slot];
            Sfx.open(player);
            load();
            return;
        }
        if (slot == 8) {
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType().isAir()) {
                Sfx.error(player);
                return;
            }
            plugin.pickerCatalog().add(category, held.clone()).thenAccept(added ->
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (added) {
                            player.sendMessage(plugin.messages().get("gui.picker-added",
                                    Placeholder.unparsed("item", held.getType().name()),
                                    Placeholder.unparsed("category", category.label())));
                            Sfx.pick(player);
                            load();
                        } else {
                            Sfx.error(player);
                        }
                    }));
            return;
        }
        if (slot == 53) {
            player.closeInventory();
            return;
        }
        if (slot >= 9 && slot < 36) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && !item.getType().isAir()) {
                Sfx.pick(player);
                onPick.accept(item.clone());
            }
        }
    }
}
