package com.ascendinggens.collect.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.assets.Assets;
import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.core.GameAction;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Spirit Companions: the collection system plus followers (the first active companion floats beside its cultivator,
 * model companion.&lt;key&gt;.s&lt;stage&gt; with a fallback to companion.&lt;key&gt;) and abilities. Abilities grant
 * a share of the triggering action / sale directly (never through the reward pipeline, so they can't loop).
 */
public final class Companions extends CollectionSystem implements Listener {

    private final Map<UUID, ItemDisplay> followers = new HashMap<>();
    private final Map<UUID, String> followerKey = new HashMap<>();
    /** The strike companion's action counter, kept in the profile so a relog or restart doesn't reset it. */
    static final com.ascendinggens.profile.ProfileComponent<int[]> STRIKES = new com.ascendinggens.profile.ProfileComponent<>() {
        @Override public String key() { return "companion-strikes"; }
        @Override public int[] fresh() { return new int[1]; }
        @Override public int[] read(org.bukkit.configuration.ConfigurationSection in) { return new int[]{in == null ? 0 : in.getInt("count")}; }
        @Override public void write(int[] s, org.bukkit.configuration.ConfigurationSection out) { out.set("count", s[0]); }
    };

    /** Adds to the strike counter and returns the new value (or resets it with set >= 0). */
    private int strikes(UUID id, int add, int set) {
        if (!plugin.profiles().isLoaded(id)) return 0;
        int[] s = plugin.profiles().state(id, STRIKES);
        s[0] = set >= 0 ? set : Math.max(0, s[0] + add);
        plugin.profiles().markDirty(id);
        return s[0];
    }
    private final Map<UUID, Map<Reward, Double>> burstPool = new HashMap<>();
    private final Map<UUID, Long> burstAt = new HashMap<>(), lastActive = new HashMap<>();

    public Companions(AbyssalGens plugin) {
        super(plugin, "companions", "companions", "Spirit Companions", "companion");
    }

    @Override
    public void start() {
        super.start();
        plugin.profiles().register(STRIKES);
        Bukkit.getPluginManager().registerEvents(this, plugin);
        plugin.bus().onSale(sale -> {
            CollectionCore.State st = state(sale.player().getUniqueId());
            PlayerData d = plugin.data().get(sale.player().getUniqueId());
            if (d == null || !unlocked(d)) return;
            for (String k : st.active) {
                var e = config.get(k);
                if (e == null || !"sale".equals(type(e))) continue;
                double extra = sale.money() * share(e, st.level.getOrDefault(k, 1));
                if (extra > 0) d.add(Currency.MONEY, extra);
            }
        });
        Bukkit.getScheduler().runTaskTimer(plugin, this::follow, 40L, 2L);
    }

    public void shutdown() {
        for (ItemDisplay d : followers.values()) if (d.isValid()) d.remove();
        followers.clear();
    }

    /**
     * Spirit Bond: every active companion's next ability comes sooner (strike counters +actions, burst timers
     * -seconds). Nothing is paid here; the abilities pay when they trigger. False without an active companion.
     */
    public boolean bond(Player p, int actions, double seconds) {
        UUID id = p.getUniqueId();
        CollectionCore.State st = state(id);
        if (st.active.isEmpty()) return false;
        strikes(id, Math.max(0, actions), -1);
        burstAt.computeIfPresent(id, (k, t) -> t - (long) (seconds * 1000));
        return true;
    }

    private static String type(CollectionCore.Entry e) { return String.valueOf(e.ability().getOrDefault("type", "stats-only")); }

    private static double num(CollectionCore.Entry e, String k, double d) {
        return e.ability().get(k) instanceof Number n ? n.doubleValue() : d;
    }

    private static double share(CollectionCore.Entry e, int level) {
        return num(e, "share", 0) + num(e, "share-per-level", 0) * Math.max(0, level - 1);
    }

    // ------------------------------------------------------------------ abilities

    @Override
    protected void onActionExtra(GameAction a, CollectionCore.State st) {
        UUID id = a.player().getUniqueId();
        if (!a.passive()) lastActive.put(id, System.currentTimeMillis());
        for (String k : st.active) {
            var e = config.get(k);
            if (e == null) continue;
            int lv = st.level.getOrDefault(k, 1);
            switch (type(e)) {
                case "strike" -> {
                    if (a.passive()) continue;
                    int n = strikes(id, 1, -1);
                    if (n < (int) num(e, "every", 40)) continue;
                    strikes(id, 0, 0);
                    Map.Entry<Reward, Double> main = mainReward(a.gained());
                    if (main == null || main.getKey().currency() == null) continue;
                    double extra = main.getValue() * share(e, lv);
                    a.data().add(main.getKey().currency(), extra);
                    a.player().sendActionBar(Text.parse("<" + e.color() + ">" + e.name() + " strikes! <gray>+" + Format.compact(extra) + " " + main.getKey().displayName()));
                    if (a.where() != null) a.where().getWorld().spawnParticle(Particle.SWEEP_ATTACK, a.where(), 1);
                }
                case "burst" -> {
                    Map<Reward, Double> pool = burstPool.computeIfAbsent(id, x -> new EnumMap<>(Reward.class));
                    a.gained().forEach((r, v) -> { if (r.currency() != null && r != Reward.CREDITS) pool.merge(r, v, Double::sum); });
                    long now = System.currentTimeMillis();
                    long at = burstAt.computeIfAbsent(id, x -> now);
                    if (now - at < num(e, "seconds", 60) * 1000) continue;
                    burstAt.put(id, now);
                    double sh = share(e, lv);
                    pool.forEach((r, v) -> a.data().add(r.currency(), v * sh));
                    a.player().sendActionBar(Text.parse("<" + e.color() + ">" + e.name() + " bursts into flame! <gray>+" + Format.compact(sh * 100) + "% of your last minute"));
                    a.player().getWorld().spawnParticle(Particle.FLAME, a.player().getLocation().add(0, 1, 0), 30, 0.6, 0.6, 0.6, 0.02);
                    pool.clear();
                }
                case "find" -> {
                    if (ThreadLocalRandom.current().nextDouble() >= num(e, "chance", 0.01) + num(e, "chance-per-level", 0) * (lv - 1)) continue;
                    if (plugin.runes() != null) plugin.runes().grantEnergy(a.player(), num(e, "energy", 5));
                    plugin.essence().add(id, num(e, "essence", 1));
                    a.player().sendActionBar(Text.parse("<" + e.color() + ">" + e.name() + " <gray>found rune energy and Spirit Essence"));
                }
                default -> { }
            }
        }
    }

    private static Map.Entry<Reward, Double> mainReward(Map<Reward, Double> gained) {
        Map.Entry<Reward, Double> best = null;
        for (var e : gained.entrySet()) {
            if (e.getKey() == Reward.CREDITS || e.getKey().currency() == null) continue;
            if (best == null || e.getValue() > best.getValue()) best = e;
        }
        return best;
    }

    @Override
    protected List<String> extraLore(Player p, CollectionCore.Entry e, int level) {
        List<String> out = new ArrayList<>();
        int lv = Math.max(1, level);
        switch (type(e)) {
            case "strike" -> out.add("<gray>Ability: every <white>" + (int) num(e, "every", 40) + "<gray> actions, +" + Format.compact(share(e, lv) * 100) + "% of that action");
            case "burst" -> out.add("<gray>Ability: every <white>" + (int) num(e, "seconds", 60) + "s<gray>, +" + Format.compact(share(e, lv) * 100) + "% of what you earned");
            case "sale" -> out.add("<gray>Ability: +" + Format.compact(share(e, lv) * 100) + "% of every sale");
            case "find" -> out.add("<gray>Ability: finds rune energy and Spirit Essence");
            default -> { }
        }
        return out;
    }

    // ------------------------------------------------------------------ followers

    @Override
    protected void onEquipChanged(Player p) { despawn(p.getUniqueId()); }

    @Override
    protected void onEvolve(Player p, String key, int stage) {
        despawn(p.getUniqueId());
        p.getWorld().spawnParticle(Particle.END_ROD, p.getLocation().add(0, 1.5, 0), 40, 0.6, 0.6, 0.6, 0.05);
        com.ascendinggens.assets.Assets.get().play(p.getLocation(), "companion.evolve", 1f, 1f);
    }

    private ItemStack model(String key, int stage) {
        Assets a = Assets.get();
        String staged = "companion." + key + ".s" + stage;
        return a.catalog().item(staged) != null ? a.item(staged) : a.item("companion." + key);
    }

    private void follow() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID id = p.getUniqueId();
            if (!plugin.profiles().isLoaded(id)) continue;
            CollectionCore.State st = state(id);
            PlayerData d = plugin.data().get(id);
            String key = st.active.isEmpty() || d == null || !unlocked(d) ? null : st.active.get(0);
            if (key == null || p.isDead() || p.getGameMode() == org.bukkit.GameMode.SPECTATOR) { despawn(id); continue; }
            ItemDisplay f = followers.get(id);
            Location to = shoulder(p);
            if (f == null || !f.isValid() || !key.equals(followerKey.get(id)) || f.getWorld() != p.getWorld()) {
                despawn(id);
                int stage = CollectionCore.stageIndex(config, st.level.getOrDefault(key, 1));
                float scale = 0.5f + 0.12f * stage;
                f = p.getWorld().spawn(to, ItemDisplay.class, e -> {
                    e.setPersistent(false);
                    e.setItemStack(model(key, stage));
                    e.setBillboard(Display.Billboard.FIXED);
                    // models face +z (towards the viewer in menus); an item display turns its item 180 degrees, so
                    // turn it back to face the way the player looks
                    e.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) Math.PI),
                            new Vector3f(scale, scale, scale), new Quaternionf()));
                    e.setTeleportDuration(2);
                });
                followers.put(id, f);
                followerKey.put(id, key);
                continue;
            }
            f.teleport(to);
        }
    }

    /** Behind the right shoulder, bobbing gently, facing the player's direction. */
    private static Location shoulder(Player p) {
        Location l = p.getLocation();
        double yaw = Math.toRadians(l.getYaw());
        double rx = -Math.cos(yaw) * 0.9, rz = -Math.sin(yaw) * 0.9;            // right of the player
        double bx = Math.sin(yaw) * 0.5, bz = -Math.cos(yaw) * 0.5;             // behind
        double bob = Math.sin(System.currentTimeMillis() / 400.0) * 0.12;
        Location to = l.clone().add(rx + bx, 1.6 + bob, rz + bz);
        to.setPitch(0);
        return to;
    }

    private void despawn(UUID id) {
        ItemDisplay f = followers.remove(id);
        followerKey.remove(id);
        if (f != null && f.isValid()) f.remove();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        UUID id = e.getPlayer().getUniqueId();
        despawn(id);
        burstPool.remove(id);
        burstAt.remove(id);
        lastActive.remove(id);
    }
}
