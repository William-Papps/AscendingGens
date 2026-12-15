package com.ascendinggens.rune.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.MainMenu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.rune.RuneConfig;
import com.ascendinggens.rune.RuneMath;
import com.ascendinggens.rune.RuneState;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** The Runes menu (/runes). Elements (layouts.yml "runes"): info, families[], luck, bulk, speed, mastery, roll, roll-all, auto, back, close. */
public final class RuneMenu extends AscendMenu {

    public RuneMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, "runes", 6, "Spiritual Runes");
    }

    @Override
    protected void draw() {
        Runes runes = plugin.runes();
        RuneConfig c = runes.config();
        var data = plugin.data().get(viewer.getUniqueId());
        RuneState st = runes.state(viewer.getUniqueId());
        fillBackground(54);

        if (!runes.unlocked(data)) {
            set(slot("info", 4), UiItems.of("ui.runes.locked", "<red><bold>Runes are sealed",
                    List.of(plugin.realms().lockedMessage(Runes.FEATURE, "Spiritual Runes"))));
            navigation(() -> new MainMenu(plugin, viewer).open());
            return;
        }

        // ---- overview
        double per = RuneMath.energyPerRoll(c, st);
        set(slot("info", 4), UiItems.of("ui.runes.info", "<#7DF0C4><bold>Spiritual Runes", List.of(
                "<gray>Stored rolls: <white>" + Format.full(st.rolls) + "<dark_gray>/" + Format.full(c.maxStoredRolls()),
                "<gray>Next roll: " + UiItems.bar(st.energy / per, 16, "#7DF0C4", "#3A3A3A") + " <white>" + (int) (st.energy / per * 100) + "%",
                "<gray>Luck: <white>x" + Format.compact(runes.luck(data)) + " <gray>· Runes per roll: <white>" + RuneMath.bulk(c, st),
                "<gray>Lifetime rolls: <white>" + Format.full(st.totalRolls),
                "<gray>Pity: <white>" + Format.full(st.sincePity) + "<dark_gray>/" + Format.full(c.pityRolls()) + " <gray>to a guaranteed <"
                        + c.rarity(c.pityRarity()).color() + ">" + c.rarity(c.pityRarity()).name(),
                "",
                "<dark_gray>Active play gathers qi energy; energy banks rolls.")));

        // ---- families
        List<Integer> famSlots = slots("families", List.of(19, 20, 21, 23, 24, 25));
        List<RuneConfig.Family> open = RuneMath.unlocked(c, st,
                realm -> plugin.realms().ladder().indexOf(realm) <= plugin.realms().of(data).realmIndex());
        for (int i = 0; i < c.families().size() && i < famSlots.size(); i++) {
            RuneConfig.Family f = c.families().get(i);
            boolean unlocked = open.contains(f);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Boosts: <white>" + com.ascendinggens.ui.StatNames.list(f.stats()));
            if (unlocked) {
                lore.add("<gray>Bonus: <green>+" + Format.compact(RuneMath.familyBonus(c, st, f) * 100) + "% <dark_gray>(max +" + Format.compact(c.familyCap() * 100) + "%)");
                int kinds = 0;
                for (RuneConfig.Rarity r : c.rarities()) if (st.copies(f.key(), r.key()) > 0) kinds++;
                lore.add("<gray>Collected: <white>" + kinds + "<dark_gray>/" + c.rarities().size());
                lore.add("");
                lore.add("<yellow>Click <gray>to see every rune");
            } else {
                lore.add("<red>Sealed: " + (f.unlockRealm() != null ? "reach " + plugin.realms().ladder().realm(Math.max(0, plugin.realms().ladder().indexOf(f.unlockRealm()))).name() : "")
                        + (f.unlockRolls() > 0 ? (f.unlockRealm() != null ? " and " : "") + Format.full(f.unlockRolls()) + " lifetime rolls" : ""));
            }
            set(famSlots.get(i), UiItems.of(unlocked ? "rune." + f.key() + ".common" : "ui.runes.locked",
                    (unlocked ? "<" + f.color() + ">" : "<dark_gray>") + "<bold>" + f.name(), lore),
                    e -> { if (unlocked) { click(); new RuneFamilyMenu(plugin, viewer, f).open(); } else deny(); });
        }

        // ---- upgrades
        for (String key : List.of("luck", "bulk", "speed", "mastery")) {
            RuneConfig.Upgrade u = c.upgrades().get(key);
            int lv = st.level(key);
            boolean max = lv >= u.max();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Level <white>" + lv + "<dark_gray>/" + u.max());
            lore.add("<gray>Now: <white>" + runes.describeUpgrade(st, key));
            lore.add("");
            lore.add(max ? "<gold>✔ Max level" : "<gray>Cost: <white>" + Format.compact(u.costAt(lv)) + " " + runes.upgradeCurrency().displayName());
            if (!max) {
                lore.add("");
                lore.add("<yellow>Left-click <gray>+1 level");
                lore.add("<yellow>Shift-click <gray>as many as you can afford");
            }
            set(slot(key, switch (key) { case "luck" -> 37; case "bulk" -> 39; case "speed" -> 41; default -> 43; }),
                    UiItems.of("ui.runes.upgrade." + key, "<white><bold>" + u.name(), lore), e -> {
                        int got = runes.buy(viewer, key, e.isShiftClick() ? 1000 : 1);
                        if (got > 0) { viewer.playSound(viewer.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.4f); redraw(); }
                        else { deny(); Text.send(plugin, viewer, max ? "<gold>Already maxed." : "<red>You can't afford that yet."); }
                    });
        }

        // ---- rolling
        set(slot("roll", 47), UiItems.of("ui.runes.roll", "<#7DF0C4><bold>Roll", List.of("<gray>Use 1 stored roll", "<gray>(" + RuneMath.bulk(c, st) + " runes)")), e -> {
            if (st.rolls <= 0) { deny(); Text.send(plugin, viewer, "<red>No stored rolls. Keep playing to gather qi."); return; }
            runes.roll(viewer, 1, false);
            redraw();
        });
        set(slot("roll-all", 49), UiItems.of("ui.runes.roll_all", "<#7DF0C4><bold>Roll all", List.of("<gray>Use every stored roll", "<gray>(up to " + Format.full(c.maxRollsPerClick()) + " at once)")), e -> {
            if (st.rolls <= 0) { deny(); return; }
            var found = runes.roll(viewer, st.rolls, false);
            Text.send(plugin, viewer, "<gray>Rolled <white>" + found.size() + "<gray> runes.");
            redraw();
        });
        set(slot("auto", 51), UiItems.of(st.auto ? "ui.runes.auto_on" : "ui.runes.auto_off",
                st.auto ? "<green><bold>Auto roll: ON" : "<gray><bold>Auto roll: OFF",
                List.of("<gray>Uses one stored roll every", "<gray>" + Format.compact(c.autoRollIntervalTicks() / 20.0) + "s while you play.")), e -> {
            click();
            runes.toggleAuto(viewer);
            redraw();
        });
        set(slot("back", 45), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); new MainMenu(plugin, viewer).open(); });
        set(slot("close", 53), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
    }
}
