package de.zeltmod;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.network.chat.Component;

public class ZeltScreen extends Screen {
    private static int tab; // 0 = Auktion, 1 = Giveaway
    private EditBox first, second;

    public ZeltScreen() { super(Component.literal("Zeltmod")); }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 - 90;
        button("Auktion", x, y, 96, () -> { tab = 0; rebuildWidgets(); });
        button("Giveaway", x + 102, y, 96, () -> { tab = 1; rebuildWidgets(); });
        button("Texturenpakete", x + 204, y, 96, this::openPacks);
        if (tab == 0) {
            first = box(x, y + 40, "Startgebot", "500K");
            second = box(x + 154, y + 40, "Minuten", "5");
            button("Item in der Hand versteigern", x, y + 66, 196, () -> {
                int minutes = (int) Money.parse(second.getValue());
                Events.startAuction(Money.parse(first.getValue()), minutes);
            });
            button("Beenden", x + 204, y + 66, 96, Events::endAuction);
            button("Nächste Rückzahlung senden", x, y + 158, 300, Events::refundNext);
        } else {
            first = box(x, y + 40, "Stichwort", Events.word.isEmpty() ? "zelt" : Events.word);
            button("Starten", x, y + 66, 144, () -> {
                if (first.getValue().isBlank()) return;
                Events.word = first.getValue().trim();
                Events.players.clear();
                Events.winner = "";
                Events.giveaway = true;
            });
            button("Gewinner ziehen", x + 156, y + 66, 144, Events::draw);
        }
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, String label, String value) {
        EditBox box = new EditBox(font, x, y, 146, 20, Component.literal(label));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void openPacks() {
        var repo = minecraft.getResourcePackRepository();
        repo.reload();
        minecraft.gui.setScreen(new PackSelectionScreen(repo, r -> {
            minecraft.options.updateResourcePacks(r);
            minecraft.gui.setScreen(this);
        }, minecraft.getResourcePackDirectory(), Component.literal("Texturenpakete")));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int x = width / 2 - 150, y = height / 2 - 90;
        g.fill(x - 10, y - 24, x + 310, y + 188, 0xD0101418);
        g.centeredText(font, "ZELTMOD", width / 2, y - 16, 0xFF7CF0C0);
        super.extractRenderState(g, mouseX, mouseY, delta);
        if (tab == 0) {
            text(g, "Startgebot", x, y + 28);
            text(g, "Minuten", x + 154, y + 28);
            text(g, Events.auction
                    ? Events.item + " läuft: " + Events.secondsLeft() / 60 + ":" + String.format("%02d", Events.secondsLeft() % 60)
                    : Events.winner.isEmpty() ? "Keine Auktion" : "Gewinner: " + Events.winner, x, y + 94);
            int row = y + 106;
            var top = Events.bids.entrySet().stream()
                    .sorted((a, b) -> Double.compare(b.getValue(), a.getValue())).limit(4).toList();
            for (var e : top) {
                text(g, (Events.auction ? "" : "Zurück an ") + e.getKey() + ": $" + Money.format(e.getValue()), x, row);
                row += 12;
            }
        } else {
            text(g, "Stichwort (per /msg an dich)", x, y + 28);
            text(g, Events.giveaway ? "Läuft, Teilnehmer: " + Events.players.size()
                    : Events.winner.isEmpty() ? "Kein Giveaway" : "Gewinner: " + Events.winner, x, y + 96);
        }
    }

    private void text(GuiGraphicsExtractor g, String s, int x, int y) { g.text(font, s, x, y, 0xFFFFFFFF); }

    @Override
    public boolean isPauseScreen() { return false; }
}
