package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.PunishCategories;
import com.abyssalgens.util.ChatPrompt;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/** Phase 33B: review a punishment (offense count, action, length, reason), optionally add details, then confirm once. */
final class StaffPunishConfirmMenu extends Menu {

    private final StaffUi.Target target;
    private final PunishCategories.Category category;
    private final String extra;
    private boolean used;

    StaffPunishConfirmMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target, PunishCategories.Category category, String extra) {
        super(plugin, viewer, 3, StaffUi.title("Confirm Punishment"));
        this.target = target;
        this.category = category;
        this.extra = extra == null ? "" : extra;
    }

    @Override
    protected void draw() {
        int prev = plugin.staffTools().offenses(target.id(), category.id());
        PunishCategories.Step step = category.next(prev);
        String reason = category.reason() + (extra.isBlank() ? "" : ": " + extra);
        List<String> info = new ArrayList<>();
        info.add(StaffUi.LINE);
        info.add("<gray>Player: <white>" + target.name() + (target.online() == null ? " <dark_gray>(offline)" : " <green>(online)"));
        info.add("<gray>Category: <" + category.color() + ">" + category.name());
        info.add("<gray>Previous offenses: <white>" + prev + " <dark_gray>→ this is #" + (prev + 1));
        info.add("");
        info.add("<gray>Action: " + StaffPunishMenu.color(step.action()) + "<bold>" + step.action());
        if (step.length() >= 0) info.add("<gray>Length: <white>" + (step.length() == 0 ? "Permanent" : com.abyssalgens.staff.StaffTools.formatDuration(step.length())));
        info.add("<gray>Reason:");
        for (String line : StaffNotesMenu.wrap(reason, 34)) info.add(" <white>" + line);
        if (step.action().equals("KICK") && target.online() == null) {
            info.add("");
            info.add("<gold>They're offline: the kick is saved but");
            info.add("<gold>nobody gets kicked.");
        }
        info.add(StaffUi.LINE);
        set(13, Items.icon(category.icon(), "<" + category.color() + "><bold>" + category.name(), info, false));

        set(11, Items.icon(Material.LIME_CONCRETE, "<green><bold>CONFIRM", List.of("<gray>" + step.describe() + " now.")), e -> confirm());
        set(15, Items.icon(Material.RED_CONCRETE, "<red><bold>CANCEL", List.of("<gray>Back to the categories.")), e -> {
            click();
            new StaffPunishMenu(plugin, viewer, target).open();
        });
        set(22, Items.icon(Material.WRITABLE_BOOK, "<white><bold>Add Details", List.of(
                StaffUi.LINE, "<gray>Adds your own words after the", "<gray>reason, e.g. what they said.",
                extra.isBlank() ? "<dark_gray>No details yet" : "<gray>Now: <white>" + extra.replace("<", "‹"),
                StaffUi.LINE, "<yellow>➜ Click, then type it in chat")), e ->
                ChatPrompt.ask(plugin, viewer, "<#FF5252>Details for the reason <gray>(\"" + category.reason() + ": ...\"):", text ->
                        new StaffPunishConfirmMenu(plugin, viewer, target, category, text.length() > 120 ? text.substring(0, 120) : text).open(),
                        () -> new StaffPunishConfirmMenu(plugin, viewer, target, category, extra).open()));
        fill(StaffUi.FRAME);
    }

    private void confirm() {
        if (used) return;
        used = true;
        String error = plugin.staffTools().punish(viewer, target.id(), target.name(), category, extra);
        if (error != null) {
            deny();
            Text.send(plugin, viewer, "<red>" + error);
            viewer.closeInventory();
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_LAND, 0.5f, 1.4f);
        Text.send(plugin, viewer, "<green>Done. <gray>" + target.name() + " got: <white>" + category.name()
                + " #" + plugin.staffTools().offenses(target.id(), category.id()));
        new StaffProfileMenu(plugin, viewer, target).open();
    }
}
