package com.ascendinggens.core;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;

/**
 * One paid gameplay action (a mined block, a harvested crop, a caught fish), published once by RewardEngine after the
 * reward is paid. Systems that react to play (runes energy, Dao mastery, companions ...) listen on the {@link ActionBus}.
 * Listeners must never pay rewards back into the same action (no recursive loops); they may grant their own
 * progress or schedule bonuses that go through their own, capped channels.
 *
 * @param gained  what this action paid (after every multiplier)
 * @param units   blocks/crops/fish paid for (including destruction procs)
 * @param procs   enchant ids that procced
 * @param passive true for AFK pads
 * @param where   the struck block's centre (null if unknown)
 */
public record GameAction(Player player, PlayerData data, ToolMode mode, Map<Reward, Double> gained, double units,
                         List<String> procs, boolean passive, Location where) {}
