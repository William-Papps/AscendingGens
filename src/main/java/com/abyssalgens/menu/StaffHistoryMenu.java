package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Phase 33A: a player's punishment history (punishments.yml), newest first. */
final class StaffHistoryMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final StaffUi.Target target;
    private final int page;

    StaffHistoryMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, int page) {
        super(plugin, viewer, 6, StaffUi.title("History · " + target.name()));
        this.target = target;
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<StaffTools.Entry> list = new ArrayList<>(plugin.staffTools().history(target.id()));
        Collections.reverse(list);
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < list.size(); i++) {
            StaffTools.Entry en = list.get(from + i);
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            lore.add("<gray>By: <#FF5252>" + en.by());
            lore.add("<gray>When: <white>" + StaffTools.date(en.at()));
            if (en.length() == 0) lore.add("<gray>Length: <red>Permanent");
            else if (en.length() > 0) lore.add("<gray>Length: <white>" + StaffTools.formatDuration(en.length()));
            lore.add("<gray>Reason:");
            for (String line : StaffNotesMenu.wrap(en.reason().isEmpty() ? "-" : en.reason(), 34)) lore.add(" <white>" + line);
            lore.add(StaffUi.LINE);
            set(i, Items.icon(icon(en.type()), color(en.type()) + "<bold>" + en.type(), lore, false));
        }
        if (list.isEmpty()) set(22, Items.icon(Material.LIME_DYE, "<green>Clean record", List.of("<gray>No punishments.")));
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffHistoryMenu(plugin, viewer, target, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffHistoryMenu(plugin, viewer, target, page + 1).open());
        set(49, StaffUi.back(target.name() + "'s profile"), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, target).open();
        });
        fill(StaffUi.FRAME_DARK);
    }

    private static Material icon(String type) {
        return switch (type) {
            case "BAN" -> Material.RED_WOOL;
            case "MUTE" -> Material.ORANGE_WOOL;
            case "KICK" -> Material.YELLOW_WOOL;
            case "WARN" -> Material.PAPER;
            case "UNBAN", "UNMUTE" -> Material.LIME_WOOL;
            default -> Material.GRAY_WOOL;
        };
    }

    private static String color(String type) {
        return switch (type) {
            case "BAN" -> "<red>";
            case "MUTE" -> "<gold>";
            case "KICK" -> "<yellow>";
            case "UNBAN", "UNMUTE" -> "<green>";
            default -> "<white>";
        };
    }
}
