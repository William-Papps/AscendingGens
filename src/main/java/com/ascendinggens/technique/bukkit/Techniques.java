package com.ascendinggens.technique.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.technique.Technique;
import com.ascendinggens.technique.TechniqueThrottle;
import com.ascendinggens.technique.bukkit.fx.DragonsDescentFx;
import com.ascendinggens.technique.bukkit.fx.GoldenLotusFx;
import com.ascendinggens.technique.bukkit.fx.QiGatheringFx;
import com.ascendinggens.technique.bukkit.fx.ThunderPalmFx;
import com.ascendinggens.technique.bukkit.fx.WindSlashFx;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Spiritual techniques (techniques.yml): binds each technique to the enchant whose procs trigger it and plays its
 * choreography through the FX framework. RewardEngine reports every proc of an action ({@link #onAction}); at most one
 * animation plays per action (TechniqueThrottle). Rewards never depend on this.
 */
public final class Techniques implements Listener {

    /** One proc of an action: the enchant, how big it was, and its blast radius (0 if none). */
    public record Fired(String enchant, double magnitude, double radius) {}

    /** Every technique with a choreography in code, by id. */
    private static final List<String> CHOREOGRAPHED = List.of("qi_gathering", "thunder_palm", "wind_slash", "golden_lotus", "dragons_descent");

    private final AbyssalGens plugin;
    private final Map<String, Technique> byId = new LinkedHashMap<>();
    private final Map<String, Technique> byEnchant = new LinkedHashMap<>();
    /** technique id -> fx-sequences.yml sequence (data-driven animation) */
    private final Map<String, String> sequenceOf = new LinkedHashMap<>();
    private final com.ascendinggens.fx.bukkit.FxSequences sequences;
    private TechniqueThrottle throttle = new TechniqueThrottle(6, 100);
    private boolean enabled = true, afkPads = false;

    public Techniques(AbyssalGens plugin) {
        this.plugin = plugin;
        this.sequences = new com.ascendinggens.fx.bukkit.FxSequences(plugin.getLogger());
    }

    public com.ascendinggens.fx.bukkit.FxSequences sequences() { return sequences; }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "techniques.yml").loadVersioned();
        sequences.load(new ConfigFile(plugin, "fx-sequences.yml").load());
        sequenceOf.clear();
        enabled = y.getBoolean("enabled", true);
        afkPads = y.getBoolean("afk-pads", false);
        throttle = new TechniqueThrottle(y.getInt("player-gap-ticks", 6), y.getInt("ultimate-priority", 100));
        byId.clear();
        byEnchant.clear();
        ConfigurationSection s = y.getConfigurationSection("techniques");
        if (s != null) for (String id : s.getKeys(false)) {
            ConfigurationSection t = s.getConfigurationSection(id);
            if (t == null) continue;
            Technique tech = new Technique(id, t.getString("name", id), t.getString("enchant", ""),
                    t.getInt("priority", 10), t.getInt("cooldown-ticks", 20));
            byId.put(id, tech);
            String seq = t.getString("sequence");
            if (seq != null) sequenceOf.put(id, seq);
            if (!tech.enchant().isBlank()) {
                if (plugin.enchants().enchant(tech.enchant()) == null) {
                    plugin.getLogger().warning("techniques.yml: " + id + " is bound to unknown enchant '" + tech.enchant() + "'");
                }
                byEnchant.put(tech.enchant(), tech);
            }
            if (!CHOREOGRAPHED.contains(id) && (seq == null || !sequences.has(seq))) {
                plugin.getLogger().warning("techniques.yml: " + id + " has no choreography (code or fx-sequences.yml)");
            }
        }
        plugin.getLogger().info("techniques.yml: " + byId.size() + " spiritual techniques.");
    }

    public Technique technique(String id) { return byId.get(id); }

    public Map<String, Technique> all() { return byId; }

    /** The technique bound to an enchant, or null. */
    public Technique forEnchant(String enchantId) { return byEnchant.get(enchantId); }

    /** Called by RewardEngine after an action paid out. {@code center} is the struck block's centre (may be null). */
    public void onAction(Player player, List<Fired> fired, Location center, boolean passive) {
        if (!enabled || fired.isEmpty() || plugin.fx() == null) return;
        if (passive && !afkPads) return;
        List<TechniqueThrottle.Trigger> triggers = new ArrayList<>();
        Map<Technique, Fired> source = new LinkedHashMap<>();
        for (Fired f : fired) {
            Technique t = byEnchant.get(f.enchant());
            if (t == null) continue;
            triggers.add(new TechniqueThrottle.Trigger(t, f.magnitude()));
            source.putIfAbsent(t, f);
        }
        TechniqueThrottle.Trigger chosen = throttle.choose(player.getUniqueId(), triggers, Bukkit.getCurrentTick());
        if (chosen == null) return;
        Location target = center != null ? center : player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(3));
        Fired f = source.get(chosen.technique());
        play(new TechniqueCast(chosen.technique(), player, target, player.getLocation().getDirection(), f.magnitude()), f.radius());
    }

    /** Plays a technique's choreography (also used by the showroom). */
    public void play(TechniqueCast cast, double radius) {
        Choreography c = switch (cast.technique().id()) {
            case "qi_gathering" -> QiGatheringFx.create(cast);
            case "thunder_palm" -> ThunderPalmFx.create(cast, radius > 0 ? radius : 2);
            case "wind_slash" -> WindSlashFx.create(cast);
            case "golden_lotus" -> GoldenLotusFx.create(cast);
            case "dragons_descent" -> DragonsDescentFx.create(cast);
            default -> {
                String seq = sequenceOf.get(cast.technique().id());
                yield seq == null ? null : sequences.build(seq, new com.ascendinggens.fx.bukkit.FxSequences.Frame(cast.target(), cast.facing()));
            }
        };
        if (c != null) plugin.fx().play(c, cast.caster(), cast.target());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        throttle.forget(event.getPlayer().getUniqueId());
    }

    /** Showroom: /showroom technique &lt;id&gt; [radius] plays it on the ground 7 blocks in front of you. */
    public void registerShowroom(Showroom showroom) {
        String ids = "<" + String.join("|", byId.keySet()) + ">";
        showroom.register("technique", "play", "Play a technique 7 blocks ahead (radius for Thunder Palm)", (p, a) -> {
            String id = a.length > 0 ? a[0] : "qi_gathering";
            Technique t = byId.get(id);
            if (t == null) throw new IllegalArgumentException("unknown technique " + id);
            Location ahead = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(7));
            Location block = ahead.getBlock().getLocation().add(0.5, 0.5, 0.5);
            double radius = a.length > 1 ? Double.parseDouble(a[1]) : 3;
            play(new TechniqueCast(t, p, block, p.getLocation().getDirection(), 1), radius);
        }, ids, "[radius]");
        showroom.register("technique", "all", "Play every technique in turn, 7 s apart", (p, a) -> {
            int i = 0;
            for (String id : byId.keySet()) {
                Technique t = byId.get(id);
                if (t == null) continue;
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!p.isOnline()) return;
                    Location ahead = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(7));
                    play(new TechniqueCast(t, p, ahead.getBlock().getLocation().add(0.5, 0.5, 0.5), p.getLocation().getDirection(), 1), 3);
                    p.sendActionBar(com.abyssalgens.util.Text.parse("<gold>" + t.name()));
                }, i++ * 140L);
            }
        });
    }
}
