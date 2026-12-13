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

/**
 * Tool Perks (like the video): Pity Luck on top, a spinning reel, the Perk Index, your tool with its
 * perk (click to switch tool), Roll a Perk (uses 1 Perk Ticket and replaces your perk at once),
 * Confirmations, the ticket shop and the animation toggle.
 */
public final class PerkMenu extends Menu {

    private static final int[] REEL = {10, 11, 12, 13, 14, 15, 16};
    private static final int CENTER = 13;
    private static final int[] SHOP = {39, 40, 41};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final ToolMode mode;
    private boolean rolling;
    private Rolled lastRolled;

    public PerkMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        // v11: one perk list for every tool, so the menu is just "Perks"
        super(plugin, viewer, 5, plugin.models().gui().title("perks", "Perks"),
                Text.parse("<gradient:#B388FF:#5EE6B0><bold>Perks</bold></gradient>"));
        this.mode = mode;
    }

    private Perks perks() { return plugin.perks(); }

    /** 30A: show this roll in the middle of the reel (after a Roll Max). */
    public void showRolled(Rolled r) { this.lastRolled = r; }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Rolled current = perks().equipped(data, mode);

        // ---- Pity Luck ----
        Perks.Rarity pity = perks().pityRarity();
        if (pity != null) {
            // 44: a gauge with 8 lights that fill up as the pity count climbs
            int lit = Math.max(0, Math.min(8, data.perkPity() * 8 / Math.max(1, perks().pityRolls())));
            String gauge = plugin.models().guiIcon(perks().pityReady(data) ? "pity_ready" : "pity_" + lit);
            set(PITY_SLOT, gui(Items.icon(Material.EXPERIENCE_BOTTLE, "<light_purple><bold>PITY LUCK", List.of(
                    "<dark_gray>PERKS",
                    "",
                    "<gray>After <white>" + perks().pityRolls() + " <gray>rolls without a",
                    pity.styled(pity.name()) + " <gray>perk (or better), the",
                    "<gray>next one is <green>guaranteed<gray>!",
                    "",
                    "<dark_gray>• <gray>Total Rolls <dark_gray>» <white>" + Format.full(data.perkTotalRolls()),
                    "<dark_gray>• <gray>Pity <dark_gray>» <green>" + data.perkPity() + " <dark_gray>/ <red>" + perks().pityRolls()),
                    perks().pityReady(data)), gauge));
        }

        // ---- Save Perks: the locked perk on top (right-click = unlock), or lock the current one ----
        drawSaved(data, current);

        // ---- reel (idle: your last roll in the middle) ----
        for (int slot : REEL) {
            if (slot == CENTER && lastRolled != null) set(slot, perkIcon(lastRolled, "<gold><bold>JUST ROLLED", true));
            else set(slot, pane(Material.GRAY_STAINED_GLASS_PANE));
        }

        // ---- Perk Index ----
        set(20, gui(Items.icon(Material.BOOK, "<aqua><bold>PERK INDEX", List.of(
                "<dark_gray>PERKS",
                "",
                "<gray>Every perk, what each",
                "<gray>tier <white>I-V <gray>gives and its chance.",
                "",
                "<aqua>▶ Click to <bold>OPEN"), false), plugin.models().guiIcon("perk_index")), e -> {
            if (rolling) return;
            click();
            new PerkIndexMenu(plugin, viewer, mode).open();
        });

        // ---- your current perk (the same on every tool) ----
        List<String> toolLore = new ArrayList<>();
        toolLore.add("<dark_gray>CURRENT PERK");
        toolLore.add("");
        toolLore.add("<gray>Your perk works on <white>every tool<gray>.");
        toolLore.add("");
        if (current == null) {
            toolLore.add("<gray>No perk yet - roll one!");
        } else {
            toolLore.add(perks().display(current));
            toolLore.add(current.perk().rarity().styled(current.perk().rarity().name()) + " <dark_gray>· <gray>Tier <white>"
                    + com.abyssalgens.tool.ToolUpgrades.roman(current.tier()));
            toolLore.addAll(perks().describe(current));
        }
        set(22, plugin.tools().skinIcon(plugin.toolUpgrades().worn(data, mode),
                "<white><bold>YOUR PERK", toolLore, current != null));

        // ---- Roll a Perk ----
        boolean locked = perks().saved(data) != null;
        boolean has = perks().rollBlocked(data) == null;
        List<String> rollLore = new ArrayList<>();
        rollLore.add("<dark_gray>PERKS");
        rollLore.add("");
        if (locked) {
            rollLore.add("<gray>Uses <white>1 Perk Ticket <gray>+ <white>1 Save Perk<gray>.");
            rollLore.add("<gray>Your perk is locked: you keep");
            rollLore.add("<gray>whichever perk is <green>better<gray>!");
        } else {
            rollLore.add("<gray>Uses <white>1 Perk Ticket<gray>. You have <white>one");
            rollLore.add("<gray>perk for all tools: it is replaced at once!");
        }
        rollLore.add("");
        rollLore.add("<dark_gray>• <gray>Current <dark_gray>» " + (current == null ? "<dark_gray>None" : perks().display(current)));
        rollLore.add("<dark_gray>• <gray>Tickets <dark_gray>» <white>" + Format.full(data.perkRolls()));
        if (locked) rollLore.add("<dark_gray>• <gray>Save Perks <dark_gray>» <white>" + Format.full(data.perkSaves()));
        if (perks().pityReady(data) && pity != null) rollLore.add("<dark_gray>• " + pity.styled("Pity: next roll is " + pity.name() + "+!"));
        rollLore.add("");
        rollLore.add(has ? "<light_purple>▶ Click to <bold>ROLL" : data.perkRolls() <= 0 ? "<red>▶ No tickets - buy some below"
                : "<red>▶ No Save Perks - buy some below");
        ItemStack ticket = Items.icon(has ? Material.NAME_TAG : Material.PAPER, "<light_purple><bold>ROLL A PERK", rollLore, has);
        plugin.models().apply(ticket, plugin.models().perkUi(has ? "roll" : "ticket"));   // 19B: the slot-machine lever
        ticket.setAmount(Math.max(1, Math.min(64, data.perkRolls())));
        set(24, ticket, e -> tryRoll());

        // ---- 30A: Roll Max (pick targets, then roll until one hits) ----
        set(33, gui(Items.icon(Material.TARGET, "<gradient:#FFD740:#FF4081><bold>ROLL MAX</bold></gradient>", List.of(
                "<dark_gray>PERKS",
                "",
                "<gray>Pick the perks and tiers you want,",
                "<gray>then roll with your tickets until",
                "<gray>you get one (or run out).",
                "",
                "<dark_gray>• <gray>Targets <dark_gray>» <white>" + perks().maxTargets(viewer.getUniqueId(), mode).size(),
                "<dark_gray>• <gray>Tickets <dark_gray>» <white>" + Format.full(data.perkRolls()),
                "",
                "<gold>▶ Click to pick targets"), true), plugin.models().guiIcon("roll_max")), e -> {
            if (rolling) return;
            click();
            new PerkMaxMenu(plugin, viewer, mode).open();
        });

        // ---- Confirmations ----
        set(31, gui(Items.icon(Material.COMPASS, "<yellow><bold>CONFIRMATIONS", List.of(
                "<dark_gray>PERKS",
                "",
                "<gray>Pick which rarities ask",
                "<gray>\"are you sure?\" before a roll",
                "<gray>replaces them.",
                "",
                "<yellow>▶ Click to <bold>OPEN"), false), plugin.models().guiIcon("confirm")), e -> {
            if (rolling) return;
            click();
            new PerkConfirmMenu(plugin, viewer, mode).open();
        });

        // ---- bottom: back, ticket shop, animation ----
        set(36, gui(Items.icon(Material.ARROW, "<white>Back to the Omnitool", List.of()), plugin.models().crateItem("menu_prev")), e -> {
            if (rolling) return;
            click();
            new EnchantMenu(plugin, viewer, mode).open();
        });
        shop(data);
        saveShop(data);
        set(44, gui(Items.icon(data.perkAnimation() ? Material.CLOCK : Material.BARRIER,
                data.perkAnimation() ? "<green>Roll animation: ON" : "<red>Roll animation: OFF",
                List.of("<gray>Turn off to see results instantly.", "", "<yellow>▶ Click to toggle")),
                plugin.models().guiIcon(data.perkAnimation() ? "anim_on" : "anim_off")), e -> {
            if (rolling) return;
            data.perkAnimation(!data.perkAnimation());
            click();
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    /** Slot 4 (top middle): the locked perk, or a button that locks your current one with a Save Perk. */
    private void drawSaved(PlayerData data, Rolled current) {
        Rolled saved = perks().saved(data);
        if (saved != null) {
            ItemStack icon = perkIcon(saved, "<gold><bold>🔒 LOCKED PERK", true);
            icon.editMeta(m -> {
                List<net.kyori.adventure.text.Component> lore = new ArrayList<>(m.lore() == null ? List.of() : m.lore());
                for (String s : List.of(LINE, "<gray>Every roll now costs <white>1 Ticket <gray>+ <white>1 Save Perk",
                        "<gray>and you keep whichever perk is <green>better<gray>.",
                        "<dark_gray>• <gray>Save Perks <dark_gray>» <white>" + Format.full(data.perkSaves()),
                        "", "<red>▶ Right-click to unlock <gray>(free)")) lore.add(Text.parse("<!italic>" + s));
                m.lore(lore);
            });
            set(4, icon, e -> {
                if (rolling || !e.isRightClick()) return;
                perks().unlock(data);
                click();
                Text.send(plugin, viewer, "<gray>Your perk is unlocked. Rolls replace it again.");
                redraw();
            });
            return;
        }
        boolean can = current != null && data.perkSaves() > 0;
        set(4, Items.icon(Material.ENDER_EYE, "<gold><bold>SAVE PERK", List.of(
                "<dark_gray>PERKS",
                "",
                "<gray>Use <white>1 Save Perk <gray>to lock your",
                "<gray>current perk up here. While it's locked,",
                "<gray>every roll costs <white>1 Ticket <gray>+ <white>1 Save Perk",
                "<gray>and you keep whichever is <green>better<gray>.",
                "",
                "<dark_gray>• <gray>Current <dark_gray>» " + (current == null ? "<dark_gray>None" : perks().display(current)),
                "<dark_gray>• <gray>Save Perks <dark_gray>» <white>" + Format.full(data.perkSaves()),
                "",
                current == null ? "<red>▶ Roll a perk first" : can ? "<gold>▶ Click to <bold>LOCK" : "<red>▶ No Save Perks - buy some below"),
                can), e -> {
            if (rolling) return;
            if (!perks().lock(data)) { deny(); return; }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.6f);
            Text.send(plugin, viewer, "<gray>Locked " + perks().display(perks().saved(data)) + "<gray>. It can't be lost while it's locked.");
            redraw();
        });
    }

    private static final int PITY_SLOT = 29;
    private static final int[] SAVE_SHOP = {42, 43};

    private void saveShop(PlayerData data) {
        List<Perks.SavePack> packs = perks().savePacks();
        for (int i = 0; i < packs.size() && i < SAVE_SHOP.length; i++) {
            Perks.SavePack pack = packs.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>SAVE PERKS");
            lore.add("");
            lore.add("<gray>Lock your perk, then roll without");
            lore.add("<gray>ever losing it (1 per roll).");
            lore.add("");
            lore.add("<dark_gray>• <gray>Price <dark_gray>» <#FFD54F>✦" + Format.full(pack.credits()) + " Celestial Jade");
            lore.add("<dark_gray>• <gray>You have <dark_gray>» <white>" + Format.full(data.perkSaves()));
            lore.add("<dark_gray>• <gray>Your Celestial Jade <dark_gray>» <#FFD54F>✦" + Format.compact(data.get(Currency.CREDITS)));
            lore.add("");
            lore.add(data.has(Currency.CREDITS, pack.credits()) ? "<gold>▶ Click to <bold>BUY" : "<red>▶ Not enough Celestial Jade");
            ItemStack icon = Items.icon(Material.ENDER_EYE, "<gold><bold>" + pack.saves() + "X SAVE PERK" + (pack.saves() == 1 ? "" : "S"),
                    lore, i == packs.size() - 1);
            icon.setAmount(Math.max(1, Math.min(64, pack.saves())));
            set(SAVE_SHOP[i], icon, e -> {
                if (rolling) return;
                if (!perks().buySaves(data, pack)) {
                    deny();
                    Text.send(plugin, viewer, "<red>You need <#FFD54F>✦<c> Celestial Jade</#FFD54F>. Get Celestial Jade in <white>/store<red>.",
                            Text.ph("c", Format.full(pack.credits())));
                    return;
                }
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.4f);
                redraw();
            });
        }
    }

    private void shop(PlayerData data) {
        List<Perks.Pack> packs = perks().packs();
        long single = packs.isEmpty() ? 0 : packs.get(0).credits() / Math.max(1, packs.get(0).rolls());
        for (int i = 0; i < packs.size() && i < SHOP.length; i++) {
            Perks.Pack pack = packs.get(i);
            long normal = single * pack.rolls();
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>TICKET SHOP");
            lore.add("");
            lore.add("<dark_gray>• <gray>Price <dark_gray>» <#FFD54F>✦" + Format.full(pack.credits()) + " Celestial Jade");
            if (normal > pack.credits()) lore.add("<dark_gray>• <green>Save ✦" + Format.full(normal - pack.credits()) + " <dark_gray>(<st>" + Format.full(normal) + "</st>)");
            lore.add("<dark_gray>• <gray>Your Celestial Jade <dark_gray>» <#FFD54F>✦" + Format.compact(data.get(Currency.CREDITS)));
            lore.add("");
            lore.add(data.has(Currency.CREDITS, pack.credits()) ? "<light_purple>▶ Click to <bold>BUY" : "<red>▶ Not enough Celestial Jade");
            ItemStack icon = Items.icon(Material.PAPER, "<light_purple><bold>" + pack.rolls() + "X PERK TICKET" + (pack.rolls() == 1 ? "" : "S"),
                    lore, i == packs.size() - 1);
            plugin.models().apply(icon, plugin.models().perkUi(i == packs.size() - 1 ? "ticket_gold" : "ticket"));
            icon.setAmount(Math.max(1, Math.min(64, pack.rolls())));
            set(SHOP[i], icon, e -> {
                if (rolling) return;
                if (!perks().buyPack(data, pack)) {
                    deny();
                    Text.send(plugin, viewer, "<red>You need <#FFD54F>✦<c> Celestial Jade</#FFD54F>. Get Celestial Jade in <white>/store<red>.",
                            Text.ph("c", Format.full(pack.credits())));
                    return;
                }
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.2f);
                redraw();
            });
        }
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
        // 19B: the reel gets a frame of chasing lights and two pointers on the winning slot
        set(4, uiIcon("pointer_down", Material.SPECTRAL_ARROW, "<gold><bold>▼"));
        set(22, uiIcon("pointer_up", Material.SPECTRAL_ARROW, "<gold><bold>▲"));
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_PISTON_EXTEND, 0.6f, 1.4f);
        spin(strip, 0, steps, result);
    }

    // ------------------------------------------------------------------ 19B: the roll show

    /** the lights around the reel, clockwise (4 and 22 hold the pointers) */
    private static final int[] RING = {0, 1, 2, 3, 5, 6, 7, 8, 17, 26, 25, 24, 23, 21, 20, 19, 18, 9};
    private static final String[] RARITY_LIGHTS = {"common", "uncommon", "rare", "epic", "legendary", "universal"};

    private ItemStack uiIcon(String name, Material fallback, String title) {
        ItemStack item = Items.icon(fallback, title, List.of());
        return plugin.models().apply(item, plugin.models().perkUi(name));
    }

    /** 44: a menu-only look for a button (no change with the pack off). */
    private ItemStack gui(ItemStack item, String model) {
        return plugin.models().apply(item, model);
    }

    private ItemStack light(int rarity) {
        if (rarity < 0) {
            // 44: the background has an unlit bulb in every light slot
            return skinned ? null : plugin.models().apply(Items.filler(Material.BLACK_STAINED_GLASS_PANE), plugin.models().perkUi("light_off"));
        }
        Perks.Rarity r = rarityAt(rarity);
        ItemStack pane = Items.filler(r == null ? Material.WHITE_STAINED_GLASS_PANE : r.pane());
        return plugin.models().apply(pane, plugin.models().perkUi("light_" + RARITY_LIGHTS[Math.max(0, Math.min(5, rarity))]));
    }

    private Perks.Rarity rarityAt(int index) {
        for (Perks.Rarity r : perks().rarities()) if (r.index() == index) return r;
        return null;
    }

    /** chasing lights: every third bulb is lit, the colour cycles through the rarities while it spins */
    private void lights(int step, int colour) {
        for (int i = 0; i < RING.length; i++) set(RING[i], light((i + step) % 3 == 0 ? colour : -1));
    }

    private void spin(List<Rolled> strip, int step, int steps, Rolled result) {
        if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
            rolling = false;
            return;
        }
        for (int i = 0; i < REEL.length; i++) {
            set(REEL[i], perkIcon(strip.get(step + 1 + i), null, REEL[i] == CENTER));
        }
        int left = steps - step;
        lights(step, left > 8 ? (step / 2) % 6 : 0);
        float pitch = 0.6f + 1.2f * step / (float) steps;
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, pitch);
        if (left <= 6) viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.25f, pitch);
        if (step + 1 >= steps) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> land(result, 0), 8L);
            return;
        }
        // fast at first, then the reel slows down and clicks into place
        long delay = left > 18 ? 1 : left > 11 ? 2 : left > 6 ? 3 : left > 3 ? 5 : 8;
        Bukkit.getScheduler().runTaskLater(plugin, () -> spin(strip, step + 1, steps, result), delay);
    }

    /** the result lands: the frame flashes in the rarity's colour, better rarities get a bigger show */
    private void land(Rolled result, int flash) {
        if (!viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this) {
            rolling = false;
            finish(result);
            return;
        }
        int rarity = result.perk().rarity().index();
        int flashes = 3 + Math.max(0, rarity - 2) * 2;
        if (flash == 0) {
            set(CENTER, perkIcon(result, result.perk().rarity().styled("<bold>✦ YOU ROLLED ✦"), true));
            showOff(result);
        }
        boolean on = flash % 2 == 0;
        for (int i = 0; i < RING.length; i++) {
            int c = rarity >= 5 ? (i + flash) % 6 : rarity;
            set(RING[i], light(on || rarity >= 4 && (i + flash) % 2 == 0 ? c : -1));
        }
        if (flash + 1 >= flashes * 2) {
            rolling = false;
            Bukkit.getScheduler().runTaskLater(plugin, () -> finish(result), 10L);
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> land(result, flash + 1), 3L);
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

    private ItemStack perkIcon(Rolled r, String header, boolean glow) {
        List<String> lore = new ArrayList<>();
        if (header != null) lore.add(header);
        lore.add(r.perk().rarity().styled(r.perk().rarity().name()) + " <dark_gray>· " + Perks.tierTag(r.tier()) + " <gray>Tier "
                + com.abyssalgens.tool.ToolUpgrades.roman(r.tier()));
        lore.add(LINE);
        lore.addAll(perks().describe(r));
        ItemStack item = Items.icon(Perks.dye(r.perk().rarity()), r.perk().rarity().styled("<bold>" + r.perk().name() + "</bold>"), lore, glow);
        return plugin.models().apply(item, plugin.models().perk(r.perk().id()));   // 19B: the perk's own card
    }
}