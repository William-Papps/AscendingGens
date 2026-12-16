package com.ascendinggens.tribulation.sequence;

import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.anim.Curve;
import com.ascendinggens.fx.anim.Ease;
import com.ascendinggens.fx.bukkit.Light;
import com.ascendinggens.tribulation.Scene;
import com.ascendinggens.tribulation.Score;
import org.bukkit.Sound;

import java.util.Random;

import static com.ascendinggens.tribulation.Stagecraft.*;
import static com.ascendinggens.tribulation.sequence.Sequence.fx;

/** The short version of any breakthrough, for players who chose it: heaven writes the character, three seconds. */
public final class Flourish implements Sequence {

    @Override public double distance() { return 7; }

    @Override public double height() { return 5; }

    @Override
    public Score compose(Scene s) {
        Random rnd = new Random();
        double up = s.cramped ? 2 : 3.4, size = s.cramped ? 1.9 : 3.6;
        Score score = new Score("flourish", 8, 14, 22, 66).reveal(glyphLands(0, 1, 22));
        score.at(0, fx(fx -> {
            fx.sound("fx.breakthrough.rise", s.feet, 0.8f, 1.2f);
            Light.of(fx, "vfx.trib.sigil_inner").at(s.at(0, 0.08, 0)).flat().color(s.color).spin(1.5f, 0).life(50).step(3)
                    .size(Curve.from(0.5).to(12, 4.4, Ease.OUT_BACK).hold(40).to(50, 6, Ease.IN_QUAD).build()).alpha(fade(0.9, 8, 50, 14)).show();
            glyph(fx, s, s.stage(0, up, 0), s.color, size, 1, 22);
        }));
        score.at(14, fx(fx -> {
            fx.sound("fx.breakthrough.bell", s.feet, 1f, 1f);
            burst(fx, s.stage(0, up, 0), s.color, size * 2, 8);
            pulse(fx, s.focus, s.color, 1, 14, 16, Quality.MINIMAL);
        }));
        score.at(48, fx(fx -> {
            fx.sound(Sound.BLOCK_AMETHYST_BLOCK_CHIME, s.feet, 1f, 1.2f);
            pulse(fx, s.body(), s.color, 1, 8, 14, Quality.MINIMAL);
            motes(fx, s.body(), s.color, s.n(10), 1.8, 3, 16, Quality.REDUCED, rnd);
        }));
        return score;
    }
}
