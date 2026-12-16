package com.ascendinggens.tribulation;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.assets.Assets;
import com.ascendinggens.fx.bukkit.FxPrefs;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.storyui.StoryUi;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Heavenly Tribulations (tribulations.yml): the rules of the breakthrough into a major realm. What it looks like is up to
 * {@link Ceremonies} and the sequences. Enduring one grants a Tribulation Blessing (temporary additive reward bonus, group
 * "blessing"); players within the witness radius receive a share. Lightning is visual only (no damage, no fire).
 */
public final class Tribulations {

    private final AbyssalGens plugin;
    private final Ceremonies ceremonies;
    private int fromRealm = 2, wavesBase = 2, wavesPerRealm = 1;
    private double blessingPerRealm = 0.15, witnessShare = 0.25, witnessRadius = 24;
    private int blessingSeconds = 120;
    /** player -> {bonus fraction, until epoch ms} */
    private final Map<UUID, double[]> blessings = new ConcurrentHashMap<>();

    public Tribulations(AbyssalGens plugin) {
        this.plugin = plugin;
        this.ceremonies = new Ceremonies(plugin);
    }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "tribulations.yml").loadVersioned();
        fromRealm = y.getInt("from-realm-index", 2);
        wavesBase = y.getInt("waves.base", 2);
        wavesPerRealm = y.getInt("waves.per-realm", 1);
        blessingPerRealm = y.getDouble("blessing.per-realm", 0.15);
        blessingSeconds = y.getInt("blessing.seconds", 120);
        witnessShare = y.getDouble("blessing.witness-share", 0.25);
        witnessRadius = y.getDouble("blessing.witness-radius", 24);
        ceremonies.load(y);
    }

    public void start() {
        ceremonies.start();
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || stat.equals("generator_value") || stat.equals("proc_chance")) return;
            double[] b = blessings.get(data.uuid());
            if (b == null) return;
            if (System.currentTimeMillis() > b[1]) { blessings.remove(data.uuid()); return; }
            out.accept(Modifier.additive("blessing", "blessing", stat, b[0]));
        });
    }

    /** True if entering this realm is a tribulation: heaven strikes, and enduring it is blessed. */
    public boolean isTribulation(int realmIndex) { return realmIndex >= fromRealm; }

    public int waves(int realmIndex) { return wavesBase + wavesPerRealm * Math.max(0, realmIndex - fromRealm); }

    /**
     * Plays the breakthrough into a realm and, for a tribulation realm, grants the blessing once it is endured. The
     * blessing never depends on what the player sees: with the animation off it simply comes three seconds later.
     *
     * @param reveal title, chat and announcement: run once, at the ceremony's reveal, or now if nothing plays
     * @return ticks until the reveal (0 = it was shown at once)
     */
    public int breakthrough(Player p, Realm realm, int realmIndex, Runnable reveal) {
        int at = ceremonies.begin(p, realm, waves(realmIndex), null, reveal);
        if (at < 0) {
            Assets.get().play(p, "fx.breakthrough.bell", 1f, 1f);
            reveal.run();
        }
        if (isTribulation(realmIndex)) {
            Bukkit.getScheduler().runTaskLater(plugin, () -> bless(p, realm, realmIndex), at < 0 ? 60 : at + 30L);
        }
        return Math.max(0, at);
    }

    public Ceremonies ceremonies() { return ceremonies; }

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

    // ------------------------------------------------------------------ previews

    public void registerShowroom(Showroom showroom) {
        String realms = "<" + String.join("|", plugin.realms().ladder().realms().stream().skip(1).map(Realm::key).toList()) + ">";
        showroom.register("tribulation", "play", "Your own breakthrough ceremony into a realm (no blessing)", (p, a) -> {
            preview(p, realm(a), a.length > 1 && a[1].equalsIgnoreCase("short") ? FxPrefs.Ceremony.SHORT : FxPrefs.Ceremony.FULL);
        }, realms + " [full|short]");
        showroom.register("tribulation", "spectate", "The same as a bystander sees it, 16 blocks ahead", (p, a) -> {
            Realm r = realm(a);
            // ahead and to the right, facing left: cultivator and set piece both stand in the viewer's picture
            var ahead = p.getLocation().getDirection().setY(0).normalize();
            Location at = p.getLocation().add(ahead.clone().multiply(16)).add(-ahead.getZ() * 8, 0, ahead.getX() * 8);
            at.setYaw(p.getLocation().getYaw() - 90);
            if (!ceremonies.standIn(at, r, waves(index(r)))) p.sendMessage("Nothing played: effects are off (/fx) or no room.");
        }, realms);
        showroom.register("tribulation", "small", "The light for a new stage or an ordinary prestige", (p, a) ->
                ceremonies.small(p, realm(a), a.length < 2 || !a[1].equalsIgnoreCase("prestige")), realms + " [stage|prestige]");
        showroom.register("tribulation", "stop", "Cut every running ceremony short (tests the cleanup)", (p, a) -> ceremonies.stopAll(), "");
    }

    /** The ceremony and its title, with no reward, chat or announcement. */
    public void preview(Player p, Realm r, FxPrefs.Ceremony style) {
        int at = ceremonies.begin(p, r, waves(index(r)), style, () -> StoryUi.get().breakthrough(p, r));
        if (at < 0) p.sendMessage("Nothing played: effects are off (/fx) or no room.");
    }

    private int index(Realm r) { return plugin.realms().ladder().indexOf(r.key()); }

    private Realm realm(String[] a) {
        var l = plugin.realms().ladder();
        int i = a.length > 0 ? l.indexOf(a[0]) : 1;
        if (i < 1) throw new IllegalArgumentException(i == 0 ? "Mortal is where everyone starts" : "unknown realm");
        return l.realm(i);
    }
}
