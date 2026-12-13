package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.milestone.Milestones;
import com.abyssalgens.milestone.Milestones.Category;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** /milestones: pick Mining, Farming, Fishing or Prestige. */
public final class MilestonesMenu extends Menu {

    private static final int[] SLOTS = {10, 12, 14, 16};

    public MilestonesMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 3, Text.parse("<gradient:#FFD54F:#FF8A65><bold>Milestones"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Milestones ms = plugin.milestones();
        List<Category> cats = ms.categories();
        for (int i = 0; i < cats.size() && i < SLOTS.length; i++) {
            Category c = cats.get(i);
            int claimed = ms.claimed(data, c);
            int ready = ms.claimable(data, c);
            long have = ms.progress(data, c);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Claimed: <white>" + claimed + "<dark_gray>/" + c.size());
            lore.add(Milestones.bar(claimed / (double) Math.max(1, c.size())));
            lore.add("<gray>You have: <white>" + (c.id().equals("prestige") ? "Prestige " + Milestones.amount(have)
                    : Milestones.amount(have) + " <gray>" + c.unit()));
            int next = -1;
            for (int n = 0; n < c.size(); n++) if (have < c.goal(n)) { next = n; break; }
            if (next >= 0) {
                lore.add("<gray>Next: <white>" + MilestoneCategoryMenu.requirement(c, c.goal(next)) + " <dark_gray>(#" + (next + 1) + ")");
                for (String r : ms.rewardLines(c.milestones().get(next))) lore.add("  " + r);
            } else {
                lore.add("<green>Every goal reached!");
            }
            lore.add("");
            if (ready > 0) lore.add("<#FFD54F>✦ " + ready + " ready to claim!");
            lore.add("<yellow>➜ Click to open");
            set(SLOTS[i], plugin.models().apply(Items.icon(c.icon(), "<" + c.color() + "><bold>" + c.name() + " Milestones", lore, ready > 0),
                    plugin.models().crateItem("ms_cat_" + c.id())), e -> {
                click();
                new MilestoneCategoryMenu(plugin, viewer, c).open();
            });
        }

        long earned = ms.creditsEarned(data), total = Math.max(1, ms.creditsTotal());
        int ready = ms.claimable(data);
        List<String> info = new ArrayList<>();
        info.add("<gray>Celestial Jade from milestones:");
        info.add("<#FFD54F>⛃ " + Format.full(earned) + " <dark_gray>/ ⛃ " + Format.full(total));
        info.add(Milestones.bar(earned / (double) total));
        info.add("<dark_gray>Plus boosters, Perk Tickets, Soul Shards,");
        info.add("<dark_gray>Gen Slots, Ring Boxes and crate keys.");
        info.add("");
        info.addAll(ms.summary(data));
        info.add("");
        info.add(ready > 0 ? "<yellow>➜ Click to claim all " + ready : "<dark_gray>Nothing to claim right now");
        set(22, plugin.models().apply(Items.icon(Material.SUNFLOWER, "<#FFD54F><bold>Your Milestones", info, ready > 0),
                plugin.models().crateItem("ms_overview")), e -> {
            List<String> got = ms.claimAll(viewer, data, null);
            if (got.isEmpty() && ready == 0) {
                deny();
                return;
            }
            claimed(viewer, got);
            redraw();
        });
        fill(Material.ORANGE_STAINED_GLASS_PANE);
    }

    /** The claim message: every reward given (the same ones grouped). */
    static void claimed(Player viewer, List<String> lines) {
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.4f);
        viewer.sendMessage(Text.parse("<gradient:#FFD54F:#FF8A65><bold>Milestone claimed!</bold></gradient> <gray>You got:"));
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String l : lines) counts.merge(l, 1, Integer::sum);
        int shown = 0;
        for (var e : counts.entrySet()) {
            if (shown++ >= 12) {
                viewer.sendMessage(Text.parse("<dark_gray>  ... and more"));
                break;
            }
            viewer.sendMessage(Text.parse("<dark_gray>  ▪ " + (e.getValue() > 1 ? "<white>" + e.getValue() + "x " : "") + e.getKey()));
        }
    }
}
