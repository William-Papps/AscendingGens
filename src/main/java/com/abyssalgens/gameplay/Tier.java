package com.abyssalgens.gameplay;

import com.abyssalgens.currency.Reward;
import org.bukkit.Material;

import java.util.Map;

/**
 * One selector option (e.g. "Diamond" ore). number is 1-based and is used by "flat" enchants that
 * pay power x tier. block = what the mine / farm looks like to a player who picked this tier
 * (null for fish). zone = optional group name shown in the menu (fishing zones).
 */
public record Tier(String id, String name, Material icon, Material block, String zone, int prestige, int number,
                   Map<Reward, Double> rewards) {

    public double reward(Reward reward) {
        return rewards.getOrDefault(reward, 0.0);
    }
}
