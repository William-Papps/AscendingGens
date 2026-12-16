package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerExpChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Levels and prestige. Farming gives XP, XP gives Levels (never spent). Every prestige needs one band of
 * levels (gameplay.yml prestige.levels-per-prestige) plus Money and Tokens.
 * Economy overhaul: all three costs come from {@link com.abyssalgens.economy.PrestigeCurve} (closed-form cumulative
 * curves): a prestige's price no longer depends on your unlocked ore or prestige multi, and /prestige max prices and
 * pays any number of prestiges in one O(log n) step. Prestige has no cap.
 * Also draws the boss bar with the % to the next prestige and puts the Level on the vanilla XP bar.
 */
public final class Leveling implements Listener {

    private final AbyssalGens plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, Long> lastBar = new HashMap<>();
    private final Map<UUID, Long> lastLevelMessage = new HashMap<>();

    public Leveling(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private GameplaySettings s() {
        return plugin.gameplay();
    }

    public int maxPrestige() {
        return s().maxPrestige;
    }

    /** Economy overhaul: every prestige cost (gameplay.yml prestige.curve). */
    public com.abyssalgens.economy.PrestigeCurve curve() {
        return s().curve;
    }

    /** Multiplier on every reward from prestige (1.0 at P0). */
    public double prestigeMultiplier(int prestige) {
        return 1 + prestige * s().prestigeMultiplier / 100.0;
    }

    /** Prestige Points earned from reaching `prestige` (1 every 10 prestiges by default). */
    public long pointsFor(int prestige) {
        return (long) (Math.max(0, prestige) / s().prestigePointsEvery) * s().prestigePoints;
    }

    /** Generator slots earned from reaching `prestige` (economy overhaul: gameplay.yml prestige.slots). */
    public int genSlotsFor(int prestige) {
        return com.abyssalgens.economy.GenEconomy.prestigeSlots(s().slotMode, prestige, s().slotA, s().slotB);
    }

    /** The slots the OLD rule (1 every gen-slot-every prestiges) gave: used once to migrate players. */
    public int legacyGenSlotsFor(int prestige) {
        return com.abyssalgens.economy.GenEconomy.prestigeSlots(com.abyssalgens.economy.GenEconomy.SlotMode.LINEAR,
                prestige, s().prestigeSlotReward, s().prestigeSlotEvery);
    }

    // ------------------------------------------------------------------ levels

    /** Levels in one prestige band (economy overhaul: the same for every prestige). */
    public int levelFor(int prestige) {
        return curve().levels();
    }

    /** XP to go from `from` levels to `from + count` levels while at `prestige`. */
    public double levelsCost(int prestige, int from, long count) {
        return curve().levelsXp(prestige, from, count);
    }

    /** XP for level `level` -> `level + 1` while at `prestige`. */
    public double xpForLevel(int prestige, int level) {
        return levelsCost(prestige, level, 1);
    }

    /** XP for the player's next level. */
    public double xpForNext(PlayerData data) {
        return xpForLevel(data.prestige(), Math.min(data.level(), levelFor(data.prestige()) - 1));
    }

    // ------------------------------------------------------------------ prestige costs

    /** Money the prestige from `prestige` to `prestige + 1` costs. */
    public double moneyCost(int prestige) {
        return curve().moneyCost(prestige);
    }

    /** Tokens the prestige from `prestige` to `prestige + 1` costs. */
    public double tokenCost(int prestige) {
        return curve().tokenCost(prestige);
    }

    /** Money + Tokens for the next `count` prestiges starting at `from` (index 0 Money, 1 Tokens). Exact, O(1). */
    public double[] costFor(int from, long count) {
        long n = Math.max(0, Math.min(count, (long) maxPrestige() - from));
        return new double[]{curve().moneyCurve().range(from, n), curve().tokenCurve().range(from, n)};
    }

    /** What /prestige max would do right now (O(log n): safe for millions of prestiges). */
    public com.abyssalgens.economy.PrestigeCurve.Plan plan(PlayerData data, long limit) {
        return curve().plan(data.prestige(), clampLevel(data), data.xp(), data.get(Currency.MONEY), data.get(Currency.TOKENS),
                Math.min(limit, (long) maxPrestige() - data.prestige()));
    }

    /** How many prestiges in a row the player can do now (levels, Money and Tokens). */
    public long available(PlayerData data) {
        return plan(data, Long.MAX_VALUE).count();
    }

    private int clampLevel(PlayerData data) {
        return Math.max(0, Math.min(data.level(), levelFor(data.prestige())));
    }

    /** Whether the player has the level for the next prestige (costs not counted). */
    public boolean levelReady(PlayerData data) {
        return data.prestige() < maxPrestige() && data.level() >= levelFor(data.prestige());
    }

    public boolean canPrestige(PlayerData data) {
        // fast path (this runs after rewards): one prestige must be affordable before sizing a bulk plan
        int p = data.prestige();
        if (p >= maxPrestige() || data.level() < levelFor(p)) return false;
        if (!data.has(Currency.MONEY, moneyCost(p)) || !data.has(Currency.TOKENS, tokenCost(p))) return false;
        return true;
    }

    public boolean autoPrestige(PlayerData data) {
        return data.autoPrestige() == null ? s().autoPrestigeDefault : data.autoPrestige();
    }

    /** Progress to the next prestige, 0..1 (1 = ready): the slowest of Level, Money and Tokens. */
    public double progress(PlayerData data) {
        int p = data.prestige();
        if (p >= maxPrestige()) return 1;
        int target = levelFor(p);
        double band = levelsCost(p, 0, target);
        double levels = data.level() >= target ? 1
                : (levelsCost(p, 0, data.level()) + Math.min(data.xp(), xpForNext(data))) / Math.max(1e-300, band);
        double mc = moneyCost(p), tc = tokenCost(p);
        double money = mc <= 0 ? 1 : data.get(Currency.MONEY) / mc;
        double tokens = tc <= 0 ? 1 : data.get(Currency.TOKENS) / tc;
        double v = Math.min(levels, Math.min(money, tokens));
        return Double.isNaN(v) ? 0 : Math.max(0, Math.min(1, v));
    }

    /** Turns XP into levels, up to the level the next prestige needs (extra XP is kept). O(log levels). */
    private void levelUp(PlayerData data) {
        int p = data.prestige();
        int target = levelFor(p);
        if (data.level() > target) data.level(target); // old saves had 20 + 5 x prestige levels per band
        if (data.level() >= target) {
            if (p >= maxPrestige()) data.xp(0);
            return;
        }
        int more = curve().levelsAffordable(p, data.level(), data.xp());
        if (more <= 0) return;
        double cost = levelsCost(p, data.level(), more);
        data.level(data.level() + more);
        data.xp(Math.max(0, data.xp() - cost));
        if (data.level() >= target && p >= maxPrestige()) data.xp(0);
    }

    public void addXp(Player player, PlayerData data, double amount) {
        if (!(amount > 0) || Double.isInfinite(amount)) return;
        data.xp(com.abyssalgens.economy.Num.balance(data.xp() + amount));
        settle(player, data, true);
    }

    /** Turns XP into levels, auto prestiges if on, and updates the bars. */
    public void settle(Player player, PlayerData data, boolean feedback) {
        int startLevel = data.level();
        levelUp(data);
        int level = data.level();
        if (feedback && level > startLevel && data.on(com.abyssalgens.data.Toggle.LEVEL_UP)) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.4f, 1.6f);
            // at most one chat line every 3s, so fast early levels don't flood chat
            long now = System.currentTimeMillis();
            Long last = lastLevelMessage.get(player.getUniqueId());
            if (last == null || now - last >= 3000) {
                lastLevelMessage.put(player.getUniqueId(), now);
                int gained = level - startLevel;
                player.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                                + "<gradient:#3DDC84:#5EE6B0><bold>LEVEL UP!</bold></gradient> <gray>You are now <white>Level <lvl>"
                                + (gained > 1 ? " <dark_gray>(+<n>)" : ""),
                        Text.ph("lvl", Format.full(level)), Text.ph("n", Format.full(gained))));
            }
        }

        // Economy overhaul: the plan is O(log n), so checking it on every reward is cheap. Auto prestige only runs
        // when the level band is full (the common case "still levelling" costs nothing).
        boolean ready = levelReady(data) && canPrestige(data);
        if (ready && autoPrestige(data)) {
            prestige(player, data, Long.MAX_VALUE, true);
        } else if (ready && !data.prestigeReady()) {
            data.prestigeReady(true);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
            player.showTitle(Title.title(
                    Text.parse("<gradient:#7DF0C4:#B388FF><bold>PRESTIGE READY"),
                    Text.parse("<gray>Type <white>/prestige<gray> to rank up")));
        } else if (!ready) {
            data.prestigeReady(false);
        }
        updateBar(player, data, level != startLevel);
    }

    /**
     * Prestiges as many times as the player can afford (at most `limit`), in ONE step: the whole bulk is priced with
     * the closed-form curve and paid at once, so /prestige max with a million affordable prestiges costs the same
     * few calculations as one. Returns how many were done.
     */
    public long prestige(Player player, PlayerData data, long limit, boolean auto) {
        int start = data.prestige();
        levelUp(data);
        com.abyssalgens.economy.PrestigeCurve.Plan plan = plan(data, limit);
        long done = plan.count();
        if (done <= 0) return 0;
        // re-check and pay atomically: if anything can't be paid, nothing changes
        if (!data.has(Currency.MONEY, plan.money()) || !data.has(Currency.TOKENS, plan.tokens()) || data.xp() < plan.xp()) return 0;
        data.take(Currency.MONEY, plan.money());
        data.take(Currency.TOKENS, plan.tokens());
        data.xp(Math.max(0, data.xp() - plan.xp()));
        data.prestige((int) Math.min(maxPrestige(), start + done));
        data.level(0);
        levelUp(data); // leftover XP becomes levels of the new band
        double spentMoney = plan.money(), spentTokens = plan.tokens();
        int p = data.prestige();
        data.prestigeReady(false);
        plugin.multipliers().invalidate(data);

        // Prestiges no longer give Credits: Credits come from milestones (and the store) only.
        long points = pointsFor(p) - pointsFor(start);
        if (points > 0) data.prestigePoints(data.prestigePoints() + points);
        int slots = genSlotsFor(p) - genSlotsFor(start);
        if (slots > 0) {
            data.genSlotsMax(data.genSlotsMax() + slots);
            plugin.islands().syncSlots(player);
        }

        // a breakthrough ceremony has the screen and shows the new realm itself
        boolean ceremony = plugin.realms() != null && plugin.realms().ceremony(player, start, p);
        if (!ceremony) player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, auto ? 0.5f : 1f, 1f);
        if (!ceremony) player.showTitle(Title.title(
                Text.parse("<gradient:#7DF0C4:#B388FF:#F2C14E><bold>PRESTIGE <p>", Text.ph("p", Format.full(p))),
                Text.parse(done > 1 ? "<gray>+<white><n><gray> prestiges · rewards <white>x<mult>"
                                : "<gray>All rewards are now <white>x<mult>",
                        Text.ph("n", Format.full(done)), Text.ph("mult", Format.compact(prestigeMultiplier(p)))),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(auto ? 1000 : 2000), Duration.ofMillis(300))));
        // auto prestige would flood chat: it announces round numbers only (every 10 early, every 1,000 / 100,000 later)
        if (!auto || announceStep(start) < announceStep(p)) {
            com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.PRESTIGE_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<#5EE6B0><player> <gray>reached <gradient:#7DF0C4:#F2C14E><bold>Prestige <p></bold></gradient><gray>!",
                    Text.ph("player", player.getName()), Text.ph("p", Format.full(p))));
        }
        if (!auto) {
            Text.send(plugin, player, "<gray>Prestige cost: <#3DDC84>◆<m> <dark_gray>+ " + Currency.TOKENS.tag() + Currency.TOKENS.symbol() + "<t>",
                    Text.ph("m", Format.compact(spentMoney)), Text.ph("t", Format.compact(spentTokens)));
        }
        if (points > 0 && !auto) {
            Text.send(plugin, player, "<gray>Prestige reward: <#FFB74D>+<amount> Prestige Point<s> <dark_gray>(/pshop)",
                    Text.ph("amount", Format.full(points)), Text.ph("s", points == 1 ? "" : "s"));
        }
        if (slots > 0 && data.on(com.abyssalgens.data.Toggle.GEN_SLOT_MESSAGES)) { // off by default (/toggles)
            Text.send(plugin, player, "<gray>Prestige reward: <#5EE6B0>+<amount> Generator Slot<s> <dark_gray>(<max> total)",
                    Text.ph("amount", slots), Text.ph("s", slots == 1 ? "" : "s"), Text.ph("max", data.genSlotsTotal()));
        }
        autoSelect(player, data, start, p);
        if (plugin.realms() != null) plugin.realms().onPrestige(player, start, p, auto); // AscendingGens: stage / breakthrough
        if (plugin.rings() != null) plugin.rings().prestiged(player, data, start, p); // 25B: new ring zones
        plugin.tools().refresh(player);
        updateBar(player, data, true);
        return done;
    }

    /** Which "round number" bucket a prestige is in for broadcasts: tens below 1K, thousands below 100K, then 100Ks. */
    private static long announceStep(int p) {
        if (p < 1_000) return p / 10;
        if (p < 100_000) return 1_000 + p / 1_000;
        return 2_000 + p / 100_000;
    }

    /** 16A: a prestige that unlocks a better ore / crop / fish switches to it (Toggle AUTO_SELECT, on by default). */
    private void autoSelect(Player player, PlayerData data, int from, int to) {
        if (!data.on(com.abyssalgens.data.Toggle.AUTO_SELECT)) return;
        boolean changed = false;
        for (ToolMode mode : ToolMode.values()) {
            Tier before = null, now = null;
            for (Tier t : plugin.selectors().tiers(mode)) {
                if (t.prestige() <= from) before = t;
                if (t.prestige() <= to) now = t;
            }
            if (now == null || now == before) continue;
            data.select(mode, now.id());
            changed = true;
            Text.send(plugin, player, "<gray>Unlocked and switched to <#5EE6B0><tier><gray>! <dark_gray>(/toggles to turn off)",
                    Text.ph("tier", now.name()));
        }
        if (changed) plugin.views().refresh(player);
    }

    // ------------------------------------------------------------------ bars

    /** Redraws the boss bar and XP bar (at most 4 times a second unless forced). */
    public void updateBar(Player player, PlayerData data, boolean force) {
        long now = System.currentTimeMillis();
        Long last = lastBar.get(player.getUniqueId());
        if (!force && last != null && now - last < 250) return;
        lastBar.put(player.getUniqueId(), now);

        if (s().vanillaXpBar) {
            player.setLevel(Math.min(Integer.MAX_VALUE, data.level()));
            player.setExp((float) Math.max(0, Math.min(0.999, data.xp() / xpForNext(data))));
        }
        BossBar bar = bars.get(player.getUniqueId());
        if (!s().progressBar || com.ascendinggens.present.Presentation.hidesPrestigeBar(player)) {
            if (bar != null) {
                player.hideBossBar(bar);
                bars.remove(player.getUniqueId());
            }
            return;
        }
        double progress = progress(data);
        int p = data.prestige();
        String text;
        String realm = plugin.realms() == null ? "" : plugin.realms().shortTag(plugin.realms().of(data)) + " <dark_gray>· ";
        if (p >= maxPrestige()) {
            text = "<gold><bold>MAX PRESTIGE</bold> <gray>· Level <white>" + Format.full(data.level());
        } else if (progress >= 1) {
            text = "<green><bold>PRESTIGE READY!</bold> <gray>Level <white>" + Format.full(data.level())
                    + " <dark_gray>· <yellow>/prestige";
        } else if (levelReady(data)) {
            // Phase 12A: level done, still saving up Money / Tokens
            double needM = Math.max(0, moneyCost(p) - data.get(Currency.MONEY));
            double needT = Math.max(0, tokenCost(p) - data.get(Currency.TOKENS));
            text = "<#B388FF>Prestige <white>" + Format.full(p + 1) + " <dark_gray>· <green>Level ready <dark_gray>· <gray>Need"
                    + (needM > 0 ? " <#3DDC84>◆" + Format.compact(needM) : "")
                    + (needT > 0 ? " " + Currency.TOKENS.tag() + Currency.TOKENS.symbol() + Format.compact(needT) : "")
                    + " <dark_gray>· <aqua>" + Format.compact(Math.floor(progress * 1000) / 10) + "%";
        } else {
            text = "<#B388FF>Prestige <white>" + Format.full(p) + " <dark_gray>➜ <#B388FF>" + Format.full(p + 1)
                    + " <dark_gray>· <gray>Level <white>" + Format.full(data.level()) + "<dark_gray>/" + Format.full(levelFor(p))
                    + " <dark_gray>· <aqua>" + Format.compact(Math.floor(progress * 1000) / 10) + "%";
        }
        text = realm + text;
        BossBar.Color color = progress >= 1 ? BossBar.Color.GREEN : BossBar.Color.PURPLE;
        if (bar == null) {
            bar = BossBar.bossBar(Text.parseFresh(text), (float) progress, color, BossBar.Overlay.NOTCHED_10);
            bars.put(player.getUniqueId(), bar);
            player.showBossBar(bar);
        } else {
            // 28A: the text is only parsed again when it changed (this runs up to 4 times a second while earning)
            if (!text.equals(barText.get(player.getUniqueId()))) bar.name(Text.parseFresh(text));
            bar.progress((float) progress);
            bar.color(color);
        }
        barText.put(player.getUniqueId(), text);
    }

    private final Map<java.util.UUID, String> barText = new java.util.HashMap<>();

    /** Called after /abyss reload. */
    public void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data != null) settle(player, data, false);
        }
    }

    public void shutdown() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            BossBar bar = bars.get(player.getUniqueId());
            if (bar != null) player.hideBossBar(bar);
        }
        bars.clear();
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // a tick later, so the player's data is ready and the client accepts the boss bar
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data != null) settle(player, data, false);
        }, 5L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        bars.remove(event.getPlayer().getUniqueId());
        lastBar.remove(event.getPlayer().getUniqueId());
        barText.remove(event.getPlayer().getUniqueId());
    }

    /** Vanilla XP (orbs, smelting ...) must not change the level shown on the XP bar. */
    @EventHandler
    public void onVanillaXp(PlayerExpChangeEvent event) {
        if (s().vanillaXpBar) event.setAmount(0);
    }
}
