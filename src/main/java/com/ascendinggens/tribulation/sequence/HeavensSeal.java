package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

import static com.ascendinggens.tribulation.Stagecraft.*;
import static com.ascendinggens.tribulation.sequence.Sequence.fx;
import static com.ascendinggens.tribulation.sequence.Sequence.w;

/**
 * Foundation Establishment: heaven sets its seal. This one is earth and weight. Eight pillars are driven up out of the
 * ground one after another around a great array, the storm answers and strikes them awake, chains of light close the
 * ring, and then the seal of heaven itself, a block of jade the size of a house, comes down out of the eye of the storm.
 * What it leaves in the ground is the cultivator's foundation.
 */
public final class HeavensSeal implements Sequence {

    static final int JADE = 0x4FE0B0, EARTH = 0xB9A98A;
    private static final int PILLARS = 8;
    private static final double RING = 11.2, SKY = 26, PILLAR = 1.0;
    /** When each pillar rises: the beat quickens. */
    private static final int[] RISE = {20, 33, 45, 55, 64, 71, 77, 82};
    /** Far ones first, then left and right in turn, the nearest pair last. */
    private static final int[] ORDER = {3, 4, 2, 5, 1, 6, 0, 7};
    private static final int WAVES = 104, SEAL = 138, DROP = 162, HIT = 170, SHATTER = 190, END = 262;

    @Override public double distance() { return 15.5; }

    @Override public double height() { return 11; }

    @Override public int[] night() { return new int[]{14, SHATTER}; }

