package com.abyssalgens.perk;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * perks.yml: per tool 15 perks in 6 rarities, rolled with a random tier 1-5. 29A: ONE perk for the player,
 * working on every tool (currencies through the "Perks" multiplier source, ENCHANT_MULTI in RewardEngine.mods),
 * saved as "perkId:tier" in the slot of the tool it was rolled on.
 */
public final class Perks {

    public static final int TIERS = 5;

    /** effects: 29A, what every perk of this rarity gives at Tier 1 (a perk's own effects are added on top / override). */
    public record Rarity(String id, int index, String name, String color, double chance, Material pane, Map<String, Double> effects) {
        /** Wraps text in this rarity's colour. */
        public String styled(String text) {
            return "rainbow".equalsIgnoreCase(color) ? "<rainbow>" + text + "</rainbow>" : "<" + color + ">" + text + "</" + color + ">";
        }
    }

    public record Perk(String id, String name, ToolMode mode, Rarity rarity, Material icon, Map<String, Double> effects) {}

    /** A perk at a tier. */
    public record Rolled(Perk perk, int tier) {
        public String key() { return perk.id() + ":" + tier; }
    }

    public record Pack(int rolls, long credits) {}
    public record SavePack(int saves, long credits) {}

    private final List<SavePack> savePacks = new ArrayList<>();
    /** v11: old per-tool perk id -> the global perk that replaced it. */
    private final Map<String, String> aliases = new java.util.HashMap<>();

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<String, Rarity> rarities = new LinkedHashMap<>();

    /** 16A: the best rarity (the last one, e.g. Universal). Only rolls of it are announced to the server. */
    public boolean isTopRarity(Rarity rarity) {
        int top = -1;
        for (Rarity r : rarities.values()) top = Math.max(top, r.index());
        return rarity.index() >= top;
    }
    private final Map<ToolMode, List<Perk>> perks = new EnumMap<>(ToolMode.class);
    private final Map<String, Perk> byId = new LinkedHashMap<>();
    private final List<Pack> packs = new ArrayList<>();
    private double[] tierChances = {40, 28, 18, 10, 4};
    private double[] tierPower = {1, 1.5, 2, 2.75, 3.5};
    private int pityRolls = 50;
    private String pityRarity = "epic";
    private java.util.Set<String> defaultConfirm = java.util.Set.of("legendary", "universal");

