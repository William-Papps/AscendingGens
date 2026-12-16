package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

import static com.ascendinggens.tribulation.Stagecraft.*;
import static com.ascendinggens.tribulation.sequence.Sequence.fx;
import static com.ascendinggens.tribulation.sequence.Sequence.w;

/**
 * Qi Awakening: the first breath. Nothing strikes, nothing breaks. The world goes quiet and breathes in: rings run over
 * the ground as if it were water, mist rises, threads of qi drift in from every side to a closed lotus. On the out
 * breath it opens, a column of light stands in it and two cranes rise around the light.
 */
public final class FirstBreath implements Sequence {

    static final int JADE = 0x7DF0C4, PALE = 0xCFFFEA, ROSE = 0xFFD9C0;
    private static final int OPEN = 78, END = 190;

    @Override public double distance() { return 12; }

    @Override public double height() { return 11; }

    @Override
    public Score compose(Scene s) {
        Random rnd = new Random();
        Location heart = s.stage(0, 2.8, 0);
        Score score = new Score("first_breath", 62, OPEN, 104, END).reveal(glyphLands(OPEN + 10, 1, 34));

        // --- breathing in
        score.at(0, fx(fx -> {
            fx.sound(Sound.ENTITY_BREEZE_INHALE, s.feet, 0.7f, 0.5f);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, s.feet, 1f, 0.6f);
            // the lotus on the ground, under the cultivator
            Light.of(fx, "vfx.trib.breath_circle").at(s.at(0, 0.16, 0)).flat().life(END - 10).step(3).spin(0.25f, 0)
                    .size(Curve.from(0.5).to(26, 7.5, Ease.OUT_CUBIC).hold(OPEN).to(OPEN + 8, 8.6, Ease.OUT_BACK).hold(END - 40).to(END - 10, 10, Ease.IN_QUAD).build())
                    .alpha(Curve.from(0).to(18, 0.75, Ease.OUT_QUAD).hold(OPEN - 2).to(OPEN + 2, 1).hold(END - 40).to(END - 10, 0, Ease.IN_QUAD).build()).show();
            mist(fx, s.at(3, 0, 0), PALE, 0.34, s.n(13), 5, 14, 0.5, 5.5, 130, Quality.REDUCED, rnd);
            mist(fx, s.stage(0, 0, 0), JADE, 0.42, s.n(7), 2.2, 5.5, 0.4, 3.6, 110, Quality.REDUCED, rnd);
            petals(fx, s);
        }));
        // rings on the ground, each breath a little wider
        score.every(4, 64, 15, Quality.REDUCED, (ctx, t) -> {
            WorldFx fx = w(ctx);
            ripple(fx, s.at(0, 0, 0), PALE, 9 + t * 0.12, 34, 0.8);
            ripple(fx, s.stage(0, -0.04, 0), JADE, 13 + t * 0.16, 30, 0.9);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, s.stage(0, 1, 0), 0.9f, 0.7f + t * 0.008f);
        });
        score.at(6, fx(fx -> inflow(fx, s, heart, JADE, s.n(16), 15, 0.7, 3.4, 44, 24, Quality.MINIMAL, rnd)));
        score.at(26, fx(fx -> inflow(fx, s, heart, PALE, s.n(14), 12, 1.0, 2.8, 36, 14, Quality.REDUCED, rnd)));
        score.at(10, fx(fx -> {
            glow(fx, heart, JADE, Curve.from(2).to(40, 6, Ease.IN_QUAD).to(OPEN - 12, 8.5, Ease.OUT_QUAD).to(OPEN - 10, 6, Ease.OUT_QUAD).build(),
                    Curve.from(0).to(20, 0.35).to(OPEN - 12, 0.8, Ease.IN_QUAD).to(OPEN - 8, 0, Ease.IN_QUAD).build(), OPEN - 8);
            Light.of(fx, "vfx.trib.swirl").at(s.stage(0, 0.14, 0)).flat().tier(Quality.REDUCED).color(JADE).spin(5f, 0).life(OPEN - 10).step(2)
                    .size(Curve.from(19).to(OPEN - 10, 7, Ease.IN_QUAD).build()).alpha(fade(0.7, 16, OPEN - 10, 8)).show();
        }));
        score.at(50, fx(fx -> fx.sound(Sound.ENTITY_BREEZE_INHALE, heart, 1f, 0.8f)));
        score.at(OPEN - 12, fx(fx -> fx.sound("fx.breakthrough.rise", heart, 0.9f, 1.1f)));

        // --- breathing out: the lotus opens
        score.at(OPEN, fx(fx -> {
            fx.sound("fx.breakthrough.bell", heart, 1f, 1f);
            fx.sound(Sound.BLOCK_BEACON_ACTIVATE, heart, 0.9f, 1.4f);
            fx.sound(Sound.ENTITY_BREEZE_WIND_BURST, heart, 0.8f, 0.6f);
            burst(fx, heart, PALE, 20, 12);
            column(fx, s.stage(1.5, 0.3, 0), JADE, 4.2, 44, 60, false);
            wave(fx, s.focus, JADE, 44, 3.4, 26, Quality.MINIMAL);
            pulse(fx, s.focus, PALE, 2, 26, 20, Quality.MINIMAL);
            rays(fx, s.stage(2.5, 3.2, 0), PALE, Curve.from(6).to(14, 24, Ease.OUT_CUBIC).build(), fade(0.7, 4, 90, 50), 90, 0.4f);
            glow(fx, s.stage(0, 2.6, 0), JADE, Curve.from(5).to(10, 11, Ease.OUT_QUAD).to(96, 8).build(), fade(0.8, 3, 96, 60), 96);
            motes(fx, s.stage(0, 0.5, 0), PALE, s.n(26), 6.5, 12, 80, Quality.REDUCED, rnd);
        }));
        score.at(OPEN + 5, fx(fx -> {
            wave(fx, s.focus, PALE, 22, 1.6, 22, Quality.REDUCED);
            fx.add(new Crane(fx, s, 0, 1.35f));
            fx.add(new Crane(fx, s, Math.PI, 1.15f));
            fx.sound(Sound.ENTITY_PARROT_IMITATE_PHANTOM, s.stage(0, 5, 0), 0.5f, 1.6f);
        }));
        // heaven writes: breath
        score.at(OPEN + 10, fx(fx -> glyph(fx, s, s.stage(-1.5, 9.6, 0), JADE, 7.4, 1, 34)));

        // --- the first breath is theirs
        score.at(OPEN + 22, fx(fx -> {
            fx.sound("technique.proc.large", s.feet, 0.9f, 1.15f);
            aura(fx, s, JADE, 1.1, 84);
            fallingPetals(fx, s, rnd);
        }));
        score.at(OPEN + 58, fx(fx -> {
            intoOwner(fx, s, s.stage(0, 3, 0), "vfx.trib.orb", JADE, s.n(16), 2.2, 0.55, 18, 12, Quality.MINIMAL, rnd);
            fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_STEP, s.feet, 1f, 1.2f);
        }));
        score.at(OPEN + 74, fx(fx -> {
            pulse(fx, s.body(), JADE, 1, 12, 16, Quality.MINIMAL);
            motes(fx, s.body(), PALE, s.n(12), 2.2, 4, 34, Quality.REDUCED, rnd);
            fx.sound("realm.stage", s.feet, 1f, 0.9f);
        }));
        return score;
    }

    /** The great lotus: three rows of petals, closed like praying hands, that open one row after another. */
    private static void petals(WorldFx fx, Scene s) {
        int life = END - 22;
        for (int row = 0; row < 3; row++) {
            int n = new int[]{6, 8, 10}[row];
            double shut = new double[]{6, 10, 14}[row], open = new double[]{30, 54, 76}[row], scale = new double[]{3.6, 4.3, 4.6}[row];
            int late = OPEN + (2 - row) * 3;
            Curve lean = Curve.from(shut).hold(late - 12).to(late - 2, shut * 0.2, Ease.IN_OUT_SINE).to(late + 20, open, Ease.OUT_BACK).to(life, open + 8, Ease.IN_OUT_SINE).build();
            Curve size = Curve.from(0.02).hold(8 + row * 3).to(44 + row * 4, scale * 0.82, Ease.OUT_CUBIC).hold(late - 2).to(late + 14, scale, Ease.OUT_QUAD)
                    .hold(life - 22).to(life, scale * 0.85, Ease.IN_QUAD).build();
            Curve alpha = Curve.from(0).hold(8).to(26, 0.85, Ease.OUT_QUAD).hold(late).to(late + 3, 1).hold(life - 24).to(life, 0, Ease.IN_QUAD).build();
            for (int i = 0; i < n; i++) {
                float a = (float) (Math.PI * 2 * (i + (row % 2) * 0.5) / n);
                float r = 0.12f + row * 0.09f;
                Light.of(fx, "vfx.trib.petal").at(s.stage(0, 0.1, 0)).tier(row == 1 ? Quality.MINIMAL : Quality.REDUCED).life(life).step(3).alpha(alpha)
                        .motion((age, m) -> {
                            float sz = size.f(age);
                            // the petal model is cupped towards +Z: that side looks to the middle of the flower
                            m.rotateY(a + age * 0.004f).translate(0, 0, r * sz).rotateX((float) Math.toRadians(lean.f(age))).rotateY((float) Math.PI).scale(sz);
                        }).show();
            }
        }
    }

    private static void fallingPetals(WorldFx fx, Scene s, Random rnd) {
        for (int i = 0; i < s.n(18); i++) {
            float x = (rnd.nextFloat() - 0.5f) * 15, z = (rnd.nextFloat() - 0.5f) * 15, y0 = 5 + rnd.nextFloat() * 6, ph = rnd.nextFloat() * 6;
            float size = 0.16f + rnd.nextFloat() * 0.14f;
            int life = 66 + rnd.nextInt(26);
            Light.of(fx, "vfx.trib.petal").at(s.stage(-3, 0, 0)).tier(Quality.REDUCED).life(life).step(4).alpha(fade(0.95, 8, life, 16))
                    .motion((age, m) -> m.translate(x + (float) Math.sin(ph + age * 0.07f) * 1.1f, y0 * (1 - age / (life * 1.08f)), z + (float) Math.cos(ph + age * 0.06f) * 1.1f)
                            .rotateXYZ(ph + age * 0.06f, ph + age * 0.04f, age * 0.05f).scale(size)).show();
        }
    }

    /** A crane of light circling up around the column, beating its wings. */
    private static final class Crane implements WorldFx.Ticker {
        private static final int LIFE = 96;
        private final WorldFx fx;
        private final Location at;
        private final double start;
        private final float scale;
        private boolean made;

        Crane(WorldFx fx, Scene s, double start, float scale) {
            this.fx = fx;
            this.at = s.stage(0, 1.2, 0);
            this.start = s.back() + start;
            this.scale = scale;
        }

        private void place(float age, Matrix4f m) {
            Vector3f p = new Vector3f(), q = new Vector3f();
            where(age, p);
            where(age + 1, q);
            q.sub(p).normalize();
            // beak along the path, banked into the turn
            float yaw = (float) Math.atan2(q.x, q.z), pitch = (float) -Math.asin(q.y);
            float grow = (float) Ease.OUT_BACK.at(age / 10);
            m.translate(p).rotateY(yaw).rotateX(pitch).rotateZ(0.42f).scale(Math.max(0.01f, scale * 1.35f * grow));
        }

        private void where(float age, Vector3f out) {
            double u = age / LIFE, r = 1.6 + 7.4 * Ease.OUT_QUAD.at(Math.min(1, u * 1.4)), a = start + age * 0.066;
            out.set((float) (Math.sin(a) * r), (float) (1.6 + 15 * u * (0.5 + 0.5 * u) + Math.sin(age * 0.3) * 0.12), (float) (Math.cos(a) * r));
        }

        @Override public boolean tick() {
            if (made) return true;
            made = true;
            Curve alpha = fade(1, 6, LIFE, 22);
            part("vfx.trib.crane_body", alpha, (age, m) -> {
                place(age, m);
                m.scale(2.1f, 1.9f, 1.25f);
            });
            for (int side = 1; side >= -1; side -= 2) {
                int sd = side;
                part("vfx.trib.crane_wing_in", alpha, (age, m) -> {
                    place(age, m);
                    wing(m, sd, age);
                });
                part("vfx.trib.crane_wing_out", alpha, (age, m) -> {
                    place(age, m);
                    wing(m, sd, age);
                    m.translate(0.86f, 0, 0).rotateZ(sd * (float) (Math.toRadians(6) + Math.toRadians(30) * Math.sin(age * 0.52 - 1.0)));
                });
            }
            return true;
        }

        private static void wing(Matrix4f m, int side, float age) {
            float flap = (float) (Math.toRadians(8) + Math.toRadians(34) * Math.sin(age * 0.52));
            m.translate(side * 0.06f, 0.12f, 0.25f);
            if (side < 0) m.rotateZ((float) Math.PI);       // the other wing is the same one turned over
            m.rotateZ(side * flap);
        }

        private void part(String asset, Curve alpha, com.ascendinggens.fx.bukkit.Actor.Motion motion) {
            Light.of(fx, asset).at(at).tier(Quality.REDUCED).life(LIFE).step(2).alpha(alpha).motion(motion).show();
        }
    }
}
