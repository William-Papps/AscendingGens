package com.ascendinggens.technique;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.enchant.Enchant;
import com.ascendinggens.fx.ActivationGuard;
import com.ascendinggens.fx.bukkit.FxDriver;
import com.ascendinggens.fx.bukkit.WorldFx;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;

/**
 * Spiritual technique visuals: maps an enchant id to its choreography and plays it when the enchant procs.
 * Gameplay (what the proc pays) stays in RewardEngine; this class only decides whether and how it is shown.
 *
 * <p>config.yml (optional):
 * <pre>
 * techniques:
 *   enabled: true
 *   others-see: true        # nearby players see your techniques (they still use their own /fx quality)
 *   others-range: 24        # blocks
 *   min-gap-ticks: 10       # one technique can't start its animation more often than this per player
 *   mastery: [0.25, 0.5, 0.85]   # level/max at which the look evolves to intermediate / advanced / divine
 *   disabled: []            # enchant ids whose animation is turned off
 * </pre>
 */
public final class Techniques implements org.bukkit.event.Listener {

    private final AbyssalGens plugin;
    private final Map<String, TechniqueVisual> visuals = new HashMap<>();
    private boolean enabled;
    private boolean othersSee;
    private double othersRange;
    private double[] mastery = {0.25, 0.5, 0.85};
    private java.util.Set<String> disabled = java.util.Set.of();
    private ActivationGuard guard;

    public Techniques(AbyssalGens plugin) {
        this.plugin = plugin;
        // enchant id -> technique visual (ids are the inherited enchants.yml ids)
        visuals.put("explosive", new GoldenLotus());
        visuals.put("shockwave", new WindSlash());
        visuals.put("chain_reaction", new ThunderPalm());
        visuals.put("abyssal_surge", new DragonsDescent());
        reload();
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    @org.bukkit.event.EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        guard.forget(event.getPlayer().getUniqueId());
    }

    public void reload() {
        ConfigurationSection c = plugin.getConfig().getConfigurationSection("techniques");
        enabled = c == null || c.getBoolean("enabled", true);
        othersSee = c == null || c.getBoolean("others-see", true);
        othersRange = c == null ? 24 : c.getDouble("others-range", 24);
        int gap = c == null ? 10 : c.getInt("min-gap-ticks", 10);
        guard = new ActivationGuard(2, gap);
        if (c != null && c.isList("mastery") && c.getDoubleList("mastery").size() == 3) {
            mastery = c.getDoubleList("mastery").stream().mapToDouble(Double::doubleValue).toArray();
        }
        disabled = c == null ? java.util.Set.of() : java.util.Set.copyOf(c.getStringList("disabled"));
    }

    public boolean has(String enchantId) {
        return visuals.containsKey(enchantId);
    }

    /** 0 early, 1 intermediate, 2 advanced, 3 divine. */
    public int mastery(int level, int max) {
        if (max <= 0) return 0;
        double f = level / (double) max;
        int m = 0;
        for (double t : mastery) if (f >= t) m++;
        return m;
    }

    /**
     * Plays the technique's animation for a proc. Returns true if an animation started (the caller can then skip
     * its generic effect). Never affects rewards.
     */
    public boolean proc(Player player, Enchant enchant, int level, Location center, double size) {
        if (!enabled || player == null || center == null || center.getWorld() == null) return false;
        TechniqueVisual v = visuals.get(enchant.id());
        if (v == null || disabled.contains(enchant.id())) return false;
        FxDriver fx = plugin.fx();
        if (fx == null) return false;
        try (ActivationGuard.Token token = guard.enter(player.getUniqueId(), enchant.id(), Bukkit.getCurrentTick())) {
            if (token == null) return false;
            Vector facing = player.getLocation().getDirection().setY(0);
            if (facing.lengthSquared() < 1e-6) facing = new Vector(0, 0, 1);
            ProcInfo info = new ProcInfo(player, enchant.id(), level, mastery(level, enchant.max()), center, facing.normalize(), size);
            java.util.UUID owner = player.getUniqueId();
            WorldFx played = fx.play(v.create(info), player, center, false,
                    othersSee ? null : viewer -> viewer.getUniqueId().equals(owner), othersSee ? othersRange : -1);
            return played != null;
        } catch (RuntimeException e) {
            plugin.getLogger().log(java.util.logging.Level.WARNING, "technique " + enchant.id() + " failed to start", e);
            return false;
        }
    }

    /** For /fx technique: play a technique on demand (admin testing). */
    public WorldFx preview(Player owner, String enchantId, int mastery, Location center, double size, boolean headless) {
        TechniqueVisual v = visuals.get(enchantId);
        if (v == null || plugin.fx() == null) return null;
        Vector facing = owner != null ? owner.getLocation().getDirection().setY(0) : new Vector(0, 0, 1);
        if (facing.lengthSquared() < 1e-6) facing = new Vector(0, 0, 1);
        ProcInfo info = new ProcInfo(owner, enchantId, 0, Math.max(0, Math.min(3, mastery)), center, facing.normalize(), size);
        return plugin.fx().play(v.create(info), owner, center, headless);
    }

    public java.util.Set<String> ids() {
        return visuals.keySet();
    }

}
