package com.ascendinggens.technique.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.ascendinggens.fx.Choreography;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.technique.Technique;
import com.ascendinggens.technique.TechniqueThrottle;
import com.ascendinggens.technique.bukkit.fx.DragonsDescentFx;
import com.ascendinggens.technique.bukkit.fx.QiGatheringFx;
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

    private final AbyssalGens plugin;
    private final Map<String, Technique> byId = new LinkedHashMap<>();
    private final Map<String, Technique> byEnchant = new LinkedHashMap<>();
    /** technique id -> fx-sequences.yml sequence (data-driven animation) */
    private final Map<String, String> sequenceOf = new LinkedHashMap<>();
    private final com.ascendinggens.fx.bukkit.FxSequences sequences;
    private TechniqueThrottle throttle = new TechniqueThrottle(6, 100);
    /** activations needed for evolution stages 1, 2, 3 */
    private java.util.List<Integer> masteryStages = java.util.List.of(100, 1000, 10000);

    /** Technique mastery (profile section "technique_mastery"): activations per technique. */
    public static final com.ascendinggens.profile.ProfileComponent<Map<String, Long>> MASTERY = new com.ascendinggens.profile.ProfileComponent<>() {
        @Override public String key() { return "technique_mastery"; }
        @Override public Map<String, Long> fresh() { return new java.util.concurrent.ConcurrentHashMap<>(); }
        @Override public Map<String, Long> read(org.bukkit.configuration.ConfigurationSection in) {
            Map<String, Long> m = new java.util.concurrent.ConcurrentHashMap<>();
            if (in != null) for (String k : in.getKeys(false)) m.put(k, Math.max(0, in.getLong(k)));
            return m;
        }
        @Override public void write(Map<String, Long> s, org.bukkit.configuration.ConfigurationSection out) { s.forEach(out::set); }
    };
    private boolean enabled = true, afkPads = false;

    public Techniques(AbyssalGens plugin) {
        this.plugin = plugin;
        this.sequences = new com.ascendinggens.fx.bukkit.FxSequences(plugin.getLogger());
    }

    public com.ascendinggens.fx.bukkit.FxSequences sequences() { return sequences; }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "techniques.yml").loadVersioned();
        sequences.load(new ConfigFile(plugin, "fx-sequences.yml").loadVersioned());
        sequenceOf.clear();
        enabled = y.getBoolean("enabled", true);
        afkPads = y.getBoolean("afk-pads", false);
        throttle = new TechniqueThrottle(y.getInt("player-gap-ticks", 6), y.getInt("ultimate-priority", 100));
        if (!y.getIntegerList("mastery-stages").isEmpty()) masteryStages = y.getIntegerList("mastery-stages");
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
            if (!com.ascendinggens.technique.bukkit.fx.TechniqueFx.has(id) && (seq == null || !sequences.has(seq))) {
                plugin.getLogger().warning("techniques.yml: " + id + " has no choreography (code or fx-sequences.yml)");
            }
        }
        plugin.getLogger().info("techniques.yml: " + byId.size() + " spiritual techniques.");
    }

    public void start() { plugin.profiles().register(MASTERY); }

    /** Server-wide since start: activations (procs that trigger a technique) and animations actually played. */
    private final Map<String, Long> activationCount = new java.util.concurrent.ConcurrentHashMap<>(), playCount = new java.util.concurrent.ConcurrentHashMap<>();
    private final long since = System.currentTimeMillis();

    /** technique id -> {activations, animations played} since the server started (admin diagnostics). */
    public Map<String, long[]> stats() {
        Map<String, long[]> out = new java.util.TreeMap<>();
        for (String id : byId.keySet()) out.put(id, new long[]{activationCount.getOrDefault(id, 0L), playCount.getOrDefault(id, 0L)});
        return out;
    }

    public long statsSince() { return since; }

    public Technique technique(String id) { return byId.get(id); }

    public long mastery(java.util.UUID player, String technique) {
        return plugin.profiles().state(player, MASTERY).getOrDefault(technique, 0L);
    }

    /** Evolution stage 0..3 from activations. */
    public int stage(long activations) {
        int st = 0;
        for (int i = 0; i < masteryStages.size(); i++) if (activations >= masteryStages.get(i)) st = i + 1;
        return st;
    }

    public java.util.List<Integer> masteryStages() { return masteryStages; }

    public Map<String, Technique> all() { return byId; }

    /** The technique bound to an enchant, or null. */
    public Technique forEnchant(String enchantId) { return byEnchant.get(enchantId); }

    /**
     * Called by RewardEngine after an action paid out. {@code center} is the struck block's centre; fishing has none
     * (null), and its techniques happen at the bobber.
     */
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
        // mastery: every technique that fired counts, whether or not its animation plays
        if (!triggers.isEmpty() && plugin.profiles() != null) {
            Map<String, Long> m = plugin.profiles().state(player.getUniqueId(), MASTERY);
            for (TechniqueThrottle.Trigger t : triggers) {
                activationCount.merge(t.technique().id(), 1L, Long::sum);
                long before = m.getOrDefault(t.technique().id(), 0L);
                m.put(t.technique().id(), before + 1);
                if (stage(before + 1) > stage(before)) evolved(player, t.technique(), stage(before + 1));
            }
            plugin.profiles().markDirty(player.getUniqueId());
        }
        // animations the player switched off don't take the action's one slot from those they still want; if all of
        // them are off it is still chosen, for the players watching
        var prefs = plugin.fx().prefs(player.getUniqueId());
        List<TechniqueThrottle.Trigger> wanted = triggers.stream().filter(t -> prefs.animates(t.technique().enchant())).toList();
        TechniqueThrottle.Trigger chosen = throttle.choose(player.getUniqueId(), wanted.isEmpty() ? triggers : wanted,
                Bukkit.getCurrentTick());
        if (chosen == null) return;
        playCount.merge(chosen.technique().id(), 1L, Long::sum);
        Location target = center != null ? center : passive ? null : bobber(player);
        if (target == null) target = player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(3));
        Fired f = source.get(chosen.technique());
        play(new TechniqueCast(chosen.technique(), player, target, player.getLocation().getDirection(), f.magnitude(),
                stage(mastery(player.getUniqueId(), chosen.technique().id()))), f.radius(), true,
                p -> p.animates(chosen.technique().enchant()));
    }

    /** Where the player's line is in the water, or null when they aren't fishing. */
    private Location bobber(Player player) {
        var data = plugin.data().get(player.getUniqueId());
        return data == null || data.mode() != com.abyssalgens.tool.ToolMode.ROD || plugin.autoFishing() == null ? null
                : plugin.autoFishing().hook(player);
    }

    /** Plays a technique's choreography for the showroom: a preview, so enchant animation settings don't hide it. */
    public void play(TechniqueCast cast, double radius) {
        play(cast, radius, true, p -> true);
    }

    /** {@code owned} false plays it as somebody else's technique: the caster's own budget and settings don't apply. */
    private void play(TechniqueCast cast, double radius, boolean owned,
                      java.util.function.Predicate<com.ascendinggens.fx.bukkit.FxPrefs> wanted) {
        Choreography c = com.ascendinggens.technique.bukkit.fx.TechniqueFx.create(cast, radius);
        if (c == null) {
            String seq = sequenceOf.get(cast.technique().id());
            if (seq != null) c = sequences.build(seq, new com.ascendinggens.fx.bukkit.FxSequences.Frame(cast.target(), cast.facing(), cast.stage()));
        }
        if (c != null) {
            int prio = cast.technique().priority();
            plugin.fx().play(c, owned ? cast.caster() : null, cast.target(), prio, false, wanted);
            // a zither pluck under the technique's own cues: one note, a phrase, or a phrase with a bell by weight
            var assets = com.ascendinggens.assets.Assets.get();
            if (assets != null && cast.target() != null && cast.target().getWorld() != null) {
                Location at = com.ascendinggens.fx.bukkit.WorldFx.heard(cast.caster(), cast.target());
                String key = assets.sound(prio >= 70 ? "technique.proc.large" : prio >= 35 ? "technique.proc.medium" : "technique.proc.small");
                for (Player p : at.getWorld().getPlayers()) {
                    if (p.getLocation().distanceSquared(at) > 16 * 16 || !wanted.test(plugin.fx().prefs(p.getUniqueId()))) continue;
                    p.playSound(at, key, org.bukkit.SoundCategory.PLAYERS, 0.55f, 1f);
                }
            }
        }
    }

    private void evolved(Player p, Technique t, int stage) {
        p.showTitle(net.kyori.adventure.title.Title.title(com.abyssalgens.util.Text.parse("<gold><bold>" + t.name()),
                com.abyssalgens.util.Text.parse("<gray>evolved to stage <white>" + com.ascendinggens.realm.RealmLadder.roman(stage + 1))));
        com.ascendinggens.assets.Assets.get().play(p, "technique.proc.large", 0.9f, 1f);
    }

    public org.bukkit.command.TabExecutor command() { return com.ascendinggens.core.Commands.forPlayer(p -> new MasteryMenu(p).open()); }

    /** /techniques: every technique with its mastery and evolution stage. Elements: info, techniques[], back, close. */
    public final class MasteryMenu extends com.ascendinggens.ui.AscendMenu {
        private int page;

        MasteryMenu(Player viewer) { super(Techniques.this.plugin, viewer, "techniques", 6, "Technique Mastery"); }

        @Override
        protected void draw() {
            fillBackground(54);
            var data = plugin.data().get(viewer.getUniqueId());
            set(slot("info", 4), com.ascendinggens.ui.UiItems.of("ui.techniques.info", "<white><bold>Technique Mastery", java.util.List.of(
                    "<gray>Every activation of a technique counts.",
                    "<gray>Techniques evolve at " + masteryStages.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(", ")) + " activations:",
                    "<gray>their animations grow stronger and change.", "<dark_gray>Learn techniques in /enchants.")));
            java.util.List<Integer> slots = slots("techniques", java.util.stream.IntStream.range(9, 45).boxed().toList());
            java.util.List<Technique> all = new java.util.ArrayList<>(byId.values());
            int pages = Math.max(1, (all.size() + slots.size() - 1) / slots.size());
            page = Math.max(0, Math.min(page, pages - 1));
            int i = 0;
            for (Technique t : all.subList(page * slots.size(), Math.min(all.size(), (page + 1) * slots.size()))) {
                if (i >= slots.size()) break;
                long n = mastery(viewer.getUniqueId(), t.id());
                int st = stage(n);
                boolean learned = data != null && data.enchant(t.enchant()) > 0;
                java.util.List<String> lore = new java.util.ArrayList<>();
                lore.add("<gray>Stage <white>" + com.ascendinggens.realm.RealmLadder.roman(st + 1) + "<dark_gray>/IV · <gray>activations <white>" + com.abyssalgens.util.Format.full(n));
                if (st < masteryStages.size()) {
                    long next = masteryStages.get(st);
                    lore.add(com.ascendinggens.ui.UiItems.bar(n / (double) next, 16, "#F2C14E", "#3A3A3A") + " <gray>next at " + com.abyssalgens.util.Format.full(next));
                } else lore.add("<gold>Fully evolved");
                if (!learned) lore.add("<dark_gray>Not learned (enchant " + t.enchant() + ")");
                set(slots.get(i++), com.ascendinggens.ui.UiItems.of(t.iconAsset(), (learned ? "<gold>" : "<gray>") + "<bold>" + t.name(), lore, st >= 3));
            }
            if (page > 0) set(slot("previous", 45), com.ascendinggens.ui.UiItems.of("ui.common.previous", "<gray>Previous page <dark_gray>(" + page + "/" + pages + ")", java.util.List.of()),
                    e -> { click(); page--; redraw(); });
            if (page < pages - 1) set(slot("next", 53), com.ascendinggens.ui.UiItems.of("ui.common.next", "<gray>Next page <dark_gray>(" + (page + 2) + "/" + pages + ")", java.util.List.of()),
                    e -> { click(); page++; redraw(); });
            set(slot("back", 48), com.ascendinggens.ui.UiItems.of("ui.common.back", "<gray>Back", java.util.List.of()), e -> { click(); com.ascendinggens.ui.Hub.open(plugin, viewer); });
            set(slot("close", 49), com.ascendinggens.ui.UiItems.of("ui.common.close", "<red>Close", java.util.List.of()), e -> viewer.closeInventory());
        }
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
            double radius = a.length > 1 ? Double.parseDouble(a[1]) : 3;
            int stage = a.length > 2 ? Integer.parseInt(a[2]) : 0;
            double distance = a.length > 3 ? Double.parseDouble(a[3]) : 7;
            Location ahead = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(distance));
            Location block = ahead.getBlock().getLocation().add(0.5, 0.5, 0.5);
            play(new TechniqueCast(t, p, block, p.getLocation().getDirection(), 1, stage), radius);
        }, ids, "[radius]", "[stage 0-3]", "[distance]");
        showroom.register("technique", "storm", "Many techniques at once around a point ahead, as other players' (budget and load check; /fx stats)", (p, a) -> {
            int count = a.length > 0 ? Integer.parseInt(a[0]) : 12;
            double spread = a.length > 1 ? Double.parseDouble(a[1]) : 14;
            java.util.Random rnd = new java.util.Random(a.length > 2 ? Long.parseLong(a[2]) : 7);
            List<Technique> all = new ArrayList<>(byId.values());
            java.util.Collections.shuffle(all, rnd);
            Location centre = p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(spread + 6));
            for (int i = 0; i < count; i++) {
                Technique t = all.get(i % all.size());
                double ang = rnd.nextDouble() * Math.PI * 2, r = Math.sqrt(rnd.nextDouble()) * spread;
                Location at = centre.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r).getBlock().getLocation().add(0.5, 0.5, 0.5);
                play(new TechniqueCast(t, p, at, p.getLocation().getDirection(), 1, 0), 3, false, pr -> true);
            }
            p.sendMessage("[fx] " + plugin.fx().stats());
        }, "[count]", "[spread]", "[seed]");
        showroom.register("interface", "techniques", "Open the technique mastery menu", (p, a) -> new MasteryMenu(p).open());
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
