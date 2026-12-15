package com.abyssalgens.enchant;

import org.bukkit.Material;

import java.util.HashMap;
import java.util.Map;

/**
 * Phase 12B: every enchant gets its own item in the enchant menu that fits what it does.
 * enchants.yml "icon:" still wins over this list.
 */
public final class EnchantIcons {

    private static final Map<String, Material> ICONS = new HashMap<>();

    private static void put(Material m, String... ids) {
        for (String id : ids) ICONS.put(id, m);
    }

    static {
        // ---------------- pickaxe ----------------
        put(Material.GOLDEN_PICKAXE, "haste");
        put(Material.FEATHER, "swiftness");
        put(Material.GOLD_NUGGET, "token_greed");
        put(Material.LODESTONE, "coin_greed");
        put(Material.SPYGLASS, "experienced");
        put(Material.RAW_GOLD, "token_finder");
        put(Material.TNT, "explosive");
        put(Material.GOLD_BLOCK, "jackpot");
        put(Material.AMETHYST_SHARD, "wisdom");
        put(Material.EMERALD, "ruby_vein");
        put(Material.SUNFLOWER, "credit_finder");
        put(Material.RAW_GOLD_BLOCK, "token_vein");
        put(Material.FIRE_CHARGE, "blast");
        put(Material.ECHO_SHARD, "shockwave");
        put(Material.BARREL, "token_hoarder");
        put(Material.CHEST, "treasure_hunter");
        put(Material.RABBIT_FOOT, "lucky_strike");
        put(Material.ENDER_EYE, "merchants_eye");
        put(Material.TNT_MINECART, "detonate");
        put(Material.LECTERN, "scholar");
        put(Material.MAGMA_CREAM, "token_geyser");
        put(Material.CRACKED_DEEPSLATE_BRICKS, "tremor");
        put(Material.BEACON, "enlightenment");
        put(Material.NETHER_STAR, "abyssal_greed");
        put(Material.DIAMOND, "gem_sense");
        put(Material.EMERALD_BLOCK, "mega_jackpot");
        put(Material.HEART_OF_THE_SEA, "sunken_treasure");
        put(Material.REDSTONE_BLOCK, "overload");
        put(Material.PRISMARINE_CRYSTALS, "depth_charge");
        put(Material.TRIAL_KEY, "sunken_merchant");
        put(Material.PRISMARINE_SHARD, "token_tsunami");
        put(Material.ENCHANTING_TABLE, "deep_scholar");
        put(Material.GOLDEN_APPLE, "credit_surge");
        put(Material.REINFORCED_DEEPSLATE, "seismic_collapse");
        put(Material.DRAGON_EGG, "leviathans_greed");
        put(Material.LIGHTNING_ROD, "riptide_overload");
        put(Material.TRIDENT, "poseidons_fortune");
        put(Material.CONDUIT, "conduit_core");
        put(Material.END_CRYSTAL, "krakens_wrath");
        put(Material.CAKE, "generous_tide");

        // ---------------- hoe ----------------
        put(Material.RABBIT_HIDE, "fleet_foot");
        put(Material.BONE_MEAL, "green_thumb");
        put(Material.GOLDEN_CARROT, "token_harvest");
        put(Material.OAK_SAPLING, "market_value");
        put(Material.AMETHYST_SHARD, "wisdom_sprout");
        put(Material.WHEAT_SEEDS, "token_seed");
        put(Material.WIND_CHARGE, "sweep");
        put(Material.HAY_BLOCK, "lucky_harvest");
        put(Material.GLISTERING_MELON_SLICE, "coin_crop");
        put(Material.SLIME_BALL, "spring_step");
        put(Material.PUMPKIN_SEEDS, "credit_seed");
        put(Material.IRON_HOE, "scythe");
        put(Material.COMPOSTER, "plow");
        put(Material.BONE_BLOCK, "fertilizer");
        put(Material.AMETHYST_CLUSTER, "ruby_root");
        put(Material.EXPERIENCE_BOTTLE, "enlightened_harvest");
        put(Material.GOLDEN_HOE, "golden_harvest");
        put(Material.BELL, "farmers_market");
        put(Material.CARROT, "token_crop");
        put(Material.NETHERITE_HOE, "reaper");
        put(Material.TORCHFLOWER_SEEDS, "token_sprout");
        put(Material.MINECART, "tractor");
        put(Material.BUDDING_AMETHYST, "gold_rush");
        put(Material.PUMPKIN, "bountiful");
        put(Material.CALIBRATED_SCULK_SENSOR, "sage");
        put(Material.CLOCK, "harvest_moon");
        put(Material.MELON, "cash_crop");
        put(Material.MOSS_BLOCK, "overgrowth");
        put(Material.CRIMSON_FUNGUS, "crimson_bloom");
        put(Material.BREEZE_ROD, "whirlwind");
        put(Material.SPORE_BLOSSOM, "token_bloom");
        put(Material.GOLDEN_APPLE, "golden_field");
        put(Material.FLOWERING_AZALEA, "credit_grove");
        put(Material.LARGE_AMETHYST_BUD, "ancient_knowledge");
        put(Material.DIAMOND_HOE, "combine_harvester");
        put(Material.ENCHANTED_GOLDEN_APPLE, "gaias_blessing");
        put(Material.VINE, "wild_growth");
        put(Material.TOTEM_OF_UNDYING, "demeters_gift");
        put(Material.WATER_BUCKET, "monsoon");
        put(Material.BREAD, "sharecropper");

        // ---------------- rod ----------------
        put(Material.ROTTEN_FLESH, "chum");
        put(Material.FISHING_ROD, "lure");
        put(Material.ENDER_PEARL, "ruby_greed");
        put(Material.TROPICAL_FISH, "token_lure");
        put(Material.COD, "fishmonger");
        put(Material.NAUTILUS_SHELL, "ruby_finder");
        put(Material.TRIPWIRE_HOOK, "double_hook");
        put(Material.PUFFERFISH, "lucky_catch");
        put(Material.DOLPHIN_SPAWN_EGG, "dolphins_grace");
        put(Material.WRITABLE_BOOK, "anglers_wisdom");
        put(Material.SALMON, "token_catch");
        put(Material.CHEST, "sunken_chest");
        put(Material.ENDER_EYE, "wisdom_pearl");
        put(Material.SUNFLOWER, "credit_pearl");
        put(Material.CLOCK, "quick_bite");
        put(Material.PURPLE_DYE, "crimson_tide");
        put(Material.GOLD_INGOT, "golden_catch");
        put(Material.COBWEB, "net_cast");
        put(Material.BUBBLE_CORAL_BLOCK, "ruby_geyser");
        put(Material.COOKED_SALMON, "market_fresh");
        put(Material.KELP, "token_current");
        put(Material.SEA_LANTERN, "deep_knowledge");
        put(Material.NOTE_BLOCK, "siren_song");
        put(Material.CONDUIT, "token_whirlpool");
        put(Material.BRAIN_CORAL_BLOCK, "ruby_reef");
        put(Material.TRAPPED_CHEST, "pirates_booty");
        put(Material.NAUTILUS_SHELL, "legendary_catch");
        put(Material.OAK_BOAT, "trawler");
        put(Material.TROPICAL_FISH_BUCKET, "feeding_frenzy");
        put(Material.PRISMARINE, "ruby_tsunami");
        put(Material.ENCHANTED_BOOK, "sage_of_the_sea");
        put(Material.GOLDEN_APPLE, "credit_trench");
        put(Material.SCULK_SHRIEKER, "abyssal_call");
        put(Material.DRAGON_EGG, "leviathans_hoard");
        put(Material.LIGHTNING_ROD, "riptide");
        put(Material.TRIDENT, "poseidons_blessing");
        put(Material.HEART_OF_THE_SEA, "conduit_blessing");
        put(Material.INK_SAC, "krakens_grasp");
        put(Material.HEART_OF_THE_SEA, "heart_of_the_sea");
        put(Material.CAKE, "tide_of_giving");

        // ---------------- key finders (all tools) ----------------
        for (String tool : new String[]{"pickaxe", "hoe", "rod"}) {
            put(Material.TRIPWIRE_HOOK, tool + "_common_keys");
            put(Material.IRON_INGOT, tool + "_rare_keys");
            put(Material.AMETHYST_SHARD, tool + "_epic_keys");
            put(Material.GOLD_INGOT, tool + "_legendary_keys");
            put(Material.OMINOUS_TRIAL_KEY, tool + "_abyssal_keys");
        }
        // momentum stays BLAZE_POWDER (set in enchants.yml)
    }

