package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * /s (26A): staff chat and staff tools.
 *   /s                      every tool you can use
 *   /s <message>            staff chat (also /s chat <message>)
 *   /s mute <player> <reason> [time]   ... time is last (or first): 30m, 2h, 7d, 2w, perm
 */
public final class StaffCommand implements TabExecutor {

    /** sub -> {tool, usage, what it does}. Kept in the order /s shows them. */
    private static final Map<String, String[]> SUBS = new java.util.LinkedHashMap<>();
    static {
        SUBS.put("chat", new String[]{"chat", "<message>", "Talk in staff chat (or just /s <message>)"});
        SUBS.put("toggle", new String[]{"chat", "", "Everything you type goes to staff chat"});
        SUBS.put("online", new String[]{"online", "", "Staff online right now"});
        SUBS.put("mute", new String[]{"mute", "<player> <reason> [time]", "Mute (no time = permanent)"});
        SUBS.put("unmute", new String[]{"mute", "<player> [reason]", "Unmute"});
        SUBS.put("warn", new String[]{"warn", "<player> <reason>", "Warn a player"});
        SUBS.put("kick", new String[]{"kick", "<player> <reason>", "Kick a player"});
        SUBS.put("clearchat", new String[]{"clearchat", "", "Clear chat for everyone"});
        SUBS.put("history", new String[]{"history", "<player> [page]", "Mutes, bans, kicks and warnings"});
        SUBS.put("freeze", new String[]{"freeze", "<player>", "Freeze / unfreeze a player"});
        SUBS.put("vanish", new String[]{"vanish", "", "Hide from players (staff still see you)"});
        SUBS.put("mutechat", new String[]{"mutechat", "", "Lock / unlock chat for non-staff"});
        SUBS.put("slowmode", new String[]{"slowmode", "<seconds|off>", "Slow chat down for non-staff"});
        SUBS.put("ban", new String[]{"tempban", "<player> <reason> [time]", "Ban (no time = permanent)"});
        SUBS.put("unban", new String[]{"unban", "<player> [reason]", "Unban"});
        SUBS.put("clearhistory", new String[]{"clearhistory", "<player>", "Wipe a player's history"});
    }
    private static final Map<String, String> ALIASES = Map.of(
            "sc", "toggle", "list", "online", "who", "online", "cc", "clearchat", "h", "history",
            "v", "vanish", "lockchat", "mutechat", "slow", "slowmode", "tempban", "ban", "help", "");
    static final List<String> TIMES = List.of("10m", "30m", "1h", "6h", "1d", "3d", "7d", "2w", "30d", "perm");

    private final AbyssalGens plugin;

