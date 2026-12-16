package com.abyssalgens.scoreboard;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player sidebar with an animated gradient title.
 * Uses Paper's blank number format (no red numbers) and custom score names,
 * and only re-sends a line when its text actually changed, so there is no flicker.
 *
 * 45: with the pack on, players whose game has loaded it get the textured sidebar (BoardSkin): the big animated
 * "ASCENDING GENS" logo as the title and every line on its slice of a jade-and-gold celestial tablet. Everyone else keeps this
 * gradient title and plain lines.
 */
public final class BoardManager {

    private static final int MAX_LINES = 15;

    private final AbyssalGens plugin;
    private final Map<UUID, Board> boards = new HashMap<>();
    private final List<BukkitTask> tasks = new ArrayList<>();
    private List<Component> titleFrames = List.of(Component.empty());
    private List<String> lines = List.of();
    private List<String[]> lineTags = List.of();
    private int lineTicks = 10, lineTick, nextSlot;
    private int frame;
    private boolean enabled;
    // 45: the textured sidebar
    private final BoardSkin skin = new BoardSkin();
    /** Players whose game said the pack loaded (kept over /abyss reload, dropped on quit). */
    private final java.util.Set<UUID> packLoaded = new java.util.HashSet<>();
    private List<BoardSkin.Kind> kinds = List.of();
    private List<Component> logoFrames = List.of();
    private int logoFrame;
    private boolean textured;
    /** Lines already reported as too wide for the texture (so the console isn't spammed). */
    private final java.util.Set<Integer> tooWide = new java.util.HashSet<>();

    public BoardManager(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** (Re)reads config and starts the animation. Safe to call again on /abyss reload. */
    public void start() {
        stop();
        FileConfiguration config = plugin.getConfig();
        enabled = config.getBoolean("scoreboard.enabled", true);
        if (!enabled) return;

        lines = config.getStringList("scoreboard.lines");
        if (lines.size() > MAX_LINES) lines = lines.subList(0, MAX_LINES);
        // 45: [center] / [header] at the start of a line, and strikethrough-only lines (dividers)
        List<String> clean = new ArrayList<>();
        kinds = new ArrayList<>();
        for (String raw : lines) {
            String s = raw.stripLeading();
            String low = s.toLowerCase(Locale.ROOT);
            BoardSkin.Kind kind = BoardSkin.Kind.NORMAL;
            if (low.startsWith("[center]")) { kind = BoardSkin.Kind.CENTER; s = s.substring(8); }
            else if (low.startsWith("[header]")) { kind = BoardSkin.Kind.HEADER; s = s.substring(8); }
            else if ((low.contains("<st>") || low.contains("<strikethrough>"))
                    && net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(Text.parse(s)).isBlank()) {
                kind = BoardSkin.Kind.DIVIDER;
            }
            kinds.add(kind);
            clean.add(s);
        }
        lines = alignColumns(clean);
        lineTags = new ArrayList<>();
        for (String line : lines) lineTags.add(tagsIn(line));
        titleFrames = buildTitleFrames(config);
        skin.load(plugin);
        textured = config.getBoolean("scoreboard.texture.enabled", true) && plugin.models().packOn() && skin.ready();
        logoFrames = new ArrayList<>();
        if (textured) for (int i = 0; i < skin.frames(); i++) logoFrames.add(skin.title(i));
        logoFrame = 0;
        tooWide.clear();

        long titleTicks = Math.max(1, config.getLong("scoreboard.title-interval-ticks", 2));
        lineTicks = (int) Math.max(1, config.getLong("scoreboard.line-interval-ticks", 10));
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::animateTitle, titleTicks, titleTicks));
        // 28A: every tick, a different share of the players (each player still every line-interval-ticks)
        tasks.add(Bukkit.getScheduler().runTaskTimer(plugin, this::updateAllLines, 1L, 1L));

