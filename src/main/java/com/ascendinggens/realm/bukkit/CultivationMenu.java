package com.ascendinggens.realm.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.MainMenu;
import com.abyssalgens.menu.Menu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.GuiSkins;
import com.abyssalgens.util.Text;
import com.ascendinggens.assets.Assets;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.realm.RealmLadder;
import com.ascendinggens.ui.UiItems;
import com.ascendinggens.ui.Layouts;
import net.kyori.adventure.text.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The Cultivation menu (/realm). Layout and asset IDs: docs/ASSET_SPECIFICATION.md §2 "Interface: Cultivation".
 * {@code previewPrestige} >= 0 shows the menu as if the player had that prestige (developer showroom).
 */
public final class CultivationMenu extends Menu {

    private interface L { static int slot(String m, String e, int d) { return Layouts.slot(m, e, d); }
        static java.util.List<Integer> slots(String m, String e, java.util.List<Integer> d) { return Layouts.slots(m, e, d); } }

    static final int CURRENT = 4, LADDER = 18, PATH = 9, PROGRESS = 31, BACK = 45, CLOSE = 49, INFO = 53;
    static final int[] STAGES = {29, 30, 32, 33};

    private final long previewPrestige;

    public CultivationMenu(AbyssalGens plugin, org.bukkit.entity.Player viewer, long previewPrestige) {
        super(plugin, viewer, 6, skinnedTitle(), Text.parse("<dark_gray>Cultivation"));
        this.previewPrestige = previewPrestige;
    }

    public CultivationMenu(AbyssalGens plugin, org.bukkit.entity.Player viewer) {
        this(plugin, viewer, -1);
    }

    /** The background glyph once the visual session delivers gui.cultivation.background; null until then. */
    private static Component skinnedTitle() {
        Component bg = Assets.get() == null ? null : Assets.get().glyph("gui.cultivation.background");
        if (bg == null) return null;
        return Component.textOfChildren(Component.text(GuiSkins.space(-8)).font(net.kyori.adventure.key.Key.key("ascending", "ui")),
                bg, Component.text(GuiSkins.space(-177 + 8)).font(net.kyori.adventure.key.Key.key("ascending", "ui")),
                Text.parse("<dark_gray>Cultivation"));
    }

