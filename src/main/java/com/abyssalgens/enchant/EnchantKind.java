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
    LUCK(false, Material.RABBIT_FOOT),
    // ---- AscendingGens mechanics (com.ascendinggens.enchant.AscendMechanics) ----
    /** Proc: a spirit pack (up to `links`) that pays `power` blocks per wolf on each of the next `actions` actions. */
    HUNT(true, Material.BONE),
    /** Always on: each active action adds a sword; at `threshold` swords the formation fires; idle `duration` s scatters it. */
    FORMATION(false, Material.IRON_SWORD),
    /** Proc: swallows `spread` of the next `actions` actions' blocks, then releases them x `power`. */
    DEVOUR(true, Material.ENDER_EYE),
    /** Proc: pays `power` x the action's blocks x (1 + your cultivation realm index). */
    JUDGMENT(true, Material.LIGHTNING_ROD),
    /** Always on: while you keep acting, a strike lands every `duration` s worth `power` blocks (scaled by level). */
    STORM(false, Material.TRIDENT),
    /** Always on: a destruction proc after a creation proc (or the reverse) adds +value% x level to the procs. */
    DUALITY(false, Material.END_CRYSTAL),
    /** Always on: blocks moved since the last action (max `radius`) x value% x level of the action's blocks. */
    STEP(false, Material.FEATHER),
    /** Proc: plants a blossom maturing after `actions` actions; pays the blocks grown meanwhile x `power` x stage (`links` max). */
    BLOSSOM(true, Material.PINK_PETALS),
    /** Always on: every `threshold`-th action is a guaranteed strike worth `power` x the action's blocks (scaled by level). */
    RHYTHM(false, Material.NOTE_BLOCK),
    /** Always on: when a temporary effect of this tool ends, chance% to be reborn once at `power` x strength for `duration` s. */
    REBIRTH(false, Material.BLAZE_ROD),
    /** Proc: `power` rune energy (Spiritual Runes). */
    JADE(true, Material.EMERALD),
    /** AscendingGens: a proc gives your Domain `actions` extra production cycles (cooldown `duration` s). Generator interaction. */
    PULSE(true, Material.MOSS_BLOCK),
    /** AscendingGens: a proc raises your generators' mutation chance by `value`% for `duration` s. Mutation interaction. */
    CATALYST(true, Material.BREWING_STAND),
    /** AscendingGens: a proc moves your companions' next ability `actions` actions / `duration` s closer and finds `power` essence. */
    BOND(true, Material.LEAD),
    /** AscendingGens: always on: +`value`% per distinct rune you own (at max level), at most `cap`%. Rune interaction. */
    ATTUNE(false, Material.AMETHYST_CLUSTER),
    /** AscendingGens: always on: +`value`% per second since your last catch (at max level), counting at most `duration` s. */
    PATIENCE(false, Material.LILY_PAD),
    /** AscendingGens: a proc makes your next `actions` catches at least `target` rarity. */
    CHARM(true, Material.NAUTILUS_SHELL);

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
