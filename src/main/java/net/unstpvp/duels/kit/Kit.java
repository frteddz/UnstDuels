package net.unstpvp.duels.kit;

import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class Kit {
    private final String name;
    private ItemStack icon;
    private List<ItemStack> contents;
    private boolean enabled;
    private int hitDelay;
    private double knockback;

    public Kit(String name, ItemStack icon, List<ItemStack> contents, boolean enabled, int hitDelay, double knockback) {
        this.name = name;
        this.icon = icon;
        this.contents = contents;
        this.enabled = enabled;
        this.hitDelay = hitDelay;
        this.knockback = knockback;
    }

    public String name() {
        return name;
    }

    public ItemStack icon() {
        return icon;
    }

    public void icon(ItemStack icon) {
        this.icon = icon;
    }

    public List<ItemStack> contents() {
        return contents;
    }

    public void contents(List<ItemStack> contents) {
        this.contents = contents;
    }

    public boolean enabled() {
        return enabled;
    }

    public void enabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int hitDelay() {
        return hitDelay;
    }

    public void hitDelay(int hitDelay) {
        this.hitDelay = hitDelay;
    }

    public double knockback() {
        return knockback;
    }

    public void knockback(double knockback) {
        this.knockback = knockback;
    }
}
