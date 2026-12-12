package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.tool.ToolUpgrades;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 30A Roll Max, step 1: pick the perks and tiers that stop the roll (any number). Click a perk to pick its tiers.
 * Next goes to the review screen; nothing is spent here.
 */
public final class PerkMaxMenu extends Menu {

    private static final int[] PERK_SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final ToolMode mode;

    public PerkMaxMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FFD740:#FF4081><bold>Roll Max</bold></gradient> <dark_gray>» <gray>Pick targets"));
        this.mode = mode;
    }

    private Perks perks() { return plugin.perks(); }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Set<String> targets = perks().maxTargets(viewer.getUniqueId(), mode);

        set(4, Items.icon(Material.TARGET, "<gold><bold>ROLL MAX", List.of(
                "<dark_gray>STEP 1 OF 2 · PICK TARGETS",
                "",
                "<gray>Rolls with your Perk Tickets until",
                "<gray>one of your <white>targets <gray>is rolled, or",
                "<gray>you run out of tickets.",
                "",
                "<gray>Click a perk to pick its <white>tiers<gray>.",
                "<gray>Pick as many as you like.")));

        List<Perks.Perk> list = new ArrayList<>(perks().perks(mode));
        java.util.Collections.reverse(list); // best rarity first
        for (int i = 0; i < list.size() && i < PERK_SLOTS.length; i++) {
            Perks.Perk p = list.get(i);
            List<Integer> tiers = tiersOf(targets, p);
            List<String> lore = new ArrayList<>();
            lore.add(p.rarity().styled(p.rarity().name()));
            lore.add(LINE);
            lore.add("<gray>Targets: " + (tiers.isEmpty() ? "<dark_gray>none" : "<green>" + romans(tiers)));
            lore.add("");
            lore.add("<yellow>▶ Click to pick tiers");
            ItemStack icon = Items.icon(Perks.dye(p.rarity()), p.rarity().styled("<bold>" + p.name() + "</bold>"), lore, !tiers.isEmpty());
            set(PERK_SLOTS[i], plugin.models().apply(icon, plugin.models().perk(p.id())), e -> {
                click();
                new PerkMaxTierMenu(plugin, viewer, mode, p).open();
            });
        }

        // ---- bottom row ----
        set(45, Items.icon(Material.ARROW, "<white>Back to Perks", List.of("<gray>Your picks are kept.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        set(47, Items.icon(Material.BUCKET, "<red><bold>CLEAR ALL", List.of("<gray>Remove every target.")), e -> {
            targets.clear();
            click();
            redraw();
        });
        set(48, Items.icon(Material.HEART_OF_THE_SEA, "<aqua><bold>RESET TO DEFAULT", List.of(
                "<gray>Back to the best perk at", "<gray>Tier <white>IV <gray>and <white>V<gray>.")), e -> {
            targets.clear();
            targets.addAll(perks().defaultMaxTargets(mode));
            click();
            redraw();
        });
        set(49, Items.icon(Material.NAME_TAG, "<light_purple><bold>YOUR TICKETS", List.of(
                "<dark_gray>• <gray>Perk Tickets <dark_gray>» <white>" + Format.full(data.perkRolls()),
                "<dark_gray>• <gray>Targets picked <dark_gray>» <white>" + targets.size())));
        set(51, Items.icon(Material.BARRIER, "<red>Cancel", List.of("<gray>Nothing is spent.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        boolean any = !targets.isEmpty();
        set(53, Items.icon(any ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE, any ? "<green><bold>NEXT ▶" : "<gray><bold>NEXT ▶",
                any ? List.of("<gray>Check your targets and tickets", "<gray>before anything is spent.", "", "<green>▶ Click to review")
                        : List.of("<red>Pick at least one target first.")), e -> {
            if (perks().maxTargets(viewer.getUniqueId(), mode).isEmpty()) {
                deny();
                return;
            }
            click();
            new PerkMaxReviewMenu(plugin, viewer, mode).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    static List<Integer> tiersOf(Set<String> targets, Perks.Perk p) {
        List<Integer> out = new ArrayList<>();
        for (int t = 1; t <= Perks.TIERS; t++) if (targets.contains(p.id() + ":" + t)) out.add(t);
        return out;
    }

    static String romans(List<Integer> tiers) {
        List<String> s = new ArrayList<>();
        for (int t : tiers) s.add(ToolUpgrades.roman(t));
        return String.join(", ", s);
    }
}
