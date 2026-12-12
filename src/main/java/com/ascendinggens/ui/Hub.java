package com.ascendinggens.ui;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /ascend: the hub of every AscendingGens system, in the order they open, each showing whether it is unlocked.
 * Elements (layouts.yml "hub"): cultivation, runes, dao, mutations, bloodlines, companions, artefacts,
 * constellations, techniques, close.
 */
public final class Hub extends AscendMenu {

    record Link(String element, int def, String asset, String name, String feature, String command, String desc) {}

    static final List<Link> LINKS = List.of(
            new Link("cultivation", 4, "ui.hub.cultivation", "Cultivation", null, "realm", "Your realm and the ladder ahead"),
            new Link("techniques", 19, "ui.hub.techniques", "Spiritual Techniques", null, "enchants", "Enchant your Omnitool"),
            new Link("runes", 20, "ui.hub.runes", "Spiritual Runes", "runes", "runes", "Roll, collect, upgrade"),
            new Link("dao", 21, "ui.hub.dao", "Dao Mastery", "dao", "dao", "Passive mastery from play"),
            new Link("companions", 22, "ui.hub.companions", "Spirit Companions", "companions", "companions", "Summon, raise, evolve"),
            new Link("mutations", 23, "ui.hub.mutations", "Generator Mutations", "mutations", "mutations", "Rare generator variants"),
            new Link("bloodlines", 24, "ui.hub.bloodlines", "Spiritual Bloodlines", "bloodlines", "bloodlines", "Awaken your heritage"),
            new Link("artefacts", 25, "ui.hub.artefacts", "Divine Artefacts", "artefacts", "artefacts", "Rare divine equipment"),
            new Link("constellations", 31, "ui.hub.constellations", "Heavenly Constellations", "constellations", "constellations", "The star tree"),
            new Link("collection", 30, "ui.hub.collection", "Collection Log", null, "collection", "Everything you have collected"),
            new Link("techniques-mastery", 32, "ui.hub.mastery", "Technique Mastery", null, "techniques", "Your techniques' evolution"));

    public Hub(AbyssalGens plugin, Player viewer) { super(plugin, viewer, "hub", 5, "Ascension"); }

    public static void open(AbyssalGens plugin, Player p) { new Hub(plugin, p).open(); }

    /** {name, command, description} of the system behind a realms.yml feature, or null. */
    public static String[] describe(String feature) {
        for (Link l : LINKS) if (feature.equals(l.feature())) return new String[]{l.name(), l.command(), l.desc()};
        return null;
    }

    @Override
    protected void draw() {
        PlayerData d = plugin.data().get(viewer.getUniqueId());
        fillBackground(45);
        for (Link l : LINKS) {
            boolean open = l.feature() == null || plugin.realms().unlocked(d, l.feature());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>" + l.desc());
            lore.add("");
            lore.add(open ? "<yellow>Click to open" : plugin.realms().lockedMessage(l.feature(), l.name()));
            set(slot(l.element(), l.def()), UiItems.of(open ? l.asset() : "ui.hub.locked", (open ? "<white>" : "<dark_gray>") + "<bold>" + l.name(), lore), e -> {
                if (!open) { deny(); return; }
                click();
                viewer.closeInventory();
                viewer.performCommand(l.command());
            });
        }
        set(slot("close", 40), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
    }
}
