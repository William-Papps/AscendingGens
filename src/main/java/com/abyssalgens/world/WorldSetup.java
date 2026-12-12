package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.World;

/** Locks the spawn world into permanent clear noon with no natural mob spawns. */
public final class WorldSetup {

    private WorldSetup() {}

    public static void apply(AbyssalGens plugin) {
        if (!plugin.getConfig().getBoolean("spawn-world.apply-rules", true)) return;
        String name = plugin.getConfig().getString("spawn-world.name", "spawn");
        World world = Bukkit.getWorld(name);
        if (world == null) {
            plugin.getLogger().warning("Spawn world '" + name + "' is not loaded yet - skipping world rules.");
            return;
        }
        rules(world, plugin.getConfig().getLong("spawn-world.time", 6000));
    }

    /** Permanent clear weather at a fixed time, no natural mobs, no mob griefing. Also used for the islands world. */
    public static void rules(World world, long time) {
        // 1.21.11 renamed these rules (doDaylightCycle -> advance_time, etc.)
        world.setGameRule(GameRules.ADVANCE_TIME, false);
        world.setGameRule(GameRules.ADVANCE_WEATHER, false);
        world.setGameRule(GameRules.SPAWN_MOBS, false);
        world.setGameRule(GameRules.MOB_GRIEFING, false);
        world.setTime(time);
        world.setStorm(false);
        world.setThundering(false);
    }
}
