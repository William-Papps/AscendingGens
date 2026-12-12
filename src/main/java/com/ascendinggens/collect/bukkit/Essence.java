package com.ascendinggens.collect.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.util.Text;
import com.ascendinggens.core.GameAction;
import com.ascendinggens.profile.ProfileComponent;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Spirit Essence: the soft currency found while playing (never sold), spent to awaken bloodlines and summon
 * companions. Sources: a chance per active action (engine stat essence_find), rare rune finds, tribulations.
 */
public final class Essence {

    public static final class State { public double amount; public double lifetime; }

    public static final ProfileComponent<State> COMPONENT = new ProfileComponent<>() {
        @Override public String key() { return "essence"; }
        @Override public State fresh() { return new State(); }
        @Override public State read(ConfigurationSection in) {
            State s = new State();
            if (in != null) { s.amount = Math.max(0, in.getDouble("amount")); s.lifetime = Math.max(0, in.getDouble("lifetime")); }
            return s;
        }
        @Override public void write(State s, ConfigurationSection out) { out.set("amount", s.amount); out.set("lifetime", s.lifetime); }
    };

    private final AbyssalGens plugin;
    private double chance = 0.002, perFind = 1, afkFactor = 0.25, perTribulationRealm = 5;
    private String requiredFeature = "companions";

    public Essence(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "essence.yml").loadVersioned();
        chance = y.getDouble("find-chance", 0.002);
        perFind = y.getDouble("per-find", 1);
        afkFactor = y.getDouble("afk-factor", 0.25);
        perTribulationRealm = y.getDouble("per-tribulation-realm", 5);
        requiredFeature = y.getString("found-from", "companions");
    }

    public void start() {
        plugin.profiles().register(COMPONENT);
        plugin.bus().onAction(this::onAction);
    }

    public double amount(UUID id) { return plugin.profiles().state(id, COMPONENT).amount; }

    public void add(UUID id, double n) {
        plugin.profiles().edit(id, COMPONENT, s -> { s.amount += n; if (n > 0) s.lifetime += n; });
    }

    /** Takes essence if the player has it. */
    public boolean take(UUID id, double n) {
        State s = plugin.profiles().state(id, COMPONENT);
        if (s.amount < n) return false;
        s.amount -= n;
        plugin.profiles().markDirty(id);
        return true;
    }

    private void onAction(GameAction a) {
        if (!plugin.realms().unlocked(a.data(), requiredFeature)) return;
        double c = chance * (a.passive() ? afkFactor : 1)
                * plugin.multipliers().engine().factor(a.data(), "essence_find", com.ascendinggens.modifier.Activity.ANY, System.currentTimeMillis());
        if (ThreadLocalRandom.current().nextDouble() >= c) return;
        add(a.player().getUniqueId(), perFind);
        a.player().sendActionBar(Text.parse("<#B39DDB>+" + (int) perFind + " Spirit Essence <dark_gray>(" + (int) amount(a.player().getUniqueId()) + ")"));
    }

    /** Essence for enduring a tribulation of this realm index. */
    public void tribulation(Player p, int realmIndex) {
        double n = perTribulationRealm * Math.max(1, realmIndex);
        add(p.getUniqueId(), n);
        p.sendMessage(Text.parse("<#B39DDB>+" + (int) n + " Spirit Essence <gray>from the tribulation."));
    }
}
