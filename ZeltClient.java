package de.zeltmod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

public class ZeltClient implements ClientModInitializer {
    private static boolean openMenu;

    @Override
    public void onInitializeClient() {
        Config.load();
        Prices.load();
        Values.register();

        KeyMapping key = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.zeltmod.menu",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_Z, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) openMenu = true;
            if (openMenu && client.player != null) {
                openMenu = false;
                client.gui.setScreen(new ZeltScreen());
            }
            Events.tick();
        });

        // Nur Systemnachrichten: normaler Spielerchat kann so keine Zahlung vortäuschen.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Events.onMessage(message.getString().replaceAll("§.", "").trim());
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
                ClientCommands.literal("zelt")
                        .executes(c -> { openMenu = true; return 1; })
                        .then(ClientCommands.literal("debug").executes(c -> {
                            Values.debug = !Values.debug;
                            c.getSource().sendFeedback(Component.literal("Zelt-Debug: " + (Values.debug ? "an" : "aus")));
                            return 1;
                        }))
                        .then(ClientCommands.literal("preis")
                                .then(ClientCommands.argument("wert", StringArgumentType.word()).executes(c -> {
                                    var player = c.getSource().getPlayer();
                                    var stack = player.getMainHandItem();
                                    double value = Money.parse(StringArgumentType.getString(c, "wert"));
                                    if (stack.isEmpty() || value <= 0) {
                                        c.getSource().sendFeedback(Component.literal("Item in die Hand nehmen, z. B. /zelt preis 1,5M"));
                                        return 0;
                                    }
                                    Prices.set(Prices.key(stack), true, value);
                                    Prices.save();
                                    c.getSource().sendFeedback(Component.literal("AH-Wert gespeichert: $" + Money.format(value)));
                                    return 1;
                                })))));
    }
}
