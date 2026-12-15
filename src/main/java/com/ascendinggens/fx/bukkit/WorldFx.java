package com.ascendinggens.fx.bukkit;

import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxInstance;
import com.ascendinggens.fx.Quality;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * An effect playing at a place in a world. Gives cues the world-facing helpers: who can see it and at which quality,
 * display entities that only those viewers receive and that are always removed, tweened displays ({@link Actor}),
 * quality-scaled particles and sounds.
 *
 * <p>Viewers are fixed when the effect starts (players in range who have not turned effects off). That keeps
 * a 2-second animation from popping in half-way for someone who walks up. Each viewer has their own quality: every
 * display, particle burst and sound names the lowest quality that still gets it ("tier"), and is only sent to the
 * viewers at that quality or better. The effect's own {@link #quality()} is the best quality any viewer has.
 */
public final class WorldFx extends FxInstance {

    /** One player watching the effect: their quality for it, and their flash and volume settings. */
    public record Viewer(Player player, Quality quality, boolean reduceFlash, float volume) {}

    /** Particles nearer than this to a viewer's eyes are not sent to that viewer. */
    private static final double FACE = 1.6;

    private final FxDriver driver;
    private final Location origin;
    private final List<Viewer> viewers;
    private final List<Player> players;
    private final int priority;
    private final Map<Entity, Boolean> live = new IdentityHashMap<>();
    private final List<Ticker> actors = new ArrayList<>();
    private final List<Ticker> newActors = new ArrayList<>();

    WorldFx(FxDriver driver, Choreography choreography, UUID owner, Quality quality, Location origin, List<Viewer> viewers, int priority) {
        super(choreography, owner, quality);
        this.driver = driver;
        this.origin = origin.clone();
        this.viewers = List.copyOf(viewers);
        this.players = this.viewers.stream().map(Viewer::player).toList();
        this.priority = priority;
        onCleanup(this::removeAll);
    }

    /** A copy of where the effect is centred. */
    public Location origin() { return origin.clone(); }

    public World world() { return origin.getWorld(); }

    public List<Player> viewers() { return players; }

    public List<Viewer> viewerSettings() { return viewers; }

    @Override public int priority() { return priority; }

    boolean owns(Entity e) { return live.containsKey(e); }

    // ------------------------------------------------------------------ display entities

    /** A display for every viewer (see {@link #spawn(Location, Class, Quality, boolean, Consumer)}). */
    public <T extends Display> T spawn(Location at, Class<T> type, Consumer<T> setup) {
        return spawn(at, type, Quality.MINIMAL, false, setup);
    }

    /**
     * Spawns a display entity that only this effect's viewers at {@code tier} or better see. It is not saved with the
     * chunk, is tagged so a crash can't leave it behind (removed on the next load), counts against the server's entity
     * budget and is removed when the effect ends (or earlier with {@link #despawn}). Returns null when nobody would see
     * it or the entity budget is full: the cue should just skip it.
     *
     * @param flash true for bright full-view flashes: viewers with "reduce flash" don't get it
     */
    public <T extends Display> T spawn(Location at, Class<T> type, Quality tier, boolean flash, Consumer<T> setup) {
        // Never load a chunk (synchronously) just to show an effect.
        if (finished() || at.getWorld() == null || !at.isChunkLoaded()) return null;
        if (!quality().allows(tier)) return null;
        if (!driver.reserveEntity(priority)) return null;
        T entity;
        try {
            entity = at.getWorld().spawn(at, type, e -> {
                e.setPersistent(false);
                e.setVisibleByDefault(false);
                driver.tag(e);
                if (setup != null) setup.accept(e);
            });
        } catch (RuntimeException ex) {
            driver.releaseEntity();
            throw ex;
        }
        live.put(entity, Boolean.TRUE);
        for (Viewer v : viewers) {
            if (v.quality().allows(tier) && !(flash && v.reduceFlash()) && v.player().isOnline()) v.player().showEntity(driver.plugin(), entity);
        }
        return entity;
    }

    /** Removes one of this effect's displays now and frees its budget slot. */
    public void despawn(Entity entity) {
        if (entity == null || live.remove(entity) == null) return;
        if (entity.isValid()) entity.remove();
        driver.releaseEntity();
    }

    private void removeAll() {
        for (Entity e : live.keySet()) {
            if (e.isValid()) e.remove();
            driver.releaseEntity();
        }
        live.clear();
        actors.clear();
        newActors.clear();
    }

