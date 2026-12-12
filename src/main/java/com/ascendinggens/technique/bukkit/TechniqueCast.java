package com.ascendinggens.technique.bukkit;

import com.ascendinggens.technique.Technique;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * One use of a technique: who cast it, where it lands (the struck block's centre), which way the caster faces
 * (horizontal unit vector), how big the proc was (units for destruction, the multiplier for jackpots/ultimates) and the
 * technique's evolution stage for this caster (0-3, from technique mastery; choreographies grow with it).
 */
public record TechniqueCast(Technique technique, Player caster, Location target, Vector facing, double magnitude, int stage) {

    /** A cast at evolution stage 0. */
    public TechniqueCast(Technique technique, Player caster, Location target, Vector facing, double magnitude) {
        this(technique, caster, target, facing, magnitude, 0);
    }

    public TechniqueCast {
        target = target.clone();
        Vector f = facing.clone().setY(0);
        facing = f.lengthSquared() < 1e-6 ? new Vector(0, 0, 1) : f.normalize();
    }

    /** The caster's chest height location at cast time (the effect never follows the caster afterwards). */
    public Location casterChest() {
        return caster.getLocation().add(0, 1.2, 0);
    }
}
