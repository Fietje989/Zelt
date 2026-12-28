package de.zeltmod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Zustand von Auktion und Giveaway. */
final class Events {
    static boolean auction;
    static long auctionEnd;
    static double startBid;
    static String item = "";
    /** Summe aller Zahlungen pro Spieler; nach der Auktion die offenen Rückzahlungen. */
    static final Map<String, Double> bids = new LinkedHashMap<>();

    static boolean giveaway;
    static String word = "";
    static final Set<String> players = new LinkedHashSet<>();
    static String winner = "";

    static boolean startAuction(double bid, int minutes) {
        var player = Minecraft.getInstance().player;
        if (auction || !bids.isEmpty() || player.getMainHandItem().isEmpty() || bid <= 0 || minutes <= 0) return false;
        item = player.getMainHandItem().getHoverName().getString();
        startBid = bid;
        auctionEnd = System.currentTimeMillis() + minutes * 60_000L;
        winner = "";
        auction = true;
        return true;
    }

    static String leader() {
        return bids.entrySet().stream().filter(e -> e.getValue() >= startBid)
                .max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
    }

    static void endAuction() {
        if (!auction) return;
        auction = false;
        winner = leader();
        if (winner.isEmpty()) say("Auktion beendet: kein gültiges Gebot.");
        else say("Auktion beendet: " + winner + " gewinnt " + item + " für $" + Money.format(bids.remove(winner)));
    }

    static long secondsLeft() { return Math.max(0, (auctionEnd - System.currentTimeMillis()) / 1000); }

    static void tick() {
        if (auction && System.currentTimeMillis() >= auctionEnd) endAuction();
    }

    static void onMessage(String text) {
        if (auction) {
            Matcher m = match(Config.get.paymentPatterns, text);
            if (m != null) {
                double amount = Money.parse(m.group("amount"));
                if (amount <= 0) return;
                String name = m.group("name");
                bids.merge(name, amount, Double::sum);
                // Gebot in den letzten 60 Sekunden: wieder auf 60 Sekunden verlängern.
                auctionEnd = Math.max(auctionEnd, System.currentTimeMillis() + 60_000);
                log(name + " " + Money.exact(amount) + " (" + item + ")");
                say(name + " bietet jetzt $" + Money.format(bids.get(name)) + ", vorne: " + leader());
            }
        }
        if (giveaway) {
            Matcher m = match(Config.get.messagePatterns, text);
            if (m != null && m.group("msg").trim().equalsIgnoreCase(word) && players.add(m.group("name")))
                say(m.group("name") + " ist dabei (" + players.size() + ")");
        }
    }

    static void draw() {
        giveaway = false;
        if (players.isEmpty()) { say("Niemand hat teilgenommen."); return; }
        List<String> list = new ArrayList<>(players);
        winner = list.get(new Random().nextInt(list.size()));
        say("Giveaway-Gewinner: " + winner);
    }

    /** Eine Rückzahlung pro Klick, damit nichts automatisch Geld verschickt. */
    static void refundNext() {
        var it = bids.entrySet().iterator();
        if (auction || !it.hasNext()) return;
        var e = it.next();
        Minecraft.getInstance().player.connection.sendCommand("pay " + e.getKey() + " " + Money.exact(e.getValue()));
        log("Rueckzahlung " + e.getKey() + " " + Money.exact(e.getValue()));
        it.remove();
    }

    private static Matcher match(List<String> patterns, String text) {
        for (String p : patterns) {
            Matcher m = Pattern.compile(p).matcher(text);
            if (m.find()) return m;
        }
        return null;
    }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendSystemMessage(Component.literal("[Zelt] " + text));
    }

    private static void log(String line) {
        try {
            Files.writeString(Config.dir().resolve("payments.log"), LocalDateTime.now() + " " + line + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) { System.err.println("[Zeltmod] " + e); }
    }
}
