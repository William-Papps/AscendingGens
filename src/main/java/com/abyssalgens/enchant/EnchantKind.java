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
    KEY_FINDER(true, Material.TRIPWIRE_HOOK);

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
