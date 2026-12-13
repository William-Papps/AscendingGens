package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.milestone.Milestones;
import com.abyssalgens.milestone.Milestones.Category;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * One category's milestones (30C: 20, or 40 for Prestige): a barrier until claimed, green glass once claimed.
 * 24A: with the pack, hex badges: a check once claimed, a glowing "!" when ready to claim, a padlock with a
 * progress ring when not reached. Every milestone shows its exact requirement and rewards.
 * 2026-12-13: tracks longer than 40 milestones page (previous / next in the side panel); the menu opens on the page
 * with the first milestone still to claim.
 */
public final class MilestoneCategoryMenu extends Menu {

    /** Milestones on one page: 8 columns x 5 rows. */
    static final int PER_PAGE = 40;

    private final Category category;
    private int page;

    public MilestoneCategoryMenu(AbyssalGens plugin, Player viewer, Category category) {
        super(plugin, viewer, 6, Text.parse("<" + category.color() + "><bold>" + category.name() + " Milestones"));
        this.category = category;
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data != null) {
            for (int i = 0; i < category.size(); i++) {
                if (!plugin.milestones().isClaimed(data, category, i)) { page = i / PER_PAGE; break; }
            }
        }
    }

    private int pages() { return Math.max(1, (category.size() + PER_PAGE - 1) / PER_PAGE); }

    /** 8 columns x 5 rows; the right-hand column is the side panel. */
    private static int slot(int index) {
        return (index / 8) * 9 + (index % 8);
    }

    /** "10,000 blocks mined" or "Prestige 250". */
    static String requirement(Category c, long goal) {
        return c.id().equals("prestige") ? "Prestige " + Milestones.amount(goal) : Milestones.amount(goal) + " " + c.unit();
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Milestones ms = plugin.milestones();
        long have = ms.progress(data, category);
        int next = -1;
        page = Math.max(0, Math.min(page, pages() - 1));
        int from = page * PER_PAGE, to = Math.min(category.size(), from + PER_PAGE);
        for (int i = 0; i < category.size(); i++) {
            if (next < 0 && have < category.goal(i)) next = i;
        }
        for (int i = from; i < to; i++) {
            Milestones.Milestone m = category.milestones().get(i);
            long goal = m.goal();
            long prevGoal = i == 0 ? 0 : category.goal(i - 1);
            boolean claimed = ms.isClaimed(data, category, i);
            boolean reached = have >= goal;
            String title = "#" + (i + 1) + " · " + requirement(category, goal);

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Requirement: <white>" + requirement(category, goal));
            lore.add("<gray>Reward" + (m.rewards().size() == 1 ? "" : "s") + ":");
            lore.addAll(ms.rewardLines(m));
            lore.add("");
            if (claimed) {
                lore.add("<green>✔ Claimed");
                set(slot(i - from), ms(Items.icon(Material.LIME_STAINED_GLASS_PANE, "<green>" + title, lore), "ms_done_" + category.id()));
                continue;
            }
            double fraction = Math.min(1, have / (double) goal);
            lore.add("<gray>Progress: <white>" + Milestones.amount(Math.min(have, goal)) + "<dark_gray>/<white>" + Milestones.amount(goal)
                    + " <dark_gray>(" + Math.round(fraction * 1000) / 10.0 + "%)");
            lore.add(Milestones.bar(fraction));
            if (!reached) {
                long left = goal - have;
                lore.add("<gray>To go: <white>" + Milestones.amount(left) + " <gray>" + category.unit());
                if (have > prevGoal && i > 0) {
                    double sinceLast = (have - prevGoal) / (double) (goal - prevGoal);
                    lore.add("<dark_gray>" + Math.round(sinceLast * 100) + "% of the way from the last goal");
                }
            }
            lore.add("");
            final int index = i;
            if (reached) {
                lore.add("<yellow>➜ Click to claim!");
                set(slot(i - from), ms(Items.icon(Material.BARRIER, "<#FFD54F><bold>" + title, lore, !pack()), "ms_ready_" + category.id()), e -> {
                    List<String> got = ms.claim(viewer, data, category, index);
                    if (got == null) {
                        deny();
                        return;
                    }
                    MilestonesMenu.claimed(viewer, got);
                    redraw();
                });
            } else {
                lore.add("<red>Not reached yet");
                int ring = Math.min(7, (int) Math.floor(fraction * 8));
                set(slot(i - from), ms(Items.icon(Material.BARRIER, "<gray>" + title, lore), "ms_locked_" + category.id() + "_" + ring), e -> deny());
            }
        }

        // side panel
        int claimed = ms.claimed(data, category);
        int ready = ms.claimable(data, category);
        List<String> info = new ArrayList<>();
        info.add("<gray>You have: <white>" + (category.id().equals("prestige") ? "Prestige " + Milestones.amount(have)
                : Milestones.amount(have) + " <gray>" + category.unit()));
        info.add("<gray>Claimed: <white>" + claimed + "<dark_gray>/" + category.size());
        if (next >= 0) {
            long goal = category.goal(next);
            info.add("<gray>Next: <white>#" + (next + 1) + " <dark_gray>(" + requirement(category, goal) + ")");
            info.add(Milestones.bar(have / (double) goal));
        } else {
            info.add("<green>Every goal reached!");
        }
        info.add("");
        if (pack()) {
            info.add("<green>✔ <dark_gray>= claimed");
            info.add("<#FFD54F>! <dark_gray>= reached, click to claim");
            info.add("<gray>🔒 <dark_gray>= not reached (the ring is your progress)");
        } else {
            info.add("<dark_gray>Barrier = not claimed");
            info.add("<dark_gray>Green glass = claimed");
        }
        info.add("<dark_gray>Hover a milestone for its exact reward.");
        set(8, ms(Items.icon(category.icon(), "<" + category.color() + "><bold>" + category.name(), info, false), "ms_cat_" + category.id()));
        set(26, claimAll(Material.SUNFLOWER, ready > 0 ? "<#FFD54F><bold>Claim All (" + ready + ")" : "<gray>Claim All", List.of(
                ready > 0 ? "<yellow>➜ Click to claim every reached milestone" : "<dark_gray>Nothing to claim right now"), ready > 0 && !pack()), e -> {
            List<String> got = ms.claimAll(viewer, data, category);
            if (got.isEmpty() && ready == 0) {
                deny();
                return;
            }
            MilestonesMenu.claimed(viewer, got);
            redraw();
        });
        if (pages() > 1) {
            if (page > 0) {
                set(17, com.ascendinggens.ui.UiItems.of("ui.common.previous", "<white>Previous page", List.of("<gray>Page " + page + "<dark_gray>/" + pages())), e -> {
                    click();
                    page--;
                    redraw();
                });
            }
            if (page < pages() - 1) {
                set(35, com.ascendinggens.ui.UiItems.of("ui.common.next", "<white>Next page", List.of("<gray>Page " + (page + 2) + "<dark_gray>/" + pages())), e -> {
                    click();
                    page++;
                    redraw();
                });
            }
        }
        set(44, plugin.models().apply(Items.icon(Material.ARROW, "<white>Back", List.of("<gray>All categories")), plugin.models().petUi("back")), e -> {
            click();
            new MilestonesMenu(plugin, viewer).open();
        });
        set(49, ms(Items.icon(Material.PAPER, "<#FFD54F>Celestial Jade from milestones", List.of(
                "<#FFD54F>⛃ " + Format.full(ms.creditsEarned(data)) + " <dark_gray>/ ⛃ " + Format.full(ms.creditsTotal()) + " (every track)")), "ms_credits"));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    /** 24A: the milestone textures (abyssal:ms_*) when the pack is on. */
    private org.bukkit.inventory.ItemStack ms(org.bukkit.inventory.ItemStack item, String name) {
        return plugin.models().apply(item, plugin.models().crateItem(name));
    }

    private boolean pack() { return plugin.models().crateItem("ms") != null; }

    private org.bukkit.inventory.ItemStack claimAll(Material m, String name, List<String> lore, boolean glow) {
        return ms(Items.icon(m, name, lore, glow), "ms_claim_all");
    }
}
