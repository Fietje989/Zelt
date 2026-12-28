package de.zeltmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Tooltip-Werte, Enderchest-Gesamtwert und Preise lernen. */
final class Values {
    static boolean debug;

    static void register() {
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            Prices.Price p = Prices.get(stack);
            lines.add(line("AH-Wert: ", p == null ? 0 : p.ah, stack.getCount()));
            lines.add(line("Order-Wert: ", p == null ? 0 : p.order, stack.getCount()));
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)) return;
            String title = screen.getTitle().getString().toLowerCase(Locale.ROOT) + " ";
            boolean ender = matches(title, Config.get.enderTitles);
            boolean order = matches(title, Config.get.orderTitles);
            boolean ah = !order && !ender && (matches(title, Config.get.ahTitles) || title.equals("ah "));
            int[] ticks = {0};
            ScreenEvents.afterTick(screen).register(s -> {
                // Die Items kommen erst kurz nach dem Öffnen vom Server.
                if (++ticks[0] % 10 != 0) return;
                if (ah || order) learn(container, ah);
                if (debug && ticks[0] == 20) dump(container, title);
            });
            ScreenEvents.remove(screen).register(s -> { if (ah || order) Prices.save(); });
            if (ender) ScreenEvents.afterExtract(screen).register((s, graphics, mx, my, delta) -> {
                double total = 0;
                int unknown = 0;
                for (Slot slot : container.getMenu().slots) {
                    if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
                    double value = value(slot.getItem());
                    total += value;
                    if (value == 0) unknown++;
                }
                String text = "Value: $" + Money.format(total) + (unknown > 0 ? "  (" + unknown + " ohne Preis)" : "");
                graphics.centeredText(Minecraft.getInstance().font, text, s.width / 2,
                        Math.max(4, s.height / 2 - 98), 0xFF55FF55);
            });
        });
    }

    private static Component line(String label, double each, int count) {
        String text = each <= 0 ? "–" : "$" + Money.format(each * count)
                + (count > 1 ? " ($" + Money.format(each) + " pro Stück)" : "");
        return Component.literal(label).withStyle(ChatFormatting.GRAY)
                .append(Component.literal(text).withStyle(ChatFormatting.AQUA));
    }

    /** AH-Preis (sonst Order-Preis) mal Anzahl; volle Shulker zählen mit Inhalt. */
    private static double value(ItemStack stack) {
        Prices.Price p = Prices.get(stack);
        double sum = p == null ? 0 : (p.ah > 0 ? p.ah : p.order) * stack.getCount();
        var inside = stack.get(DataComponents.CONTAINER);
        if (inside != null) sum += inside.itemCopies().filter(i -> !i.isEmpty()).mapToDouble(Values::value).sum();
        return sum;
    }

    /** AH: günstigstes Angebot pro Stück. Orders: höchstes Gebot pro Stück. */
    private static void learn(AbstractContainerScreen<?> screen, boolean auction) {
        Pattern pattern = Pattern.compile(Config.get.priceLine);
        Map<String, Double> best = new HashMap<>();
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            var lore = stack.get(DataComponents.LORE);
            if (slot.container instanceof Inventory || stack.isEmpty() || lore == null) continue;
            for (Component line : lore.lines()) {
                var m = pattern.matcher(line.getString().replaceAll("§.", ""));
                if (!m.find()) continue;
                double price = Money.parse(m.group("amount"));
                if (price <= 0) continue;
                // AH nennt den Preis für den Stapel, Orders meist pro Stück.
                if (auction) price /= stack.getCount();
                best.merge(Prices.key(stack), price, auction ? Math::min : Math::max);
                break;
            }
        }
        best.forEach((key, price) -> Prices.set(key, auction, price));
    }

    private static void dump(AbstractContainerScreen<?> screen, String title) {
        StringBuilder out = new StringBuilder("=== " + title + "\n");
        for (Slot slot : screen.getMenu().slots) {
            if (slot.container instanceof Inventory || slot.getItem().isEmpty()) continue;
            out.append(slot.getItem().getCount()).append("x ").append(Prices.key(slot.getItem()));
            var lore = slot.getItem().get(DataComponents.LORE);
            if (lore != null) lore.lines().forEach(l -> out.append("\n    ").append(l.getString()));
            out.append('\n');
        }
        try {
            Files.writeString(Config.dir().resolve("debug.txt"), out,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) { System.err.println("[Zeltmod] " + e); }
    }

    private static boolean matches(String title, List<String> words) {
        return words.stream().anyMatch(title::contains);
    }
}
