package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.StaffLog;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33A: the newest staff actions (staff-log.txt keeps all of them). */
final class StaffLogMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final int page;

    StaffLogMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, StaffUi.title("Staff Log"));
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<StaffLog.Line> lines = plugin.staffLog().recent();
        int pages = Math.max(1, (lines.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < lines.size(); i++) {
            StaffLog.Line l = lines.get(from + i);
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            lore.add("<gray>Staff: <#FF5252>" + l.staff());
            lore.add("<gray>Target: <white>" + l.target());
            lore.add("<gray>When: <white>" + StaffTools.date(l.at()));
            for (String line : StaffNotesMenu.wrap(l.details(), 34)) lore.add(" <white>" + line);
            lore.add(StaffUi.LINE);
            Material icon = l.action().startsWith("RESTORE") ? Material.ENDER_CHEST
                    : l.action().startsWith("NOTE") ? Material.PAPER
                    : l.action().equals("BAN") ? Material.RED_WOOL : Material.BOOK;
            set(i, Items.icon(icon, "<#FFD54F><bold>" + l.action() + " <gray>" + l.target(), lore, false));
        }
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffLogMenu(plugin, viewer, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffLogMenu(plugin, viewer, page + 1).open());
        set(49, StaffUi.back("the control panel"), e -> {
            click();
            new StaffPanelMenu(plugin, viewer).open();
        });
        fill(StaffUi.FRAME_DARK);
    }
}
