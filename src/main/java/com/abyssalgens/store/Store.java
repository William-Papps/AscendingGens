package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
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

/**
 * store.yml: credit packs (sold for real money on the external store), the 6 ranks and the gamepasses
 * (both bought with Credits). Ranks and gamepasses register as multiplier sources.
 */
public final class Store {

    /** Frames in one loop of the animated rank colours. */
    public static final int FRAMES = 24;

    public record Pack(String price, long credits, long bonus, Material icon) {
        public long total() { return credits + bonus; }
    }

    public record Rank(String id, int index, String name, List<String> colors, Material icon, long price,
                       Map<Reward, Double> multis, List<Component> frames) {
        public double multi(Reward r) { return multis.getOrDefault(r, 1.0); }
        /** Chat colour: the first gradient colour. */
        public String chatColor() { return colors.get(0); }
        /** The rank name in a static gradient (for menus and messages). */
        public String styled() {
            return "<gradient:" + String.join(":", colors) + "><bold>" + name + "</bold></gradient>";
        }
    }

    /** A staff rank (staff.yml): looks only, shown instead of the store rank. */
    public record StaffRank(String id, int index, String name, String symbol, List<String> colors, boolean chat,
                            List<Component> frames) {
        public String styled() {
            return "<gradient:" + String.join(":", colors) + "><bold>" + name + "</bold></gradient>";
        }
    }

