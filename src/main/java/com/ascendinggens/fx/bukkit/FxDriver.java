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
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Bukkit side of the spiritual technique animation framework: ticks the {@link FxRuntime}, owns the entity and
 * particle budgets, each player's animation setting, the recursion guard, and the orphan sweep.
 *
 * <p>Config (config.yml, all optional):
 * <pre>
 * fx:
 *   enabled: true
 *   default-quality: FULL        # FULL | REDUCED | MINIMAL | OFF is a per-player choice (/fx quality off)
 *   view-distance: 48            # blocks; players further away don't receive the effect at all
 *   max-active: 64               # effects playing server-wide
 *   max-per-player: 3
 *   max-entities: 400            # fx display entities alive server-wide
 *   max-particles-per-tick: 4000 # particles sent per tick, all viewers together
 *   slow-tick-ms: 2.0            # average fx time per tick above which new effects drop to REDUCED (x2: MINIMAL)
 *   guard: {max-depth: 3, min-gap-ticks: 2}
 * </pre>
 */
public final class FxDriver implements Listener {

    private final Plugin plugin;
    private final NamespacedKey tagKey;
    private final FxRuntime runtime;
    private ActivationGuard guard;
    private final Map<UUID, Quality> quality = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> off = new ConcurrentHashMap<>();

    private boolean enabled;
    private Quality defaultQuality;
    private double viewDistanceSq;
    private int maxEntities;
    private int maxParticlesPerTick;

    private int entities;
    private int particlesThisTick;
    private long particlesTotal, particlesDropped, entitiesDenied, orphansRemoved;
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
        double vd = c.getDouble("view-distance", 48);
        viewDistanceSq = vd * vd;
        maxEntities = c.getInt("max-entities", 400);
        maxParticlesPerTick = c.getInt("max-particles-per-tick", 4000);
        runtime.limits(c.getInt("max-active", 64), c.getInt("max-per-player", 3),
                (long) (c.getDouble("slow-tick-ms", 2.0) * 1_000_000));
        guard = new ActivationGuard(c.getInt("guard.max-depth", 3), c.getInt("guard.min-gap-ticks", 2));
    }

    public void start() {
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (World w : Bukkit.getWorlds()) for (Entity e : w.getEntities()) sweep(e);
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            particlesThisTick = 0;
            runtime.tick();
        }, 1L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        runtime.shutdown();
    }

    // ------------------------------------------------------------------ playing

    /**
     * Plays a choreography at a location for everyone nearby. Returns null (and does nothing) when effects are
     * disabled, nobody can see it, or a budget is full. Never let gameplay depend on the return value.
     */
    public WorldFx play(Choreography choreography, Player owner, Location at) {
        return play(choreography, owner, at, false);
    }

    /** @param withoutViewers admin/testing only: play even if nobody can see it (entities still spawn and clean up). */
    public WorldFx play(Choreography choreography, Player owner, Location at, boolean withoutViewers) {
        return play(choreography, owner, at, withoutViewers, null, -1);
    }

    /**
     * @param viewerFilter extra condition on who sees it (null = everyone in range)
     * @param range        view distance in blocks for this effect (-1 = the configured view-distance)
     */
    public WorldFx play(Choreography choreography, Player owner, Location at, boolean withoutViewers,
                        java.util.function.Predicate<Player> viewerFilter, double range) {
        if (!enabled || at.getWorld() == null) return null;
        double rangeSq = range < 0 ? viewDistanceSq : range * range;
        List<Player> viewers = new ArrayList<>();
        Quality best = null;
        for (Player p : at.getWorld().getPlayers()) {
            if (p.getLocation().distanceSquared(at) > rangeSq || off.getOrDefault(p.getUniqueId(), false)) continue;
            if (viewerFilter != null && !viewerFilter.test(p)) continue;
            viewers.add(p);
            Quality q = quality(p.getUniqueId());
            if (best == null || q.ordinal() > best.ordinal()) best = q;
        }
        if (viewers.isEmpty()) {
            if (!withoutViewers) return null;
            best = defaultQuality;
        }
        // Quality is per effect: the best any viewer asked for, capped by server load.
        Quality q = runtime.cap(best);
        UUID ownerId = owner == null ? null : owner.getUniqueId();
        return runtime.play(new WorldFx(this, choreography, ownerId, q, at, viewers));
    }

    // ------------------------------------------------------------------ player settings

    public Quality quality(UUID player) {
        return quality.getOrDefault(player, defaultQuality);
    }

    public void setQuality(UUID player, Quality q) {
        quality.put(player, q);
        off.remove(player);
    }

    public void setOff(UUID player, boolean value) {
        if (value) off.put(player, true); else off.remove(player);
    }

    public boolean isOff(UUID player) {
        return off.getOrDefault(player, false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        runtime.cancelOwner(id);
        guard.forget(id);
    }

    // ------------------------------------------------------------------ budgets

    boolean reserveEntity() {
        if (entities >= maxEntities) {
            entitiesDenied++;
            return false;
        }
        entities++;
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
            if (fx instanceof WorldFx w && w.origin().getWorld() == e.getWorld()) {
                for (Player v : w.viewers()) if (v.canSee(e)) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ access

    public Plugin plugin() { return plugin; }

    public FxRuntime runtime() { return runtime; }

    public ActivationGuard guard() { return guard; }

    public int entityCount() { return entities; }

    public String stats() {
        return runtime.stats() + String.format(" | entities %d/%d (denied %d) | particles sent %d, dropped %d | orphans removed %d | guard refused %d",
                entities, maxEntities, entitiesDenied, particlesTotal, particlesDropped, orphansRemoved, guard.refused());
    }
}
