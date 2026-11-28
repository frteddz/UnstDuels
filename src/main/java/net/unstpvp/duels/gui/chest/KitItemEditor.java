package net.unstpvp.duels.gui.chest;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.unstpvp.duels.UnstDuelsPlugin;
import net.unstpvp.duels.effects.Sfx;
import net.unstpvp.duels.gui.GuiItems;
import net.unstpvp.duels.gui.dialog.Dialogs;
import net.unstpvp.duels.kit.Kit;
import org.bukkit.Bukkit;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public final class KitItemEditor {
    private static final int[] GEAR_KIT_SLOTS = {36, 37, 38, 39, 40};
    private static final String[] GEAR_KEYS = {"gui.gear-helmet", "gui.gear-chestplate", "gui.gear-leggings", "gui.gear-boots", "gui.gear-offhand"};
    private static final Material[] GEAR_ICONS = {
            Material.DIAMOND_HELMET, Material.DIAMOND_CHESTPLATE, Material.DIAMOND_LEGGINGS,
            Material.DIAMOND_BOOTS, Material.SHIELD
    };

    private final UnstDuelsPlugin plugin;
    private final Player player;
    private final Kit kit;
    private final Consumer<String> action;
    private final ItemStack[] draft;
    private ItemStack held;
    private int heldSlot = -1;
    private boolean navigating;
    private boolean skipClose;
    private Inventory inventory;

    public KitItemEditor(UnstDuelsPlugin plugin, Player player, Kit kit, Consumer<String> action) {
        this.plugin = plugin;
        this.player = player;
        this.kit = kit;
        this.action = action;
        List<ItemStack> contents = kit.contents();
        this.draft = new ItemStack[41];
        for (int i = 0; i < 41; i++) {
            draft[i] = i < contents.size() && contents.get(i) != null ? contents.get(i).clone() : new ItemStack(Material.AIR);
        }
    }

    public void open() {
        navigating = false;
        skipClose = false;
        GuiHolder holder = new GuiHolder(this::click);
        holder.onClose(this::closed);
        inventory = Bukkit.createInventory(holder, 54, plugin.messages().get("gui.editor-title",
                Placeholder.unparsed("kit", kit.name())));
        holder.inventory(inventory);
        player.openInventory(inventory);
        render();
        Sfx.open(player);
    }

    private void render() {
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, GuiItems.pane(Material.BLACK_STAINED_GLASS_PANE));
        }
        for (int i = 0; i < GEAR_KIT_SLOTS.length; i++) {
            int kitSlot = GEAR_KIT_SLOTS[i];
            ItemStack piece = draft[kitSlot];
            if (piece.getType().isAir()) {
                inventory.setItem(i, GuiItems.button(GEAR_ICONS[i], plugin.messages().get(GEAR_KEYS[i]),
                        List.of(GuiItems.line("Empty"))));
            } else {
                inventory.setItem(i, decorate(piece));
            }
        }
        for (int i = 0; i < 36; i++) {
            ItemStack piece = draft[i];
            inventory.setItem(9 + i, piece.getType().isAir() ? null : decorate(piece));
        }
        inventory.setItem(45, GuiItems.button(Material.ARROW, plugin.messages().get("gui.editor-return"),
                List.of(GuiItems.line("Place the held item back"))));
        inventory.setItem(46, GuiItems.button(Material.LAVA_BUCKET, plugin.messages().get("gui.editor-clear"), List.of()));
        inventory.setItem(47, GuiItems.button(Material.EMERALD_BLOCK, plugin.messages().get("dialog.save"), List.of()));
        inventory.setItem(48, GuiItems.button(Material.DIAMOND_SWORD, plugin.messages().get("gui.editor-icon"), List.of()));
        inventory.setItem(49, GuiItems.button(Material.NAME_TAG, plugin.messages().get("gui.editor-rename"), List.of()));
        inventory.setItem(50, GuiItems.button(Material.BARRIER, plugin.messages().get("gui.editor-delete"), List.of()));
        inventory.setItem(51, GuiItems.button(Material.ENCHANTED_BOOK, plugin.messages().get("gui.editor-settings"), List.of()));
        inventory.setItem(52, GuiItems.button(Material.BOOK, plugin.messages().get("gui.editor-controls"),
                List.of(GuiItems.line("Left empty opens picker"), GuiItems.line("Left item picks up or swaps"),
                        GuiItems.line("Drop deletes the item"), GuiItems.line("Shift left sets amount"),
                        GuiItems.line("Shift right enchants"))));
        inventory.setItem(53, GuiItems.button(Material.GRAY_DYE, plugin.messages().get("gui.editor-close"), List.of()));
    }

    private ItemStack decorate(ItemStack piece) {
        ItemStack copy = piece.clone();
        var meta = copy.getItemMeta();
        meta.lore(List.of(
                GuiItems.line("Left click to move"),
                GuiItems.line("Drop to delete"),
                GuiItems.line("Shift left to change amount"),
                GuiItems.line("Shift right to enchant")
        ));
        copy.setItemMeta(meta);
        return copy;
    }

    private void click(InventoryClickEvent event) {
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) {
            return;
        }
        if (slot >= 45) {
            button(slot, event.getClick());
            return;
        }
        int kitSlot = kitSlot(slot);
        if (kitSlot < 0) {
            return;
        }
        ClickType click = event.getClick();
        ItemStack piece = draft[kitSlot];
        if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT) {
            if (piece.getType().isAir()) {
                Sfx.error(player);
                return;
            }
            if (click == ClickType.SHIFT_LEFT) {
                openAmount(kitSlot, piece);
            } else {
                navigating = true;
                new EnchantGui(plugin, player, draft, kitSlot, this::open).open();
            }
            return;
        }
        if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
            if (held != null) {
                held = null;
                heldSlot = -1;
            } else if (!piece.getType().isAir()) {
                draft[kitSlot] = new ItemStack(Material.AIR);
            }
            Sfx.error(player);
            render();
            return;
        }
        if (click != ClickType.LEFT) {
            return;
        }
        if (held != null) {
            ItemStack swapped = piece.clone();
            draft[kitSlot] = held;
            held = swapped.getType().isAir() ? null : swapped;
            heldSlot = held == null ? -1 : kitSlot;
            Sfx.pick(player);
            render();
            return;
        }
        if (!piece.getType().isAir()) {
            held = piece.clone();
            heldSlot = kitSlot;
            draft[kitSlot] = new ItemStack(Material.AIR);
            player.sendMessage(plugin.messages().get("gui.editor-held",
                    Placeholder.unparsed("item", held.getType().name())));
            Sfx.pick(player);
            render();
            return;
        }
        navigating = true;
        new ItemPickerGui(plugin, player, picked -> {
            draft[kitSlot] = picked;
            navigating = false;
            open();
        }).open();
    }

    private void button(int slot, ClickType click) {
        switch (slot) {
            case 45 -> {
                if (held == null) {
                    player.sendMessage(plugin.messages().get("gui.editor-no-held"));
                    Sfx.error(player);
                    return;
                }
                draft[heldSlot] = held;
                held = null;
                heldSlot = -1;
                Sfx.save(player);
                render();
            }
            case 46 -> {
                Arrays.fill(draft, new ItemStack(Material.AIR));
                Sfx.error(player);
                render();
            }
            case 47 -> save();
            case 48 -> action("icon");
            case 49 -> action("rename");
            case 50 -> action("delete");
            case 51 -> action("settings");
            case 53 -> save();
            default -> {
            }
        }
    }

    private void action(String name) {
        navigating = true;
        action.accept(name);
    }

    private void openAmount(int kitSlot, ItemStack piece) {
        int max = piece.getType().getMaxStackSize();
        if (max <= 1) {
            Sfx.error(player);
            return;
        }
        navigating = true;
        player.showDialog(Dialogs.amount(plugin.messages(), max, amount -> {
            ItemStack updated = piece.clone();
            updated.setAmount(amount);
            draft[kitSlot] = updated;
            navigating = false;
            open();
        }));
    }

    private void save() {
        if (held != null && heldSlot >= 0) {
            draft[heldSlot] = held;
        }
        kit.contents(new ArrayList<>(Arrays.asList(draft)));
        plugin.kits().save(kit);
        player.sendMessage(plugin.messages().get("gui.editor-saved", Placeholder.unparsed("kit", kit.name())));
        Sfx.save(player);
        skipClose = true;
        player.closeInventory();
    }

    private void closed() {
        if (navigating || skipClose) {
            return;
        }
        save();
    }

    private static int kitSlot(int slot) {
        if (slot >= 0 && slot <= 4) {
            return GEAR_KIT_SLOTS[slot];
        }
        if (slot >= 9 && slot <= 44) {
            return slot - 9;
        }
        return -1;
    }
}