    @Override
    public Score compose(Scene s) {
        Random rnd = new Random();
        Location sky = s.stage(12, SKY, 0);
        Score score = new Score("heavens_seal", WAVES, HIT, SHATTER, END).reveal(SHATTER + 8);

        // --- the ground remembers it was a mountain
        score.at(0, fx(fx -> {
            fx.sound("fx.tribulation.thunder", sky, 1f, 0.7f);
            fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, s.focus, 1f, 0.5f);
            Light.of(fx, "vfx.trib.earth_array").at(s.stage(0, 0.08, 0)).flat().life(SHATTER + 40).step(3).spin(0.12f, 0)
                    .size(Curve.from(1).to(34, 28, Ease.OUT_CUBIC).hold(SHATTER).to(SHATTER + 40, 32, Ease.IN_QUAD).build())
                    .alpha(Curve.from(0).to(20, 0.65, Ease.OUT_QUAD).hold(WAVES).to(WAVES + 4, 1).hold(SHATTER).to(SHATTER + 40, 0, Ease.IN_QUAD).build()).show();
            storm(fx, s, sky, 112, SHATTER + 28, 70, rnd);
            mist(fx, s.stage(0, 0, 0), EARTH, 0.3, s.n(10), 6, 15, 0.5, 5, 150, Quality.REDUCED, rnd);
        }));
        for (int k = 0; k < PILLARS; k++) {
            int beat = k;
            score.at(RISE[k], fx(fx -> rise(fx, s, ORDER[beat], RISE[beat], beat, rnd)));
        }
        score.every(24, WAVES - 6, 17, Quality.REDUCED, (ctx, t) -> {
            stormLight(w(ctx), sky, 0xB9C8FF, 112, 24 + t, 0.35 + t * 0.005);
            w(ctx).sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, sky, 0.5f, 0.55f + rnd.nextFloat() * 0.2f);
        });

        // --- heaven answers: lightning wakes the pillars, chains close the ring
        score.every(WAVES, WAVES + 12, 4, Quality.MINIMAL, (ctx, t) -> strike(w(ctx), s, new int[]{4, 1, 6, 3}[t / 4], WAVES + t, rnd));
        score.at(WAVES + 20, fx(fx -> {
            for (int i : new int[]{0, 2, 5, 7}) strike(fx, s, i, WAVES + 20, rnd);
            stormLight(fx, sky, 0xDDE6FF, 112, WAVES + 20, 0.9);
        }));
        score.at(WAVES + 22, fx(fx -> {
            fx.sound(Sound.BLOCK_CHAIN_PLACE, s.focus, 1.4f, 0.5f);
            fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, s.focus, 1f, 0.7f);
            for (int i = 0; i < PILLARS; i++) {
                // open between the nearest pair: the cultivator looks in through there
                if (i < PILLARS - 1) chain(fx, s, i, (i + 1) % PILLARS, SHATTER - WAVES - 22);
                Location top = top(s, i), foot = s.stage(0, 0.2, 0);
                inflowLine(fx, top, foot, s, rnd);
            }
            glow(fx, s.stage(0, 0.4, 0), GOLD, Curve.from(3).to(HIT - WAVES - 22, 13, Ease.IN_QUAD).build(), fade(0.7, 20, HIT - WAVES - 22, 3), HIT - WAVES - 22);
        }));

        // --- the seal comes down
        score.at(SEAL, fx(fx -> {
            fx.sound(Sound.BLOCK_END_PORTAL_SPAWN, sky, 0.5f, 0.6f);
            fx.sound("fx.gong", sky, 1.2f, 0.6f);
            rays(fx, s.stage(5, 15, 0), WARM, Curve.from(8).to(24, 36, Ease.OUT_CUBIC).build(), fade(0.8, 8, HIT - SEAL, 6), HIT - SEAL, 0.6f);
            Light.of(fx, "vfx.trib.beam").at(s.stage(6, 0, 0)).upright().color(WARM).life(HIT - SEAL).step(2)
                    .size(Curve.from(2).to(HIT - SEAL, 15, Ease.IN_QUAD).build(), Curve.constant(SKY * 2)).alpha(fade(0.42, 10, HIT - SEAL, 4)).show();
            seal(fx, s);
        }));
        score.at(DROP, fx(fx -> {
            fx.sound(Sound.ENTITY_PHANTOM_SWOOP, s.stage(0, 12, 0), 2f, 0.5f);
            for (int i = 0; i < 10; i++) {
                // air torn along its sides
                Vector3f d = s.dir(Math.sin(i * 0.63) * 5.4, 0, Math.cos(i * 0.63) * 5.4);
                Light.of(fx, "vfx.trib.rain").at(s.stage(0, 9, 0).add(d.x, 0, d.z)).upright().tier(Quality.REDUCED).color(WARM)
                        .size(Curve.constant(0.5), Curve.from(6).to(8, 15, Ease.IN_QUAD).build()).alpha(fade(0.9, 3, 9, 3)).life(9).step(1).show();
            }
        }));
        score.at(HIT, fx(fx -> {
            fx.sound("vfx.sound.impact", s.focus, 1.4f, 0.6f);
            fx.sound(Sound.ITEM_MACE_SMASH_GROUND_HEAVY, s.focus, 2f, 0.5f);
            fx.sound(Sound.BLOCK_ANVIL_LAND, s.focus, 0.9f, 0.5f);
            fx.sound("fx.gong", s.focus, 1.6f, 0.45f);
            burst(fx, s.stage(0, 1.5, 0), WARM, 26, 14);
            wave(fx, s.focus, GOLD, 60, 7, 28, Quality.MINIMAL);
            wave(fx, s.focus, JADE, 34, 3.2, 30, Quality.REDUCED);
            pulse(fx, s.focus, WARM, 8, 40, 18, Quality.MINIMAL);
            dust(fx, s.focus, EARTH, s.n(22), 6, 19, 6.5, 50, Quality.REDUCED, rnd);
            Vfx.debris(fx, s.stage(0, 0.2, 0), Quality.REDUCED, Vfx.debrisPalette(s.focus, 3), s.n(26), 4.5f, 0.42f, 40, rnd);
        }));
        score.at(HIT + 1, fx(fx -> Light.of(fx, "vfx.trib.seal_print").at(s.stage(0, 0.14, 0)).turned(s.toOwner().rotateX((float) (-Math.PI / 2)))
                .life(END - HIT - 4).step(4).size(Curve.from(11.4).to(END - HIT - 4, 12).build())
                .alpha(Curve.from(1).hold(END - HIT - 40).to(END - HIT - 4, 0, Ease.IN_QUAD).build()).show()));

        // --- it gives itself to the one who stood under it
        score.at(SHATTER, fx(fx -> shatter(fx, s, rnd)));
        score.at(SHATTER + 2, fx(fx -> glyph(fx, s, s.stage(-1, 8.2, 0), GOLD, 8, 1, 38)));
        score.at(SHATTER + 8, fx(fx -> {
            fx.sound("technique.proc.large", s.feet, 1f, 0.8f);
            aura(fx, s, JADE, 1.2, END - SHATTER - 12);
            haloBehind(fx, s, "vfx.trib.ring", JADE, 1.7, END - SHATTER - 12);
        }));
        score.at(SHATTER + 24, fx(fx -> {
            for (int i = 0; i < PILLARS; i++) {
                Location t = top(s, i);
                burst(fx, t, JADE, 3, 12);
                intoOwner(fx, s, t, "vfx.trib.orb", i % 2 == 0 ? JADE : GOLD, 2, 0.8, 0.5, 20, 12, Quality.REDUCED, rnd);
                dust(fx, pillar(s, i), EARTH, 4, 0.6, 2.4, 1.8, 26, Quality.FULL, rnd);
            }
            fx.sound(Sound.BLOCK_BASALT_BREAK, s.focus, 1.4f, 0.5f);
        }));
        score.at(SHATTER + 50, fx(fx -> {
            pulse(fx, s.body(), GOLD, 1, 14, 16, Quality.MINIMAL);
            wave(fx, s.body(), JADE, 11, 1.1, 16, Quality.REDUCED);
            motes(fx, s.focus, WARM, s.n(18), 8, 6, 22, Quality.REDUCED, rnd);
            fx.sound("realm.stage", s.feet, 1f, 0.8f);
        }));
        return score;
    }

    // ------------------------------------------------------------------ places

    private static Location pillar(Scene s, int i) {
        double a = Math.PI * 2 * (i + 0.5) / PILLARS;       // 0 and 7 are the nearest pair, the cultivator stands between them
        return s.stage(-Math.cos(a) * RING, 0, Math.sin(a) * RING);
    }

    private static Location top(Scene s, int i) { return pillar(s, i).add(0, 8.0 * PILLAR / 0.9 + 0.4, 0); }

    // ------------------------------------------------------------------ pieces

    private static void rise(WorldFx fx, Scene s, int i, int now, int beat, Random rnd) {
        Location foot = pillar(s, i);
        int life = SHATTER + 44 - now, sink = life - 22;
        Curve y = Curve.from(-8.2).to(7, 0.35, Ease.OUT_CUBIC).to(10, 0, Ease.IN_OUT_SINE).hold(sink).to(life, -8.6, Ease.IN_CUBIC).build();
        float turn = s.back() + (float) (Math.PI * 2 * (i + 0.5) / PILLARS);
        com.ascendinggens.fx.bukkit.Actor.Motion m0 = (age, m) -> {
            float shake = age > sink ? (float) Math.sin(age * 2.6) * 0.05f : 0;
            m.translate(shake, y.f(age), 0).rotateY(-turn).scale((float) PILLAR);
        };
        solid(fx, "trib_pillar", "body", foot, Quality.MINIMAL, life, 2, m0);
        dust(fx, foot, EARTH, 6, 0.8, 3.2, 2.2, 22, Quality.REDUCED, rnd);
        List<org.bukkit.block.data.BlockData> ground = Vfx.debrisPalette(foot, 1);
        Vfx.debris(fx, foot, Quality.REDUCED, ground, 5, 1.2f, 0.22f, 22, rnd);
        pulse(fx, foot, JADE, 1, 6.5, 12, Quality.FULL);
        fx.sound(Sound.ITEM_MACE_SMASH_GROUND, foot, 1.5f, 0.5f + beat * 0.05f);
        fx.sound(Sound.BLOCK_DEEPSLATE_PLACE, foot, 1.6f, 0.5f + beat * 0.05f);
        fx.put("pillar." + i, now);
    }

    /** Lightning hits a pillar: its inscriptions light up and stay lit. */
    private static void strike(WorldFx fx, Scene s, int i, int now, Random rnd) {
        Location top = top(s, i), foot = pillar(s, i);
        bolt(fx, top, 0xCFE0FF, SKY - 8, 1, rnd);
        fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, foot, 1.2f, 0.8f + rnd.nextFloat() * 0.3f);
        fx.sound(Sound.ITEM_TRIDENT_THUNDER, foot, 0.5f, 1.1f);
        int life = SHATTER + 22 - now;
        float turn = s.back() + (float) (Math.PI * 2 * (i + 0.5) / PILLARS);
        solid(fx, "trib_pillar", "script", foot, Quality.MINIMAL, life, life, (age, m) -> m.rotateY(-turn).scale((float) PILLAR * 1.004f));
        glow(fx, top, GOLD, Curve.from(3.4).to(10, 1.7, Ease.OUT_QUAD).hold(life).build(), fade(0.75, 1, life, 12), life);
    }

    private static void chain(WorldFx fx, Scene s, int i, int j, int life) {
        Location a = top(s, i).add(0, -1.5, 0), b = top(s, j).add(0, -1.5, 0);
        thread(fx, "vfx.trib.chain", a, b, s.eyes, GOLD, 0.9, fade(0.95, 5, life, 8), life, Quality.MINIMAL);
        Location a2 = top(s, i).add(0, -4.6, 0), b2 = top(s, j).add(0, -4.6, 0);
        thread(fx, "vfx.trib.chain", a2, b2, s.eyes, JADE, 0.6, fade(0.7, 9, life, 8), life, Quality.FULL);
    }

    /** Threads that run down from a pillar's head into the middle of the array. */
    private static void inflowLine(WorldFx fx, Location from, Location to, Scene s, Random rnd) {
        for (int k = 0; k < 2; k++) {
            int delay = k * 12 + rnd.nextInt(6), life = 24 + delay;
            Vector3f d = to.toVector().subtract(from.toVector()).toVector3f(), eye = s.eyes.toVector().subtract(from.toVector()).toVector3f();
            Light.of(fx, "vfx.trib.streak").at(from).tier(Quality.REDUCED).color(k == 0 ? GOLD : JADE).life(life).step(2)
                    .alpha(Curve.from(0).hold(Math.max(1, delay)).to(delay + 5, 1).hold(life - 4).to(life, 0).build()).motion((age, m) -> {
                        float u = (float) Ease.IN_QUAD.at(Math.max(0, age - delay) / 24.0);
                        Vector3f p = new Vector3f(d).mul(u);
                        m.translate(p).rotate(Light.along(d, new Vector3f(eye).sub(p))).scale(3.6f, 0.34f, 1);
                    }).show();
        }
    }

    /** The great seal: it looks out of the storm's eye, hangs there turning, then falls. */
    private static void seal(WorldFx fx, Scene s) {
        float size = 1.65f;
        int drop = DROP - SEAL, hit = HIT - SEAL, life = SHATTER - SEAL;
        Curve y = Curve.from(SKY + 4).to(drop, 11.5, Ease.OUT_CUBIC).to(hit, 0.12, Ease.IN_CUBIC).to(hit + 2, -0.35, Ease.OUT_QUAD).hold(life).build();
        Curve turn = Curve.from(-1.1).to(drop, 0, Ease.OUT_CUBIC).build();
        com.ascendinggens.fx.bukkit.Actor.Motion m0 = (age, m) -> {
            // before it breaks it trembles
            float shake = age > life - 12 ? (float) Math.sin(age * 2.9) * 0.05f : 0;
            m.translate(shake, y.f(age), shake).rotateY(s.back() + turn.f(age)).scale(size);
        };
        solid(fx, "trib_seal", "body", s.focus, Quality.MINIMAL, life, 1, m0);
        solid(fx, "trib_seal", "beast", s.focus, Quality.MINIMAL, life, 1, m0);
        solid(fx, "trib_seal", "script", s.focus, Quality.MINIMAL, hit + 1, 1, m0);
        Light.of(fx, "vfx.trib.glow").at(s.focus).color(GOLD).life(hit).step(1).size(12).alpha(fade(0.6, 10, hit, 2)).move((age, v) -> v.set(0, y.f(age) - 0.6f, 0)).show();
        // light leaks from the cracks before it goes
        Light.of(fx, "vfx.trib.glow").at(s.stage(0, 4.2, 0)).color(WARM).life(life).step(2).size(Curve.from(6).hold(life - 14).to(life, 16, Ease.IN_QUAD).build())
                .alpha(Curve.from(0).hold(life - 14).to(life, 0.9, Ease.IN_QUAD).build()).show();
    }

    private static void shatter(WorldFx fx, Scene s, Random rnd) {
        Location mid = s.stage(0, 4.2, 0);
        fx.sound(Sound.BLOCK_AMETHYST_CLUSTER_BREAK, mid, 2f, 0.5f);
        fx.sound(Sound.BLOCK_GLASS_BREAK, mid, 1.4f, 0.5f);
        fx.sound(Sound.BLOCK_BEACON_ACTIVATE, mid, 1.2f, 0.8f);
        burst(fx, mid, WARM, 30, 12);
        rays(fx, s.stage(3, 4.2, 0), WARM, Curve.from(6).to(12, 28, Ease.OUT_CUBIC).build(), fade(0.85, 3, 60, 36), 60, 0.5f);
        wave(fx, s.focus, WARM, 26, 3, 20, Quality.REDUCED);
        for (int i = 0; i < s.n(30); i++) {
            // pieces fly out, slow down in the air, and fade into light
            Vector3f d = new Vector3f(rnd.nextFloat() - 0.5f, rnd.nextFloat() * 0.8f - 0.15f, rnd.nextFloat() - 0.5f).normalize((float) (4.5 + rnd.nextFloat() * 8));
            // none of them flies into the cultivator's face
            Vector3f near = s.dir(-1, 0, 0);
            float towards = d.dot(near);
            if (towards > 3) d.sub(near.mul(towards - 3));
            Vector3f p0 = new Vector3f((rnd.nextFloat() - 0.5f) * 5, (rnd.nextFloat() - 0.5f) * 4, (rnd.nextFloat() - 0.5f) * 5);
            float wx = (rnd.nextFloat() - 0.5f) * 0.3f, wy = (rnd.nextFloat() - 0.5f) * 0.3f, size = 0.7f + rnd.nextFloat() * 1.2f;
            int life = 26 + rnd.nextInt(18);
            Curve out = Curve.from(0).to(life, 1, Ease.OUT_QUART).build(), sz = Curve.from(size).hold(life * 0.55).to(life, 0.02, Ease.IN_QUAD).build();
            solid(fx, "trib_shard", "s" + (i % 7 == 0 ? 2 : i % 2), mid, i % 2 == 0 ? Quality.MINIMAL : Quality.REDUCED, life, 2, (age, m) -> {
                float u = out.f(age);
                m.translate(p0.x + d.x * u, p0.y + d.y * u - age * age * 0.0016f, p0.z + d.z * u).rotateXYZ(wx * age, wy * age, wx * age).scale(sz.f(age));
            });
        }
        intoOwner(fx, s, mid, "vfx.trib.orb", JADE, s.n(14), 3.2, 0.6, 26, 22, Quality.MINIMAL, rnd);
        intoOwner(fx, s, mid, "vfx.trib.glint", WARM, s.n(12), 3.6, 0.9, 30, 24, Quality.REDUCED, rnd);
    }
}
