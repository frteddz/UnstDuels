package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.GuiItems;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class EnchantGui {
    private final UnstDuelsPlugin plugin;
    private final Player player;
    private final ItemStack[] draft;
    private final int kitSlot;
    private final Runnable onDone;
    private Enchantment selected;
    private Inventory inventory;

    public EnchantGui(UnstDuelsPlugin plugin, Player player, ItemStack[] draft, int kitSlot, Runnable onDone) {
        this.plugin = plugin;
        this.player = player;
        this.draft = draft;
        this.kitSlot = kitSlot;
        this.onDone = onDone;
    }

    public void open() {
        GuiHolder holder = new GuiHolder(this::click);
        inventory = Bukkit.createInventory(holder, 54, plugin.messages().get("gui.enchant-title"));
        holder.inventory(inventory);
        player.openInventory(inventory);
        render();
    }

    private void render() {
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, GuiItems.pane(Material.BLACK_STAINED_GLASS_PANE));
        }
        ItemStack piece = draft[kitSlot];
        if (piece == null || piece.getType().isAir()) {
            player.closeInventory();
            return;
        }
        inventory.setItem(4, piece.clone());
        inventory.setItem(45, GuiItems.button(Material.ARROW, plugin.messages().get("dialog.cancel"), List.of()));
        if (selected == null) {
            renderEnchants(piece);
        } else {
            renderLevels(piece);
        }
    }

    private void renderEnchants(ItemStack piece) {
        int slot = 9;
        for (Enchantment enchantment : options(piece)) {
            if (slot > 44) {
                break;
            }
            inventory.setItem(slot++, GuiItems.button(Material.ENCHANTED_BOOK,
                    plugin.messages().get("gui.enchant-pick"),
                    List.of(GuiItems.line(pretty(enchantment)))));
        }
    }

    private void renderLevels(ItemStack piece) {
        int current = piece.getEnchantmentLevel(selected);
        int start = Math.max(1, selected.getStartLevel());
        int slot = 10;
        for (int level = start; level <= selected.getMaxLevel() && slot <= 43; level++) {
            int pick = level;
            inventory.setItem(slot++, GuiItems.button(Material.EXPERIENCE_BOTTLE,
                    plugin.messages().get("gui.enchant-level"),
                    List.of(GuiItems.line(pretty(selected) + " " + pick + (pick == current ? " (current)" : "")))));
        }
        if (current > 0) {
            inventory.setItem(44, GuiItems.button(Material.MILK_BUCKET,
                    plugin.messages().get("dialog.cancel"), List.of(GuiItems.line("Remove enchant"))));
        }
    }

    private List<Enchantment> options(ItemStack piece) {
        List<Enchantment> result = new ArrayList<>();
        for (Enchantment candidate : Enchantment.values()) {
            if (!candidate.canEnchantItem(piece)) {
                continue;
            }
            if (piece.getEnchantmentLevel(candidate) > 0) {
                result.add(candidate);
                continue;
            }
            boolean conflict = false;
            for (Enchantment existing : piece.getEnchantments().keySet()) {
                if (candidate.conflictsWith(existing) || existing.conflictsWith(candidate)) {
                    conflict = true;
                    break;
                }
            }
            if (!conflict) {
                result.add(candidate);
            }
        }
        return result;
    }

    private void click(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }
        ItemStack piece = draft[kitSlot];
        if (piece == null || piece.getType().isAir()) {
            return;
        }
        if (slot == 45) {
            if (selected != null) {
                selected = null;
                render();
            } else {
                player.closeInventory();
                onDone.run();
            }
            return;
        }
        if (selected == null && slot >= 9 && slot <= 44) {
            List<Enchantment> available = options(piece);
            int index = slot - 9;
            if (index < available.size()) {
                selected = available.get(index);
                Sfx.open(player);
                render();
            }
            return;
        }
        if (selected != null) {
            if (slot == 44 && piece.getEnchantmentLevel(selected) > 0) {
                ItemMeta meta = piece.getItemMeta();
                meta.removeEnchant(selected);
                piece.setItemMeta(meta);
                Sfx.amount(player);
                player.closeInventory();
                onDone.run();
                return;
            }
            int start = Math.max(1, selected.getStartLevel());
            int level = start + slot - 10;
            if (level >= start && level <= selected.getMaxLevel()) {
                ItemMeta meta = piece.getItemMeta();
                if (!meta.addEnchant(selected, level, false)) {
                    player.sendMessage(plugin.messages().get("gui.enchant-conflict"));
                    Sfx.error(player);
                    return;
                }
                piece.setItemMeta(meta);
                player.sendMessage(plugin.messages().get("gui.enchant-applied",
                        Placeholder.unparsed("enchant", pretty(selected)),
                        Placeholder.unparsed("level", String.valueOf(level))));
                Sfx.enchant(player);
                player.closeInventory();
                onDone.run();
            }
        }
    }

    private static String pretty(Enchantment enchantment) {
        String[] parts = enchantment.getKey().getKey().split("_");
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1).toLowerCase());
        }
        return builder.toString();
    }
}