    @Override
    protected void draw() {
        Realms realms = plugin.realms();
        RealmLadder ladder = realms.ladder();
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        long prestige = previewPrestige >= 0 ? previewPrestige : data == null ? 0 : data.prestige();
        RealmLadder.Position pos = ladder.at(prestige);

        if (decorative()) for (int s = 0; s < 54; s++) set(s, UiItems.filler());

        // ---- the current realm
        Realm r = pos.realm();
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Stage: <white>" + pos.stageName());
        lore.add("<gray>Prestige: <white>" + Format.full(prestige));
        if (!r.unlocks().isBlank()) lore.add("<gray>This realm opened: <white>" + r.unlocks());
        lore.add("");
        lore.add(pos.atTop() ? "<gold>The summit of cultivation." : "<gray>Next: <white>" + pos.nextName());
        if (previewPrestige >= 0) lore.add("<dark_gray>(showroom preview)");
        set(L.slot("cultivation", "current", CURRENT), UiItems.of(r.emblemAsset(), "<" + r.color() + "><bold>" + r.name(), lore, true));

        // ---- the ladder (Mortal -> Divinity) with path markers above it
        for (int i = 0; i < ladder.size() && i < 9; i++) {
            Realm ri = ladder.realm(i);
            boolean reached = i <= pos.realmIndex(), current = i == pos.realmIndex();
            List<String> l = new ArrayList<>();
            l.add("<gray>Starts at <white>Prestige " + Format.full(ri.prestige()));
            if (!ri.endless()) l.add("<gray>Stages: <white>" + String.join(", ", ri.stages()));
            else l.add("<gray>Endless ranks, each <white>x" + Format.compact(nextRankFactor(ladder, i)) + "<gray> the last");
            if (!ri.unlocks().isBlank()) l.add("<gray>Opens: <white>" + ri.unlocks());
            l.add("");
            l.add(current ? "<green>▶ You are here" : reached ? "<green>✔ Reached" : "<red>✖ " + Format.full(Math.max(0, ri.prestige() - prestige)) + " prestiges away");
            String name = (reached ? "<" + ri.color() + ">" : "<gray>") + "<bold>" + ri.name();
            set(L.slots("cultivation", "ladder", java.util.List.of(18, 19, 20, 21, 22, 23, 24, 25, 26)).get(i), UiItems.of(reached ? ri.emblemAsset() : "realm.emblem.locked", name, l, current));
            set(L.slots("cultivation", "path", java.util.List.of(9, 10, 11, 12, 13, 14, 15, 16, 17)).get(i), UiItems.of(reached ? "ui.cultivation.path.reached" : "ui.cultivation.path.locked",
                    (reached ? "<" + ri.color() + ">" : "<dark_gray>") + RealmLadder.roman(i + 1) + " · " + ri.name(), List.of()));
        }

        // ---- the stages of the current realm and the progress to the next stage
        if (!r.endless()) {
            long[] starts = ladder.stageStarts(pos.realmIndex());
            for (int k = 0; k < STAGES.length && k < r.stages().size(); k++) {
                boolean done = k < pos.stageIndex(), here = k == pos.stageIndex();
                String asset = done ? "ui.cultivation.stage.reached" : here ? "ui.cultivation.stage.current" : "ui.cultivation.stage.locked";
                String col = done ? "<green>" : here ? "<yellow>" : "<gray>";
                set(L.slots("cultivation", "stages", java.util.List.of(29, 30, 32, 33)).get(k), UiItems.of(asset, col + "<bold>" + r.stages().get(k),
                        List.of("<gray>From <white>Prestige " + Format.full(starts[k]), here ? "<yellow>▶ Current stage" : done ? "<green>✔ Done" : "<red>Not yet"), here));
            }
        } else {
            set(L.slots("cultivation", "stages", java.util.List.of(29, 30, 32, 33)).get(1), UiItems.of("ui.cultivation.stage.current", "<yellow><bold>" + pos.stageName(),
                    List.of("<gray>From <white>Prestige " + Format.full(pos.stageStart()), "<yellow>▶ Current rank"), true));
        }
        List<String> pl = new ArrayList<>();
        if (pos.atTop()) {
            pl.add("<gold>Nothing higher to reach.");
        } else {
            pl.add(UiItems.bar(pos.progress(), 20, "#7DF0C4", "#3A3A3A") + " <white>" + (int) Math.floor(pos.progress() * 100) + "%");
            pl.add("");
            pl.add("<gray>Next: <white>" + pos.nextName());
            pl.add("<gray>At <white>Prestige " + Format.full(pos.nextStageAt()) + " <dark_gray>(" + Format.full(Math.max(0, pos.nextStageAt() - prestige)) + " to go)");
        }
        set(L.slot("cultivation", "progress", PROGRESS), UiItems.of("ui.cultivation.progress", "<white><bold>Progress", pl));

        // ---- navigation
        set(L.slot("cultivation", "back", BACK), UiItems.of("ui.common.back", "<gray>Back", List.of("<dark_gray>To the main menu")),
                e -> { click(); new MainMenu(plugin, viewer).open(); });
        set(L.slot("cultivation", "close", CLOSE), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
        set(L.slot("cultivation", "info", INFO), UiItems.of("ui.common.info", "<white><bold>How cultivation works", List.of(
                "<gray>Every prestige moves you up the ladder.",
                "<gray>Each realm has four stages; reaching a",
                "<gray>new realm is a <white>Breakthrough<gray> and opens",
                "<gray>a new system.",
                "",
                "<gray>Divinity never ends: its ranks keep going.")));
    }

    private static double nextRankFactor(RealmLadder ladder, int i) {
        return ladder.endlessStart(i, 2) / (double) Math.max(1, ladder.endlessStart(i, 1));
    }
}
