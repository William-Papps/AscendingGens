package com.ascendinggens.devtools;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import com.ascendinggens.dao.DaoConfig;
import com.ascendinggens.rune.RuneState;
import com.ascendinggens.showroom.Showroom;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Developer profiles: put a player into a representative early / mid / endgame state in one step, so every system
 * and interface can be reviewed without playing through the game. Dev only (showroom permission).
 *
 * <ul>
 *   <li>early: Qi Awakening (P20), small balances, first enchants;</li>
 *   <li>mid: Nascent Soul (P15,000), mid enchants, 2,000 rune rolls used, Daos ~30;</li>
 *   <li>end: Divinity (P2,000,000), every enchant maxed, 50,000 rune rolls, Daos 90;</li>
 *   <li>reset: prestige 0 and fresh AscendingGens progress (keeps ranks and Credits).</li>
 * </ul>
 * Uses the normal prestige path, so realm ceremonies are skipped (no tribulation spam) but slots/points follow.
 */
public final class DevProfiles {

    private final AbyssalGens plugin;

    public DevProfiles(AbyssalGens plugin) { this.plugin = plugin; }

    public void apply(Player p, String profile) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d == null) throw new IllegalStateException("no data");
        switch (profile.toLowerCase(Locale.ROOT)) {
            case "early" -> state(p, d, 20, 1e6, 1e5, 0.15, 0, 0, 1);
            case "mid" -> state(p, d, 15_000, 1e24, 1e22, 0.6, 2_000, 30, 3);
            case "end" -> state(p, d, 2_000_000, 1e60, 1e58, 1.0, 50_000, 90, 5);
            case "reset" -> {
                // a genuinely new player: the whole AscendingGens profile goes (backed up first), then the basics
                plugin.profiles().backup(p.getUniqueId());
                plugin.profiles().wipe(p.getUniqueId());
                state(p, d, 0, 25_000, 0, 0, 0, 0, 0);
            }
            default -> throw new IllegalArgumentException("profile: early | mid | end | reset");
        }
        plugin.multipliers().invalidate(d);
        plugin.leveling().updateBar(p, d, true);
        p.sendMessage(Text.parse("<gold>[dev] <gray>Profile <white>" + profile + "<gray> applied: <" + plugin.realms().of(d).realm().color()
                + ">" + plugin.realms().of(d).label()));
    }

    /**
     * @param enchantShare enchant levels as a share of max, for enchants unlocked at this prestige
     * @param maxTier      highest enchant tier to level (0 = none)
     */
    private void state(Player p, PlayerData d, int prestige, double money, double tokens, double enchantShare,
                       long runeRolls, int dao, int maxTier) {
        d.prestige(prestige);
        d.level(0);
        d.set(Currency.MONEY, money);
        d.set(Currency.TOKENS, tokens);
        d.set(Currency.PEARLS, tokens / 10);
        d.set(Currency.SHARDS, tokens / 100);
        for (ToolMode mode : ToolMode.values()) {
            for (Enchant e : plugin.enchants().enchants(mode)) {
                boolean on = maxTier > 0 && e.tier() <= maxTier && e.prestige() <= prestige;
                d.enchant(e.id(), on ? Math.max(1, (int) Math.round(e.max() * enchantShare)) : 0);
            }
        }
        var store = plugin.profiles();
        store.edit(p.getUniqueId(), RuneState.COMPONENT, r -> {
            r.copies.clear();
            r.rolls = runeRolls > 0 ? 200 : 0;
            r.totalRolls = 0;
            r.upgrades.clear();
            if (runeRolls > 0) {
                r.upgrades.put("luck", (int) (10 * enchantShare * 5));
                r.upgrades.put("bulk", (int) (4 * enchantShare * 5));
            }
        });
        if (runeRolls > 0) {
            plugin.runes().giveRolls(p.getUniqueId(), runeRolls);
            // rolling is capped per call (max-rolls-per-click): keep going until the profile's rolls are used
            for (int i = 0; i < 200 && plugin.runes().state(p.getUniqueId()).rolls > 200; i++) plugin.runes().roll(p, runeRolls, true);
        }
        DaoConfig dc = plugin.daos().config();
        for (DaoConfig.Dao x : dc.daos()) plugin.daos().setLevel(p.getUniqueId(), x.key(), dao);
        // keep the profiles (bloodlines, companions ...) of later systems consistent through their own hooks
        for (var hook : plugin.devProfileHooks()) hook.apply(p, prestige);
    }

    /** Later systems register a hook that sets their own state for a profile (by prestige). */
    @FunctionalInterface
    public interface Hook { void apply(Player p, int prestige); }

    public void registerShowroom(Showroom showroom) {
        showroom.register("profile", "apply", "Become an early / mid / endgame player (or reset)", (p, a) -> apply(p, a.length > 0 ? a[0] : "mid"),
                "<early|mid|end|reset>");
    }
}
