package com.abyssalgens.kit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.store.Store;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * Rank kits (/kit): one kit per store rank (store.yml ranks, which are LuckPerms groups), set up in kits.yml.
 * Every kit up to and including a player's highest rank can be claimed, each with its own cooldown, saved in kit-claims.yml.
 * Claims run on the main thread and are recorded before anything is given, so a kit can't be claimed twice.
 */
public final class Kits {

    /** One kit. cooldown: ms between claims, 0 = once only. */
    public record Kit(String id, Store.Rank rank, long cooldown, List<Crates.Prize> rewards) {
        public boolean once() { return cooldown == 0; }
    }

    /** Where one kit stands for one player. left: ms until it can be claimed again (-1 = never again). */
    public enum State { READY, COOLDOWN, USED, LOWER_RANK, LOCKED }
    public record Status(Kit kit, State state, long left) {}

    /** ok: given holds one chat line per reward; else message says why not. */
    public record Claim(boolean ok, String message, List<String> given, Kit kit) {}

    static final String DEFAULT_COOLDOWN = "30d";
    static final String NEW_KIT_KEY = "rare";
    static final String MONTHLY_KEY = "monthly";
    /** kits.yml version: 2 = the owner's per-rank rewards (2026-12-08); 3 = more Perk Tickets for higher ranks (2026-12-11). */
    static final int VERSION = 4;

    /**
     * The owner's kits (2026-12-08): keys from crates.yml (no uncommon key) and Perk Tickets (no Credits since 2026-12-13).
     * kits.yml gets these once (version 2); the server can change them there afterwards.
     */
    static final Map<String, List<Map<String, Object>>> OWNER_KITS = new LinkedHashMap<>();
    static {
        // {common, rare, epic, legendary, monthly, perk tickets, credits}
        ownerKit("tide", 2, 2, 0, 0, 0, 2, 0);
        ownerKit("coral", 5, 5, 5, 0, 0, 5, 0);
        ownerKit("riptide", 15, 10, 10, 5, 0, 10, 0);
        ownerKit("tsunami", 25, 15, 15, 10, 0, 20, 0);
        ownerKit("kraken", 40, 30, 25, 20, 1, 35, 0);
        ownerKit("leviathan", 50, 40, 35, 30, 2, 50, 0);   // 2026-12-13: ranks never give Credits
    }

    private static void ownerKit(String id, int common, int rare, int epic, int legendary, int monthly, int perkTickets, int credits) {
        List<Map<String, Object>> list = new ArrayList<>();
        if (common > 0) list.add(reward("common", common));
        if (rare > 0) list.add(reward("rare", rare));
        if (epic > 0) list.add(reward("epic", epic));
        if (legendary > 0) list.add(reward("legendary", legendary));
        if (monthly > 0) list.add(reward(MONTHLY_KEY, monthly));
        if (perkTickets > 0) list.add(other("PERK_TICKETS", perkTickets));
        if (credits > 0) list.add(other("CREDITS", credits));
        OWNER_KITS.put(id, Collections.unmodifiableList(list));
    }

