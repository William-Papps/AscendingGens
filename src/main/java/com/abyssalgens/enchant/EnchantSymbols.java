package com.abyssalgens.enchant;

import java.util.HashMap;
import java.util.Map;

/**
 * 19B: every enchant has its own symbol, shown before its name in the enchant menu, the tool's lore and the
 * proc messages. Each tool's symbols are all different. enchants.yml "symbol:" overrides this list.
 */
public final class EnchantSymbols {

    private static final Map<String, String> SYMBOLS = new HashMap<>();

    private static void put(String symbol, String... ids) {
        for (String id : ids) SYMBOLS.put(id, symbol);
    }

    static {
        // ---------------- pickaxe
        put("⛃", "token_greed");
        put("∩", "coin_greed");
        put("◎", "experienced");
        put("⌕", "token_finder");
        put("✹", "explosive");
        put("⛀", "jackpot");
        put("✎", "wisdom");
        put("◆", "ruby_vein");
        put("✦", "credit_finder");
        put("⬖", "token_vein");
        put("✺", "blast");
        put("⦿", "shockwave");
        put("⛁", "token_hoarder");
        put("▤", "treasure_hunter");
        put("⚡", "momentum_pickaxe", "momentum_hoe", "momentum_rod");
        put("☘", "lucky_strike", "lucky_harvest", "lucky_catch");
        put("⊙", "merchants_eye", "farmers_market", "sage_of_the_sea");
        put("☄", "detonate");
        put("✍", "scholar", "token_crop");
        put("⛲", "token_geyser", "ruby_geyser");
        put("☷", "tremor");
        put("☀", "enlightenment", "enlightened_harvest");
        put("✵", "abyssal_greed");
        put("◈", "gem_sense");
        put("❋", "gold_rush");                // 25A: moved to the pickaxe, so it needs its own symbol there
        put("♛", "mega_jackpot");
        put("⚓", "sunken_treasure");
        put("ϟ", "overload");
        put("✷", "depth_charge");
        put("⚖", "sunken_merchant", "market_fresh");
        put("≈", "token_tsunami", "crimson_tide");
        put("⛯", "deep_scholar", "deep_knowledge");
        put("✶", "credit_surge", "credit_grove", "credit_trench");
        put("⛰", "seismic_collapse");
        put("∿", "leviathans_greed", "leviathans_hoard");
        put("☈", "riptide_overload", "riptide");
        put("♆", "poseidons_fortune", "poseidons_blessing");
        
        put("❈", "krakens_wrath", "krakens_grasp");
        // ---------------- hoe
        put("❦", "green_thumb");
        put("ψ", "token_harvest", "ruby_reef");
        put("♣", "market_value");
        put("❖", "wisdom_sprout");
        put("❍", "token_seed");
        put("≋", "sweep", "ruby_tsunami");
        put("✪", "coin_crop");
        put("✧", "credit_seed", "credit_pearl");
        put("ϡ", "scythe");
        put("⚒", "plow");
        put("⚗", "fertilizer");
        put("⟡", "ruby_root");
        put("♦", "golden_harvest");
        put("☠", "reaper", "pirates_booty");
        put("✾", "token_sprout");
        put("⚙", "tractor");
        put("❂", "bountiful");
        put("△", "sage");
        put("☾", "harvest_moon");
        put("◐", "cash_crop");
        put("❧", "overgrowth");
        put("☂", "crimson_bloom");
        put("⟲", "whirlwind", "token_whirlpool");
        put("❀", "token_bloom");
        put("⚘", "golden_field");
        put("☁", "ancient_knowledge");
        put("✲", "combine_harvester");
        put("❤", "gaias_blessing", "heart_of_the_sea");
        put("♧", "wild_growth");
        put("♕", "demeters_gift");
        put("☔", "monsoon");
        // 25A: the farm's Token enchants (where the Shard enchants were)
        put("⛃", "token_seedling");
        put("⬖", "token_roots");
        put("⛁", "token_orchard");
        put("✿", "token_blossom");
        put("⛆", "token_rain");
        // ---------------- rod
        put("▾", "chum");
        put("⌡", "lure");
        put("◉", "ruby_greed");
        put("⚲", "token_lure");
        put("⋈", "fishmonger");
        put("⌕", "ruby_finder");
        put("⑂", "double_hook");
        put("✎", "anglers_wisdom");
        put("⊚", "token_catch");
        put("▤", "sunken_chest");
        put("◎", "wisdom_pearl");
        put("⌛", "quick_bite");
        put("★", "golden_catch");
        put("⌗", "net_cast");
        put("⁂", "token_current");
        put("♫", "siren_song");
        put("✯", "legendary_catch");
        put("⛵", "trawler");
        put("▲", "feeding_frenzy");
        put("۞", "abyssal_call");
        // ---------------- economy overhaul (new enchants)
        put("⚡", "overcharge");
        put("☢", "chain_reaction");
        put("◌", "echo", "siren_song");
        put("⚒", "demolition");
        put("⛧", "abyssal_surge");
        put("❁", "seed_pouch");
        put("☾", "harvest_moon");
        put("⚘", "demeters_gift");
        put("♒", "leviathans_call");
        put("☘", "lucky_catch");
        put("▲", "feeding_frenzy", "fertilizer");
        put("⚷", "pickaxe_common_keys", "hoe_common_keys", "rod_common_keys");
    }

    private EnchantSymbols() {}

    /** The symbol for this enchant (key finders all share the key). */
    public static String get(String id, EnchantKind kind) {
        String s = SYMBOLS.get(id);
        if (s != null) return s;
        return switch (kind) {
            case KEY_FINDER -> "⚷";
            case EXPLOSION -> "✹";
            case LAYER -> "☷";
            case OVERLOAD -> "ϟ";
            case LURE -> "⌡";
            case MULTI_CATCH -> "⌗";
            case MOMENTUM -> "⚡";
            case JACKPOT -> "⛀";
            case CHAIN -> "☢";
            case OVERCHARGE -> "▲";
            case CHARGE -> "⛧";
            case ECHO -> "◌";
            case AMPLIFY -> "⚒";
            case DISCOVERY -> "▤";
            case LUCK -> "☘";
            default -> "✦";
        };
    }

    /** The colour the symbol is drawn in: the reward's colour, or the kind's. */
    public static String color(Enchant e) {
        if (e.kind() == EnchantKind.KEY_FINDER) {
            String key = e.key() == null ? "" : e.key();
            return switch (key) {
                case "rare" -> "#4FC3F7";
                case "epic" -> "#B388FF";
                case "legendary" -> "#FFD54F";
                case "abyssal" -> "#26E0C8";
                default -> "#CFD8DC";
            };
        }
        return switch (e.kind()) {
            case EXPLOSION -> "#FF8A3D";
            case LAYER -> "#C8A27A";
            case OVERLOAD -> "#FF5252";
            case LURE, MULTI_CATCH -> "#40C4FF";
            case MOMENTUM -> "#FF9E40";
            case JACKPOT -> "#FFD740";
            case CHAIN -> "#FF6E40";
            case OVERCHARGE -> "#FFEA00";
            case CHARGE -> "#B388FF";
            case ECHO -> "#80DEEA";
            case AMPLIFY -> "#FFAB40";
            case LUCK -> "#69F0AE";
            default -> e.reward() == null ? "#FFFFFF" : e.reward().tag().replace("<", "").replace(">", "");
        };
    }
}
