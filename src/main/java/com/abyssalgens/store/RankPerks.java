package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each store rank gives besides its multis (store.yml ranks.<id>.perks, default-perks for players with no rank):
 * player warps, extra pet slots, pet storage, ring storage, extra Gen Slots and the rank commands (/fly, /feed ...).
 * Vaults stay in config.yml vaults.ranks.
 * <p>
 * Every perk can also be given with LuckPerms:
 * <ul>
 *   <li>amounts: abyssalgens.&lt;perk&gt;.&lt;number&gt; (e.g. abyssalgens.pwarps.5). The highest of rank and node counts.</li>
 *   <li>commands: abyssalgens.command.&lt;command&gt; (e.g. abyssalgens.command.fly). Set true to give it to anyone,
 *       false to take it away even from a rank that has it.</li>
 * </ul>
 */
public final class RankPerks {

    /** The amount perks. key = the store.yml key, node = abyssalgens.&lt;node&gt;.&lt;number&gt;. */
    public enum Amount {
        VAULTS("vaults", "vaults", "Player Vaults"),
        PLAYER_WARPS("player-warps", "pwarps", "Player Warps"),
        PET_SLOTS("pet-slots", "petslots", "Extra Pet Slots"),
        PET_STORAGE("pet-storage", "petstorage", "Pet Storage"),
        RING_STORAGE("ring-storage", "ringstorage", "Ring Storage"),
        GEN_SLOTS("gen-slots", "genslots", "Extra Gen Slots");

        public final String key, node, display;
        Amount(String key, String node, String display) { this.key = key; this.node = node; this.display = display; }
        public String nodePrefix() { return "abyssalgens." + node + "."; }
    }

    /** The rank commands, in the order the store shows them. The node is abyssalgens.command.&lt;id&gt;. */
    public static final List<String> COMMANDS = List.of("fly", "feed", "nick", "sell.hand", "sell.all", "fix.hand", "fix.all",
            "enderchest", "craft");

    /** How a rank command is written for players. */
    public static String label(String command) {
        return switch (command) {
            case "sell.hand" -> "/sell hand";
            case "sell.all" -> "/sell all";
            case "fix.hand" -> "/fix hand";
            case "fix.all" -> "/fix all";
            default -> "/" + command;
        };
    }

    public static String node(String command) { return "abyssalgens.command." + command; }

    public record Perks(Map<Amount, Integer> amounts, Set<String> commands) {
        public int amount(Amount a) { return amounts.getOrDefault(a, 0); }
    }

    private final AbyssalGens plugin;
    private Perks base = new Perks(Map.of(), Set.of());
    private final Map<String, Perks> byRank = new HashMap<>();
    private final NamespacedKey flyKey;
    private org.bukkit.scheduler.BukkitTask task;

    public RankPerks(AbyssalGens plugin) {
        this.plugin = plugin;
        this.flyKey = new NamespacedKey(plugin, "rank_fly");
    }

    // ------------------------------------------------------------------ defaults (the owner's list, 2026-12-08)

    /** What store.yml gets once (patches.rank-perks). Each rank keeps the commands of the ranks below it. */
    static final Map<String, Object[]> DEFAULTS = new LinkedHashMap<>();
    static {
        // id -> {player-warps, pet-slots, pet-storage, ring-storage, gen-slots, commands}
        DEFAULTS.put("tide", new Object[]{2, 2, 75, 25, 15, List.of("fly", "feed", "nick", "sell.hand", "fix.hand")});
        DEFAULTS.put("coral", new Object[]{3, 2, 100, 50, 25, List.of("fly", "feed", "nick", "sell.hand", "fix.hand", "fix.all",
                "enderchest", "craft")});
        List<String> all = COMMANDS;
        DEFAULTS.put("riptide", new Object[]{4, 3, 150, 75, 30, all});
        DEFAULTS.put("tsunami", new Object[]{5, 4, 200, 100, 35, all});
        DEFAULTS.put("kraken", new Object[]{7, 5, 250, 150, 40, all});
        DEFAULTS.put("leviathan", new Object[]{10, 6, 300, 200, 50, all});
    }
    static final int BASE_PET_STORAGE = 50, BASE_RING_STORAGE = 15;

