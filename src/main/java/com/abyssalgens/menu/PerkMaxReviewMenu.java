package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.perk.Perks;
import com.abyssalgens.perk.Perks.Rolled;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 30A Roll Max, step 2: shows the targets, the ticket balance and the current perk. Confirm & Roll spends one
 * ticket per roll (normal odds + Pity Luck) and stops on the first target or when the tickets run out.
 * Back keeps the picks, Cancel spends nothing.
 */
public final class PerkMaxReviewMenu extends Menu {

    private static final int MAX_LINES = 14;

    private final ToolMode mode;
    private boolean done;

    public PerkMaxReviewMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FFD740:#FF4081><bold>Roll Max</bold></gradient> <dark_gray>» <gray>Confirm"));
        this.mode = mode;
    }

    private Perks perks() { return plugin.perks(); }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Set<String> targets = perks().maxTargets(viewer.getUniqueId(), mode);
        Rolled current = perks().shared(data);
        boolean already = perks().matches(current, targets);
        long tickets = data.perkRolls();

        // ---- targets ----
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>STEP 2 OF 2 · CONFIRM");
        lore.add("");
        lore.add("<gray>The roll stops on any of these:");
        int shown = 0;
        for (Perks.Perk p : reversed(perks().perks(mode))) {
            List<Integer> tiers = PerkMaxMenu.tiersOf(targets, p);
            if (tiers.isEmpty()) continue;
            if (shown++ >= MAX_LINES) continue;
            lore.add("<dark_gray>• " + p.rarity().styled(p.name()) + " <gray>Tier <white>" + PerkMaxMenu.romans(tiers));
        }
        if (shown > MAX_LINES) lore.add("<dark_gray>  +" + (shown - MAX_LINES) + " more");
        double chance = perks().maxChance(mode, targets);
        lore.add("");
        lore.add("<gray>Chance per roll: <white>" + PerkMaxTierMenu.pct(chance));
        if (chance > 0) lore.add("<gray>Average rolls needed: <white>~" + Format.full(Math.max(1, Math.round(100 / chance))));
        set(13, Items.icon(Material.TARGET, "<gold><bold>YOUR TARGETS", lore, true));

        // ---- current perk ----
        List<String> cur = new ArrayList<>();
        cur.add("<dark_gray>CURRENT PERK");
        cur.add("");
        if (current == null) cur.add("<gray>No perk yet.");
        else {
            cur.add(perks().display(current));
            cur.addAll(perks().describe(current));
        }
        cur.add("");
        if (already) {
            cur.add("<green>✔ This is already one of your targets!");
            cur.add("<gray>Rolling would spend <white>0 <gray>tickets.");
        } else {
            cur.add("<gray>Each roll replaces your perk.");
            cur.add("<gray>If you run out of tickets before");
            cur.add("<gray>a target, your last roll stays.");
        }
        set(11, Items.icon(current == null ? Material.GRAY_DYE : Perks.dye(current.perk().rarity()), "<white><bold>YOUR PERK", cur, already));

        // ---- tickets ----
        set(15, Items.icon(Material.NAME_TAG, "<light_purple><bold>YOUR TICKETS", List.of(
                "<dark_gray>• <gray>Perk Tickets <dark_gray>» <white>" + Format.full(tickets),
                "<dark_gray>• <gray>Pity <dark_gray>» <green>" + data.perkPity() + " <dark_gray>/ <red>" + perks().pityRolls(),
                "",
                "<gray>1 ticket per roll. Unused tickets",
                "<gray>stay in your balance.")));

        // ---- buttons ----
        set(29, Items.icon(Material.ARROW, "<yellow><bold>◀ CHANGE PICKS", List.of("<gray>Go back and edit your targets.")), e -> {
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });
        boolean canRoll = !targets.isEmpty() && (already || tickets > 0);
        List<String> go = new ArrayList<>();
        if (targets.isEmpty()) go.add("<red>Pick at least one target first.");
        else if (already) go.add("<gray>You already have a target equipped.");
        else if (tickets <= 0) go.add("<red>You have no Perk Tickets.");
        else {
            go.add("<gray>Rolls up to <white>" + Format.full(tickets) + " <gray>times and");
            go.add("<gray>stops on the first target.");
            go.add("");
            go.add("<green>▶ Click to <bold>CONFIRM & ROLL");
        }
        set(31, Items.icon(canRoll ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
                (canRoll ? "<green>" : "<gray>") + "<bold>CONFIRM & ROLL", go, canRoll), e -> confirm());
        set(33, Items.icon(Material.RED_CONCRETE, "<red><bold>CANCEL", List.of("<gray>Nothing is spent.")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void confirm() {
        if (done) return;
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Set<String> targets = perks().maxTargets(viewer.getUniqueId(), mode);
        if (targets.isEmpty()) {
            deny();
            new PerkMaxMenu(plugin, viewer, mode).open();
            return;
        }
        String prefix = plugin.getConfig().getString("prefix", "");
        Perks.MaxResult result = perks().rollMax(data, mode, targets);
        if (result == null) return;
        if (result.alreadyHad()) {
            deny();
            viewer.sendMessage(Text.parse(prefix + "<gray>You already have " + perks().display(result.hit())
                    + " <gray>equipped - it's one of your targets. <white>No tickets were used."));
            redraw();
            return;
        }
        if (result.rolls() == 0) {
            deny();
            viewer.sendMessage(Text.parse(prefix + "<red>You have no Perk Tickets. <gray>Buy some in Perks."));
            redraw();
            return;
        }
        done = true;
        plugin.tools().refresh(viewer);
        String used = "<white>" + Format.full(result.rolls()) + " <gray>ticket" + (result.rolls() == 1 ? "" : "s");
        String left = "<white>" + Format.full(data.perkRolls()) + " <gray>left";
        if (result.hit() != null) {
            Rolled hit = result.hit();
            viewer.sendMessage(Text.parse(prefix + "<gold><bold>Roll Max!</bold> <gray>You rolled " + perks().display(hit)
                    + " <gray>after " + used + " (" + left + ")."));
            viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
            viewer.showTitle(net.kyori.adventure.title.Title.title(
                    Text.parse("<gold><bold>TARGET HIT!"), Text.parse(perks().display(hit)),
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(150),
                            java.time.Duration.ofMillis(1800), java.time.Duration.ofMillis(500))));
            if (perks().isTopRarity(hit.perk().rarity())) {
                Bukkit.broadcast(Text.parse("<white><player> <gray>rolled a " + perks().display(hit) + " <gray>perk!",
                        Text.ph("player", viewer.getName())));
            }
        } else {
            viewer.sendMessage(Text.parse(prefix + "<red>Out of tickets after " + used
                    + "<red>, no target rolled. <gray>Your perk is now " + perks().display(result.last()) + "<gray>."));
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        }
        PerkMenu menu = new PerkMenu(plugin, viewer, mode);
        menu.showRolled(result.hit() != null ? result.hit() : result.last());
        menu.open();
    }

    private static List<Perks.Perk> reversed(List<Perks.Perk> list) {
        List<Perks.Perk> out = new ArrayList<>(list);
        java.util.Collections.reverse(out);
        return out;
    }
}
