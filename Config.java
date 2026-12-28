package de.zeltmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

/** config/zeltmod/config.json: hier werden die Nachrichten an den Server angepasst. */
final class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    static Config get = new Config();

    List<String> paymentPatterns = List.of(
            "^(?:You received|You have received|Du hast) \\$?(?<amount>" + Money.NUMBER + ") (?:from|von) (?<name>\\.?\\w{3,16})",
            "^(?<name>\\.?\\w{3,16}) (?:paid you|sent you|hat dir) \\$?(?<amount>" + Money.NUMBER + ")");
    List<String> messagePatterns = List.of(
            "^\\[?(?<name>\\.?\\w{3,16}) ?(?:->|→|») ?(?:me|mir|You|Dir|dich|Du)\\]?:? (?<msg>.+)$",
            "^(?<name>\\.?\\w{3,16}) (?:whispers to you|flüstert dir(?: zu)?): (?<msg>.+)$");
    List<String> enderTitles = List.of("ender");
    List<String> ahTitles = List.of("auction", "auktion", "ah ");
    List<String> orderTitles = List.of("order", "auftr");
    String priceLine = "(?i)(?:price|preis|each|pro stück|\\$)\\D{0,12}?\\$?(?<amount>" + Money.NUMBER + ")";

    static Path dir() { return FabricLoader.getInstance().getConfigDir().resolve("zeltmod"); }

    static void load() {
        Path file = dir().resolve("config.json");
        try {
            Files.createDirectories(dir());
            if (Files.exists(file)) get = GSON.fromJson(Files.readString(file), Config.class);
            else Files.writeString(file, GSON.toJson(get));
        } catch (IOException | RuntimeException e) {
            System.err.println("[Zeltmod] Config fehlerhaft, nutze Standard: " + e);
            get = new Config();
        }
    }
}
