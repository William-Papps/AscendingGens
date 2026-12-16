package com.ascendinggens.tribulation;

import com.abyssalgens.AbyssalGens;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.FxDriver;
import com.ascendinggens.fx.bukkit.FxPrefs;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.present.Presentation;
import com.ascendinggens.present.Priority;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.tribulation.sequence.Sequence;
import com.ascendinggens.tribulation.sequence.Sequences;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Runs the breakthrough ceremonies: who sees which one, how well, and when it must stop. One per cultivator; a newer one
 * replaces the older. It never touches the player: no teleport, no camera, no potion effect, no weather, no damage, and
 * nothing it spawns can be clicked or stood on. It ends early when the cultivator dies, leaves or walks far away.
 *
 * <p>The realm's reveal (title, chat, announcement) is handed in by the caller and always runs exactly once: at its
 * beat, or at once when the ceremony is cut short. Main thread only.
 */
public final class Ceremonies {

    private static final String HOLD = "tribulation";
    /** The time of day a tribulation brings: the sun is gone, the sky is deep, the ground can still be seen. */
    private static final long DUSK = 12_750;

    private static final class Running {
        WorldFx fx;
        Player player;
        Location home;
        final Set<UUID> watching = new HashSet<>();
    }

    private final AbyssalGens plugin;
    private final Map<UUID, Running> running = new HashMap<>();
    private final Map<UUID, Long> lastSmall = new HashMap<>();

    private boolean enabled = true, darkSky = true, stageUps = true, prestiges = true;
    private double density = 1, spectatorRadius = 48, leash = 48;
    private Quality spectatorQuality = Quality.REDUCED;
    private final Map<String, String> overrides = new HashMap<>();

    Ceremonies(AbyssalGens plugin) { this.plugin = plugin; }

    void load(YamlConfiguration y) {
        enabled = y.getBoolean("presentation.enabled", true);
        density = Math.max(0.2, Math.min(1.5, y.getDouble("presentation.density", 1)));
        darkSky = y.getBoolean("presentation.dark-sky", true);
        leash = Math.max(16, y.getDouble("presentation.leash", 48));
        spectatorRadius = Math.max(0, y.getDouble("presentation.spectators.radius", 48));
        spectatorQuality = Quality.parse(y.getString("presentation.spectators.quality"), Quality.REDUCED);
        stageUps = y.getBoolean("presentation.small.stage-up", true);
        prestiges = y.getBoolean("presentation.small.prestige", true);
        overrides.clear();
        var o = y.getConfigurationSection("presentation.sequences");
        if (o != null) for (String k : o.getKeys(false)) {
            String id = o.getString(k, "");
            if (Sequences.ids().contains(id)) overrides.put(k, id);
            else plugin.getLogger().warning("tribulations.yml: unknown sequence '" + id + "' for " + k + " (known: " + Sequences.ids() + ")");
        }
    }

    void start() { Bukkit.getScheduler().runTaskTimer(plugin, this::watch, 10, 10); }

    /** Stops ceremonies whose cultivator is gone. Quitting and shutdown are handled by the effect driver. */
    private void watch() {
        for (Running r : Map.copyOf(running).values()) {
            Location now = r.player.getLocation();
            if (!r.player.isOnline() || r.player.isDead() || now.getWorld() != r.home.getWorld() || now.distanceSquared(r.home) > leash * leash) {
                plugin.fx().runtime().cancel(r.fx);
            }
        }
        long old = System.currentTimeMillis() - 60_000;
        lastSmall.values().removeIf(t -> t < old);
    }

    /** True while a player's own ceremony is playing. */
    public boolean active(Player p) { return running.containsKey(p.getUniqueId()); }

    /** Whether this player would get a ceremony now (their settings, the server's). */
    public boolean wanted(Player p) {
        if (!enabled || plugin.fx() == null || !plugin.realms().animation()) return false;
        FxPrefs prefs = plugin.fx().prefs(p.getUniqueId());
        return prefs.ceremony != FxPrefs.Ceremony.OFF && !prefs.ownOff;
    }

    /**
     * Plays the ceremony of a realm for a player.
     *
     * @param style  full or short; null = the player's own choice
     * @param reveal runs once, at the reveal
     * @return ticks until the reveal, or -1 when nothing plays (then {@code reveal} was not and will not be run)
     */
    public int begin(Player p, Realm realm, int waves, FxPrefs.Ceremony style, Runnable reveal) {
        if (!enabled || plugin.fx() == null || (style == null && !wanted(p))) return -1;
        if (style == null) style = plugin.fx().prefs(p.getUniqueId()).ceremony;
        Sequence seq = style == FxPrefs.Ceremony.SHORT ? Sequences.flourish() : Sequences.of(realm.key(), overrides.get(realm.key()));
        stop(p);
        Running r = new Running();
        r.player = p;
        r.home = p.getLocation();
        Score score = play(r, p::getLocation, r.home, realm, waves, seq, new Once(reveal));
        if (score == null) return -1;
        running.put(p.getUniqueId(), r);
        if (Presentation.get() != null) Presentation.get().hold(p, HOLD, Priority.TRIBULATION, score.revealTick() * 50L + 3000);
        return score.revealTick();
    }

    /** A ceremony for nobody at a place, seen the way bystanders see one (developer preview). */
    public boolean standIn(Location at, Realm realm, int waves) {
        Location fixed = at.clone();
        Sequence seq = Sequences.of(realm.key(), overrides.get(realm.key()));
        return enabled && plugin.fx() != null && play(new Running(), () -> fixed, fixed, realm, waves, seq, new Once(() -> {})) != null;
    }

