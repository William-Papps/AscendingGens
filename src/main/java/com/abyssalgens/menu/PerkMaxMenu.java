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

    private final ToolMode mode;

    public PerkMaxMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 5, Text.parse("Roll Max: pick targets"));
        this.mode = mode;
    }

    private Perks perks() { return plugin.perks(); }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Set<String> targets = perks().maxTargets(viewer.getUniqueId(), mode);

        set(4, plugin.models().apply(Items.icon(Material.TARGET, "<gold><bold>Roll Max", List.of(
                "<gray>Pick the perks and tiers you want. Next,",
                "<gray>it rolls until you get one of them or",
                "<gray>run out of tickets.",
                "",
                "<gray>Tickets: <white>" + Format.full(data.perkRolls()),
                "<gray>Targets picked: <white>" + targets.size())), plugin.models().guiIcon("roll_max")));

        List<Perks.Perk> list = new ArrayList<>(perks().perks(mode));
        java.util.Collections.reverse(list); // best rarity first
        for (int i = 0; i < list.size() && i < PERK_SLOTS.length; i++) {
            Perks.Perk p = list.get(i);
            List<Integer> tiers = tiersOf(targets, p);
            List<String> lore = new ArrayList<>();
            lore.add(p.rarity().styled(p.rarity().name()));
            lore.add("");
            lore.add(tiers.isEmpty() ? "<gray>Not a target" : "<green>✔ Target: <white>Tier " + romans(tiers));
            lore.add("");
            lore.add("<yellow>Click <gray>to pick tiers");
            // the glint marks the perks you picked
            ItemStack icon = Items.icon(Perks.dye(p.rarity()), p.rarity().styled("<bold>" + p.name() + "</bold>"), lore, !tiers.isEmpty());
            set(PERK_SLOTS[i], plugin.models().apply(icon, plugin.models().perk(p.id())), e -> {
                click();
                new PerkMaxTierMenu(plugin, viewer, mode, p).open();
            });
        }

        // ---- bottom row ----
        set(36, Items.icon(Material.ARROW, "<white>Back to Perks", List.of("<gray>Your picks are kept.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        set(39, Items.icon(Material.BUCKET, "<white><bold>Clear all", List.of("<gray>Remove every target.", "", "<yellow>Click <gray>to clear")), e -> {
            targets.clear();
            click();
            redraw();
        });
        set(41, Items.icon(Material.WATER_BUCKET, "<white><bold>Suggested picks", List.of(
                "<gray>Only the best perk, at Tier <white>IV <gray>and <white>V<gray>.", "", "<yellow>Click <gray>to use these")), e -> {
            targets.clear();
            targets.addAll(perks().defaultMaxTargets(mode));
            click();
            redraw();
        });
        boolean any = !targets.isEmpty();
        set(44, Items.icon(any ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE, any ? "<green><bold>Next" : "<gray><bold>Next",
                any ? List.of("<gray>Check everything before tickets are used.", "", "<yellow>Click <gray>to go on")
                        : List.of("<red>✘ Pick a target first")), e -> {
            if (perks().maxTargets(viewer.getUniqueId(), mode).isEmpty()) {
                deny();
                return;
            }
            click();
            new PerkMaxReviewMenu(plugin, viewer, mode).open();
        });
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
