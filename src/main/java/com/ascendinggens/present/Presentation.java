package com.ascendinggens.present;

import com.abyssalgens.AbyssalGens;
import com.ascendinggens.assets.Assets;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The one owner of the shared screen space for the Chronicle, sect, trial, tribulation and realm systems, so they never
 * draw over each other (docs/STORY_UI_STYLE.md, "Presentation priority"):
 * <ul>
 * <li><b>Titles</b>: {@link #show} queues a {@link Moment}; one at a time, by {@link Priority}.</li>
 * <li><b>Cinematics</b>: {@link #hold} reserves the stage, {@link #release} gives it back.</li>
 * <li><b>Boss bar</b>: {@link #bar} sets your {@link BarChannel}; the highest one shows, as one story bar.</li>
 * <li><b>Action bar</b>: belongs to earnings. {@link #note} borrows it for a moment.</li>
 * <li><b>Sidebar</b>: belongs to the scoreboard. Nothing here draws on it.</li>
 * </ul>
 * Main thread only. Everything is per player and cleaned up on quit.
 */
public final class Presentation implements Listener {

    /** Longest a forgotten hold can block the stage. */
    private static final long MAX_HOLD_MS = 120_000;
    private static final int PERIOD = 2;

    private static Presentation instance;

    private static final class Screen {
        final StageQueue queue = new StageQueue();
        final Map<BarChannel, BarView> bars = new EnumMap<>(BarChannel.class);
        BossBar bar;
        BarChannel shown;
        BarView drawn;
        boolean drawnWithPack;
        long noteEnds;
    }

    private final AbyssalGens plugin;
    private final BarPainter painter = new BarPainter();
    private final Map<UUID, Screen> screens = new HashMap<>();
    private BukkitTask task;

    public Presentation(AbyssalGens plugin) {
        this.plugin = plugin;
        instance = this;
    }

    /** The running service, or null before the plugin has started (and in unit tests). */
    public static Presentation get() { return instance; }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, PERIOD, PERIOD);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Player p : Bukkit.getOnlinePlayers()) {
            Screen s = screens.get(p.getUniqueId());
            if (s != null && s.bar != null) p.hideBossBar(s.bar);
        }
        screens.clear();
    }

    // ------------------------------------------------------------------ titles

    /** Shows a title now or as soon as its turn comes. */
    public void show(Player player, Moment moment) {
        if (player == null || !player.isOnline()) return;
        screen(player).queue.offer(moment, now());
        flush(player);
    }

    /**
     * Reserves the stage for a cinematic: titles below {@code priority} wait until {@link #release}, at most
     * {@code maxMs}. The cinematic shows its own titles with {@link #show} at the same priority. False when a higher
     * cinematic is already running.
     */
    public boolean hold(Player player, String owner, Priority priority, long maxMs) {
        return player != null && screen(player).queue.hold(owner, priority, now(), Math.min(MAX_HOLD_MS, maxMs));
    }

    public void release(Player player, String owner) {
        if (player == null) return;
        Screen s = screens.get(player.getUniqueId());
        if (s != null) s.queue.release(owner);
    }

    /** True while a cinematic of at least this priority holds the player's stage. */
    public boolean held(Player player, Priority atLeast) {
        Screen s = player == null ? null : screens.get(player.getUniqueId());
        Priority p = s == null ? null : s.queue.holding(now());
        return p != null && p.compareTo(atLeast) >= 0;
    }

    // ------------------------------------------------------------------ the story boss bar

    /** Sets what a channel shows (cheap to call often: it is only redrawn when something changed). */
    public void bar(Player player, BarChannel channel, BarView view) {
        if (player == null || !player.isOnline()) return;
        if (view == null) { clearBar(player, channel); return; }
        Screen s = screen(player);
        s.bars.put(channel, view);
        redraw(player, s);
    }

    public void clearBar(Player player, BarChannel channel) {
        Screen s = player == null ? null : screens.get(player.getUniqueId());
        if (s == null || s.bars.remove(channel) == null) return;
        redraw(player, s);
    }

    /** True while the prestige bar must step aside (an arc boss or a tribulation is on screen). */
    public static boolean hidesPrestigeBar(Player player) {
        Screen s = instance == null || player == null ? null : instance.screens.get(player.getUniqueId());
        return s != null && s.shown != null && s.shown.exclusive();
    }

    // ------------------------------------------------------------------ the action bar

    /** Borrows the action bar from the earnings line for {@code ms} (at most 3 s). For feedback to what the player just did. */
    public void note(Player player, Component text, int ms) {
        if (player == null || !player.isOnline()) return;
        screen(player).noteEnds = now() + Math.min(3000, ms);
        player.sendActionBar(text);
    }

    /** True while a note is showing: the earnings line waits. */
    public static boolean noteShowing(Player player) {
        Screen s = instance == null || player == null ? null : instance.screens.get(player.getUniqueId());
        return s != null && now() < s.noteEnds;
    }

    // ------------------------------------------------------------------

    /** True when this player's game has loaded the server's pack (glyph art would otherwise be boxes). */
    public boolean art(Player player) {
        return plugin.models().packOn() && plugin.boards() != null && plugin.boards().packLoaded(player);
    }

    private Screen screen(Player p) { return screens.computeIfAbsent(p.getUniqueId(), id -> new Screen()); }

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Screen s = screens.get(p.getUniqueId());
            if (s == null) continue;
            flush(p);
            redraw(p, s);
        }
    }

    private void flush(Player p) {
        Moment m = screen(p).queue.poll(now());
        if (m == null) return;
        p.showTitle(Title.title(m.title(), m.subtitle(), Title.Times.times(
                Duration.ofMillis(m.fadeInMs()), Duration.ofMillis(m.stayMs()), Duration.ofMillis(m.fadeOutMs()))));
        if (m.sound() != null) Assets.get().play(p, m.sound(), 1f, 1f);
    }

    /** The highest channel that may show now. The goal hides while the tutorial has its own step on screen. */
    private BarChannel top(Player p, Screen s) {
        BarChannel best = null;
        for (BarChannel c : s.bars.keySet()) best = c;       // EnumMap: in order, the last is the highest
        if (best == BarChannel.OBJECTIVE && plugin.tutorial() != null
                && plugin.tutorial().active(plugin.data().get(p.getUniqueId()))) return null;
        return best;
    }

    private void redraw(Player p, Screen s) {
        BarChannel top = top(p, s);
        if (top == null) {
            if (s.bar != null) p.hideBossBar(s.bar);
            s.bar = null;
            s.drawn = null;
            changed(p, s, null);
            return;
        }
        boolean art = art(p);
        BarView view = s.bars.get(top);
        if (view.equals(s.drawn) && art == s.drawnWithPack && top == s.shown && s.bar != null) return;
        // a bar added later sits lower: start a new one when the channel changes, so a boss is never under the old row
        if (s.bar != null && top != s.shown) {
            p.hideBossBar(s.bar);
            s.bar = null;
        }
        changed(p, s, top);
        s.bar = painter.paint(s.bar, view, art);
        s.drawn = view;
        s.drawnWithPack = art;
        p.showBossBar(s.bar);
    }

    private void changed(Player p, Screen s, BarChannel to) {
        boolean was = s.shown != null && s.shown.exclusive(), is = to != null && to.exclusive();
        s.shown = to;
        if (was != is && plugin.leveling() != null) {
            var data = plugin.data().get(p.getUniqueId());
            if (data != null) plugin.leveling().updateBar(p, data, true);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) { screens.remove(e.getPlayer().getUniqueId()); }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) { screens.remove(e.getPlayer().getUniqueId()); }

    private static long now() { return System.currentTimeMillis(); }
}
