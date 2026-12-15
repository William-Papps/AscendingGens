package com.ascendinggens.fx.anim;

import java.util.ArrayList;
import java.util.List;

/**
 * A keyframed value over time (ticks): the track of one property of one animated thing. Each key says how the value
 * eases <i>into</i> it from the key before. Immutable once built; sample it at any (fractional) time.
 *
 * <pre>
 * Curve radius = Curve.from(0.2).to(3, 6.0, Ease.OUT_EXPO).to(14, 9.0, Ease.OUT_QUAD);   // pop, then coast
 * double r = radius.at(tick);
 * </pre>
 */
public final class Curve {

    private final double[] times, values;
    private final Ease[] eases;

    private Curve(double[] times, double[] values, Ease[] eases) {
        this.times = times;
        this.values = values;
        this.eases = eases;
    }

    public static Curve constant(double value) {
        return new Curve(new double[]{0}, new double[]{value}, new Ease[]{Ease.LINEAR});
    }

    /** Starts a curve at time 0 with this value. */
    public static Builder from(double value) {
        return new Builder(0, value);
    }

    /** Starts a curve at {@code time} with this value (it holds that value before then). */
    public static Builder from(double time, double value) {
        return new Builder(time, value);
    }

    public double at(double time) {
        int n = times.length;
        if (time <= times[0]) return values[0];
        if (time >= times[n - 1]) return values[n - 1];
        int i = 1;
        while (time > times[i]) i++;
        double span = times[i] - times[i - 1];
        double t = span <= 0 ? 1 : (time - times[i - 1]) / span;
        return values[i - 1] + (values[i] - values[i - 1]) * eases[i].at(t);
    }

    public float f(double time) {
        return (float) at(time);
    }

    /** The time of the last key. */
    public double end() {
        return times[times.length - 1];
    }

    /** A looping read: time wraps around the curve's length. */
    public double loop(double time) {
        double len = end() - times[0];
        if (len <= 0) return values[0];
        double t = (time - times[0]) % len;
        if (t < 0) t += len;
        return at(times[0] + t);
    }

    public static final class Builder {
        private final List<double[]> keys = new ArrayList<>();
        private final List<Ease> eases = new ArrayList<>();

        private Builder(double time, double value) {
            keys.add(new double[]{time, value});
            eases.add(Ease.LINEAR);
        }

        /** Adds a key at {@code time} (after the last one), reached with {@code ease}. */
        public Builder to(double time, double value, Ease ease) {
            if (time < keys.get(keys.size() - 1)[0]) throw new IllegalArgumentException("keys must be in time order");
            keys.add(new double[]{time, value});
            eases.add(ease == null ? Ease.LINEAR : ease);
            return this;
        }

        public Builder to(double time, double value) {
            return to(time, value, Ease.LINEAR);
        }

        /** Keeps the current value until {@code time}. */
        public Builder hold(double time) {
            return to(time, keys.get(keys.size() - 1)[1], Ease.LINEAR);
        }

        public Curve build() {
            int n = keys.size();
            double[] t = new double[n], v = new double[n];
            for (int i = 0; i < n; i++) {
                t[i] = keys.get(i)[0];
                v[i] = keys.get(i)[1];
            }
            return new Curve(t, v, eases.toArray(new Ease[0]));
        }

        /** Shorthand: builds and samples (for one-off curves inside a cue). */
        public double at(double time) {
            return build().at(time);
        }
    }
}