    public record Gamepass(String id, String name, Material icon, long price, boolean petSlot,
                           Map<Reward, Double> multis, String description) {
        public double multi(Reward r) { return multis.getOrDefault(r, 1.0); }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private YamlConfiguration yaml = new YamlConfiguration();
    private final List<Pack> packs = new ArrayList<>();
    private final Map<String, Rank> ranks = new LinkedHashMap<>();
    private final Map<String, Gamepass> passes = new LinkedHashMap<>();
    private final Map<String, StaffRank> staff = new LinkedHashMap<>();
    private final ConfigFile staffFile;
    private String tagFormat = "<bold>[<symbol> <n>]</bold>";
    /** staff rank id + ":" + style id -> the tag frames in that style. */
    private final Map<String, List<Component>> styleFrames = new java.util.HashMap<>();

    private final RankPerks perks;

    /** Rank perks besides the multis (warps, pet slots, storage, Gen Slots, rank commands). */
    public RankPerks perks() { return perks; }

    public Store(AbyssalGens plugin) {
        this.plugin = plugin;
        this.perks = new RankPerks(plugin);
        this.file = new ConfigFile(plugin, "store.yml");
        this.staffFile = new ConfigFile(plugin, "staff.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Rank"; }
            @Override public double get(PlayerData data, Reward reward) {
                Rank rank = rank(data);
                return rank == null ? 1 : rank.multi(reward);
            }
        });
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Gamepasses"; }
            @Override public double get(PlayerData data, Reward reward) {
                if (additive) {
                    // economy overhaul (store.yml multi-stacking: ADD): rank and gamepass bonuses ADD inside the store
                    // family (x3 rank + 2x pass = x4, not x6). The family still multiplies with every other source.
                    Rank rank = rank(data);
                    double r = rank == null ? 1 : rank.multi(reward);
                    double bonus = 0;
                    for (String id : data.gamepasses()) {
                        Gamepass g = passes.get(id);
                        if (g != null) bonus += g.multi(reward) - 1;
                    }
                    return r <= 0 ? 1 : (r + bonus) / r;
                }
                double m = 1;
                for (String id : data.gamepasses()) {
                    Gamepass g = passes.get(id);
                    if (g != null) m *= g.multi(reward);
                }
                return m;
            }
        });
    }

    /** Economy overhaul: store.yml multi-stacking ADD (rank + passes add up) or MULTIPLY (the old way). */
    private boolean additive = true;

    /** 2026-12-13: the rank multipliers existing store.yml files get once (money, tokens, pearls and xp). */
    static final Map<String, Double> RANK_MULTIS = new LinkedHashMap<>();
    static {
        RANK_MULTIS.put("disciple", 1.10);
        RANK_MULTIS.put("adept", 1.25);
        RANK_MULTIS.put("elder", 1.40);
        RANK_MULTIS.put("sage", 1.55);
        RANK_MULTIS.put("saint", 1.75);
        RANK_MULTIS.put("emperor", 2.00);
    }
    /** Gamepasses taken out of the store on 2026-12-13: a gamepass never boosts a currency. */
    static final List<String> RETIRED_PASSES = List.of("double_money", "double_tokens", "pearl_boost");
    /** store.yml retired-gamepasses: id -> the Credits its owners get back. */
    private final Map<String, Long> retired = new LinkedHashMap<>();

    /**
     * Gives back the Credits of every retired gamepass this player owns and takes the pass away (once: the pass is
     * gone afterwards). Returns the Credits refunded (0 = nothing to do). A pass that is still sold is never touched.
     */
    public long refundRetired(PlayerData data) {
        if (data == null || retired.isEmpty()) return 0;
        long total = 0;
        for (String id : List.copyOf(data.gamepasses())) {
            Long credits = retired.get(id);
            if (credits == null || passes.containsKey(id)) continue;
            data.removeGamepass(id);
            data.add(Currency.CREDITS, credits);
            total += credits;
            plugin.getLogger().info("Refunded " + credits + " Credits to " + data.name() + " for the retired gamepass " + id + ".");
        }
        if (total > 0) {
            syncPetSlot(data);
            plugin.multipliers().invalidate(data);
        }
        return total;
    }

    public void load() {
        packs.clear();
        ranks.clear();
        rankGroups.clear();
        passes.clear();
        yaml = file.loadVersioned();
        additive = !"MULTIPLY".equalsIgnoreCase(yaml.getString("multi-stacking", "ADD"));

        for (Map<?, ?> m : yaml.getMapList("credit-packs")) {
            Material icon = Material.matchMaterial(String.valueOf(m.get("icon")));
            packs.add(new Pack(String.valueOf(m.get("price")), num(m.get("credits")), num(m.get("bonus")),
                    icon == null ? Material.GOLD_NUGGET : icon));
        }

        ConfigurationSection rs = yaml.getConfigurationSection("ranks");
        // XP multis by rank, added to existing store.yml files once: top rank x2, then 0.2 less per rank down (min x1)
        if (rs != null && !yaml.getBoolean("patches.rank-xp", false)) {
            List<String> ids = new ArrayList<>(rs.getKeys(false));
            for (int i = 0; i < ids.size(); i++) {
                int fromTop = ids.size() - 1 - i;
                double xp = Math.max(1.0, Math.round((2.0 - 0.2 * fromTop) * 100) / 100.0);
                rs.set(ids.get(i) + ".xp", xp);
            }
            yaml.set("patches.rank-xp", true);
            file.save();
        }
        // Phase 21: the server TPS and MSPT on the tab footer, added to existing store.yml files once
        if (!yaml.getBoolean("patches.tab-tps", false)) {
            String footer = yaml.getString("tab.footer", "");
            if (!footer.contains("<tps>")) {
                String line = "<gray>TPS: <tps> <dark_gray>• <gray>MSPT: <mspt>";
                footer = footer.startsWith("<newline>") ? "<newline>" + line + footer : line + "<newline>" + footer;
                yaml.set("tab.footer", footer);
            }
            yaml.set("patches.tab-tps", true);
            file.save();
        }
        // the tab name shows the LuckPerms prefix exactly as set (%luckperms_prefix%) instead of <rank>, changed once
        if (!yaml.getBoolean("patches.tab-luckperms-prefix", false)) {
            String name = yaml.getString("tab.name");
            if (name != null && name.contains("<rank>")) yaml.set("tab.name", name.replace("<rank>", "%luckperms_prefix%"));
            yaml.set("patches.tab-luckperms-prefix", true);
            file.save();
        }
        // the real webstore link, set once in files that still have the old placeholder (a link the owner set is kept)
        if (!yaml.getBoolean("patches.store-url-tebex", false)) {
            String url = yaml.getString("store-url", "");
            if (url.isBlank() || url.contains("YOUR-STORE-LINK")) yaml.set("store-url", "https://ascendinggens.tebex.io/");
            yaml.set("patches.store-url-tebex", true);
            file.save();
        }
        // 30C: new gamepass prices, set once in existing store.yml files (keeps the rest of the file, e.g. store-url)
        if (!yaml.getBoolean("patches.prices-30c", false)) {
            Map<String, Integer> prices = Map.of("double_money", 1000, "double_tokens", 1000, "pearl_boost", 1000, "ring_slot", 500);
            for (Map.Entry<String, Integer> e : prices.entrySet()) {
                if (yaml.isConfigurationSection("gamepasses." + e.getKey())) yaml.set("gamepasses." + e.getKey() + ".price", e.getValue());
            }
            yaml.set("patches.prices-30c", true);
            file.save();
        }
        // 2026-12-13: ranks top out at x2 (Disciple x1.1 ... Emperor x2) and no gamepass boosts a currency:
        // the 2x Money, 2x Tokens and +50% Pearls passes leave the store. Set once in existing files; owners are refunded on join.
        if (!yaml.getBoolean("patches.rank-multis-2x", false)) {
            if (rs != null) {
                for (Map.Entry<String, Double> e : RANK_MULTIS.entrySet()) {
                    if (!rs.isConfigurationSection(e.getKey())) continue;
                    for (String k : List.of("money", "tokens", "pearls", "xp")) rs.set(e.getKey() + "." + k, e.getValue());
                }
            }
            for (String id : RETIRED_PASSES) {
                String path = "gamepasses." + id;
                if (!yaml.isConfigurationSection(path)) continue;
                yaml.set("retired-gamepasses." + id, yaml.getLong(path + ".price", 1000));
                yaml.set(path, null);
            }
            yaml.set("patches.rank-multis-2x", true);
            file.save();
            plugin.getLogger().info("store.yml: rank multipliers set to x1.1..x2 and the 2x Money / 2x Tokens / +50% Pearls gamepasses "
                    + "removed (owners are refunded in Celestial Jade on join).");
        }
        retired.clear();
        ConfigurationSection rg = yaml.getConfigurationSection("retired-gamepasses");
        if (rg != null) for (String id : rg.getKeys(false)) retired.put(id.toLowerCase(Locale.ROOT), Math.max(0, rg.getLong(id)));
        // (once) undo the short-lived "/fly for everyone": take fly back out of default-perks.commands on servers that got it
        if (yaml.getBoolean("patches.fly-for-all", false) && !yaml.getBoolean("patches.fly-for-all-undone", false)) {
            List<String> cmds = new ArrayList<>(yaml.getStringList("default-perks.commands"));
            cmds.remove("fly");
            yaml.set("default-perks.commands", cmds);
            yaml.set("patches.fly-for-all-undone", true);
            file.save();
        }
        if (rs != null) {
            for (String id : rs.getKeys(false)) {
                ConfigurationSection r = rs.getConfigurationSection(id);
                if (r == null) continue;
                List<String> colors = new ArrayList<>(r.getStringList("colors"));
                if (colors.isEmpty()) colors.add("#5EE6B0");
                if (colors.size() == 1) colors.add(colors.get(0));
                String name = r.getString("name", id);
                String group = r.getString("group");
                if (group != null && !group.isBlank()) rankGroups.put(id.toLowerCase(Locale.ROOT), group.trim().toLowerCase(Locale.ROOT));
                ranks.put(id.toLowerCase(Locale.ROOT), new Rank(id.toLowerCase(Locale.ROOT), ranks.size(), name,
                        Collections.unmodifiableList(colors), material(r.getString("icon"), Material.NAME_TAG),
                        r.getLong("price"), multis(r), frames(name, colors)));
            }
        }
        // rank perks (warps, pet slots and storage, ring storage, Gen Slots, /fly ...), added to existing files once
        if (RankPerks.patch(yaml)) file.save();
        perks.load(yaml);

        // 16B: the 9x Egg Hatch gamepass is added to existing store.yml files once (the file isn't replaced)
        if (!yaml.contains("gamepasses." + HATCH_9X, true)) {
            String base = "gamepasses." + HATCH_9X + ".";
            yaml.set(base + "name", "9x Egg Hatch");
            yaml.set(base + "icon", "SNIFFER_EGG");
            yaml.set(base + "price", 3000);
            yaml.set(base + "description", "Hatch 9 eggs at once. Free with the 2nd-best rank and up.");
            file.save();
        }
        // 25B: the Extra Ring Slot gamepass, added to existing store.yml files once
        if (!yaml.contains("gamepasses." + com.abyssalgens.ring.Rings.GAMEPASS, true)) {
            String base = "gamepasses." + com.abyssalgens.ring.Rings.GAMEPASS + ".";
            yaml.set(base + "name", "Extra Ring Slot");
            yaml.set(base + "icon", "GOLD_NUGGET");
            yaml.set(base + "price", 2000);
            yaml.set(base + "description", "Unlocks your 5th ring slot (/rings).");
            file.save();
        }
        ConfigurationSection gs = yaml.getConfigurationSection("gamepasses");
        if (gs != null) {
            for (String id : gs.getKeys(false)) {
                ConfigurationSection g = gs.getConfigurationSection(id);
                if (g == null) continue;
                passes.put(id.toLowerCase(Locale.ROOT), new Gamepass(id.toLowerCase(Locale.ROOT), g.getString("name", id),
                        material(g.getString("icon"), Material.PAPER), g.getLong("price"), g.getBoolean("pet-slot"),
                        multis(g), g.getString("description", "")));
            }
        }
        // Phase 10B: staff ranks
        staff.clear();
        staffGroups.clear();
        lpStaff.clear();
        YamlConfiguration sy = staffFile.loadVersioned();
        tagFormat = sy.getString("tag-format", "<bold>[<symbol> <n>]</bold>");
        styleFrames.clear();
        plainTags.clear();
        ConfigurationSection ss = sy.getConfigurationSection("ranks");
        if (ss != null) {
            for (String id : ss.getKeys(false)) {
                ConfigurationSection r = ss.getConfigurationSection(id);
                if (r == null) continue;
                List<String> colors = new ArrayList<>(r.getStringList("colors"));
                if (colors.isEmpty()) colors.add("#FFFFFF");
                if (colors.size() == 1) colors.add(colors.get(0));
                String key = id.toLowerCase(Locale.ROOT);
                String name = r.getString("name", id.toUpperCase(Locale.ROOT));
                String symbol = r.getString("symbol", "✦");
                String group = r.getString("group");
                if (group != null && !group.isBlank()) staffGroups.put(key, group.trim().toLowerCase(Locale.ROOT));
                staff.put(key, new StaffRank(key, staff.size(), name, symbol, Collections.unmodifiableList(colors),
                        r.getBoolean("chat", true), staffFrames(tagFormat, name, symbol, colors)));
            }
        }
        // the pet slot gamepass drives the store pet slot
        for (PlayerData data : plugin.data().loaded()) syncPetSlot(data);
        // 38: store ranks are LuckPerms groups; keep the plugin's copy in step with LuckPerms
        if (luckPermsRanks()) {
            List<String> groups = new ArrayList<>();
            for (Rank r : ranks.values()) groups.add(groupOf(r));
            plugin.ranks().ensureGroups(groups);
        }
        if (rankTask != null) rankTask.cancel();
        rankTask = org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, this::syncRanks, 40L, 40L);
    }

    // ------------------------------------------------------------------ 38: store ranks in LuckPerms

    private final Map<String, String> rankGroups = new java.util.concurrent.ConcurrentHashMap<>();
    /** Players whose LuckPerms groups are being written right now (don't read them back half-done). */
    private final java.util.Set<java.util.UUID> rankWrites = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private org.bukkit.scheduler.BukkitTask rankTask;

    /** True when LuckPerms is installed: it holds the store ranks. Without it the plugin keeps them itself. */
    public boolean luckPermsRanks() {
        return plugin.ranks() != null && plugin.ranks().managesGroups();
    }

    /** The LuckPerms group of a store rank (store.yml ranks.<id>.group, default the rank id). */
    public String groupOf(Rank r) { return rankGroups.getOrDefault(r.id(), r.id()); }

    private Rank rankOfGroup(String group) {
        for (Rank r : ranks.values()) if (groupOf(r).equalsIgnoreCase(group)) return r;
        return null;
    }

    private List<String> allRankGroups() {
        List<String> out = new ArrayList<>();
        for (Rank r : ranks.values()) out.add(groupOf(r));
        return out;
    }

    /** Every 2 s: moves new players' ranks into LuckPerms once, then copies LuckPerms' store ranks into the plugin. */
    private void syncRanks() {
        if (!luckPermsRanks()) return;
        for (org.bukkit.entity.Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(p.getUniqueId());
            if (data == null || rankWrites.contains(p.getUniqueId())) continue;
            if (!data.ranksInLuckPerms()) migrateRanks(data);
            else syncRanks(p, data);
        }
    }

    /** Copies the online player's store ranks from LuckPerms into their plugin data (used for multis and offline). */
    private void syncRanks(org.bukkit.entity.Player p, PlayerData data) {
        com.abyssalgens.rank.RankProvider.Groups g = plugin.ranks().groups(p);
        if (g == null) return;
        Rank best = null;
        for (String group : g.permanent()) {
            Rank r = rankOfGroup(group);
            if (r != null && (best == null || r.index() > best.index())) best = r;
        }
        Map<String, Long> temp = new java.util.HashMap<>();
        for (Map.Entry<String, Long> e : g.temporary().entrySet()) {
            Rank r = rankOfGroup(e.getKey());
            if (r != null) temp.merge(r.id(), e.getValue(), Math::max);
        }
        String id = best == null ? null : best.id();
        boolean changed = !java.util.Objects.equals(id, data.rank()) || !temp.equals(data.tempRanks());
        if (!changed) return;
        Rank before = rank(data);
        data.rank(id);
        data.replaceTempRanks(temp);
        plugin.multipliers().invalidate(data);
        Rank after = rank(data);
        if (before != after) {
            Text.send(plugin, p, after == null ? "<gray>You no longer have a store rank."
                    : "<gray>Your rank is now " + after.styled() + "<gray>.");
        }
    }

    /** First time we see this player since 38: put their plugin-saved ranks into LuckPerms (adds only). */
    private void migrateRanks(PlayerData data) {
        java.util.UUID id = data.uuid();
        Rank perm = rank(data.rank());
        Map<String, Long> temp = new java.util.HashMap<>();
        for (Map.Entry<String, Long> e : data.tempRanks().entrySet()) {
            Rank r = rank(e.getKey());
            if (r != null) temp.put(groupOf(r), e.getValue());
        }
        rankWrites.add(id);
        plugin.ranks().migrate(id, perm == null ? null : groupOf(perm), temp).whenComplete((ok, err) ->
                org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
                    rankWrites.remove(id);
                    if (err != null) {
                        plugin.getLogger().warning("Couldn't move the store rank of " + id + " into LuckPerms: " + err.getMessage());
                        return;
                    }
                    data.ranksInLuckPerms(true);
                    if (perm != null || !temp.isEmpty()) {
                        plugin.getLogger().info("Moved the store rank of " + id + " into LuckPerms"
                                + (perm != null ? " (" + groupOf(perm) + ")" : "") + (temp.isEmpty() ? "" : " + " + temp.keySet() + " (timed)"));
                    }
                }));
    }

    /** Runs a LuckPerms write for this player, pausing the read-back until it's done. */
    private void write(java.util.UUID id, java.util.concurrent.CompletableFuture<Void> job) {
        rankWrites.add(id);
        job.whenComplete((ok, err) -> org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
            rankWrites.remove(id);
            if (err != null) plugin.getLogger().warning("LuckPerms couldn't save a store rank for " + id + ": " + err.getMessage());
        }));
    }

    /** Crates: a store rank for a while (added onto any time left). LuckPerms gets a temporary group. */
    public void addTempRank(PlayerData data, Rank rank, long millis) {
        data.addTempRank(rank.id(), millis);
        plugin.multipliers().invalidate(data);
        if (luckPermsRanks() && data.ranksInLuckPerms()) write(data.uuid(), plugin.ranks().addTemporary(data.uuid(), groupOf(rank), millis));
    }

    private static long num(Object o) {
        return o instanceof Number n ? n.longValue() : 0;
    }

    private static Material material(String name, Material fallback) {
        Material m = name == null ? null : Material.matchMaterial(name);
        return m == null || !m.isItem() ? fallback : m;
    }

    private static Map<Reward, Double> multis(ConfigurationSection s) {
        Map<Reward, Double> map = new EnumMap<>(Reward.class);
        for (Reward r : new Reward[]{Reward.MONEY, Reward.TOKENS, Reward.PEARLS, Reward.XP, Reward.SHARDS}) {
            String key = r.name().toLowerCase(Locale.ROOT);
            if (s.contains(key)) map.put(r, Math.max(0, s.getDouble(key)));
        }
        return Collections.unmodifiableMap(map);
    }

    /** Pre-renders the sliding gradient of a rank tag. */
    private static List<Component> frames(String name, List<String> colors) {
        List<String> loop = new ArrayList<>(colors);
        loop.add(colors.get(0)); // seamless loop
        String gradient = String.join(":", loop);
        List<Component> out = new ArrayList<>(FRAMES);
        for (int i = 0; i < FRAMES; i++) {
            double phase = -1.0 + 2.0 * i / FRAMES;
            out.add(Text.parse("<gradient:" + gradient + ":" + String.format(Locale.ROOT, "%.3f", phase) + "><bold>[<n>]</bold></gradient>",
                    Text.ph("n", name.toUpperCase(Locale.ROOT))));
        }
        return Collections.unmodifiableList(out);
    }

    private static List<Component> staffFrames(String format, String name, String symbol, List<String> colors) {
        List<Component> out = new ArrayList<>(FRAMES);
        for (int i = 0; i < FRAMES; i++) {
            out.add(Text.parse(gradient(colors, i, format), Text.ph("n", name), Text.ph("symbol", symbol)));
        }
        return Collections.unmodifiableList(out);
    }

    /** MiniMessage for `inner` in a gradient over these colours that slides with the frame (loops seamlessly). */
    public static String gradient(List<String> colors, int frame, String inner) {
        List<String> loop = new ArrayList<>(colors);
        loop.add(colors.get(0));
        double phase = -1.0 + 2.0 * Math.floorMod(frame, FRAMES) / FRAMES;
        return "<gradient:" + String.join(":", loop) + ":" + String.format(Locale.ROOT, "%.3f", phase) + ">" + inner + "</gradient>";
    }

    // ------------------------------------------------------------------ staff

    /**
     * 17B: the console, or the LuckPerms node abyssalgens.admin (ops have it unless LuckPerms sets it false). A staff
     * rank alone doesn't make anyone an admin.
     */
    public boolean isAdmin(org.bukkit.command.CommandSender sender) {
        if (!(sender instanceof org.bukkit.entity.Player p)) return true;
        return p.hasPermission("abyssalgens.admin");
    }

    /** 18A/18C: the cosmetic set this player wears (replaces the old /prefix styles), or null. */
    private com.abyssalgens.cosmetic.Cosmetic style(PlayerData data) {
        var cosmetics = plugin.cosmetics();
        return cosmetics == null ? null : cosmetics.equipped(data);
    }

    public List<StaffRank> staffRanks() { return List.copyOf(staff.values()); }
    public StaffRank staffRank(String id) { return id == null ? null : staff.get(id.toLowerCase(Locale.ROOT)); }
    /**
     * 34: the staff rank comes from LuckPerms. An online player has the highest staff rank whose LuckPerms group
     * they're in (staff.yml rank id, or its {@code group:}). Offline players use the rank last seen from LuckPerms,
     * which is saved in their player file (staff-rank).
     */
    public StaffRank staffRank(PlayerData data) {
        if (data == null) return null;
        org.bukkit.entity.Player p = org.bukkit.Bukkit.getPlayer(data.uuid());
        return staffRank(p == null ? data.staffRank() : luckPermsStaff(p, data));
    }

    private record CachedStaff(String id, long at) {}
    private final Map<java.util.UUID, CachedStaff> lpStaff = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<String, String> staffGroups = new java.util.concurrent.ConcurrentHashMap<>();

    /** The LuckPerms group behind a staff rank (staff.yml ranks.<id>.group, default the id). */
    public String staffGroup(StaffRank r) { return staffGroups.getOrDefault(r.id(), r.id()); }

    private String luckPermsStaff(org.bukkit.entity.Player p, PlayerData data) {
        long now = System.currentTimeMillis();
        CachedStaff c = lpStaff.get(p.getUniqueId());
        if (c == null || now - c.at() > 2000) {
            String best = null;
            for (StaffRank r : staff.values()) { // lowest first, so the highest group wins
                String node = "group." + staffGroup(r);
                // isPermissionSet: ops get every unknown permission, but that doesn't make them staff
                if (p.isPermissionSet(node) && p.hasPermission(node)) best = r.id();
            }
            c = new CachedStaff(best, now);
            lpStaff.put(p.getUniqueId(), c);
        }
        // remember it for when they're offline (punish checks, profiles)
        if (!java.util.Objects.equals(c.id(), data.staffRank()) && org.bukkit.Bukkit.isPrimaryThread()) data.staffRank(c.id());
        return c.id();
    }

    /** Forget a player's cached LuckPerms staff rank (on quit, or after their groups changed). */
    public void forgetStaff(java.util.UUID id) { lpStaff.remove(id); }

    /** 34: the player's LuckPerms prefix as the rank tag, or null when they have none. */
    public Component luckPermsTag(org.bukkit.entity.Player p) {
        return plugin.ranks() == null ? null : plugin.ranks().prefix(p);
    }

    /**
     * 35: the LuckPerms prefix as shown at frame t. A worn cosmetic set repaints its letters in the set's own
     * animated colours and style (the text stays the LuckPerms one); with no set it keeps the LuckPerms colours.
     * Null when the player has no LuckPerms prefix.
     */
    public Component luckPermsTag(org.bukkit.entity.Player p, PlayerData data, int t) {
        Component lp = luckPermsTag(p);
        if (lp == null) return null;
        com.abyssalgens.cosmetic.Cosmetic set = plugin.getConfig().getBoolean("rank-display.cosmetics-recolor", true) ? style(data) : null;
        if (set == null) {
            // 36: animated like the old rank tags (own colours, white shine sweeping through)
            return plugin.getConfig().getBoolean("rank-display.animate", true) ? com.abyssalgens.cosmetic.SetFx.shineOwn(lp, t) : lp;
        }
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(lp).strip();
        if (plain.isEmpty()) return lp;
        return com.abyssalgens.cosmetic.SetFx.paint(com.abyssalgens.cosmetic.SetFx.theme(set), set.colors(), plain, t, bold(lp));
    }

    private static boolean bold(Component c) {
        if (c.decoration(net.kyori.adventure.text.format.TextDecoration.BOLD) == net.kyori.adventure.text.format.TextDecoration.State.TRUE) return true;
        for (Component k : c.children()) if (bold(k)) return true;
        return false;
    }

    /** 34: with no LuckPerms prefix, show the plugin's own tag (store or staff rank) instead of nothing. */
    public boolean pluginTagFallback() {
        return plugin.getConfig().getBoolean("rank-display.plugin-tag-fallback", true);
    }

    /** The colours that style this player (staff first, then store rank), or null for no rank. */
    public List<String> colors(PlayerData data) {
        var style = style(data);
        if (style != null) return style.colors();
        StaffRank s = staffRank(data);
        if (s != null) return s.colors();
        Rank r = rank(data);
        return r == null ? null : r.colors();
    }

    public boolean hasDisplayRank(PlayerData data) {
        return colors(data) != null;
    }

    /** `inner` in the player's animated rank colours, or in `fallback` (a hex colour) with no rank. */
    public String styled(PlayerData data, int frame, String inner, String fallback) {
        List<String> colors = colors(data);
        if (colors == null) return "<" + fallback + ">" + inner + "</" + fallback + ">";
        return gradient(colors, frame, inner);
    }

    // ------------------------------------------------------------------ getters

    public YamlConfiguration yaml() { return yaml; }
    public String storeUrl() { return yaml.getString("store-url", ""); }
    public List<Pack> packs() { return Collections.unmodifiableList(packs); }
    public List<Rank> ranks() { return List.copyOf(ranks.values()); }
    public Rank rank(String id) { return id == null ? null : ranks.get(id.toLowerCase(Locale.ROOT)); }
    /** The rank that counts right now: the better of the permanent rank and any 1-week crate rank. */
    public Rank rank(PlayerData data) {
        if (data == null) return null;
        Rank best = rank(data.rank());
        for (String id : data.tempRanks().keySet()) {
            Rank r = rank(id);
            if (r != null && (best == null || r.index() > best.index())) best = r;
        }
        return best;
    }
    /** The bought / given rank only (what rank upgrades are priced from). */
    public Rank permanentRank(PlayerData data) { return data == null ? null : rank(data.rank()); }
    public List<Gamepass> gamepasses() { return List.copyOf(passes.values()); }

    /** 16B: gamepass id for hatching 9 eggs at once. */
    public static final String HATCH_9X = "hatch_9x";

    /** 16B: 9x hatching: the gamepass, or the 2nd-best store rank and up. */
    public boolean canHatch9(PlayerData data) {
        if (data == null) return false;
        if (data.hasGamepass(HATCH_9X)) return true;
        Rank rank = rank(data);
        return rank != null && rank.index() >= ranks.size() - 2;
    }

    /** The name of the lowest rank that gets 9x hatching (e.g. Saint). */
    public String hatch9RankName() {
        List<Rank> list = ranks();
        return list.size() < 2 ? "?" : list.get(list.size() - 2).styled();
    }
    public Gamepass gamepass(String id) { return id == null ? null : passes.get(id.toLowerCase(Locale.ROOT)); }

    /** Animated tag for this frame, or the no-rank tag. */
    public Component tag(PlayerData data, int frame) {
        StaffRank s = staffRank(data);
        var style = style(data);
        Rank rank = rank(data);
        // staff who also own a store rank show only the staff tag (the store rank's perks still apply)
        List<Component> frames;
        if (style != null) {
            // 18A: a Rank Style cosmetic recolours whichever tag the player has (staff, store rank or Member)
            if (s != null) {
                frames = styleFrames.computeIfAbsent("staff:" + s.id() + ":" + style.id(),
                        k -> staffFrames(tagFormat, s.name(), s.symbol(), style.colors()));
            } else if (rank != null) {
                frames = styleFrames.computeIfAbsent("rank:" + rank.id() + ":" + style.id(), k -> frames(rank.name(), style.colors()));
            } else {
                frames = styleFrames.computeIfAbsent("member:" + style.id(), k -> frames("Member", style.colors()));
            }
            return frames.get(Math.floorMod(frame, frames.size()));
        }
        if (s != null) return s.frames().get(Math.floorMod(frame, s.frames().size()));
        if (rank != null) return rank.frames().get(Math.floorMod(frame, rank.frames().size()));
        return Text.parse(yaml.getString("chat.no-rank-tag", "<gray>[Member]"));
    }

    // ------------------------------------------------------------------ 18J: per-letter animation

    private final Map<String, String> plainTags = new java.util.concurrent.ConcurrentHashMap<>();

    /** The tag's words without colours ("[OWNER ⚡]", "[SAINT]", "[MEMBER]"), or null with no rank and no set. */
    public String tagText(PlayerData data) {
        if (colors(data) == null) return null;
        StaffRank s = staffRank(data);
        if (s != null) {
            return plainTags.computeIfAbsent("staff:" + s.id() + ":" + tagFormat, k ->
                    net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(
                            Text.parse(tagFormat, Text.ph("n", s.name()), Text.ph("symbol", s.symbol()))));
        }
        Rank rank = rank(data);
        return "[" + (rank == null ? "Member" : rank.name()).toUpperCase(Locale.ROOT) + "]";
    }

    /** The worn set's look, or the plain shine for rank tags. */
    public com.abyssalgens.cosmetic.SetFx.Theme theme(PlayerData data) {
        return com.abyssalgens.cosmetic.SetFx.theme(style(data));
    }

    /** The worn set (null if none). */
    public com.abyssalgens.cosmetic.Cosmetic set(PlayerData data) {
        return style(data);
    }

    /** `plain` with every letter animated in the player's colours at frame t, or in `fallback` with no rank. */
    public Component fx(PlayerData data, int t, String plain, boolean bold, String fallback) {
        List<String> colors = colors(data);
        if (colors == null) {
            Component c = Component.text(plain, net.kyori.adventure.text.format.TextColor.fromHexString(fallback));
            return bold ? c.decorate(net.kyori.adventure.text.format.TextDecoration.BOLD) : c;
        }
        return com.abyssalgens.cosmetic.SetFx.paint(theme(data), colors, plain, t, bold);
    }

    /** The animated tag at frame t (letter by letter), or the no-rank tag. */
    public Component fxTag(PlayerData data, int t) {
        String text = tagText(data);
        if (text == null) return tag(data, t);
        return com.abyssalgens.cosmetic.SetFx.paint(theme(data), colors(data), text, t, true);
    }

    public String chatColor(PlayerData data) {
        var chat = plugin.cosmetics() == null ? null : plugin.cosmetics().chatColors(data);
        if (chat != null) return chat.get(0);
        var style = style(data);
        if (style != null) return style.colors().get(0);
        StaffRank s = staffRank(data);
        if (s != null) return s.colors().get(0);
        Rank rank = rank(data);
        return rank != null ? rank.chatColor() : yaml.getString("chat.no-rank-chat-color", "#E0E0E0");
    }

    // ------------------------------------------------------------------ buying

    /** Credits to go from the player's current rank to this one (only the difference). -1 if not an upgrade. */
    public long upgradeCost(PlayerData data, Rank target) {
        Rank current = permanentRank(data); // a 1-week crate rank doesn't make the real one cheaper
        if (current != null && current.index() >= target.index()) return -1;
        return Math.max(0, target.price() - (current == null ? 0 : current.price()));
    }

    public boolean buyRank(PlayerData data, Rank target) {
        long cost = upgradeCost(data, target);
        if (cost < 0 || !data.take(Currency.CREDITS, cost)) return false;
        setRank(data, target);
        return true;
    }

    /**
     * The permanent store rank (null = none). 38: with LuckPerms, the player's other store-rank groups are removed
     * and this one added, so they have exactly one; every other group (staff, etc.) is left alone.
     */
    public void setRank(PlayerData data, Rank rank) {
        data.rank(rank == null ? null : rank.id());
        plugin.multipliers().invalidate(data);
        if (luckPermsRanks() && data.ranksInLuckPerms()) {
            write(data.uuid(), plugin.ranks().setPermanent(data.uuid(), allRankGroups(), rank == null ? null : groupOf(rank)));
        }
    }

    public boolean buyGamepass(PlayerData data, Gamepass pass) {
        if (data.hasGamepass(pass.id()) || !data.take(Currency.CREDITS, pass.price())) return false;
        grant(data, pass);
        return true;
    }

    /** Bundle: every gamepass bought at once costs this much less (config.yml store-bundle-discount, default 30%). */
    public double bundleDiscount() {
        return Math.max(0, Math.min(90, plugin.getConfig().getDouble("store-bundle-discount", 30))) / 100.0;
    }

    /** The gamepasses the bundle would give this player: the ones they don't have yet (not the pet slot package). */
    public List<Gamepass> bundleMissing(PlayerData data) {
        List<Gamepass> out = new ArrayList<>();
        for (Gamepass g : passes.values()) {
            if (g.petSlot() || data.hasGamepass(g.id())) continue;
            if (g.id().equals(HATCH_9X) && canHatch9(data)) continue; // their rank already has it
            out.add(g);
        }
        return out;
    }

    public long bundleFullPrice(PlayerData data) {
        long sum = 0;
        for (Gamepass g : bundleMissing(data)) sum += g.price();
        return sum;
    }

    /** The bundle price: what's left, minus the discount. */
    public long bundlePrice(PlayerData data) {
        return Math.round(bundleFullPrice(data) * (1 - bundleDiscount()));
    }

    /** Buys every missing gamepass at once (needs at least 2 missing). */
    public boolean buyBundle(PlayerData data) {
        List<Gamepass> missing = bundleMissing(data);
        if (missing.size() < 2 || !data.take(Currency.CREDITS, bundlePrice(data))) return false;
        for (Gamepass g : missing) grant(data, g);
        return true;
    }

    public void grant(PlayerData data, Gamepass pass) {
        data.addGamepass(pass.id());
        syncPetSlot(data);
    }

    public void revoke(PlayerData data, Gamepass pass) {
        data.removeGamepass(pass.id());
        syncPetSlot(data);
    }

    /** The store pet slot is on while the player owns any pet-slot gamepass. */
    public void syncPetSlot(PlayerData data) {
        boolean slot = false;
        for (String id : data.gamepasses()) {
            Gamepass g = passes.get(id);
            if (g != null && g.petSlot()) slot = true;
        }
        if (data.storePetSlot() != slot) data.storePetSlot(slot);
    }
}
