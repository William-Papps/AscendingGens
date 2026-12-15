package com.ascendinggens.rune.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Format;
import com.ascendinggens.rune.RuneConfig;
import com.ascendinggens.rune.RuneMath;
import com.ascendinggens.rune.RuneState;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** One rune family's collection: every rarity, owned copies, mastery stars, value. Elements: rarities[], back, close. */
public final class RuneFamilyMenu extends AscendMenu {

    private final RuneConfig.Family family;

    public RuneFamilyMenu(AbyssalGens plugin, Player viewer, RuneConfig.Family family) {
        super(plugin, viewer, "rune_family", 4, family.name());
        this.family = family;
    }

    @Override
    protected void draw() {
        Runes runes = plugin.runes();
        RuneConfig c = runes.config();
        RuneState st = runes.state(viewer.getUniqueId());
        fillBackground(36);
        List<Integer> s = slots("rarities", List.of(10, 11, 12, 13, 14, 15, 16, 22));
        var data = plugin.data().get(viewer.getUniqueId());
        double luck = data == null ? 1 : runes.luck(data);
        double[] prob = RuneMath.probabilities(c, luck);
        for (int i = 0; i < c.rarities().size() && i < s.size(); i++) {
            RuneConfig.Rarity r = c.rarities().get(i);
            long copies = st.copies(family.key(), r.key());
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Base chance: <white>1 in " + Format.full((long) r.odds()));
            // the real chance per rune at the player's luck (RuneMath.probabilities is exactly what a roll uses)
            if (prob[i] <= 0) lore.add("<gray>At your luck (x" + Format.compact(luck) + "): <red>no longer drops <dark_gray>(better rarities took its share)");
            else lore.add("<gray>At your luck (x" + Format.compact(luck) + "): <white>" + (prob[i] >= 0.01
                    ? Format.compact(prob[i] * 100) + "%" : "1 in " + Format.full(Math.round(1 / prob[i]))) + " <dark_gray>per rune");
            if (copies > 0) {
                int stars = RuneMath.stars(c, copies);
                lore.add("<gray>Copies: <white>" + Format.full(copies));
                lore.add("<gray>Mastery: <gold>" + "★".repeat(stars) + "<dark_gray>" + "☆".repeat(Math.max(0, c.maxStars() - stars)));
                lore.add("<gray>Gives: <green>+" + Format.compact(RuneMath.runeValue(c, st, r, copies) * 100) + "% <gray>" + com.ascendinggens.ui.StatNames.list(family.stats()));
                long next = 1L << Math.min(62, stars + 1);
                if (stars < c.maxStars()) lore.add("<dark_gray>Next star at " + Format.full(next) + " copies");
            } else {
                lore.add("<dark_gray>Not discovered yet");
            }
            set(s.get(i), UiItems.of(copies > 0 ? "rune." + family.key() + "." + r.key() : "ui.runes.undiscovered",
                    (copies > 0 ? "<" + r.color() + ">" : "<dark_gray>") + "<bold>" + (copies > 0 ? r.name() + " " + family.name().replace(" Runes", "") + " Rune" : "???"),
                    lore, copies > 0 && r.index() >= 4));
        }
        set(slot("back", 27), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); new RuneMenu(plugin, viewer).open(); });
        set(slot("close", 31), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
    }
}
