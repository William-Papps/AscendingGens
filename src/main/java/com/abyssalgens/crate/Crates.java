package com.abyssalgens.crate;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.island.GenTier;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * crates.yml: keys (found by Key Finder enchants) open crates with potions, global boosters, generators,
 * seasonal ranks, Perk Tickets and better keys. Registers the "Potions" and "Seasonal Rank" multis.
 */
public final class Crates {

    /** 17B adds SHARDS, CREDITS, STORE_RANK and ABILITY (Monthly Crate). */
    public enum Type { POTION, GENERATOR, SEASONAL_RANK, PERK_TICKETS, KEY, GLOBAL_BOOSTER, SHARDS, CREDITS, STORE_RANK, ABILITY, GEN_SLOTS, RING_BOX }

    /** value: the amount as a decimal (Shards and Credits); ability: an ability id or "random". */
    public record Prize(Type type, double weight, String reward, double multi, double minutes,
                        int amount, int bonusTiers, String rank, String key, String booster, double value, String ability) {}

    /** storePrice: Credits for one key in /store (0 = not sold there). */
    public record Key(String id, String name, String color, Material icon, List<Prize> prizes, double totalWeight,
                      long storePrice, List<String> about) {
        public String styled() { return "<" + color + "><bold>" + name + "</bold></" + color + ">"; }
    }

    public record SeasonalRank(String id, String name, double bonus) {}

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<String, Key> keys = new LinkedHashMap<>();
    private final Map<String, SeasonalRank> ranks = new LinkedHashMap<>();
    private String season = "";
    private int duplicateTickets = 3;
    /** Perk Tickets for a permanent rank you already have (crates never give Credits: owner decision 2026-12-13). */
    private int duplicateRankTickets = 20;
    /** 22A: potions, tickets, ranks, abilities and Gen Slots are given as right-click items. */
    private boolean prizesAsItems = true;

