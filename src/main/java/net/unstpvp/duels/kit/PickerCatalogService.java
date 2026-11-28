package net.unstpvp.duels.kit;

import net.unstpvp.duels.storage.Database;
import net.unstpvp.duels.util.CheckedSupplier;
import net.unstpvp.duels.util.ItemCodec;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class PickerCatalogService {
    public enum Category {
        MELEE(Material.DIAMOND_SWORD, "Melee"),
        ARMOR(Material.DIAMOND_CHESTPLATE, "Armor"),
        RANGED(Material.BOW, "Ranged"),
        BLOCKS(Material.OBSIDIAN, "Blocks"),
        FOOD(Material.GOLDEN_APPLE, "Food"),
        POTIONS(Material.SPLASH_POTION, "Potions"),
        UTILITY(Material.ENDER_PEARL, "Utility");

        private final Material icon;
        private final String label;

        Category(Material icon, String label) {
            this.icon = icon;
            this.label = label;
        }

        public Material icon() {
            return icon;
        }

        public String label() {
            return label;
        }
    }

    private final JavaPlugin plugin;
    private final Database database;

    public PickerCatalogService(JavaPlugin plugin, Database database) {
        this.plugin = plugin;
        this.database = database;
    }

    private <T> CompletableFuture<T> async(CheckedSupplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                future.complete(supplier.get());
            } catch (Exception exception) {
                future.completeExceptionally(exception);
            }
        });
        return future;
    }

    public CompletableFuture<List<ItemStack>> get(Category category) {
        return async(() -> load(category));
    }

    private List<ItemStack> load(Category category) throws Exception {
        List<ItemStack> items = new ArrayList<>(defaults(category));
        try (Connection connection = database.open();
             PreparedStatement statement = connection.prepareStatement("SELECT slot, item FROM picker_items WHERE category = ? ORDER BY slot")) {
            statement.setString(1, category.name());
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    int slot = result.getInt("slot");
                    List<ItemStack> custom = ItemCodec.decode(result.getString("item"));
                    if (!custom.isEmpty()) {
                        while (items.size() <= slot) {
                            items.add(new ItemStack(Material.AIR));
                        }
                        items.set(slot, custom.get(0));
                    }
                }
            }
        }
        return items;
    }

    public CompletableFuture<Boolean> add(Category category, ItemStack item) {
        return async(() -> {
            List<ItemStack> items = load(category);
            int slot = -1;
            for (int i = 0; i < 27; i++) {
                if (i >= items.size() || items.get(i).getType().isAir()) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) {
                return false;
            }
            try (Connection connection = database.open();
                 PreparedStatement statement = connection.prepareStatement("INSERT OR REPLACE INTO picker_items (category, slot, item) VALUES (?, ?, ?)")) {
                statement.setString(1, category.name());
                statement.setInt(2, slot);
                statement.setString(3, ItemCodec.encode(item));
                statement.executeUpdate();
            }
            return true;
        });
    }

    private static ItemStack one(Material material) {
        return new ItemStack(material);
    }

    private static ItemStack pile(Material material, int count) {
        return new ItemStack(material, Math.min(count, material.getMaxStackSize()));
    }

    private static ItemStack splash(PotionType type) {
        ItemStack item = new ItemStack(Material.SPLASH_POTION);
        var meta = item.getItemMeta();
        if (meta instanceof org.bukkit.inventory.meta.PotionMeta potionMeta) {
            potionMeta.setBasePotionType(type);
            item.setItemMeta(potionMeta);
        }
        return item;
    }

    private static List<ItemStack> defaults(Category category) {
        return switch (category) {
            case MELEE -> List.of(
                    one(Material.WOODEN_SWORD), one(Material.STONE_SWORD), one(Material.IRON_SWORD),
                    one(Material.DIAMOND_SWORD), one(Material.NETHERITE_SWORD), one(Material.MACE),
                    one(Material.WOODEN_AXE), one(Material.STONE_AXE), one(Material.IRON_AXE),
                    one(Material.DIAMOND_AXE), one(Material.NETHERITE_AXE));
            case ARMOR -> List.of(
                    one(Material.DIAMOND_HELMET), one(Material.DIAMOND_CHESTPLATE),
                    one(Material.DIAMOND_LEGGINGS), one(Material.DIAMOND_BOOTS),
                    one(Material.NETHERITE_HELMET), one(Material.NETHERITE_CHESTPLATE),
                    one(Material.NETHERITE_LEGGINGS), one(Material.NETHERITE_BOOTS),
                    one(Material.ELYTRA), one(Material.SHIELD), one(Material.TOTEM_OF_UNDYING));
            case RANGED -> List.of(
                    one(Material.BOW), one(Material.CROSSBOW), pile(Material.ARROW, 64),
                    pile(Material.SPECTRAL_ARROW, 64), pile(Material.FIREWORK_ROCKET, 16),
                    one(Material.FISHING_ROD), pile(Material.SNOWBALL, 16), pile(Material.EGG, 16));
            case BLOCKS -> List.of(
                    pile(Material.OAK_PLANKS, 64), pile(Material.OBSIDIAN, 64),
                    pile(Material.CRYING_OBSIDIAN, 64), pile(Material.COBWEB, 16),
                    pile(Material.GLASS, 64), pile(Material.LADDER, 64));
            case FOOD -> List.of(
                    pile(Material.GOLDEN_APPLE, 16), one(Material.ENCHANTED_GOLDEN_APPLE),
                    pile(Material.COOKED_BEEF, 16), pile(Material.GOLDEN_CARROT, 16),
                    pile(Material.BREAD, 16), one(Material.MILK_BUCKET));
            case POTIONS -> List.of(
                    splash(PotionType.STRONG_HEALING), splash(PotionType.STRONG_STRENGTH),
                    splash(PotionType.STRONG_SWIFTNESS), splash(PotionType.LONG_REGENERATION),
                    splash(PotionType.LONG_FIRE_RESISTANCE));
            case UTILITY -> List.of(
                    pile(Material.ENDER_PEARL, 16), pile(Material.WIND_CHARGE, 16),
                    one(Material.WATER_BUCKET), one(Material.LAVA_BUCKET),
                    pile(Material.TNT_MINECART, 8), pile(Material.END_CRYSTAL, 8),
                    pile(Material.GLOWSTONE, 16), pile(Material.EXPERIENCE_BOTTLE, 16),
                    one(Material.FLINT_AND_STEEL));
        };
    }
}
