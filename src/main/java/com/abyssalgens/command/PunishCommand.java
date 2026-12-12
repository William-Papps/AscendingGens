package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.PunishCategories;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Direct staff commands: every punishment of the /staff menu (and its reversal) as a plain command, with the same
 * permissions, staff hierarchy, records and logs as the menu and /s.
 *   /punish <player>                             each category: offenses so far and what happens next
 *   /punish <player> <category> [time] [details] the next step of that punish.yml ladder (time replaces a mute/ban length)
 *   /resetoffenses <player> <category|all>       reset the offense count (the punish menu's shift-right-click)
 *   /warn /kick /mute /tempmute /unmute /ban /tempban /unban /freeze /unfreeze  the /s tools of the same name
 */
public final class PunishCommand implements TabExecutor {

    private final AbyssalGens plugin;
    private final StaffCommand staff;

    public PunishCommand(AbyssalGens plugin, StaffCommand staff) {
        this.plugin = plugin;
        this.staff = staff;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (plugin.staffTools() == null || plugin.punishCategories() == null) {
            Text.send(plugin, sender, "<red>The staff tools aren't ready yet.");
            return true;
        }
        switch (command.getName()) {
            case "punish" -> punish(sender, label, args);
            case "resetoffenses" -> resetOffenses(sender, label, args);
            case "tempmute" -> timed(sender, label, "mute", args);
            case "tempban" -> timed(sender, label, "ban", args);
            case "freeze" -> staff.run(sender, label, "freeze", args, true);
            case "unfreeze" -> staff.run(sender, label, "freeze", args, false);
            // warn, kick, mute, unmute, ban, unban: the /s tool of the same name
            default -> staff.run(sender, label, command.getName(), args, null);
        }
        return true;
    }

    /** /tempmute and /tempban: like /mute and /ban, but a time is required (and can't be perm). */
    private void timed(CommandSender sender, String label, String sub, String[] args) {
        if (!staff.allowed(sender, sub)) {
            staff.run(sender, label, sub, args, null); // says what they need
            return;
        }
        StaffCommand.Reasoned r = args.length < 2 ? null : StaffCommand.reasonAndTime(Arrays.copyOfRange(args, 1, args.length));
        if (r == null || r.length() <= 0 || r.reason().isEmpty()) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> <time> <reason>  <gray>e.g. /" + label + " Steve "
                    + (sub.equals("mute") ? "1h spamming" : "7d xray") + " <dark_gray>(times: 30m, 2h, 1d, 7d, 2w, 1mo)");
            return;
        }
        staff.run(sender, label, sub, args, null);
    }

    // ------------------------------------------------------------------ /punish

    private void punish(CommandSender sender, String label, String[] args) {
        StaffTools st = plugin.staffTools();
        if (!st.can(sender, "punish")) {
            noPerm(sender, "punish");
            return;
        }
        if (args.length == 0) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> [category] [time] [details]");
            sender.sendMessage(Text.parse("<dark_gray> Categories: <gray>" + String.join(", ", ids())));
            sender.sendMessage(Text.parse("<dark_gray> /" + label + " <player> <gray>shows what each category would do to them."));
            return;
        }
        OfflinePlayer op = Targets.find(args[0]);
        if (op == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return;
        }
        String name = Targets.nameOf(op, args[0]);
        if (args.length == 1) {
            overview(sender, label, op, name);
            return;
        }
        PunishCategories.Category c = category(args[1]);
        if (c == null) {
            Text.send(plugin, sender, "<red>No category called <white><cat><red>. <gray>Pick one of: <white>" + String.join(", ", ids()),
                    Text.ph("cat", args[1]));
            return;
        }
        int from = 2;
        long override = -1;
        if (args.length > 2) {
            long d = StaffTools.parseDuration(args[2]);
            if (d >= 0) {
                override = d;
                from = 3;
            }
        }
        String extra = String.join(" ", Arrays.copyOfRange(args, from, args.length)).trim();
        if (extra.length() > 120) extra = extra.substring(0, 120); // the same limit as the menu's Add Details
        PunishCategories.Step step = st.nextStep(op.getUniqueId(), c, override);
        String error = st.punish(sender, op.getUniqueId(), name, c, extra, override);
        if (error != null) {
            Text.send(plugin, sender, "<red><error>", Text.ph("error", error));
            return;
        }
        Text.send(plugin, sender, "<green>Done. <gray><name> got: <white><cat> #" + st.offenses(op.getUniqueId(), c.id())
                        + " <dark_gray>(" + StaffPunishColors.of(step.action()) + step.describe() + "<dark_gray>)",
                Text.ph("name", name), Text.ph("cat", c.name()));
    }

    /** One line per category: offenses so far and the next step, with the ladder on hover and a click to fill it in. */
    private void overview(CommandSender sender, String label, OfflinePlayer op, String name) {
        StaffTools st = plugin.staffTools();
        String blocked = st.cantPunish(sender, op.getUniqueId(), name);
        sender.sendMessage(Text.parse(StaffTools.PREFIX + "<white><name> <gray>· click a category to punish",
                Text.ph("name", name)));
        if (blocked != null) sender.sendMessage(Text.parse("<red> <why>", Text.ph("why", blocked)));
        for (PunishCategories.Category c : plugin.punishCategories().all()) {
            int prev = st.offenses(op.getUniqueId(), c.id());
            PunishCategories.Step next = c.next(prev);
            String tool = st.toolFor(next);
            boolean allowed = st.can(sender, tool);
            StringBuilder hover = new StringBuilder("<" + c.color() + "><bold>" + c.name() + "</bold>\n<gray>" + c.description()
                    + "\n\n<gray>Reason: <white>" + c.reason() + "\n<dark_gray>Ladder:");
            for (int s = 0; s < c.steps().size(); s++) {
                boolean here = s == Math.min(prev, c.steps().size() - 1);
                hover.append('\n').append(here ? "<yellow>➜ " : "<dark_gray>  ").append(s + 1).append(". ")
                        .append(c.steps().get(s).describe()).append(s == c.steps().size() - 1 ? " (repeats)" : "");
            }
            hover.append("\n\n").append(blocked != null ? "<red>" + blocked
                    : allowed ? "<yellow>Click to type the command" : "<red>" + next.describe() + " needs " + st.needs(tool));
            Component line = Text.parse("<dark_gray> ▪ <" + c.color() + ">" + c.name() + " <dark_gray>(" + c.id() + ") <gray>offenses: <white>"
                    + prev + " <dark_gray>→ " + StaffPunishColors.of(next.action()) + next.describe()
                    + (allowed ? "" : " <red>✖"))
                    .hoverEvent(HoverEvent.showText(Text.parse(hover.toString())))
                    .clickEvent(ClickEvent.suggestCommand("/" + label + " " + name + " " + c.id() + " "));
            sender.sendMessage(line);
        }
    }

    // ------------------------------------------------------------------ /resetoffenses

    private void resetOffenses(CommandSender sender, String label, String[] args) {
        StaffTools st = plugin.staffTools();
        if (!st.can(sender, "resetoffenses")) {
            noPerm(sender, "resetoffenses");
            return;
        }
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player> <category|all>  <gray>categories: " + String.join(", ", ids()));
            return;
        }
        OfflinePlayer op = Targets.find(args[0]);
        if (op == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return;
        }
        String name = Targets.nameOf(op, args[0]);
        List<PunishCategories.Category> targets = new ArrayList<>();
        if (args[1].equalsIgnoreCase("all")) {
            targets.addAll(plugin.punishCategories().all());
        } else {
            PunishCategories.Category c = category(args[1]);
            if (c == null) {
                Text.send(plugin, sender, "<red>No category called <white><cat><red>. <gray>Pick one of: <white>" + String.join(", ", ids())
                        + "<gray>, or all", Text.ph("cat", args[1]));
                return;
            }
            targets.add(c);
        }
        List<String> done = new ArrayList<>();
        for (PunishCategories.Category c : targets) {
            if (st.offenses(op.getUniqueId(), c.id()) <= 0) continue;
            // the same as the punish menu's shift-right-click: reset, then one staff log line per category
            st.resetOffenses(op.getUniqueId(), c.id());
            plugin.staffLog().log("RESET_OFFENSES", by(sender), name, c.name());
            done.add(c.name());
        }
        if (done.isEmpty()) {
            Text.send(plugin, sender, "<gray><name> has no counted offenses " + (targets.size() == 1 ? "in <white>" + targets.get(0).name() : "")
                    + "<gray>.", Text.ph("name", name));
            return;
        }
        Text.send(plugin, sender, "<gray>Reset <white><name><gray>'s <white>" + String.join(", ", done) + "<gray> offense count"
                + (done.size() == 1 ? "" : "s") + ".", Text.ph("name", name));
    }

    // ------------------------------------------------------------------ helpers

    private PunishCategories.Category category(String input) {
        String key = input.toLowerCase(Locale.ROOT).replace('-', '_');
        PunishCategories.Category exact = plugin.punishCategories().get(key);
        if (exact != null) return exact;
        PunishCategories.Category prefix = null;
        for (PunishCategories.Category c : plugin.punishCategories().all()) {
            if (c.name().toLowerCase(Locale.ROOT).replace(' ', '_').equals(key)) return c;
            if (c.id().startsWith(key)) {
                if (prefix != null) return null; // more than one fits: make them type more
                prefix = c;
            }
        }
        return prefix;
    }

    private List<String> ids() {
        List<String> out = new ArrayList<>();
        for (PunishCategories.Category c : plugin.punishCategories().all()) out.add(c.id());
        return out;
    }

    private void noPerm(CommandSender sender, String tool) {
        Text.send(plugin, sender, "<red>You can't use that. <gray>Needs the " + plugin.staffTools().needs(tool) + " permission.");
    }

    private static String by(CommandSender sender) {
        return sender instanceof Player p ? p.getName() : "Console";
    }

    // ------------------------------------------------------------------ tab

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        StaffTools st = plugin.staffTools();
        if (st == null || plugin.punishCategories() == null) return List.of();
        String name = command.getName();
        String tool = switch (name) {
            case "punish" -> "punish";
            case "resetoffenses" -> "resetoffenses";
            case "tempmute" -> "mute";
            case "tempban", "ban" -> "ban";
            case "unfreeze" -> "freeze";
            default -> name;
        };
        boolean ok = tool.equals("ban") ? staff.allowed(sender, "ban") : st.can(sender, tool);
        if (!ok) return List.of();
        if (args.length == 1) return Targets.onlineNames(args[0]);
        switch (name) {
            case "punish" -> {
                if (args.length == 2) return Targets.filter(ids(), args[1]);
                if (args.length == 3) {
                    // a time only makes sense when the next step is a mute or a ban
                    PunishCategories.Category c = category(args[1]);
                    OfflinePlayer op = Targets.find(args[0]);
                    if (c == null || op == null) return List.of();
                    String action = c.next(st.offenses(op.getUniqueId(), c.id())).action();
                    return action.equals("MUTE") || action.equals("BAN") ? Targets.filter(StaffCommand.TIMES, args[2]) : List.of();
                }
                return List.of();
            }
            case "resetoffenses" -> {
                if (args.length != 2) return List.of();
                List<String> opts = new ArrayList<>(ids());
                opts.add("all");
                return Targets.filter(opts, args[1]);
            }
            case "tempmute", "tempban" -> {
                return args.length == 2 ? Targets.filter(StaffCommand.TIMES.subList(0, StaffCommand.TIMES.size() - 1), args[1]) : List.of();
            }
            case "mute", "ban" -> {
                if (args.length == 2) return Targets.filter(StaffCommand.TIMES, args[1]);
                return args.length >= 4 ? Targets.filter(StaffCommand.TIMES, args[args.length - 1]) : List.of();
            }
            default -> {
                return List.of();
            }
        }
    }

    /** The punish menu's colours for each action. */
    private static final class StaffPunishColors {
        static String of(String action) {
            return switch (action) {
                case "WARN" -> "<#FFD54F>";
                case "KICK" -> "<#FF9100>";
                case "MUTE" -> "<#FFB74D>";
                default -> "<#FF1744>";
            };
        }
    }
}
