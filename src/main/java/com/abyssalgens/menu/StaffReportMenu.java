package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.Reports;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.ChatPrompt;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33C: one report: claim / unclaim, add staff notes, resolve with a result, jump to either player's profile. */
public final class StaffReportMenu extends Menu {

    private final int id;
    private final StaffUi.Target from;

    /** from: the profile this was opened from (Back returns there), or null for the queue. */
    StaffReportMenu(AbyssalGens plugin, Player viewer, int id, StaffUi.Target from) {
        super(plugin, viewer, 5, StaffUi.title("Report #" + id));
        this.id = id;
        this.from = from;
    }

    /** /staff report <id> */
    public static void open(AbyssalGens plugin, Player viewer, int id) {
        new StaffReportMenu(plugin, viewer, id, null).open();
    }

    @Override
    protected void draw() {
        Reports.Report r = plugin.reports().get(id);
        if (r == null) {
            set(22, Items.icon(Material.BARRIER, "<red>Report #" + id + " doesn't exist", List.of()));
            back();
            fill(StaffUi.FRAME);
            return;
        }
        set(4, Items.icon(StaffReportsMenu.icon(r), "<white><bold>Report #" + r.id, StaffReportsMenu.lore(r, false), false));

        // notes
        List<String> notes = new ArrayList<>();
        notes.add(StaffUi.LINE);
        if (r.notes.isEmpty()) notes.add("<dark_gray>No notes yet");
        synchronized (r.notes) {
            for (Reports.Note n : r.notes) {
                notes.add("<#FF5252>" + n.by() + " <dark_gray>" + StaffTools.date(n.at()));
                for (String line : StaffNotesMenu.wrap(n.text(), 34)) notes.add(" <white>" + line);
            }
        }
        notes.add(StaffUi.LINE);
        notes.add("<yellow>➜ Click to add a note");
        set(22, Items.icon(Material.WRITABLE_BOOK, "<white><bold>Staff Notes <gray>(" + r.notes.size() + ")", notes, false), e ->
                ChatPrompt.ask(plugin, viewer, "<#FF5252>Note on report #" + r.id + ":", text -> {
                    plugin.reports().note(r, viewer.getName(), text.length() > 200 ? text.substring(0, 200) : text);
                    new StaffReportMenu(plugin, viewer, id, from).open();
                }, () -> new StaffReportMenu(plugin, viewer, id, from).open()));

        if (r.open()) {
            boolean mine = r.status == Reports.Status.CLAIMED && r.claimedBy.equalsIgnoreCase(viewer.getName());
            if (r.status == Reports.Status.OPEN) {
                set(20, Items.icon(Material.NAME_TAG, "<yellow><bold>Claim", List.of(StaffUi.LINE,
                        "<gray>Tell other staff you're handling it.", StaffUi.LINE, "<yellow>➜ Click to claim")), e -> {
                    Reports.Report now = plugin.reports().get(id);
                    if (now == null || now.status != Reports.Status.OPEN) {
                        deny();
                        Text.send(plugin, viewer, "<red>Someone else already claimed it.");
                        redraw();
                        return;
                    }
                    plugin.reports().claim(now, viewer.getName());
                    click();
                    redraw();
                });
            } else {
                set(20, Items.icon(Material.PAPER, "<gray><bold>Unclaim", List.of(StaffUi.LINE,
                        "<gray>Claimed by <white>" + r.claimedBy, "<gray>Put it back in the open queue.", StaffUi.LINE,
                        mine || StaffUi.can(plugin, viewer, "resetoffenses") ? "<yellow>➜ Click to unclaim" : "<red>Only " + r.claimedBy + " or an Admin")), e -> {
                    if (!mine && !StaffUi.can(plugin, viewer, "resetoffenses")) {
                        deny();
                        return;
                    }
                    plugin.reports().unclaim(r);
                    click();
                    redraw();
                });
            }
            set(24, Items.icon(Material.LIME_CONCRETE, "<green><bold>Resolve", List.of(StaffUi.LINE,
                    "<gray>Close the report with what you did,", "<gray>e.g. \"muted 1h\" or \"no proof\".",
                    "<gray>The reporter is told it was handled.", StaffUi.LINE, "<yellow>➜ Click, then type the result")), e ->
                    ChatPrompt.ask(plugin, viewer, "<#FF5252>Result for report #" + r.id + " <gray>(what did you do?):", text -> resolve(text),
                            () -> new StaffReportMenu(plugin, viewer, id, from).open()));
        }

        set(29, StaffUi.head(r.target, "<#FF5252><bold>" + r.targetName + "'s Profile", List.of(StaffUi.LINE,
                "<gray>The reported player: punish,", "<gray>history, anti-cheat flags...", StaffUi.LINE, "<yellow>➜ Click to open")), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, new StaffUi.Target(r.target, r.targetName)).open();
        });
        set(33, StaffUi.head(r.reporter, "<white><bold>" + r.reporterName + "'s Profile", List.of(StaffUi.LINE,
                "<gray>The player who reported.", StaffUi.LINE, "<yellow>➜ Click to open")), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, new StaffUi.Target(r.reporter, r.reporterName)).open();
        });
        back();
        fill(StaffUi.FRAME);
    }

    private void back() {
        set(40, StaffUi.back(from == null ? "the report queue" : "the reports"), e -> {
            click();
            new StaffReportsMenu(plugin, viewer, StaffReportsMenu.Filter.OPEN, from, 0).open();
        });
    }

    private void resolve(String text) {
        Reports.Report r = plugin.reports().get(id);
        if (r == null || !r.open()) {
            Text.send(plugin, viewer, "<red>That report was already resolved.");
            return;
        }
        String result = text.length() > 200 ? text.substring(0, 200) : text;
        plugin.reports().resolve(r, viewer.getName(), result);
        plugin.staffLog().log("REPORT_RESOLVED", viewer.getName(), r.targetName, "#" + r.id + " by " + r.reporterName + ": "
                + r.reason + " -> " + result);
        Text.send(plugin, viewer, "<green>Report #" + r.id + " resolved.");
        Player reporter = Bukkit.getPlayer(r.reporter);
        if (reporter != null) Text.send(plugin, reporter, "<green>Your report on <white><name><green> was handled by staff. Thank you!",
                Text.ph("name", r.targetName));
        new StaffReportsMenu(plugin, viewer, StaffReportsMenu.Filter.OPEN, from, 0).open();
    }
}
