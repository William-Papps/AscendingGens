package com.abyssalgens.ring;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Phase 25B: Rings (rings.yml). Mining has a 1 in find-chance (2,500) chance per action to find a ring from the
 * player's ring zone. Each ring boosts one reward by a % (higher zones and stars boost more); equipped rings
 * add together and show as the "Rings" multiplier. 4 free ring slots + 1 with the ring_slot gamepass.
 * 18 zones unlock with prestige (0 to 250,000); later zones give more Pearl and Shard rings.
 */
public final class Rings {

    /** The gamepass that unlocks the extra ring slot(s). */
    public static final String GAMEPASS = "ring_slot";
    /** The equipped row in /rings has room for 7. */
    public static final int MAX_SLOTS = 7;

    /** One zone: its number (1-based), the prestige it unlocks at and each ring type's weight. */
    public record Zone(int number, int prestige, Map<RingType, Double> weights) {
        public double total() {
            double t = 0;
            for (double w : weights.values()) t += Math.max(0, w);
            return t;
        }
        /** This type's chance in %, out of every ring found in this zone. */
        public double chance(RingType type) {
            double t = total();
            return t <= 0 ? 0 : Math.max(0, weights.getOrDefault(type, 0.0)) / t * 100;
        }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final List<Zone> zones = new ArrayList<>();
    private int findChance = 2500;
    private int freeSlots = 4, passSlots = 1, maxStars = 5;
    // 26C: a found ring rolls between its zone's min and max (both go up evenly from Zone 1 to the last zone);
    // fusing adds rings together. maxTotal 0 = no cap on all rings of one type together.
    private double minFirst = 10, minLast = 700, maxFirst = 50, maxLast = 1000, curve = 2, maxTotal = 0;
    private boolean autoEquip = true;
    // 25C: Ring Finder upgrades
    private int finderMax = 100, bestChance = 1750;
    private double finderBaseCost = 1000, finderGrowth = 1.1;

