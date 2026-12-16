package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.ActivationGuard;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxRuntime;
import com.ascendinggens.fx.Quality;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The Bukkit side of the spiritual technique animation framework: ticks the {@link FxRuntime}, owns the entity and
 * particle budgets, each player's animation settings, the recursion guard, and the orphan sweep.
 *
 * <p>Config (config.yml, all optional):
 * <pre>
 * fx:
 *   enabled: true
 *   default-quality: FULL        # CINEMATIC (FULL) | STANDARD (REDUCED) | MINIMAL; players choose their own with /fx
 *   view-distance: 64            # blocks; players further away don't receive the effect at all
 *   detail-distance: 40          # beyond this a viewer gets the effect one quality level lower
 *   ultimate-view-distance: 96   # view distance for effects of priority 90+ (ultimates are seen from afar)
 *   max-active: 64               # effects playing server-wide
 *   max-per-player: 3
 *   max-entities: 900            # fx display entities alive server-wide (low-priority effects stop at 60% of it)
 *   max-particles-per-tick: 6000 # particles sent per tick, all viewers together
 *   slow-tick-ms: 2.0            # average fx time per tick above which new effects drop to STANDARD (x2: MINIMAL)
 *   guard: {max-depth: 3, min-gap-ticks: 2}
 * </pre>
 *
 * <p>Every viewer gets the effect at their own quality: displays, particles and sounds carry the lowest quality that
 * still shows them, and each one is only sent to the viewers at that quality or better. The effect itself runs once.
 */
public final class FxDriver implements Listener {

    private final Plugin plugin;
    private final NamespacedKey tagKey;
    private final FxRuntime runtime;
    private ActivationGuard guard;
    /** Settings of players without a stored profile (tests, before profiles load). */
    private final Map<UUID, FxPrefs> local = new ConcurrentHashMap<>();
    private Function<UUID, FxPrefs> prefsSource = id -> local.computeIfAbsent(id, k -> new FxPrefs());
    private Consumer<UUID> prefsChanged = id -> {};

    private boolean enabled;
    private Quality defaultQuality;
    private double viewDistance, detailDistance, ultimateViewDistance;
    private int maxEntities;
    private int maxParticlesPerTick;

    private int entities;
    private int particlesThisTick;
    private long particlesTotal, particlesDropped, entitiesDenied, orphansRemoved, entitiesPeak;
    private BukkitTask task;

    public FxDriver(Plugin plugin) {
        this.plugin = plugin;
        this.tagKey = new NamespacedKey(plugin, "fx");
        this.runtime = new FxRuntime(plugin.getLogger(), 64, 3, 2_000_000);
        reload();
    }

