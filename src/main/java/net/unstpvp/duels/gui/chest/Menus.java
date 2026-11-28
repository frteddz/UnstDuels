package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.Component;
import net.unstpvp.duels.config.Messages;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class Menus {
    private Menus() {
    }

    private static Inventory create(GuiHolder holder, Component title, int size) {
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.inventory(inventory);
        return inventory;
    }

    private static ItemStack named(Material material, Component name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        item.setItemMeta(meta);
        return item;
    }

    public static Inventory kitContents(Messages messages, Kit kit, Consumer<Kit> onSave) {
        Component title = messages.get("dialog.kit-title");
        GuiHolder holder = new GuiHolder(event -> {
            Player player = (Player) event.getWhoClicked();
            int slot = event.getRawSlot();
            if (slot == 53) {
                List<ItemStack> contents = new ArrayList<>();
                for (int i = 0; i < 45; i++) {
                    ItemStack item = event.getInventory().getItem(i);
                    if (item != null && !item.getType().isAir()) {
                        contents.add(item);
                    }
                }
                Kit updated = new Kit(kit.name(), kit.icon(), contents, kit.enabled(), kit.hitDelay(), kit.knockback());
                player.closeInventory();
                onSave.accept(updated);
                return;
            }
            if (slot == 45) {
                player.closeInventory();
                return;
            }
            if (slot >= 45) {
                event.setCancelled(true);
            }
        });
        Inventory inventory = create(holder, title, 54);
        List<ItemStack> contents = kit.contents();
        for (int i = 0; i < Math.min(contents.size(), 45); i++) {
            inventory.setItem(i, contents.get(i));
        }
        inventory.setItem(45, named(Material.BARRIER, messages.get("dialog.cancel")));
        inventory.setItem(53, named(Material.EMERALD_BLOCK, messages.get("dialog.save")));
        return inventory;
    }

    public static Inventory kitSelector(Messages messages, List<Kit> kits, Consumer<Kit> onSelect) {
        GuiHolder holder = new GuiHolder(event -> {
            int slot = event.getRawSlot();
            if (slot >= 54) {
                return;
            }
            ItemStack item = event.getCurrentItem();
            if (item == null || item.getType().isAir()) {
                return;
            }
            event.setCancelled(true);
            Kit kit = kits.get(slot);
            if (kit != null) {
                ((Player) event.getWhoClicked()).closeInventory();
                onSelect.accept(kit);
            }
        });
        Inventory inventory = create(holder, messages.get("dialog.kits"), 54);
        for (int i = 0; i < Math.min(kits.size(), 54); i++) {
            inventory.setItem(i, kits.get(i).icon());
        }
        return inventory;
    }

    public static Inventory loadoutEditor(Messages messages, Kit kit, Consumer<List<ItemStack>> onSave) {
        GuiHolder holder = new GuiHolder(event -> {
            Player player = (Player) event.getWhoClicked();
            int slot = event.getRawSlot();
            if (slot >= 36) {
                event.setCancelled(true);
                messages.send(player, "kiteditor.locked");
                return;
            }
            if (!event.getCursor().getType().isAir() && (event.getCurrentItem() == null || event.getCurrentItem().getType().isAir())) {
                event.setCancelled(true);
                messages.send(player, "kiteditor.locked");
            }
        });
        Inventory inventory = create(holder, messages.get("kiteditor.open"), 45);
        List<ItemStack> contents = kit.contents();
        for (int i = 0; i < Math.min(contents.size(), 36); i++) {
            inventory.setItem(i, contents.get(i));
        }
        for (int i = 36; i < 45; i++) {
            inventory.setItem(i, named(Material.GRAY_STAINED_GLASS_PANE, messages.get("kiteditor.locked")));
        }
        holder.onClose(() -> {
            List<ItemStack> saved = new ArrayList<>();
            for (int i = 0; i < 36; i++) {
                ItemStack item = inventory.getItem(i);
                if (item != null && !item.getType().isAir()) {
                    saved.add(item);
                }
            }
            onSave.accept(saved);
        });
        return inventory;
    }
}
