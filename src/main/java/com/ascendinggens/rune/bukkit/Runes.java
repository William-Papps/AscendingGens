package com.ascendinggens.rune.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import com.ascendinggens.core.GameAction;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.profile.ProfileStore;
import com.ascendinggens.rune.RuneConfig;
import com.ascendinggens.rune.RuneMath;
import com.ascendinggens.rune.RuneState;
import com.ascendinggens.showroom.Showroom;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;

/**
 * Spiritual Runes on the server: energy from play (ActionBus), stored rolls, manual / bulk / auto rolling, upgrades
 * paid in Tokens, the modifier provider (group "runes", capped), discoveries and announcements.
 */
public final class Runes {

    public static final String FEATURE = "runes";

    private final AbyssalGens plugin;
    private RuneConfig config;
    private final SplittableRandom random = new SplittableRandom();
    /** extra luck from other systems (Dao of Fate, Jade Fortune, artefacts): each returns a bonus to add */
    private final List<ToDoubleFunction<PlayerData>> luckSources = new ArrayList<>();
    /** extra energy multiplier sources (e.g. Void Serpent bloodline) */
    private final List<ToDoubleFunction<PlayerData>> energySources = new ArrayList<>();
    private final Map<java.util.UUID, Integer> lastAutoTick = new ConcurrentHashMap<>();

