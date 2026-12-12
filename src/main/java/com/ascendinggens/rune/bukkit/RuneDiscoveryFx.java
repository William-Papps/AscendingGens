package com.ascendinggens.rune.bukkit;

import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.rune.RuneMath;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * A rune discovery (Legendary and rarer): the rune (asset rune.&lt;family&gt;.&lt;rarity&gt;) rises from a ring of its
 * rarity colour, spins as light gathers, flashes and settles. Rarer runes get more rings and a longer reveal.
 * 50 ticks + 6 per rarity step above Legendary.
 */
public final class RuneDiscoveryFx {
    private RuneDiscoveryFx() {}

    public static Choreography create(RuneMath.Found f) {
        int tier = Math.max(0, f.rarity().index() - 4);           // 0 legendary, 1 mythic, 2 divine, 3 primordial
        int rgb = Integer.parseInt(f.rarity().color().replace("#", ""), 16);
        var col = dust(rgb, 1.2f);
        String asset = "rune." + f.family().key() + "." + f.rarity().key();
        int rise = 20 + tier * 6;
        return Choreography.builder("rune_discovery_" + f.rarity().key())
                .stage(Stage.ANTICIPATION, 12)
                .stage(Stage.MANIFESTATION, rise)
                .stage(Stage.IMPACT, 3)
                .stage(Stage.AFTERMATH, 18)
                .during(Stage.ANTICIPATION, 0, 11, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    for (int k = 0; k <= tier; k++) ring(fx, fx.origin().add(0, 0.1 + k * 0.4, 0), 1.2 + k * 0.3, q(ctx, 18, 10, 6), t * 0.2 * (k % 2 == 0 ? 1 : -1), org.bukkit.Particle.DUST, col);
                    if (t == 0) fx.sound(Sound.BLOCK_ENCHANTMENT_TABLE_USE, fx.origin(), 1f, 0.8f);
                })
                .at(Stage.MANIFESTATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    ItemDisplay rune = item(fx, fx.origin().add(0, 0.3, 0), asset, scaled(0.01f), Display.Billboard.FIXED);
                    if (rune != null) {
                        fx.group("rune").add(rune);
                        move(rune, rise, of(new Vector3f(0, 1.4f, 0), new Quaternionf().rotateY((float) Math.PI * 3), 1.1f + 0.15f * tier));
                    }
                })
                .during(Stage.MANIFESTATION, 0, rise - 1, 2, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.END_ROD, w(ctx).origin().add(0, 0.4 + t * 0.06, 0), q(ctx, 3, 2, 0), 0.5, 0.01))
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location c = fx.origin().add(0, 1.8, 0);
                    fx.sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, c, 1f, 1.1f + 0.1f * tier);
                    fx.particle(Particle.FLASH, c, 1, 0, 0, org.bukkit.Color.fromRGB(rgb));
                    sphere(fx, c, 1.4 + tier * 0.4, q(ctx, 40 + tier * 20, 24, 10), Particle.DUST, col);
                })
                .at(Stage.AFTERMATH, 6, (ctx, t) -> {
                    for (var e : w(ctx).group("rune")) move((Display) e, 12, of(new Vector3f(0, 1.6f, 0), new Quaternionf(), 0.01f));
                })
                .build();
    }
}
