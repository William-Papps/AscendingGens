package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;
import org.bukkit.Location;
import org.bukkit.Sound;

import java.util.Random;

import static com.ascendinggens.tribulation.Stagecraft.*;
import static com.ascendinggens.tribulation.sequence.Sequence.fx;
import static com.ascendinggens.tribulation.sequence.Sequence.w;

/**
 * The stand-in for realms that don't have a sequence of their own yet (Nascent Soul and above): a formation opens in the
 * realm's colour, the storm strikes it once for every wave the realm has, and a column of light answers. Complete and
 * presentable, but deliberately plain next to the authored ones: replace it realm by realm.
 */
public final class RisingRealm implements Sequence {

    private static final double SKY = 24;

    @Override public double distance() { return 12; }

    @Override public double height() { return 9; }

    @Override public int dusk() { return 10; }

    @Override
    public Score compose(Scene s) {
        Random rnd = new Random();
        int waves = Math.max(1, Math.min(10, s.waves)), strike = 70 + waves * 11 + 14, end = strike + 100;
        Location sky = s.stage(11, SKY, 0), hub = s.stage(0, 6, 0);
        Score score = new Score("rising_" + s.realm.key(), 70, strike, strike + 12, end).reveal(glyphLands(strike + 6, 1, 34));
        score.at(0, fx(fx -> {
            fx.sound("fx.tribulation.thunder", sky, 1f, 0.8f);
            storm(fx, s, sky, 108, strike + 14, 60, rnd);
            for (int i = 0; i < 2; i++) {
                int lit = 10 + i * 14;
                double size = i == 0 ? 11 : 6.4;
                Light.of(fx, i == 0 ? "vfx.trib.sigil_outer" : "vfx.trib.sigil_inner").at(s.stage(i * -0.7, 6, 0)).turned(s.toOwner()).color(s.color)
                        .spin(i == 0 ? 0.5f : -0.9f, 0).life(strike + 22)
                        .size(Curve.from(0.05).hold(lit).to(lit + 20, size, Ease.OUT_BACK).hold(strike).to(strike + 22, size * 1.9, Ease.OUT_CUBIC).build())
                        .alpha(Curve.from(0).hold(lit).to(lit + 8, 1).hold(strike).to(strike + 22, 0, Ease.IN_QUAD).build()).show();
            }
            Light.of(fx, "vfx.trib.sigil_outer").at(s.stage(0, 0.08, 0)).flat().color(s.color).spin(0.3f, 0).life(end - 10).step(3)
                    .size(Curve.from(1).to(40, 15, Ease.OUT_CUBIC).build()).alpha(fade(0.7, 20, end - 10, 40)).show();
        }));
        score.every(16, 60, 14, Quality.MINIMAL, (ctx, t) -> inflow(w(ctx), s, hub, s.color, s.n(12), 14, 1, 3.8, 34, 10, Quality.MINIMAL, rnd));
        for (int i = 0; i < waves; i++) {
            int when = 70 + i * 11, bolts = Math.min(4, 1 + i / 2);
            score.at(when, fx(fx -> {
                stormLight(fx, sky, s.color, 108, when, 0.9);
                for (int b = 0; b < bolts; b++) {
                    double a = rnd.nextDouble() * Math.PI * 2, r = b == 0 ? 0 : 5 + rnd.nextDouble() * 3;
                    Location hit = b == 0 ? s.stage(2, 6, 0) : s.stage(2 + Math.abs(Math.cos(a)) * r, 0, Math.sin(a) * r);
                    bolt(fx, hit, s.color, SKY + s.focus.getY() - hit.getY(), 1, rnd);
                }
                fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, hub, 1.2f, 0.7f + rnd.nextFloat() * 0.3f);
            }));
        }
        score.at(strike, fx(fx -> {
            fx.sound("vfx.sound.impact", hub, 1.3f, 0.7f);
            fx.sound("fx.gong", hub, 1.4f, 0.6f);
            fx.sound(Sound.BLOCK_BEACON_ACTIVATE, hub, 1.2f, 0.8f);
            burst(fx, s.stage(4, 6, 0), s.color, 32, 12);
            column(fx, s.stage(2.5, 0, 0), s.color, 5, SKY * 2, 60, true);
            wave(fx, s.focus, s.color, 44, 4.5, 26, Quality.MINIMAL);
            rays(fx, s.stage(4, 6, 0), s.color, Curve.from(6).to(14, 30, Ease.OUT_CUBIC).build(), fade(0.85, 2, 80, 50), 80, 0.4f);
            motes(fx, s.focus, s.color, s.n(24), 7, 10, 70, Quality.REDUCED, rnd);
        }));
        score.at(strike + 6, fx(fx -> glyph(fx, s, s.stage(-1, 6.4, 0), s.color, 7, 1, 34)));
        score.at(strike + 14, fx(fx -> {
            fx.sound("technique.proc.large", s.feet, 1f, 0.9f);
            aura(fx, s, s.color, 1.3, end - strike - 16);
            haloBehind(fx, s, "vfx.trib.sigil_inner", s.color, 2.2, end - strike - 16);
        }));
        score.at(strike + 66, fx(fx -> {
            pulse(fx, s.body(), s.color, 1, 14, 18, Quality.MINIMAL);
            wave(fx, s.body(), s.color, 12, 1.2, 18, Quality.REDUCED);
            fx.sound("realm.stage", s.feet, 1f, 0.8f);
        }));
        return score;
    }
}