    private static Map<String, Object> other(String type, int amount) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("amount", amount);
        return m;
    }

    /** One reward as a kits.yml line: {type: KEY, key: rare, amount: 5} */
    static String inline(Map<String, Object> m) {
        StringBuilder sb = new StringBuilder("{");
        for (Map.Entry<String, Object> e : m.entrySet()) {
            if (sb.length() > 1) sb.append(", ");
            sb.append(e.getKey()).append(": ").append(e.getValue());
        }
        return sb.append('}').toString();
    }

    private final AbyssalGens plugin;
    private final File file;
    private final KitClaims claims;
    private final Map<String, Kit> kits = new LinkedHashMap<>();
    private boolean timedRanks;

    public Kits(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "kits.yml");
        this.claims = new KitClaims(new File(plugin.getDataFolder(), "kit-claims.yml"), plugin.getLogger());
        claims.load();
        load();
    }

    // ------------------------------------------------------------------ kits.yml

    /** Reads kits.yml (writing it, or the kits of new ranks, first). Run after the store and crates are loaded. */
    public void load() {
        kits.clear();
        List<Store.Rank> ranks = plugin.store().ranks();
        if (!file.exists()) writeFresh(ranks);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        // version 2: the owner's new kit rewards, once (cooldowns and enabled are kept)
        List<String> upgraded = upgrade(y);
        // a rank added to store.yml later gets a kit, scaled for where it sits among the ranks
        int[] keys = KitScale.keys(ranks.size());
        List<String> added = new ArrayList<>();
        for (int i = 0; i < ranks.size(); i++) {
            Store.Rank r = ranks.get(i);
            if (y.isConfigurationSection("kits." + r.id())) continue;
            y.set("kits." + r.id() + ".cooldown", y.getString("default-cooldown", DEFAULT_COOLDOWN));
            y.set("kits." + r.id() + ".rewards", rewardsFor(r.id(), keys[i], KitScale.monthly(i, ranks.size())));
            added.add(r.id());
        }
        if ((!added.isEmpty() || !upgraded.isEmpty()) && file.exists()) {
            try {
                y.save(file);
                if (!added.isEmpty()) plugin.getLogger().info("kits.yml: added kits for the new rank(s) " + added + ".");
                if (!upgraded.isEmpty()) plugin.getLogger().info("kits.yml: new rewards for the kits " + upgraded + " (version " + VERSION + ").");
            } catch (IOException e) {
                plugin.getLogger().warning("Couldn't save kits.yml: " + e.getMessage());
            }
        }

        timedRanks = y.getBoolean("timed-ranks", false);
        long fallback = cooldown(y.getString("default-cooldown", DEFAULT_COOLDOWN), 30 * StaffTools.parseDuration("1d"), "default-cooldown");
        for (Store.Rank r : ranks) {
            ConfigurationSection k = y.getConfigurationSection("kits." + r.id());
            if (k == null || !k.getBoolean("enabled", true)) continue;
            long cd = k.contains("cooldown") ? cooldown(k.getString("cooldown"), fallback, "kits." + r.id() + ".cooldown") : fallback;
            List<Crates.Prize> rewards = new ArrayList<>();
            for (Map<?, ?> m : k.getMapList("rewards")) {
                Crates.Prize p = plugin.crates().parsePrize(m, "kits.yml: kit '" + r.id() + "'");
                if (p == null) continue;
                if (p.type() == Crates.Type.KEY && plugin.crates().key(p.key()) == null) {
                    plugin.getLogger().warning("kits.yml: kit '" + r.id() + "' gives the key '" + p.key() + "', which isn't in crates.yml.");
                }
                rewards.add(p);
            }
            kits.put(r.id(), new Kit(r.id(), r, cd, Collections.unmodifiableList(rewards)));
        }
        ConfigurationSection all = y.getConfigurationSection("kits");
        if (all != null) for (String id : all.getKeys(false)) {
            if (plugin.store().rank(id) == null) plugin.getLogger().warning("kits.yml: '" + id + "' isn't a rank in store.yml - skipped.");
        }
        plugin.getLogger().info("kits.yml: " + kits.size() + " rank kits" + (timedRanks ? " (timed ranks count)" : "") + ".");
    }

    /** "30d" -> ms; once/perm -> 0 (claim once); a bad value -> the fallback, with a warning. */
    private long cooldown(String text, long fallback, String where) {
        if (text != null && text.trim().equalsIgnoreCase("once")) return 0;
        long ms = StaffTools.parseDuration(text == null ? null : text.trim());
        if (ms < 0) {
            plugin.getLogger().warning("kits.yml " + where + ": '" + text + "' isn't a time (e.g. 12h, 7d, 30d, once). Using "
                    + time(fallback) + ".");
            return fallback;
        }
        return ms;
    }

    /** kits.yml older than version 2: the owner's kits replace the rewards of those ranks. Returns the kits changed. */
    static List<String> upgrade(YamlConfiguration y) {
        List<String> changed = new ArrayList<>();
        int version = y.getInt("version", 1);
        if (version >= VERSION) return changed;
        for (Map.Entry<String, List<Map<String, Object>>> e : version >= 3 ? List.<Map.Entry<String, List<Map<String, Object>>>>of() : OWNER_KITS.entrySet()) {
            String path = "kits." + e.getKey();
            if (!y.isConfigurationSection(path)) continue;
            if (version < 2) {
                y.set(path + ".rewards", e.getValue());
            } else {
                // version 3: only the Perk Tickets change; the server's other rewards stay
                Object tickets = null;
                for (Map<String, Object> m : e.getValue()) if ("PERK_TICKETS".equals(m.get("type"))) tickets = m.get("amount");
                List<Map<String, Object>> list = new ArrayList<>();
                boolean found = false;
                for (Map<?, ?> m : y.getMapList(path + ".rewards")) {
                    Map<String, Object> copy = new LinkedHashMap<>();
                    for (Map.Entry<?, ?> me : m.entrySet()) copy.put(String.valueOf(me.getKey()), me.getValue());
                    if ("PERK_TICKETS".equalsIgnoreCase(String.valueOf(copy.get("type"))) && tickets != null) { copy.put("amount", tickets); found = true; }
                    list.add(copy);
                }
                if (!found && tickets != null) list.add(other("PERK_TICKETS", ((Number) tickets).intValue()));
                y.set(path + ".rewards", list);
            }
            changed.add(e.getKey());
        }
        // version 4 (2026-12-13): ranks never give Credits, so every kit loses its Credits reward
        ConfigurationSection ks = y.getConfigurationSection("kits");
        if (ks != null) {
            for (String id : ks.getKeys(false)) {
                String path = "kits." + id + ".rewards";
                List<Map<?, ?>> rewards = y.getMapList(path);
                List<Map<?, ?>> kept = new ArrayList<>();
                for (Map<?, ?> m : rewards) if (!"CREDITS".equalsIgnoreCase(String.valueOf(m.get("type")))) kept.add(m);
                if (kept.size() != rewards.size()) {
                    y.set(path, kept);
                    if (!changed.contains(id)) changed.add(id);
                }
            }
        }
        y.set("version", VERSION);
        if (changed.isEmpty()) changed.add("(none)");
        return changed;
    }

    /** The owner's kit for this rank, else the scaled default. */
    static List<Map<String, Object>> rewardsFor(String rankId, int keys, int monthly) {
        List<Map<String, Object>> own = OWNER_KITS.get(rankId.toLowerCase(Locale.ROOT));
        return own != null ? new ArrayList<>(own) : defaultRewards(keys, monthly);
    }

    static List<Map<String, Object>> defaultRewards(int keys, int monthly) {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(reward(NEW_KIT_KEY, keys));
        if (monthly > 0) list.add(reward(MONTHLY_KEY, monthly));
        return list;
    }

    private static Map<String, Object> reward(String key, int amount) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", "KEY");
        m.put("key", key);
        m.put("amount", amount);
        return m;
    }

    /** The first kits.yml, with every store rank scaled on the 1 ... 50 key curve. */
    private void writeFresh(List<Store.Rank> ranks) {
        int[] keys = KitScale.keys(ranks.size());
        StringBuilder sb = new StringBuilder();
        sb.append("""
                # =========================================================
                #              ASCENDINGGENS - Rank kits (/kit)
                # One kit per store rank (store.yml ranks = your LuckPerms groups). A player can claim the kit of
                # EVERY rank up to their highest one, read from their LuckPerms groups. Each kit has its own cooldown,
                # saved in kit-claims.yml, so restarts and /wipe don't reset it.
                #
                #   cooldown: time before the same kit can be claimed again: 12h, 1d, 7d, 2w, 30d, 1mo,
                #             or once (only ever claimed one time). Left out = default-cooldown.
                #   rewards:  crate rewards, the same format as crates.yml. A crate key:
                #               {type: KEY, key: <key id from crates.yml>, amount: 5}
                #             Other types work too, e.g. {type: PERK_TICKETS, amount: 3}. Ranks never give Credits.
                #   enabled:  false turns a kit off.
                #
                # A rank added to store.yml later gets a kit here by itself. LuckPerms can also give one kit
                # to anyone with the permission abyssalgens.kit.<rank id> (it counts as having that rank).
                # Admins: /kit check <player>, /kit reset <player> [kit|all]. Change this file, then /abyss reload.
                # =========================================================
                version: %d

                # Also count ranks won from crates (timed LuckPerms groups)? false = only ranks the player keeps.
                timed-ranks: false

                # The cooldown of any kit that doesn't set its own.
                default-cooldown: %s

                kits:
                """.formatted(VERSION, DEFAULT_COOLDOWN));
        for (int i = 0; i < ranks.size(); i++) {
            Store.Rank r = ranks.get(i);
            sb.append("  ").append(r.id()).append(":\n");
            sb.append("    cooldown: ").append(DEFAULT_COOLDOWN).append('\n');
            sb.append("    rewards:\n");
            for (Map<String, Object> m : rewardsFor(r.id(), keys[i], KitScale.monthly(i, ranks.size()))) {
                sb.append("      - ").append(inline(m)).append('\n');
            }
        }
        try {
            File dir = file.getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) throw new IOException("can't create " + dir);
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Couldn't write kits.yml: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ lookups

    public List<Kit> all() { return List.copyOf(kits.values()); }
    public Kit kit(String id) { return id == null ? null : kits.get(id.toLowerCase(Locale.ROOT)); }
    public boolean timedRanks() { return timedRanks; }
    public KitClaims claims() { return claims; }

    /** One chat-ready line per reward ("50x Rare Key"). */
    public List<String> rewardLines(Kit kit) {
        List<String> out = new ArrayList<>();
        for (Crates.Prize p : kit.rewards()) out.add(plugin.crates().describe(p));
        return out;
    }

    // ------------------------------------------------------------------ eligibility

    /**
     * The rank whose kit this player may claim: the highest store rank whose LuckPerms group they are in (timed groups
     * only with timed-ranks on), or that LuckPerms gives them with abyssalgens.kit.<rank>. Null = none.
     */
    public Store.Rank eligible(Player p) {
        Store store = plugin.store();
        List<String> ids = new ArrayList<>();
        for (Store.Rank r : store.ranks()) ids.add(r.id());
        Set<String> viaNode = new HashSet<>();
        for (String id : ids) {
            String node = "abyssalgens.kit." + id;
            if (p.isPermissionSet(node) && p.hasPermission(node)) viaNode.add(id); // isPermissionSet: ops don't get every kit
        }
        return store.rank(highest(ids, id -> store.groupOf(store.rank(id)), groups(p), viaNode));
    }

    /** The store-rank groups this player is in: from LuckPerms, or the plugin's own copy without it. */
    private Set<String> groups(Player p) {
        Store store = plugin.store();
        PlayerData data = plugin.data().get(p.getUniqueId());
        Set<String> out = new HashSet<>();
        // before their ranks were moved into LuckPerms (first join), the plugin's copy is still the truth
        if (store.luckPermsRanks() && (data == null || data.ranksInLuckPerms())) {
            var g = plugin.ranks().groups(p);
            if (g != null) {
                for (String s : g.permanent()) out.add(s.toLowerCase(Locale.ROOT));
                if (timedRanks) for (String s : g.temporary().keySet()) out.add(s.toLowerCase(Locale.ROOT));
                return out;
            }
        }
        if (data == null) return out;
        Store.Rank perm = store.rank(data.rank());
        if (perm != null) out.add(store.groupOf(perm));
        if (timedRanks) for (String id : data.tempRanks().keySet()) {
            Store.Rank r = store.rank(id);
            if (r != null) out.add(store.groupOf(r));
        }
        return out;
    }

    /** The highest rank (ids lowest first) whose group is held or that a kit node gives. Null if none. */
    public static String highest(List<String> rankIds, Function<String, String> groupOf, Set<String> groups, Set<String> viaNode) {
        String best = null;
        for (String id : rankIds) {
            String group = groupOf.apply(id);
            if ((group != null && groups.contains(group.toLowerCase(Locale.ROOT))) || viaNode.contains(id)) best = id;
        }
        return best;
    }

    /** Kit times in days and hours: "30d", "29d 23h", "5h 12m", "40s". */
    public static String time(long ms) {
        long s = Math.max(0, ms) / 1000;
        long d = s / 86_400, h = (s % 86_400) / 3_600, m = (s % 3_600) / 60, sec = s % 60;
        if (d > 0) return d + "d" + (h > 0 ? " " + h + "h" : "");
        if (h > 0) return h + "h" + (m > 0 ? " " + m + "m" : "");
        if (m > 0) return m + "m" + (sec > 0 ? " " + sec + "s" : "");
        return sec + "s";
    }

    /** ms until a kit can be claimed again: 0 = now, -1 = never (a once-only kit already claimed). */
    public static long left(Long lastClaim, long cooldown, long now) {
        if (lastClaim == null) return 0;
        if (cooldown == 0) return -1;
        return Math.max(0, lastClaim + cooldown - now);
    }

    /** Where this kit stands for a player whose highest rank is best (null = no rank). */
    public static Status status(Kit kit, Store.Rank best, Long lastClaim, long now) {
        long left = left(lastClaim, kit.cooldown(), now);
        if (best == null || kit.rank().index() > best.index()) return new Status(kit, State.LOCKED, left);
        // every kit up to your rank can be claimed (LOWER_RANK isn't used any more)
        if (left == 0) return new Status(kit, State.READY, 0);
        return new Status(kit, left < 0 ? State.USED : State.COOLDOWN, left);
    }

    public Status status(Player p, Kit kit, Store.Rank best) {
        return status(kit, best, claims.last(p.getUniqueId(), kit.id()), System.currentTimeMillis());
    }

    /** Why this status can't be claimed, or null when it can. */
    public String refusal(Status s, Store.Rank best) {
        Kit kit = s.kit();
        return switch (s.state()) {
            case READY -> null;
            case COOLDOWN -> "You can claim the " + kit.rank().styled() + " <red>kit again in <white>" + time(s.left()) + "<red>.";
            case USED -> "You already claimed the " + kit.rank().styled() + " <red>kit (it can only be claimed once).";
            case LOWER_RANK -> null;
            case LOCKED -> "The " + kit.rank().styled() + " <red>kit needs the " + kit.rank().styled() + " <red>rank. <gray>/ranks";
        };
    }

    // ------------------------------------------------------------------ claiming

    /**
     * Claims a kit (kitId null = the kit of their highest rank). Main thread only: the check and the record happen
     * together, and the claim is saved before the rewards are given, so a double click or a crash can't give it twice.
     */
    public Claim claim(Player p, String kitId) {
        Store.Rank best = eligible(p);
        Kit kit = kitId == null ? (best == null ? null : kits.get(best.id())) : kit(kitId);
        if (kitId != null && kit == null) return fail("There's no kit called <white>" + kitId.replace("<", "") + "<red>.", null);
        if (best == null) return fail("You don't have a rank yet. Get one in <white>/ranks<red> to unlock a kit.", null);
        if (kit == null) return fail("Your rank " + best.styled() + " <red>has no kit.", null);
        Status s = status(p, kit, best);
        String why = refusal(s, best);
        if (why != null) return fail(why, kit);
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (data == null) return fail("Your data is still loading. Try again in a moment.", kit);

        UUID id = p.getUniqueId();
        claims.mark(id, p.getName(), kit.id(), System.currentTimeMillis());
        List<String> given = new ArrayList<>();
        for (Crates.Prize prize : kit.rewards()) given.add(plugin.crates().givePrize(p, data, prize));
        plugin.data().save(data); // the keys are saved straight away too
        plugin.getLogger().info(p.getName() + " claimed the " + kit.id() + " kit.");
        return new Claim(true, null, given, kit);
    }

    private static Claim fail(String message, Kit kit) {
        return new Claim(false, message, List.of(), kit);
    }

    /** Admin: clears one kit's cooldown (kit null = all) for a player. */
    public boolean reset(UUID id, String kit) {
        return claims.reset(id, kit == null ? null : kit.toLowerCase(Locale.ROOT));
    }

    public void stop() {
        claims.flush();
    }
}
