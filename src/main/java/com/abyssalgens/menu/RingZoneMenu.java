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
 * Phase 25B: the Ring Zones NPC / /ringzones. 18 zones unlock with prestige; the rings you find come from the zone
 * picked here (your newest one unless you pick an older one). Higher zones make stronger rings and more Pearl
 * and Shard rings.
 */
public final class RingZoneMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    /** Zones fill rows 1-3 (up to 27). */
    private static final int ZONES_FROM = 9, ZONE_SLOTS = 27;
    private static final int[] TYPE_SLOTS = {38, 39, 40, 41, 42};

    public RingZoneMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FFD54F:#E879F9><bold>◎ Ring Zones"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Rings rings = plugin.rings();
        int current = rings.current(data);
        int newest = rings.newest(data);

        // ---- header ----
        List<String> head = new ArrayList<>();
        head.add(LINE);
        head.add("<gray>Rings you find while mining come");
        head.add("<gray>from the zone picked here.");
        head.add("");
        head.add("<gray>Zone 1 has the <white>weakest <gray>rings; every zone");
        head.add("<gray>after it makes <white>stronger " + RingType.XP.tag() + "EXP<gray>, " + RingType.MONEY.tag() + "Spirit Stones<gray>,");
        head.add(RingType.TOKENS.tag() + "Qi<gray>, " + RingType.PEARLS.tag() + "Spirit Pearl <gray>and " + RingType.SHARDS.tag() + "Soul Shard <gray>rings.");
        head.add("<gray>Every ring type is <white>equally likely <gray>(1 in " + RingType.values().length + ").");
        head.add("");
        head.add("<gray>Each ring <white>rolls <gray>a boost in its zone's range:");
        head.add(" " + rings.zoneTag(1) + "Zone 1 <white>" + rings.rangeText(1));
        int last = rings.zoneCount();
        head.add(" " + rings.zoneTag(last) + "Zone " + last + " <white>" + rings.rangeText(last));
        head.add("<gray>High rolls are rarer. Fuse rings at the");
        head.add("<gray>Ring Forge to add them together.");
        if (rings.maxTotal() > 0) {
            head.add("<gray>All your rings on one reward stop at <white>x" + Format.compact(1 + rings.maxTotal() / 100) + "<gray>.");
        }
        head.add("");
        head.add("<gray>New zones unlock as you <white>prestige<gray>.");
        head.add("");
        head.add("<gray>Your prestige: <#FFD54F>" + Format.full(data.prestige()));
        head.add("<gray>Unlocked: <white>" + newest + "<dark_gray>/" + rings.zoneCount());
        head.add("<gray>Now: " + rings.zoneTag(current) + "Zone " + current + (rings.followsNewest(data) ? " <dark_gray>(your newest)" : ""));
        head.add("<gray>Find chance: <white>1 in " + Format.full(rings.findChance(data)) + " <gray>per mine");
        head.add(LINE);
        set(4, plugin.models().apply(Items.icon(Material.ENDER_EYE, "<gradient:#FFD54F:#E879F9><bold>Ring Zones", head, true),
                rings.ui("zones")));

        // ---- the zones ----
        for (Rings.Zone z : rings.zones()) {
            int n = z.number();
            if (n > ZONE_SLOTS) break;
            boolean open = rings.unlocked(data, n);
            boolean here = n == current;
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add(z.prestige() <= 0 ? "<gray>Prestige: <green>✔ none needed"
                    : open ? "<gray>Prestige: <green>✔ " + Format.full(z.prestige())
                    : "<gray>Prestige: <red>🔒 " + Format.full(z.prestige()) + " <dark_gray>(" + Format.full(z.prestige() - data.prestige()) + " to go)");
            lore.add("");
            lore.add("<gray>Ring boost: <white>" + rings.rangeText(n) + " <dark_gray>(every type)");
            lore.add("");
            lore.add("<gray>Chance of each ring:");
            for (RingType t : RingType.values()) {
                lore.add(" " + t.tag() + t.symbol + " " + t.display + " Ring <white>" + Rings.pct(z.chance(t)) + "%");
            }
            lore.add(LINE);
            if (here) lore.add("<green>✔ Your rings come from here");
            else if (open) lore.add("<#2FBF8A>Click <gray>to get rings from here");
            else lore.add("<red>🔒 Unlocks at Prestige " + Format.full(z.prestige()));
            ItemStack item = Items.icon(open ? Material.ENDER_EYE : Material.GRAY_DYE,
                    (open ? rings.zoneTag(n) : "<dark_gray>") + "<bold>Zone " + n + (here ? " <green>✔" : ""), lore, here);
            item.setAmount(Math.max(1, Math.min(n, item.getMaxStackSize())));
            item = plugin.models().apply(item, rings.zoneModel(n, open));
            set(ZONES_FROM + n - 1, item, e -> {
                if (!rings.unlocked(data, n)) {
                    deny();
                    Text.send(plugin, viewer, "<red>Ring Zone " + n + " unlocks at Prestige " + Format.full(z.prestige()) + ".");
                    return;
                }
                if (n == rings.current(data)) { deny(); return; }
                data.ringZone(n == rings.newest(data) ? 0 : n);    // picking your newest = keep following the newest
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.7f, 1.6f);
                Text.send(plugin, viewer, "<gray>Your rings now come from " + rings.zoneTag(n) + "Zone " + n + "<gray>.");
                redraw();
            });
        }

        // ---- what this zone gives ----
        set(37, Items.icon(Material.MAGENTA_STAINED_GLASS_PANE, rings.zoneTag(current) + "<bold>Zone " + current + " rings",
                List.of("<gray>What you can find right now ⟶"), false));
        for (int i = 0; i < TYPE_SLOTS.length; i++) {
            RingType t = RingType.values()[i];
            Rings.Zone z = rings.zone(current);
            List<String> extra = new ArrayList<>();
            extra.add("<gray>Chance here: <white>" + Rings.pct(z.chance(t)) + "%");
            extra.add("<gray>About 1 in <white>" + Format.full(Math.round(rings.findChance(data) * 100 / Math.max(0.01, z.chance(t))))
                    + " <gray>mines");
            set(TYPE_SLOTS[i], rings.previewIcon(t, current, extra));
        }
        set(43, Items.icon(Material.MAGENTA_STAINED_GLASS_PANE, rings.zoneTag(current) + "<bold>Zone " + current + " rings",
                List.of("<gray>⟵ What you can find right now"), false));

        // ---- bottom bar ----
        ItemStack bar = Items.filler(Material.MAGENTA_STAINED_GLASS_PANE);
        for (int s = 45; s < 54; s++) set(s, bar);
        set(45, plugin.models().apply(Items.icon(Material.GOLD_NUGGET, "<#E879F9><bold>← Your Rings", List.of(
                "<gray>Equip the rings you found.", "", "<#2FBF8A>Click <gray>to open")), rings.ui("info")), e -> {
            click();
            new RingsMenu(plugin, viewer).open();
        });
        set(49, plugin.models().apply(Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), plugin.models().crateItem("menu_close")),
                e -> viewer.closeInventory());
        boolean auto = rings.followsNewest(data);
        set(53, plugin.models().apply(Items.icon(auto ? Material.LIME_DYE : Material.GRAY_DYE,
                (auto ? "<green>" : "<gray>") + "<bold>Always Newest Zone: " + (auto ? "ON" : "OFF"), List.of(
                        "<gray>When on, your rings come from your",
                        "<gray>newest zone, and a new zone is",
                        "<gray>picked for you when you unlock it.",
                        "",
                        auto ? "<dark_gray>Pick an older zone above to turn it off." : "<#2FBF8A>Click <gray>to turn it on"), auto),
                rings.ui("auto")), e -> {
            if (rings.followsNewest(data)) { deny(); return; }
            click();
            data.ringZone(0);
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
