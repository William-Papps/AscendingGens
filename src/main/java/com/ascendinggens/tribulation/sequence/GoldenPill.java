package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.anim.Path3;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.fx.bukkit.Serpent;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.fx.SpiritDragon;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;

import java.util.Random;

import static com.ascendinggens.tribulation.Stagecraft.*;
import static com.ascendinggens.tribulation.sequence.Sequence.fx;
import static com.ascendinggens.tribulation.sequence.Sequence.w;

/**
 * Core Formation: the golden pill. Fire and pressure. A wheel of burning inscriptions, three rings turning against each
 * other, opens upright in the air; nine streams of molten qi are forced into its hub until a small sun beats there like
 * a heart. Heaven tries to put it out: violet lightning, wave on wave, then the storm itself as a dragon that coils
 * round the wheel and dives into the core. The core swallows it. One held breath, and it is born.
 */
public final class GoldenPill implements Sequence {

    private static final int MOLTEN = 0xFF9A2E;
    private static final int TRIAL = 118, DRAGON = 128, PIERCE = 206, STILL = 212, NOVA = 220, RESOLVE = 238, END = 330;
    private static final double SKY = 27, HUB = 8.4;

    @Override public double distance() { return 18; }

    @Override public double height() { return 14; }

    @Override public int dusk() { return 6; }

    @Override
    public Score compose(Scene s) {
        Random rnd = new Random();
        Location hub = s.stage(0, HUB, 0), sky = s.stage(13, SKY, 0);
        Score score = new Score("golden_pill", TRIAL, NOVA, RESOLVE, END).reveal(glyphLands(NOVA + 8, 1, 40));

        // --- the furnace is lit
        score.at(0, fx(fx -> {
            fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_AMBIENT, hub, 1.4f, 0.5f);
            fx.sound(Sound.ITEM_FIRECHARGE_USE, hub, 0.8f, 0.5f);
            motes(fx, s.stage(-5, 0, 0), MOLTEN, s.n(26), 11, 9, 110, Quality.REDUCED, rnd);
            storm(fx, s, sky, 120, NOVA + 8, 96, rnd);
            wheel(fx, s, hub);
        }));
        for (int i = 0; i < 3; i++) {
            int k = i;
            score.at(new int[]{12, 28, 46}[i], fx(fx -> {
                fx.sound(Sound.ITEM_FIRECHARGE_USE, hub, 1.2f, 0.6f + k * 0.12f);
                fx.sound("fx.gong", hub, 0.9f, 0.7f + k * 0.15f);
                burst(fx, s.stage(4, HUB, 0), MOLTEN, 12 + k * 6, 10);
            }));
        }
        // nine streams
        score.every(40, 100, 12, Quality.MINIMAL, (ctx, t) -> inflow(w(ctx), s, hub, t % 24 == 0 ? MOLTEN : GOLD, s.n(9), 15, 1.25, 5.2, 30, 8, Quality.MINIMAL, rnd));
        score.at(50, fx(fx -> Light.of(fx, "vfx.trib.swirl").at(s.stage(-0.5, HUB, 0)).turned(s.toOwner()).tier(Quality.REDUCED).color(MOLTEN).spin(-7, 0).life(66).step(2)
                .size(Curve.from(14).to(66, 4, Ease.IN_QUAD).build()).alpha(fade(0.65, 14, 66, 10)).show()));
        // the core beats
        score.at(52, fx(fx -> core(fx, s, hub)));
        int[] beats = {62, 78, 92, 104, 113};
        for (int i = 0; i < beats.length; i++) {
            int k = i;
            score.at(beats[i], fx(fx -> beat(fx, s, hub, 0.5 + k * 0.12)));
        }

