package com.abyssalgens.enchant;

import org.bukkit.Material;

/** What an enchant does. See the header of enchants.yml for details. */
public enum EnchantKind {
    BOOST(false, Material.SUNFLOWER),
    PROC_BONUS(true, Material.AMETHYST_SHARD),
    EXPLOSION(true, Material.TNT),
    LAYER(true, Material.STICKY_PISTON),
    MULTIPLIER(true, Material.GOLD_BLOCK),
    MULTI_CATCH(true, Material.COD_BUCKET),
    LURE(false, Material.STRING),
    CHARITY(true, Material.CAKE),
    OVERLOAD(true, Material.LIGHTNING_ROD),
    DISCOUNT(false, Material.EMERALD),
    MOMENTUM(false, Material.BLAZE_POWDER),
    KEY_FINDER(true, Material.TRIPWIRE_HOOK),
    // ---- economy overhaul ----
    /** Rare huge payout with bad-luck protection. */
    JACKPOT(true, Material.GOLD_BLOCK),
    /** Bounded cascade of blasts. */
    CHAIN(true, Material.TNT_MINECART),
    /** Proc: timed (or action-counted) reward multiplier that refreshes, never stacks. */
    OVERCHARGE(true, Material.GLOWSTONE_DUST),
    /** Meter filled by active actions; full = timed event (reward x, proc chance x). */
    CHARGE(false, Material.END_CRYSTAL),
    /** Repeats the biggest proc of an action once (rolled only when another enchant procs). */
    ECHO(false, Material.ECHO_SHARD),
    /** Always on: +% to one enchant family. */
    AMPLIFY(false, Material.ANVIL),
    /** Proc: finds another activity's currency. */
    DISCOVERY(true, Material.CHEST),
    /** Rod: + fishing luck. */
    LUCK(false, Material.RABBIT_FOOT);

    private final boolean proc;
    private final Material icon;

    EnchantKind(boolean proc, Material icon) {
        this.proc = proc;
        this.icon = icon;
    }

    /** Procs roll a chance every action; the rest are always on. */
    public boolean proc() { return proc; }
    public Material defaultIcon() { return icon; }
}
