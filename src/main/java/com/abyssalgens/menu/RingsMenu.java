package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.ring.Ring;
import com.abyssalgens.ring.RingType;
import com.abyssalgens.ring.Rings;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 25B: /rings. The top row holds your ring slots (4 free + the gamepass one), below it every ring you own,
 * strongest first. Click a ring to equip it, click an equipped one to take it off.
 */
public final class RingsMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    /** Owned rings fill rows 2-4. */
    private static final int OWNED_FROM = 18, OWNED_SLOTS = 27;

    private int page;
    private RingType filter;

    public RingsMenu(AbyssalGens plugin, Player viewer) {
        // 44: the background has a socket for each ring slot, so it depends on how many there are
        super(plugin, viewer, 6, plugin.models().gui().title("rings_" + Math.max(1, Math.min(9, plugin.rings().freeSlots() + plugin.rings().passSlots())),
                "Your Rings"), Text.parse("<gradient:#FFD54F:#E879F9><bold>◎ Your Rings"));
    }

    private ItemStack look(ItemStack item, String model) {
        return plugin.models().apply(item, model);
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Rings rings = plugin.rings();
        int slots = rings.slots(data);

        // ---- header ----
        List<String> head = new ArrayList<>();
        head.add(LINE);
        head.add("<gray>Ring slots: <white>" + Math.min(data.equippedRings().size(), slots) + "<dark_gray>/<white>" + slots);
        head.add("");
        head.add("<gray>Your ring boosts <dark_gray>(added together)<gray>:");
        boolean any = false;
        for (RingType t : RingType.values()) {
            double b = rings.boost(data, t);
            if (b <= 0) continue;
            any = true;
            boolean capped = rings.rawBoost(data, t) > b + 1e-9;
            head.add(" " + t.tag() + t.symbol + " +" + Rings.pct(b) + "% " + t.boostName() + " <dark_gray>(x" + Format.compact(1 + b / 100) + ")"
                    + (capped ? " <#FFD54F>MAX" : ""));
        }
        if (rings.maxTotal() > 0) head.add("<dark_gray>Each reward stops at x" + Format.compact(1 + rings.maxTotal() / 100) + ".");
        if (!any) head.add(" <dark_gray>None yet: equip a ring below.");
        head.add("");
        int zone = rings.current(data);
        head.add("<gray>Ring zone: " + rings.zoneTag(zone) + "Zone " + zone + (rings.followsNewest(data) ? " <dark_gray>(your newest)" : ""));
        head.add("<gray>Find chance: <white>1 in " + Format.full(rings.findChance(data)) + " <gray>per mine");
        head.add("<gray>Rings found: <white>" + Format.full(data.ringsFound()));
        int maxRings = rings.maxRings(data);
        head.add("<gray>Ring storage: <white>" + Format.full(data.totalRings()) + "<dark_gray>/" + Format.full(maxRings)
                + (data.totalRings() >= maxRings ? " <red>(full: no new rings)" : ""));
        if (data.totalRings() >= maxRings) head.add("<dark_gray>Fuse rings at /forge, or a rank stores more.");
        head.add(LINE);
        set(4, look(Items.icon(Material.GOLD_NUGGET, "<gradient:#FFD54F:#E879F9><bold>Your Rings", head, true), rings.ui("info")));

        // ---- the slots row (free + gamepass), centred ----
        int shown = rings.freeSlots() + rings.passSlots();
        int start = 9 + (9 - shown) / 2;
        List<String> equipped = data.equippedRings();
        for (int i = 0; i < shown; i++) {
            final int index = i;
            int slot = start + i;
            boolean passSlot = i >= rings.freeSlots();
            if (i < equipped.size()) {
                Ring r = Ring.parse(equipped.get(i));
                if (r == null) continue;
                List<String> extra = new ArrayList<>();
                extra.add("<dark_gray>Slot " + (i + 1) + (passSlot ? " · gamepass slot" : ""));
                if (i >= slots) extra.add("<red>Not counting: this slot needs the Extra Ring Slot gamepass.");
                extra.add("<#00B4FF>Click <gray>to take it off");
                set(slot, rings.icon(r, extra), e -> {
                    click();
                    rings.unequipAt(data, index);
                    redraw();
                });
            } else if (i < slots) {
                set(slot, look(Items.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<gray><bold>Empty Ring Slot", List.of(
                        "<dark_gray>Slot " + (i + 1) + (passSlot ? " · gamepass slot" : ""),
                        "",
                        "<gray>Click a ring below to put it here.")), rings.ui("slot_empty")));
            } else {
                set(slot, look(Items.icon(Material.IRON_BARS, "<gold><bold>Gamepass Ring Slot", List.of(
                        "<gray>One more ring at once with the",
                        "<#FFD54F>Extra Ring Slot <gray>gamepass.",
                        "",
                        "<#00B4FF>Click <gray>to see the gamepasses")), rings.ui("slot_locked")), e -> {
                    click();
                    viewer.closeInventory();
                    viewer.performCommand("gamepasses");
                });
            }
        }
        // the slots row's ends
        ItemStack edge = pane(Material.MAGENTA_STAINED_GLASS_PANE);
        for (int s = 9; s < 18; s++) if (s < start || s >= start + shown) set(s, edge);

        // ---- owned rings ----
        List<Ring> owned = rings.owned(data, filter);
        int pages = Math.max(1, (owned.size() + OWNED_SLOTS - 1) / OWNED_SLOTS);
        page = Math.max(0, Math.min(page, pages - 1));
        boolean full = equipped.size() >= slots;
        for (int i = 0; i < OWNED_SLOTS; i++) {
            int idx = page * OWNED_SLOTS + i;
            if (idx >= owned.size()) break;
            Ring r = owned.get(idx);
            String key = r.key();
            int count = data.ringCount(key), on = data.ringEquipped(key);
            List<String> extra = new ArrayList<>();
            extra.add("<gray>Owned: <white>" + Format.full(count) + (on > 0 ? " <dark_gray>(<green>" + on + " equipped<dark_gray>)" : ""));
            extra.add("");
            if (on >= count) extra.add("<dark_gray>Every copy is equipped.");
            else if (full) extra.add("<red>No empty slot: <gray>take a ring off first.");
            else extra.add("<#00B4FF>Click <gray>to equip");
            if (on > 0) extra.add("<#00B4FF>Right-click <gray>to take one off");
            ItemStack item = rings.icon(r, extra);
            item.setAmount(Math.max(1, Math.min(count, item.getMaxStackSize())));
            set(OWNED_FROM + i, item, e -> {
                if (e.isRightClick()) {
                    int at = data.equippedRings().indexOf(key);
                    if (at < 0) { deny(); return; }
                    click();
                    rings.unequipAt(data, at);
                    redraw();
                    return;
                }
                if (!rings.equip(data, key)) {
                    deny();
                    if (data.ringEquipped(key) < data.ringCount(key)) {
                        Text.send(plugin, viewer, "<red>Your ring slots are full. <gray>Click an equipped ring to take it off.");
                    }
                    return;
                }
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1f, 1.5f);
                redraw();
            });
        }
        if (owned.isEmpty()) {
            set(31, look(Items.icon(Material.BARRIER, "<gray><bold>No rings" + (filter == null ? " yet" : " of this type"), List.of(
                    "<gray>Rings are found while <white>mining<gray>:",
                    "<gray>1 in " + Format.full(rings.findChance(data)) + " per mine.",
                    "",
                    "<gray>Pick where they come from at the",
                    "<gradient:#FFD54F:#E879F9>Ring Zones</gradient> <gray>NPC in the Mine.")), rings.ui("none")));
        }

        // ---- bottom bar ----
        ItemStack bar = pane(Material.MAGENTA_STAINED_GLASS_PANE);
        for (int s = 45; s < 54; s++) set(s, bar);
        if (page > 0) {
            set(45, look(Items.icon(Material.ARROW, "<#00E5FF><bold>← Previous page", List.of("<gray>Page " + page + "/" + pages)),
                    plugin.models().crateItem("menu_prev")), e -> { click(); page--; redraw(); });
        }
        if (page < pages - 1) {
            set(53, look(Items.icon(Material.ARROW, "<#00E5FF><bold>Next page →", List.of("<gray>Page " + (page + 2) + "/" + pages)),
                    plugin.models().crateItem("menu_next")), e -> { click(); page++; redraw(); });
        }
        // filter
        List<String> fl = new ArrayList<>();
        fl.add((filter == null ? "<green>▶ " : "<dark_gray>  ") + "<white>All rings");
        for (RingType t : RingType.values()) fl.add((filter == t ? "<green>▶ " : "<dark_gray>  ") + t.tag() + t.display + " Rings");
        fl.add("");
        fl.add("<#00B4FF>Click <gray>for the next · <#00B4FF>Right-click <gray>for the last");
        set(46, look(Items.icon(Material.HOPPER, "<#E879F9><bold>Show: " + (filter == null ? "All" : filter.display), fl),
                rings.ui("filter")), e -> {
            click();
            RingType[] all = RingType.values();
            int at = filter == null ? -1 : filter.ordinal();
            at = e.isRightClick() ? at - 1 : at + 1;
            if (at < -1) at = all.length - 1;
            filter = at < 0 || at >= all.length ? null : all[at];
            page = 0;
            redraw();
        });
        set(47, look(Items.icon(Material.NETHER_STAR, "<#FFD54F><bold>Equip Best", List.of(
                "<gray>Fills your slots with your",
                "<gray>strongest rings (any type).",
                "",
                "<#00B4FF>Click <gray>to equip")), rings.ui("best")), e -> {
            if (data.totalRings() <= 0) { deny(); return; }
            rings.equipBest(data);
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.3f);
            redraw();
        });
        set(48, look(Items.icon(Material.ENDER_EYE, "<gradient:#FFD54F:#E879F9><bold>Ring Zones", List.of(
                "<gray>Pick the zone your rings come from.",
                "<gray>Now: " + rings.zoneTag(zone) + "Zone " + zone,
                "",
                "<#00B4FF>Click <gray>to open")), rings.ui("zones")), e -> {
            click();
            new RingZoneMenu(plugin, viewer).open();
        });
        set(49, look(Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), plugin.models().crateItem("menu_close")),
                e -> viewer.closeInventory());
        set(50, look(Items.icon(Material.SHEARS, "<red><bold>Take All Off", List.of(
                "<gray>Takes every ring off.",
                "",
                "<#00B4FF>Click <gray>to take them off")), rings.ui("unequip")), e -> {
            if (data.equippedRings().isEmpty()) { deny(); return; }
            click();
            rings.unequipAll(data);
            redraw();
        });
        // 25C
        set(51, look(Items.icon(Material.ANVIL, "<gradient:#FF8A3D:#FFD54F><bold>Ring Forge", List.of(
                "<gray>Fuse 2 rings of the same type:",
                "<gray>boosts add up, plus a <#FFD54F>star<gray>.",
                "",
                "<#00B4FF>Click <gray>to open")), rings.ui("forge")), e -> {
            click();
            new ForgeMenu(plugin, viewer).open();
        });
        set(52, rings.finderButton(data), e -> { if (rings.finderClick(viewer, data, e)) redraw(); });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
