package net.unstpvp.duels.gui.chest;

import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.function.Consumer;

public final class GuiHolder implements InventoryHolder {
    private final Consumer<InventoryClickEvent> handler;
    private Inventory inventory;
    private Runnable closeHandler;

    public GuiHolder(Consumer<InventoryClickEvent> handler) {
        this.handler = handler;
    }

    public void onClose(Runnable closeHandler) {
        this.closeHandler = closeHandler;
    }

    public void close() {
        if (closeHandler != null) {
            closeHandler.run();
        }
    }

    public void inventory(Inventory inventory) {
        this.inventory = inventory;
    }

    public void handle(InventoryClickEvent event) {
        handler.accept(event);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