    public Crates(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "crates.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Potions"; }
            @Override public double get(PlayerData data, Reward reward) {
                return reward == Reward.CREDITS ? 1 : potionMulti(data, reward);
            }
        });
        // the old "Seasonal Rank" multi is gone: crate ranks are now real store ranks for a week (Store.rank)
    }

    public void load() {
        keys.clear();
        ranks.clear();
        YamlConfiguration y = file.loadVersioned();
        season = y.getString("season", "");
        duplicateTickets = Math.max(0, y.getInt("duplicate-perk-tickets", 3));
        duplicateRankTickets = Math.max(0, y.getInt("duplicate-rank-perk-tickets", 20));
        prizesAsItems = y.getBoolean("prizes-as-items", true);
        ConfigurationSection rs = y.getConfigurationSection("seasonal-ranks");
        if (rs != null) {
            for (String id : rs.getKeys(false)) {
                ranks.put(id.toLowerCase(Locale.ROOT), new SeasonalRank(id.toLowerCase(Locale.ROOT),
                        rs.getString(id + ".name", id), rs.getDouble(id + ".bonus", 0)));
            }
        }
        ConfigurationSection ks = y.getConfigurationSection("keys");
        if (ks == null) return;
        for (String id : ks.getKeys(false)) {
            ConfigurationSection k = ks.getConfigurationSection(id);
            if (k == null) continue;
            List<Prize> prizes = new ArrayList<>();
            double total = 0;
            for (Map<?, ?> m : k.getMapList("rewards")) {
                Prize prize = parsePrize(m, "crates.yml: key '" + id + "'");
                if (prize == null || prize.weight() <= 0) continue;
                prizes.add(prize);
                total += prize.weight();
            }
            Material icon = Material.matchMaterial(k.getString("icon", "TRIPWIRE_HOOK"));
            keys.put(id.toLowerCase(Locale.ROOT), new Key(id.toLowerCase(Locale.ROOT), k.getString("name", id),
                    k.getString("color", "#FFFFFF"), icon == null ? Material.TRIPWIRE_HOOK : icon,
                    Collections.unmodifiableList(prizes), total, Math.max(0, k.getLong("store-price", 0)),
                    List.copyOf(k.getStringList("about"))));
        }
    }

    /**
     * One prize from a yml map ({type: POTION, reward: MONEY, multi: 2, minutes: 15}). Null (and a warning naming
     * `where`) when the type is unknown. 30C: milestones.yml uses the same format; RING_BOX takes tier: 1-10.
     */
    public Prize parsePrize(Map<?, ?> m, String where) {
        Type type;
        try {
            type = Type.valueOf(String.valueOf(m.get("type")).toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning(where + " has an unknown reward type " + m.get("type"));
            return null;
        }
        // seasonal ranks: a real store rank for `days` (default 7), kept in minutes
        double minutes = type == Type.SEASONAL_RANK ? num(m, "days", 7) * 1440
                : num(m, "minutes", type == Type.GLOBAL_BOOSTER ? 0 : 10);
        if (type == Type.SEASONAL_RANK && plugin.store() != null && !plugin.store().ranks().isEmpty()
                && plugin.store().rank(str(m, "rank", "")) == null) {
            plugin.getLogger().warning(where + " has a seasonal rank '" + m.get("rank") + "' that isn't a rank in store.yml");
        }
        int amount = (int) (type == Type.RING_BOX ? num(m, "tier", num(m, "amount", 1)) : num(m, "amount", 1));
        return new Prize(type, num(m, "weight", 1), str(m, "reward", "ALL").toUpperCase(Locale.ROOT), num(m, "multi", 2),
                minutes, amount, (int) num(m, "bonus-tiers", 0),
                str(m, "rank", "").toLowerCase(Locale.ROOT), str(m, "key", "").toLowerCase(Locale.ROOT),
                str(m, "booster", "").toLowerCase(Locale.ROOT), num(m, "amount", 1),
                str(m, "ability", "random").toLowerCase(Locale.ROOT));
    }

    public List<Key> keys() { return List.copyOf(keys.values()); }
    public int duplicateRankTickets() { return duplicateRankTickets; }

    /** An icon for a prize (crate preview). */
    public Material icon(Prize p) {
        return switch (p.type()) {
            case POTION -> Material.POTION;
            case GENERATOR -> Material.HEART_OF_THE_SEA;
            case SEASONAL_RANK -> Material.NETHER_STAR;
            case PERK_TICKETS -> Material.PAPER;
            case KEY -> {
                Key k = key(p.key());
                yield k == null ? Material.TRIPWIRE_HOOK : k.icon();
            }
            case GLOBAL_BOOSTER -> Material.BEACON;
            case SHARDS -> Material.PINK_DYE;
            case CREDITS -> Material.SUNFLOWER;
            case STORE_RANK -> Material.NAME_TAG;
            case GEN_SLOTS -> Material.LODESTONE;
            case RING_BOX -> com.abyssalgens.ring.Rings.boxIcon(p.amount());
            case ABILITY -> {
                var a = com.abyssalgens.ability.Ability.parse(p.ability());
                yield a == null ? Material.BLAZE_POWDER : a.icon;
            }
        };
    }

    /** 19B: the resource-pack look for a prize (ability badges, perk tickets), or null. */
    public String model(com.abyssalgens.AbyssalGens plugin, Prize p) {
        return switch (p.type()) {
            case ABILITY -> {
                var a = com.abyssalgens.ability.Ability.parse(p.ability());
                yield a == null ? null : plugin.models().ability(a.id());
            }
            case PERK_TICKETS, POTION, SEASONAL_RANK, STORE_RANK, GEN_SLOTS -> plugin.crateItems().model(p);
            case KEY -> plugin.models().crateKey(p.key());
            case CREDITS -> plugin.models().crateItem("ms_credits");
            default -> null;
        };
    }

    /** Buys one key with Credits (/store). */
    public boolean buy(PlayerData data, Key key) {
        if (key.storePrice() <= 0 || !data.take(Currency.CREDITS, key.storePrice())) return false;
        give(data, key, 1);
        return true;
    }
    public Key key(String id) { return id == null ? null : keys.get(id.toLowerCase(Locale.ROOT)); }
    public String season() { return season; }
    public SeasonalRank rank(String id) { return id == null ? null : ranks.get(id.toLowerCase(Locale.ROOT)); }

    // ------------------------------------------------------------------ keys

    /** Gives keys (from a Key Finder proc, a crate or an admin). */
    public void give(PlayerData data, Key key, long amount) {
        if (key == null || amount <= 0) return;
        data.keys(key.id(), data.keys(key.id()) + amount);
    }

    /** Opens up to `amount` keys of this type; returns how many were opened. */
    public int open(Player player, PlayerData data, Key key, int amount) {
        if (key.prizes().isEmpty()) return 0;
        int opened = 0;
        List<String> lines = new ArrayList<>();
        while (opened < amount && data.keys(key.id()) > 0) {
            data.keys(key.id(), data.keys(key.id()) - 1);
            opened++;
            lines.add(givePrize(player, data, roll(key)));
        }
        if (opened == 0) return 0;
        player.playSound(player.getLocation(), opened > 1 ? Sound.ENTITY_PLAYER_LEVELUP : Sound.BLOCK_CHEST_OPEN, 0.7f, 1.3f);
        if (opened == 1) {
            Text.send(plugin, player, "<gray>You opened a " + key.styled() + "<gray>: " + lines.get(0));
        } else {
            // group the same prizes: "3x +x2 Money Potion (15m)"
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String l : lines) counts.merge(l, 1, Integer::sum);
            Text.send(plugin, player, "<gray>You opened <white>" + opened + "x " + key.styled() + "<gray>:");
            int shown = 0;
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                if (shown++ >= 10) {
                    player.sendMessage(Text.parse("<dark_gray>  ... and more"));
                    break;
                }
                player.sendMessage(Text.parse("<dark_gray>  ▪ " + (e.getValue() > 1 ? "<white>" + e.getValue() + "x " : "") + e.getKey()));
            }
        }
        return opened;
    }

    private Prize roll(Key key) {
        double r = ThreadLocalRandom.current().nextDouble() * key.totalWeight();
        for (Prize p : key.prizes()) {
            r -= p.weight();
            if (r < 0) return p;
        }
        return key.prizes().get(key.prizes().size() - 1);
    }

    public boolean prizesAsItems() { return prizesAsItems; }

    /**
     * Gives one prize (admins taking it from a crate preview use this too). Returns a short description.
     * 22A: potions, Perk Tickets, ranks, abilities and Gen Slots come as right-click items.
     */
    public String givePrize(Player player, PlayerData data, Prize p) {
        if (prizesAsItems) {
            String item = plugin.crateItems().giveFor(player, p);
            if (item != null) return item;
        }
        return apply(player, data, p);
    }

    /** Applies a prize straight away (also used when a crate item is right-clicked). */
    public String apply(Player player, PlayerData data, Prize p) {
        switch (p.type()) {
            case RING_BOX -> {
                return plugin.rings().openBox(player, data, p.amount());
            }
            case GEN_SLOTS -> {
                int n = Math.max(1, p.amount());
                data.genSlotsMax(data.genSlotsMax() + n);
                return "<#5EE6B0>+" + n + " Gen Slot" + (n == 1 ? "" : "s") + " <dark_gray>(" + data.genSlotsTotal() + " now)";
            }
            case SHARDS -> {
                data.add(Currency.SHARDS, p.value());
                return "<#FF80AB>+" + Format.compact(p.value()) + " Soul Shards";
            }
            case CREDITS -> {
                // milestones (and any Credits prize an owner adds): within the season cap (SeasonCredits)
                long asked = Math.round(p.value());
                return com.ascendinggens.store.SeasonCredits.line(asked, com.ascendinggens.store.SeasonCredits.grant(plugin, data, asked));
            }
            case STORE_RANK -> {
                var store = plugin.store();
                var target = store.rank(p.rank());
                if (target == null) return "<red>missing rank '" + p.rank() + "'";
                var current = store.permanentRank(data);
                if (current != null && current.index() >= target.index()) {
                    data.perkRolls(data.perkRolls() + duplicateRankTickets);
                    return "<gray>" + target.styled() + " <gray>rank (you have it or better) → <light_purple>"
                            + duplicateRankTickets + " Perk Tickets";
                }
                store.setRank(data, target);
                broadcast(player, "the permanent rank " + target.styled());
                return "Permanent Rank " + target.styled() + "<gray>!";
            }
            case ABILITY -> {
                var ability = pickAbility(data, p.ability());
                if (ability == null) {
                    var all = com.abyssalgens.ability.Ability.values();
                    ability = all[ThreadLocalRandom.current().nextInt(all.length)];
                }
                if (data.hasAbility(ability.id())) {
                    // 23A: no Credits for a duplicate: a voucher copy to trade instead
                    var copy = plugin.crateItems().item("ability|" + ability.id());
                    if (copy != null) plugin.crateItems().give(player, copy);
                    return "<gray>duplicate " + ability.styled() + " <gray>→ an <white>Ability Voucher <gray>copy to trade";
                }
                data.addAbility(ability.id());
                broadcast(player, "the " + ability.mode.display() + " ability " + ability.styled());
                return "Ability " + ability.styled() + " <gray>(equip it in /abilities)";
            }
            case POTION -> {
                data.addPotion(p.reward(), p.multi(), Math.round(p.minutes() * 60_000));
                return potionName(p.reward(), p.multi()) + " <dark_gray>(" + Format.compact(p.minutes()) + "m)";
            }
            case GENERATOR -> {
                GenTier tier = generatorFor(data, p.bonusTiers());
                plugin.islands().give(player, tier, Math.max(1, p.amount()));
                return "<#5EE6B0>" + p.amount() + "x " + tier.name();
            }
            case PERK_TICKETS -> {
                data.perkRolls(data.perkRolls() + p.amount());
                return "<light_purple>" + p.amount() + " Perk Ticket" + (p.amount() == 1 ? "" : "s");
            }
            case KEY -> {
                Key k = key(p.key());
                if (k == null) return "<red>missing key '" + p.key() + "'";
                give(data, k, p.amount());
                return "<white>" + p.amount() + "x " + k.styled();
            }
            case GLOBAL_BOOSTER -> {
                var b = plugin.boosters().booster(p.booster());
                if (b == null) return "<red>missing global booster '" + p.booster() + "'";
                plugin.boosters().activate(b, player.getName(), p.minutes());
                return "<gradient:#FFD54F:#E040FB>🌍 Global</gradient> " + b.name();
            }
            case SEASONAL_RANK -> {
                // a real store rank (Disciple ... Emperor) for a week; a second one adds another week
                var store = plugin.store();
                var target = store.rank(p.rank());
                if (target == null) return "<red>missing rank '" + p.rank() + "'";
                var owned = store.permanentRank(data);
                if (owned != null && owned.index() >= target.index()) {
                    data.perkRolls(data.perkRolls() + duplicateTickets);
                    return "<gray>" + target.styled() + " <gray>(you own it or better) → <light_purple>" + duplicateTickets + " Perk Tickets";
                }
                // 38: a LuckPerms temporary group (the plugin keeps a copy for offline use)
                store.addTempRank(data, target, Math.round(p.minutes() * 60_000));
                broadcast(player, "the rank " + target.styled() + " <gray>for " + durationText(p.minutes()));
                long left = data.tempRanks().getOrDefault(target.id(), 0L) - System.currentTimeMillis();
                return target.styled() + " <gray>rank for " + durationText(p.minutes())
                        + " <dark_gray>(" + timeLeft(left) + " left)";
            }
        }
        return "";
    }

    /** 10080 minutes -> "1 week", 2880 -> "2 days". */
    public static String durationText(double minutes) {
        long m = Math.round(minutes);
        if (m % 10080 == 0) return (m / 10080) + (m == 10080 ? " week" : " weeks");
        if (m % 1440 == 0) return (m / 1440) + (m == 1440 ? " day" : " days");
        return timeLeft(m * 60_000);
    }

    /** Milliseconds -> "6d 23h", "5h 12m", "40m". */
    public static String timeLeft(long millis) {
        long mins = Math.max(0, millis / 60_000);
        long d = mins / 1440, h = (mins % 1440) / 60, m = mins % 60;
        if (d > 0) return d + "d " + h + "h";
        if (h > 0) return h + "h " + m + "m";
        return m + "m";
    }

    /** "random" = one the player doesn't own yet (null if they own them all); else that ability. */
    public com.abyssalgens.ability.Ability pickAbility(PlayerData data, String id) {
        if (id != null && !id.equals("random")) return com.abyssalgens.ability.Ability.parse(id);
        List<com.abyssalgens.ability.Ability> missing = new ArrayList<>();
        for (var a : com.abyssalgens.ability.Ability.values()) if (!data.hasAbility(a.id())) missing.add(a);
        return missing.isEmpty() ? null : missing.get(ThreadLocalRandom.current().nextInt(missing.size()));
    }

    private void broadcast(Player player, String what) {
        plugin.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                + "<#5EE6B0><player> <gray>won " + what + " <gray>from a crate!", Text.ph("player", player.getName())));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
    }

    /** The best generator the player can afford with their Money, plus `bonus` tiers. */
    public GenTier generatorFor(PlayerData data, int bonus) {
        List<GenTier> tiers = plugin.islands().settings().tiers();
        int best = 1;
        double money = data.get(Currency.MONEY);
        for (GenTier t : tiers) if (t.price() <= money && data.prestige() >= t.prestige()) best = t.level();
        return plugin.islands().settings().tier(best + Math.max(0, bonus));
    }

    /** Lore line describing a prize (for the crate preview). */
    public String describe(Prize p) {
        return switch (p.type()) {
            case SHARDS -> "<#FF80AB>" + Format.compact(p.value()) + " Soul Shards";
            case CREDITS -> "<#FFD54F>⛃ " + Format.compact(p.value()) + " Celestial Jade";
            case STORE_RANK -> {
                var r = plugin.store().rank(p.rank());
                yield r == null ? "<red>?" : "Permanent Rank " + r.styled();
            }
            case ABILITY -> {
                var a = p.ability().equals("random") ? null : com.abyssalgens.ability.Ability.parse(p.ability());
                yield a == null ? "<gradient:#FF6D00:#C77DFF>A random Ability</gradient> <dark_gray>(one you don't have)"
                        : "Ability " + a.styled();
            }
            case POTION -> potionName(p.reward(), p.multi()) + " <dark_gray>(" + Format.compact(p.minutes()) + "m)";
            case GENERATOR -> "<#5EE6B0>" + p.amount() + "x Generator <dark_gray>(best you can afford"
                    + (p.bonusTiers() > 0 ? " +" + p.bonusTiers() + " tier" + (p.bonusTiers() == 1 ? "" : "s") : "") + ")";
            case PERK_TICKETS -> "<light_purple>" + p.amount() + " Perk Ticket" + (p.amount() == 1 ? "" : "s");
            case GEN_SLOTS -> "<#5EE6B0>+" + p.amount() + " Gen Slot" + (p.amount() == 1 ? "" : "s");
            case RING_BOX -> plugin.rings().boxName(p.amount()) + " <dark_gray>(" + plugin.rings().boxText(p.amount()) + "<dark_gray>)";
            case KEY -> {
                Key k = key(p.key());
                yield k == null ? "<red>?" : "<white>" + p.amount() + "x " + k.styled();
            }
            case SEASONAL_RANK -> {
                var r = plugin.store().rank(p.rank());
                yield r == null ? "<red>?" : r.styled() + " <gray>Rank <#FFD740>(" + durationText(p.minutes()) + ")";
            }
            case GLOBAL_BOOSTER -> {
                var b = plugin.boosters().booster(p.booster());
                yield b == null ? "<red>?" : "<gradient:#FFD54F:#E040FB>🌍 Global</gradient> " + b.name()
                        + " <dark_gray>(" + Format.compact(p.minutes() > 0 ? p.minutes() : b.minutes()) + "m, everyone)";
            }
        };
    }

    // ------------------------------------------------------------------ potions

    public static String potionName(String reward, double multi) {
        Reward r = Reward.parse(reward);
        String what = r == null ? "<gradient:#FF80AB:#B388FF>All Rewards</gradient>" : r.tag() + r.displayName();
        return "<white>x" + Format.compact(multi) + " " + what + " <white>Potion";
    }

    /** Strongest active potion for this reward (ALL potions count for every reward). */
    public double potionMulti(PlayerData data, Reward reward) {
        double best = 1;
        for (PlayerData.Potion p : data.potionSnapshot()) {
            if (p.reward().equals("ALL") || p.reward().equals(reward.name())) best = Math.max(best, p.multi());
        }
        return best;
    }

    private static String str(Map<?, ?> m, String key, String fallback) {
        Object v = m.get(key);
        return v == null ? fallback : String.valueOf(v);
    }

    private static double num(Map<?, ?> m, String key, double fallback) {
        return m.get(key) instanceof Number n ? n.doubleValue() : fallback;
    }
}
