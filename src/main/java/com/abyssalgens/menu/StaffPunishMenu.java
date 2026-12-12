package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.PunishCategories;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 33B: pick a punishment category for a player. Each one shows how many offenses they already have there
 * and exactly what happens next (action, length, reason). Clicking opens the confirm screen.
 */
final class StaffPunishMenu extends Menu {

    /** Category slots: two centred rows of up to 7, then a third. */
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private final StaffUi.Target target;
    private long resetArmed;
    private String resetId = "";

    StaffPunishMenu(AbyssalGens plugin, Player viewer, StaffUi.Target target) {
        super(plugin, viewer, 5, StaffUi.title("Punish · " + target.name()));
        this.target = target;
    }

    @Override
    protected void draw() {
        StaffTools st = plugin.staffTools();
        List<PunishCategories.Category> cats = plugin.punishCategories().all();
        String blocked = st.cantPunish(viewer, target.id(), target.name());
        boolean canReset = StaffUi.can(plugin, viewer, "resetoffenses");
        for (int i = 0; i < cats.size() && i < SLOTS.length; i++) {
            PunishCategories.Category c = cats.get(i);
            int prev = st.offenses(target.id(), c.id());
            PunishCategories.Step next = c.next(prev);
            String tool = st.toolFor(next);
            boolean allowed = StaffUi.can(plugin, viewer, tool);
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            for (String line : StaffNotesMenu.wrap(c.description(), 34)) lore.add("<gray>" + line);
            lore.add("");
            lore.add("<gray>Previous offenses: <white>" + prev);
            lore.add("<gray>Next: " + color(next.action()) + next.describe());
            lore.add("<gray>Reason: <white>" + c.reason());
            lore.add("");
            lore.add("<dark_gray>Ladder:");
            for (int s = 0; s < c.steps().size(); s++) {
                boolean here = s == Math.min(prev, c.steps().size() - 1);
                lore.add((here ? "<yellow>➜ " : "<dark_gray>  ") + (s + 1) + ". " + c.steps().get(s).describe()
                        + (s == c.steps().size() - 1 ? " <dark_gray>(repeats)" : ""));
            }
            lore.add(StaffUi.LINE);
            if (blocked != null) lore.add("<red>" + blocked);
            else if (!allowed) lore.add("<red>" + next.describe() + " needs " + st.needs(tool));
            else lore.add("<yellow>➜ Click to review and confirm");
            if (canReset && prev > 0) {
                boolean armed = resetId.equals(c.id()) && resetArmed > System.currentTimeMillis();
                lore.add(armed ? "<red><bold>Shift-right-click again to reset the count" : "<dark_gray>Shift-right-click: reset the count");
            }
            set(SLOTS[i], Items.icon(c.icon(), "<" + c.color() + "><bold>" + c.name() + " <gray>(" + prev + ")", lore, prev > 0), e -> {
                if (e.isShiftClick() && e.isRightClick() && canReset && prev > 0) {
                    reset(c);
                    return;
                }
                if (blocked != null || !allowed) {
                    deny();
                    Text.send(plugin, viewer, "<red>" + (blocked != null ? blocked : next.describe() + " needs the " + st.needs(tool)
                            + " permission."));
                    return;
                }
                click();
                new StaffPunishConfirmMenu(plugin, viewer, target, c, "").open();
            });
        }
        if (cats.isEmpty()) set(22, Items.icon(Material.BARRIER, "<red>No categories", List.of("<gray>Add some to punish.yml.")));
        set(40, StaffUi.back(target.name() + "'s profile"), e -> {
            click();
            new StaffProfileMenu(plugin, viewer, target).open();
        });
        fill(StaffUi.FRAME);
    }

    private void reset(PunishCategories.Category c) {
        if (!resetId.equals(c.id()) || resetArmed < System.currentTimeMillis()) {
            resetId = c.id();
            resetArmed = System.currentTimeMillis() + 5000;
            click();
            redraw();
            return;
        }
        resetArmed = 0;
        plugin.staffTools().resetOffenses(target.id(), c.id());
        plugin.staffLog().log("RESET_OFFENSES", viewer.getName(), target.name(), c.name());
        Text.send(plugin, viewer, "<gray>Reset <white>" + target.name() + "<gray>'s <white>" + c.name() + "<gray> offense count.");
        click();
        redraw();
    }

    static String color(String action) {
        return switch (action) {
            case "WARN" -> "<#FFD54F>";
            case "KICK" -> "<#FF9100>";
            case "MUTE" -> "<#FFB74D>";
            default -> "<#FF1744>";
        };
    }
}
