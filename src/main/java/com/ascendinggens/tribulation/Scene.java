package com.ascendinggens.tribulation;

import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.realm.Realm;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Supplier;

/**
 * Where a ceremony plays. The cultivator keeps playing, so the spectacle stands ahead of them, where they look, and
 * stays there; only their own aura goes with them. {@link #feet} is where they stood when it began, {@link #focus} the
 * ground under the set piece. Directions are theirs: forward, up, right.
 */
public final class Scene {

    private final Supplier<Location> who;
    public final Realm realm;
    /** The realm's colour (0xRRGGBB). */
    public final int color;
    /** The character heaven writes for this realm: the end of a {@code vfx.trib.glyph_} asset ID. */
    public final String glyph;
    /** Waves of lightning this tribulation has (tribulations.yml). */
    public final int waves;
    /** 0..1+: how many of the small things (motes, rain, mist) there are. */
    public final double density;
    public final Location feet, focus;
    /** The eyes at the start, relative to nothing: a place to turn flat pictures to. */
    public final Location eyes;
    private final double fx, fz;
    private final float back;

    private Scene(Supplier<Location> who, Realm realm, String glyph, int waves, double density, Location feet, Location focus, float yaw) {
        this.who = who;
        this.realm = realm;
        this.color = Integer.parseInt(realm.color().replace("#", ""), 16);
        this.glyph = glyph;
        this.waves = waves;
        this.density = density;
        this.feet = feet;
        this.focus = focus;
        this.eyes = feet.clone().add(0, 1.62, 0);
        double a = Math.toRadians(yaw);
        this.fx = -Math.sin(a);
        this.fz = Math.cos(a);
        this.back = (float) Math.atan2(-fx, -fz);
    }

    /** Below this share of free view a set piece would only show in pieces through walls and ceilings. */
    private static final double CRAMPED = 0.3;

    /** True in a cave, a shaft or a low room: no place for a set piece. */
    public boolean cramped;

    /**
     * Sets the stage around a place. {@code who} tells where the cultivator is at any moment. The direction is the one the cultivator looks in unless it is walled off.
     *
     * @param distance how far ahead the set piece stands
     * @param height   how high it reaches
     */
    public static Scene plan(Supplier<Location> who, Realm realm, String glyph, int waves, double density, Location at, double distance, double height) {
        Location feet = at.clone();
        feet.setPitch(0);
        World w = feet.getWorld();
        StagePlanner.Space space = (x, y, z) -> {
            if (!w.isChunkLoaded(x >> 4, z >> 4)) return false;
            if (y >= w.getMaxHeight()) return true;
            return y >= w.getMinHeight() && !w.getBlockAt(x, y, z).getType().isOccluding();
        };
        StagePlanner.Plan p = StagePlanner.plan(space, feet.getX(), feet.getY() + 1.62, feet.getZ(), feet.getYaw(), distance, height);
        double a = Math.toRadians(p.yaw());
        Location ahead = feet.clone().add(-Math.sin(a) * distance, 0, Math.cos(a) * distance);
        // everything is blocked (a shaft, a cave): play it close and around them instead
        boolean cramped = p.openness() < CRAMPED;
        if (cramped) ahead = feet.clone().add(-Math.sin(a) * 2.5, 0, Math.cos(a) * 2.5);
        Scene s = new Scene(who, realm, glyph, waves, density, feet, floor(ahead, feet), p.yaw());
        s.cramped = cramped;
        return s;
    }

    /** A bare stage with nothing in the way and no world: lets tests compose the sequences without a server. */
    static Scene bare(Realm realm, String glyph, int waves) {
        Location feet = new Location(null, 0, 64, 0);
        return new Scene(() -> feet, realm, glyph, waves, 1, feet, new Location(null, 0, 64, 10), 0);
    }

    /** The ground a set piece stands on: near the cultivator's own height, whatever holes or mounds are there. */
    private static Location floor(Location at, Location feet) {
        Location l = at.clone();
        if (!l.isChunkLoaded()) return l;
        Block b = l.getBlock();
        int up = 0;
        while (up < 6 && b.getType().isOccluding()) {
            b = b.getRelative(0, 1, 0);
            up++;
        }
        if (up > 0) {
            l.setY(b.getY());
            return l;
        }
        int down = 0;
        while (down < 5 && !b.getRelative(0, -1, 0).getType().isOccluding() && b.getRelative(0, -1, 0).getType() != Material.WATER) {
            b = b.getRelative(0, -1, 0);
            down++;
        }
        if (down < 5) l.setY(Vfx.ground(l).getY());
        return l;
    }

    /** A place measured from where the cultivator stood. */
    public Location at(double forward, double up, double right) { return from(feet, forward, up, right); }

    /** A place measured from the ground under the set piece. */
    public Location stage(double forward, double up, double right) { return from(focus, forward, up, right); }

    private Location from(Location l, double f, double u, double r) {
        Location o = l.clone().add(fx * f - fz * r, u, fz * f + fx * r);
        o.setYaw(0);
        o.setPitch(0);
        return o;
    }

    /** Offsets in the cultivator's directions as a world vector. */
    public Vector3f dir(double forward, double up, double right) {
        return new Vector3f((float) (fx * forward - fz * right), (float) up, (float) (fz * forward + fx * right));
    }

    /** Turns a picture that faces +Z towards the cultivator's side. */
    public Quaternionf toOwner() { return new Quaternionf().rotationY(back); }

    /** The angle (radians, around Y) of {@link #toOwner()}. */
    public float back() { return back; }

    /** Where the cultivator is now (their feet, with the way they look). */
    public Location body() { return who.get().clone(); }

    /** The cultivator's chest, now. */
    public Location chest() { return body().add(0, 1.15, 0); }

    public World world() { return feet.getWorld(); }

    /** {@code count} scaled by the density, at least one. */
    public int n(int count) { return Math.max(1, (int) Math.round(count * density)); }
}