    // ------------------------------------------------------------------ actors (tweened displays)

    /** Animates an existing display of this effect for {@code life} ticks; it is removed afterwards. */
    public Actor actor(Display display, int life, int step, Actor.Motion motion) {
        if (display == null) return null;
        Actor a = new Actor(this, display, life, step, motion);
        newActors.add(a);
        return a;
    }

    /**
     * An item display of an asset, full-bright, animated by {@code motion} for {@code life} ticks. The display sits at
     * {@code anchor} and never teleports: the motion's translation is relative to it (keep it within ~60 blocks).
     * Returns null when it isn't shown (tier, budget).
     */
    public Actor sprite(String assetId, Location anchor, Quality tier, Display.Billboard billboard, int life, int step, Actor.Motion motion) {
        return sprite(assetId, anchor, tier, false, billboard, life, step, motion);
    }

    /**
     * Upright sprite models are squashed this much in height and stood up here (art/vfx/kit.py explains why: it is what
     * keeps a glowing sprite at full brightness from every side). Flat sprites lie in the y = 0 plane and do not notice.
     */
    public static final float STAND = 32f;

    public Actor sprite(String assetId, Location anchor, Quality tier, boolean flash, Display.Billboard billboard, int life, int step, Actor.Motion motion) {
        Actor.Motion stood = (age, m) -> {
            motion.at(age, m);
            m.scale(1, STAND, 1);
        };
        org.joml.Matrix4f m0 = new org.joml.Matrix4f();
        stood.at(0, m0);
        // a billboard is carried by its entity (see Actor#carry); a fixed sprite stays at the anchor and is translated
        boolean carried = billboard != Display.Billboard.FIXED;
        Location base = flat(anchor), at = base;
        if (carried) {
            org.joml.Vector3f t0 = m0.getTranslation(new org.joml.Vector3f());
            m0.setTranslation(0, 0, 0);
            at = base.clone().add(t0.x, t0.y, t0.z);
        }
        ItemDisplay d = spawn(at, ItemDisplay.class, tier, flash, e -> {
            e.setItemStack(Assets.get().item(assetId));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setBillboard(billboard);
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(Actor.decompose(m0));
            e.setViewRange(4.0f);
            e.setShadowRadius(0);
        });
        Actor a = actor(d, life, step, stood);
        if (a != null && carried) a.carry(base);
        return a;
    }

    /** A 3D model (a rig bone used on its own, a prop) animated by a motion: like a sprite, but nothing is stood up. */
    public Actor model(String assetId, Location anchor, Quality tier, int life, int step, Actor.Motion motion) {
        org.joml.Matrix4f m0 = new org.joml.Matrix4f();
        motion.at(0, m0);
        ItemDisplay d = spawn(flat(anchor), ItemDisplay.class, tier, false, e -> {
            e.setItemStack(Assets.get().item(assetId));
            e.setBrightness(new Display.Brightness(15, 15));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setTransformation(Actor.decompose(m0));
            e.setViewRange(4.0f);
            e.setShadowRadius(0);
        });
        return actor(d, life, step, motion);
    }

    /** A block display (a 1x1x1 cube whose corner is the origin: centre it in the motion) animated like a sprite. */
    public Actor block(BlockData data, Location anchor, Quality tier, int life, int step, Actor.Motion motion) {
        org.joml.Matrix4f m0 = new org.joml.Matrix4f();
        motion.at(0, m0);
        BlockDisplay d = spawn(flat(anchor), BlockDisplay.class, tier, false, e -> {
            e.setBlock(data);
            // lit as in daylight wherever it flies (a display takes the light of the block its entity stands in: the ground)
            e.setBrightness(new Display.Brightness(13, 15));
            e.setTransformation(Actor.decompose(m0));
            e.setViewRange(3.0f);
            e.setShadowRadius(0);
        });
        return actor(d, life, step, motion);
    }

    /** Something of this effect that moves every tick (an {@link Actor}, a rig, a creature) until it reports it is done. */
    @FunctionalInterface
    public interface Ticker {
        /** One server tick; true when finished. */
        boolean tick();
    }

    /** Runs {@code ticker} every tick from now on, after the cues, until it returns true or the effect ends. */
    public <T extends Ticker> T add(T ticker) {
        newActors.add(ticker);
        return ticker;
    }

    static Location flat(Location at) {
        Location l = at.clone();
        l.setYaw(0);
        l.setPitch(0);
        return l;
    }

