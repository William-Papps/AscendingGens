package com.abyssalgens.pet;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.pet.PetDefs.Egg;
import com.abyssalgens.pet.PetDefs.ForgeLevel;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetDefs.Upgrade;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pet definitions from pets.yml plus all pet rules: hatching, forging, slots, equip best and the
 * pet multiplier. Owned pets are stored per player as "petId#forgeLevel" -> amount.
 */
public final class PetManager {

    /** Every pet slot a player can have: the free and bought ones (up to BUY_SLOTS) plus up to 6 from their rank. */
    public static final int MAX_SLOTS = 14;
    /** Free + bought + the store pass stop here; rank slots come on top. */
    public static final int BUY_SLOTS = 8;

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final Map<String, Egg> eggs = new LinkedHashMap<>();
    private final Map<String, Pet> pets = new LinkedHashMap<>();
    private final List<ForgeLevel> levels = new ArrayList<>();
    /** power first, then the hatch upgrades (index in this list = the forge level they hatch at). */
    public static final List<String> UPGRADE_IDS = List.of("power", "golden", "rainbow", "void");
    private final Map<String, Upgrade> upgrades = new LinkedHashMap<>();
    /** 20A: pet id from a removed egg -> the pet it turns into. */
    private final Map<String, String> retired = new java.util.HashMap<>();

    private int freeSlots;
    private List<Integer> slotPrices = List.of();
    private int storeSlots;
    private int extraSlotPrice = 7500;
    private int maxPets;
    private int forgeCost;
    private int followers;
    /** 29C: a pet's Money bonus is this share of its Token bonus (x9 Tokens = x3 Money at 0.25). */
    private double moneyShare = 0.25;
    /** Economy overhaul: weight of the k-th best equipped pet (last value repeats). Empty = every slot counts fully. */
    private java.util.List<Double> slotWeights = java.util.List.of();

    public double slotWeight(int k) {
        if (slotWeights.isEmpty()) return 1;
        return Math.max(0, slotWeights.get(Math.min(k, slotWeights.size() - 1)));
    }