        for (Player player : Bukkit.getOnlinePlayers()) show(player);
    }

    public void stop() {
        tasks.forEach(BukkitTask::cancel);
        tasks.clear();
        for (UUID uuid : new ArrayList<>(boards.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null) hide(player);
        }
        boards.clear();
    }

    public void show(Player player) {
        if (!enabled) return;
        PlayerData toggles = plugin.data().get(player.getUniqueId());
        if (toggles != null && !toggles.on(com.abyssalgens.data.Toggle.SCOREBOARD)) return;
        boolean skinned = wantsSkin(player);
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective objective = scoreboard.registerNewObjective("abyssal", Criteria.DUMMY,
                skinned ? logoFrames.get(logoFrame) : titleFrames.get(frame));
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        objective.numberFormat(NumberFormat.blank());

        Board board = new Board(objective, lines.size(), nextSlot++ % lineTicks);
        board.skinned = skinned;
        boards.put(player.getUniqueId(), board);
        player.setScoreboard(scoreboard);
        updateLines(player, board);
    }

    public void hide(Player player) {
        Board board = boards.remove(player.getUniqueId());
        if (board != null && player.getScoreboard() == board.objective.getScoreboard()) {
            player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
    }

    /** True once this player's game said the pack is loaded (other glyph interfaces ask here too). */
    public boolean packLoaded(Player player) { return packLoaded.contains(player.getUniqueId()); }

    /** 45: on quit, forget whether this player had the pack. */
    public void forget(Player player) {
        packLoaded.remove(player.getUniqueId());
    }

    /**
     * 45: the textured sidebar only shows once the player's game says the pack loaded, so players who decline it,
     * whose download fails, or who can't use Java packs (Bedrock) keep the plain one instead of seeing boxes.
     */
    public void packStatus(Player player, org.bukkit.event.player.PlayerResourcePackStatusEvent.Status status) {
        if (!Bukkit.isPrimaryThread()) {
            Bukkit.getScheduler().runTask(plugin, () -> { if (player.isOnline()) packStatus(player, status); });
            return;
        }
        switch (status) {
            case SUCCESSFULLY_LOADED -> packLoaded.add(player.getUniqueId());
            case DECLINED, FAILED_DOWNLOAD, INVALID_URL, FAILED_RELOAD, DISCARDED -> packLoaded.remove(player.getUniqueId());
            default -> { return; }
        }
        Board board = boards.get(player.getUniqueId());
        if (board != null) reskin(player, board);
    }

    /** 45: after a pack check: everyone's sidebar again (the pack at the link may or may not have the sidebar art). */
    public void refreshSkins() {
        for (Map.Entry<UUID, Board> entry : new ArrayList<>(boards.entrySet())) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) reskin(player, entry.getValue());
        }
    }

    private void reskin(Player player, Board board) {
        boolean want = wantsSkin(player);
        if (board.skinned == want) return;
        board.skinned = want;
        java.util.Arrays.fill(board.last, null);
        java.util.Arrays.fill(board.sig, null);
        board.objective.displayName(want ? logoFrames.get(logoFrame) : titleFrames.get(frame));
        updateLines(player, board);
    }

    /** The pack is loaded in the player's game, and the pack at the link has the sidebar art (an older one would show boxes). */
    private boolean wantsSkin(Player player) {
        return textured && packLoaded.contains(player.getUniqueId()) && plugin.resourcePack().hasSidebarArt();
    }

    // ------------------------------------------------------------------

    private void animateTitle() {
        frame = (frame + 1) % titleFrames.size();
        Component title = titleFrames.get(frame);
        Component logo = null;
        if (textured) {
            logoFrame = (logoFrame + 1) % logoFrames.size();
            logo = logoFrames.get(logoFrame);
        }
        for (Board board : boards.values()) board.objective.displayName(board.skinned ? logo : title);
    }

    private void updateAllLines() {
        int slot = lineTick++ % lineTicks;
        for (Map.Entry<UUID, Board> entry : boards.entrySet()) {
            if (entry.getValue().slot != slot) continue;
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player != null) updateLines(player, entry.getValue());
        }
    }

    /**
     * 28A: a line is only parsed again when one of the values in it changed (the numbers in most lines stay the
     * same between updates, and the fixed lines never change), and only the values the lines use are worked out.
     */
    private void updateLines(Player player, Board board) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; i < board.last.length; i++) {
            String[] tags = lineTags.get(i);
            Object[] sig = new Object[tags.length];
            for (int k = 0; k < tags.length; k++) sig[k] = values.computeIfAbsent(tags[k], name -> value(name, player, data));
            if (board.last[i] != null && java.util.Arrays.equals(sig, board.sig[i])) continue;
            board.sig[i] = sig;
            Component text;
            if (tags.length == 0) {
                text = Text.parse(lines.get(i));
            } else {
                TagResolver.Builder resolvers = TagResolver.builder();
                for (int k = 0; k < tags.length; k++) {
                    resolvers.resolver(sig[k] instanceof Component c ? Placeholder.component(tags[k], c) : Text.ph(tags[k], sig[k]));
                }
                text = Text.parse(lines.get(i), resolvers.build());
            }
            if (board.skinned) {
                // 45: the line's slice of the tablet under its text
                BoardSkin.Kind kind = kinds.get(i);
                if (kind != BoardSkin.Kind.DIVIDER && BoardSkin.width(text, false) > skin.maxTextWidth() && tooWide.add(i)) {
                    plugin.getLogger().warning("Sidebar line " + (i + 1) + " is too wide for the textured sidebar (about "
                            + BoardSkin.width(text, false) + " px, max " + skin.maxTextWidth() + "), so the texture may not line up. Shorten it in scoreboard.lines.");
                }
                text = skin.line(i, board.last.length, kind, text);
            }
            if (text.equals(board.last[i])) continue;
            board.last[i] = text;
            // Top line gets the highest score so lines show in config order.
            Score score = board.objective.getScore("line" + i);
            score.setScore(board.last.length - i);
            score.customName(text);
        }
    }

    private static final String COL = "<col>";

    /**
     * A <code>&lt;col&gt;</code> in a line marks where its values start. Every line with one gets spaces there so the
     * text after it begins at the same x on every one of them (the default config puts it after each currency icon, so the
     * currency names line up whatever width the icon is).
     * Widths come from the default font (BoardSkin.width), and the gap is made of plain (4 px) and bold (5 px)
     * spaces, which can make any gap from 8 px up exactly, so it works with or without the pack.
     */
    static List<String> alignColumns(List<String> in) {
        int[] widths = new int[in.size()];
        int widest = -1;
        for (int i = 0; i < in.size(); i++) {
            int at = in.get(i).indexOf(COL);
            if (at < 0) { widths[i] = -1; continue; }
            widths[i] = BoardSkin.width(Text.parse(in.get(i).substring(0, at)), false);
            widest = Math.max(widest, widths[i]);
        }
        if (widest < 0) return in;
        // a gap of 1-3, 6, 7 or 11 px can't be made of 4 and 5 px spaces: move the column right until every gap can
        int extra = 4;                      // at least a space between the icon and the label
        search:
        for (; extra < 20; extra++) {
            for (int w : widths) if (w >= 0 && !canMake(widest + extra - w)) continue search;
            break;
        }
        List<String> out = new ArrayList<>(in.size());
        for (int i = 0; i < in.size(); i++) {
            String line = in.get(i);
            if (widths[i] >= 0) line = line.replace(COL, gap(widest + extra - widths[i]));
            out.add(line);
        }
        return out;
    }

    private static boolean canMake(int px) {
        return px >= 12 || px == 0 || px == 4 || px == 5 || px == 8 || px == 9 || px == 10;
    }

    /** MiniMessage for a gap of about px pixels: plain spaces (4 px) and bold spaces (5 px), the closest mix. */
    private static String gap(int px) {
        int bestPlain = 0, bestBold = 0, bestOff = Integer.MAX_VALUE;
        for (int bold = 0; bold * 5 <= px + 4; bold++) {
            for (int plain = 0; plain * 4 + bold * 5 <= px + 4; plain++) {
                int off = Math.abs(px - plain * 4 - bold * 5);
                if (off < bestOff || (off == bestOff && plain + bold < bestPlain + bestBold)) {
                    bestOff = off; bestPlain = plain; bestBold = bold;
                }
            }
        }
        StringBuilder sb = new StringBuilder();
        if (bestBold > 0) sb.append("<bold>").append(" ".repeat(bestBold)).append("</bold>");
        sb.append(" ".repeat(bestPlain));
        return sb.toString();
    }

    /** Every placeholder the sidebar knows. */
    private static final java.util.Set<String> PLACEHOLDERS;
    static {
        java.util.Set<String> names = new java.util.HashSet<>(List.of("player", "rank", "slots_used", "slots_max",
                "prestige", "xp", "level", "prestige_points", "prestige_pct", "money_multi", "token_multi", "pearl_multi",
                "xp_multi", "shard_multi", "istop_place", "istop_trophies", "realm", "realm_name", "realm_stage"));
        for (Currency c : Currency.values()) {
            names.add(c.key());
            if (c.legacyKey() != null) names.add(c.legacyKey());
        }
        PLACEHOLDERS = java.util.Set.copyOf(names);
    }
    private static final java.util.regex.Pattern TAG = java.util.regex.Pattern.compile("<([a-z_]+)[>:]");

    /** The placeholders used in one line, in order, each once. */
    private static String[] tagsIn(String line) {
        java.util.LinkedHashSet<String> found = new java.util.LinkedHashSet<>();
        var m = TAG.matcher(line);
        while (m.find()) if (PLACEHOLDERS.contains(m.group(1))) found.add(m.group(1));
        return found.toArray(new String[0]);
    }

    /** One placeholder's value for this player: a String, or a Component for the rank. */
    private Object value(String name, Player player, PlayerData data) {
        switch (name) {
            case "player": return player.getName();
            case "rank": {
                // 34: LuckPerms first (prefix, else the plugin's own tag if the fallback is on, else the group name)
                Component lp = plugin.store().luckPermsTag(player, data, frame);
                if (lp != null) return lp;
                if (plugin.store().pluginTagFallback() && plugin.store().hasDisplayRank(data)) return plugin.store().tag(data, frame);
                return plugin.ranks().rank(player);
            }
            case "slots_used": return String.valueOf(data.genSlotsUsed());
            case "slots_max": return String.valueOf(data.genSlotsTotal());
            case "prestige": return Format.full(data.prestige());
            // AscendingGens: cultivation realm (realms.yml)
            case "realm": return plugin.realms() == null ? "" : com.abyssalgens.util.Text.parse(plugin.realms().shortTag(plugin.realms().of(data)));
            case "realm_name": return plugin.realms() == null ? "" : plugin.realms().of(data).realm().name();
            case "realm_stage": return plugin.realms() == null ? "" : plugin.realms().of(data).stageName();
            case "xp": return Format.compact(data.xp());
            case "level": return Format.full(data.level());
            case "prestige_points": return Format.compact(data.prestigePoints());
            case "prestige_pct": return Format.full(Math.min(100, Math.floor(plugin.leveling().progress(data) * 100)));
            case "money_multi": return Format.compact(plugin.islands().multiplier(data));
            case "token_multi": return Format.compact(plugin.multipliers().total(data, Reward.TOKENS));
            case "pearl_multi": return Format.compact(plugin.multipliers().total(data, Reward.PEARLS));
            case "xp_multi": return Format.compact(plugin.multipliers().total(data, Reward.XP));
            case "shard_multi": return Format.compact(plugin.multipliers().total(data, Reward.SHARDS));
            case "istop_place", "istop_trophies": {
                // 22C: your island's Island Top place and trophies (from the last board update)
                var island = plugin.islands().islandOf(player.getUniqueId());
                int trophies = plugin.trophies().total(island);
                if (name.equals("istop_trophies")) return String.valueOf(trophies);
                int place = plugin.trophies().place(island);
                return island == null ? "No domain" : trophies > 0 && place > 0 ? "#" + place : "Unranked";
            }
            default:
                for (Currency c : Currency.values()) {
                    if (name.equals(c.key()) || name.equals(c.legacyKey())) return Format.compact(data.get(c));
                }
                return "";
        }
    }

    /** Pre-renders every frame of the shifting gradient once, instead of every tick. */
    private List<Component> buildTitleFrames(FileConfiguration config) {
        String text = config.getString("scoreboard.title-text", "ASCENDING GENS");
        List<String> colors = config.getStringList("scoreboard.title-colors");
        if (colors.size() < 2) colors = List.of("#7DF0C4", "#1E9A68", "#7DF0C4");
        boolean bold = config.getBoolean("scoreboard.title-bold", true);
        int count = Math.max(1, config.getInt("scoreboard.title-frames", 40));

        String gradient = String.join(":", colors);
        List<Component> frames = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            // MiniMessage gradient phase runs from -1 to 1; stepping it makes the colours slide.
            double phase = -1.0 + (2.0 * i / count);
            String mm = "<gradient:" + gradient + ":" + String.format(Locale.ROOT, "%.3f", phase) + ">"
                    + (bold ? "<bold>" : "") + "<text>" + (bold ? "</bold>" : "") + "</gradient>";
            frames.add(Text.parse(mm, Text.ph("text", text)));
        }
        frame = 0;
        return frames;
    }

    private static final class Board {
        final Objective objective;
        final Component[] last;
        /** 28A: the placeholder values each line was last drawn with. */
        final Object[][] sig;
        /** 28A: which tick of the update interval this board is updated on. */
        final int slot;
        /** 45: shown with the texture (the player's game has the pack). */
        boolean skinned;

        Board(Objective objective, int lineCount, int slot) {
            this.objective = objective;
            this.last = new Component[lineCount];
            this.sig = new Object[lineCount][];
            this.slot = slot;
        }
    }
}
