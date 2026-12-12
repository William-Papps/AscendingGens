package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.AcFlags;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Phase 33C: anti-cheat flags. With a target: that player's last 50 flags (plus their live VL if online).
 * Without: every player's flags from the last 24 hours, newest first; click one to open that player's profile.
 */
public final class StaffAcMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final StaffUi.Target target;
    private final int page;
    private long clearArmed;

    public StaffAcMenu(AbyssalGens plugin, Player viewer, int page) {
        this(plugin, viewer, null, page);
    }

    StaffAcMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, int page) {
        super(plugin, viewer, 6, StaffUi.title(target == null ? "Anti-Cheat (24h)" : "Anti-Cheat · " + target.name()));
        this.target = target;
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<AcFlags.Owned> list = new ArrayList<>();
        if (target != null) {
            for (AcFlags.Flag f : plugin.acFlags().of(target.id())) list.add(new AcFlags.Owned(target.id(), target.name(), f));
        } else {
            list.addAll(plugin.acFlags().recent(System.currentTimeMillis() - 86_400_000L));
        }
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < list.size(); i++) {
            AcFlags.Owned o = list.get(from + i);
            AcFlags.Flag f = o.flag();
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            lore.add("<gray>Player: <white>" + o.name());
            lore.add("<gray>Check: <#FF5C5C>" + f.check());
            lore.add("<gray>VL: <white>" + Math.round(f.vl()));
            lore.add("<gray>When: <white>" + StaffTools.date(f.at()));
            lore.add("<gray>Where: <white>" + f.world() + " " + f.x() + " " + f.y() + " " + f.z());
            lore.add("<gray>Detail:");
            for (String line : StaffNotesMenu.wrap(f.detail(), 34)) lore.add(" <white>" + line);
            lore.add(StaffUi.LINE);
            if (target == null) lore.add("<yellow>➜ Click to open " + o.name() + "'s profile");
            set(i, Items.icon(Material.REDSTONE_TORCH, "<#FF5C5C><bold>" + f.check() + " <gray>· " + o.name(), lore, false), e -> {
                if (target != null) return;
                click();
                new StaffProfileMenu(plugin, viewer, new StaffUi.Target(o.id(), o.name())).open();
            });
        }
        if (list.isEmpty()) set(22, Items.icon(Material.LIME_DYE, "<green>No flags", List.of("<gray>Nothing to review.")));

        if (target != null) {
            Player online = target.online();
            List<String> live = new ArrayList<>();
            live.add(StaffUi.LINE);
            if (online == null) live.add("<gray>Offline.");
            else {
                Map<com.abyssalgens.anticheat.AntiCheat.Check, Double> vls = plugin.antiCheat().violations(online);
                boolean any = false;
                for (Map.Entry<com.abyssalgens.anticheat.AntiCheat.Check, Double> e : vls.entrySet()) {
                    if (e.getValue() < 0.5) continue;
                    any = true;
                    live.add("<gray>" + e.getKey().display() + ": <white>" + Math.round(e.getValue()));
                }
                if (!any) live.add("<green>No violations right now.");
            }
            live.add(StaffUi.LINE);
            set(47, Items.icon(Material.COMPARATOR, "<white><bold>Live Violation Levels", live, false));
            boolean canClear = StaffUi.can(plugin, viewer, "acclear");
            boolean armed = clearArmed > System.currentTimeMillis();
            set(51, Items.icon(armed ? Material.TNT : Material.BUCKET, "<red><bold>Clear Flags", List.of(StaffUi.LINE,
                    "<gray>Removes this player's saved flags", "<gray>(e.g. after a false positive).", StaffUi.LINE,
                    !canClear ? "<red>Needs " + plugin.staffTools().needs("acclear") : armed ? "<red><bold>Click again to confirm" : "<yellow>➜ Click to clear"),
                    armed), e -> {
                if (!canClear) {
                    deny();
                    StaffUi.noPerm(plugin, viewer, "acclear");
                    return;
                }
                if (clearArmed < System.currentTimeMillis()) {
                    clearArmed = System.currentTimeMillis() + 5000;
                    click();
                    redraw();
                    return;
                }
                plugin.acFlags().clear(target.id());
                Player t = target.online();
                if (t != null) plugin.antiCheat().reset(t);
                plugin.staffLog().log("AC_CLEAR", viewer.getName(), target.name(), "cleared anti-cheat flags");
                Text.send(plugin, viewer, "<gray>Cleared <white>" + target.name() + "<gray>'s anti-cheat flags.");
                clearArmed = 0;
                redraw();
            });
        }

        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffAcMenu(plugin, viewer, target, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffAcMenu(plugin, viewer, target, page + 1).open());
        set(49, target == null ? StaffUi.back("the control panel") : StaffUi.back(target.name() + "'s profile"), e -> {
            click();
            if (target == null) new StaffPanelMenu(plugin, viewer).open();
            else new StaffProfileMenu(plugin, viewer, target).open();
        });
        fill(StaffUi.FRAME_DARK);
    }
}
