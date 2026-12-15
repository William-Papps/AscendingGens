package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.FxContext;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Actor;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.fx.rig.Rig;
import com.ascendinggens.fx.rig.Rigs;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Display;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Random;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Thousand Sword Formation: the hundred swords the caster has gathered take shape overhead and strike.
 *
 * <ol>
 *   <li><b>ANTICIPATION (14)</b> a sword array opens in the air over the target and a seal marks the ground; the
 *   first swords of the ring flick into being, point down, each with a glint and a rising chime.</li>
 *   <li><b>MANIFESTATION (26)</b> the ring fills and spins up; the great sword forms at its centre and climbs. The ring
 *   brakes and locks, and every sword swings its point onto its own mark on the ground.</li>
 *   <li><b>IMPACT (34)</b> the ring fires in sequence around the circle: each sword draws back, then flies a curved
 *   path and buries itself, while a rain of swords of light falls between them. When the ring is spent the great sword
 *   lifts once more and drops into the seal: flash, two shockwaves, slashes thrown outwards, cracks, rubble.</li>
 *   <li><b>AFTERMATH (24)</b> the swords stand quivering in the ground, then dissolve into motes; the array closes.</li>
 * </ol>
 *
 * The "thousand" is an impression: at most seventeen modelled swords, the rest are single sprites that live six ticks.
 * Presentation only: the cast is immutable and nothing here changes the world or pays anything.
 */
public final class SwordFormationFx {
    private SwordFormationFx() {}

    static final int ANTICIPATION = 14, MANIFESTATION = 26, IMPACT = 34, AFTERMATH = 24;
    private static final int TOTAL = ANTICIPATION + MANIFESTATION + IMPACT + AFTERMATH;
    /** Global tick at which the ring's swords are spawned (their age 0), when the ring locks, when it starts firing. */
    private static final int BORN = 4, LOCK = ANTICIPATION + 16, FIRE = ANTICIPATION + MANIFESTATION;
    private static final int FLIGHT = 6, PULL = 3;
    /** IMPACT tick at which the great sword lands. */
    private static final int FINAL = 29;
    private static final float RING = 5.0f;

    private static final String ARRAY = "vfx.circle.sword_array", SEAL = "vfx.circle.seal_azure", SOFT = "vfx.ring.soft_azure",
            SHOCK = "vfx.ring.shock_azure", SHOCK_W = "vfx.ring.shock_white", STAR = "vfx.flash.star_azure", STAR_W = "vfx.flash.star_white",
            BURST = "vfx.flash.burst_azure", SLASH = "vfx.flash.slash_azure", SHARD = "vfx.mote.shard_azure", ORB = "vfx.mote.orb_azure",
            LIGHT_SWORD = "vfx.sword.spirit_azure", LIGHT_SWORD_W = "vfx.sword.spirit_white", PILLAR = "vfx.beam.pillar_azure",
            CRACK = "vfx.decal.crack_azure", DUST = "vfx.ring.dust", PUFF = "vfx.cloud.puff_dust";
    private static final String[] BONES = {"jian", "blade", "needle"};

    /** One sword of the ring: where it hangs, where it lands, when it appears and fires. Ages are the actor's. */
    private static final class Blade {
        String bone;
        float ang0, size, roll, length;
        int appear, launch, land;
        final Vector3f hang = new Vector3f(), ctrl = new Vector3f(), rest = new Vector3f(), mark = new Vector3f();
        final Vector3f aim = new Vector3f(), dirLand = new Vector3f();
    }

    private record Plan(Location ground, float height, Blade[] blades, float greatSize, int stage, long seed, float yaw) {}

