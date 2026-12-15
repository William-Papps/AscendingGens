package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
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
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Tool Perks. Top: your perk (one for every tool). Middle: lock it with a Save Perk, Roll (uses 1 Perk Ticket and
 * replaces your perk at once) and Roll Max; the same row is the spinning reel during a roll. Below: Perk Tickets and
 * Save Perks to buy. Bottom row: the perk index, confirmations and the roll animation switch.
 */
public final class PerkMenu extends Menu {

    private static final int PERK = 4, LOCK = 11, ROLL = 13, ROLL_MAX = 15;
    private static final int[] REEL = {10, 11, 12, 13, 14, 15, 16};
    private static final int CENTER = 13, POINTER = 22;
    private static final int[] TICKET_SHOP = {19, 20, 21}, SAVE_SHOP = {23, 24};

    private final ToolMode mode;
    private boolean rolling;
    private Rolled lastRolled;

    public PerkMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        // v11: one perk list for every tool, so the menu is just "Perks"
        super(plugin, viewer, 4, Text.parse("Perks"));
        this.mode = mode;
    }

    private Perks perks() { return plugin.perks(); }

    /** 30A: the last roll, named on the Roll button (after a Roll Max). */
    public void showRolled(Rolled r) { this.lastRolled = r; }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Rolled current = perks().equipped(data, mode);
        drawPerk(data, current);
        drawLock(data, current);
        drawRoll(data);
        drawRollMax(data);
        drawTickets(data);
        drawSaves(data);
        drawButtons(data);
    }

    // ------------------------------------------------------------------ top: your perk

    private void drawPerk(PlayerData data, Rolled current) {
        if (current == null) {
            set(PERK, Items.icon(Material.GRAY_DYE, "<white><bold>No perk yet", List.of("<gray>Roll one with a Perk Ticket.")));
            return;
        }
        List<String> lore = new ArrayList<>();
        lore.add("");
        lore.add("<gray>Your perk. It works on every tool.");
        if (perks().saved(data) != null) lore.add("<gold>Locked: <gray>a roll can't make you lose it.");
        set(PERK, perkIcon(current, lore));
    }

    // ------------------------------------------------------------------ middle: lock, roll, roll max

    private void drawLock(PlayerData data, Rolled current) {
        boolean locked = perks().saved(data) != null;
        List<String> lore = new ArrayList<>();
        if (locked) {
            lore.add("<gray>Each roll also uses 1 Save Perk, and");
            lore.add("<gray>you keep the better perk.");
        } else {
            lore.add("<gray>Uses 1 Save Perk. While your perk is locked,");
            lore.add("<gray>each roll uses 1 more and you keep the");
            lore.add("<gray>better perk.");
        }
        lore.add("");
        lore.add("<gray>Save Perks: " + count(data.perkSaves()));
        lore.add("");
        lore.add(locked ? "<yellow>Right-click <gray>to unlock (the Save Perk is used up)"
                : current == null ? "<red>✘ Roll a perk first"
                : data.perkSaves() <= 0 ? "<red>✘ No Save Perks <gray>(buy some below)"
                : "<yellow>Click <gray>to lock");
        set(LOCK, Items.icon(locked ? Material.ENDER_EYE : Material.ENDER_PEARL,
                locked ? "<gold><bold>Perk locked" : "<white><bold>Lock your perk", lore), e -> {
            if (rolling) return;
            if (perks().saved(data) != null) {
                if (!e.isRightClick()) return;
                perks().unlock(data);
                click();
                Text.send(plugin, viewer, "<gray>Your perk is unlocked. Rolls replace it again.");
                redraw();
                return;
            }
            if (!perks().lock(data)) { deny(); return; }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.6f);
            Text.send(plugin, viewer, "<gray>Locked " + perks().display(perks().saved(data)) + "<gray>. It can't be lost while it's locked.");
            redraw();
        });
    }

    private void drawRoll(PlayerData data) {
        boolean locked = perks().saved(data) != null;
        boolean can = perks().rollBlocked(data) == null;
        Perks.Rarity pity = perks().pityRarity();
        List<String> lore = new ArrayList<>();
        lore.add(locked ? "<gray>Uses 1 Perk Ticket and 1 Save Perk." : "<gray>Uses 1 Perk Ticket.");
        lore.add(locked ? "<gray>You keep the better perk." : "<gray>The new perk replaces yours.");
        lore.add("");
        lore.add("<gray>Tickets: " + count(data.perkRolls()));
        if (locked) lore.add("<gray>Save Perks: " + count(data.perkSaves()));
        if (pity != null) {
            lore.add(perks().pityReady(data) ? "<green>This roll is " + pity.styled(pity.name()) + " <green>or better!"
                    : "<gray>Pity: <white>" + data.perkPity() + "<dark_gray>/" + perks().pityRolls()
                            + " <gray>to a guaranteed " + pity.styled(pity.name()));
        }
        if (lastRolled != null) lore.add("<gray>Last roll: " + perks().display(lastRolled));
        lore.add("");
        lore.add(can ? "<yellow>Click <gray>to roll"
                : data.perkRolls() <= 0 ? "<red>✘ No tickets <gray>(buy some below)" : "<red>✘ No Save Perks <gray>(buy some below)");
        ItemStack ticket = Items.icon(Material.NAME_TAG, "<light_purple><bold>Roll a perk", lore);
        plugin.models().apply(ticket, plugin.models().perkUi("ticket_gold"));   // gold = roll, purple = buy
        ticket.setAmount(Math.max(1, Math.min(64, data.perkRolls())));
        set(ROLL, ticket, e -> tryRoll());
    }

    /** 30A: pick targets, then roll until one hits. */
    private void drawRollMax(PlayerData data) {
        set(ROLL_MAX, plugin.models().apply(Items.icon(Material.TARGET, "<gold><bold>Roll Max", List.of(
                "<gray>Pick the perks you want, then roll",
                "<gray>until you get one or run out of tickets.",
                "",
                "<gray>Tickets: " + count(data.perkRolls()),
                "<gray>Targets picked: <white>" + perks().maxTargets(viewer.getUniqueId(), mode).size(),
                "",
                "<yellow>Click <gray>to pick targets")), plugin.models().guiIcon("roll_max")), e -> {
            if (rolling) return;
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });
    }

    private static String count(long n) {
        return (n > 0 ? "<white>" : "<red>") + Format.full(n);
    }

    // ------------------------------------------------------------------ the shop

    private void drawTickets(PlayerData data) {
        List<Perks.Pack> packs = perks().packs();
        long single = packs.isEmpty() ? 0 : packs.get(0).credits() / Math.max(1, packs.get(0).rolls());
        for (int i = 0; i < packs.size() && i < TICKET_SHOP.length; i++) {
            Perks.Pack pack = packs.get(i);
            long saved = single * pack.rolls() - pack.credits();
            ItemStack icon = offer(data, Material.PAPER, "<light_purple><bold>" + pack.rolls() + " Perk Ticket" + (pack.rolls() == 1 ? "" : "s"),
                    "<gray>1 ticket = 1 roll.", data.perkRolls(), pack.credits(), saved, pack.rolls());
            plugin.models().apply(icon, plugin.models().perkUi("ticket"));
            set(TICKET_SHOP[i], icon, e -> buy(() -> perks().buyPack(data, pack), pack.credits(), 1.2f));
        }
    }

    private void drawSaves(PlayerData data) {
        List<Perks.SavePack> packs = perks().savePacks();
        for (int i = 0; i < packs.size() && i < SAVE_SHOP.length; i++) {
            Perks.SavePack pack = packs.get(i);
            set(SAVE_SHOP[i], offer(data, Material.ENDER_EYE, "<gold><bold>" + pack.saves() + " Save Perk" + (pack.saves() == 1 ? "" : "s"),
                    "<gray>Lock your perk so a roll can't lose it.", data.perkSaves(), pack.credits(), 0, pack.saves()),
                    e -> buy(() -> perks().buySaves(data, pack), pack.credits(), 1.4f));
        }
    }

    private static ItemStack offer(PlayerData data, Material material, String name, String about, long owned, long price, long saved, int amount) {
        List<String> lore = new ArrayList<>();
        lore.add(about);
        lore.add("");
        lore.add("<gray>You own: <white>" + Format.full(owned));
        lore.add("<gray>Cost: <#FFD54F>✦ " + Format.full(price) + " Celestial Jade" + (saved > 0 ? " <green>(saves " + Format.full(saved) + ")" : ""));
        lore.add("<gray>You have: <#FFD54F>✦ " + Format.compact(data.get(Currency.CREDITS)));
        lore.add("");
        lore.add(data.has(Currency.CREDITS, price) ? "<yellow>Click <gray>to buy" : "<red>✘ Not enough Celestial Jade");
        ItemStack icon = Items.icon(material, name, lore);
        icon.setAmount(Math.max(1, Math.min(64, amount)));
        return icon;
    }

    private void buy(BooleanSupplier purchase, long price, float pitch) {
        if (rolling) return;
        if (!purchase.getAsBoolean()) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#FFD54F>✦<c> Celestial Jade</#FFD54F>. Get Celestial Jade in <white>/store<red>.",
                    Text.ph("c", Format.full(price)));
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, pitch);
        redraw();
    }

    // ------------------------------------------------------------------ bottom row

    private void drawButtons(PlayerData data) {
        set(27, Items.icon(Material.ARROW, "<white>Back to Enchants", List.of()), e -> {
            if (rolling) return;
            click();
            new EnchantMenu(plugin, viewer, mode).open();
        });
        set(30, Items.icon(Material.BOOK, "<aqua><bold>Perk Index", List.of(
                "<gray>Every perk, what it gives and its chance.",
                "",
                "<gray>Your rolls so far: <white>" + Format.full(data.perkTotalRolls()),
                "",
                "<yellow>Click <gray>to open")), e -> {
            if (rolling) return;
            click();
            new PerkIndexMenu(plugin, viewer, mode).open();
        });
        set(31, plugin.models().apply(Items.icon(Material.COMPASS, "<yellow><bold>Confirmations", List.of(
                "<gray>Which perks ask \"are you sure?\"",
                "<gray>before a roll replaces them.",
                "",
                "<yellow>Click <gray>to open")), plugin.models().guiIcon("confirm")), e -> {
            if (rolling) return;
            click();
            new PerkConfirmMenu(plugin, viewer, mode).open();
        });
        boolean anim = data.perkAnimation();
        set(32, plugin.models().apply(Items.icon(anim ? Material.CLOCK : Material.BARRIER,
                "<white><bold>Roll animation: " + (anim ? "<green>ON" : "<red>OFF"),
                List.of("<gray>Turn it off to see results at once.", "", "<yellow>Click <gray>to turn it " + (anim ? "off" : "on"))),
                plugin.models().guiIcon(anim ? "anim_on" : "anim_off")), e -> {
            if (rolling) return;
            data.perkAnimation(!data.perkAnimation());
            click();
            redraw();
        });
    }

    // ------------------------------------------------------------------ rolling

    private void tryRoll() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || rolling) return;
        String blocked = perks().rollBlocked(data);
        if (blocked != null) {
            deny();
            Text.send(plugin, viewer, blocked);
            return;
        }
        Rolled current = perks().equipped(data, mode);
        // a locked perk can't be lost, so there's nothing to confirm
        if (current != null && perks().saved(data) == null && perks().confirms(data, current.perk().rarity())) {
            click();
            new PerkRollConfirmMenu(plugin, viewer, mode, current).open();
            return;
        }
        roll();
    }

    /** Rolls without asking (called by tryRoll and by the "are you sure" screen). */
    void roll() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || rolling) return;
        Rolled result = perks().useTicket(data, mode);
        if (result == null) {
            deny();
            return;
        }
        // the perk is equipped right away, so closing the menu mid-spin loses nothing
        plugin.tools().refresh(viewer);
        if (!data.perkAnimation()) {
            finish(result);
            return;
        }
        rolling = true;
        int steps = 34;
        List<Rolled> strip = new ArrayList<>();
        for (int i = 0; i < steps + REEL.length; i++) strip.add(perks().randomShown(mode));
        strip.set(steps + REEL.length / 2, result);
        // an arrow under the slot where the reel stops
        set(POINTER, plugin.models().apply(Items.icon(Material.SPECTRAL_ARROW, "<gold><bold>▲", List.of()),
                plugin.models().perkUi("pointer_up")));
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.6f, 1.4f);
        spin(strip, 0, steps, result);
    }

    // ------------------------------------------------------------------ the roll show

    private void spin(List<Rolled> strip, int step, int steps, Rolled result) {
        if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
            rolling = false;
            return;
        }
        for (int i = 0; i < REEL.length; i++) {
            set(REEL[i], perkIcon(strip.get(step + 1 + i), List.of()));
        }
        int left = steps - step;
        float pitch = 0.6f + 1.2f * step / (float) steps;
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, pitch);
        if (left <= 6) viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.25f, pitch);
        if (step + 1 >= steps) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> land(result), 8L);
            return;
        }
        // fast at first, then the reel slows down and clicks into place
        long delay = left > 18 ? 1 : left > 11 ? 2 : left > 6 ? 3 : left > 3 ? 5 : 8;
        Bukkit.getScheduler().runTaskLater(plugin, () -> spin(strip, step + 1, steps, result), delay);
    }

    /** the result lands: the other perks go away; better rarities stay on show for longer */
    private void land(Rolled result) {
        if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
            rolling = false;
            finish(result);
            return;
        }
        for (int slot : REEL) if (slot != CENTER) set(slot, null);
        set(CENTER, perkIcon(result, List.of("", "<gold>You rolled this perk!")));
        showOff(result);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            rolling = false;
            finish(result);
        }, 25L + 12L * Math.max(0, result.perk().rarity().index() - 2));
    }

    /** sounds, a title and particles for the good ones */
    private void showOff(Rolled result) {
        int rarity = result.perk().rarity().index();
        var loc = viewer.getLocation().add(0, 1, 0);
        viewer.playSound(loc, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 0.8f + rarity * 0.12f);
        if (rarity >= 2) viewer.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.2f);
        if (rarity >= 3) {
            viewer.showTitle(net.kyori.adventure.title.Title.title(
                    Text.parse(result.perk().rarity().styled("<bold>" + result.perk().rarity().name().toUpperCase(java.util.Locale.ROOT) + " PERK!")),
                    Text.parse(perks().display(result)),
                    net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(150), java.time.Duration.ofMillis(1600), java.time.Duration.ofMillis(500))));
            viewer.spawnParticle(org.bukkit.Particle.TOTEM_OF_UNDYING, loc, 40 + rarity * 15, 0.6, 0.8, 0.6, 0.35);
        }
        if (rarity >= 4) {
            viewer.playSound(loc, Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.1f);
            viewer.spawnParticle(org.bukkit.Particle.FIREWORK, loc, 60, 0.5, 0.8, 0.5, 0.15);
        }
        if (rarity >= 5) viewer.playSound(loc, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.35f, 1.6f);
    }

    private void finish(Rolled result) {
        lastRolled = result;
        int rarity = result.perk().rarity().index();
        PlayerData pd = plugin.data().get(viewer.getUniqueId());
        if (pd == null || !pd.perkAnimation()) {
            viewer.playSound(viewer.getLocation(), rarity >= 4 ? Sound.UI_TOAST_CHALLENGE_COMPLETE
                    : rarity >= 2 ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.1f);
        }
        Rolled kept = pd == null ? null : perks().saved(pd);
        viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>You rolled " + perks().display(result) + "<gray>!"
                + (kept != null && !kept.key().equals(result.key()) ? " <dark_gray>(kept your locked " + perks().display(kept) + "<dark_gray>)" : "")));
        if (perks().isTopRarity(result.perk().rarity())) { // 16A: only the best perk (tiers I-V) is announced
            Bukkit.broadcast(Text.parse("<white><player> <gray>rolled a " + perks().display(result) + " <gray>perk!",
                    Text.ph("player", viewer.getName())));
        }
        if (viewer.getOpenInventory().getTopInventory().getHolder() == this) redraw();
    }

    private ItemStack perkIcon(Rolled r, List<String> more) {
        return icon(plugin, r, more);
    }

    /** A rolled perk: its item and name, rarity and tier, what it gives, then the extra lines. */
    static ItemStack icon(AbyssalGens plugin, Rolled r, List<String> more) {
        Perks.Rarity rarity = r.perk().rarity();
        List<String> lore = new ArrayList<>();
        lore.add(rarity.styled(rarity.name()) + " <dark_gray>· " + Perks.tierTag(r.tier()) + " <gray>Tier "
                + com.abyssalgens.tool.ToolUpgrades.roman(r.tier()));
        lore.add("");
        lore.addAll(plugin.perks().describe(r));
        lore.addAll(more);
        ItemStack item = Items.icon(Perks.dye(rarity), rarity.styled("<bold>" + r.perk().name() + "</bold>"), lore);
        return plugin.models().apply(item, plugin.models().perk(r.perk().id()));
    }
}
