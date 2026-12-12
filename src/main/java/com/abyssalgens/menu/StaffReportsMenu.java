package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.Reports;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 33C: the report queue. Filters: Open (unclaimed + claimed), Mine (claimed by you), Resolved.
 * With a target it only shows reports about that player (opened from their profile).
 */
public final class StaffReportsMenu extends Menu {

    public enum Filter { OPEN, MINE, RESOLVED }

    private static final int PER_PAGE = 36;
    private final Filter filter;
    private final StaffUi.Target target;
    private final int page;

    public StaffReportsMenu(AbyssalGens plugin, Player viewer, Filter filter, int page) {
        this(plugin, viewer, filter, null, page);
    }

    StaffReportsMenu(AbyssalGens plugin, Player viewer, Filter filter, StaffUi.Target target, int page) {
        super(plugin, viewer, 6, StaffUi.title(target == null ? "Reports" : "Reports · " + target.name()));
        this.filter = filter;
        this.target = target;
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<Reports.Report> list = new ArrayList<>();
        for (Reports.Report r : plugin.reports().all()) {
            if (target != null && !r.target.equals(target.id())) continue;
            boolean keep = switch (filter) {
                case OPEN -> r.open();
                case MINE -> r.status == Reports.Status.CLAIMED && r.claimedBy.equalsIgnoreCase(viewer.getName());
                case RESOLVED -> r.status == Reports.Status.RESOLVED;
            };
            if (keep) list.add(r);
        }
        // the open queue: unclaimed first, oldest first, so nothing waits forever
        if (filter == Filter.OPEN) list.sort((a, b) -> a.status != b.status
                ? (a.status == Reports.Status.OPEN ? -1 : 1) : Integer.compare(a.id, b.id));

        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < list.size(); i++) {
            Reports.Report r = list.get(from + i);
            set(9 + i, Items.icon(icon(r), "<white><bold>#" + r.id + " <gray>· <white>" + r.targetName, lore(r, true), false), e -> {
                click();
                new StaffReportMenu(plugin, viewer, r.id, target).open();
            });
        }
        if (list.isEmpty()) set(31, Items.icon(Material.LIME_DYE, "<green>Nothing here", List.of("<gray>No reports in this list.")));

        tab(2, Filter.OPEN, Material.BELL, "Open");
        tab(4, Filter.MINE, Material.NAME_TAG, "Claimed by Me");
        tab(6, Filter.RESOLVED, Material.LIME_DYE, "Resolved");

        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffReportsMenu(plugin, viewer, filter, target, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffReportsMenu(plugin, viewer, filter, target, page + 1).open());
        if (target != null) {
            set(49, StaffUi.back(target.name() + "'s profile"), e -> {
                click();
                new StaffProfileMenu(plugin, viewer, target).open();
            });
        } else {
            set(49, StaffUi.back("the control panel"), e -> {
                click();
                new StaffPanelMenu(plugin, viewer).open();
            });
        }
        fill(StaffUi.FRAME_DARK);
    }

    private void tab(int slot, Filter f, Material icon, String name) {
        int n = 0;
        for (Reports.Report r : plugin.reports().all()) {
            if (target != null && !r.target.equals(target.id())) continue;
            if (f == Filter.OPEN ? r.open() : f == Filter.MINE
                    ? r.status == Reports.Status.CLAIMED && r.claimedBy.equalsIgnoreCase(viewer.getName())
                    : r.status == Reports.Status.RESOLVED) n++;
        }
        boolean on = f == filter;
        set(slot, Items.icon(icon, (on ? "<#FF5252><bold>» " : "<white>") + name + " <gray>(" + n + ")",
                List.of(on ? "<green>Showing" : "<yellow>➜ Click to show"), on), e -> {
            click();
            new StaffReportsMenu(plugin, viewer, f, target, 0).open();
        });
    }

    static Material icon(Reports.Report r) {
        return switch (r.status) {
            case OPEN -> Material.RED_BANNER;
            case CLAIMED -> Material.YELLOW_BANNER;
            case RESOLVED -> Material.LIME_BANNER;
        };
    }

    static List<String> lore(Reports.Report r, boolean clickHint) {
        List<String> lore = new ArrayList<>();
        lore.add(StaffUi.LINE);
        lore.add("<gray>Reported: <white>" + r.targetName);
        lore.add("<gray>By: <white>" + r.reporterName);
        lore.add("<gray>When: <white>" + StaffTools.date(r.at));
        lore.add("<gray>Reason:");
        for (String line : StaffNotesMenu.wrap(r.reason, 34)) lore.add(" <white>" + line);
        lore.add("");
        lore.add("<gray>Status: " + switch (r.status) {
            case OPEN -> "<red>Open, unclaimed";
            case CLAIMED -> "<yellow>Claimed by " + r.claimedBy;
            case RESOLVED -> "<green>Resolved by " + r.resolvedBy;
        });
        if (!r.notes.isEmpty()) lore.add("<gray>Staff notes: <white>" + r.notes.size());
        if (r.status == Reports.Status.RESOLVED && !r.resolution.isEmpty()) {
            lore.add("<gray>Result:");
            for (String line : StaffNotesMenu.wrap(r.resolution, 34)) lore.add(" <white>" + line);
        }
        lore.add(StaffUi.LINE);
        if (clickHint) lore.add("<yellow>➜ Click to open");
        return lore;
    }
}
