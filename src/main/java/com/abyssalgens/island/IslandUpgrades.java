package com.abyssalgens.island;

import com.abyssalgens.currency.Reward;
import org.bukkit.Material;

import java.util.List;

/**
 * 14E: the /is upgrades skill tree. Four branches of 10 nodes each; a node needs the one before it.
 * Money / Tokens / Pearls go up +15% a node (x2.5 at the end), Gen Speed +7.5% a node (+75%).
 * Node costs grow evenly (x ~12.9 a node) from 100K Pearls to 1Qa Pearls.
 */
public final class IslandUpgrades {

    private IslandUpgrades() {}

    public static final int LEVELS = 10;
    public static final double FIRST_COST = 1e5, LAST_COST = 1e15;

    public record Branch(String id, String name, String color, Material icon, Material owned, Reward reward,
                         double perLevel, boolean speed) {
        public double value(int level) {
            return speed ? perLevel * level : 1 + perLevel * level;
        }

        public String describe(int level) {
            if (speed) return "+" + Math.round(value(level) * 1000) / 10.0 + "% gen speed";
            return "x" + Math.round(value(level) * 100) / 100.0 + " " + name;
        }
    }

    public static final Branch MONEY = new Branch("money", "Spirit Stones", "#3DDC84", Material.GOLD_INGOT,
            Material.LIME_STAINED_GLASS_PANE, Reward.MONEY, 0.15, false);
    public static final Branch TOKENS = new Branch("tokens", "Qi", "#4FC3F7", Material.SUNFLOWER,
            Material.LIGHT_BLUE_STAINED_GLASS_PANE, Reward.TOKENS, 0.15, false);
    public static final Branch PEARLS = new Branch("pearls", "Spirit Pearls", "#C77DFF", Material.ENDER_PEARL,
            Material.PURPLE_STAINED_GLASS_PANE, Reward.PEARLS, 0.15, false);
    public static final Branch SPEED = new Branch("speed", "Gen Speed", "#FFD54F", Material.CLOCK,
            Material.YELLOW_STAINED_GLASS_PANE, null, 0.075, true);

    public static final List<Branch> BRANCHES = List.of(MONEY, TOKENS, PEARLS, SPEED);

    /** Pearl cost of node {@code level} (1..10). */
    public static double cost(int level) {
        double t = (Math.max(1, Math.min(LEVELS, level)) - 1) / (double) (LEVELS - 1);
        double raw = FIRST_COST * Math.pow(LAST_COST / FIRST_COST, t);
        // round to 3 significant figures so prices look clean
        double mag = Math.pow(10, Math.floor(Math.log10(raw)) - 2);
        return Math.round(raw / mag) * mag;
    }

    public static Branch byId(String id) {
        for (Branch b : BRANCHES) if (b.id().equalsIgnoreCase(id)) return b;
        return null;
    }

    /** Island multiplier for this reward (1 when no branch matches). */
    public static double multi(Island island, Reward reward) {
        if (island == null) return 1;
        for (Branch b : BRANCHES) {
            if (!b.speed() && b.reward() == reward) return b.value(island.upgrade(b.id()));
        }
        return 1;
    }

    /** Extra generation, e.g. 0.75 = +75%. */
    public static double speed(Island island) {
        return island == null ? 0 : SPEED.value(island.upgrade(SPEED.id()));
    }
}
