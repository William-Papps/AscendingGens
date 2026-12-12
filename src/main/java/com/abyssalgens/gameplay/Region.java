package com.abyssalgens.gameplay;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/** A simple box of blocks in one world (both corners inclusive). */
public record Region(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {

    public static Region of(String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        return new Region(world, Math.min(x1, x2), Math.min(y1, y2), Math.min(z1, z2),
                Math.max(x1, x2), Math.max(y1, y2), Math.max(z1, z2));
    }

    public boolean contains(World w, int x, int y, int z) {
        return w != null && w.getName().equals(world)
                && x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
    }

    public boolean contains(Block block) {
        return contains(block.getWorld(), block.getX(), block.getY(), block.getZ());
    }

    public boolean contains(Location location) {
        return contains(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
    }

    /** Like contains, but with extra room around the box (for "standing next to the pond"). */
    public boolean near(Location location, int margin) {
        World w = location.getWorld();
        return w != null && w.getName().equals(world)
                && location.getBlockX() >= minX - margin && location.getBlockX() <= maxX + margin
                && location.getBlockY() >= minY - margin && location.getBlockY() <= maxY + margin
                && location.getBlockZ() >= minZ - margin && location.getBlockZ() <= maxZ + margin;
    }
}
