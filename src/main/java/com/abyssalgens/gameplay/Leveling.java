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
 * Levels and prestige. Farming gives XP, XP gives Levels (never spent). Prestige 1 needs Level 20,
 * every next prestige needs 5 more (25, 30 ...), so a high level can prestige many times at once.
 * One prestige's levels take about cost-in-crops crops of your best crop (with your prestige multi),
 * more at high prestige (14A xp hardness); inside a prestige every level costs more than the last.
 * Prestige has no cap (14A).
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

    /** Multiplier on every reward from prestige (1.0 at P0). */
    public double prestigeMultiplier(int prestige) {
        return 1 + prestige * s().prestigeMultiplier / 100.0;
    }

    /** Prestige Points earned from reaching `prestige` (1 every 10 prestiges by default). */
    public long pointsFor(int prestige) {
        return (long) (Math.max(0, prestige) / s().prestigePointsEvery) * s().prestigePoints;
    }

    /** Generator slots earned from reaching `prestige` (1 every 3 prestiges by default). */
    public int genSlotsFor(int prestige) {
        return Math.max(0, prestige) / s().prestigeSlotEvery * s().prestigeSlotReward;
    }

    // ------------------------------------------------------------------ levels

    /** Level needed to go from `prestige` to `prestige + 1` (20, 25, 30 ...). */
    public int levelFor(int prestige) {
        return s().firstLevel + s().levelStep * Math.max(0, prestige);
    }

    /** XP for one whole prestige's worth of levels, starting at `prestige`. */
    private double bandCost(int prestige) {
        List<Tier> crops = plugin.selectors().tiers(ToolMode.HOE);
        double best = 0;
        for (Tier t : crops) {
            if (t.prestige() > prestige) break;
            best = Math.max(best, t.reward(Reward.XP));
        }
        if (best <= 0) best = 1;
        // 14A: high prestiges take more XP: x (1 + prestige / xp-hardness-scale) ^ xp-hardness-power
        double hardness = Math.pow(1 + Math.max(0, prestige) / s().xpHardnessScale, s().xpHardnessPower);
        // 29A: XP climbs hardness ^ xp-curve (0.5 = half as steeply as the money/token prestige costs)
        return s().prestigeCostCrops * best * prestigeMultiplier(prestige) * hardness * Math.pow(hardness(prestige), s().xpCurve);
    }

    /**
     * 16A: how much harder prestige `prestige` is than P0: (1 + p / ease) ^ (ease x ln(growth)).
     * Each step starts at ~growth (1.3x) and slowly eases off, so P1,000,000 stays finite.
     */
    public double hardness(int prestige) {
        double ease = s().hardnessEase;
        return Math.pow(1 + Math.max(0, prestige) / ease, ease * Math.log(s().hardnessGrowth));
    }

    /**
     * 14A: every level costs more than the one before it. Level L (0-based) of a prestige weighs
     * 1 + level-growth x L / levels, so the last level costs (1 + level-growth) x the first one.
     * XP of one weight unit at `prestige`.
     */
    private double unit(int prestige) {
        int t = levelFor(prestige);
        double sum = t + s().levelGrowth * (t - 1) / 2.0;
        return bandCost(prestige) / Math.max(1, sum);
    }

    /** XP to go from `from` levels to `from + count` levels while at `prestige`. */
    public double levelsCost(int prestige, int from, long count) {
        if (count <= 0) return 0;
        return levelsCost(unit(prestige), levelFor(prestige), from, count);
    }

    private double levelsCost(double unit, double t, int from, long count) {
        if (count <= 0) return 0;
        double steps = count * (double) from + count * (count - 1) / 2.0;
        return unit * (count + s().levelGrowth / t * steps);
    }

    /** How many levels `xp` buys starting at level `from` (at most `room`). */
    private long affordable(int prestige, int from, double xp, long room) {
        double unit = unit(prestige);
        int t = levelFor(prestige);
        long low = 0, high = Math.max(0, room);
        while (low < high) {
            long mid = (low + high + 1) >>> 1;
            if (levelsCost(unit, t, from, mid) <= xp) low = mid; else high = mid - 1;
        }
        return low;
    }

    /** XP for level `level` -> `level + 1` while at `prestige`. */
    public double xpForLevel(int prestige, int level) {
        return levelsCost(prestige, level, 1);
    }

    /** XP for the player's next level. */
    public double xpForNext(PlayerData data) {
        return xpForLevel(data.prestige(), data.level());
    }

    // ------------------------------------------------------------------ Phase 12A: prestige costs

    /**
     * Money the prestige from `prestige` to `prestige + 1` costs.
     * Slow curve: money-start x (1 + prestige / money-scale) ^ money-power  ($5 at P0, ~$500T at P100k).
     */
    public double moneyCost(int prestige) {
        if (s().prestigeMoneyStart <= 0) return 0;
        return Math.ceil(s().prestigeMoneyStart * Math.pow(1 + prestige / s().prestigeMoneyScale, s().prestigeMoneyPower)
                * hardness(prestige));
    }

    /** 16A: Tokens the prestige costs: token-blocks x best unlocked ore's Tokens x prestige multi x hardness. */
    public double tokenCost(int prestige) {
        if (s().tokenCostBlocks <= 0) return 0;
        double best = 0;
        for (Tier t : plugin.selectors().tiers(ToolMode.PICKAXE)) {
            if (t.prestige() > prestige) break;
            best = Math.max(best, t.reward(Reward.TOKENS));
        }
        if (best <= 0) best = 1;
        return Math.ceil(s().tokenCostBlocks * best * prestigeMultiplier(prestige) * hardness(prestige));
    }

    /** Money + Tokens for the next `count` prestiges starting at `from` (index 0 Money, 1 Tokens). */
    public double[] costFor(int from, long count) {
        double m = 0, t = 0;
        for (long i = 0; i < count && from + i < maxPrestige(); i++) {
            m += moneyCost((int) (from + i));
            t += tokenCost((int) (from + i));
        }
        return new double[]{m, t};
    }

    /** How many prestiges in a row the player can do now (levels, Money and Tokens), at most 1000. */
    public long available(PlayerData data) {
        int p = data.prestige();
        int level = data.level();
        double xp = data.xp();
        double money = data.get(Currency.MONEY), tokens = data.get(Currency.TOKENS);
        long count = 0;
        while (p < maxPrestige() && count < 1000) {
            double mc = moneyCost(p), tc = tokenCost(p);
            if (money < mc || tokens < tc) break;
            int target = levelFor(p);
            if (level < target) {
                long more = affordable(p, level, xp, target - level);
                xp -= levelsCost(p, level, more);
                level += (int) more;
            }
            if (level < target) break;
            money -= mc;
            tokens -= tc;
            count++;
            p++;
            level = 0;
        }
        return count;
    }

    /** Whether the player has the level for the next prestige (costs not counted). */
    public boolean levelReady(PlayerData data) {
        return data.prestige() < maxPrestige() && data.level() >= levelFor(data.prestige());
    }

    public boolean canPrestige(PlayerData data) {
        return available(data) > 0;
    }

    public boolean autoPrestige(PlayerData data) {
        return data.autoPrestige() == null ? s().autoPrestigeDefault : data.autoPrestige();
    }

    /** Progress to the next prestige, 0..1 (1 = ready). */
    public double progress(PlayerData data) {
        int p = data.prestige();
        if (p >= maxPrestige()) return 1;
        int target = levelFor(p);
        double band = levelsCost(p, 0, target);
        double levels = data.level() >= target ? 1
                : (levelsCost(p, 0, data.level()) + Math.min(data.xp(), xpForNext(data))) / Math.max(1e-9, band);
        // Phase 12A: the slowest of Level, Money and Tokens
        double mc = moneyCost(p), tc = tokenCost(p);
        double money = mc <= 0 ? 1 : data.get(Currency.MONEY) / mc;
        double tokens = tc <= 0 ? 1 : data.get(Currency.TOKENS) / tc;
        return Math.max(0, Math.min(1, Math.min(levels, Math.min(money, tokens))));
    }

    /** Turns XP into levels, up to the level the next prestige needs (extra XP is kept). */
    private void levelUp(PlayerData data) {
        int p = data.prestige();
        int target = levelFor(p);
        if (data.level() >= target) {
            if (p >= maxPrestige()) data.xp(0);
            return;
        }
        long more = affordable(p, data.level(), data.xp(), target - data.level());
        if (more <= 0) return;
        double cost = levelsCost(p, data.level(), more);
        data.level(data.level() + (int) more);
        data.xp(Math.max(0, data.xp() - cost));
        if (data.level() >= target && p >= maxPrestige()) data.xp(0);
    }

    public void addXp(Player player, PlayerData data, double amount) {
        if (amount <= 0) return;
        data.xp(data.xp() + amount);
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
                                + "<gradient:#3DDC84:#00E5FF><bold>LEVEL UP!</bold></gradient> <gray>You are now <white>Level <lvl>"
                                + (gained > 1 ? " <dark_gray>(+<n>)" : ""),
                        Text.ph("lvl", Format.full(level)), Text.ph("n", Format.full(gained))));
            }
        }

        boolean ready = canPrestige(data);
        if (ready && autoPrestige(data)) {
            prestige(player, data, Long.MAX_VALUE, true);
        } else if (ready && !data.prestigeReady()) {
            data.prestigeReady(true);
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
            player.showTitle(Title.title(
                    Text.parse("<gradient:#00F5FF:#B388FF><bold>PRESTIGE READY"),
                    Text.parse("<gray>Type <white>/prestige<gray> to rank up")));
        } else if (!ready) {
            data.prestigeReady(false);
        }
        updateBar(player, data, level != startLevel);
    }

    /**
     * Prestiges as many times as the player's level allows (at most `limit`). Returns how many were done.
     */
    public long prestige(Player player, PlayerData data, long limit, boolean auto) {
        int start = data.prestige();
        long done = 0;
        // one at a time: each prestige resets the level to 0, then leftover XP is turned into new levels
        double spentMoney = 0, spentTokens = 0;
        while (done < limit && data.prestige() < maxPrestige() && data.level() >= levelFor(data.prestige())) {
            double mc = moneyCost(data.prestige()), tc = tokenCost(data.prestige());
            if (!data.has(Currency.MONEY, mc) || !data.has(Currency.TOKENS, tc)) break;
            data.take(Currency.MONEY, mc);
            data.take(Currency.TOKENS, tc);
            spentMoney += mc;
            spentTokens += tc;
            data.prestige(data.prestige() + 1);
            data.level(0);
            levelUp(data);
            done++;
        }
        if (done <= 0) return 0;
        int p = data.prestige();
        data.prestigeReady(false);

        // Prestiges no longer give Credits: Credits come from milestones (and the store) only.
        long points = pointsFor(p) - pointsFor(start);
        if (points > 0) data.prestigePoints(data.prestigePoints() + points);
        int slots = genSlotsFor(p) - genSlotsFor(start);
        if (slots > 0) {
            data.genSlotsMax(data.genSlotsMax() + slots);
            plugin.islands().syncSlots(player);
        }

        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, auto ? 0.5f : 1f, 1f);
        player.showTitle(Title.title(
                Text.parse("<gradient:#00F5FF:#B388FF:#0066FF><bold>PRESTIGE <p>", Text.ph("p", Format.full(p))),
                Text.parse(done > 1 ? "<gray>+<white><n><gray> prestiges · rewards <white>x<mult>"
                                : "<gray>All rewards are now <white>x<mult>",
                        Text.ph("n", Format.full(done)), Text.ph("mult", Format.compact(prestigeMultiplier(p)))),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(auto ? 1000 : 2000), Duration.ofMillis(300))));
        // auto prestige would flood chat, so it only announces every 10th prestige
        if (!auto || p / 10 > start / 10) {
            com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.PRESTIGE_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<#00E5FF><player> <gray>reached <gradient:#00F5FF:#0066FF><bold>Prestige <p></bold></gradient><gray>!",
                    Text.ph("player", player.getName()), Text.ph("p", Format.full(p))));
        }
        if (!auto) {
            Text.send(plugin, player, "<gray>Prestige cost: <#3DDC84>$<m> <dark_gray>+ " + Currency.TOKENS.tag() + Currency.TOKENS.symbol() + "<t>",
                    Text.ph("m", Format.compact(spentMoney)), Text.ph("t", Format.compact(spentTokens)));
        }
        if (points > 0 && !auto) {
            Text.send(plugin, player, "<gray>Prestige reward: <#FFB74D>+<amount> Prestige Point<s> <dark_gray>(/pshop)",
                    Text.ph("amount", Format.full(points)), Text.ph("s", points == 1 ? "" : "s"));
        }
        if (slots > 0 && data.on(com.abyssalgens.data.Toggle.GEN_SLOT_MESSAGES)) { // off by default (/toggles)
            Text.send(plugin, player, "<gray>Prestige reward: <#00E5FF>+<amount> Generator Slot<s> <dark_gray>(<max> total)",
                    Text.ph("amount", slots), Text.ph("s", slots == 1 ? "" : "s"), Text.ph("max", data.genSlotsTotal()));
        }
        autoSelect(player, data, start, p);
        if (plugin.rings() != null) plugin.rings().prestiged(player, data, start, p); // 25B: new ring zones
        plugin.tools().refresh(player);
        updateBar(player, data, true);
        return done;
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
            Text.send(plugin, player, "<gray>Unlocked and switched to <#00E5FF><tier><gray>! <dark_gray>(/toggles to turn off)",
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
        if (!s().progressBar) {
            if (bar != null) {
                player.hideBossBar(bar);
                bars.remove(player.getUniqueId());
            }
            return;
        }
        double progress = progress(data);
        int p = data.prestige();
        String text;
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
                    + (needM > 0 ? " <#3DDC84>$" + Format.compact(needM) : "")
                    + (needT > 0 ? " " + Currency.TOKENS.tag() + Currency.TOKENS.symbol() + Format.compact(needT) : "")
                    + " <dark_gray>· <aqua>" + Format.compact(Math.floor(progress * 1000) / 10) + "%";
        } else {
            text = "<#B388FF>Prestige <white>" + Format.full(p) + " <dark_gray>➜ <#B388FF>" + Format.full(p + 1)
                    + " <dark_gray>· <gray>Level <white>" + Format.full(data.level()) + "<dark_gray>/" + Format.full(levelFor(p))
                    + " <dark_gray>· <aqua>" + Format.compact(Math.floor(progress * 1000) / 10) + "%";
        }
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