    public Perks(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "perks.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Perks"; }
            @Override public double get(PlayerData data, Reward reward) {
                Rolled r = shared(data); // 29A: one perk for every tool
                return r == null ? 1 : 1 + value(r, reward.name()) / 100.0;
            }
        });
    }

    public void load() {
        rarities.clear();
        perks.clear();
        byId.clear();
        packs.clear();
        YamlConfiguration y = file.loadVersioned();

        for (Map<?, ?> m : y.getMapList("roll-packs")) {
            if (m.get("rolls") instanceof Number r && m.get("credits") instanceof Number c) packs.add(new Pack(r.intValue(), c.longValue()));
        }
        if (packs.isEmpty()) packs.add(new Pack(1, 5));

        ConfigurationSection rs = y.getConfigurationSection("rarities");
        if (rs != null) {
            for (String id : rs.getKeys(false)) {
                ConfigurationSection r = rs.getConfigurationSection(id);
                if (r == null) continue;
                Material pane = Material.matchMaterial(r.getString("pane", "WHITE_STAINED_GLASS_PANE"));
                rarities.put(id.toLowerCase(Locale.ROOT), new Rarity(id.toLowerCase(Locale.ROOT), rarities.size(),
                        r.getString("name", id), r.getString("color", "#FFFFFF"), Math.max(0, r.getDouble("chance", 1)),
                        pane == null ? Material.WHITE_STAINED_GLASS_PANE : pane, effects(r.getConfigurationSection("effects"))));
            }
        }
        if (rarities.isEmpty()) rarities.put("common", new Rarity("common", 0, "Common", "#FFFFFF", 1, Material.WHITE_STAINED_GLASS_PANE, Map.of()));

        tierChances = doubles(y.getDoubleList("tier-chances"), tierChances);
        tierPower = doubles(y.getDoubleList("tier-power"), tierPower);
        pityRolls = Math.max(0, y.getInt("pity.rolls", 50));
        pityRarity = y.getString("pity.rarity", "epic").toLowerCase(Locale.ROOT);
        if (y.isList("confirm-default")) defaultConfirm = java.util.Set.copyOf(y.getStringList("confirm-default"));

        savePacks.clear();
        for (Map<?, ?> m : y.getMapList("save-packs")) {
            if (m.get("saves") instanceof Number s && m.get("credits") instanceof Number c) savePacks.add(new SavePack(s.intValue(), c.longValue()));
        }
        aliases.clear();
        ConfigurationSection al = y.getConfigurationSection("aliases");
        if (al != null) for (String k : al.getKeys(false)) aliases.put(k, al.getString(k));

        // v11: one list for every tool ("perks:"). Older files still have one list per tool.
        ConfigurationSection global = y.getConfigurationSection("perks");
        if (global != null) {
            List<Perk> list = new ArrayList<>();
            for (String id : global.getKeys(false)) {
                ConfigurationSection p = global.getConfigurationSection(id);
                if (p == null || byId.containsKey(id)) continue;
                Rarity rarity = rarities.getOrDefault(p.getString("rarity", "").toLowerCase(Locale.ROOT), rarities.values().iterator().next());
                Material icon = Material.matchMaterial(p.getString("icon", "NETHER_STAR"));
                Map<String, Double> effects = new LinkedHashMap<>(rarity.effects());
                effects.putAll(effects(p.getConfigurationSection("effects")));
                Perk perk = new Perk(id, p.getString("name", id), ToolMode.PICKAXE, rarity,
                        icon == null || !icon.isItem() ? Material.NETHER_STAR : icon, Collections.unmodifiableMap(effects));
                list.add(perk);
                byId.put(id, perk);
            }
            list.sort((a, b) -> Integer.compare(a.rarity().index(), b.rarity().index()));
            List<Perk> shared = Collections.unmodifiableList(list);
            for (ToolMode mode : ToolMode.values()) perks.put(mode, shared);
            return;
        }
        for (ToolMode mode : ToolMode.values()) {
            List<Perk> list = new ArrayList<>();
            ConfigurationSection section = y.getConfigurationSection(mode.key());
            if (section != null) {
                for (String id : section.getKeys(false)) {
                    ConfigurationSection p = section.getConfigurationSection(id);
                    if (p == null || byId.containsKey(id)) continue;
                    Rarity rarity = rarities.getOrDefault(p.getString("rarity", "").toLowerCase(Locale.ROOT), rarities.values().iterator().next());
                    Material icon = Material.matchMaterial(p.getString("icon", "NETHER_STAR"));
                    Map<String, Double> effects = new LinkedHashMap<>(rarity.effects());
                    effects.putAll(effects(p.getConfigurationSection("effects")));
                    Perk perk = new Perk(id, p.getString("name", id), mode, rarity,
                            icon == null || !icon.isItem() ? Material.NETHER_STAR : icon, Collections.unmodifiableMap(effects));
                    list.add(perk);
                    byId.put(id, perk);
                }
            }
            list.sort((a, b) -> Integer.compare(a.rarity().index(), b.rarity().index()));
            perks.put(mode, Collections.unmodifiableList(list));
        }
    }

    private static Map<String, Double> effects(ConfigurationSection eff) {
        Map<String, Double> out = new LinkedHashMap<>();
        if (eff != null) for (String k : eff.getKeys(false)) out.put(k.toUpperCase(Locale.ROOT), eff.getDouble(k));
        return Collections.unmodifiableMap(out);
    }

    private static double[] doubles(List<Double> list, double[] fallback) {
        if (list.size() != TIERS) return fallback;
        double[] out = new double[TIERS];
        for (int i = 0; i < TIERS; i++) out[i] = list.get(i);
        return out;
    }

    // ------------------------------------------------------------------ getters

    public List<Pack> packs() { return Collections.unmodifiableList(packs); }
    public List<Rarity> rarities() { return List.copyOf(rarities.values()); }
    public List<Perk> perks(ToolMode mode) { return perks.getOrDefault(mode, List.of()); }
    public double tierChance(int tier) { return tierChances[tier - 1] / sum(tierChances) * 100; }
    public double tierPower(int tier) { return tierPower[Math.max(1, Math.min(TIERS, tier)) - 1]; }

    /** % chance of this rarity for this tool. */
    public double rarityChance(ToolMode mode, Rarity rarity) {
        double total = 0, mine = 0;
        for (Rarity r : rarities.values()) {
            if (!hasRarity(mode, r)) continue;
            total += r.chance();
            if (r == rarity) mine = r.chance();
        }
        return total <= 0 ? 0 : mine / total * 100;
    }

    private boolean hasRarity(ToolMode mode, Rarity r) {
        for (Perk p : perks(mode)) if (p.rarity() == r) return true;
        return false;
    }

    private static double sum(double[] a) {
        double s = 0;
        for (double d : a) s += d;
        return s;
    }

    /** Parses "id:tier". */
    public Rolled parse(String key) {
        if (key == null) return null;
        int i = key.lastIndexOf(':');
        if (i < 0) return null;
        String id = key.substring(0, i);
        Perk perk = byId.get(id);
        if (perk == null && aliases.containsKey(id)) perk = byId.get(aliases.get(id));
        try {
            int tier = Integer.parseInt(key.substring(i + 1));
            return perk == null ? null : new Rolled(perk, Math.max(1, Math.min(TIERS, tier)));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 29A: perks are global, so this is the one shared perk whatever the tool. */
    public Rolled equipped(PlayerData data, ToolMode mode) {
        return shared(data);
    }

    /**
     * 29A: the player's one perk, which works on every tool. It is saved in the slot of the tool it was rolled on
     * and the other slots are cleared. Players from before 29A may still have one per tool: the best counts
     * until their next roll replaces it.
     */
    public Rolled shared(PlayerData data) {
        Rolled best = null;
        for (ToolMode mode : ToolMode.values()) {
            Rolled r = parse(data.equippedPerk(mode));
            if (r != null && score(r) > score(best)) best = r;
        }
        return best;
    }

    /** An effect of a rolled perk at its tier (0 if it doesn't have it). */
    public double value(Rolled r, String effect) {
        Double base = r.perk().effects().get(effect);
        if (base == null) return 0;
        double v = base * tierPower(r.tier());
        // whole-number effects (radius, extra fish) stay whole
        return effect.equals("RADIUS") || effect.equals("EXTRA_CATCH") ? Math.max(1, Math.round(v)) : v;
    }

    /** Lore lines for a rolled perk's effects. */
    public List<String> describe(Rolled r) {
        List<String> lines = new ArrayList<>();
        for (String effect : r.perk().effects().keySet()) {
            lines.add(effectLine(effect, "<white>+" + com.abyssalgens.util.Format.compact(value(r, effect))));
        }
        return lines;
    }

    /** Lore lines for what a perk gives from Tier I to Tier V. */
    public List<String> describe(Perk p) {
        List<String> lines = new ArrayList<>();
        for (String effect : p.effects().keySet()) {
            lines.add(effectLine(effect, "<white>+" + com.abyssalgens.util.Format.compact(value(new Rolled(p, 1), effect))
                    + " <dark_gray>to <white>" + com.abyssalgens.util.Format.compact(value(new Rolled(p, TIERS), effect))));
        }
        return lines;
    }

    private static String effectLine(String effect, String amount) {
        Reward reward = Reward.parse(effect);
        if (reward != null) return amount + "% " + reward.tag() + reward.displayName();
        return switch (effect) {
            case "ENCHANT_MULTI" -> amount + "% <aqua>Enchant Multi";
            case "PROC_CHANCE" -> amount + "% <gray>enchant proc chance";
            case "RADIUS" -> amount + " <gray>explosion / layer size";
            case "EXTRA_CATCH" -> amount + " <gray>fish every catch";
            case "LURE" -> amount + "% <gray>fish bite speed";
            default -> amount + " <gray>" + effect;
        };
    }

    /** "Legendary Tier 4 Tsunami Strike" style name. */
    public String display(Rolled r) {
        return r.perk().rarity().styled("<bold>" + r.perk().name() + "</bold>") + " " + tierTag(r.tier());
    }

    public static String tierTag(int tier) {
        String[] colors = {"#B0BEC5", "#69F0AE", "#40C4FF", "#E040FB", "#FFD740"};
        return "<" + colors[tier - 1] + ">" + "★".repeat(tier) + "<dark_gray>" + "★".repeat(TIERS - tier);
    }

    /** A rough power score to compare two perks (rarity first, then tier). */
    public double score(Rolled r) {
        return r == null ? -1 : r.perk().rarity().index() * 10 + r.tier();
    }

    // ------------------------------------------------------------------ rolling

    // ------------------------------------------------------------------ pity + confirmations

    public int pityRolls() { return pityRolls; }

    /** The rarity pity guarantees (or null if pity is off). */
    public Rarity pityRarity() {
        return pityRolls <= 0 ? null : rarities.get(pityRarity);
    }

    /** Whether the next roll is guaranteed pity rarity or better. */
    public boolean pityReady(PlayerData data) {
        return pityRarity() != null && data.perkPity() + 1 >= pityRolls;
    }

    /** Whether the player wants to be asked before a roll replaces a perk of this rarity. */
    public boolean confirms(PlayerData data, Rarity rarity) {
        java.util.Set<String> set = data.perkConfirm();
        return (set == null ? defaultConfirm : set).contains(rarity.id());
    }

    public void toggleConfirm(PlayerData data, Rarity rarity) {
        java.util.Set<String> set = new java.util.HashSet<>(data.perkConfirm() == null ? defaultConfirm : data.perkConfirm());
        if (!set.remove(rarity.id())) set.add(rarity.id());
        data.perkConfirm(set);
    }

    /** Chance of one exact perk (its rarity's chance split over the perks of that rarity). */
    public double perkChance(Perk perk) {
        int same = 0;
        for (Perk p : perks(perk.mode())) if (p.rarity() == perk.rarity()) same++;
        return same == 0 ? 0 : rarityChance(perk.mode(), perk.rarity()) / same;
    }

    /** Dye in the rarity's colour (from its glass pane), for menus. */
    public static Material dye(Rarity rarity) {
        Material m = Material.matchMaterial(rarity.pane().name().replace("_STAINED_GLASS_PANE", "_DYE"));
        return m == null ? Material.WHITE_DYE : m;
    }

    /**
     * Uses one Perk Ticket: rolls, counts it for pity, and equips the perk at once.
     * Returns null if the player has no ticket.
     */
    public Rolled useTicket(PlayerData data, ToolMode mode) {
        if (data.perkRolls() <= 0 || perks(mode).isEmpty()) return null;
        Rolled saved = saved(data);
        if (saved != null && data.perkSaves() <= 0) return null; // a locked perk: every roll also needs a Save Perk
        Rarity pity = pityRarity();
        boolean guaranteed = pityReady(data);
        Rolled r = roll(mode, guaranteed && pity != null ? pity.index() : 0);
        data.perkRolls(data.perkRolls() - 1);
        data.perkTotalRolls(data.perkTotalRolls() + 1);
        if (pity != null && r.perk().rarity().index() >= pity.index()) data.perkPity(0);
        else data.perkPity(data.perkPity() + 1);
        if (saved != null) {
            // Save Perks: keep whichever is better; a better roll becomes the new locked perk
            data.perkSaves(data.perkSaves() - 1);
            if (score(r) > score(saved)) {
                data.savedPerk(r.key());
                equip(data, mode, r);
            } else {
                equip(data, mode, saved);
            }
            return r;
        }
        equip(data, mode, r);
        return r;
    }

    // ------------------------------------------------------------------ Save Perks

    public List<SavePack> savePacks() { return Collections.unmodifiableList(savePacks); }

    /** The locked perk, or null. */
    public Rolled saved(PlayerData data) {
        Rolled r = parse(data.savedPerk());
        if (r == null && data.savedPerk() != null) data.savedPerk(null); // a perk that no longer exists
        return r;
    }

    /** Why the player can't roll right now (null = they can). */
    public String rollBlocked(PlayerData data) {
        if (data.perkRolls() <= 0) return "<red>You have no Perk Tickets. Buy some below.";
        if (saved(data) != null && data.perkSaves() <= 0)
            return "<red>Your perk is locked: every roll also needs a <white>Save Perk<red>. Buy some, or right-click the lock to unlock your perk.";
        return null;
    }

    /** Uses 1 Save Perk to lock the current perk. False if there's nothing to lock, it's already locked, or no Save Perk. */
    public boolean lock(PlayerData data) {
        Rolled current = shared(data);
        if (current == null || saved(data) != null || data.perkSaves() <= 0) return false;
        data.perkSaves(data.perkSaves() - 1);
        data.savedPerk(current.key());
        return true;
    }

    /** Unlocks the locked perk (free). Your current perk stays. */
    public void unlock(PlayerData data) {
        data.savedPerk(null);
    }

    public boolean buySaves(PlayerData data, SavePack pack) {
        if (!data.take(Currency.CREDITS, pack.credits())) return false;
        data.perkSaves(data.perkSaves() + pack.saves());
        return true;
    }

    public Rolled roll(ToolMode mode) {
        return roll(mode, 0);
    }

    /** Rolls a perk of at least this rarity index. */
    public Rolled roll(ToolMode mode, int minRarity) {
        List<Perk> list = perks(mode);
        if (list.isEmpty()) return null;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // rarity
        double total = 0;
        for (Rarity r : rarities.values()) if (hasRarity(mode, r) && r.index() >= minRarity) total += r.chance();
        if (total <= 0) return roll(mode, 0);
        double pick = random.nextDouble() * total;
        Rarity rarity = null;
        for (Rarity r : rarities.values()) {
            if (!hasRarity(mode, r) || r.index() < minRarity) continue;
            pick -= r.chance();
            if (pick < 0) { rarity = r; break; }
        }
        if (rarity == null) rarity = list.get(0).rarity();
        List<Perk> pool = new ArrayList<>();
        for (Perk p : list) if (p.rarity() == rarity) pool.add(p);
        Perk perk = pool.get(random.nextInt(pool.size()));
        // tier
        double t = random.nextDouble() * sum(tierChances);
        int tier = 1;
        for (int i = 0; i < TIERS; i++) {
            t -= tierChances[i];
            if (t < 0) { tier = i + 1; break; }
        }
        return new Rolled(perk, tier);
    }

    /** A random perk for the spinning animation (not a real roll). */
    public Rolled randomShown(ToolMode mode) {
        List<Perk> list = perks(mode);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new Rolled(list.get(random.nextInt(list.size())), 1 + random.nextInt(TIERS));
    }

    public boolean buyPack(PlayerData data, Pack pack) {
        if (!data.take(Currency.CREDITS, pack.credits())) return false;
        data.perkRolls(data.perkRolls() + pack.rolls());
        return true;
    }

    // ------------------------------------------------------------------ 30A: Roll Max

    /** What a Roll Max did: rolls made (= tickets used), the target hit (or null) and the last roll. */
    public record MaxResult(int rolls, Rolled hit, Rolled last, boolean alreadyHad) {}

    /** Each player's Roll Max targets per tool ("perkId:tier"), kept until the server restarts. */
    private final Map<java.util.UUID, Map<ToolMode, java.util.Set<String>>> maxTargets = new java.util.HashMap<>();

    /** The player's Roll Max targets for this tool (editable). Default: the best rarity's perks at Tier IV and V. */
    public java.util.Set<String> maxTargets(java.util.UUID player, ToolMode mode) {
        return maxTargets.computeIfAbsent(player, id -> new EnumMap<>(ToolMode.class))
                .computeIfAbsent(mode, m -> new java.util.LinkedHashSet<>(defaultMaxTargets(m)));
    }

    public java.util.Set<String> defaultMaxTargets(ToolMode mode) {
        java.util.Set<String> out = new java.util.LinkedHashSet<>();
        for (Perk p : perks(mode)) {
            if (!isTopRarity(p.rarity())) continue;
            out.add(p.id() + ":4");
            out.add(p.id() + ":5");
        }
        return out;
    }

    /**
     * Whether this rolled perk is one of the targets. Perks with the same name count as the same perk, so a
     * Heart of the Ocean V rolled on the hoe matches a pickaxe Heart of the Ocean V target (perks are global).
     */
    public boolean matches(Rolled r, java.util.Set<String> targets) {
        if (r == null) return false;
        for (String key : targets) {
            Rolled t = parse(key);
            if (t != null && t.tier() == r.tier() && t.perk().name().equalsIgnoreCase(r.perk().name())) return true;
        }
        return false;
    }

    /** % chance one roll on this tool lands on any of the targets. */
    public double maxChance(ToolMode mode, java.util.Set<String> targets) {
        double sum = 0;
        for (String key : targets) {
            Rolled t = parse(key);
            if (t != null && perks(mode).contains(t.perk())) sum += perkChance(t.perk()) / 100.0 * tierChance(t.tier()) / 100.0;
        }
        return Math.min(1, sum) * 100;
    }

    /**
     * Rolls with Perk Tickets (normal odds and Pity Luck, each roll equipped like a normal roll) until a target is
     * rolled or the tickets run out. Spends nothing if the equipped perk already matches. Null if there are no targets.
     */
    public MaxResult rollMax(PlayerData data, ToolMode mode, java.util.Set<String> targets) {
        if (targets.isEmpty()) return null;
        Rolled current = shared(data);
        if (matches(current, targets)) return new MaxResult(0, current, current, true);
        int rolls = 0;
        Rolled last = null;
        while (data.perkRolls() > 0) {
            Rolled r = useTicket(data, mode);
            if (r == null) break;
            rolls++;
            last = r;
            if (matches(r, targets)) return new MaxResult(rolls, r, r, false);
        }
        return new MaxResult(rolls, null, last, false);
    }

    /** 29A: equipping replaces the one shared perk (the other tools' slots are cleared). */
    public void equip(PlayerData data, ToolMode mode, Rolled r) {
        for (ToolMode m : ToolMode.values()) data.equipPerk(m, null);
        data.equipPerk(mode, r == null ? null : r.key());
    }
}