        // --- heaven tries to put it out
        score.at(TRIAL - 6, fx(fx -> fx.sound("fx.tribulation.thunder", sky, 1.3f, 0.6f)));
        int waves = Math.max(3, s.waves);
        int[] at = new int[waves];
        for (int i = 0; i < waves; i++) {
            at[i] = TRIAL + (int) (i * (PIERCE - 14 - TRIAL) / (double) (waves - 1));
            int bolts = Math.min(5, 1 + i), when = at[i];
            for (int b = 0; b < bolts; b++) {
                int n = b;
                score.at(when + b * 2, fx(fx -> {
                    double a = rnd.nextDouble() * Math.PI * 2, r = n == 0 ? 0 : 3.5 + rnd.nextDouble() * 4.4;
                    Location hit = s.stage(2, HUB + Math.sin(a) * r, Math.cos(a) * r);
                    bolt(fx, hit, VIOLET, SKY - hit.getY() + s.focus.getY() + 1, 1.15, rnd);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, hit, 1.3f, 0.7f + rnd.nextFloat() * 0.3f);
                    // it crawls over the wheel
                    for (int k = 0; k < 3; k++) {
                        double a1 = rnd.nextDouble() * 6.28, a2 = a1 + 0.5 + rnd.nextDouble() * 0.6, r1 = 4.2 + rnd.nextDouble() * 1.8;
                        arc(fx, s.stage(-5, HUB + Math.sin(a1) * r1, Math.cos(a1) * r1), s.stage(-5, HUB + Math.sin(a2) * r1, Math.cos(a2) * r1), s.eyes, VIOLET, 0.7, 9, Quality.REDUCED, rnd);
                    }
                }));
            }
            score.at(when, fx(fx -> {
                stormLight(fx, sky, VIOLET, 120, when, 1);
                fx.sound(Sound.ITEM_TRIDENT_THUNDER, sky, 1f, 0.7f);
                beat(fx, s, hub, 0.9);
            }));
        }
        score.every(58, TRIAL - 10, 19, Quality.REDUCED, (ctx, t) -> stormLight(w(ctx), sky, VIOLET, 120, 58 + t, 0.4));
        score.at(DRAGON, fx(fx -> dragon(fx, s)));
        score.every(TRIAL, PIERCE, 2, Quality.REDUCED, (ctx, t) -> rain(w(ctx), s, VIOLET, 3, 7, 10, rnd));

        // --- the core swallows the storm
        score.at(PIERCE, fx(fx -> {
            // behind even the giant ring: its faint edges would cut whatever stands behind it
            column(fx, s.stage(9, 0, 0), WARM, 9, SKY * 2, 16, true);
            fx.sound(Sound.BLOCK_END_PORTAL_SPAWN, hub, 0.6f, 1.3f);
            fx.sound("vfx.sound.impact", hub, 1.1f, 0.8f);
            burst(fx, s.stage(4, HUB, 0), WARM, 20, 8);
            // the column is lightning too, but heaven's own gold
            for (int i = 0; i < 4; i++) bolt(fx, s.stage(8 - i * 0.2, 0, (i - 1.5) * 3), GOLD, SKY + 1, 1.3, rnd);
        }));
        // one held breath: everything is drawn in, no sound
        score.at(STILL, fx(fx -> {
            inflow(fx, s, hub, WARM, s.n(20), 9, 1.4, 4, 8, 0, Quality.MINIMAL, rnd);
            pulse(fx, s.focus, GOLD, 26, 2, 8, Quality.REDUCED);
            fx.sound(Sound.ENTITY_BREEZE_INHALE, hub, 1.4f, 0.6f);
        }));
        score.at(NOVA, fx(fx -> nova(fx, s, hub, rnd)));
        score.at(NOVA + 8, fx(fx -> glyph(fx, s, s.stage(-3, HUB + 1.6, 0), GOLD, 8.6, 1, 40)));

        // --- the sun comes home
        score.at(NOVA + 14, fx(fx -> {
            fx.sound("technique.proc.large", s.feet, 1f, 0.9f);
            goldRain(fx, s, rnd);
        }));
        score.at(NOVA + 46, fx(fx -> {
            // the pill leaves the wheel and sinks into the cultivator
            Vector3f d0 = s.stage(-4.4, HUB - 5.4, 0).toVector().subtract(s.chest().toVector()).toVector3f();
            Curve u = Curve.from(0).to(22, 1, Ease.IN_OUT_CUBIC).build();
            Light.Move path = (age, v) -> v.set(d0).mul(1 - u.f(age)).add(0, (float) Math.sin(Math.PI * u.f(age)) * 2.2f, 0);
            Curve size = Curve.from(2.2).to(10, 1.2, Ease.IN_OUT_SINE).to(17, 0.5).to(22, 0.2).build();
            Light.of(fx, "vfx.trib.sun").follow(s::chest).life(22).step(1).size(size).move(path).show();
            Light.of(fx, "vfx.trib.glow").follow(s::chest).color(MOLTEN).life(22).step(1).size(Curve.from(7).to(22, 2.5).build()).alpha(0.8).move(path).show();
            fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, hub, 1f, 1.2f);
        }));
        score.at(NOVA + 68, fx(fx -> {
            Location me = s.body();
            pulse(fx, me, GOLD, 1, 16, 16, Quality.MINIMAL);
            wave(fx, me, GOLD, 13, 1.2, 18, Quality.REDUCED);
            motes(fx, me, WARM, s.n(14), 2.5, 5, 34, Quality.REDUCED, rnd);
            aura(fx, s, MOLTEN, 1.25, END - NOVA - 70);
            haloBehind(fx, s, "vfx.trib.halo", WHITE, 2.4, END - NOVA - 70);
            fx.sound("realm.stage", s.feet, 1f, 0.75f);
            fx.sound("fx.breakthrough.bell", s.feet, 1f, 0.8f);
        }));
        return score;
    }

    // ------------------------------------------------------------------ pieces

    /** The wheel: three burning rings with space between them, lit one after another from the hub outwards. */
    private static void wheel(WorldFx fx, Scene s, Location hub) {
        int life = NOVA + 30;
        ring(fx, s, hub, "vfx.trib.mandala_inner", 12, 7, -1.1f, -0.9, life);
        ring(fx, s, hub, "vfx.trib.mandala_mid", 28, 11.8, 0.65f, 0.1, life);
        ring(fx, s, hub, "vfx.trib.mandala_outer", 46, 17.6, -0.35f, 1.1, life);
        // and far behind it, half sunk in the earth, a ring too large to take in at a glance
        ring(fx, s, hub, "vfx.trib.sigil_outer", 66, 31, 0.16f, 7, life);
        glow(fx, s.stage(3, HUB, 0), MOLTEN, Curve.from(6).to(60, 24, Ease.OUT_QUAD).hold(STILL).to(NOVA, 9, Ease.IN_QUAD).to(NOVA + 5, 30, Ease.OUT_QUAD).build(),
                Curve.from(0).to(60, 0.45).hold(STILL).to(NOVA, 0.3).to(NOVA + 2, 0.9).to(NOVA + 26, 0, Ease.OUT_QUAD).build(), NOVA + 26);
    }

    private static void ring(WorldFx fx, Scene s, Location hub, String asset, int lit, double size, float spin, double depth, int life) {
        Curve sz = Curve.from(0.05).hold(lit).to(lit + 12, size, Ease.OUT_BACK).hold(STILL).to(NOVA, size * 0.62, Ease.IN_QUAD).to(NOVA + 14, size * 1.9, Ease.OUT_QUART).to(life, size * 2.1).build();
        Curve a = Curve.from(0).hold(lit).to(lit + 4, 1).hold(NOVA).to(life, 0, Ease.OUT_QUAD).build();
        // it opens face on, then leans a little so its depth shows; every wave that hits it makes it shudder
        Light.of(fx, asset).at(hub).color(asset.endsWith("sigil_outer") ? MOLTEN : WHITE).life(life).step(2).alpha(a).motion((age, m) -> {
            float lean = 0.16f * (float) Ease.IN_OUT_SINE.at((age - lit) / 60.0), sway = (float) Math.sin(age * 0.03) * 0.07f;
            float shake = age > TRIAL && age < PIERCE ? (float) Math.sin(age * 2.1 + size) * 0.06f : 0;
            float z = sz.f(age);
            m.rotateY(s.back() + sway).translate(shake, shake, (float) -depth).rotateX(-lean * 0.6f).rotateZ((float) Math.toRadians(spin * age)).scale(z, z, 1);
        }).show();
    }

    /** The pill in the hub: it grows with every beat, gutters under the lightning and flares when it is born. */
    private static void core(WorldFx fx, Scene s, Location hub) {
        int t0 = 52, life = NOVA + 46 - t0;
        Curve size = Curve.from(0.1).to(10, 0.8, Ease.OUT_BACK).to(26, 1.2).to(40, 1.7).to(52, 2.2).to(61, 2.8, Ease.OUT_QUAD).hold(TRIAL - t0).to(PIERCE - t0, 2.3)
                .to(STILL - t0, 3.4, Ease.OUT_BACK).to(NOVA - t0 - 1, 0.9, Ease.IN_CUBIC).to(NOVA - t0 + 4, 4.6, Ease.OUT_BACK).to(NOVA - t0 + 16, 2, Ease.IN_OUT_CUBIC).to(life, 2.2).build();
        // born, it comes forward out of the light and sinks at once: the character is written above it
        Curve drop = Curve.from(0).hold(NOVA - t0 + 1).to(NOVA - t0 + 15, -5.4, Ease.OUT_CUBIC).build();
        Curve near = Curve.from(-1.2).hold(NOVA - t0 - 1).to(NOVA - t0 + 8, -4.4, Ease.OUT_CUBIC).build();
        Light.Move move = (age, v) -> {
            Vector3f f = s.dir(near.f(age), drop.f(age), 0);
            v.set(f);
        };
        Light.of(fx, "vfx.trib.glow").at(hub).color(MOLTEN).life(life).step(2).size(Curve.from(1).to(61, 8).hold(NOVA - t0).to(NOVA - t0 + 6, 15, Ease.OUT_QUAD).to(life, 7).build())
                .alpha(0.9).move((age, v) -> {
                    move.at(age, v);
                    v.add(s.dir(0.4, 0, 0));
                }).show();
        Light.of(fx, "vfx.trib.sun").at(hub).life(life).step(2).size(size).move(move).show();
    }

    private static void beat(WorldFx fx, Scene s, Location hub, double strength) {
        fx.sound(Sound.ENTITY_WARDEN_HEARTBEAT, hub, (float) (1.4 * strength), 0.8f);
        Light.of(fx, "vfx.trib.ring").at(s.stage(-1, HUB, 0)).turned(s.toOwner()).color(GOLD).life(14).step(1)
                .size(Curve.from(2).to(14, 12 * strength, Ease.OUT_CUBIC).build()).alpha(decay(0.9 * strength, 3, 14)).show();
        pulse(fx, s.focus, MOLTEN, 2, 16 * strength, 14, Quality.REDUCED);
    }

    /** The storm's dragon: out of the cloud, twice around the wheel, and into the core. */
    private static void dragon(WorldFx fx, Scene s) {
        Location anchor = s.stage(0, 0, 0);
        Path3.Builder b = null;
        int n = 26;
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n, a = -0.9 + u * Math.PI * 3.7, r = 17 - 5 * u, y = 23 - 13.5 * Ease.IN_OUT_SINE.at(Math.min(1, u * 1.06));
            // an upright coil: it passes in front of the wheel low and behind it high
            Vector3f p = world(anchor, s.dir(Math.cos(a) * r * 0.62, y + Math.sin(a) * 1.6, Math.sin(a) * r));
            if (b == null) b = Path3.through(p.x, p.y, p.z);
            else b.then(p.x, p.y, p.z);
        }
        Vector3f wide = world(anchor, s.dir(-6, HUB + 2.5, -8.5)), near = world(anchor, s.dir(-7.5, HUB + 1.6, -2.5)), core = world(anchor, s.dir(-1.2, HUB, 0));
        b.then(wide.x, wide.y, wide.z).then(near.x, near.y, near.z).then(core.x, core.y, core.z);
        Path3 path = b.build();
        float scale = 1.7f;
        int segments = 24, flight = PIERCE - DRAGON;
        double body = SpiritDragon.body(scale, segments);
        Curve travel = Curve.from(-SpiritDragon.reach(scale)).to(flight, path.length(), Ease.IN_OUT_SINE).to(flight + 12, path.length() + body, Ease.OUT_QUAD).build();
        Curve roar = Curve.from(0).hold(8).to(14, 1).hold(32).to(40, 0).hold(flight - 18).to(flight - 12, 1).build();
        Serpent d = SpiritDragon.fly(fx, "dragon_storm", anchor, path, new Vector3d(0, 1, 0), travel, scale, segments, roar, 2);
        fx.add(d);
        fx.sound("vfx.sound.roar", s.stage(0, 18, 0), 1.5f, 0.75f);
        // its light runs along with it
        for (int i = 0; i < 3; i++) {
            int lag = i * 7;
            Light.of(fx, "vfx.trib.glow").at(anchor).color(VIOLET).tier(Quality.REDUCED).life(flight).step(2).size(7 - i * 1.4).alpha(fade(0.5 - i * 0.1, 10, flight, 6))
                    .move((age, v) -> {
                        Vector3d p = path.at(Math.max(0, travel.at(age) - lag));
                        v.set((float) (p.x - anchor.getX()), (float) (p.y - anchor.getY()), (float) (p.z - anchor.getZ()));
                    }).show();
        }
    }

    /** The creature's path is in world coordinates. */
    private static Vector3f world(Location anchor, Vector3f offset) {
        return offset.add((float) anchor.getX(), (float) anchor.getY(), (float) anchor.getZ());
    }

    /** Streaks falling around the stage (storm rain, golden rain). */
    private static void rain(WorldFx fx, Scene s, int rgb, int count, double near, int life, Random rnd) {
        for (int i = 0; i < count; i++) {
            Location at = s.at(near + rnd.nextDouble() * 14 - 4, 0, (rnd.nextDouble() - 0.5) * 24);
            Light.of(fx, "vfx.trib.rain").at(at).upright().tier(Quality.REDUCED).color(rgb).size(Curve.constant(0.22), Curve.constant(3.4)).life(life).step(life).alpha(0.7)
                    .move((age, v) -> v.set(0, 15 * (1 - age / life), 0)).show();
        }
    }

    private static void nova(WorldFx fx, Scene s, Location hub, Random rnd) {
        fx.sound("vfx.sound.impact", hub, 1.6f, 0.55f);
        fx.sound(Sound.ENTITY_GENERIC_EXPLODE, hub, 1.2f, 0.6f);
        fx.sound(Sound.BLOCK_BEACON_ACTIVATE, hub, 1.4f, 0.6f);
        fx.sound("fx.gong", hub, 1.6f, 0.5f);
        burst(fx, s.stage(5, HUB, 0), WARM, 46, 18);
        wave(fx, s.focus, GOLD, 56, 6, 28, Quality.MINIMAL);
        wave(fx, s.focus, MOLTEN, 38, 4, 32, Quality.REDUCED);
        for (int i = 0; i < 3; i++) {
            // rings thrown out of the hub in three planes, like a bell struck
            Quaternionf q = s.toOwner().rotateX(new float[]{0, 1.1f, -1.1f}[i]);
            Light.of(fx, "vfx.trib.ring").at(s.stage(i == 0 ? 2 : 4, HUB, 0)).turned(q).tier(i == 0 ? Quality.MINIMAL : Quality.REDUCED).color(i == 0 ? WARM : GOLD).life(16).step(1)
                    .size(Curve.from(3).to(16, 34 - i * 5, Ease.OUT_CUBIC).build()).alpha(decay(1, 5, 16)).show();
        }
        rays(fx, s.stage(6, HUB, 0), GOLD, Curve.from(8).to(16, 30, Ease.OUT_CUBIC).build(), fade(0.95, 2, 84, 56), 84, 0.35f);
        for (int i = 0; i < s.n(34); i++) {
            // sparks of the wheel
            Vector3f d = new Vector3f(rnd.nextFloat() - 0.5f, rnd.nextFloat() - 0.35f, rnd.nextFloat() - 0.5f).normalize(7 + rnd.nextFloat() * 10);
            int life = 22 + rnd.nextInt(26);
            Curve out = Curve.from(0).to(life, 1, Ease.OUT_QUART).build();
            double size = 0.5 + rnd.nextDouble() * 0.8;
            Light.of(fx, i % 3 == 0 ? "vfx.trib.glint" : "vfx.trib.orb").at(hub).tier(i % 2 == 0 ? Quality.REDUCED : Quality.FULL).color(i % 2 == 0 ? GOLD : MOLTEN).life(life).step(2)
                    .size(Curve.from(size).to(life, size * 0.2, Ease.IN_QUAD).build()).alpha(decay(1, life / 2, life))
                    .move((age, v) -> v.set(d).mul(out.f(age)).sub(0, age * age * 0.0035f, 0)).show();
        }
    }

    /** Light falls like rain in the sun and goes out on the ground. */
    private static void goldRain(WorldFx fx, Scene s, Random rnd) {
        for (int i = 0; i < s.n(46); i++) {
            double x = (rnd.nextDouble() - 0.5) * 24, f = rnd.nextDouble() * 18 - 4;
            int delay = rnd.nextInt(44), fall = 26 + rnd.nextInt(14), life = delay + fall;
            float top = 11 + rnd.nextFloat() * 4;
            boolean drop = i % 3 != 0;
            Curve alpha = Curve.from(0).hold(Math.max(1, delay)).to(delay + 4, 0.95).hold(life - 5).to(life, 0).build();
            Light l = Light.of(fx, drop ? "vfx.trib.rain" : "vfx.trib.glint").at(s.at(f, 0, x)).tier(drop ? Quality.REDUCED : Quality.MINIMAL).color(drop ? GOLD : WARM)
                    .alpha(alpha).life(life).step(3).move((age, v) -> v.set(0, top * (1 - Math.max(0, age - delay) / (float) fall) + 0.2f, 0));
            if (drop) l.upright().size(Curve.constant(0.22), Curve.constant(1.7));
            else l.size(0.5);
            l.show();
        }
    }
}
