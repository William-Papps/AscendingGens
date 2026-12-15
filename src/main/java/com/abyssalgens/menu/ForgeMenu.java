package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.ring.Ring;
import com.abyssalgens.ring.RingType;
import com.abyssalgens.ring.Rings;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Phase 25C: the Ring Forge (/forge or the Ring Forger NPC). 26D: put exactly 2 rings of the same type in the top row
 * and fuse them into one ring with both boosts added together and one more star (see Rings.plan).
 */
public final class ForgeMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    private static final int[] INPUTS = {11, 13};
    private static final int FORGE = 15, RESULT = 16;
    private static final int OWNED_FROM = 18, OWNED_SLOTS = 27;

    private final List<String> inputs = new ArrayList<>();
    private int page;
    private RingType filter;
    private boolean busy;

    public ForgeMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FF8A3D:#FFD54F><bold>⚒ Ring Forge"));
    }

    private ItemStack look(ItemStack item, String model) {
        return plugin.models().apply(item, model);
    }

    private int used(String key) {
        int n = 0;
        for (String k : inputs) if (k.equals(key)) n++;
        return n;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Rings rings = plugin.rings();
        inputs.removeIf(k -> data.ringCount(k) <= 0);
        while (true) {                                         // rings forged or lost elsewhere since
            String extra = null;
            for (String k : inputs) if (used(k) > data.ringCount(k)) { extra = k; break; }
            if (extra == null) break;
            inputs.remove(extra);
        }
        RingType locked = inputs.isEmpty() ? null : Ring.parse(inputs.get(0)).type();

        // ---- header ----
        List<String> head = new ArrayList<>();
        head.add(LINE);
        head.add("<gray>Fuse <white>2 rings of the same type <gray>into");
        head.add("<gray>one ring: their boosts are <white>added together<gray>.");
        head.add(" <white>35% <gray>+ <white>65% <dark_gray>→ <#FFD54F>★ <white>100%");
        head.add(" <#FFD54F>★ <white>100% <gray>+ <#FFD54F>★ <white>125% <dark_gray>→ <#FFD54F>★★ <white>225%");
        head.add("");
        head.add("<gray>The new ring gets <white>one more star <gray>than the");
        head.add("<gray>most-starred ring put in. <white>" + rings.maxStars() + "★ <gray>is the max.");
        head.add("");
        head.add("<gray>Rings forged: <white>" + Format.full(data.ringsForged()));
        head.add(LINE);
        set(4, look(Items.icon(Material.ANVIL, "<gradient:#FF8A3D:#FFD54F><bold>Ring Forge", head, true), rings.ui("forge")));

        // ---- the two forge slots ----
        for (int i = 0; i < INPUTS.length; i++) {
            final int index = i;
            if (i < inputs.size()) {
                Ring r = Ring.parse(inputs.get(i));
                set(INPUTS[i], rings.icon(r, List.of("<#2FBF8A>Click <gray>to take it out")), e -> {
                    if (busy) return;
                    click();
                    inputs.remove(index);
                    redraw();
                });
            } else {
                set(INPUTS[i], look(Items.icon(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "<gray><bold>Forge Slot " + (i + 1), List.of(
                        locked == null ? "<gray>Click a ring below to put it in." : "<gray>Click another " + locked.tag() + locked.display + " Ring <gray>below.",
                        "<dark_gray>2 rings fuse into 1.")), rings.ui("forge_slot")));
            }
        }
        set(9, pane(Material.ORANGE_STAINED_GLASS_PANE));
        set(10, pane(Material.ORANGE_STAINED_GLASS_PANE));
        set(12, look(Items.icon(Material.ORANGE_STAINED_GLASS_PANE, "<#FFD54F><bold>+", List.of("<gray>Both rings add together"), false), plugin.rings().ui("plus")));
        set(14, look(Items.icon(Material.ORANGE_STAINED_GLASS_PANE, "<#FFD54F><bold>→", List.of("<gray>Fuse them on the anvil"), false), plugin.rings().ui("arrow")));
        set(17, pane(Material.ORANGE_STAINED_GLASS_PANE));

        // ---- forge button + what you'd get ----
        Rings.ForgePlan plan = rings.plan(data, inputs);
        if (inputs.size() >= 2 && plan.ok()) {
            Ring out = plan.result();
            List<String> sum = new ArrayList<>();
            for (String k : inputs) {
                Ring r = Ring.parse(k);
                sum.add(" <dark_gray>+ " + out.type().tag() + Rings.pct(r.percent()) + "%"
                        + (r.stars() > 0 ? " <#FFD54F>" + "★".repeat(r.stars()) : ""));
            }
            List<String> fl = new ArrayList<>();
            fl.add(LINE);
            fl.add("<gray>Fusing:");
            fl.addAll(sum);
            fl.add("<gray>You get: " + rings.name(out) + " " + out.type().tag() + "+" + Rings.pct(out.percent()) + "%");
            fl.add(LINE);
            fl.add("<#2FBF8A>Click <gray>to fuse!");
            set(FORGE, look(Items.icon(Material.ANVIL, "<gradient:#FF8A3D:#FFD54F><bold>⚒ FUSE", fl, true), rings.ui("forge")),
                    e -> forge(data));
            set(RESULT, rings.icon(out, List.of("<dark_gray>What you'll get")));
        } else {
            String why = inputs.size() < 2 ? "Put in 2 rings of the same type." : plan.problem();
            set(FORGE, look(Items.icon(Material.ANVIL, "<gray><bold>⚒ Forge", List.of("<red>" + why)), rings.ui("forge_off")), e -> deny());
            set(RESULT, look(Items.icon(Material.GRAY_STAINED_GLASS_PANE, "<gray><bold>Result", List.of(
                    "<gray>The ring you'll get shows here.")), rings.ui("forge_slot")));
        }

        // ---- your rings (only the forge's type once one is in) ----
        RingType show = locked != null ? locked : filter;
        List<Ring> owned = rings.owned(data, show);
        owned.removeIf(r -> data.ringCount(r.key()) - used(r.key()) <= 0 || r.stars() >= rings.maxStars());
        int pages = Math.max(1, (owned.size() + OWNED_SLOTS - 1) / OWNED_SLOTS);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < OWNED_SLOTS; i++) {
            int idx = page * OWNED_SLOTS + i;
            if (idx >= owned.size()) break;
            Ring r = owned.get(idx);
            String key = r.key();
            int count = data.ringCount(key), on = data.ringEquipped(key), free = count - used(key);
            List<String> extra = new ArrayList<>();
            extra.add("<gray>Owned: <white>" + Format.full(count) + (on > 0 ? " <dark_gray>(" + on + " equipped)" : ""));
            if (free <= on) extra.add("<yellow>⚠ Uses an equipped copy");
            extra.add("");
            extra.add(inputs.size() >= INPUTS.length ? "<red>The forge is full." : "<#2FBF8A>Click <gray>to put it in the forge");
            ItemStack item = rings.icon(r, extra);
            item.setAmount(Math.max(1, Math.min(free, item.getMaxStackSize())));
            set(OWNED_FROM + i, item, e -> {
                if (busy) return;
                if (inputs.size() >= INPUTS.length) { deny(); return; }
                if (!inputs.isEmpty() && Ring.parse(inputs.get(0)).type() != r.type()) { deny(); return; }
                if (data.ringCount(key) - used(key) <= 0) { deny(); return; }
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_CHAIN_PLACE, 0.8f, 1.3f);
                inputs.add(key);
                redraw();
            });
        }
        if (owned.isEmpty()) {
            set(31, look(Items.icon(Material.BARRIER, "<gray><bold>No rings to forge", List.of(
                    locked != null ? "<gray>No more " + locked.tag() + locked.display + " Rings <gray>left." : "<gray>Rings are found while <white>mining<gray>.",
                    "<dark_gray>Rings at " + rings.maxStars() + "★ can't be fused.")), rings.ui("none")));
        }

        // ---- bottom bar ----
        ItemStack bar = pane(Material.ORANGE_STAINED_GLASS_PANE);
        for (int s = 45; s < 54; s++) set(s, bar);
        if (page > 0) {
            set(45, look(Items.icon(Material.ARROW, "<#5EE6B0><bold>← Previous page", List.of("<gray>Page " + page + "/" + pages)),
                    plugin.models().crateItem("menu_prev")), e -> { click(); page--; redraw(); });
        }
        if (page < pages - 1) {
            set(53, look(Items.icon(Material.ARROW, "<#5EE6B0><bold>Next page →", List.of("<gray>Page " + (page + 2) + "/" + pages)),
                    plugin.models().crateItem("menu_next")), e -> { click(); page++; redraw(); });
        }
        if (locked == null) {
            List<String> fl = new ArrayList<>();
            fl.add((filter == null ? "<green>▶ " : "<dark_gray>  ") + "<white>All rings");
            for (RingType t : RingType.values()) fl.add((filter == t ? "<green>▶ " : "<dark_gray>  ") + t.tag() + t.display + " Rings");
            fl.add("");
            fl.add("<#2FBF8A>Click <gray>for the next · <#2FBF8A>Right-click <gray>for the last");
            set(46, look(Items.icon(Material.HOPPER, "<#FF8A3D><bold>Show: " + (filter == null ? "All" : filter.display), fl),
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
        }
        set(47, rings.finderButton(data), e -> { if (!busy && rings.finderClick(viewer, data, e)) redraw(); });
        set(48, look(Items.icon(Material.GOLD_NUGGET, "<#E879F9><bold>← Your Rings", List.of(
                "<gray>Equip your rings.", "", "<#2FBF8A>Click <gray>to open")), rings.ui("info")), e -> {
            click();
            new RingsMenu(plugin, viewer).open();
        });
        set(49, look(Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), plugin.models().crateItem("menu_close")),
                e -> viewer.closeInventory());
        if (!inputs.isEmpty()) {
            set(50, look(Items.icon(Material.BUCKET, "<red><bold>Empty the Forge", List.of(
                    "<gray>Takes every ring back out.", "", "<#2FBF8A>Click <gray>to empty")), rings.ui("unequip")), e -> {
                if (busy) return;
                click();
                inputs.clear();
                redraw();
            });
        }
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void forge(PlayerData data) {
        if (busy) return;
        Rings rings = plugin.rings();
        Ring result = rings.forge(data, List.copyOf(inputs));
        if (result == null) {
            deny();
            redraw();
            return;
        }
        inputs.clear();
        busy = true;
        // three hammer blows, then the reveal (the ring is already yours)
        for (int i = 0; i < 3; i++) {
            int hit = i;
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!viewer.isOnline()) return;
                viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.6f, 0.9f + hit * 0.15f);
                viewer.getWorld().spawnParticle(Particle.LAVA, viewer.getLocation().add(0, 1, 0), 4, 0.3, 0.3, 0.3, 0);
            }, i * 7L);
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            busy = false;
            if (!viewer.isOnline()) return;
            boolean top = result.stars() >= rings.maxStars();
            viewer.playSound(viewer.getLocation(), top ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.8f, top ? 1f : 1.5f);
            viewer.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, viewer.getLocation().add(0, 1, 0), top ? 60 : 20, 0.4, 0.6, 0.4, 0.3);
            viewer.showTitle(Title.title(
                    Text.parse("<#FFD54F><bold>" + "★".repeat(result.stars()) + " FUSED!"),
                    Text.parse(rings.name(result) + " " + result.type().tag() + "+" + Rings.pct(result.percent()) + "%"),
                    Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(1800), Duration.ofMillis(400))));
            Text.send(plugin, viewer, "<gray>You fused a " + rings.name(result) + " <dark_gray>(" + rings.zoneTag(result.zone()) + "Zone "
                    + result.zone() + "<dark_gray>) " + result.type().tag() + "+" + Rings.pct(rings.percent(result)) + "% " + result.type().boostName()
                    + " <dark_gray>· <click:run_command:'/rings'><hover:show_text:'<gray>Equip it'><#E879F9><u>/rings</u></hover></click>");
            if (viewer.getOpenInventory().getTopInventory().getHolder() == this) {
                redraw();
                set(RESULT, rings.icon(result, List.of("<green>✔ Just forged!")));
            }
        }, 22L);
        redraw();
    }
}
