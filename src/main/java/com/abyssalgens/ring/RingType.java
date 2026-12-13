package com.abyssalgens.ring;

import com.abyssalgens.currency.Reward;
import org.bukkit.Material;

import java.util.Locale;

/** 25B: the five kinds of ring, each boosting one reward. */
public enum RingType {
    XP("xp", "EXP", Reward.XP, "#9CF250", "✚", Material.EXPERIENCE_BOTTLE),
    MONEY("money", "Spirit Stones", Reward.MONEY, "#3DDC84", "◆", Material.EMERALD),
    TOKENS("tokens", "Qi", Reward.TOKENS, "#4FC3F7", "⛃", Material.PRISMARINE_CRYSTALS),
    PEARLS("pearls", "Spirit Pearl", Reward.PEARLS, "#C77DFF", "◉", Material.ENDER_PEARL),
    SHARDS("shards", "Soul Shard", Reward.SHARDS, "#FF5C8A", "❖", Material.ECHO_SHARD);

    public final String id;
    /** "EXP", "Money", "Token" ... as in "Token Ring". */
    public final String display;
    public final Reward reward;
    public final String color;
    public final String symbol;
    /** The item shown without the resource pack. */
    public final Material fallback;

    RingType(String id, String display, Reward reward, String color, String symbol, Material fallback) {
        this.id = id;
        this.display = display;
        this.reward = reward;
        this.color = color;
        this.symbol = symbol;
        this.fallback = fallback;
    }

    /** "<#9CF250>" */
    public String tag() { return "<" + color + ">"; }

    /** What the boost is called: "EXP", "Money", "Tokens", "Pearls", "Shards". */
    public String boostName() {
        return this == XP || this == MONEY ? display : display + "s";
    }

    public static RingType parse(String s) {
        if (s == null) return null;
        String k = s.toLowerCase(Locale.ROOT);
        for (RingType t : values()) {
            if (t.id.equals(k) || t.display.toLowerCase(Locale.ROOT).equals(k) || t.name().toLowerCase(Locale.ROOT).equals(k)) return t;
        }
        return k.equals("exp") ? XP : null;
    }

    public static RingType of(Reward reward) {
        for (RingType t : values()) if (t.reward == reward) return t;
        return null;
    }
}
