package com.abyssalgens.island;

import org.bukkit.Material;

/**
 * One generator tier from generators.yml. {@code level} starts at 1.
 * {@code upgrade} is the Money per generator to reach the next tier (-1 on the last tier).
 */
public record GenTier(int level, String name, Material block, Material drop, String dropName,
                      double value, double price, double upgrade, int prestige) {

    public boolean isMax() {
        return upgrade < 0;
    }
}