    public static Choreography create(TechniqueCast cast) {
        int stage = Math.max(0, Math.min(3, cast.stage()));
        Location g = Vfx.ground(cast.target());
        float height = 8.5f + 0.5f * stage;
        long seed = cast.target().getBlockX() * 73L + cast.target().getBlockZ() * 19L + stage;
        float yaw = (float) Math.atan2(cast.facing().getX(), cast.facing().getZ());
        Particle.DustOptions azure = dust(0x5FA8FF, 1.3f), pale = dust(0xD0EEFF, 1.0f);
        Curve spin = spin();

        Choreography.Builder b = Choreography.builder("sword_formation")
                .stage(Stage.ANTICIPATION, ANTICIPATION)
                .stage(Stage.MANIFESTATION, MANIFESTATION)
                .stage(Stage.IMPACT, IMPACT)
                .stage(Stage.AFTERMATH, AFTERMATH);

        // ---------------------------------------------------------------- 1. the array opens
        b.at(Stage.ANTICIPATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.BLOCK_BEACON_ACTIVATE, g, 0.8f, 1.5f);
            fx.sound(Sound.ITEM_TRIDENT_RETURN, g, 1.0f, 0.7f);
            int sealLife = FIRE + FINAL + 1;
            Vfx.disc(fx, SEAL, g.clone().add(0, 0.04, 0), Quality.MINIMAL, sealLife,
                    Curve.from(0.4).to(8, 7.0, Ease.OUT_BACK).to(FIRE + FINAL - 8, 7.0).to(sealLife, 3.0, Ease.IN_CUBIC).build(), -2.4f, 0);
            int life = TOTAL - 8;
            Vfx.sky(fx, ARRAY, g.clone().add(0, height + 1.0, 0), Quality.MINIMAL, life,
                    Curve.from(0.5).to(10, 13.5, Ease.OUT_BACK).to(life - 10, 13.5).to(life, 1.0, Ease.IN_BACK).build(), 2.6f, 0);
            Vfx.sky(fx, SEAL, g.clone().add(0, height + 0.4, 0), Quality.REDUCED, life,
                    Curve.from(0.3).to(3, 0.3).to(12, 5.6, Ease.OUT_BACK).to(life - 10, 5.6).to(life, 0.5, Ease.IN_BACK).build(), -5.2f, 30);
        });
        b.at(Stage.ANTICIPATION, BORN, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Plan plan = plan(g, height, stage, seed, yaw, q(ctx, 12 + 2 * Math.min(2, stage), 8, 5), spin);
            fx.put("plan", plan);
            Rig rig = Rigs.get("swords");
            for (Blade s : plan.blades) ringSword(fx, rig, plan, s, spin);
        });
        // every sword arrives with a glint and a chime a little higher than the last
        b.during(Stage.ANTICIPATION, BORN, ANTICIPATION - 1, 1, Quality.MINIMAL, (ctx, t) -> arrivals(ctx, g, t));
        b.during(Stage.MANIFESTATION, 0, MANIFESTATION - 1, 1, Quality.MINIMAL, (ctx, t) -> arrivals(ctx, g, ANTICIPATION - BORN + t));

        // ---------------------------------------------------------------- 2. the great sword, the lock
        b.at(Stage.MANIFESTATION, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Plan plan = fx.get("plan");
            if (plan == null) return;
            greatSword(fx, Rigs.get("swords"), plan);
            fx.sound(Sound.BLOCK_BEACON_POWER_SELECT, g, 1.0f, 1.2f);
            fx.sound(Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, g, 0.7f, 1.4f);
            Vfx.flash(fx, STAR, g.clone().add(0, height + 2.5, 0), Quality.REDUCED, 5, 6);
            Vfx.risingMotes(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 12, 6, 0), 5.0f, height, MANIFESTATION + 6, 14, new Random(seed));
        });
        b.during(Stage.MANIFESTATION, 2, 14, 4, Quality.REDUCED, (ctx, t) ->
                w(ctx).sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, g, 0.5f, 0.6f + t * 0.03f));
        b.at(Stage.MANIFESTATION, 16, (ctx, t) -> {
            // the ring stops dead and every point swings onto its mark
            WorldFx fx = w(ctx);
            fx.sound(Sound.ITEM_ARMOR_EQUIP_NETHERITE, g, 1.2f, 1.3f);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_RESONATE, g, 1.0f, 1.6f);
            Vfx.shockwave(fx, SOFT, g.clone().add(0, height + 0.2, 0), Quality.REDUCED, 4, 14, 8, true);
            Plan plan = fx.get("plan");
            if (plan == null) return;
            for (Blade s : plan.blades) {
                Curve size = Curve.from(0.3).to(3, 1.5, Ease.OUT_QUAD).to(MANIFESTATION - 16 + s.land - (FIRE - BORN), 0.9).build();
                Vfx.disc(fx, SOFT, g.clone().add(s.mark.x, 0.05, s.mark.z), Quality.FULL, MANIFESTATION - 16 + s.land - (FIRE - BORN), size, 6f, 0);
            }
        });

        // ---------------------------------------------------------------- 3. the volley, the rain, the great sword
        b.during(Stage.IMPACT, 0, IMPACT - 1, 1, Quality.MINIMAL, (ctx, t) -> volley(ctx, g, t, azure, pale));
        b.during(Stage.IMPACT, 0, FINAL - 5, 1, Quality.REDUCED, (ctx, t) -> rain(ctx, g, height, seed + 500 + t, yaw));
        b.during(Stage.IMPACT, FINAL - 12, FINAL - 4, 4, Quality.MINIMAL, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Curve size = Curve.from(10).to(8, 1.6, Ease.IN_QUAD).build();
            Actor a = fx.sprite(SOFT, g.clone().add(0, 0.06, 0), Quality.MINIMAL, Display.Billboard.FIXED, 8, 1, (age, m) -> {
                float s = size.f(age);
                m.scale(s, 1, s);
            });
            Vfx.dissolve(a, SOFT, 8, 3);
            fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, g, 0.7f, 0.9f + t * 0.06f);
        });
        b.at(Stage.IMPACT, FINAL - 5, (ctx, t) -> {
            WorldFx fx = w(ctx);
            fx.sound(Sound.ITEM_TRIDENT_RIPTIDE_2, g, 1.2f, 0.6f);
            fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, g, 1.0f, 0.5f);
        });
        b.at(Stage.IMPACT, FINAL, (ctx, t) -> finalStrike(ctx, g, height, seed, azure, pale));
        b.at(Stage.IMPACT, FINAL + 2, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Vfx.shockwave(fx, SHOCK, g.clone().add(0, 0.10, 0), Quality.MINIMAL, 1.5f, 13, 12);
            Curve size = Curve.from(2.5).to(18, 11, Ease.OUT_CUBIC).build();
            Actor a = fx.sprite(DUST, g.clone().add(0, 0.25, 0), Quality.REDUCED, Display.Billboard.FIXED, 18, 1, (age, m) -> {
                float s = size.f(age);
                m.rotateY(age * 0.015f).scale(s, 1, s);
            });
            Vfx.dissolve(a, DUST, 18, 10);
        });

        // ---------------------------------------------------------------- 4. aftermath
        b.at(Stage.AFTERMATH, 0, (ctx, t) -> {
            WorldFx fx = w(ctx);
            Vfx.embers(fx, ORB, g.clone().add(0, 0.3, 0), Quality.REDUCED, q(ctx, 14, 7, 0), 5.0f, 6, AFTERMATH - 3, new Random(seed + 9));
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, g, 1.0f, 0.7f);
        });
        b.during(Stage.AFTERMATH, 2, AFTERMATH - 8, 4, Quality.MINIMAL, (ctx, t) ->
                w(ctx).particle(Particle.DUST, g.clone().add(0, 1.0, 0), q(ctx, 8, 4, 2), 3.0, 0.9, 3.0, 0, t % 8 == 0 ? pale : azure, Quality.MINIMAL));
        b.at(Stage.AFTERMATH, 10, (ctx, t) -> w(ctx).sound(Sound.BLOCK_BEACON_DEACTIVATE, g, 0.7f, 1.5f));
        return b.build();
    }

    // ------------------------------------------------------------------ the plan

    /** How far the ring has turned by a sword's age: it spins up, then brakes hard into the lock. */
    private static Curve spin() {
        int lock = LOCK - BORN;
        return Curve.from(0).to(lock * 0.6, 2.4, Ease.IN_QUAD).to(lock, 4.1, Ease.OUT_CUBIC).build();
    }

    private static Plan plan(Location g, float height, int stage, long seed, float yaw, int count, Curve spin) {
        Random rnd = new Random(seed);
        Blade[] blades = new Blade[count];
        int lock = LOCK - BORN, fire = FIRE - BORN;
        int stride = count % 5 == 0 ? 3 : 5;                  // firing order: around the ring in a star, not in a row
        float locked = spin.f(lock);
        for (int i = 0; i < count; i++) {
            Blade s = blades[i] = new Blade();
            s.bone = BONES[i % BONES.length];
            s.size = 1.35f + rnd.nextFloat() * 0.35f + 0.08f * stage;
            s.length = (s.bone.equals("needle") ? 29 : s.bone.equals("blade") ? 23 : 26) / 16f * s.size;
            s.ang0 = (float) (Math.PI * 2 * i / count);
            s.roll = rnd.nextFloat() * 6.28f;
            s.appear = (int) (i * 20f / count);
            int order = (i * stride) % count;
            s.launch = fire + PULL + (int) (order * (FINAL - 9f - PULL) / Math.max(1, count - 1));
            s.land = s.launch + FLIGHT;
            float a = s.ang0 + locked;
            s.hang.set((float) Math.cos(a) * RING, height, (float) Math.sin(a) * RING);
            // its mark: inside the seal, on the far side of the centre from where it hangs (the volley crosses over)
            float ma = a + 2.6f + (rnd.nextFloat() - 0.5f) * 1.2f, mr = 1.6f + rnd.nextFloat() * 2.6f;
            s.mark.set((float) Math.cos(ma) * mr, 0, (float) Math.sin(ma) * mr);
            // it comes in steeply but not straight: from above its own side of the ring
            Vector3f from = new Vector3f(s.hang).lerp(new Vector3f(s.mark.x, height, s.mark.z), 0.55f).add(0, 1.5f, 0);
            s.dirLand.set(s.mark).sub(from).normalize();
            s.rest.set(s.mark).fma(-0.6f * s.length, s.dirLand);
            s.ctrl.set(s.rest).fma(-0.5f * s.rest.distance(s.hang), s.dirLand);
            s.aim.set(s.ctrl).sub(s.hang).normalize();
        }
        return new Plan(g, height, blades, 3.0f + 0.25f * stage, stage, seed, yaw);
    }

    /** Where a ring sword's guard is and which way its point faces, at an actor age. */
    private static void place(Blade s, Curve spin, float age, Vector3f pos, Vector3f dir) {
        int lock = LOCK - BORN;
        if (age >= s.land) {
            pos.set(s.rest);
            dir.set(s.dirLand);
            return;
        }
        if (age >= s.launch) {
            float u = (age - s.launch) / (float) FLIGHT, e = u * u, k = 1 - e;
            Vector3f start = new Vector3f(s.hang).fma(-0.8f, s.aim);
            pos.set(start).mul(k * k).fma(2 * k * e, s.ctrl).fma(e * e, s.rest);
            dir.set(s.ctrl).sub(start).mul(k).fma(e, new Vector3f(s.rest).sub(s.ctrl)).normalize();
            return;
        }
        float a = s.ang0 + spin.f(age);
        pos.set((float) Math.cos(a) * RING, s.hang.y + 0.15f * (float) Math.sin(age * 0.2f + s.ang0 * 3) * Math.max(0, 1 - age / (float) lock), (float) Math.sin(a) * RING);
        float blend = (float) Ease.IN_OUT_SINE.at(Math.max(0, Math.min(1, (age - (lock - 1)) / 7f)));
        dir.set(0, -1, 0).lerp(s.aim, blend).normalize();
        if (age >= s.launch - PULL) pos.fma(-0.8f * (float) Ease.OUT_QUAD.at((age - (s.launch - PULL)) / (float) PULL), s.aim);
    }

    private static void ringSword(WorldFx fx, Rig rig, Plan plan, Blade s, Curve spin) {
        int life = TOTAL - BORN - 3;
        Curve grow = Curve.from(0.001).to(s.appear, 0.001).to(s.appear + 5, s.size, Ease.OUT_BACK).build();
        Vector3f pos = new Vector3f(), dir = new Vector3f();
        Quaternionf q = new Quaternionf();
        Actor a = Vfx.prop(fx, rig, s.bone, plan.ground, Quality.MINIMAL, life, 1, (age, m) -> {
            place(s, spin, age, pos, dir);
            m.translate(pos.x, pos.y, pos.z).rotate(q.rotationTo(0, -1, 0, dir.x, dir.y, dir.z));
            if (age >= s.land) {
                // stuck in the ground, ringing: a quiver that dies away
                float dt = age - s.land;
                m.rotateZ(0.16f * (float) (Math.exp(-dt * 0.22) * Math.sin(dt * 1.9)));
            }
            m.rotateX((float) Math.PI).rotateY(s.roll + (age < s.launch ? age * 0.05f : 0)).scale(grow.f(age));
        });
        Vfx.dissolve(a, rig.bones().get(rig.bone(s.bone)).asset(), life, 9);
    }

    private static void greatSword(WorldFx fx, Rig rig, Plan plan) {
        int life = TOTAL - ANTICIPATION - 3;
        int land = MANIFESTATION + FINAL;                    // actor age at which it hits
        float size = plan.greatSize, length = 40 / 16f * size, h = plan.height;
        Curve grow = Curve.from(0.001).to(9, size, Ease.OUT_BACK).build();
        Curve y = Curve.from(h + 1.5).to(MANIFESTATION, h + 3.2, Ease.OUT_QUAD)
                .to(land - 9, h + 3.4)
                .to(land - 4, h + 4.6, Ease.OUT_QUAD)             // the last lift before the drop
                .to(land, 0.6 * length, Ease.IN_CUBIC)
                .build();
        Curve turn = Curve.from(0).to(land - 10, 0.11 * (land - 10)).to(land - 4, 0.11 * (land - 10) + 0.25, Ease.OUT_QUAD).build();
        float face = plan.yaw - turn.f(land);
        Actor a = Vfx.prop(fx, rig, "great", plan.ground, Quality.MINIMAL, life, 1, (age, m) -> {
            m.translate(0, y.f(age), 0);
            if (age >= land) {
                float dt = age - land;
                m.rotateZ(0.07f * (float) (Math.exp(-dt * 0.16) * Math.sin(dt * 1.6)));
            }
            m.rotateX((float) Math.PI).rotateY(face + turn.f(age)).scale(grow.f(age));
        });
        Vfx.dissolve(a, rig.bones().get(rig.bone("great")).asset(), life, 10);
    }

    // ------------------------------------------------------------------ beats

    private static void arrivals(FxContext ctx, Location g, int age) {
        WorldFx fx = w(ctx);
        Plan plan = fx.get("plan");
        if (plan == null) return;
        Curve spin = spin();
        Vector3f pos = new Vector3f(), dir = new Vector3f();
        for (int i = 0; i < plan.blades.length; i++) {
            Blade s = plan.blades[i];
            if (s.appear != age) continue;
            place(s, spin, age, pos, dir);
            Location at = g.clone().add(pos.x, pos.y - 0.6, pos.z);
            Vfx.flash(fx, STAR, at, Quality.REDUCED, 2.0f, 4);
            fx.particle(Particle.END_ROD, at, 3, 0.15, 0.4, 0.15, 0.02, null, Quality.REDUCED);
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, at, 0.9f, 0.8f + 1.0f * i / plan.blades.length);
        }
    }

    private static void volley(FxContext ctx, Location g, int t, Particle.DustOptions azure, Particle.DustOptions pale) {
        WorldFx fx = w(ctx);
        Plan plan = fx.get("plan");
        if (plan == null) return;
        int age = FIRE - BORN + t;
        Curve spin = spin();
        Vector3f pos = new Vector3f(), dir = new Vector3f();
        Quaternionf q = new Quaternionf();
        Random rnd = new Random(plan.seed + 31L * t);
        for (Blade s : plan.blades) {
            if (age == s.launch) fx.sound(Sound.ITEM_TRIDENT_THROW, g.clone().add(s.hang.x, s.hang.y, s.hang.z), 0.7f, 1.2f + rnd.nextFloat() * 0.5f);
            if (age > s.launch && age < s.land) {
                // a streak of light left where it has just been
                place(s, spin, age, pos, dir);
                Vector3f p = new Vector3f(pos), d = new Vector3f(dir);
                float len = 2.6f + 1.2f * (age - s.launch) / FLIGHT;
                Curve w = Curve.from(0.9).to(5, 0.05, Ease.IN_QUAD).build();
                fx.sprite(SHARD, g, Quality.REDUCED, Display.Billboard.FIXED, 5, 1, (a2, m) ->
                        m.translate(p).rotate(q.rotationTo(0, -1, 0, d.x, d.y, d.z)).scale(w.f(a2), len, w.f(a2)).translate(0, -0.1f, 0));
            }
            if (age == s.land) {
                Location at = g.clone().add(s.mark.x, 0.08, s.mark.z);
                Vfx.flash(fx, STAR, at.clone().add(0, 0.5, 0), Quality.REDUCED, 2.6f, 4);
                Vfx.shockwave(fx, SOFT, at, Quality.MINIMAL, 0.6f, 4.2f, 7);
                float rot = rnd.nextFloat() * 360;
                Curve size = Curve.from(1.2).to(5, 3.6, Ease.OUT_EXPO).build();
                Actor sl = fx.sprite(SLASH, at.clone().add(0, 0.05, 0), Quality.REDUCED, Display.Billboard.FIXED, 6, 1, (a2, m) -> {
                    float sz = size.f(a2);
                    m.rotateY(rot * 0.01745f).scale(sz, 1, sz);
                });
                Vfx.dissolve(sl, SLASH, 6, 3);
                fx.particle(Particle.CRIT, at.clone().add(0, 0.3, 0), q(ctx, 10, 5, 2), 0.3, 0.2, 0.3, 0.5, null, Quality.MINIMAL);
                fx.particle(Particle.DUST, at.clone().add(0, 0.5, 0), q(ctx, 8, 4, 0), 0.5, 0.4, 0.5, 0, azure, Quality.REDUCED);
                fx.particle(Particle.BLOCK, at.clone().add(0, 0.2, 0), q(ctx, 10, 5, 0), 0.4, 0.1, 0.4, 0.2, g.clone().add(0, -0.5, 0).getBlock().getBlockData(), Quality.REDUCED);
                fx.sound(Sound.ITEM_TRIDENT_HIT_GROUND, at, 0.9f, 1.0f + rnd.nextFloat() * 0.6f);
                fx.sound(Sound.ENTITY_PLAYER_ATTACK_SWEEP, at, 0.6f, 1.3f + rnd.nextFloat() * 0.5f);
            }
        }
    }

    /** The rain between the modelled swords: swords of light that fall for six ticks and are gone. */
    private static void rain(FxContext ctx, Location g, float height, long seed, float yaw) {
        WorldFx fx = w(ctx);
        Random rnd = new Random(seed);
        int n = q(ctx, 2, 1, 0);
        // the whole rain leans the same way, a few degrees off the caster's line of sight
        float lean = 0.16f, lx = (float) Math.sin(yaw + 0.5f) * lean, lz = (float) Math.cos(yaw + 0.5f) * lean;
        for (int i = 0; i < n; i++) {
            float ang = rnd.nextFloat() * 6.2832f, r = 0.8f + (float) Math.sqrt(rnd.nextFloat()) * 5.2f;
            float x = (float) Math.cos(ang) * r, z = (float) Math.sin(ang) * r, top = height - 0.5f + rnd.nextFloat() * 2.5f;
            int fall = 5 + rnd.nextInt(3);
            float len = 2.2f + rnd.nextFloat() * 1.4f, wide = len * 0.25f * 4;
            String asset = rnd.nextInt(4) == 0 ? LIGHT_SWORD_W : LIGHT_SWORD;
            Actor a = fx.sprite(asset, g, Quality.REDUCED, Display.Billboard.FIXED, fall + 3, 1, (age, m) -> {
                float u = Math.min(1, age / (float) fall), e = u * u;
                float y = top * (1 - e) + 0.4f * len * e;
                float sink = age > fall ? Math.max(0.05f, 1 - (age - fall) / 3f) : 1;
                m.translate(x + lx * (y - 0.4f * len), y, z + lz * (y - 0.4f * len)).rotateXYZ(-lz, 0, lx)
                        .scale(wide, len * sink, wide).translate(0, -0.5f, 0);
            });
            if (a == null) return;
            if (i == 0 && at(ctx, Quality.FULL)) {
                Location at = g.clone().add(x, 0.07, z);
                Curve size = Curve.from(0.1).to(fall, 0.1).to(fall + 5, 2.2, Ease.OUT_QUAD).build();
                Actor ring = fx.sprite(SOFT, at, Quality.FULL, Display.Billboard.FIXED, fall + 5, 1, (age, m) -> {
                    float s = size.f(age);
                    m.scale(s, 1, s);
                });
                Vfx.dissolve(ring, SOFT, fall + 5, 3);
            }
        }
    }

    private static void finalStrike(FxContext ctx, Location g, float height, long seed, Particle.DustOptions azure, Particle.DustOptions pale) {
        WorldFx fx = w(ctx);
        Random rnd = new Random(seed + 5);
        fx.sound(Sound.ENTITY_GENERIC_EXPLODE, g, 1.6f, 0.7f);
        fx.sound(Sound.BLOCK_ANVIL_LAND, g, 0.9f, 0.5f);
        fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, g, 1.0f, 0.9f);
        fx.sound(Sound.ITEM_TRIDENT_THUNDER, g, 0.8f, 1.3f);
        Vfx.flash(fx, STAR_W, g.clone().add(0, 1.4, 0), Quality.MINIMAL, 9, 5);
        fx.flash(g.clone().add(0, 1.0, 0), Color.fromRGB(0xD8ECFF));
        Vfx.pillar(fx, PILLAR, g, Quality.REDUCED, 1.8f, height + 3, 12);
        Vfx.shockwave(fx, SHOCK_W, g.clone().add(0, 0.14, 0), Quality.MINIMAL, 2.0f, 18, 10);
        Curve burst = Curve.from(2.5).to(8, 12, Ease.OUT_EXPO).build();
        Actor bu = fx.sprite(BURST, g.clone().add(0, 0.5, 0), Quality.REDUCED, Display.Billboard.FIXED, 8, 1, (age, m) -> {
            float s = burst.f(age);
            m.scale(s, 1, s);
        });
        Vfx.dissolve(bu, BURST, 8, 4);
        // the cut goes outwards in every direction: crescents thrown along the ground
        int cuts = q(ctx, 8, 5, 0);
        for (int i = 0; i < cuts; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.5f) / cuts);
            Curve dist = Curve.from(1.5).to(9, 6.5 + rnd.nextFloat() * 2, Ease.OUT_CUBIC).build();
            Curve size = Curve.from(1.5).to(4, 4.6, Ease.OUT_QUAD).to(9, 5.2).build();
            Actor a = fx.sprite(SLASH, g.clone().add(0, 0.09 + 0.01 * i, 0), Quality.REDUCED, Display.Billboard.FIXED, 9, 1, (age, m) -> {
                float s = size.f(age);
                m.rotateY(ang).translate(0, 0, -dist.f(age)).scale(s, 1, s);
            });
            Vfx.dissolve(a, SLASH, 9, 4);
        }
        int crackLife = IMPACT - FINAL + AFTERMATH - 5;
        Vfx.disc(fx, CRACK, g.clone().add(0, 0.03, 0), Quality.MINIMAL, crackLife, Curve.from(2).to(3, 9.5, Ease.OUT_EXPO).build(), 0, rnd.nextFloat() * 360);
        List<BlockData> palette = Vfx.debrisPalette(g.clone().add(0, -0.5, 0), 2);
        Vfx.debris(fx, g.clone().add(0, 0.2, 0), Quality.MINIMAL, palette, q(ctx, 16, 8, 3), 1.8f, 0.34f, 28, rnd);
        fx.particle(Particle.BLOCK, g.clone().add(0, 0.3, 0), q(ctx, 60, 30, 10), 1.8, 0.3, 1.8, 0.3, palette.get(0), Quality.MINIMAL);
        fx.particle(Particle.CRIT, g.clone().add(0, 0.6, 0), q(ctx, 40, 20, 8), 0.4, 0.4, 0.4, 0.9, null, Quality.MINIMAL);
        fx.particle(Particle.DUST, g.clone().add(0, 1.2, 0), q(ctx, 40, 20, 8), 2.2, 1.0, 2.2, 0, azure, Quality.MINIMAL);
        fx.particle(Particle.END_ROD, g.clone().add(0, 0.6, 0), q(ctx, 24, 12, 0), 0.3, 0.3, 0.3, 0.3, null, Quality.REDUCED);
        int puffs = q(ctx, 5, 3, 0);
        for (int i = 0; i < puffs; i++) {
            float ang = (float) (Math.PI * 2 * (i + rnd.nextFloat() * 0.6f) / puffs), far = 3 + rnd.nextFloat() * 3, size = 1.8f + rnd.nextFloat() * 1.4f;
            int life = 16 + rnd.nextInt(8);
            Curve d = Curve.from(1).to(life, far, Ease.OUT_CUBIC).build(), s = Curve.from(0.6).to(5, size, Ease.OUT_QUAD).to(life, size * 0.7).build();
            Actor a = fx.sprite(PUFF, g, Quality.REDUCED, Display.Billboard.CENTER, life, 2, (age, m) ->
                    m.translate((float) Math.cos(ang) * d.f(age), 0.7f + 0.05f * age, (float) Math.sin(ang) * d.f(age)).scale(s.f(age)));
            Vfx.dissolve(a, PUFF, life, 9);
        }
    }
}
