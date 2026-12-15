package com.ascendinggens.technique.bukkit.fx;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Vfx;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.technique.bukkit.TechniqueCast;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.util.Vector;
import org.joml.Vector3f;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Qi Gathering, the everyday proc. It fires constantly, so it is over in two thirds of a second, never covers the
 * block being mined and costs four short-lived displays at most:
 *
 * <ul>
 *   <li>a glint on the struck block (the qi shaken loose),</li>
 *   <li>three motes that pop out sideways, hang for a beat, then are drawn into the cultivator's chest along their
 *   own arcs, shrinking as they speed up,</li>
 *   <li>a ring of dust and one note of a pentatonic scale where they land (no sprite there: it would sit in the
 *   cultivator's own face in first person); the note changes from block to block, so a mining streak plays a
 *   tune rather than one repeated chime.</li>
 * </ul>
 *
 * Viewers on the lowest quality get the dust trails and the note only.
 */
public final class QiGatheringFx {
    private QiGatheringFx() {}

    private static final int FLIGHT = 11;
    private static final String ORB = "vfx.mote.orb_jade", GLINT = "vfx.flash.star_jade";
    /** A pentatonic scale as note-block pitches. */
    private static final float[] SCALE = {0.94f, 1.06f, 1.19f, 1.41f, 1.59f, 1.89f};

    public static Choreography create(TechniqueCast cast) {
        Particle.DustOptions jade = dust(0x7DF0C4, 0.8f), deep = dust(0x2FBF8A, 0.6f);
        Location from = cast.target(), to = cast.casterChest();
        Vector path = to.toVector().subtract(from.toVector());
        Vector side = cast.facing().clone().crossProduct(new Vector(0, 1, 0));
        if (side.lengthSquared() < 1e-6) side = new Vector(1, 0, 0);
        side.normalize();
        Vector3f d = new Vector3f((float) path.getX(), (float) path.getY(), (float) path.getZ());
        Vector3f s = new Vector3f((float) side.getX(), (float) side.getY(), (float) side.getZ());
        int note = Math.floorMod(from.getBlockX() * 3 + from.getBlockY() * 5 + from.getBlockZ() * 7, SCALE.length);
        // a pop out of the block, a beat of hanging, then drawn in faster and faster
        Curve travel = Curve.from(0).to(3, 0.16, Ease.OUT_QUAD).to(FLIGHT, 1, Ease.IN_CUBIC).build();
        return Choreography.builder("qi_gathering")
                .stage(Stage.ANTICIPATION, 0)
                .stage(Stage.MANIFESTATION, FLIGHT)
                .stage(Stage.IMPACT, 1)
                .stage(Stage.AFTERMATH, 4)
                .at(Stage.MANIFESTATION, 0, Quality.REDUCED, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Vfx.flash(fx, GLINT, from, Quality.REDUCED, 0.9f, 3);
                    int motes = q(ctx, 3, 2, 0);
                    for (int i = 0; i < motes; i++) {
                        float bow = (0.55f + 0.3f * i) * (i % 2 == 0 ? 1 : -1), lift = 0.35f + 0.25f * i, size = 0.62f - 0.08f * i;
                        fx.sprite(ORB, from, Quality.REDUCED, Display.Billboard.CENTER, FLIGHT, 1, (age, m) -> {
                            float u = travel.f(age), arc = (float) Math.sin(Math.PI * u);
                            m.translate(d.x * u + s.x * bow * arc, d.y * u + lift * arc, d.z * u + s.z * bow * arc)
                                    .scale(size * (1 - 0.55f * u * u));
                        });
                    }
                })
                .during(Stage.MANIFESTATION, 0, FLIGHT - 1, 1, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int motes = q(ctx, 3, 2, 2);
                    float u = travel.f(t + 1), arc = (float) Math.sin(Math.PI * u);
                    for (int i = 0; i < motes; i++) {
                        float bow = (0.55f + 0.3f * i) * (i % 2 == 0 ? 1 : -1), lift = 0.35f + 0.25f * i;
                        Location p = from.clone().add(d.x * u + s.x * bow * arc, d.y * u + lift * arc, d.z * u + s.z * bow * arc);
                        fx.particle(Particle.DUST, p, 1, 0, 0, i % 2 == 0 ? jade : deep);
                    }
                })
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_NOTE_BLOCK_CHIME, to, 0.45f, SCALE[note]);
                    fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, to, 0.35f, 1.6f);
                    ring(fx, to, 0.4, q(ctx, 8, 5, 4), 0, Particle.DUST, jade);
                })
                .build();
    }
}