    public PetManager(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "pets.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Pets"; }
            @Override public double get(PlayerData data, Reward reward) {
                // 29C: Tokens get the full pet multi, Money gets money-share (25%) of its bonus
                return reward == Reward.TOKENS ? multi(data) : reward == Reward.MONEY ? moneyMulti(multi(data)) : 1;
            }
        });
    }

    public void load() {
        eggs.clear();
        pets.clear();
        levels.clear();
        YamlConfiguration yaml = file.loadVersioned();

        freeSlots = Math.max(0, yaml.getInt("settings.free-slots", 3));
        slotPrices = yaml.getIntegerList("settings.slot-prices");
        storeSlots = Math.max(0, yaml.getInt("settings.store-slots", 1));
        extraSlotPrice = Math.max(0, yaml.getInt("settings.extra-slot-price", 7500));
        maxPets = Math.max(1, yaml.getInt("settings.max-pets", 250));
        forgeCost = Math.max(2, yaml.getInt("settings.forge-cost", 5));
        followers = Math.max(0, yaml.getInt("settings.followers", 3));
        moneyShare = Math.max(0, yaml.getDouble("settings.money-share", 0.25));
        slotWeights = yaml.getDoubleList("settings.slot-weights");

        for (Map<?, ?> m : yaml.getMapList("forge-levels")) {
            levels.add(new ForgeLevel(levels.size(), String.valueOf(m.get("name")),
                    m.containsKey("color") ? String.valueOf(m.get("color")) : "<white>",
                    m.get("multiplier") instanceof Number n ? n.doubleValue() : 1,
                    m.containsKey("glow") ? String.valueOf(m.get("glow")) : "#FFFFFF"));
        }
        if (levels.isEmpty()) levels.add(new ForgeLevel(0, "Normal", "<white>", 1, "#FFFFFF"));

        upgrades.clear();
        ConfigurationSection up = yaml.getConfigurationSection("upgrades");
        if (up != null) {
            for (String id : UPGRADE_IDS) {
                ConfigurationSection u = up.getConfigurationSection(id);
                if (u == null) continue;
                Material icon = Material.matchMaterial(u.getString("icon", "BLAZE_POWDER"));
                if (icon == null || !icon.isItem()) icon = Material.BLAZE_POWDER;
                upgrades.put(id, new Upgrade(id, u.getString("name", id), icon, u.getString("color", "#FFFFFF"),
                        Math.max(0, u.getInt("max-level", 10)), Math.max(0, u.getDouble("per-level", 1)),
                        Math.max(1, u.getDouble("base-cost", 1000)), Math.max(1, u.getDouble("cost-growth", 3))));
            }
        }

        ConfigurationSection eggSection = yaml.getConfigurationSection("eggs");
        if (eggSection != null) {
            for (String eggId : eggSection.getKeys(false)) {
                ConfigurationSection e = eggSection.getConfigurationSection(eggId);
                if (e == null) continue;
                List<Pet> list = new ArrayList<>();
                ConfigurationSection petSection = e.getConfigurationSection("pets");
                if (petSection != null) {
                    for (String petId : petSection.getKeys(false)) {
                        ConfigurationSection p = petSection.getConfigurationSection(petId);
                        if (p == null) continue;
                        Material icon = Material.matchMaterial(p.getString("icon", "EGG"));
                        if (icon == null || !icon.isItem()) icon = Material.EGG;
                        boolean huge = p.getBoolean("huge", false);
                        // 20A: rarity; old files without it go Common, Uncommon ... in file order (Huge pets are Huge)
                        PetRarity fallback = huge ? PetRarity.HUGE
                                : PetRarity.values()[Math.min(list.size(), PetRarity.MYTHIC.ordinal())];
                        Pet pet = new Pet(petId, eggId, p.getString("name", petId), icon,
                                Math.max(0, p.getDouble("chance", 1)), Math.max(1, p.getDouble("multi", 1)),
                                huge, PetRarity.parse(p.getString("rarity"), fallback));
                        list.add(pet);
                        pets.put(petId, pet);
                    }
                }
                if (list.isEmpty()) continue;
                Material eggIcon = Material.matchMaterial(e.getString("icon", "SNIFFER_EGG"));
                if (eggIcon == null || !eggIcon.isItem()) eggIcon = Material.SNIFFER_EGG;
                eggs.put(eggId, new Egg(eggId, eggs.size(), e.getString("name", eggId), e.getString("color", "#5EE6B0"),
                        e.getInt("prestige", 0), Math.max(0, e.getDouble("price", 100)), Collections.unmodifiableList(list),
                        eggIcon));
            }
        }
        retired.clear();
        ConfigurationSection old = yaml.getConfigurationSection("retired");
        if (old != null) {
            for (String id : old.getKeys(false)) {
                String to = old.getString(id);
                if (to != null && pets.containsKey(to) && !pets.containsKey(id)) retired.put(id, to);
            }
        }
        for (PlayerData data : plugin.data().loaded()) data.petMultiCache(Double.NaN);
    }

    // ------------------------------------------------------------------ 20A: pets from removed eggs

    /**
     * Turns pets from eggs that were removed into their replacement (pets.yml "retired:"), keeping the forge
     * level, equipped copies and discoveries. Returns how many pets were changed.
     */
    public int migrate(PlayerData data) {
        if (retired.isEmpty()) return 0;
        int changed = 0;
        for (String key : new ArrayList<>(data.pets().keySet())) {
            String to = retired.get(petId(key));
            if (to == null) continue;
            changed += data.petCount(key);
            data.renamePet(key, key(to, levelOf(key)));
        }
        for (String id : new ArrayList<>(data.discoveredPets())) {
            String to = retired.get(id);
            if (to != null) data.discover(to);
        }
        if (data.selectedEgg() != null && !eggs.containsKey(data.selectedEgg())) data.selectedEgg(null);
        return changed;
    }

    // ------------------------------------------------------------------ 20A: deleting

    public PetRarity rarity(String key) {
        Pet pet = pet(petId(key));
        return pet == null ? PetRarity.COMMON : pet.rarity();
    }

    /** Copies of this pet that are not equipped (only those can be deleted). */
    public int spare(PlayerData data, String key) {
        return Math.max(0, data.petCount(key) - data.equippedCount(key));
    }

    /** Deletes up to `amount` unequipped copies of each pet in the map. Returns how many were deleted. */
    public int delete(PlayerData data, Map<String, Integer> marked) {
        int total = 0;
        for (Map.Entry<String, Integer> e : marked.entrySet()) {
            int n = Math.min(e.getValue(), spare(data, e.getKey()));
            if (n <= 0) continue;
            data.addPet(e.getKey(), -n);
            total += n;
        }
        return total;
    }

    // ------------------------------------------------------------------ definitions

    public List<Egg> eggs() { return List.copyOf(eggs.values()); }
    public Egg egg(String id) { return id == null ? null : eggs.get(id); }
    public Pet pet(String id) { return id == null ? null : pets.get(id); }
    public List<ForgeLevel> levels() { return Collections.unmodifiableList(levels); }
    public int forgeCost() { return forgeCost; }
    public int maxPets() { return maxPets; }
    public int followers() { return followers; }
    public int freeSlots() { return Math.min(MAX_SLOTS, freeSlots); }
    public List<Integer> slotPrices() { return slotPrices; }

    public ForgeLevel level(int level) {
        return levels.get(Math.max(0, Math.min(level, levels.size() - 1)));
    }

    public static String key(String petId, int level) { return petId + "#" + level; }
    public static String petId(String key) { int i = key.indexOf('#'); return i < 0 ? key : key.substring(0, i); }
    public static int levelOf(String key) {
        int i = key.indexOf('#');
        try {
            return i < 0 ? 0 : Integer.parseInt(key.substring(i + 1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** Multiplier of one copy of this owned pet (1 if the pet no longer exists). */
    public double value(String key) {
        Pet pet = pet(petId(key));
        if (pet == null) return 1;
        return pet.multi() * level(levelOf(key)).multiplier();
    }

    /** Coloured display name, e.g. "Golden Huge Kraken". */
    public String display(String key) {
        Pet pet = pet(petId(key));
        String name = pet == null ? petId(key) : pet.name();
        int lvl = levelOf(key);
        if (lvl <= 0) return (pet != null && pet.huge() ? "<gradient:#FFD54F:#FF6D00><bold>" : "<white>") + name
                + (pet != null && pet.huge() ? "</bold></gradient>" : "");
        ForgeLevel f = level(lvl);
        return f.styled("<bold>" + f.name() + " " + name + "</bold>");
    }

    // ------------------------------------------------------------------ slots

    /** Slots this player can use (3 free + bought + store, up to 8) plus their rank's extra pet slots. */
    public int slots(PlayerData data) {
        return Math.min(MAX_SLOTS, baseSlots(data) + rankSlots(data));
    }

    /** The free, bought and store-pass slots (at most BUY_SLOTS). */
    public int baseSlots(PlayerData data) {
        int bought = data.petSlotsBought();
        return Math.min(BUY_SLOTS, freeSlots + bought + (data.storePetSlot() ? storeSlots : 0));
    }

    /** Extra slots from the store rank or an abyssalgens.petslots.<n> node. */
    public int rankSlots(PlayerData data) {
        var store = plugin.store();
        return store == null ? 0 : store.perks().amount(data, com.abyssalgens.store.RankPerks.Amount.PET_SLOTS);
    }

    /** How many pets this player can keep (rank pet storage, or an abyssalgens.petstorage.<n> node). */
    public int maxPets(PlayerData data) {
        var store = plugin.store();
        return store == null ? maxPets : store.perks().amount(data, com.abyssalgens.store.RankPerks.Amount.PET_STORAGE);
    }

    /**
     * Credits for the next slot (bought in /store), or -1 when the free + bought slots are all 8.
     * Slots past the slot-prices list cost settings.extra-slot-price.
     */
    public int nextSlotPrice(PlayerData data) {
        if (baseSlots(data) >= BUY_SLOTS) return -1;
        int bought = data.petSlotsBought();
        return bought < slotPrices.size() ? slotPrices.get(bought) : extraSlotPrice;
    }

    public boolean buySlot(PlayerData data) {
        int price = nextSlotPrice(data);
        if (price < 0 || !data.take(Currency.CREDITS, price)) return false;
        data.petSlotsBought(data.petSlotsBought() + 1);
        return true;
    }

    // ------------------------------------------------------------------ multi

    /** 1 + the sum of (multi - 1) of every equipped pet, with Pet Power on that bonus. */
    public double multi(PlayerData data) {
        double cached = data.petMultiCache();
        if (!Double.isNaN(cached)) return cached;
        // economy overhaul: the best pets count fully, extra slots count less (pets.yml settings.slot-weights), so
        // 14 slots are clearly better than 4 without being 3.5x the pet multi
        int allowed = slots(data);
        java.util.List<Double> values = new java.util.ArrayList<>();
        int i = 0;
        for (String key : data.equippedPets()) {
            if (i++ >= allowed) break;
            values.add(value(key) - 1);
        }
        values.sort(java.util.Collections.reverseOrder());
        double bonus = 0;
        for (int k = 0; k < values.size(); k++) bonus += values.get(k) * slotWeight(k);
        double sum = 1 + bonus * powerFactor(data);
        data.petMultiCache(sum);
        return sum;
    }

    /** 29C: the Money multi that goes with this Token multi: 1 + (tokens - 1) x money-share. */
    public double moneyMulti(double tokenMulti) {
        return 1 + Math.max(0, tokenMulti - 1) * moneyShare;
    }

    /** 29C: "x9 Tokens | x3 Money" for menus. */
    public String multiText(double tokenMulti) {
        return "<#4FC3F7>x" + com.abyssalgens.util.Format.compact(tokenMulti) + " Qi <dark_gray>| <#3DDC84>x"
                + com.abyssalgens.util.Format.compact(moneyMulti(tokenMulti)) + " Spirit Stones";
    }

    // ------------------------------------------------------------------ upgrades

    public List<Upgrade> upgrades() { return List.copyOf(upgrades.values()); }
    public Upgrade upgrade(String id) { return upgrades.get(id); }

    public int upgradeLevel(PlayerData data, Upgrade u) {
        return Math.min(u.maxLevel(), data.petUpgrade(u.id()));
    }

    /** The upgrade's total % at this level (power: bonus %, others: hatch chance %). */
    public double upgradeValue(Upgrade u, int level) {
        return u.perLevel() * level;
    }

    /** Pearls for the next level, or -1 when maxed. */
    public double nextUpgradeCost(PlayerData data, Upgrade u) {
        int level = upgradeLevel(data, u);
        return level >= u.maxLevel() ? -1 : u.cost(level);
    }

    public boolean buyUpgrade(PlayerData data, Upgrade u) {
        double cost = nextUpgradeCost(data, u);
        if (cost < 0 || !data.take(Currency.PEARLS, cost)) return false;
        data.petUpgrade(u.id(), upgradeLevel(data, u) + 1);
        return true;
    }

    /** 1 + Pet Power % / 100. */
    public double powerFactor(PlayerData data) {
        Upgrade u = upgrades.get("power");
        return u == null ? 1 : 1 + upgradeValue(u, upgradeLevel(data, u)) / 100.0;
    }

    /** % chance a hatched pet is born at this forge level (1 Golden, 2 Rainbow, 3 Void). */
    public double hatchChance(PlayerData data, int level) {
        if (level < 1 || level >= UPGRADE_IDS.size() || level >= levels.size()) return 0;
        Upgrade u = upgrades.get(UPGRADE_IDS.get(level));
        return u == null ? 0 : upgradeValue(u, upgradeLevel(data, u));
    }

    /** Forge level a newly hatched pet is born at: Void is checked first, then Rainbow, then Golden. */
    public int rollHatchLevel(PlayerData data) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int level = UPGRADE_IDS.size() - 1; level >= 1; level--) {
            if (random.nextDouble() * 100 < hatchChance(data, level)) return level;
        }
        return 0;
    }

    // ------------------------------------------------------------------ egg selector

    /** The egg this player hatches: their pick if they still have the prestige, else the best one unlocked. */
    public Egg selectedEgg(PlayerData data) {
        Egg picked = egg(data.selectedEgg());
        if (picked != null && canOpen(data, picked)) return picked;
        Egg best = null;
        for (Egg e : eggs.values()) {
            if (canOpen(data, e)) best = e;
        }
        return best != null ? best : eggs.values().iterator().next();
    }

    // ------------------------------------------------------------------ actions

    public boolean canOpen(PlayerData data, Egg egg) {
        return data.prestige() >= egg.prestige();
    }

    /** Rolls one pet from an egg (no cost or checks). */
    public Pet roll(Egg egg) {
        double r = ThreadLocalRandom.current().nextDouble() * egg.totalChance();
        for (Pet p : egg.pets()) {
            r -= p.chance();
            if (r < 0) return p;
        }
        return egg.pets().get(0);
    }

    /** Adds a pet and marks it discovered. */
    public void give(PlayerData data, Pet pet, int level, int amount) {
        data.addPet(key(pet.id(), level), amount);
        data.discover(pet.id());
    }

    /** Forges forgeCost copies into one copy of the next level. Returns the new key, or null. */
    public String forge(PlayerData data, String key) {
        int lvl = levelOf(key);
        if (lvl >= levels.size() - 1 || data.petCount(key) < forgeCost || pet(petId(key)) == null) return null;
        boolean wasEquipped = data.equippedCount(key) > 0;
        data.addPet(key, -forgeCost);
        String next = key(petId(key), lvl + 1);
        data.addPet(next, 1);
        if (wasEquipped && data.equippedPets().size() < slots(data)) data.equipPet(next);
        return next;
    }

    /** Forges everything that can be forged, lowest level first. Returns how many forges happened. */
    public int forgeAll(PlayerData data) {
        int total = 0;
        boolean again = true;
        while (again) {
            again = false;
            List<String> keys = new ArrayList<>(data.pets().keySet());
            keys.sort(Comparator.comparingInt(PetManager::levelOf));
            for (String key : keys) {
                while (forge(data, key) != null) {
                    total++;
                    again = true;
                }
            }
        }
        if (total > 0) equipBest(data);
        return total;
    }

    /** Fills every slot with the strongest pets the player owns. */
    public void equipBest(PlayerData data) {
        List<String> units = new ArrayList<>();
        for (Map.Entry<String, Integer> e : data.pets().entrySet()) {
            if (pet(petId(e.getKey())) == null) continue;
            for (int i = 0; i < e.getValue() && i < MAX_SLOTS; i++) units.add(e.getKey());
        }
        units.sort(Comparator.comparingDouble(this::value).reversed());
        data.unequipAllPets();
        int slots = slots(data);
        for (int i = 0; i < units.size() && i < slots; i++) data.equipPet(units.get(i));
    }

    /** Owned pet keys, strongest first. */
    public List<String> sortedOwned(PlayerData data) {
        List<String> keys = new ArrayList<>(data.pets().keySet());
        keys.sort(Comparator.comparingDouble(this::value).reversed().thenComparing(k -> k));
        return keys;
    }

    /** The strongest equipped pets, for the floating followers. */
    public List<String> topEquipped(PlayerData data, int count) {
        List<String> list = new ArrayList<>(data.equippedPets());
        list.sort(Comparator.comparingDouble(this::value).reversed());
        return list.subList(0, Math.min(count, list.size()));
    }
}
