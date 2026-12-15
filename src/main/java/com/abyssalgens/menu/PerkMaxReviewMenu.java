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
 * Back keeps the picks and spends nothing.
 */
public final class PerkMaxReviewMenu extends Menu {

    private static final int MAX_LINES = 14;

    private final ToolMode mode;
    private boolean done;

    public PerkMaxReviewMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 3, Text.parse("Roll Max: ready?"));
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
        lore.add("<gray>It stops at the first of these:");
        int shown = 0;
        for (Perks.Perk p : reversed(perks().perks(mode))) {
            List<Integer> tiers = PerkMaxMenu.tiersOf(targets, p);
            if (tiers.isEmpty()) continue;
            if (shown++ >= MAX_LINES) continue;
            lore.add(" " + p.rarity().styled(p.name()) + " <gray>Tier <white>" + PerkMaxMenu.romans(tiers));
        }
        if (shown > MAX_LINES) lore.add("<gray> and " + (shown - MAX_LINES) + " more");
        double chance = perks().maxChance(mode, targets);
        lore.add("");
        lore.add("<gray>Chance per roll: <white>" + PerkMaxTierMenu.pct(chance));
        if (chance > 0) lore.add("<gray>That is about <white>" + Format.full(Math.max(1, Math.round(100 / chance))) + " <gray>rolls.");
        lore.add("");
        lore.add("<yellow>Click <gray>to change them");
        set(11, plugin.models().apply(Items.icon(Material.TARGET, "<gold><bold>Your targets", lore), plugin.models().guiIcon("roll_max")), e -> {
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });

        // ---- current perk ----
        if (current == null) set(13, Items.icon(Material.GRAY_DYE, "<white><bold>No perk yet", List.of()));
        else set(13, PerkMenu.icon(plugin, current, already
                ? List.of("", "<green>✔ Your perk is already a target.")
                : perks().saved(data) != null
                ? List.of("", "<gray>Your perk is locked: you keep the better one.", "<gray>Each roll also uses 1 Save Perk.")
                : List.of("", "<gray>Your perk. Each roll replaces it. With no", "<gray>target rolled, you keep the last roll.")));

        // ---- roll ----
        boolean canRoll = !targets.isEmpty() && !already && perks().rollBlocked(data) == null;
        List<String> go = new ArrayList<>();
        go.add("<gray>1 ticket per roll. It stops at the first");
        go.add("<gray>target and you keep the tickets left over.");
        go.add("");
        go.add("<gray>Tickets: " + (tickets > 0 ? "<white>" : "<red>") + Format.full(tickets));
        if (perks().saved(data) != null) go.add("<gray>Save Perks: " + (data.perkSaves() > 0 ? "<white>" : "<red>") + Format.full(data.perkSaves()));
        if (perks().pityRarity() != null) go.add("<gray>Pity: <white>" + data.perkPity() + "<dark_gray>/" + perks().pityRolls());
        go.add("");
        go.add(targets.isEmpty() ? "<red>✘ Pick a target first" : already ? "<red>✘ You already have a target"
                : tickets <= 0 ? "<red>✘ No Perk Tickets" : !canRoll ? "<red>✘ No Save Perks" : "<yellow>Click <gray>to roll");
        set(15, Items.icon(canRoll ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
                (canRoll ? "<green>" : "<gray>") + "<bold>Start rolling", go), e -> confirm());
        set(18, Items.icon(Material.ARROW, "<white>Back to targets", List.of("<gray>Nothing is spent.")), e -> {
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });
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