    @Override
    protected void afterCues() {
        if (!newActors.isEmpty()) {
            actors.addAll(newActors);
            newActors.clear();
        }
        for (Iterator<Ticker> it = actors.iterator(); it.hasNext(); ) {
            if (it.next().tick()) it.remove();
        }
    }

    // ------------------------------------------------------------------ particles

    /** Particles for every viewer, the count scaled by each viewer's quality and the server's particle budget. */
    public void particle(Particle particle, Location at, int count, double spread, double speed) {
        particle(particle, at, count, spread, speed, null);
    }

    public <D> void particle(Particle particle, Location at, int count, double spread, double speed, D data) {
        particle(particle, at, count, spread, spread, spread, speed, data, Quality.MINIMAL);
    }

    /** Particles only for viewers at {@code tier} or better, with a spread per axis. */
    public <D> void particle(Particle particle, Location at, int count, double sx, double sy, double sz, double speed, D data, Quality tier) {
        if (count <= 0) return;
        boolean flash = particle == Particle.FLASH;
        for (Viewer v : viewers) {
            Player p = v.player();
            if (!v.quality().allows(tier) || !p.isOnline() || p.getWorld() != at.getWorld()) continue;
            if (flash && v.reduceFlash()) continue;
            // not in the viewer's own face: a particle a block from the camera is a screen-sized blob (motes that
            // fly to the cultivator end at their chest); everybody else still sees it
            if (!flash && p.getEyeLocation().distanceSquared(at) < FACE * FACE) continue;
            int allowed = driver.takeParticles(v.quality().scale(count));
            if (allowed <= 0) return;
            p.spawnParticle(particle, at, allowed, sx, sy, sz, speed, data);
        }
    }

    /** A screen flash (vanilla FLASH particle) for viewers who have not asked for reduced flashes. */
    public void flash(Location at, Color color) {
        particle(Particle.FLASH, at, 1, 0, 0, color);
    }

    // ------------------------------------------------------------------ sounds

    /** The furthest a caster hears their own technique from, in blocks: a long cast would otherwise be silent. */
    private static final double EARSHOT = 8;

    /** Where a caster hears something that happens at {@code at}: the same direction, at most {@link #EARSHOT} away. */
    public static Location heard(Player p, Location at) {
        Location ear = p.getEyeLocation();
        if (ear.getWorld() != at.getWorld()) return at;
        double d = ear.distance(at);
        return d <= EARSHOT ? at : ear.add(at.clone().subtract(ear).toVector().multiply(EARSHOT / d));
    }

    /**
     * The caster hears a far cast (a long line into the lake) as if it happened {@link #EARSHOT} blocks away: the whole
     * effect is moved by the same step, so its own distances stay. Casts close by and everybody else: unchanged.
     */
    private Location ears(Player p, Location at) {
        if (!p.getUniqueId().equals(owner()) || origin.getWorld() != p.getWorld()) return at;
        Location ear = p.getEyeLocation();
        if (ear.distanceSquared(at) <= EARSHOT * EARSHOT || ear.distanceSquared(origin) <= EARSHOT * EARSHOT) return at;
        return at.clone().add(heard(p, origin).subtract(origin));
    }

    /** A sound asset (assets.yml sounds:) to everyone watching: the pack's sound, or its vanilla fallback. */
    public void sound(String assetId, Location at, float volume, float pitch) {
        var assets = Assets.get();
        String key = assets == null ? "minecraft:block.note_block.chime" : assets.sound(assetId);
        for (Viewer v : viewers) {
            Player p = v.player();
            if (v.volume() <= 0.01f || !p.isOnline() || p.getWorld() != at.getWorld()) continue;
            p.playSound(ears(p, at), key, SoundCategory.PLAYERS, volume * v.volume(), pitch);
        }
    }

    public void sound(Sound sound, Location at, float volume, float pitch) {
        for (Viewer v : viewers) {
            Player p = v.player();
            if (v.volume() <= 0.01f || !p.isOnline() || p.getWorld() != at.getWorld()) continue;
            p.playSound(ears(p, at), sound, SoundCategory.PLAYERS, volume * v.volume(), pitch);
        }
    }

    /** Entities tracked by this effect's cues (convenience for choreographies that move a group). */
    public List<Entity> group(String key) {
        List<Entity> list = get(key);
        if (list == null) {
            list = new ArrayList<>();
            put(key, list);
        }
        return list;
    }
}
