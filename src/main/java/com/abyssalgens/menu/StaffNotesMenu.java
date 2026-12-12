package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.StaffNotes;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.ChatPrompt;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Phase 33A: a player's staff notes. Add with the book, shift-right-click a note to delete it. */
final class StaffNotesMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final StaffUi.Target target;
    private final int page;

    StaffNotesMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, int page) {
        super(plugin, viewer, 6, StaffUi.title("Notes · " + target.name()));
        this.target = target;
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<StaffNotes.Note> notes = new ArrayList<>(plugin.staffNotes().of(target.id()));
        Collections.reverse(notes);
        int pages = Math.max(1, (notes.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        boolean canDeleteAny = StaffUi.can(plugin, viewer, "notesdelete");
        for (int i = 0; i < PER_PAGE && from + i < notes.size(); i++) {
            StaffNotes.Note n = notes.get(from + i);
            boolean mine = n.by().equalsIgnoreCase(viewer.getName());
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            for (String line : wrap(n.text(), 34)) lore.add("<white>" + line);
            lore.add(StaffUi.LINE);
            lore.add("<gray>By <#FF5252>" + n.by() + " <dark_gray>· " + StaffTools.date(n.id()));
            if (mine || canDeleteAny) lore.add("<red>Shift-right-click to delete");
            set(i, Items.icon(Material.PAPER, "<#FFD54F>Note #" + (notes.size() - from - i), lore, false), e -> {
                if (!e.isShiftClick() || !e.isRightClick()) return;
                if (!mine && !canDeleteAny) {
                    deny();
                    StaffUi.noPerm(plugin, viewer, "notesdelete");
                    return;
                }
                if (plugin.staffNotes().remove(target.id(), n.id())) {
                    plugin.staffLog().log("NOTE_DELETE", viewer.getName(), target.name(), n.text());
                    click();
                }
                redraw();
            });
        }
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffNotesMenu(plugin, viewer, target, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffNotesMenu(plugin, viewer, target, page + 1).open());
        set(48, StaffUi.back(target.name() + "'s profile"), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, target).open();
        });
        set(50, Items.icon(Material.WRITABLE_BOOK, "<green><bold>Add a Note", List.of(
                StaffUi.LINE, "<gray>Only staff can see notes.", StaffUi.LINE, "<yellow>➜ Click, then type it in chat")), e ->
                ChatPrompt.ask(plugin, viewer, "<#FF5252>Note about <white>" + target.name() + "<#FF5252>:", text -> {
                    String note = text.length() > 300 ? text.substring(0, 300) : text;
                    plugin.staffNotes().add(target.id(), viewer.getName(), note);
                    plugin.staffLog().log("NOTE", viewer.getName(), target.name(), note);
                    Text.send(plugin, viewer, "<green>Note saved.");
                    new StaffNotesMenu(plugin, viewer, target, 0).open();
                }, () -> new StaffNotesMenu(plugin, viewer, target, page).open()));
        fill(StaffUi.FRAME_DARK);
    }

    static List<String> wrap(String text, int width) {
        List<String> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.replace("<", "‹").split(" ")) {
            if (line.length() > 0 && line.length() + word.length() + 1 > width) {
                out.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }
}
