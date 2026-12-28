package de.zeltmod;

import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/** Lokale Preisliste, gelernt aus /ah und /orders. */
final class Prices {
    static final class Price { double ah; double order; }
    private static Map<String, Price> all = new HashMap<>();

    static String key(ItemStack stack) { return stack.getItem() + "|" + stack.getHoverName().getString(); }

    static Price get(ItemStack stack) { return all.get(key(stack)); }

    static void set(String key, boolean auction, double value) {
        Price p = all.computeIfAbsent(key, k -> new Price());
        if (auction) p.ah = value; else p.order = value;
    }

    static void load() {
        try {
            var file = Config.dir().resolve("prices.json");
            if (Files.exists(file)) all = Config.GSON.fromJson(Files.readString(file),
                    new TypeToken<HashMap<String, Price>>() {}.getType());
        } catch (IOException | RuntimeException e) { System.err.println("[Zeltmod] " + e); }
    }

    static void save() {
        try { Files.writeString(Config.dir().resolve("prices.json"), Config.GSON.toJson(all)); }
        catch (IOException e) { System.err.println("[Zeltmod] " + e); }
    }
}