    public Rings(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "rings.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Rings"; }
            @Override public double get(PlayerData data, Reward reward) {
                RingType type = RingType.of(reward);
                return type == null ? 1 : 1 + boost(data, type) / 100.0;
            }
        });
    }

    // ------------------------------------------------------------------ config

    public void load() {
        YamlConfiguration y = file.loadVersioned();
        findChance = Math.max(1, y.getInt("find-chance", 1750));
        freeSlots = Math.max(0, Math.min(MAX_SLOTS, y.getInt("free-slots", 4)));
        passSlots = Math.max(0, Math.min(MAX_SLOTS - freeSlots, y.getInt("gamepass-slots", 1)));
        autoEquip = y.getBoolean("auto-equip", true);
        minFirst = Math.max(0.1, y.getDouble("boost.first-zone.min", 10));
        maxFirst = Math.max(minFirst, y.getDouble("boost.first-zone.max", 50));
        minLast = Math.max(0.1, y.getDouble("boost.last-zone.min", 700));
        maxLast = Math.max(minLast, y.getDouble("boost.last-zone.max", 1000));
        curve = Math.max(0.1, y.getDouble("boost.roll-curve", 2));
        maxTotal = Math.max(0, y.getDouble("max-total", 0));
        maxStars = Math.max(1, Math.min(9, y.getInt("max-stars", 5)));
        zones.clear();
        for (Map<?, ?> m : y.getMapList("zones")) {
            // 26C: a type with no weight counts as 1, so zones that only list a prestige give every type equally
            Map<RingType, Double> w = new EnumMap<>(RingType.class);
            for (RingType t : RingType.values()) w.put(t, m.containsKey(t.id) ? num(m.get(t.id)) : 1.0);
            zones.add(new Zone(zones.size() + 1, (int) num(m.get("prestige")), Collections.unmodifiableMap(w)));
        }
        if (zones.isEmpty()) {
            Map<RingType, Double> w = new EnumMap<>(RingType.class);
            for (RingType t : RingType.values()) w.put(t, 1.0);
            zones.add(new Zone(1, 0, w));
        }
        finderMax = Math.max(0, y.getInt("finder.max-level", 100));
        bestChance = Math.max(1, Math.min(findChance, y.getInt("finder.best-chance", 1200)));
        finderBaseCost = Math.max(0, y.getDouble("finder.base-cost", 1000));
        finderGrowth = Math.max(1, y.getDouble("finder.cost-growth", 1.1));
    }

    private static double num(Object o) {
        if (o instanceof Number n) return n.doubleValue();
        try {
            return o == null ? 0 : Double.parseDouble(String.valueOf(o));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public List<Zone> zones() { return Collections.unmodifiableList(zones); }
    public int zoneCount() { return zones.size(); }
    /** Zone n (1-based), clamped to the list. */
    public Zone zone(int n) { return zones.get(Math.max(1, Math.min(zones.size(), n)) - 1); }
    public int maxStars() { return maxStars; }
    public int freeSlots() { return freeSlots; }
    public int passSlots() { return passSlots; }

    // ------------------------------------------------------------------ zones

    public boolean unlocked(PlayerData data, int zone) {
        return zone >= 1 && zone <= zones.size() && data.prestige() >= zone(zone).prestige();
    }

    /** The highest zone this player has unlocked. */
    public int newest(PlayerData data) {
        int best = 1;
        for (Zone z : zones) if (data.prestige() >= z.prestige()) best = z.number();
        return best;
    }

    /** The zone this player's rings come from: the one they picked, or their newest. */
    public int current(PlayerData data) {
        int picked = data.ringZone();
        return picked > 0 && unlocked(data, picked) ? picked : newest(data);
    }

    /** True when the player follows their newest zone (didn't pick an older one). */
    public boolean followsNewest(PlayerData data) {
        return data.ringZone() <= 0 || !unlocked(data, data.ringZone());
    }

    /** 1 in this many mined actions finds a ring. 25C: every Ring Finder level lowers it evenly to best-chance. */
    public int findChance(PlayerData data) {
        return chanceAt(finderLevel(data));
    }

    private int chanceAt(int level) {
        if (finderMax <= 0) return findChance;
        return (int) Math.max(1, Math.round(findChance - (findChance - bestChance) * (Math.min(level, finderMax) / (double) finderMax)));
    }

    // ------------------------------------------------------------------ 25C: Ring Finder upgrades (Shards)

    public int finderLevel(PlayerData data) { return Math.min(data.ringFinder(), finderMax); }
    public int finderMax() { return finderMax; }

    /** Shards for the level after `level`. */
    public double finderCost(int level) {
        return finderBaseCost * Math.pow(finderGrowth, level);
    }

    /** Buys up to `want` levels the player can afford. Returns how many were bought. */
    public int buyFinder(PlayerData data, int want) {
        int bought = 0;
        while (bought < want && finderLevel(data) < finderMax) {
            double cost = finderCost(finderLevel(data));
            if (!data.take(com.abyssalgens.currency.Currency.SHARDS, cost)) break;
            data.ringFinder(data.ringFinder() + 1);
            bought++;
        }
        return bought;
    }

    /** The Ring Finder button for /rings and /forge. */
    public ItemStack finderButton(PlayerData data) {
        var shards = com.abyssalgens.currency.Currency.SHARDS;
        int level = finderLevel(data);
        boolean max = level >= finderMax;
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + finderMax);
        lore.add("<gray>Find chance: <white>1 in " + Format.full(chanceAt(level)) + " <gray>per mine");
        if (max) {
            lore.add("");
            lore.add("<gold>✔ Max level!");
        } else {
            lore.add("<gray>Next level: <green>1 in " + Format.full(chanceAt(level + 1)));
            lore.add("<gray>Best: <white>1 in " + Format.full(bestChance) + " <dark_gray>(level " + finderMax + ")");
            lore.add("");
            double cost = finderCost(level);
            lore.add("<gray>Cost: " + shards.tag() + shards.symbol() + " " + Format.compact(cost) + " Star Shards");
            lore.add("<gray>You have: " + shards.tag() + shards.symbol() + " " + Format.compact(data.get(shards)));
            lore.add("");
            lore.add(data.has(shards, cost) ? "<#00B4FF>Click <gray>buy 1 · <#00B4FF>Right-click <gray>buy 10" : "<red>Not enough Star Shards");
            lore.add("<#00B4FF>Shift-click <gray>buy as many as you can");
        }
        ItemStack item = Items.icon(Material.SPYGLASS, "<#FF5C8A><bold>Ring Finder", lore, max);
        return plugin.models().apply(item, ui("finder"));
    }

    /** A click on the Ring Finder button. Returns true if anything was bought. */
    public boolean finderClick(Player player, PlayerData data, org.bukkit.event.inventory.InventoryClickEvent e) {
        int want = e.isShiftClick() ? Integer.MAX_VALUE : e.isRightClick() ? 10 : 1;
        int bought = buyFinder(data, want);
        if (bought <= 0) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
            if (finderLevel(data) < finderMax) {
                Text.send(plugin, player, "<red>You need " + com.abyssalgens.currency.Currency.SHARDS.tag() + "❖ "
                        + Format.compact(finderCost(finderLevel(data))) + " Star Shards<red> for the next Ring Finder level.");
            }
            return false;
        }
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f + Math.min(0.6f, bought * 0.02f));
        Text.send(plugin, player, "<gray>Ring Finder <white>+" + bought + " <gray>→ level <white>" + finderLevel(data)
                + "<gray>: rings are now <#FF5C8A>1 in " + Format.full(findChance(data)) + "<gray>.");
        return true;
    }

    // ------------------------------------------------------------------ 25C: the forge

    /** What a forge of these rings gives (result null + a problem when it can't be forged). */
    public record ForgePlan(Ring result, String problem) {
        public boolean ok() { return problem == null && result != null; }
    }

    /**
     * 26C: fusing. 2 rings (26D: exactly 2) of the same type (a key may be there more than once) become ONE ring whose boost is
     * all of theirs ADDED together, with one more star than the most-starred ring put in (max max-stars), from
     * the highest zone put in. 35% + 65% = a 1★ 100% ring; that + a 1★ 125% ring = a 2★ 225% ring.
     */
    public ForgePlan plan(PlayerData data, List<String> keys) {
        if (keys.size() != 2) return new ForgePlan(null, "Put in 2 rings.");    // 26D: always exactly 2
        RingType type = null;
        int zone = 1, topStars = 0;
        long tenths = 0;
        Map<String, Integer> uses = new java.util.HashMap<>();
        for (String k : keys) {
            Ring r = Ring.parse(k);
            if (r == null || r.legacy()) return new ForgePlan(null, "Unknown ring.");
            if (type != null && r.type() != type) return new ForgePlan(null, "Every ring must be the same type.");
            type = r.type();
            zone = Math.max(zone, r.zone());
            topStars = Math.max(topStars, r.stars());
            tenths += r.tenths();
            uses.merge(k, 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> u : uses.entrySet()) {
            if (data.ringCount(u.getKey()) < u.getValue()) return new ForgePlan(null, "You don't have those rings any more.");
        }
        if (topStars >= maxStars) return new ForgePlan(null, "Rings at " + maxStars + "★ can't be fused any more.");
        return new ForgePlan(new Ring(type, zone, topStars + 1, (int) Math.min(Integer.MAX_VALUE, tenths)), null);
    }

    /** Fuses the rings: takes them and gives the new ring. Returns it, or null if the plan isn't ok. */
    public Ring forge(PlayerData data, List<String> keys) {
        ForgePlan p = plan(data, keys);
        if (!p.ok()) return null;
        // take the inputs: unequipped copies go first (addRing only takes equipped ones off when none are left)
        for (String k : keys) data.addRing(k, -1);
        give(data, p.result(), 1);
        data.ringsForged(data.ringsForged() + 1);
        return p.result();
    }

    /** Each zone's colour, cyan through blue, purple and pink to gold: "#00E5FF". */
    public String zoneColor(int zone) {
        double t = zones.size() <= 1 ? 0 : (zone - 1) / (double) (zones.size() - 1);
        return hex(hsv((185 + t * 225) % 360, 0.72, 1));
    }

    public String zoneTag(int zone) { return "<" + zoneColor(zone) + ">"; }

    private static int hsv(double h, double s, double v) {
        double c = v * s, x = c * (1 - Math.abs((h / 60) % 2 - 1)), m = v - c;
        double r, g, b;
        if (h < 60) { r = c; g = x; b = 0; }
        else if (h < 120) { r = x; g = c; b = 0; }
        else if (h < 180) { r = 0; g = c; b = x; }
        else if (h < 240) { r = 0; g = x; b = c; }
        else if (h < 300) { r = x; g = 0; b = c; }
        else { r = c; g = 0; b = x; }
        return ((int) Math.round((r + m) * 255) << 16) | ((int) Math.round((g + m) * 255) << 8) | (int) Math.round((b + m) * 255);
    }

    private static String hex(int rgb) { return String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF); }

    // ------------------------------------------------------------------ boosts

    private double geo(double first, double last, int zone) {
        int n = Math.max(1, zones.size());
        double t = n <= 1 ? 0 : (Math.max(1, Math.min(n, zone)) - 1) / (double) (n - 1);
        return first * Math.pow(last / first, t);
    }

    /** 26C: the lowest % a found ring from this zone can roll (Zone 1 = 10%, the last zone = 700%, evenly x in between). */
    public double zoneMin(int zone) { return geo(minFirst, minLast, zone); }

    /** The highest % a found ring from this zone can roll (Zone 1 = 50%, the last zone = 1,000%). */
    public double zoneMax(int zone) { return Math.max(zoneMin(zone), geo(maxFirst, maxLast, zone)); }

    /** "+5% - +25%" */
    public String rangeText(int zone) {
        return "+" + pct(zoneMin(zone)) + "% - +" + pct(zoneMax(zone)) + "%";
    }

    /** 0 = no cap. */
    public double maxTotal() { return maxTotal; }

    /** This ring's boost in %. */
    public double percent(Ring ring) { return ring.percent(); }

    /** A found ring: a random boost in its zone's range. roll-curve 2 makes high boosts rarer. */
    public Ring rollRing(RingType type, int zone) {
        double u = Math.pow(ThreadLocalRandom.current().nextDouble(), curve);
        double p = zoneMin(zone) + (zoneMax(zone) - zoneMin(zone)) * u;
        return new Ring(type, zone, 0, (int) Math.round(p * 10));
    }

    /** Where an unforged ring landed in its zone's range, 0-100 (-1 for forged rings). */
    public int rollOf(Ring ring) {
        if (ring.stars() > 0 || ring.legacy()) return -1;
        double lo = zoneMin(ring.zone()), hi = zoneMax(ring.zone());
        if (hi - lo < 1e-9) return 100;
        return (int) Math.max(0, Math.min(100, Math.round((ring.percent() - lo) / (hi - lo) * 100)));
    }

    /** "Good roll" style label for a roll. */
    public static String rollLabel(int roll) {
        if (roll >= 95) return "<gradient:#FFD54F:#FF5C8A><bold>PERFECT</bold></gradient>";
        if (roll >= 75) return "<#FFD54F>Great";
        if (roll >= 50) return "<#3DDC84>Good";
        if (roll >= 25) return "<white>Okay";
        return "<gray>Low";
    }

    /**
     * 26C: rings saved before boosts were stored get one, called when a player's data loads. Unforged rings keep
     * their roll in the new (bigger) zone range; forged ones count as 2 rings per star, the way fusing works now
     * (base x 2^stars). Every ring ends up at least as strong as before.
     */
    public void migrate(PlayerData data) {
        // 26F: rings got 2x stronger: double the boost of every ring stored before that (once per player)
        if (data.ringScale() < 2) {
            for (String key : new ArrayList<>(data.rings().keySet())) {
                Ring r = Ring.parse(key);
                if (r == null || r.legacy()) continue;
                long doubled = Math.min(Integer.MAX_VALUE, (long) r.tenths() * 2);
                data.renameRing(key, new Ring(r.type(), r.zone(), r.stars(), (int) doubled).key());
            }
            data.ringScale(2);
        }
        // Phase 31: rings got 20% weaker: scale every ring stored before that down once per player
        if (data.ringScale() < 3) {
            for (String key : new ArrayList<>(data.rings().keySet())) {
                Ring r = Ring.parse(key);
                if (r == null || r.legacy()) continue;
                int scaled = (int) Math.max(1, Math.round(r.tenths() * 0.8));
                // two passes, so a scaled ring never lands on a key that still has to be scaled itself
                data.renameRing(key, "scale31:" + new Ring(r.type(), r.zone(), r.stars(), scaled).key());
            }
            for (String key : new ArrayList<>(data.rings().keySet())) {
                if (key.startsWith("scale31:")) data.renameRing(key, key.substring(8));
            }
            data.ringScale(3);
        }
        for (String key : new ArrayList<>(data.rings().keySet())) {
            Ring r = Ring.parse(key);
            if (r == null || !r.legacy()) continue;
            int roll = r.tenths() == Ring.OLD_25B ? 0 : -r.tenths() - 1;
            double base = zoneMin(r.zone()) + (zoneMax(r.zone()) - zoneMin(r.zone())) * roll / 100.0;
            int stars = Math.min(maxStars, r.stars());
            double p = base * Math.pow(2, stars);
            data.renameRing(key, new Ring(r.type(), r.zone(), stars, (int) Math.round(p * 10)).key());
        }
    }

    /** "12.5" (no ".0"), "1,600" from 1,000 up. */
    public static String pct(double v) {
        if (v >= 1000) return String.format(Locale.ROOT, "%,.0f", v);
        String s = String.format(Locale.ROOT, "%.1f", v);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    /** Ring slots this player has: the free ones, plus the gamepass ones. */
    public int slots(PlayerData data) {
        return freeSlots + (data.hasGamepass(GAMEPASS) ? passSlots : 0);
    }

    /** The equipped rings that count (a lost gamepass slot stops counting). */
    public List<Ring> active(PlayerData data) {
        List<Ring> out = new ArrayList<>();
        List<String> keys = data.equippedRings();
        int n = Math.min(keys.size(), slots(data));
        for (int i = 0; i < n; i++) {
            Ring r = Ring.parse(keys.get(i));
            if (r != null) out.add(r);
        }
        return out;
    }

    /** Every equipped ring of this type added up, in %, before the max-total cap. */
    public double rawBoost(PlayerData data, RingType type) {
        double sum = 0;
        for (Ring r : active(data)) if (r.type() == type) sum += percent(r);
        return sum;
    }

    /** Every equipped ring of this type added up, in %, capped at max-total (+400% = x5). */
    public double boost(PlayerData data, RingType type) {
        double raw = rawBoost(data, type);
        return maxTotal > 0 ? Math.min(maxTotal, raw) : raw;
    }

    // ------------------------------------------------------------------ owning and equipping

    public void give(PlayerData data, Ring ring, int amount) {
        data.addRing(ring.key(), amount);
        plugin.multipliers().invalidate(data);
    }

    /** Equips one copy of this ring in the next empty slot. False if there is no empty slot or no spare copy. */
    public boolean equip(PlayerData data, String key) {
        if (data.equippedRings().size() >= slots(data)) return false;
        if (data.ringEquipped(key) >= data.ringCount(key)) return false;
        data.equipRing(key);
        plugin.multipliers().invalidate(data);
        return true;
    }

    public void unequipAt(PlayerData data, int index) {
        data.unequipRingAt(index);
        plugin.multipliers().invalidate(data);
    }

    public void unequipAll(PlayerData data) {
        data.unequipAllRings();
        plugin.multipliers().invalidate(data);
    }

    /**
     * Fills every slot with the rings that add the most (any type). 26B: a type already at the max-total cap
     * gets nothing more, so the next slot goes to another type instead.
     */
    public void equipBest(PlayerData data) {
        data.unequipAllRings();
        List<Ring> owned = owned(data, null);
        int slots = slots(data);
        Map<RingType, Double> sum = new EnumMap<>(RingType.class);
        Map<String, Integer> used = new java.util.HashMap<>();
        while (data.equippedRings().size() < slots) {
            Ring best = null;
            double bestGain = 0, bestRaw = 0;
            for (Ring r : owned) {
                if (used.getOrDefault(r.key(), 0) >= data.ringCount(r.key())) continue;
                double now = sum.getOrDefault(r.type(), 0.0), p = percent(r);
                double gain = maxTotal > 0 ? Math.min(maxTotal, now + p) - Math.min(maxTotal, now) : p;
                if (best == null || gain > bestGain + 1e-9 || (Math.abs(gain - bestGain) <= 1e-9 && p > bestRaw)) {
                    best = r;
                    bestGain = gain;
                    bestRaw = p;
                }
            }
            if (best == null || bestGain <= 0) break;
            data.equipRing(best.key());
            used.merge(best.key(), 1, Integer::sum);
            sum.merge(best.type(), bestRaw, Double::sum);
        }
        plugin.multipliers().invalidate(data);
    }

    /** The rings a player owns (only this type, or all when null), strongest first. */
    public List<Ring> owned(PlayerData data, RingType only) {
        List<Ring> out = new ArrayList<>();
        for (String key : data.rings().keySet()) {
            Ring r = Ring.parse(key);
            if (r != null && (only == null || r.type() == only)) out.add(r);
        }
        out.sort(Comparator.comparingDouble(this::percent).reversed()
                .thenComparing(r -> r.type().ordinal())
                .thenComparing(Comparator.comparingInt(Ring::zone).reversed()));
        return out;
    }

    // ------------------------------------------------------------------ finding

    /** Called once per mining action (RewardEngine). */
    public void onMine(Player player, PlayerData data) {
        if (ThreadLocalRandom.current().nextInt(findChance(data)) != 0) return;
        int max = maxRings(data);
        if (data.totalRings() >= max) {
            // ring storage is full: no ring (Ring Boxes still open). Said at most once a minute.
            long now = System.currentTimeMillis();
            Long last = fullWarned.get(player.getUniqueId());
            if (last == null || now - last > 60_000) {
                fullWarned.put(player.getUniqueId(), now);
                player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 0.8f, 0.6f);
                Text.send(plugin, player, "<red>You found a ring, but your ring storage is full <dark_gray>(" + data.totalRings() + "/" + max
                        + ")<red>. <gray>Fuse rings at the <click:run_command:'/forge'><hover:show_text:'<gray>Open the Ring Forge'>"
                        + "<#E879F9><u>/forge</u></hover></click><gray>, or get a rank for more storage <dark_gray>(/store)<gray>.");
            }
            return;
        }
        int zone = current(data);
        found(player, data, rollRing(roll(zone), zone));
    }

    private final Map<java.util.UUID, Long> fullWarned = new java.util.concurrent.ConcurrentHashMap<>();

    /** How many rings this player can keep (their rank's ring storage, or an abyssalgens.ringstorage.&lt;n&gt; node). */
    public int maxRings(PlayerData data) {
        var store = plugin.store();
        return store == null ? Integer.MAX_VALUE : store.perks().amount(data, com.abyssalgens.store.RankPerks.Amount.RING_STORAGE);
    }

    /** A random ring type from this zone's weights. */
    public RingType roll(int zone) {
        Zone z = zone(zone);
        double total = z.total();
        if (total <= 0) return RingType.values()[ThreadLocalRandom.current().nextInt(RingType.values().length)];
        double pick = ThreadLocalRandom.current().nextDouble(total);
        for (RingType t : RingType.values()) {
            pick -= Math.max(0, z.weights().getOrDefault(t, 0.0));
            if (pick < 0) return t;
        }
        return RingType.XP;
    }

    private void found(Player player, PlayerData data, Ring ring) {
        give(data, ring, 1);
        data.ringsFound(data.ringsFound() + 1);
        boolean equipped = autoEquip && equip(data, ring.key());
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 1.2f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.7f);
        player.showTitle(Title.title(
                Text.parse("<gradient:#FFD54F:#E879F9><bold>RING FOUND!"),
                Text.parse(name(ring) + " <dark_gray>· " + zoneTag(ring.zone()) + "Zone " + ring.zone()),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1600), Duration.ofMillis(400))));
        Text.send(plugin, player, "<gray>You found a " + name(ring) + " <dark_gray>(" + zoneTag(ring.zone()) + "Zone " + ring.zone()
                + "<dark_gray>) " + ring.type().tag() + "+" + pct(percent(ring)) + "% " + ring.type().boostName()
                + " <dark_gray>(" + rollLabel(rollOf(ring)) + " <dark_gray>roll " + rollOf(ring) + "/100)"
                + (equipped ? " <green>✔ Equipped" : " <dark_gray>· <click:run_command:'/rings'><hover:show_text:'<gray>Open your rings'><#E879F9><u>/rings</u></hover></click>"));
    }

    /** After a prestige: tells the player about ring zones they just unlocked. */
    public void prestiged(Player player, PlayerData data, int from, int to) {
        Zone newest = null;
        for (Zone z : zones) if (z.prestige() > from && z.prestige() <= to) newest = z;
        if (newest == null) return;
        int n = newest.number();
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.4f);
        if (followsNewest(data)) {
            Text.send(plugin, player, "<gradient:#FFD54F:#E879F9><bold>Ring Zone " + n + " unlocked!</bold></gradient> <gray>Your rings now come from "
                    + zoneTag(n) + "Zone " + n + "<gray>: every ring rolls <white>" + rangeText(n) + "<gray>.");
        } else {
            Text.send(plugin, player, "<gradient:#FFD54F:#E879F9><bold>Ring Zone " + n + " unlocked!</bold></gradient> <gray>You're still on Zone "
                    + data.ringZone() + ": <click:run_command:'/ringzones'><hover:show_text:'<gray>Pick a ring zone'><#E879F9><u>/ringzones</u></hover></click> <gray>to switch.");
        }
    }

    // ------------------------------------------------------------------ 30C: Ring Boxes (milestone rewards)

    /** A Ring Box tier: the zone its ring comes from, its stars and the lowest roll (0-1) in that zone's range. */
    public record BoxTier(int tier, int zone, int stars, double minRoll) {}

    /** T1-T10: low tiers give early-zone rings, high tiers give later zones, better rolls and stars. */
    private static final BoxTier[] BOXES = {
            new BoxTier(1, 1, 0, 0), new BoxTier(2, 2, 0, 0), new BoxTier(3, 3, 0, 0.25), new BoxTier(4, 4, 0, 0.25),
            new BoxTier(5, 5, 0, 0.5), new BoxTier(6, 6, 0, 0.5), new BoxTier(7, 7, 1, 0.5), new BoxTier(8, 8, 1, 0.75),
            new BoxTier(9, 9, 2, 0.75), new BoxTier(10, 10, 2, 0.9)};
    public static final int BOX_TIERS = BOXES.length;

    public BoxTier box(int tier) {
        BoxTier b = BOXES[Math.max(1, Math.min(BOX_TIERS, tier)) - 1];
        return new BoxTier(b.tier(), Math.max(1, Math.min(zones.size(), b.zone())), Math.min(maxStars, b.stars()), b.minRoll());
    }

    /** "<#..><bold>Ring Box T3</bold>" */
    public String boxName(int tier) {
        BoxTier b = box(tier);
        return zoneTag(b.zone()) + "<bold>Ring Box T" + b.tier() + "</bold>";
    }

    /** "a Zone 3 ring, 1★, roll 50%+" */
    public String boxText(int tier) {
        BoxTier b = box(tier);
        StringBuilder sb = new StringBuilder("a random " + zoneTag(b.zone()) + "Zone " + b.zone() + " <gray>ring");
        if (b.stars() > 0) sb.append(" <#FFD54F>").append("★".repeat(b.stars())).append("<gray>");
        if (b.minRoll() > 0) sb.append(", roll <white>").append(Math.round(b.minRoll() * 100)).append("+<gray>/100");
        return sb.toString();
    }

    /** The box's ring: a random type from its zone, rolled from minRoll up, x2 per star (like fusing). */
    public Ring rollBox(int tier) {
        BoxTier b = box(tier);
        double u = b.minRoll() + (1 - b.minRoll()) * Math.pow(ThreadLocalRandom.current().nextDouble(), curve);
        double p = (zoneMin(b.zone()) + (zoneMax(b.zone()) - zoneMin(b.zone())) * u) * Math.pow(2, b.stars());
        return new Ring(roll(b.zone()), b.zone(), b.stars(), (int) Math.min(Integer.MAX_VALUE, Math.round(p * 10)));
    }

    /** Opens a Ring Box: gives (and if a slot is free, equips) its ring. Returns the chat line. */
    public String openBox(Player player, PlayerData data, int tier) {
        Ring ring = rollBox(tier);
        give(data, ring, 1);
        boolean equipped = autoEquip && equip(data, ring.key());
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1f, 1.2f);
        player.showTitle(Title.title(Text.parse(boxName(tier)),
                Text.parse(name(ring) + " <dark_gray>· " + ring.type().tag() + "+" + pct(percent(ring)) + "%"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(1600), Duration.ofMillis(400))));
        return name(ring) + " <dark_gray>(" + zoneTag(ring.zone()) + "Zone " + ring.zone() + "<dark_gray>) " + ring.type().tag() + "+"
                + pct(percent(ring)) + "% " + ring.type().boostName() + (equipped ? " <green>✔ Equipped" : "");
    }

    /** A shulker box colour per tier. */
    public static Material boxIcon(int tier) {
        Material[] m = {Material.WHITE_SHULKER_BOX, Material.LIGHT_GRAY_SHULKER_BOX, Material.LIGHT_BLUE_SHULKER_BOX,
                Material.CYAN_SHULKER_BOX, Material.BLUE_SHULKER_BOX, Material.PURPLE_SHULKER_BOX, Material.MAGENTA_SHULKER_BOX,
                Material.PINK_SHULKER_BOX, Material.ORANGE_SHULKER_BOX, Material.YELLOW_SHULKER_BOX};
        return m[Math.max(1, Math.min(m.length, tier)) - 1];
    }

    // ------------------------------------------------------------------ looks

    /** "<#3DDC84><bold>Money Ring</bold> <#FFD54F>★★" */
    public String name(Ring ring) {
        StringBuilder sb = new StringBuilder(ring.type().tag()).append("<bold>").append(ring.type().display).append(" Ring</bold>");
        if (ring.stars() > 0) sb.append(" <#FFD54F>").append("★".repeat(ring.stars()));
        return sb.toString();
    }

    /** The ring's item: its pack picture (abyssal:ring_<type>, _star with stars), name, zone, stars and boost. */
    public ItemStack icon(Ring ring, List<String> extra) {
        List<String> lore = new ArrayList<>();
        lore.add(zoneTag(ring.zone()) + "◆ Zone " + ring.zone());
        if (maxStars > 0) lore.add((ring.stars() > 0 ? "<#FFD54F>" : "<dark_gray>") + ring.starLine(maxStars));
        lore.add("");
        lore.add("<gray>Boost: " + ring.type().tag() + "+" + pct(percent(ring)) + "% " + ring.type().boostName());
        int roll = rollOf(ring);
        if (roll >= 0) {
            lore.add("<gray>Roll: " + rollLabel(roll) + " <white>" + roll + "<dark_gray>/100 <dark_gray>(zone: " + rangeText(ring.zone()) + ")");
        } else if (ring.stars() > 0) {
            lore.add("<dark_gray>Fused: the rings put in, added together.");
        }
        if (extra != null && !extra.isEmpty()) {
            lore.add("");
            lore.addAll(extra);
        }
        ItemStack item = Items.icon(ring.type().fallback, name(ring), lore, ring.stars() > 0);
        return plugin.models().apply(item, plugin.models().crateItem("ring_" + ring.type().id + (ring.stars() > 0 ? "_star" : "")));
    }

    /** 26B: what a ring of this type from this zone can be: its range instead of one boost. */
    public ItemStack previewIcon(RingType type, int zone, List<String> extra) {
        List<String> lore = new ArrayList<>();
        lore.add(zoneTag(zone) + "◆ Zone " + zone);
        lore.add("");
        lore.add("<gray>Rolls: " + type.tag() + rangeText(zone) + " " + type.boostName());
        lore.add("<dark_gray>Fuse 2 at the Ring Forge: their boosts add up (max " + maxStars + "★).");
        if (extra != null && !extra.isEmpty()) {
            lore.add("");
            lore.addAll(extra);
        }
        ItemStack item = Items.icon(type.fallback, type.tag() + "<bold>" + type.display + " Ring", lore, false);
        return plugin.models().apply(item, plugin.models().crateItem("ring_" + type.id));
    }

    /** The zone's picture: abyssal:ringzone_<n>, or ringzone_locked. */
    public String zoneModel(int zone, boolean unlocked) {
        return plugin.models().crateItem(unlocked ? "ringzone_" + Math.min(zone, 18) : "ringzone_locked");
    }

    /** A ring-menu picture: abyssal:ringui_<name>. */
    public String ui(String name) {
        return plugin.models().crateItem("ringui_" + name);
    }

    // ------------------------------------------------------------------ NPC

    /** Puts the Ring Zones NPC by the Mine warp once (move it with /abyss npc rings). */
    public void placeNpcOnce(World world) {
        if (world == null || plugin.getConfig().getBoolean("rings.npc-placed", false)) return;
        com.abyssalgens.gameplay.SelectorNpcs.placeDefault(plugin, world, "rings");
        plugin.getConfig().set("rings.npc-placed", true);
        plugin.saveConfig();
        plugin.getLogger().info("Placed the Ring Zones NPC by the Mine warp (move it with /abyss npc rings).");
    }

    /** 25C: puts the Ring Forger NPC by the Mine warp once (move it with /abyss npc forge). */
    public void placeForgerOnce(World world) {
        if (world == null || plugin.getConfig().getBoolean("rings.forger-placed", false)) return;
        com.abyssalgens.gameplay.SelectorNpcs.placeDefault(plugin, world, "forge");
        plugin.getConfig().set("rings.forger-placed", true);
        plugin.saveConfig();
        plugin.getLogger().info("Placed the Ring Forger NPC by the Mine warp (move it with /abyss npc forge).");
    }
}
