package net.unstpvp.duels.util;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

public final class ItemCodec {
    private ItemCodec() {
    }

    public static String encode(List<ItemStack> items) {
        YamlConfiguration yaml = new YamlConfiguration();
        List<Map<String, Object>> data = new ArrayList<>();
        for (ItemStack item : items) {
            if (item == null || item.getType().isAir()) {
                continue;
            }
            data.add(item.serialize());
        }
        yaml.set("items", data);
        return Base64.getEncoder().encodeToString(yaml.saveToString().getBytes(StandardCharsets.UTF_8));
    }

    public static String encode(ItemStack item) {
        return encode(List.of(item));
    }

    public static String encodeSlots(List<ItemStack> items) {
        YamlConfiguration yaml = new YamlConfiguration();
        List<Map<String, Object>> data = new ArrayList<>();
        for (int i = 0; i < 41; i++) {
            ItemStack item = i < items.size() && items.get(i) != null ? items.get(i) : new ItemStack(Material.AIR);
            data.add(item.serialize());
        }
        yaml.set("items", data);
        return Base64.getEncoder().encodeToString(yaml.saveToString().getBytes(StandardCharsets.UTF_8));
    }

    public static List<ItemStack> decodeSlots(String value) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < 41; i++) {
            items.add(new ItemStack(Material.AIR));
        }
        if (value == null || value.isBlank()) {
            return items;
        }
        try {
            String text = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(text);
            List<?> raw = yaml.getList("items", List.of());
            for (int i = 0; i < Math.min(raw.size(), 41); i++) {
                if (raw.get(i) instanceof Map<?, ?> map) {
                    items.set(i, ItemStack.deserialize(castMap(map)));
                }
            }
            return items;
        } catch (Exception exception) {
            return items;
        }
    }

    public static List<ItemStack> decode(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        try {
            String text = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(text);
            List<?> raw = yaml.getList("items", List.of());
            List<ItemStack> items = new ArrayList<>();
            for (Object entry : raw) {
                if (entry instanceof Map<?, ?> map) {
                    items.add(ItemStack.deserialize(castMap(map)));
                }
            }
            return items;
        } catch (Exception exception) {
            return List.of();
        }
    }

    public static ItemStack decodeOne(String value) {
        List<ItemStack> items = decode(value);
        return items.isEmpty() ? new ItemStack(Material.AIR) : items.get(0);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }
}