    /** Adds the perks to an existing store.yml once (the rest of the file is kept). True if the file changed. */
    static boolean patch(YamlConfiguration yaml) {
        if (yaml.getBoolean("patches.rank-perks", false)) return false;
        // contains(..., true): only what is in the server's own file counts (store.yml in the jar is only the defaults),
        // so the perks are written into the file where the owner can see and change them
        if (!yaml.contains("default-perks", true)) {
            yaml.set("default-perks.player-warps", 0);
            yaml.set("default-perks.pet-slots", 0);
            yaml.set("default-perks.pet-storage", BASE_PET_STORAGE);
            yaml.set("default-perks.ring-storage", BASE_RING_STORAGE);
            yaml.set("default-perks.gen-slots", 0);
            yaml.set("default-perks.commands", List.of());
        }
        for (Map.Entry<String, Object[]> e : DEFAULTS.entrySet()) {
            String path = "ranks." + e.getKey();
            if (!yaml.contains(path, true) || yaml.contains(path + ".perks", true)) continue;
            Object[] v = e.getValue();
            yaml.set(path + ".perks.player-warps", v[0]);
            yaml.set(path + ".perks.pet-slots", v[1]);
            yaml.set(path + ".perks.pet-storage", v[2]);
            yaml.set(path + ".perks.ring-storage", v[3]);
            yaml.set(path + ".perks.gen-slots", v[4]);
            yaml.set(path + ".perks.commands", v[5]);
        }
        yaml.set("patches.rank-perks", true);
        return true;
    }

