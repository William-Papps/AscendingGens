package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Phase 26A: the staff tools behind /s. Mutes, bans, kicks and warnings (saved in punishments.yml), staff chat,
 * clear chat, chat lock, slowmode, freeze and vanish. Who can use what comes only from LuckPerms: the node
 * abyssalgens.staff.<tool> (see {@link #can}).
 */
public final class StaffTools implements Listener {

    /** One saved record: MUTE, BAN, KICK, WARN, UNMUTE, UNBAN. length: ms, 0 = permanent, -1 = no length. */
    public record Entry(String type, String by, String reason, long at, long length) {}

    /** An active mute or ban. until 0 = permanent. */
    public record Active(String by, String reason, long at, long until) {
        public boolean permanent() { return until <= 0; }
        public boolean expired() { return until > 0 && System.currentTimeMillis() >= until; }
        public long left() { return until <= 0 ? 0 : Math.max(0, until - System.currentTimeMillis()); }
    }

    public static final String PREFIX = "<#FF5252><bold>STAFF</bold> <dark_gray>» ";
    private static final Pattern PART = Pattern.compile("(\\d+)(mo|y|w|d|h|m|s)");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm", Locale.ROOT).withZone(ZoneId.systemDefault());

    private final AbyssalGens plugin;
    private final File file;
    private final Map<UUID, Active> mutes = new ConcurrentHashMap<>();
    private final Map<UUID, Active> bans = new ConcurrentHashMap<>();
    private final Map<UUID, List<Entry>> history = new ConcurrentHashMap<>();
    private final Map<UUID, String> names = new ConcurrentHashMap<>();
    /** 33B: when each punish-menu offense happened, per player and category id. */
    private final Map<UUID, Map<String, List<Long>>> offenses = new ConcurrentHashMap<>();
    private final Set<UUID> frozen = ConcurrentHashMap.newKeySet();
    private final Set<UUID> vanished = ConcurrentHashMap.newKeySet();
    private final Set<UUID> staffChatOn = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastChat = new ConcurrentHashMap<>();
    private volatile boolean chatLocked;
    private volatile int slowSeconds;
    private BukkitTask task;
    private long ticks;

    public StaffTools(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "punishments.yml");
        load();
        if (plugin.getConfig().isConfigurationSection("staff-tools.ranks")) {
            plugin.getLogger().info("config.yml staff-tools.ranks is no longer used: staff tools come only from LuckPerms nodes"
                    + " (abyssalgens.staff.<tool>). You can delete that section.");
        }
    }

    // ------------------------------------------------------------------ storage

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        readActive(y.getConfigurationSection("mutes"), mutes);
        readActive(y.getConfigurationSection("bans"), bans);
        ConfigurationSection n = y.getConfigurationSection("names");
        if (n != null) for (String k : n.getKeys(false)) {
            UUID id = uuid(k);
            if (id != null) names.put(id, n.getString(k, "?"));
        }
        ConfigurationSection o = y.getConfigurationSection("offenses");
        if (o != null) for (String k : o.getKeys(false)) {
            UUID id = uuid(k);
            ConfigurationSection per = o.getConfigurationSection(k);
            if (id == null || per == null) continue;
            Map<String, List<Long>> map = new ConcurrentHashMap<>();
            for (String cat : per.getKeys(false)) map.put(cat, Collections.synchronizedList(new ArrayList<>(per.getLongList(cat))));
            offenses.put(id, map);
        }
        ConfigurationSection h = y.getConfigurationSection("history");
        if (h != null) for (String k : h.getKeys(false)) {
            UUID id = uuid(k);
            if (id == null) continue;
            List<Entry> list = Collections.synchronizedList(new ArrayList<>());
            for (Map<?, ?> m : h.getMapList(k)) {
                list.add(new Entry(str(m.get("type")), str(m.get("by")), str(m.get("reason")), num(m.get("at")), num(m.get("length"))));
            }
            history.put(id, list);
        }
    }

    private static void readActive(ConfigurationSection s, Map<UUID, Active> into) {
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            UUID id = uuid(k);
            ConfigurationSection a = s.getConfigurationSection(k);
            if (id == null || a == null) continue;
            into.put(id, new Active(a.getString("by", "?"), a.getString("reason", ""), a.getLong("at"), a.getLong("until")));
        }
    }

    private static UUID uuid(String s) {
        try { return UUID.fromString(s); } catch (IllegalArgumentException e) { return null; }
    }
    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static long num(Object o) { return o instanceof Number n ? n.longValue() : 0; }

    /** Writes punishments.yml (main thread). */
    public void save() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().setHeader(List.of("AscendingGens punishments (26A). Edited by /s; you don't need to touch this."));
        writeActive(y, "mutes", mutes);
        writeActive(y, "bans", bans);
        for (Map.Entry<UUID, String> e : names.entrySet()) y.set("names." + e.getKey(), e.getValue());
        for (Map.Entry<UUID, Map<String, List<Long>>> e : offenses.entrySet()) {
            for (Map.Entry<String, List<Long>> c : e.getValue().entrySet()) {
                synchronized (c.getValue()) {
                    if (!c.getValue().isEmpty()) y.set("offenses." + e.getKey() + "." + c.getKey(), new ArrayList<>(c.getValue()));
                }
            }
        }
        for (Map.Entry<UUID, List<Entry>> e : history.entrySet()) {
            List<Map<String, Object>> list = new ArrayList<>();
            synchronized (e.getValue()) {
                for (Entry en : e.getValue()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("type", en.type());
                    m.put("by", en.by());
                    m.put("reason", en.reason());
                    m.put("at", en.at());
                    m.put("length", en.length());
                    list.add(m);
                }
            }
            if (!list.isEmpty()) y.set("history." + e.getKey(), list);
        }
        try {
            y.save(file);
        } catch (IOException ex) {
            plugin.getLogger().log(Level.SEVERE, "Could not save punishments.yml", ex);
        }
    }

    private static void writeActive(YamlConfiguration y, String path, Map<UUID, Active> map) {
        for (Map.Entry<UUID, Active> e : map.entrySet()) {
            if (e.getValue().expired()) continue;
            String b = path + "." + e.getKey() + ".";
            y.set(b + "by", e.getValue().by());
            y.set(b + "reason", e.getValue().reason());
            y.set(b + "at", e.getValue().at());
            y.set(b + "until", e.getValue().until());
        }
    }

    // ------------------------------------------------------------------ ranks

    /** How high this sender is: -1 = not staff, else the staff.yml index; ops/admins/console above everyone. */
    public int level(CommandSender sender) {
        if (!(sender instanceof Player p)) return Integer.MAX_VALUE;
        if (p.isOp() || p.hasPermission("abyssalgens.admin")) return Integer.MAX_VALUE - 1;
        return level(plugin.data().get(p.getUniqueId()));
    }

    private int level(PlayerData data) {
        Store.StaffRank r = plugin.store().staffRank(data);
        return r == null ? -1 : r.index();
    }

    /** A player's level, online or not (offline ones are read from their file). */
    public int level(UUID id, String name) {
        Player online = Bukkit.getPlayer(id);
        if (online != null) return level(online);
        int[] out = {-1};
        plugin.data().edit(id, name, d -> out[0] = level(d));
        return out[0];
    }

    /**
     * On the staff team: in a staff LuckPerms group (staff.yml), an op, abyssalgens.admin or the console. Being staff
     * gives no tools (see {@link #can}); it only means seeing vanished staff, getting staff notices and skipping
     * chat lock, slowmode and clear chat. The level is also the punish hierarchy.
     */
    public boolean isStaff(CommandSender sender) { return level(sender) >= 0; }

    /** The permission node prefix: abyssalgens.staff.<tool>. */
    public static final String NODE = "abyssalgens.staff.";

    /** Every staff tool (one node each). */
    public static final List<String> TOOLS = List.of(
            "staffmenu", "punish", "warn", "kick", "mute", "tempban", "ban", "unban", "freeze", "resetoffenses",
            "history", "clearhistory", "chat", "online", "clearchat", "mutechat", "slowmode", "vanish",
            "notes", "notesdelete", "invsee", "invhistory", "invrestore", "stafflog", "reports", "acview", "acclear",
            "staffmode", "teleport", "spectate", "tphere", "tooltake", "cosmetics");

    /**
     * Only LuckPerms decides who may use a tool. The node abyssalgens.staff.<tool> wins whenever it's set, true or false,
     * for ops too. When it isn't set, only the console and abyssalgens.admin (ops by default) may use it. A staff rank or
     * config.yml gives no tools.
     */
    public boolean can(CommandSender sender, String tool) {
        if (!(sender instanceof Player p)) return true;
        String node = NODE + tool;
        if (p.isPermissionSet(node)) return p.hasPermission(node);
        // whoever may ban for good may also ban for a while, unless tempban is set on its own
        if (tool.equals("tempban") && p.isPermissionSet(NODE + "ban")) return p.hasPermission(NODE + "ban");
        return p.hasPermission("abyssalgens.admin");
    }

    /** "the abyssalgens.staff.<tool> permission", for "you can't" messages. */
    public String needs(String tool) {
        return "<white>" + NODE + tool + "<gray>";
    }

    /** Someone with at least one staff tool (for /s, which then lists only what they can use). */
    public boolean anyTool(CommandSender sender) {
        for (String t : TOOLS) if (can(sender, t)) return true;
        return false;
    }

    public long maxTempBan() {
        long v = parseDuration(plugin.getConfig().getString("staff-tools.max-tempban", "7d"));
        return v <= 0 ? Long.MAX_VALUE : v;
    }

    // ------------------------------------------------------------------ durations

    /** "1h30m", "7d", "2w" -> ms. 0 = perm/permanent/forever. -1 = not a duration. */
    public static long parseDuration(String s) {
        if (s == null || s.isEmpty()) return -1;
        String k = s.toLowerCase(Locale.ROOT);
        if (k.equals("perm") || k.equals("permanent") || k.equals("forever")) return 0;
        Matcher m = PART.matcher(k);
        long total = 0;
        int end = 0;
        while (m.find()) {
            if (m.start() != end) return -1;
            end = m.end();
            long n = Long.parseLong(m.group(1));
            total += n * switch (m.group(2)) {
                case "s" -> 1_000L;
                case "m" -> 60_000L;
                case "h" -> 3_600_000L;
                case "d" -> 86_400_000L;
                case "w" -> 604_800_000L;
                case "mo" -> 2_592_000_000L;
                default -> 31_536_000_000L;
            };
        }
        return end == k.length() && total > 0 ? total : -1;
    }

    /** 93,600,000 -> "1d 2h". */
    public static String formatDuration(long ms) {
        if (ms <= 0) return "permanent";
        long s = ms / 1000;
        long[] size = {31_536_000, 2_592_000, 604_800, 86_400, 3_600, 60, 1};
        String[] unit = {"y", "mo", "w", "d", "h", "m", "s"};
        StringBuilder sb = new StringBuilder();
        int parts = 0;
        for (int i = 0; i < size.length && parts < 2; i++) {
            if (s >= size[i]) {
                if (!sb.isEmpty()) sb.append(' ');
                sb.append(s / size[i]).append(unit[i]);
                s %= size[i];
                parts++;
            }
        }
        return sb.isEmpty() ? "0s" : sb.toString();
    }

    public static String date(long at) { return DATE.format(Instant.ofEpochMilli(at)); }

    // ------------------------------------------------------------------ punishments

    public Active mute(UUID id) {
        Active a = mutes.get(id);
        if (a != null && a.expired()) { mutes.remove(id); return null; }
        return a;
    }

    public Active ban(UUID id) {
        Active a = bans.get(id);
        if (a != null && a.expired()) { bans.remove(id); return null; }
        return a;
    }

    public List<Entry> history(UUID id) {
        List<Entry> list = history.get(id);
        if (list == null) return List.of();
        synchronized (list) { return new ArrayList<>(list); }
    }

    private void record(UUID id, String name, Entry e) {
        names.put(id, name);
        List<Entry> list = history.computeIfAbsent(id, k -> Collections.synchronizedList(new ArrayList<>()));
        list.add(e);
        synchronized (list) { while (list.size() > 200) list.remove(0); }
        // 33A: every punishment goes into the staff log too
        if (plugin.staffLog() != null) plugin.staffLog().log(e.type(), e.by(), name,
                e.reason() + (e.length() > 0 ? " (" + formatDuration(e.length()) + ")" : e.length() == 0 ? " (permanent)" : ""));
    }

    public void setMute(UUID id, String name, String by, String reason, long length) {
        long now = System.currentTimeMillis();
        mutes.put(id, new Active(by, reason, now, length <= 0 ? 0 : now + length));
        record(id, name, new Entry("MUTE", by, reason, now, length));
        save();
    }

    public boolean unmute(UUID id, String name, String by, String reason) {
        if (mute(id) == null) return false;
        mutes.remove(id);
        record(id, name, new Entry("UNMUTE", by, reason, System.currentTimeMillis(), -1));
        save();
        return true;
    }

    public void setBan(UUID id, String name, String by, String reason, long length) {
        long now = System.currentTimeMillis();
        bans.put(id, new Active(by, reason, now, length <= 0 ? 0 : now + length));
        record(id, name, new Entry("BAN", by, reason, now, length));
        save();
    }

    public boolean unban(UUID id, String name, String by, String reason) {
        if (ban(id) == null) return false;
        bans.remove(id);
        record(id, name, new Entry("UNBAN", by, reason, System.currentTimeMillis(), -1));
        save();
        return true;
    }

    public void addRecord(UUID id, String name, String type, String by, String reason) {
        record(id, name, new Entry(type, by, reason, System.currentTimeMillis(), -1));
        save();
    }

    public int warnings(UUID id) {
        int n = 0;
        for (Entry e : history(id)) if (e.type().equals("WARN")) n++;
        return n;
    }

    public void clearHistory(UUID id) {
        history.remove(id);
        offenses.remove(id);
        save();
    }

    // ------------------------------------------------------------------ 33B: punishment categories

    /** Offenses in this category that still count (newer than punish.yml forget-after-days). */
    public int offenses(UUID id, String category) {
        Map<String, List<Long>> map = offenses.get(id);
        List<Long> list = map == null ? null : map.get(category);
        if (list == null) return 0;
        long forget = plugin.punishCategories() == null ? 0 : plugin.punishCategories().forgetAfterMs();
        long cutoff = forget <= 0 ? Long.MIN_VALUE : System.currentTimeMillis() - forget;
        int n = 0;
        synchronized (list) { for (long at : list) if (at >= cutoff) n++; }
        return n;
    }

    /** Clears one player's offense count in one category (admins, from the punish menu). */
    public void resetOffenses(UUID id, String category) {
        Map<String, List<Long>> map = offenses.get(id);
        if (map != null && map.remove(category) != null) save();
    }

    /** The staff tool a punish step needs. */
    public String toolFor(PunishCategories.Step step) {
        return switch (step.action()) {
            case "WARN" -> "warn";
            case "KICK" -> "kick";
            case "MUTE" -> "mute";
            default -> step.length() > 0 && step.length() <= maxTempBan() ? "tempban" : "ban";
        };
    }

    /** Why this staff member (or the console) can't punish this player right now, or null if they can. */
    public String cantPunish(CommandSender staff, UUID id, String name) {
        if (staff instanceof Player p && p.getUniqueId().equals(id)) return "You can't punish yourself.";
        int theirs = level(id, name);
        if (theirs >= 0 && theirs >= level(staff)) return name + " is staff of the same or a higher rank.";
        return null;
    }

    /** The step this player gets next in a category; lengthOverride >= 0 replaces a MUTE/BAN length (0 = permanent). */
    public PunishCategories.Step nextStep(UUID id, PunishCategories.Category c, long lengthOverride) {
        PunishCategories.Step step = c.next(offenses(id, c.id()));
        if (lengthOverride >= 0 && (step.action().equals("MUTE") || step.action().equals("BAN"))) {
            step = new PunishCategories.Step(step.action(), lengthOverride);
        }
        return step;
    }

    /**
     * Applies the next step of a category to a player, the same way /s does (records, messages, kicks, announcements),
     * and counts the offense. Returns an error message, or null when it worked. Used by the punish menu and /punish.
     */
    public String punish(CommandSender staff, UUID id, String name, PunishCategories.Category c, String extra) {
        return punish(staff, id, name, c, extra, -1);
    }

    /** lengthOverride: -1 = the ladder's length; else a new length for a MUTE or BAN step (0 = permanent). */
    public String punish(CommandSender staff, UUID id, String name, PunishCategories.Category c, String extra, long lengthOverride) {
        String why = cantPunish(staff, id, name);
        if (why != null) return why;
        PunishCategories.Step ladder = c.next(offenses(id, c.id()));
        if (lengthOverride >= 0 && !ladder.action().equals("MUTE") && !ladder.action().equals("BAN")) {
            return "Their next " + c.name() + " step is a " + ladder.describe().toLowerCase(Locale.ROOT) + ", which has no length. Leave the time out.";
        }
        PunishCategories.Step step = nextStep(id, c, lengthOverride);
        String tool = toolFor(step);
        if (!can(staff, tool)) return step.describe() + " needs the " + NODE + tool + " permission.";
        String reason = c.reason() + (extra == null || extra.isBlank() ? "" : ": " + extra.trim());
        String by = staff instanceof Player p ? p.getName() : "Console";
        Player online = Bukkit.getPlayer(id);
        var ph = new net.kyori.adventure.text.minimessage.tag.resolver.TagResolver[]{
                Placeholder.unparsed("by", by), Placeholder.unparsed("name", name), Placeholder.unparsed("reason", reason)};
        String len = step.length() == 0 ? "permanently" : step.length() > 0 ? "for " + formatDuration(step.length()) : "";
        switch (step.action()) {
            case "WARN" -> {
                addRecord(id, name, "WARN", by, reason);
                notifyStaff("<white><by> <#FFD54F>warned <white><name> <dark_gray>· <gray><reason>", ph);
                if (online != null) {
                    online.showTitle(Title.title(Text.parse("<#FFD54F><bold>⚠ WARNING ⚠"), Text.parse("<white><reason>", ph),
                            Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(4), Duration.ofMillis(500))));
                    Text.send(plugin, online, "<#FFD54F><bold>You were warned</bold> <gray>by <white><by><gray>: <white><reason>", ph);
                    online.playSound(online.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_PLING, 1f, 0.5f);
                }
            }
            case "KICK" -> {
                // an offline player can't be kicked: it's saved as a kick so the ladder still moves on
                addRecord(id, name, "KICK", by, reason);
                if (online != null) online.kick(kickScreen(by, reason));
                notifyStaff("<white><by> <#FF9100>kicked <white><name> <dark_gray>· <gray><reason>"
                        + (online == null ? " <dark_gray>(offline, saved only)" : ""), ph);
                if (online != null) announce("kick", "<white><name> <gray>was kicked. <dark_gray>(<gray><reason><dark_gray>)", ph);
            }
            case "MUTE" -> {
                setMute(id, name, by, reason, step.length());
                notifyStaff("<white><by> <#FFB74D>muted <white><name> <gray>" + len + " <dark_gray>· <gray><reason>", ph);
                announce("mute", "<white><name> <gray>was muted " + len + ". <dark_gray>(<gray><reason><dark_gray>)", ph);
                if (online != null) Text.send(plugin, online, "<red>You were muted " + len + ". <gray>Reason: <white><reason>", ph);
            }
            default -> {
                setBan(id, name, by, reason, step.length());
                if (online != null) online.kick(banScreen(ban(id)));
                notifyStaff("<white><by> <#FF1744>banned <white><name> <gray>" + len + " <dark_gray>· <gray><reason>", ph);
                announce("ban", "<white><name> <gray>was banned " + len + ". <dark_gray>(<gray><reason><dark_gray>)", ph);
            }
        }
        offenses.computeIfAbsent(id, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(c.id(), k -> Collections.synchronizedList(new ArrayList<>())).add(System.currentTimeMillis());
        save();
        return null;
    }

    /** The screen a banned player sees. */
    public Component banScreen(Active a) {
        String appeal = plugin.getConfig().getString("staff-tools.appeal", "");
        return Text.parse("<gradient:#FF1744:#FF8A80><bold>You are banned from AscendingGens</bold></gradient>\n\n"
                        + "<gray>Reason: <white><reason>\n"
                        + "<gray>" + (a.permanent() ? "Length: <red>Permanent" : "Ends in: <white>" + formatDuration(a.left())) + "\n"
                        + "<gray>Banned by: <white><by>"
                        + (appeal.isEmpty() ? "" : "\n\n<#00E5FF>" + appeal),
                Text.ph("reason", a.reason()), Text.ph("by", a.by()));
    }

    public Component kickScreen(String by, String reason) {
        return Text.parse("<gradient:#FF9100:#FFD600><bold>You were kicked</bold></gradient>\n\n"
                + "<gray>Reason: <white><reason>\n<gray>Kicked by: <white><by>", Text.ph("reason", reason), Text.ph("by", by));
    }

    // ------------------------------------------------------------------ messages

    /** Sends a line to every online staff member and the console. */
    public void notifyStaff(String miniMessage, net.kyori.adventure.text.minimessage.tag.resolver.TagResolver... r) {
        Component line = Text.parse(PREFIX + miniMessage, r);
        for (Player p : Bukkit.getOnlinePlayers()) if (isStaff(p)) p.sendMessage(line);
        Bukkit.getConsoleSender().sendMessage(line);
    }

    /** A public line, if this action is in announce-public. */
    public void announce(String action, String miniMessage, net.kyori.adventure.text.minimessage.tag.resolver.TagResolver... r) {
        if (!plugin.getConfig().getStringList("staff-tools.announce-public").contains(action)) return;
        Component line = Text.parse(plugin.getConfig().getString("prefix", "") + miniMessage, r);
        for (Player p : Bukkit.getOnlinePlayers()) if (!isStaff(p)) p.sendMessage(line);
    }

    /** Staff chat: "STAFF » [MOD] Name: message". */
    public void staffChat(CommandSender from, String message) {
        String rank = "";
        if (from instanceof Player p) {
            Store.StaffRank r = plugin.store().staffRank(plugin.data().get(p.getUniqueId()));
            rank = r != null ? r.styled() + " " : p.isOp() ? "<red><bold>OP</bold> " : "";
        }
        Component line = Text.parse(PREFIX + rank + "<white><name><dark_gray>: <#FFCDD2><msg>",
                Text.ph("name", from instanceof Player p ? p.getName() : "Console"), Placeholder.unparsed("msg", message));
        for (Player p : Bukkit.getOnlinePlayers()) if (can(p, "chat")) p.sendMessage(line);
        Bukkit.getConsoleSender().sendMessage(line);
    }

    // ------------------------------------------------------------------ chat state

    public boolean chatLocked() { return chatLocked; }
    public void chatLocked(boolean on) { chatLocked = on; }
    public int slowmode() { return slowSeconds; }
    public void slowmode(int seconds) { slowSeconds = Math.max(0, seconds); lastChat.clear(); }

    /** 33A: is staff chat mode on for this player? */
    public boolean staffChatOn(UUID id) { return staffChatOn.contains(id); }

    public boolean toggleStaffChat(UUID id) {
        if (staffChatOn.remove(id)) return false;
        staffChatOn.add(id);
        return true;
    }

    /** Pushes the chat off every non-staff player's screen. */
    public void clearChat() {
        Component blank = Component.text(" ");
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isStaff(p)) continue;
            for (int i = 0; i < 150; i++) p.sendMessage(blank);
        }
    }

    // ------------------------------------------------------------------ freeze / vanish

    public boolean frozen(UUID id) { return frozen.contains(id); }

    public boolean toggleFreeze(Player target) {
        if (frozen.remove(target.getUniqueId())) {
            target.clearTitle();
            return false;
        }
        frozen.add(target.getUniqueId());
        showFrozen(target);
        return true;
    }

    private void showFrozen(Player p) {
        p.showTitle(Title.title(Text.parse("<#00E5FF><bold>❄ FROZEN ❄"), Text.parse("<white>Don't log out. <gray>A staff member will talk to you."),
                Title.Times.times(Duration.ZERO, Duration.ofMillis(2500), Duration.ofMillis(200))));
    }

    public boolean vanished(UUID id) { return vanished.contains(id); }
    public Set<UUID> vanishedIds() { return Collections.unmodifiableSet(vanished); }

    public boolean toggleVanish(Player p) {
        if (vanished.remove(p.getUniqueId())) {
            for (Player other : Bukkit.getOnlinePlayers()) {
                other.showPlayer(plugin, p);
                for (Entity e : extras(p)) other.showEntity(plugin, e);
            }
            return false;
        }
        vanished.add(p.getUniqueId());
        hideVanished();
        return true;
    }

    /** The things that follow a player around: the tag above the head, chat bubbles, pets. */
    private List<Entity> extras(Player p) {
        List<Entity> out = new ArrayList<>(p.getPassengers());
        if (plugin.followers() != null) out.addAll(plugin.followers().entitiesOf(p.getUniqueId()));
        return out;
    }

    /** Hides every vanished player (and what follows them) from everyone who isn't staff. */
    private void hideVanished() {
        if (vanished.isEmpty()) return;
        for (UUID id : vanished) {
            Player v = Bukkit.getPlayer(id);
            if (v == null) continue;
            List<Entity> extras = extras(v);
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.equals(v) || isStaff(other)) continue;
                other.hidePlayer(plugin, v);
                for (Entity e : extras) other.hideEntity(plugin, e);
            }
        }
    }

    public void start() {
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            ticks++;
            hideVanished();          // tags, bubbles and pets get re-made now and then
            for (UUID id : vanished) {
                Player v = Bukkit.getPlayer(id);
                if (v != null) v.sendActionBar(Text.parse("<#B388FF>👁 You are vanished <dark_gray>· <gray>/s vanish"));
            }
            if (ticks % 2 == 0) {
                for (UUID id : frozen) {
                    Player f = Bukkit.getPlayer(id);
                    if (f != null) showFrozen(f);
                }
            }
        }, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        save();
    }

    // ------------------------------------------------------------------ listeners

    @EventHandler(priority = EventPriority.HIGH)
    public void onLogin(AsyncPlayerPreLoginEvent event) {
        Active a = ban(event.getUniqueId());
        if (a == null) return;
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, banScreen(a));
    }

    /** After ChatPrompt (LOWEST) so menu questions still get answered. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        UUID id = p.getUniqueId();
        boolean staff = isStaff(p);
        if (staffChatOn.contains(id) && can(p, "chat")) {
            event.setCancelled(true);
            String msg = PlainTextComponentSerializer.plainText().serialize(event.message());
            Bukkit.getScheduler().runTask(plugin, () -> staffChat(p, msg));
            return;
        }
        Active m = mute(id);
        if (m != null) {
            event.setCancelled(true);
            p.sendMessage(Text.parse("<red>You are muted" + (m.permanent() ? "" : " for <white>" + formatDuration(m.left()) + "</white>")
                    + "<red>. <gray>Reason: <white><reason>", Text.ph("reason", m.reason())));
            return;
        }
        if (staff) return;
        if (chatLocked) {
            event.setCancelled(true);
            p.sendMessage(Text.parse("<red>Chat is locked by staff right now."));
            return;
        }
        int slow = slowSeconds;
        if (slow > 0) {
            long now = System.currentTimeMillis();
            Long last = lastChat.get(id);
            if (last != null && now - last < slow * 1000L) {
                event.setCancelled(true);
                p.sendMessage(Text.parse("<red>Slowmode is on: wait <white>" + formatDuration(slow * 1000L - (now - last) + 999) + "<red>."));
                return;
            }
            lastChat.put(id, now);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        Player p = event.getPlayer();
        String label = event.getMessage().substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        int colon = label.indexOf(':');
        if (colon >= 0) label = label.substring(colon + 1);
        if (frozen.contains(p.getUniqueId()) && !isStaff(p)
                && !plugin.getConfig().getStringList("staff-tools.frozen-commands").contains(label)) {
            event.setCancelled(true);
            p.sendMessage(Text.parse("<#00E5FF>You are frozen: <gray>you can't use commands right now."));
            return;
        }
        if (mute(p.getUniqueId()) != null && plugin.getConfig().getStringList("staff-tools.muted-commands").contains(label)) {
            event.setCancelled(true);
            p.sendMessage(Text.parse("<red>You are muted, so you can't use /" + label + "."));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        if (!frozen.contains(event.getPlayer().getUniqueId())) return;
        Location from = event.getFrom(), to = event.getTo();
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) return;
        Location back = from.clone();
        back.setYaw(to.getYaw());
        back.setPitch(to.getPitch());
        event.setTo(back);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && frozen.contains(p.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (frozen.contains(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (frozen.contains(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (frozen.contains(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        if (vanished.contains(p.getUniqueId())) {
            event.joinMessage(null);
            p.sendMessage(Text.parse(PREFIX + "<#B388FF>You are still vanished."));
        }
        // the data may load a moment later: hide vanished staff from them on the next tick
        Bukkit.getScheduler().runTaskLater(plugin, this::hideVanished, 2L);
        if (frozen.contains(p.getUniqueId())) {
            showFrozen(p);
            notifyStaff("<#00E5FF><name> <gray>joined again and is still <#00E5FF>frozen<gray>.", Text.ph("name", p.getName()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent event) {
        Player p = event.getPlayer();
        lastChat.remove(p.getUniqueId());
        if (vanished.contains(p.getUniqueId())) event.quitMessage(null);
        if (frozen.contains(p.getUniqueId())) {
            notifyStaff("<red><bold>⚠</bold> <white><name> <red>logged out while frozen!", Text.ph("name", p.getName()));
        }
    }
}
