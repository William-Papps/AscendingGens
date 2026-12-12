package com.abyssalgens.pet;

import org.bukkit.Difficulty;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Phase 14D: which real mob each pet is. Pets with a spawn egg icon are that mob; the others
 * (barnacle, starfish, kraken ...) are mapped here to the closest-looking mob.
 */
public final class PetMobs {

    private PetMobs() {}

    private static final Map<String, EntityType> BY_ID = new HashMap<>();

    static {
        Object[] pairs = {
                "barnacle", EntityType.SILVERFISH, "hermit_crab", EntityType.ARMADILLO, "starfish", EntityType.TROPICAL_FISH,
                "sea_urchin", EntityType.PUFFERFISH, "anemone", EntityType.ALLAY, "octopus", EntityType.SQUID,
                "huge_octopus", EntityType.SQUID, "kelp_sprite", EntityType.ALLAY, "sea_pickle", EntityType.FROG,
                "grass_shrimp", EntityType.SILVERFISH, "pipefish", EntityType.SALMON, "cuttlefish", EntityType.GLOW_SQUID,
                "tube_critter", EntityType.AXOLOTL, "brain_blob", EntityType.SLIME, "bubble_buddy", EntityType.ALLAY,
                "fire_fan", EntityType.STRIDER, "horn_snail", EntityType.TURTLE, "oyster", EntityType.TURTLE,
                "giant_clam", EntityType.TURTLE, "pearl_snail", EntityType.TURTLE, "nacre_crab", EntityType.ARMADILLO,
                "pearl_diver", EntityType.DROWNED, "pearl_eel", EntityType.SALMON, "huge_pearl_eel", EntityType.SALMON,
                "lily_frog", EntityType.FROG, "mud_crab", EntityType.ARMADILLO, "flamingo", EntityType.CHICKEN,
                "mudskipper", EntityType.AXOLOTL, "fiddler_crab", EntityType.ARMADILLO, "archerfish", EntityType.TROPICAL_FISH,
                "bog_turtle", EntityType.TURTLE, "treasure_mimic", EntityType.FOX, "huge_treasure_mimic", EntityType.FOX,
                "powder_monkey", EntityType.OCELOT, "cannon_crab", EntityType.ARMADILLO, "sea_dog", EntityType.WOLF,
                "cursed_doubloon", EntityType.ALLAY, "ghost_galleon", EntityType.VEX, "huge_ghost_galleon", EntityType.VEX,
                "seagull", EntityType.PARROT, "flying_fish", EntityType.SALMON, "rain_frog", EntityType.FROG,
                "storm_petrel", EntityType.PARROT, "thunder_eel", EntityType.GLOW_SQUID, "gale_jelly", EntityType.BREEZE,
                "tempest_serpent", EntityType.GUARDIAN, "huge_tempest_serpent", EntityType.GUARDIAN, "ice_crab", EntityType.ARMADILLO,
                "frost_jelly", EntityType.ALLAY, "lanternfish", EntityType.TROPICAL_FISH, "echo_eel", EntityType.GLOW_SQUID,
                "glass_jelly", EntityType.ALLAY, "anglerfish", EntityType.GUARDIAN, "sculk_crawler", EntityType.ENDERMITE,
                "vent_worm", EntityType.MAGMA_CUBE, "ember_fish", EntityType.BLAZE, "temple_golem", EntityType.IRON_GOLEM,
                "pharaoh_fish", EntityType.TROPICAL_FISH, "trident_knight", EntityType.DROWNED, "huge_trident_knight", EntityType.DROWNED,
                "abyss_leech", EntityType.ENDERMITE, "void_ray", EntityType.PHANTOM, "deep_one", EntityType.WITHER_SKELETON,
                "kraken", EntityType.ELDER_GUARDIAN, "poseidons_steed", EntityType.SKELETON_HORSE,
                "huge_poseidons_steed", EntityType.SKELETON_HORSE,
        };
        for (int i = 0; i < pairs.length; i += 2) BY_ID.put((String) pairs[i], (EntityType) pairs[i + 1]);
    }

    /** Swim or fly next to you instead of walking (no gravity, smooth floating). */
    private static final Set<EntityType> FLOATERS = Set.of(
            EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, EntityType.PUFFERFISH, EntityType.SQUID,
            EntityType.GLOW_SQUID, EntityType.DOLPHIN, EntityType.TADPOLE, EntityType.GUARDIAN, EntityType.ELDER_GUARDIAN,
            EntityType.PHANTOM, EntityType.BAT, EntityType.VEX, EntityType.ALLAY, EntityType.PARROT, EntityType.GHAST,
            EntityType.BREEZE, EntityType.BLAZE, EntityType.BEE, EntityType.HAPPY_GHAST);

    /** Size compared to the normal mob (big mobs are shrunk so every pet is pet-sized). */
    private static final Map<EntityType, Double> SIZE = new HashMap<>();

    static {
        Object[] pairs = {
                EntityType.GHAST, 0.18, EntityType.HAPPY_GHAST, 0.18, EntityType.ELDER_GUARDIAN, 0.3, EntityType.SNIFFER, 0.35,
                EntityType.RAVAGER, 0.35, EntityType.IRON_GOLEM, 0.4, EntityType.WARDEN, 0.35, EntityType.POLAR_BEAR, 0.45,
                EntityType.PANDA, 0.45, EntityType.HORSE, 0.45, EntityType.SKELETON_HORSE, 0.45, EntityType.COW, 0.5,
                EntityType.MOOSHROOM, 0.5, EntityType.ENDERMAN, 0.45, EntityType.DOLPHIN, 0.55, EntityType.GUARDIAN, 0.5,
                EntityType.PHANTOM, 0.5, EntityType.WITHER_SKELETON, 0.5, EntityType.STRAY, 0.55, EntityType.SKELETON, 0.55,
                EntityType.PILLAGER, 0.55, EntityType.WITCH, 0.55, EntityType.DROWNED, 0.6, EntityType.SNOW_GOLEM, 0.55,
                EntityType.TURTLE, 0.7, EntityType.SQUID, 0.6, EntityType.GLOW_SQUID, 0.6, EntityType.BREEZE, 0.6,
                EntityType.BLAZE, 0.55, EntityType.WOLF, 0.75, EntityType.FOX, 0.8, EntityType.OCELOT, 0.8,
        };
        for (int i = 0; i < pairs.length; i += 2) SIZE.put((EntityType) pairs[i], (Double) pairs[i + 1]);
    }

    /** The mob for this pet in this world (hostile mobs are swapped out on Peaceful, where they'd vanish). */
    public static EntityType mob(PetDefs.Pet pet, World world) {
        EntityType type = BY_ID.get(pet.id());
        if (type == null) type = fromEgg(pet.icon());
        if (type == null) type = EntityType.AXOLOTL;
        if (world != null && world.getDifficulty() == Difficulty.PEACEFUL && type.getEntityClass() != null
                && Enemy.class.isAssignableFrom(type.getEntityClass())) {
            type = floats(type) ? EntityType.ALLAY : EntityType.FOX;
        }
        return type;
    }

    private static EntityType fromEgg(Material icon) {
        String name = icon.name();
        if (!name.endsWith("_SPAWN_EGG")) return null;
        try {
            EntityType t = EntityType.valueOf(name.substring(0, name.length() - "_SPAWN_EGG".length()).toUpperCase(Locale.ROOT));
            return t.isSpawnable() && t.isAlive() ? t : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public static boolean floats(EntityType type) {
        return FLOATERS.contains(type);
    }

    public static double size(EntityType type) {
        return SIZE.getOrDefault(type, 0.85);
    }
}
