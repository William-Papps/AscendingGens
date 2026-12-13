package com.abyssalgens.island;

import org.bukkit.block.Block;
import org.bukkit.entity.TextDisplay;

/** A placed generator block holding {@code amount} generators of one tier. */
public final class GenStack {

    private final int x, y, z;
    private int tier;
    private int amount;
    /** Floating text above the block. Not saved: respawned whenever the chunk is loaded. */
    TextDisplay hologram;
    /** AscendingGens: the mutation's coloured name for the hologram (display only, set by Mutations). */
    public String mutation;
    /** AscendingGens: the current mutation's key (null when not mutated), for its overlay model. */
    public String mutationKey;
    /** AscendingGens 3D generators: the tier's model and the mutation overlay (item displays, not saved). */
    org.bukkit.entity.ItemDisplay model, overlay;
    int modelTier = -1;
    String overlayKey;

    public GenStack(int x, int y, int z, int tier, int amount) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.tier = tier;
        this.amount = amount;
    }

    public int x() { return x; }
    public int y() { return y; }
    public int z() { return z; }
    public int tier() { return tier; }
    public void tier(int tier) { this.tier = tier; }
    public int amount() { return amount; }
    public void amount(int amount) { this.amount = Math.max(0, amount); }

    public long key() {
        return key(x, y, z);
    }

    public boolean is(Block block) {
        return block.getX() == x && block.getY() == y && block.getZ() == z;
    }

    public static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF) << 38) | ((long) (z & 0x3FFFFFF) << 12) | (y & 0xFFF);
    }

    public static long key(Block block) {
        return key(block.getX(), block.getY(), block.getZ());
    }
}
