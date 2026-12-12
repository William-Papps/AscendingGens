package com.ascendinggens.technique;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * One technique activation, as the animation sees it.
 *
 * @param center  the block the technique fired on (block centre)
 * @param facing  the player's horizontal look direction (normalised)
 * @param mastery 0 early, 1 intermediate, 2 advanced, 3 divine (from level / max level, see Techniques)
 * @param size    mechanic-specific size: blast radius, chain links, layer count ...
 */
public record ProcInfo(Player player, String techniqueId, int level, int mastery, Location center, Vector facing, double size) {

    public Location center() {
        return center.clone();
    }
}
