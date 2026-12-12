package com.ascendinggens.technique;

/**
 * The flight path of Dragon's Descent, relative to the target (0,0,0 = the struck block's centre). Pure maths, tested.
 *
 * <p>Time {@code t} runs 0..1 over the dragon's flight (head position):
 * <ol>
 *   <li>0 .. {@link #DIVE_START}: it emerges high above and spirals down around the target, the radius tightening
 *   from {@code startRadius} to {@code endRadius} and the height falling from {@code startHeight} to
 *   {@code diveHeight}, {@code turns} times round;</li>
 *   <li>{@link #DIVE_START} .. {@link #IMPACT}: it dives straight onto the target (accelerating);</li>
 *   <li>{@link #IMPACT} .. 1: it bursts back up and away, steeply.</li>
 * </ol>
 * Body segments follow the same path a little earlier in time ({@link #at(double)} with t - k * gap), so the body
 * traces the head's route like a real serpent instead of moving rigidly. The path is continuous everywhere.
 */
public final class DragonFlightPath {

    public static final double DIVE_START = 0.62, IMPACT = 0.80;

    public final double startRadius, endRadius, startHeight, diveHeight, turns, startAngle;

    public DragonFlightPath(double startRadius, double endRadius, double startHeight, double diveHeight, double turns,
                            double startAngle) {
        this.startRadius = startRadius;
        this.endRadius = endRadius;
        this.startHeight = startHeight;
        this.diveHeight = diveHeight;
        this.turns = turns;
        this.startAngle = startAngle;
    }

    /** The standard flight: from 9 blocks out and 16 up, 1.25 turns down to 3 blocks out and 6 up. */
    public static DragonFlightPath standard(double startAngle) {
        return new DragonFlightPath(9, 3, 16, 6, 1.25, startAngle);
    }

    /** Position {x, y, z} at time t (clamped below 0 to the spawn point). */
    public double[] at(double t) {
        if (t <= DIVE_START) {
            double u = Math.max(0, t) / DIVE_START;
            double ease = u * u * (3 - 2 * u);                       // smooth start and arrival
            double r = startRadius + (endRadius - startRadius) * ease;
            double a = startAngle + turns * Math.PI * 2 * u;
            double y = startHeight + (diveHeight - startHeight) * ease;
            return new double[]{Math.cos(a) * r, y, Math.sin(a) * r};
        }
        double[] top = at(DIVE_START);
        if (t <= IMPACT) {
            double u = (t - DIVE_START) / (IMPACT - DIVE_START);
            double k = u * u;                                        // accelerate into the strike
            return new double[]{top[0] * (1 - k), top[1] * (1 - k) + 0.5 * k, top[2] * (1 - k)};
        }
        double u = Math.min(1, (t - IMPACT) / (1 - IMPACT));
        double outA = startAngle + turns * Math.PI * 2 + Math.PI;  // leave on the far side from the dive
        double d = 6 * u * u, up = 0.5 + 22 * u;
        return new double[]{Math.cos(outA) * d, up, Math.sin(outA) * d};
    }

    /** Unit direction of travel at time t (numerical tangent), for orienting segments. */
    public double[] tangent(double t) {
        double h = 0.004;
        double[] a = at(t - h), b = at(t + h);
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-9) return new double[]{0, -1, 0};
        return new double[]{dx / len, dy / len, dz / len};
    }
}
