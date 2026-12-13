package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxInstance;
import com.ascendinggens.fx.Quality;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * An effect playing at a place in a world. Gives cues the world-facing helpers: who can see it, spawning
 * display entities that only those viewers receive and that are always removed, and quality-scaled particles.
 *
 * <p>Viewers are fixed when the effect starts (players in range who have not turned effects off). That keeps
 * a 2-second animation from popping in half-way for someone who walks up.
 */
public final class WorldFx extends FxInstance {

    private final FxDriver driver;
    private final Location origin;
    private final List<Player> viewers;

    WorldFx(FxDriver driver, Choreography choreography, UUID owner, Quality quality, Location origin, List<Player> viewers) {
        super(choreography, owner, quality);
        this.driver = driver;
        this.origin = origin.clone();
        this.viewers = List.copyOf(viewers);
    }

    /** A copy of where the effect is centred. */
    public Location origin() { return origin.clone(); }

    public List<Player> viewers() { return viewers; }

    /**
     * Spawns a display entity that only this effect's viewers see. It is not saved with the chunk, is tagged so a
     * crash can't leave it behind (removed on the next load), counts against the server's entity budget and is
     * removed when the effect ends. Returns null when the entity budget is full: the cue should just skip it.
     */
    public <T extends Display> T spawn(Location at, Class<T> type, Consumer<T> setup) {
        // Never load a chunk (synchronously) just to show an effect.
        if (at.getWorld() == null || !at.isChunkLoaded()) return null;
        if (!driver.reserveEntity()) return null;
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
        for (Player p : viewers) if (p.isOnline()) p.showEntity(driver.plugin(), entity);
        onCleanup(() -> {
            if (entity.isValid()) entity.remove();
            driver.releaseEntity();
        });
        return entity;
    }

    /** Particles for every viewer, count scaled by this effect's quality and the server's particle budget. */
    public void particle(Particle particle, Location at, int count, double spread, double speed) {
        particle(particle, at, count, spread, speed, null);
    }

    public <D> void particle(Particle particle, Location at, int count, double spread, double speed, D data) {
        int n = quality().scale(count);
        for (Player p : viewers) {
            if (!p.isOnline() || p.getWorld() != at.getWorld()) continue;
            int allowed = driver.takeParticles(n);
            if (allowed <= 0) return;
            p.spawnParticle(particle, at, allowed, spread, spread, spread, speed, data);
        }
    }

    /** A sound for every viewer (not the whole server). */
    /** A sound asset (assets.yml sounds:) to everyone watching: the pack's sound, or its vanilla fallback. */
    public void sound(String assetId, Location at, float volume, float pitch) {
        var assets = com.ascendinggens.assets.Assets.get();
        String key = assets == null ? "minecraft:block.note_block.chime" : assets.sound(assetId);
        for (Player p : viewers) {
            if (p.isOnline() && p.getWorld() == at.getWorld()) p.playSound(at, key, SoundCategory.PLAYERS, volume, pitch);
        }
    }

    public void sound(Sound sound, Location at, float volume, float pitch) {
        for (Player p : viewers) {
            if (p.isOnline() && p.getWorld() == at.getWorld()) p.playSound(at, sound, SoundCategory.PLAYERS, volume, pitch);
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
