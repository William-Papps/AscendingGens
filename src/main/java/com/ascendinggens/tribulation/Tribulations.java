package com.ascendinggens.tribulation;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.fx.Quality;
import com.ascendinggens.fx.Stage;
import com.ascendinggens.fx.bukkit.WorldFx;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.showroom.Showroom;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static com.ascendinggens.technique.bukkit.FxKit.*;

/**
 * Heavenly Tribulations (tribulations.yml): the breakthrough into a major realm. A storm gathers, lightning waves
 * strike around the cultivator (more waves for higher realms), formation rings lock, a heavenly beam descends and a
 * transformation burst ends it. Surviving grants a Tribulation Blessing (temporary additive reward bonus, group
 * "blessing"); players within the witness radius receive a share. Lightning is visual only (no damage, no fire).
 */
public final class Tribulations {

    private final AbyssalGens plugin;
    private int fromRealm = 2, wavesBase = 2, wavesPerRealm = 1, waveTicks = 16;
    private double blessingPerRealm = 0.15, witnessShare = 0.25, witnessRadius = 24;
    private int blessingSeconds = 120;
    /** player -> {bonus fraction, until epoch ms} */
    private final Map<UUID, double[]> blessings = new ConcurrentHashMap<>();

    public Tribulations(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "tribulations.yml").loadVersioned();
        fromRealm = y.getInt("from-realm-index", 2);
        wavesBase = y.getInt("waves.base", 2);
        wavesPerRealm = y.getInt("waves.per-realm", 1);
        waveTicks = Math.max(8, y.getInt("waves.ticks-between", 16));
        blessingPerRealm = y.getDouble("blessing.per-realm", 0.15);
        blessingSeconds = y.getInt("blessing.seconds", 120);
        witnessShare = y.getDouble("blessing.witness-share", 0.25);
        witnessRadius = y.getDouble("blessing.witness-radius", 24);
    }

    public void start() {
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || stat.equals("generator_value") || stat.equals("proc_chance")) return;
            double[] b = blessings.get(data.uuid());
            if (b == null) return;
            if (System.currentTimeMillis() > b[1]) { blessings.remove(data.uuid()); return; }
            out.accept(Modifier.additive("blessing", "blessing", stat, b[0]));
        });
    }

    /** True if entering this realm is a tribulation (else the plain breakthrough plays). */
    public boolean isTribulation(int realmIndex) { return realmIndex >= fromRealm; }

    public int waves(int realmIndex) { return wavesBase + wavesPerRealm * Math.max(0, realmIndex - fromRealm); }

    /** Runs a tribulation for a player at a location; grants blessings when it completes (unless preview). */
    public void trial(Player p, Realm realm, int realmIndex, Location at, boolean preview) {
        int waves = waves(realmIndex);
        Choreography c = choreography(realm, waves, at);
        plugin.fx().play(c, p, at, true);
        int total = c.totalTicks();
        if (preview) return;
        Bukkit.getScheduler().runTaskLater(plugin, () -> bless(p, realm, realmIndex), total);
    }

    private void bless(Player p, Realm realm, int realmIndex) {
        if (!p.isOnline()) return;
        double bonus = blessingPerRealm * (1 + realmIndex - fromRealm);
        long until = System.currentTimeMillis() + blessingSeconds * 1000L;
        give(p, bonus, until);
        if (plugin.essence() != null) plugin.essence().tribulation(p, realmIndex);
        p.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>You endured the tribulation. <" + realm.color()
                + "><bold>Tribulation Blessing</bold><gray>: +" + Format.compact(bonus * 100) + "% rewards for " + blessingSeconds + "s."));
        for (Player w : p.getWorld().getPlayers()) {
            if (w == p || w.getLocation().distanceSquared(p.getLocation()) > witnessRadius * witnessRadius) continue;
            give(w, bonus * witnessShare, until);
            w.sendMessage(Text.parse("<gray>You witnessed <white>" + p.getName() + "<gray>'s tribulation: +"
                    + Format.compact(bonus * witnessShare * 100) + "% rewards for " + blessingSeconds + "s."));
        }
    }

    private void give(Player p, double bonus, long until) {
        double[] cur = blessings.get(p.getUniqueId());
        if (cur == null || cur[1] < System.currentTimeMillis() || cur[0] < bonus) blessings.put(p.getUniqueId(), new double[]{bonus, until});
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d != null) plugin.multipliers().invalidate(d);
    }

    // ------------------------------------------------------------------ the choreography

    Choreography choreography(Realm realm, int waves, Location origin) {
        int rgb = Integer.parseInt(realm.color().replace("#", ""), 16);
        var col = dust(rgb, 1.3f);
        var storm = dust(0x3A3550, 1.6f);
        int manifest = waves * waveTicks;
        return Choreography.builder("tribulation_" + realm.key())
                .stage(Stage.ANTICIPATION, 50)
                .stage(Stage.MANIFESTATION, manifest)
                .stage(Stage.IMPACT, 8)
                .stage(Stage.AFTERMATH, 40)
                // the storm gathers: a dark vortex above, wind, thunder rolls
                .at(Stage.ANTICIPATION, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, fx.origin(), 1f, 0.5f);
                    fx.sound(Sound.ITEM_ELYTRA_FLYING, fx.origin(), 0.4f, 0.5f);
                })
                .during(Stage.ANTICIPATION, 0, 49, 2, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    Location sky = fx.origin().add(0, 14, 0);
                    ring(fx, sky, 6 - t * 0.06, q(ctx, 28, 16, 8), t * 0.18, Particle.DUST, storm);
                    ring(fx, sky.clone().add(0, -1, 0), 4 - t * 0.04, q(ctx, 20, 10, 6), -t * 0.25, Particle.CLOUD, null);
                    if (t % 10 == 0) fx.particle(Particle.DUST, fx.origin().add(0, 0.2 + t * 0.05, 0), q(ctx, 10, 5, 2), 1.2, 0, col);
                })
                .at(Stage.ANTICIPATION, 30, (ctx, t) -> w(ctx).sound(Sound.ENTITY_LIGHTNING_BOLT_THUNDER, w(ctx).origin(), 1f, 0.7f))
                // the waves: each wave strikes a ring of bolts closing in, the last strikes the cultivator
                .during(Stage.MANIFESTATION, 0, manifest - 1, waveTicks, Quality.MINIMAL, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    int wave = t / waveTicks + 1;
                    double r = Math.max(0, 6 - wave * (6.0 / waves));
                    int bolts = wave == waves ? 1 : Math.min(6, 2 + wave);
                    for (int i = 0; i < bolts; i++) {
                        double a = Math.PI * 2 * i / bolts + wave;
                        Location hit = fx.origin().add(Math.cos(a) * r, 0, Math.sin(a) * r);
                        if (hit.getWorld() != null) hit.getWorld().strikeLightningEffect(hit);
                        bolt(fx, hit.clone().add(0, 14, 0), hit, 8, 1.2, wave * 17L + i, Particle.DUST, col);
                    }
                    fx.sound(Sound.ENTITY_LIGHTNING_BOLT_IMPACT, fx.origin(), 1f, 0.8f + wave * 0.05f);
                    ring(fx, fx.origin().add(0, 0.1, 0), 1.5 + wave * 0.3, q(ctx, 24, 12, 6), 0, Particle.DUST, col);
                })
                .during(Stage.MANIFESTATION, 0, manifest - 1, 3, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.ELECTRIC_SPARK, w(ctx).origin().add(0, 1, 0), q(ctx, 6, 3, 0), 0.8, 0.05))
                // the heavenly beam and the transformation
                .at(Stage.IMPACT, 0, (ctx, t) -> {
                    WorldFx fx = w(ctx);
                    fx.sound(Sound.BLOCK_BEACON_ACTIVATE, fx.origin(), 1f, 0.6f);
                    fx.sound(Sound.UI_TOAST_CHALLENGE_COMPLETE, fx.origin(), 1f, 0.8f);
                    fx.particle(Particle.FLASH, fx.origin().add(0, 1, 0), 1, 0, 0, Color.WHITE);
                    line(fx, fx.origin().add(0, 20, 0), fx.origin(), 0.2, Particle.END_ROD, null);
                    ItemDisplay seal = item(fx, fx.origin().add(0, 0.05, 0), "fx.tribulation.formation", of(new Vector3f(), new Quaternionf().rotateX((float) Math.toRadians(90)), 0.01f), Display.Billboard.FIXED);
                    if (seal != null) {
                        fx.group("seal").add(seal);
                        move(seal, 8, of(new Vector3f(), new Quaternionf().rotateX((float) Math.toRadians(90)).rotateZ((float) Math.PI), 5f));
                    }
                })
                .during(Stage.IMPACT, 0, 7, 1, Quality.MINIMAL, (ctx, t) ->
                        sphere(w(ctx), w(ctx).origin().add(0, 1, 0), 1 + t * 0.6, q(ctx, 50, 26, 12), Particle.DUST, col))
                .at(Stage.AFTERMATH, 10, (ctx, t) -> {
                    for (var e : w(ctx).group("seal")) move((Display) e, 24, of(new Vector3f(), new Quaternionf().rotateX((float) Math.toRadians(90)), 0.01f));
                })
                .during(Stage.AFTERMATH, 0, 39, 4, Quality.REDUCED, (ctx, t) ->
                        w(ctx).particle(Particle.END_ROD, w(ctx).origin().add(0, 2, 0), q(ctx, 6, 3, 0), 2, 0.01))
                .build();
    }

    public void registerShowroom(Showroom showroom) {
        showroom.register("tribulation", "play", "Play the tribulation of a realm 8 blocks ahead (no blessing)", (p, a) -> {
            var l = plugin.realms().ladder();
            int i = a.length > 0 ? l.indexOf(a[0]) : 2;
            if (i < 0) throw new IllegalArgumentException("unknown realm");
            Location at = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(8));
            trial(p, l.realm(i), i, at, true);
            p.sendActionBar(Text.parse("<" + l.realm(i).color() + ">Tribulation of " + l.realm(i).name() + " · " + waves(i) + " waves"));
        }, "<" + String.join("|", plugin.realms().ladder().realms().stream().map(Realm::key).toList()) + ">");
    }
}