    /** Enchants with a flat 16x16 shop icon and its ready / max / locked looks in the pack (art/ui/enchant_icons.py). */
    public static final java.util.Set<String> SHOP_ART = java.util.Set.of(
            "token_greed", "explosive", "wisdom_sprout", "momentum_pickaxe", "pickaxe_common_keys", "jackpot",
            "credit_finder", "shockwave", "overcharge", "phantom_step", "chain_reaction", "echo",
            "treasure_hunter", "demolition", "abyssal_surge", "spirit_wolves", "heavenly_storm",
            "sword_formation", "heavens_judgment", "void_devourer", "creation_destruction", "green_thumb",
            "token_seedling", "sweep", "momentum_hoe", "hoe_common_keys", "fertilizer", "credit_seed",
            "harvest_moon", "spirit_touch", "golden_harvest", "bountiful", "seed_pouch", "eternal_blossom",
            "combine_harvester", "phoenix_rebirth", "demeters_gift", "lure", "ruby_greed", "double_hook",
            "momentum_rod", "rod_common_keys", "lucky_catch", "credit_pearl", "feeding_frenzy", "net_cast",
            "sunken_chest", "pirates_booty", "siren_song", "leviathans_call", "moon_tide", "jade_fortune");

    private EnchantIcons() {}

    /** The fitting item for this enchant id, or null to use the kind's default. */
    public static Material get(String id) {
        return ICONS.get(id);
    }
}
