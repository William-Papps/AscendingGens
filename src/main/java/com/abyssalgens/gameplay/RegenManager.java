package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Puts mined blocks / harvested crops back after a delay.
 * On shutdown everything pending is restored at once, so the mine is never left half-empty.
 */
public final class RegenManager {

    private record Pending(Block block, BlockData restore, long due) {}

    private final AbyssalGens plugin;
    private final PriorityQueue<Pending> queue = new PriorityQueue<>((a, b) -> Long.compare(a.due, b.due));
    private final Map<Block, Pending> pending = new HashMap<>();
    private BukkitTask task;
    private long tick;

    public RegenManager(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void start() {
        if (task != null) return;
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            tick += 2;
            List<Block> restored = new ArrayList<>();
            while (!queue.isEmpty() && queue.peek().due <= tick) {
                Pending p = queue.poll();
                if (pending.remove(p.block) == p) {
                    p.block.setBlockData(p.restore, false);
                    restored.add(p.block);
                }
            }
            // everyone sees their own ore / crop again. One tick later: the real block change is only sent
            // at the end of this tick, and it would cover the fake crop up (that is how crops turned into grass).
            if (!restored.isEmpty()) plugin.views().refreshSoon(restored);
        }, 2L, 2L);
    }

    /** Restore `block` to `restore` after `delayTicks`. */
    public void schedule(Block block, BlockData restore, long delayTicks) {
        Pending p = new Pending(block, restore, tick + delayTicks);
        Pending old = pending.put(block, p);
        if (old != null) queue.remove(old);
        queue.add(p);
    }

    public boolean isPending(Block block) {
        return !pending.isEmpty() && pending.containsKey(block);
    }

    /** 28A: nothing waiting (the usual case since mining and farming became per player). */
    public boolean hasPending() {
        return !pending.isEmpty();
    }

    public void restoreAll() {
        if (task != null) task.cancel();
        task = null;
        for (Pending p : pending.values()) p.block.setBlockData(p.restore, false);
        pending.clear();
        queue.clear();
    }
}