    public StaffCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private StaffTools tools() { return plugin.staffTools(); }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        StaffTools t = tools();
        if (!t.isStaff(sender) && !t.anyTool(sender)) {
            Text.send(plugin, sender, "<red>Only staff can use this.");
            return true;
        }
        if (args.length == 0) { help(sender, label); return true; }
        String sub = args[0].toLowerCase(Locale.ROOT);
        sub = ALIASES.getOrDefault(sub, sub);
        if (sub.isEmpty()) { help(sender, label); return true; }
        if (!SUBS.containsKey(sub)) {             // /s <message>
            chat(sender, String.join(" ", args));
            return true;
        }
        run(sender, label + " " + sub, sub, Arrays.copyOfRange(args, 1, args.length), null);
        return true;
    }

    /** Does the sender have the tool behind this /s sub? A ban only needs tempban; ban() checks the length. */
    public boolean allowed(CommandSender sender, String sub) {
        StaffTools t = tools();
        return sub.equals("ban") ? (t.can(sender, "tempban") || t.can(sender, "ban")) : t.can(sender, SUBS.get(sub)[0]);
    }

    /**
     * Runs one staff tool. /s and the direct commands (/mute, /ban, /freeze ...) both come through here, so they share the
     * permission check, staff hierarchy, records and logs. cmd is the command as typed before the arguments ("s mute" or
     * "tempmute"), for usage lines. freeze: null toggles, true only freezes, false only unfreezes.
     */
    public void run(CommandSender sender, String cmd, String sub, String[] rest, Boolean freeze) {
        StaffTools t = tools();
        if (!allowed(sender, sub)) {
            String tool = SUBS.get(sub)[0];
            Text.send(plugin, sender, "<red>You need the " + t.needs(tool) + "<red> permission for /" + cmd + ".");
            return;
        }
        switch (sub) {
            case "chat" -> {
                if (rest.length == 0) Text.send(plugin, sender, "<red>Usage: /" + cmd + " <message>");
                else chat(sender, String.join(" ", rest));
            }
            case "toggle" -> toggle(sender);
            case "online" -> online(sender);
            case "mute" -> mute(sender, cmd, rest);
            case "unmute" -> unmute(sender, cmd, rest);
            case "warn" -> warn(sender, cmd, rest);
            case "kick" -> kick(sender, cmd, rest);
            case "clearchat" -> clearChat(sender);
            case "history" -> history(sender, cmd, rest);
            case "freeze" -> freeze(sender, cmd, rest, freeze);
            case "vanish" -> vanish(sender);
            case "mutechat" -> muteChat(sender);
            case "slowmode" -> slowmode(sender, cmd, rest);
            case "ban" -> ban(sender, cmd, rest);
            case "unban" -> unban(sender, cmd, rest);
            case "clearhistory" -> clearHistory(sender, cmd, rest);
            default -> help(sender, "s");
        }
    }

    // ------------------------------------------------------------------ help / chat

    private void help(CommandSender sender, String label) {
        StaffTools t = tools();
        Text.send(plugin, sender, "<gradient:#FF5252:#FF8A80><bold>Staff Tools</bold></gradient> <dark_gray>· <gray>your rank: " + myRank(sender));
        for (Map.Entry<String, String[]> e : SUBS.entrySet()) {
            String sub = e.getKey();
            String[] info = e.getValue();
            boolean ok = sub.equals("ban") ? (t.can(sender, "tempban") || t.can(sender, "ban")) : t.can(sender, info[0]);
            if (!ok) continue;
            String extra = sub.equals("ban") && !t.can(sender, "ban")
                    ? " <dark_gray>(up to " + StaffTools.formatDuration(t.maxTempBan()) + ")" : "";
            sender.sendMessage(Text.parse("<dark_gray> ▪ <#FF8A80>/" + label + " " + sub + " <gray>" + escape(info[1])
                    + " <dark_gray>- <white>" + info[2] + extra));
        }
        sender.sendMessage(Text.parse("<dark_gray> Times: <gray>30m, 2h, 7d, 2w, 1mo, perm <dark_gray>· put the time last: <gray>/"
                + label + " mute Steve spam 1h"));
        sender.sendMessage(Text.parse("<dark_gray> Direct: <gray>/punish /warn /kick /mute /tempmute /unmute /ban /tempban /unban"
                + " /freeze /unfreeze /resetoffenses"));
    }

    private static String escape(String usage) {
        return usage.replace("<", "\\<");
    }

    private String myRank(CommandSender sender) {
        if (!(sender instanceof Player p)) return "<red>Console";
        Store.StaffRank r = plugin.store().staffRank(plugin.data().get(p.getUniqueId()));
        if (r != null) return r.styled();
        return p.isOp() ? "<red><bold>OP</bold>" : "<gray>none <dark_gray>(LuckPerms nodes)";
    }

    private void chat(CommandSender sender, String message) {
        if (!tools().can(sender, "chat")) {
            Text.send(plugin, sender, "<red>You can't use staff chat.");
            return;
        }
        tools().staffChat(sender, message);
    }

    private void toggle(CommandSender sender) {
        if (!(sender instanceof Player p)) { Text.send(plugin, sender, "<red>Players only."); return; }
        boolean on = tools().toggleStaffChat(p.getUniqueId());
        sender.sendMessage(Text.parse(StaffTools.PREFIX + (on
                ? "<#3DDC84>Staff chat ON: <gray>everything you type goes to staff. <dark_gray>/s toggle to stop"
                : "<red>Staff chat OFF: <gray>you're talking in public chat again.")));
    }

    private void online(CommandSender sender) {
        List<String> lines = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!tools().isStaff(p)) continue;
            Store.StaffRank r = plugin.store().staffRank(plugin.data().get(p.getUniqueId()));
            String rank = r != null ? r.styled() : "<red><bold>OP</bold>";
            String tag = tools().vanished(p.getUniqueId()) ? " <#B388FF>(vanished)" : "";
            lines.add("<dark_gray> ▪ " + rank + " <white>" + p.getName() + tag);
        }
        sender.sendMessage(Text.parse(StaffTools.PREFIX + "<white>" + lines.size() + " <gray>staff online"));
        for (String l : lines) sender.sendMessage(Text.parse(l));
    }

    // ------------------------------------------------------------------ targets

    /** A player name -> who they are, or null after telling the sender why. */
    private Target target(CommandSender sender, String name, boolean mustBeOnline, boolean checkRank) {
        OfflinePlayer op = Targets.find(name);
        if (op == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", name));
            return null;
        }
        String real = Targets.nameOf(op, name);
        Player online = op.getPlayer();
        if (mustBeOnline && online == null) {
            Text.send(plugin, sender, "<red><name> isn't online.", Text.ph("name", real));
            return null;
        }
        if (checkRank) {
            if (sender instanceof Player self && self.getUniqueId().equals(op.getUniqueId())) {
                Text.send(plugin, sender, "<red>You can't do that to yourself.");
                return null;
            }
            int mine = tools().level(sender);
            int theirs = tools().level(op.getUniqueId(), real);
            if (theirs >= 0 && theirs >= mine) {
                Text.send(plugin, sender, "<red>You can't do that to <name>: they're staff of the same or a higher rank.", Text.ph("name", real));
                return null;
            }
        }
        return new Target(op, real, online);
    }

    private record Target(OfflinePlayer player, String name, Player online) {}

    /** "spam in chat 1h" -> reason + length. Time may be the last or the first word. length -1 = none given. */
    record Reasoned(String reason, long length) {}

    static Reasoned reasonAndTime(String[] words) {
        List<String> list = new ArrayList<>(Arrays.asList(words));
        long length = -1;
        if (!list.isEmpty()) {
            long last = StaffTools.parseDuration(list.get(list.size() - 1));
            if (last >= 0) { length = last; list.remove(list.size() - 1); }
            else {
                long first = StaffTools.parseDuration(list.get(0));
                if (first >= 0) { length = first; list.remove(0); }
            }
        }
        return new Reasoned(String.join(" ", list).trim(), length);
    }

    private static String by(CommandSender sender) {
        return sender instanceof Player p ? p.getName() : "Console";
    }

    // ------------------------------------------------------------------ mute

    private void mute(CommandSender sender, String cmd, String[] args) {
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> <reason> [time]  <gray>e.g. /" + cmd + " Steve spamming 1h");
            return;
        }
        Reasoned r = reasonAndTime(Arrays.copyOfRange(args, 1, args.length));
        if (r.reason().isEmpty()) { Text.send(plugin, sender, "<red>Give a reason before the time."); return; }
        Target t = target(sender, args[0], false, true);
        if (t == null) return;
        long length = Math.max(0, r.length());
        String len = length == 0 ? "permanently" : "for " + StaffTools.formatDuration(length);
        tools().setMute(t.player().getUniqueId(), t.name(), by(sender), r.reason(), length);
        tools().notifyStaff("<white><by> <#FFB74D>muted <white><name> <gray>" + len + " <dark_gray>· <gray><reason>",
                Text.ph("by", by(sender)), Text.ph("name", t.name()), Text.ph("reason", r.reason()));
        tools().announce("mute", "<white><name> <gray>was muted " + len + ". <dark_gray>(<gray><reason><dark_gray>)",
                Text.ph("name", t.name()), Text.ph("reason", r.reason()));
        if (t.online() != null) {
            Text.send(plugin, t.online(), "<red>You were muted " + len + ". <gray>Reason: <white><reason>", Text.ph("reason", r.reason()));
        }
    }

    private void unmute(CommandSender sender, String cmd, String[] args) {
        if (args.length < 1) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> [reason]"); return; }
        Target t = target(sender, args[0], false, false);
        if (t == null) return;
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Unmuted";
        if (!tools().unmute(t.player().getUniqueId(), t.name(), by(sender), reason)) {
            Text.send(plugin, sender, "<red><name> isn't muted.", Text.ph("name", t.name()));
            return;
        }
        tools().notifyStaff("<white><by> <#3DDC84>unmuted <white><name>", Text.ph("by", by(sender)), Text.ph("name", t.name()));
        if (t.online() != null) Text.send(plugin, t.online(), "<#3DDC84>You were unmuted. You can talk again.");
    }

    // ------------------------------------------------------------------ warn / kick

    private void warn(CommandSender sender, String cmd, String[] args) {
        if (args.length < 2) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> <reason>"); return; }
        Target t = target(sender, args[0], false, true);
        if (t == null) return;
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        tools().addRecord(t.player().getUniqueId(), t.name(), "WARN", by(sender), reason);
        int count = tools().warnings(t.player().getUniqueId());
        tools().notifyStaff("<white><by> <#FFD54F>warned <white><name> <dark_gray>· <gray><reason> <dark_gray>(warning #" + count + ")",
                Text.ph("by", by(sender)), Text.ph("name", t.name()), Text.ph("reason", reason));
        if (t.online() != null) {
            Player p = t.online();
            p.showTitle(Title.title(Text.parse("<#FFD54F><bold>⚠ WARNING ⚠"), Text.parse("<white><reason>", Text.ph("reason", reason)),
                    Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofMillis(500))));
            Text.send(plugin, p, "<#FFD54F><bold>You were warned</bold> <gray>by <white><by><gray>: <white><reason>",
                    Text.ph("by", by(sender)), Text.ph("reason", reason));
            p.playSound(p.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 0.5f);
        } else {
            Text.send(plugin, sender, "<gray><name> is offline: the warning is saved in their history.", Text.ph("name", t.name()));
        }
    }

    private void kick(CommandSender sender, String cmd, String[] args) {
        if (args.length < 2) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> <reason>"); return; }
        Target t = target(sender, args[0], true, true);
        if (t == null) return;
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        tools().addRecord(t.player().getUniqueId(), t.name(), "KICK", by(sender), reason);
        t.online().kick(tools().kickScreen(by(sender), reason));
        tools().notifyStaff("<white><by> <#FF9100>kicked <white><name> <dark_gray>· <gray><reason>",
                Text.ph("by", by(sender)), Text.ph("name", t.name()), Text.ph("reason", reason));
        tools().announce("kick", "<white><name> <gray>was kicked. <dark_gray>(<gray><reason><dark_gray>)",
                Text.ph("name", t.name()), Text.ph("reason", reason));
    }

    // ------------------------------------------------------------------ ban

    private void ban(CommandSender sender, String cmd, String[] args) {
        StaffTools st = tools();
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> <reason> [time]  <gray>e.g. /" + cmd + " Steve xray 7d");
            return;
        }
        Reasoned r = reasonAndTime(Arrays.copyOfRange(args, 1, args.length));
        if (r.reason().isEmpty()) { Text.send(plugin, sender, "<red>Give a reason before the time."); return; }
        long length = Math.max(0, r.length());
        boolean full = length == 0 || length > st.maxTempBan();
        if (full && !st.can(sender, "ban")) {
            Text.send(plugin, sender, "<red>You can ban for up to <white>" + StaffTools.formatDuration(st.maxTempBan())
                    + "<red>. Permanent or longer bans need " + st.needs("ban") + "<red>. <gray>Add a time, e.g. <white>7d");
            return;
        }
        Target t = target(sender, args[0], false, true);
        if (t == null) return;
        String len = length == 0 ? "permanently" : "for " + StaffTools.formatDuration(length);
        st.setBan(t.player().getUniqueId(), t.name(), by(sender), r.reason(), length);
        if (t.online() != null) t.online().kick(st.banScreen(st.ban(t.player().getUniqueId())));
        st.notifyStaff("<white><by> <#FF1744>banned <white><name> <gray>" + len + " <dark_gray>· <gray><reason>",
                Text.ph("by", by(sender)), Text.ph("name", t.name()), Text.ph("reason", r.reason()));
        st.announce("ban", "<white><name> <gray>was banned " + len + ". <dark_gray>(<gray><reason><dark_gray>)",
                Text.ph("name", t.name()), Text.ph("reason", r.reason()));
    }

    private void unban(CommandSender sender, String cmd, String[] args) {
        if (args.length < 1) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> [reason]"); return; }
        Target t = target(sender, args[0], false, false);
        if (t == null) return;
        String reason = args.length > 1 ? String.join(" ", Arrays.copyOfRange(args, 1, args.length)) : "Unbanned";
        if (!tools().unban(t.player().getUniqueId(), t.name(), by(sender), reason)) {
            Text.send(plugin, sender, "<red><name> isn't banned.", Text.ph("name", t.name()));
            return;
        }
        tools().notifyStaff("<white><by> <#3DDC84>unbanned <white><name>", Text.ph("by", by(sender)), Text.ph("name", t.name()));
    }

    // ------------------------------------------------------------------ chat control

    private void clearChat(CommandSender sender) {
        tools().clearChat();
        Text.send(plugin, Bukkit.getConsoleSender(), "<gray>Chat cleared by " + by(sender));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!tools().isStaff(p)) Text.send(plugin, p, "<gray>Chat was cleared by staff.");
        }
        tools().notifyStaff("<white><by> <#5EE6B0>cleared chat", Text.ph("by", by(sender)));
    }

    private void muteChat(CommandSender sender) {
        boolean on = !tools().chatLocked();
        tools().chatLocked(on);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!tools().isStaff(p)) Text.send(plugin, p, on ? "<red>Chat has been locked by staff." : "<#3DDC84>Chat is open again.");
        }
        tools().notifyStaff("<white><by> " + (on ? "<red>locked" : "<#3DDC84>unlocked") + " <gray>chat", Text.ph("by", by(sender)));
    }

    private void slowmode(CommandSender sender, String cmd, String[] args) {
        if (args.length < 1) {
            int now = tools().slowmode();
            Text.send(plugin, sender, "<gray>Slowmode is " + (now == 0 ? "<red>off" : "<white>" + now + "s")
                    + "<gray>. Usage: /" + cmd + " <seconds|off>");
            return;
        }
        String a = args[0].toLowerCase(Locale.ROOT);
        int seconds;
        if (a.equals("off") || a.equals("0")) seconds = 0;
        else {
            long ms;
            try { ms = Long.parseLong(a) * 1000L; } catch (NumberFormatException e) { ms = StaffTools.parseDuration(a); }
            if (ms <= 0 || ms > 3_600_000L) {
                Text.send(plugin, sender, "<red>Give seconds between 1 and 3600, or off.");
                return;
            }
            seconds = (int) (ms / 1000L);
        }
        tools().slowmode(seconds);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (tools().isStaff(p)) continue;
            Text.send(plugin, p, seconds == 0 ? "<#3DDC84>Slowmode is off." : "<#FFB74D>Slowmode is on: <white>one message every " + seconds + "s<#FFB74D>.");
        }
        tools().notifyStaff("<white><by> <gray>set slowmode to " + (seconds == 0 ? "<red>off" : "<white>" + seconds + "s"), Text.ph("by", by(sender)));
    }

    // ------------------------------------------------------------------ history

    private void history(CommandSender sender, String cmd, String[] args) {
        if (args.length < 1) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player> [page]"); return; }
        Target t = target(sender, args[0], false, false);
        if (t == null) return;
        List<StaffTools.Entry> list = new ArrayList<>(tools().history(t.player().getUniqueId()));
        java.util.Collections.reverse(list);
        int per = 8;
        int pages = Math.max(1, (list.size() + per - 1) / per);
        int page = 1;
        if (args.length > 1) try { page = Integer.parseInt(args[1]); } catch (NumberFormatException ignored) {}
        page = Math.max(1, Math.min(pages, page));

        StaffTools.Active mute = tools().mute(t.player().getUniqueId());
        StaffTools.Active ban = tools().ban(t.player().getUniqueId());
        int warns = 0, kicks = 0, mutes = 0, bans = 0;
        for (StaffTools.Entry e : list) switch (e.type()) {
            case "WARN" -> warns++;
            case "KICK" -> kicks++;
            case "MUTE" -> mutes++;
            case "BAN" -> bans++;
            default -> {}
        }
        sender.sendMessage(Text.parse(StaffTools.PREFIX + "<white><name><gray>'s history <dark_gray>(page " + page + "/" + pages + ")",
                Text.ph("name", t.name())));
        sender.sendMessage(Text.parse("<gray> Warnings <#FFD54F>" + warns + " <dark_gray>· <gray>Kicks <#FF9100>" + kicks
                + " <dark_gray>· <gray>Mutes <#FFB74D>" + mutes + " <dark_gray>· <gray>Bans <#FF1744>" + bans));
        if (mute != null) sender.sendMessage(Text.parse("<#FFB74D> ● Muted now <gray>(" + (mute.permanent() ? "permanent" : StaffTools.formatDuration(mute.left()) + " left") + ")"));
        if (ban != null) sender.sendMessage(Text.parse("<#FF1744> ● Banned now <gray>(" + (ban.permanent() ? "permanent" : StaffTools.formatDuration(ban.left()) + " left") + ")"));
        if (list.isEmpty()) {
            sender.sendMessage(Text.parse("<gray> Nothing on record. <#3DDC84>Clean!"));
            return;
        }
        for (int i = (page - 1) * per; i < Math.min(list.size(), page * per); i++) {
            StaffTools.Entry e = list.get(i);
            String color = switch (e.type()) {
                case "WARN" -> "#FFD54F";
                case "KICK" -> "#FF9100";
                case "MUTE" -> "#FFB74D";
                case "BAN" -> "#FF1744";
                default -> "#3DDC84";
            };
            String len = e.length() < 0 ? "" : " <gray>" + (e.length() == 0 ? "perm" : StaffTools.formatDuration(e.length()));
            sender.sendMessage(Text.parse("<dark_gray> " + StaffTools.date(e.at()) + " <" + color + "><bold>" + e.type() + "</bold>" + len
                    + " <dark_gray>by <white><by> <dark_gray>· <gray><reason>", Text.ph("by", e.by()), Text.ph("reason", e.reason())));
        }
        if (page < pages) sender.sendMessage(Text.parse("<dark_gray> Next: <gray>/" + cmd + " " + t.name() + " " + (page + 1)));
    }

    private void clearHistory(CommandSender sender, String cmd, String[] args) {
        if (args.length < 1) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player>"); return; }
        Target t = target(sender, args[0], false, false);
        if (t == null) return;
        tools().clearHistory(t.player().getUniqueId());
        tools().notifyStaff("<white><by> <#5EE6B0>wiped <white><name><gray>'s history <dark_gray>(active mutes/bans stay)",
                Text.ph("by", by(sender)), Text.ph("name", t.name()));
    }

    // ------------------------------------------------------------------ freeze / vanish

    private void freeze(CommandSender sender, String cmd, String[] args, Boolean want) {
        if (args.length < 1) { Text.send(plugin, sender, "<red>Usage: /" + cmd + " <player>"); return; }
        Target t = target(sender, args[0], true, true);
        if (t == null) return;
        if (want != null && tools().frozen(t.online().getUniqueId()) == want) {
            Text.send(plugin, sender, "<red><name> is " + (want ? "already frozen" : "not frozen") + ".", Text.ph("name", t.name()));
            return;
        }
        boolean on = tools().toggleFreeze(t.online());
        if (on) {
            Text.send(plugin, t.online(), "<#5EE6B0><bold>You have been frozen.</bold> <white>Don't log out: <gray>a staff member will talk to you.");
        } else {
            Text.send(plugin, t.online(), "<#3DDC84>You're unfrozen. You can move again.");
        }
        tools().notifyStaff("<white><by> " + (on ? "<#5EE6B0>froze" : "<#3DDC84>unfroze") + " <white><name>",
                Text.ph("by", by(sender)), Text.ph("name", t.name()));
    }

    private void vanish(CommandSender sender) {
        if (!(sender instanceof Player p)) { Text.send(plugin, sender, "<red>Players only."); return; }
        boolean on = tools().toggleVanish(p);
        tools().notifyStaff("<white><name> " + (on ? "<#B388FF>vanished" : "<gray>is visible again"), Text.ph("name", p.getName()));
    }

    // ------------------------------------------------------------------ tab

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        StaffTools t = tools();
        if (!t.isStaff(sender) && !t.anyTool(sender)) return List.of();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            for (Map.Entry<String, String[]> e : SUBS.entrySet()) {
                boolean ok = e.getKey().equals("ban") ? (t.can(sender, "tempban") || t.can(sender, "ban")) : t.can(sender, e.getValue()[0]);
                if (ok) subs.add(e.getKey());
            }
            return Targets.filter(subs, args[0]);
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        sub = ALIASES.getOrDefault(sub, sub);
        if (!SUBS.containsKey(sub) || sub.equals("chat")) return List.of();
        String usage = SUBS.get(sub)[1];
        if (args.length == 2) {
            if (sub.equals("slowmode")) return Targets.filter(List.of("off", "3", "5", "10", "30", "60"), args[1]);
            if (usage.startsWith("<player>")) return Targets.onlineNames(args[1]);
            return List.of();
        }
        // the time goes after the reason, so only offer times once there is a reason word
        if ((sub.equals("mute") || sub.equals("ban")) && args.length >= 4) {
            return Targets.filter(TIMES, args[args.length - 1]);
        }
        return List.of();
    }
}
