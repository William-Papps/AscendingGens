package com.ascendinggens.tribulation;

/**
 * Finds the best direction for a ceremony's set piece: where the cultivator is looking, unless a wall stands there.
 * Pure geometry over a {@link Space}, so it can be tested without a server.
 */
public final class StagePlanner {
    private StagePlanner() {}

    /** The world as far as the planner cares: is this block see-through? Unloaded places count as blocked. */
    @FunctionalInterface
    public interface Space {
        boolean open(int x, int y, int z);
    }

    /**
     * @param yaw      the chosen direction (Minecraft degrees)
     * @param openness 0..1: how much of the view in that direction is free
     */
    public record Plan(float yaw, double openness) {}

    private static final float[] TURNS = {0, 20, -20, 40, -40, 65, -65, 95, -95, 130, -130, 180};
    /** How much free view a degree of turning away is worth: staying in view matters more than a perfect stage. */
    private static final double TURN_COST = 0.0042;

    /**
     * @param x,y,z    the cultivator's eyes
     * @param distance how far ahead the set piece stands
     * @param height   how high it reaches above the eyes
     */
    public static Plan plan(Space space, double x, double y, double z, float yaw, double distance, double height) {
        Plan best = null;
        double bestScore = -1e9;
        for (float turn : TURNS) {
            double open = openness(space, x, y, z, yaw + turn, distance, height);
            double score = open - Math.abs(turn) * TURN_COST;
            if (score > bestScore + 1e-9) {
                bestScore = score;
                best = new Plan(wrap(yaw + turn), open);
            }
        }
        return best;
    }

    /** The share of sight lines from the eyes to the set piece that nothing blocks. */
    static double openness(Space space, double x, double y, double z, float yaw, double distance, double height) {
        double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a);
        int free = 0, all = 0;
        for (int i = -2; i <= 2; i++) for (int j = 0; j <= 3; j++) {
            double side = i * distance * 0.22, up = height * j / 3.0;
            double tx = fx * distance - fz * side, tz = fz * distance + fx * side;
            double len = Math.sqrt(tx * tx + up * up + tz * tz);
            boolean clear = true;
            for (double d = 1; d < len && clear; d += 0.8) {
                double u = d / len;
                clear = space.open((int) Math.floor(x + tx * u), (int) Math.floor(y + up * u), (int) Math.floor(z + tz * u));
            }
            all++;
            if (clear) free++;
        }
        return free / (double) all;
    }

    static float wrap(float yaw) {
        float y = yaw % 360;
        return y > 180 ? y - 360 : y <= -180 ? y + 360 : y;
    }
}