    public Runes(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void load() {
        config = RuneConfig.parse(new ConfigFile(plugin, "runes.yml").loadVersioned());
        plugin.multipliers().engine().capGroup("runes", config.groupCap());
        plugin.getLogger().info("runes.yml: " + config.families().size() + " families, " + config.rarities().size() + " rarities.");
    }

    public void start() {
        plugin.profiles().register(RuneState.COMPONENT);
        plugin.bus().onAction(this::onAction);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !plugin.profiles().isLoaded(data.uuid()) || !unlocked(data)) return;   // below Qi Awakening (e.g. after a wipe): none
            Double b = RuneMath.statBonuses(config, state(data.uuid())).get(stat);
            if (b != null && b > 0) out.accept(Modifier.additive("runes", "runes", stat, b));
        });
        Bukkit.getScheduler().runTaskTimer(plugin, this::autoRoll, 20L, 1L);
    }

    public RuneConfig config() { return config; }

    public RuneState state(java.util.UUID id) { return store().state(id, RuneState.COMPONENT); }

    private ProfileStore store() { return plugin.profiles(); }

    public void addLuckSource(ToDoubleFunction<PlayerData> s) { luckSources.add(s); }

    public void addEnergySource(ToDoubleFunction<PlayerData> s) { energySources.add(s); }

    public boolean unlocked(PlayerData data) { return plugin.realms().unlocked(data, FEATURE); }

    public double luck(PlayerData data) {
        // engine stat rune_luck (Dao of Fate, Eye of Heaven, constellations ...): its additive bonus adds to luck
        double extra = plugin.multipliers().stat(data, "rune_luck") - 1;
        for (var s : luckSources) extra += s.applyAsDouble(data);
        return RuneMath.luck(config, state(data.uuid()), extra);
    }

    // ------------------------------------------------------------------ energy

    private void onAction(GameAction a) {
        if (!unlocked(a.data())) return;
        double e = config.energyPerAction() * (a.passive() ? config.afkEnergyFactor() : 1)
                * plugin.multipliers().stat(a.data(), "rune_energy");
        for (var s : energySources) e *= Math.max(0, s.applyAsDouble(a.data()));
        RuneState st = state(a.player().getUniqueId());
        long before = st.rolls;
        RuneMath.addEnergy(config, st, e);
        store().markDirty(a.player().getUniqueId());
        if (st.rolls > before && st.rolls == config.maxStoredRolls() && !st.auto) {
            a.player().sendActionBar(Text.parse("<#7DF0C4>Your rune bank is full <gray>(" + st.rolls + " rolls) <dark_gray>/runes"));
        }
    }

    /** Rune energy from another system (Jade Fortune). Nothing happens before runes are unlocked. */
    public void grantEnergy(Player p, double energy) {
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (data == null || !unlocked(data)) return;
        RuneMath.addEnergy(config, state(p.getUniqueId()), energy);
        store().markDirty(p.getUniqueId());
    }

    // ------------------------------------------------------------------ rolling

    /** Rolls up to {@code count} stored rolls for a player and reports the result. Returns runes found. */
    public List<RuneMath.Found> roll(Player p, long count, boolean quiet) {
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (data == null) return List.of();
        RuneState st = state(p.getUniqueId());
        List<RuneMath.Found> found = RuneMath.roll(config, st, count, luck(data),
                realm -> plugin.realms().ladder().indexOf(realm) <= plugin.realms().of(data).realmIndex(), random);
        if (found.isEmpty()) return found;
        store().markDirty(p.getUniqueId());
        plugin.multipliers().invalidate(data);
        if (plugin.bus() != null) plugin.bus().publishRunes(p, found.size());
        RuneMath.Found best = found.get(0);
        for (RuneMath.Found f : found) if (f.rarity().index() > best.rarity().index()) best = f;
        // one announcement per roll (the best find), however many announce-worthy runes a bulk roll found
        long notable = found.stream().filter(f -> f.rarity().announce()).count();
        if (best.rarity().announce()) announce(p, best, notable - 1);
        // Mythic and rarer runes carry Spirit Essence
        if (plugin.essence() != null) for (RuneMath.Found f : found) if (f.rarity().index() >= 5) plugin.essence().add(p.getUniqueId(), 3.0 * (f.rarity().index() - 4));
        if (!quiet || best.rarity().index() >= 3) {
            p.playSound(p.getLocation(), best.rarity().index() >= 4 ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.BLOCK_AMETHYST_BLOCK_CHIME,
                    0.7f, 1.0f + 0.1f * best.rarity().index());
        }
        if (!quiet) {
            p.sendActionBar(Text.parse("<gray>" + found.size() + " rune" + (found.size() == 1 ? "" : "s") + " · best: <" + best.rarity().color() + ">"
                    + best.rarity().name() + " " + best.family().name().replace(" Runes", "") + " Rune"));
        }
        return found;
    }

    private void announce(Player p, RuneMath.Found f, long more) {
        String name = "<" + f.rarity().color() + "><bold>" + f.rarity().name() + "</bold> " + f.family().name().replace(" Runes", "") + " Rune"
                + (more > 0 ? " <gray>(and " + more + " more rare runes)" : "");
        p.showTitle(net.kyori.adventure.title.Title.title(Text.parse(name), Text.parse("<gray>A rare discovery!")));
        if (plugin.fx() != null) plugin.fx().play(RuneDiscoveryFx.create(f), p, p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(2.5)));
        Notify.broadcast(plugin, Toggle.JACKPOT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                + "<white>" + p.getName() + " <gray>discovered a " + name + "<gray>!"));
    }

    /** Auto rolling: each player with it on uses one stored roll every interval. */
    private void autoRoll() {
        int now = Bukkit.getCurrentTick();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!store().isLoaded(p.getUniqueId())) continue;
            RuneState st = state(p.getUniqueId());
            if (!st.auto || st.rolls <= 0) continue;
            Integer last = lastAutoTick.get(p.getUniqueId());
            if (last != null && now - last < config.autoRollIntervalTicks() && now >= last) continue;
            lastAutoTick.put(p.getUniqueId(), now);
            roll(p, 1, true);
        }
    }

    public void toggleAuto(Player p) {
        RuneState st = state(p.getUniqueId());
        st.auto = !st.auto;
        store().markDirty(p.getUniqueId());
    }

    // ------------------------------------------------------------------ upgrades

    public Currency upgradeCurrency() {
        try {
            return Currency.valueOf(config.upgradeCurrency());
        } catch (IllegalArgumentException e) {
            return Currency.TOKENS;
        }
    }

    /** Buys up to {@code levels} levels of an upgrade. Returns levels bought (0 = maxed or can't afford). */
    public int buy(Player p, String upgrade, int levels) {
        PlayerData data = plugin.data().get(p.getUniqueId());
        RuneConfig.Upgrade u = config.upgrades().get(upgrade);
        if (data == null || u == null) return 0;
        RuneState st = state(p.getUniqueId());
        Currency cur = upgradeCurrency();
        int bought = 0;
        while (bought < levels && st.level(upgrade) < u.max()) {
            double cost = u.costAt(st.level(upgrade));
            if (!data.has(cur, cost)) break;
            data.take(cur, cost);
            st.upgrades.merge(upgrade, 1, Integer::sum);
            bought++;
        }
        if (bought > 0) {
            store().markDirty(p.getUniqueId());
            plugin.multipliers().invalidate(data);
            // the cost (player data) and the level (profile) live in two stores with different autosave timers:
            // save both now, so a crash can't keep the level and refund the cost
            plugin.data().save(data);
            store().save(p.getUniqueId());
        }
        return bought;
    }

    /** Admin / dev: add stored rolls (ignores the bank cap). */
    public void giveRolls(java.util.UUID id, long n) {
        store().edit(id, RuneState.COMPONENT, s -> s.rolls = Math.max(0, s.rolls + n));
    }

    public String describeUpgrade(RuneState st, String key) {
        RuneConfig.Upgrade u = config.upgrades().get(key);
        int lv = st.level(key);
        return switch (key) {
            case "luck" -> "x" + Format.compact(1 + u.effect() * lv) + " luck";
            case "bulk" -> (1 + (int) Math.round(u.effect() * lv)) + " runes per roll";
            case "speed" -> Format.compact(RuneMath.energyPerRoll(config, st)) + " energy per roll";
            default -> "x" + Format.compact(1 + u.effect() * lv) + " rune value";
        };
    }

    // ------------------------------------------------------------------ showroom

    public void registerShowroom(Showroom showroom) {
        String rar = "<" + String.join("|", config.rarities().stream().map(RuneConfig.Rarity::key).toList()) + ">";
        String fam = "<" + String.join("|", config.families().stream().map(RuneConfig.Family::key).toList()) + ">";
        showroom.register("rune", "discover", "Play a rune discovery (rarity, family) without granting it", (p, a) -> {
            RuneConfig.Rarity r = config.rarity(a.length > 0 ? a[0] : "legendary");
            RuneConfig.Family f = config.family(a.length > 1 ? a[1] : "qi");
            if (r == null || f == null) throw new IllegalArgumentException("unknown rarity or family");
            plugin.fx().play(RuneDiscoveryFx.create(new RuneMath.Found(f, r)), p,
                    p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(2.5)));
            p.sendActionBar(Text.parse("<" + r.color() + ">" + r.name() + " " + f.name()));
        }, rar, fam);
        showroom.register("rune", "menu", "Open the Runes menu", (p, a) -> new RuneMenu(plugin, p).open());
        showroom.register("rune", "rolls", "Add stored rolls to yourself", (p, a) -> {
            giveRolls(p.getUniqueId(), a.length > 0 ? Long.parseLong(a[0]) : 100);
            p.sendActionBar(Text.parse("<green>Rolls added"));
        }, "[n]");
    }
}