    /** Reads the perks (Store.load calls this after the ranks). */
    void load(YamlConfiguration yaml) {
        byRank.clear();
        base = read(yaml.getConfigurationSection("default-perks"), null);
        ConfigurationSection rs = yaml.getConfigurationSection("ranks");
        if (rs != null) {
            for (String id : rs.getKeys(false)) {
                byRank.put(id.toLowerCase(Locale.ROOT), read(rs.getConfigurationSection(id + ".perks"), base));
            }
        }
        if (task != null) task.cancel();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 40L, 40L);
    }

    private Perks read(ConfigurationSection s, Perks fallback) {
        Map<Amount, Integer> amounts = new EnumMap<>(Amount.class);
        for (Amount a : Amount.values()) {
            if (a == Amount.VAULTS) continue; // config.yml vaults.*
            int def = fallback != null ? fallback.amount(a)
                    : a == Amount.PET_STORAGE ? BASE_PET_STORAGE : a == Amount.RING_STORAGE ? BASE_RING_STORAGE : 0;
            amounts.put(a, s == null ? def : Math.max(0, s.getInt(a.key, def)));
        }
        Set<String> commands = new LinkedHashSet<>();
        if (s != null) {
            for (String c : s.getStringList("commands")) {
                String id = c.toLowerCase(Locale.ROOT).replace("/", "").trim().replace(' ', '.');
                if (COMMANDS.contains(id)) commands.add(id);
                else plugin.getLogger().warning("store.yml perks: '" + c + "' isn't a rank command (" + String.join(", ", COMMANDS) + ").");
            }
        }
        return new Perks(Collections.unmodifiableMap(amounts), Collections.unmodifiableSet(commands));
    }

    public void stop() {
        if (task != null) task.cancel();
    }

    // ------------------------------------------------------------------ reading

    /** The perks of a store rank (null id = no rank). */
    public Perks of(String rankId) {
        if (rankId == null) return base;
        return byRank.getOrDefault(rankId.toLowerCase(Locale.ROOT), base);
    }

    public Perks base() { return base; }

    /** The player's amount: the best of their rank (or no rank) and any abyssalgens.&lt;perk&gt;.&lt;n&gt; node. */
    public int amount(PlayerData data, Amount a) {
        if (data == null) return base.amount(a);
        Store.Rank rank = plugin.store().rank(data);
        int v = a == Amount.VAULTS ? -1 : of(rank == null ? null : rank.id()).amount(a);
        Player p = Bukkit.getPlayer(data.uuid());
        if (p != null) v = Math.max(v, nodeAmount(p, a));
        return Math.max(0, v);
    }

    private record Cached(Map<Amount, Integer> amounts, long at) {}
    private final Map<UUID, Cached> nodes = new ConcurrentHashMap<>();

    /** The highest abyssalgens.&lt;perk&gt;.&lt;n&gt; the player has (-1 = none). Read every 2 s at most. */
    public int nodeAmount(Player p, Amount a) {
        long now = System.currentTimeMillis();
        Cached c = nodes.get(p.getUniqueId());
        if (c == null || now - c.at() > 2000) {
            c = new Cached(scan(p), now);
            nodes.put(p.getUniqueId(), c);
        }
        return c.amounts().getOrDefault(a, -1);
    }

    /** Every numeric perk node the player has set to true. */
    static Map<Amount, Integer> scan(Player p) {
        Map<Amount, Integer> out = new EnumMap<>(Amount.class);
        for (PermissionAttachmentInfo info : p.getEffectivePermissions()) {
            if (!info.getValue()) continue;
            String perm = info.getPermission().toLowerCase(Locale.ROOT);
            if (!perm.startsWith("abyssalgens.")) continue;
            for (Amount a : Amount.values()) {
                String prefix = a.nodePrefix();
                if (!perm.startsWith(prefix)) continue;
                try {
                    int n = Integer.parseInt(perm.substring(prefix.length()));
                    out.merge(a, n, Math::max);
                } catch (NumberFormatException ignored) { }
            }
        }
        return out;
    }

    private final Map<UUID, Integer> lastPetSlots = new ConcurrentHashMap<>();

    /** On quit. */
    public void forget(UUID id) {
        nodes.remove(id);
        lastPetSlots.remove(id);
    }

    /**
     * May this player use a rank command? A LuckPerms node set on them wins (true or false); otherwise their rank
     * decides; otherwise the node's default (ops).
     */
    public boolean has(Player p, String command) {
        String node = node(command);
        if (p.isPermissionSet(node)) return p.hasPermission(node);
        PlayerData data = plugin.data().get(p.getUniqueId());
        Store.Rank rank = data == null ? null : plugin.store().rank(data);
        if (of(rank == null ? null : rank.id()).commands().contains(command)) return true;
        return p.hasPermission(node);
    }

    /** The lowest store rank whose perks include this command (null = none). */
    public Store.Rank lowestWith(String command) {
        for (Store.Rank r : plugin.store().ranks()) if (of(r.id()).commands().contains(command)) return r;
        return null;
    }

    /** "<red>You need <rank> or higher (/store) for /fly." */
    public String refusal(String command) {
        Store.Rank r = lowestWith(command);
        return "<red>" + label(command) + " is a rank perk" + (r == null ? "." : ": you need " + r.styled() + " <red>or higher.")
                + " <gray>See <white>/store<gray>.";
    }

    // ------------------------------------------------------------------ every 2 s: Gen Slot bonus and /fly

    /** /fly marks the player, so flight is taken away again if they lose the rank (and not touched otherwise). */
    public void markFly(Player p, boolean on) {
        if (on) p.getPersistentDataContainer().set(flyKey, PersistentDataType.BYTE, (byte) 1);
        else p.getPersistentDataContainer().remove(flyKey);
    }

    public boolean flyMarked(Player p) {
        return p.getPersistentDataContainer().has(flyKey, PersistentDataType.BYTE);
    }

    private void tick() {
        for (Player p : Bukkit.getOnlinePlayers()) refresh(p);
    }

    /** Keeps the saved Gen Slot bonus right and takes /fly away from players who no longer have it. */
    public void refresh(Player p) {
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (data == null) return;
        data.genSlotsBonus(amount(data, Amount.GEN_SLOTS));
        // more or fewer pet slots (rank bought or ended): the pet multi counts a different number of pets now
        int petSlots = amount(data, Amount.PET_SLOTS);
        Integer before = lastPetSlots.put(p.getUniqueId(), petSlots);
        if (before != null && before != petSlots) data.petsChanged();
        if (flyMarked(p) && !has(p, "fly")) {
            markFly(p, false);
            if (p.getGameMode() == GameMode.SURVIVAL || p.getGameMode() == GameMode.ADVENTURE) {
                if (plugin.staffMode() == null || !plugin.staffMode().active(p.getUniqueId())) {
                    p.setFlying(false);
                    p.setAllowFlight(false);
                    p.setFallDistance(0);
                    Text.send(plugin, p, "<gray>Your <white>/fly <gray>ended: it comes with a rank. <dark_gray>(/store)");
                }
            }
        }
    }

    /** Lines for /store: everything this rank gives besides multis. */
    public List<String> storeLines(String rankId) {
        Perks perks = of(rankId);
        List<String> out = new ArrayList<>();
        int vaults = plugin.vaults() == null ? 0 : plugin.vaults().vaultsFor(rankId);
        out.add("<gray>Player Vaults: <white>" + vaults);
        out.add("<gray>Player Warps: <white>" + perks.amount(Amount.PLAYER_WARPS));
        out.add("<gray>Pet Slots: <white>+" + perks.amount(Amount.PET_SLOTS) + " <dark_gray>(equip more pets)");
        out.add("<gray>Pet Storage: <white>" + perks.amount(Amount.PET_STORAGE) + " pets");
        out.add("<gray>Ring Storage: <white>" + perks.amount(Amount.RING_STORAGE) + " rings");
        out.add("<gray>Gen Slots: <white>+" + perks.amount(Amount.GEN_SLOTS));
        return out;
    }
}