    private Score play(Running r, Supplier<Location> who, Location at, Realm realm, int waves, Sequence seq, Once once) {
        Scene scene = Scene.plan(who, realm, Sequences.glyph(realm.key()), waves, density, at, seq.distance(), seq.height());
        if (scene.cramped && seq != Sequences.flourish()) {
            // no room for it here: the short version works at arm's length
            seq = Sequences.flourish();
            scene = Scene.plan(who, realm, scene.glyph, waves, density, at, seq.distance(), seq.height());
        }
        Score score = seq.compose(scene);
        score.at(0, (ctx, t) -> ctx.onCleanup(() -> ended(r, once)));
        score.at(score.revealTick(), (ctx, t) -> revealed(r, once));
        dusk(score, seq, r.player);
        // nobody watches two at once: not during their own, and only the first of their neighbours'
        FxDriver.Audience audience = (viewer, prefs, mine, distance, standard) -> {
            if (mine) return standard;
            if (distance > spectatorRadius || active(viewer) || watching(viewer.getUniqueId())) return null;
            r.watching.add(viewer.getUniqueId());
            return standard.ordinal() > spectatorQuality.ordinal() ? spectatorQuality : standard;
        };
        r.fx = plugin.fx().play(score.build(), r.player, scene.focus.clone(), 95, false, audience);
        return r.fx == null ? null : score;
    }

    private boolean watching(UUID id) {
        for (Running r : running.values()) if (r.watching.contains(id)) return true;
        return false;
    }

    /**
     * Dusk falls for the cultivator while heaven is angry, and day comes back with the new realm. It is their own sky
     * only ({@code setPlayerTime}): the world's clock, the weather and everybody else's sky stay as they are. At night
     * there is nothing to darken, so nothing happens.
     */
    private void dusk(Score score, Sequence seq, Player owner) {
        int from = seq.dusk(), out = Math.min(score.revealTick() + 30, score.length() - 46);
        if (!darkSky || owner == null || from < 0 || out < from + 57) return;
        long day = owner.getWorld().getTime();
        if (day > DUSK - 600 || owner.getPlayerTimeOffset() != 0 || !owner.isPlayerTimeRelative()) return;
        Curve sky = Curve.from(from, 0).to(from + 56, 1, Ease.IN_OUT_SINE).hold(out).to(out + 44, 0, Ease.IN_OUT_SINE).build();
        score.at(from, (ctx, t) -> ctx.onCleanup(owner::resetPlayerTime));
        score.every(from, out + 44, 1, Quality.MINIMAL, (ctx, t) -> {
            int now = from + t;
            if (now > from + 58 && now < out && now % 20 != 0) return;
            owner.setPlayerTime(Math.round(day + (DUSK - day) * sky.at(now)), false);
        });
    }

    private void revealed(Running r, Once once) {
        if (r.player != null && Presentation.get() != null) Presentation.get().release(r.player, HOLD);
        once.run();
    }

    private void ended(Running r, Once once) {
        if (r.player != null && running.get(r.player.getUniqueId()) == r) running.remove(r.player.getUniqueId());
        // while the server stops there is nobody left to tell
        if (plugin.isEnabled()) revealed(r, once);
    }

    /** Ends a player's ceremony now; its reveal still happens. */
    public void stop(Player p) {
        Running r = running.get(p.getUniqueId());
        if (r != null) plugin.fx().runtime().cancel(r.fx);
    }

    /** Everything that is playing, cut short (an admin, a test). */
    public void stopAll() { for (Running r : Map.copyOf(running).values()) plugin.fx().runtime().cancel(r.fx); }

    // ------------------------------------------------------------------ the small ones

    /** A stage within a realm: one second of light at the feet. Ordinary prestiges get even less. Both are throttled. */
    public void small(Player p, Realm realm, boolean stage) {
        if (!enabled || plugin.fx() == null || !(stage ? stageUps : prestiges) || active(p)) return;
        long now = System.currentTimeMillis();
        Long last = lastSmall.get(p.getUniqueId());
        if (last != null && now - last < (stage ? 1500 : 3000)) return;
        lastSmall.put(p.getUniqueId(), now);
        int rgb = Integer.parseInt(realm.color().replace("#", ""), 16);
        Score score = new Score(stage ? "stage_up" : "prestige_ring", 1, 2, 3, stage ? 26 : 16);
        score.at(0, (ctx, t) -> {
            WorldFx fx = (WorldFx) ctx;
            Location at = p.getLocation();
            Stagecraft.pulse(fx, at, rgb, 0.8, stage ? 6.5 : 3.6, stage ? 16 : 12, Quality.MINIMAL);
            if (!stage) return;
            Light.of(fx, "vfx.trib.sigil_inner").follow(() -> p.getLocation().add(0, 0.07, 0)).flat().color(rgb).spin(2.5f, 0).life(24)
                    .size(Curve.from(0.4).to(8, 2.8, Ease.OUT_BACK).hold(16).to(24, 3.6).build()).alpha(Stagecraft.fade(0.85, 4, 24, 10)).show();
            Stagecraft.motes(fx, at, rgb, 9, 1.9, 1.1, 24, Quality.REDUCED, new Random());
        });
        // for themselves only: a busy mine must not fill with other people's rings
        plugin.fx().play(score.build(), p, p.getLocation(), 30, false, (viewer, prefs, mine, d, q) -> mine ? q : null);
    }

    /** Runs something at most once. */
    private static final class Once {
        private Runnable body;

        Once(Runnable body) { this.body = body; }

        void run() {
            Runnable b = body;
            body = null;
            if (b != null) b.run();
        }
    }
}