    public void reload() {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("fx");
        if (c == null) c = plugin.getConfig().createSection("fx");
        enabled = c.getBoolean("enabled", true);
        defaultQuality = Quality.parse(c.getString("default-quality"), Quality.FULL);
        viewDistance = c.getDouble("view-distance", 64);
        detailDistance = c.getDouble("detail-distance", 40);
        ultimateViewDistance = Math.max(viewDistance, c.getDouble("ultimate-view-distance", 96));
        maxEntities = c.getInt("max-entities", 900);
        maxParticlesPerTick = c.getInt("max-particles-per-tick", 6000);
        runtime.limits(c.getInt("max-active", 64), c.getInt("max-per-player", 3),
                (long) (c.getDouble("slow-tick-ms", 2.0) * 1_000_000));
        guard = new ActivationGuard(c.getInt("guard.max-depth", 3), c.getInt("guard.min-gap-ticks", 2));
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) sweep(e);
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // `/tick freeze` pauses effects with the rest of the world (and `/tick step` advances them), so an
            // animation can be inspected frame by frame; the client pauses display interpolation the same way
            if (!Bukkit.getServerTickManager().isRunningNormally()) return;
            particlesThisTick = 0;
            runtime.tick();
        }, 1L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        runtime.shutdown();
    }

    /** Stores the players' settings in their profiles instead of in memory. */
    public void prefs(Function<UUID, FxPrefs> source, Consumer<UUID> changed) {
        this.prefsSource = source;
        this.prefsChanged = changed;
    }

    // ------------------------------------------------------------------ playing

    /**
     * Plays a choreography at a location for everyone nearby. Returns null (and does nothing) when effects are
     * disabled, nobody can see it, or a budget is full. Never let gameplay depend on the return value.
     */
    public WorldFx play(Choreography choreography, Player owner, Location at) {
        return play(choreography, owner, at, 50, false);
    }

    /** @param withoutViewers admin/testing only: play even if nobody can see it (entities still spawn and clean up). */
    public WorldFx play(Choreography choreography, Player owner, Location at, boolean withoutViewers) {
        return play(choreography, owner, at, 50, withoutViewers);
    }

    /**
     * @param priority 0-100: how important the effect is. Ultimates (90+) are seen from further away and may use the
     *                 whole entity budget; everyday procs stop spawning displays when the budget is 60% used.
     */
    public WorldFx play(Choreography choreography, Player owner, Location at, int priority, boolean withoutViewers) {
        return play(choreography, owner, at, priority, withoutViewers, prefs -> true);
    }

    /** Decides who watches an effect, and how well. */
    @FunctionalInterface
    public interface Audience {
        /**
         * @param standard the quality this player would get by the usual rules (their settings, distance, server load)
         * @return the quality they get, or null to leave them out
         */
        Quality admit(Player player, FxPrefs prefs, boolean owner, double distance, Quality standard);
    }

    /** {@code wanted} leaves out viewers whose own settings say they don't want this particular effect. */
    public WorldFx play(Choreography choreography, Player owner, Location at, int priority, boolean withoutViewers,
                        Predicate<FxPrefs> wanted) {
        return play(choreography, owner, at, priority, withoutViewers, (p, prefs, mine, d, q) -> wanted.test(prefs) ? q : null);
    }

    /** As above, with a rule of its own for who watches (ceremonies). Players who turned effects off are never asked. */
    public WorldFx play(Choreography choreography, Player owner, Location at, int priority, boolean withoutViewers, Audience audience) {
        if (!enabled || at.getWorld() == null) return null;
        UUID ownerId = owner == null ? null : owner.getUniqueId();
        double range = priority >= 90 ? ultimateViewDistance : viewDistance;
        Quality cap = runtime.loadCap();
        List<WorldFx.Viewer> viewers = new ArrayList<>();
        Quality best = null;
        for (Player p : at.getWorld().getPlayers()) {
            double d2 = p.getLocation().distanceSquared(at);
            if (d2 > range * range) continue;
            FxPrefs prefs = prefsSource.apply(p.getUniqueId());
            boolean mine = p.getUniqueId().equals(ownerId);
            if (mine ? prefs.ownOff : prefs.othersOff) continue;
            Quality q = mine ? prefs.own : prefs.others;
            if (q == null) q = defaultQuality;
            // far away the small layers can't be seen anyway: one level lower (never for the caster)
            if (!mine && d2 > detailDistance * detailDistance && q != Quality.MINIMAL) q = Quality.values()[q.ordinal() - 1];
            if (q.ordinal() > cap.ordinal()) q = cap;
            q = audience.admit(p, prefs, mine, Math.sqrt(d2), q);
            if (q == null) continue;
            viewers.add(new WorldFx.Viewer(p, q, prefs.reduceFlash, prefs.volume));
            if (best == null || q.ordinal() > best.ordinal()) best = q;
        }
        if (viewers.isEmpty()) {
            if (!withoutViewers) return null;
            best = runtime.cap(defaultQuality);
        }
        return runtime.play(new WorldFx(this, choreography, ownerId, best, at, viewers, priority));
    }

    // ------------------------------------------------------------------ player settings

    public FxPrefs prefs(UUID player) {
        return prefsSource.apply(player);
    }

    /** Call after changing a player's {@link FxPrefs} so they are saved. */
    public void prefsChanged(UUID player) {
        prefsChanged.accept(player);
    }

    /** The quality a player sees their own techniques at. */
    public Quality quality(UUID player) {
        Quality q = prefsSource.apply(player).own;
        return q == null ? defaultQuality : q;
    }

    /** Sets both the player's own and other players' quality (the simple /fx quality switch). */
    public void setQuality(UUID player, Quality q) {
        FxPrefs p = prefsSource.apply(player);
        p.own = q;
        p.others = q;
        p.ownOff = false;
        p.othersOff = false;
        prefsChanged.accept(player);
    }

    public void setOff(UUID player, boolean value) {
        FxPrefs p = prefsSource.apply(player);
        p.ownOff = value;
        p.othersOff = value;
        prefsChanged.accept(player);
    }

    public boolean isOff(UUID player) {
        FxPrefs p = prefsSource.apply(player);
        return p.ownOff && p.othersOff;
    }

    public Quality defaultQuality() { return defaultQuality; }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        runtime.cancelOwner(id);
        guard.forget(id);
        local.remove(id);
    }

    /** A world going away takes its effects with it (their entities would otherwise outlive the effect). */
    @EventHandler
    public void onWorldUnload(WorldUnloadEvent event) {
        for (var fx : runtime.active()) {
            if (fx instanceof WorldFx w && w.world() == event.getWorld()) runtime.cancel(fx);
        }
    }

    // ------------------------------------------------------------------ budgets

    /** Low-priority effects may only fill 60% of the entity budget, so an ultimate always has room. */
    boolean reserveEntity(int priority) {
        int limit = priority >= 90 ? maxEntities : (int) (maxEntities * (0.6 + 0.4 * Math.max(0, priority) / 90.0));
        if (entities >= limit) {
            entitiesDenied++;
            return false;
        }
        entities++;
        if (entities > entitiesPeak) entitiesPeak = entities;
        return true;
    }

    void releaseEntity() {
        if (entities > 0) entities--;
    }

    /** Returns how many of {@code wanted} particles may be sent this tick. */
    int takeParticles(int wanted) {
        int left = maxParticlesPerTick - particlesThisTick;
        int n = Math.max(0, Math.min(wanted, left));
        particlesThisTick += n;
        particlesTotal += n;
        particlesDropped += wanted - n;
        return n;
    }

    // ------------------------------------------------------------------ orphan safety

    void tag(Entity e) {
        e.getPersistentDataContainer().set(tagKey, PersistentDataType.BYTE, (byte) 1);
    }

    /** Fx entities are never saved (setPersistent(false)); this also removes any that survived a crash. */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity e : event.getEntities()) sweep(e);
    }

    private void sweep(Entity e) {
        if (e.getPersistentDataContainer().has(tagKey, PersistentDataType.BYTE) && !isOurs(e)) {
            e.remove();
            orphansRemoved++;
        }
    }

    private boolean isOurs(Entity e) {
        // Entities of effects that are still playing are not orphans.
        for (var fx : runtime.active()) {
            if (fx instanceof WorldFx w && w.owns(e)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ access

    public Plugin plugin() { return plugin; }

    public FxRuntime runtime() { return runtime; }

    public ActivationGuard guard() { return guard; }

    public int entityCount() { return entities; }

    public String stats() {
        return runtime.stats() + String.format(" | entities %d/%d (peak %d, denied %d) | particles sent %d, dropped %d | orphans removed %d | guard refused %d",
                entities, maxEntities, entitiesPeak, entitiesDenied, particlesTotal, particlesDropped, orphansRemoved, guard.refused());
    }
}
