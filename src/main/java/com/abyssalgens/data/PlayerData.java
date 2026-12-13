package com.abyssalgens.data;

import com.abyssalgens.currency.Currency;
import com.abyssalgens.tool.ToolMode;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Everything the plugin stores about one player. Only touch this on the main server thread.
 * Enchant levels live here (not on the item), so the Omnitool can always be rebuilt.
 */
public final class PlayerData {

    private final UUID uuid;
    private String name;
    private final Map<Currency, Double> balances = new EnumMap<>(Currency.class);
    private int genSlotsUsed;
    private int genSlotsMax;
    private double xp;
    private transient boolean prestigeReady;
    private int prestige;
    private int level;
    private Boolean autoPrestige;

    // Omnitool
    private ToolMode mode = ToolMode.PICKAXE;
    private final Map<String, Integer> enchants = new HashMap<>();
    private int perkRolls;
    private long perkTotalRolls;
    private int perkPity;
    /** Save Perks owned, and the perk one of them locked ("id:tier", null = none). */
    private int perkSaves;
    private String savedPerk;
    private Set<String> perkConfirm; // rarity ids to confirm before replacing; null = server default
    private boolean perkAnimation = true;
    private final Map<ToolMode, String> equippedPerks = new EnumMap<>(ToolMode.class);
    private final Map<ToolMode, String> pendingPerks = new EnumMap<>(ToolMode.class);
    private final Map<ToolMode, String> selected = new EnumMap<>(ToolMode.class);

    // Pets: "petId#forgeLevel" -> how many you own; equipped holds keys (a key can be equipped more than once)
    private final Map<String, Integer> pets = new HashMap<>();
    private final java.util.List<String> equippedPets = new java.util.ArrayList<>();
    private final Set<String> discovered = new HashSet<>();
    /** pet ids that are deleted the moment they hatch (clicked in an egg's list) */
    private final Set<String> autoDelete = new HashSet<>();
    private int petSlotsBought;
    private boolean storePetSlot;
    private boolean hidePets;
    private final Map<String, Integer> petUpgrades = new HashMap<>();
    private String selectedEgg;
    private transient double petMultiCache = Double.NaN;

    // Tool Upgrades: levels bought per mode, and the skin worn (-1 = newest)
    private final Map<ToolMode, Integer> toolLevels = new EnumMap<>(ToolMode.class);
    private final Map<ToolMode, Integer> toolSkins = new EnumMap<>(ToolMode.class);

    // Store: rank id (null = none) and owned gamepass ids
    private String rank;
    private final Set<String> gamepasses = new HashSet<>();

    // Stats
    private long blocksMined;
    private long cropsHarvested;
    private long fishCaught;

    private boolean dirty;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        for (Currency c : Currency.values()) balances.put(c, 0.0);
    }

    public UUID uuid() { return uuid; }
    public String name() { return name; }
    public void name(String name) {
        if (name != null && !name.equals(this.name)) { this.name = name; dirty = true; }
    }

    // ---- currencies ----
    public double get(Currency c) { return balances.get(c); }

    public void set(Currency c, double amount) {
        // economy overhaul: NaN / Infinity / negative never reach a balance (Math.max(0, NaN) is NaN)
        double before = c == Currency.CREDITS ? get(c) : 0;
        balances.put(c, com.abyssalgens.economy.Num.balance(amount));
        dirty = true;
        JadeListener l = jadeListener;
        if (c == Currency.CREDITS && jadeTracking && l != null) l.changed(uuid, before, get(c));
    }

    /** Told about every Celestial Jade change after the data has loaded (com.ascendinggens.store.JadeLedger). */
    public interface JadeListener { void changed(UUID player, double before, double after); }
    public static volatile JadeListener jadeListener;
    private transient boolean jadeTracking;
    /** Called once the data is loaded: from now on Jade changes are recorded. */
    public void startJadeTracking() { jadeTracking = true; }

    /** 14E: told about every positive add() (island /istop totals). Admin gives and /pay use set() and don't count. */
    public interface EarnListener { void earned(UUID player, Currency currency, double amount); }
    public static volatile EarnListener earnListener;

    public void add(Currency c, double amount) {
        if (Double.isNaN(amount)) return;
        set(c, get(c) + amount);
        EarnListener l = earnListener;
        if (l != null && amount > 0) l.earned(uuid, c, amount);
    }

    /** False for a cost that is NaN or Infinity (fails closed). */
    public boolean has(Currency c, double amount) { return com.abyssalgens.economy.Num.ok(amount) && get(c) >= amount; }

    /** Removes the amount if the player can afford it. Returns false (and changes nothing) otherwise. */
    public boolean take(Currency c, double amount) {
        if (!has(c, amount)) return false;
        set(c, get(c) - amount);
        if (c == Currency.MONEY && amount > 0 && Double.isFinite(amount)) moneySpent += amount; // 14G /spenttop
        return true;
    }

    /** 14G: all Money ever spent with take() (shops, upgrades, gens ...). Admin takes and /pay don't count. */
    private double moneySpent;
    public double moneySpent() { return moneySpent; }
    void moneySpent(double v) { moneySpent = Math.max(0, v); }

    // ---- generator slots ----
    public int genSlotsUsed() { return genSlotsUsed; }
    public void genSlotsUsed(int used) { genSlotsUsed = Math.max(0, used); dirty = true; }
    public int genSlotsMax() { return genSlotsMax; }
    public void genSlotsMax(int max) { genSlotsMax = Math.max(0, max); dirty = true; }
    public boolean hasFreeGenSlot() { return genSlotsUsed < genSlotsTotal(); }

    /** Extra Gen Slots from the store rank (or an abyssalgens.genslots.<n> node). Kept up to date while online, saved so it also counts offline. */
    private int genSlotsBonus;
    public int genSlotsBonus() { return genSlotsBonus; }
    public void genSlotsBonus(int bonus) { bonus = Math.max(0, bonus); if (bonus != genSlotsBonus) { genSlotsBonus = bonus; dirty = true; } }
    /** Every Gen Slot this player can use: bought / earned ones plus the rank bonus. */
    public int genSlotsTotal() { return genSlotsMax + genSlotsBonus; }

    /** /nick: shown instead of the name in chat, tab and above the head (null = the real name). */
    private String nick;
    public String nick() { return nick; }
    public void nick(String nick) { this.nick = nick == null || nick.isBlank() ? null : nick; dirty = true; }

    // ---- progression ----
    /** XP is a bank: prestiging spends it. */
    public double xp() { return xp; }
    /** Whether the player was already told they can prestige (not saved). */
    public boolean prestigeReady() { return prestigeReady; }
    public void prestigeReady(boolean ready) { prestigeReady = ready; }
    public void xp(double xp) { this.xp = com.abyssalgens.economy.Num.balance(xp); dirty = true; }
    /** Level (never spent). xp() is the XP towards the next level. */
    public int level() { return level; }
    public void level(int level) { this.level = Math.max(0, level); dirty = true; }
    /** null = use the server default. */
    public Boolean autoPrestige() { return autoPrestige; }
    public void autoPrestige(Boolean on) { autoPrestige = on; dirty = true; }
    public int prestige() { return prestige; }
    public void prestige(int prestige) { this.prestige = Math.max(0, prestige); dirty = true; }

    // ---- omnitool ----
    public ToolMode mode() { return mode; }
    public void mode(ToolMode mode) { this.mode = mode; dirty = true; }

    public int enchant(String id) { return enchants.getOrDefault(id, 0); }
    public void enchant(String id, int level) {
        if (level <= 0) enchants.remove(id); else enchants.put(id, level);
        dirty = true;
    }
    public Map<String, Integer> enchants() { return Collections.unmodifiableMap(enchants); }

    // ---- Phase 12C: enchant prestige (0-5 per enchant) ----
    private final Map<String, Integer> enchantPrestige = new HashMap<>();
    public int enchantPrestige(String id) { return enchantPrestige.getOrDefault(id, 0); }
    public void enchantPrestige(String id, int p) {
        if (p <= 0) enchantPrestige.remove(id); else enchantPrestige.put(id, p);
        dirty = true;
    }
    public Map<String, Integer> enchantPrestiges() { return Collections.unmodifiableMap(enchantPrestige); }

    // ---- 19C: enchants whose proc messages this player turned off (kept on /wipe, it's a setting) ----
    private final java.util.Set<String> procMuted = new java.util.HashSet<>();
    public boolean procMuted(String id) { return procMuted.contains(id); }
    public void procMuted(String id, boolean muted) {
        if (muted ? procMuted.add(id) : procMuted.remove(id)) dirty = true;
    }
    public java.util.Set<String> procMutedIds() { return Collections.unmodifiableSet(procMuted); }

    public int perkRolls() { return perkRolls; }
    public void perkRolls(int n) { perkRolls = Math.max(0, n); dirty = true; }
    public long perkTotalRolls() { return perkTotalRolls; }
    public void perkTotalRolls(long n) { perkTotalRolls = Math.max(0, n); dirty = true; }
    /** Rolls since the last pity-rarity (or better) perk. */
    public int perkPity() { return perkPity; }
    public void perkPity(int n) { perkPity = Math.max(0, n); dirty = true; }
    public int perkSaves() { return perkSaves; }
    public void perkSaves(int n) { perkSaves = Math.max(0, n); dirty = true; }
    public String savedPerk() { return savedPerk; }
    public void savedPerk(String key) { savedPerk = key; dirty = true; }
    public Set<String> perkConfirm() { return perkConfirm == null ? null : Collections.unmodifiableSet(perkConfirm); }
    public void perkConfirm(Set<String> rarities) { perkConfirm = rarities == null ? null : new HashSet<>(rarities); dirty = true; }
    public boolean perkAnimation() { return perkAnimation; }
    public void perkAnimation(boolean on) { perkAnimation = on; dirty = true; }

    /** A rolled perk waiting for "equip" or "keep old" ("id:tier"), or null. */
    public String pendingPerk(ToolMode mode) { return pendingPerks.get(mode); }
    public void pendingPerk(ToolMode mode, String key) {
        if (key == null) pendingPerks.remove(mode); else pendingPerks.put(mode, key);
        dirty = true;
    }

    public String equippedPerk(ToolMode mode) { return equippedPerks.get(mode); }
    public void equipPerk(ToolMode mode, String id) {
        if (id == null) equippedPerks.remove(mode); else equippedPerks.put(mode, id);
        dirty = true;
    }

    /** Selected selector tier id for this mode (ore / crop / fish), or null for the default. */
    public String selected(ToolMode mode) { return selected.get(mode); }
    public void select(ToolMode mode, String tierId) { selected.put(mode, tierId); dirty = true; }

    // ---- pets ----
    public Map<String, Integer> pets() { return Collections.unmodifiableMap(pets); }
    public int petCount(String key) { return pets.getOrDefault(key, 0); }
    public int totalPets() {
        int total = 0;
        for (int c : pets.values()) total += c;
        return total;
    }
    public void addPet(String key, int amount) {
        int now = pets.getOrDefault(key, 0) + amount;
        if (now <= 0) pets.remove(key); else pets.put(key, now);
        // never more equipped than owned
        int equipped = 0;
        for (java.util.Iterator<String> it = equippedPets.iterator(); it.hasNext(); ) {
            if (it.next().equals(key) && ++equipped > Math.max(0, now)) it.remove();
        }
        petsChanged();
    }
    public java.util.List<String> equippedPets() { return Collections.unmodifiableList(equippedPets); }
    public int equippedCount(String key) {
        int n = 0;
        for (String k : equippedPets) if (k.equals(key)) n++;
        return n;
    }
    /** 20A: moves every copy (and every equipped copy) of one pet key to another key. */
    public void renamePet(String from, String to) {
        if (from.equals(to)) return;
        Integer count = pets.remove(from);
        if (count == null || count <= 0) return;
        pets.merge(to, count, Integer::sum);
        equippedPets.replaceAll(k -> k.equals(from) ? to : k);
        petsChanged();
    }
    public void equipPet(String key) { equippedPets.add(key); petsChanged(); }
    public void unequipPet(String key) { equippedPets.remove(key); petsChanged(); }
    public void unequipAllPets() { equippedPets.clear(); petsChanged(); }
    public boolean discovered(String petId) { return discovered.contains(petId); }
    public void discover(String petId) { if (discovered.add(petId)) dirty = true; }
    public Set<String> discoveredPets() { return Collections.unmodifiableSet(discovered); }
    public boolean autoDeletes(String petId) { return autoDelete.contains(petId); }
    /** Flips auto-delete for a pet; returns the new state. */
    public boolean toggleAutoDelete(String petId) {
        dirty = true;
        if (autoDelete.remove(petId)) return false;
        autoDelete.add(petId);
        return true;
    }
    public Set<String> autoDeletePets() { return Collections.unmodifiableSet(autoDelete); }
    public int petSlotsBought() { return petSlotsBought; }
    public void petSlotsBought(int n) { petSlotsBought = Math.max(0, n); petsChanged(); }
    public boolean storePetSlot() { return storePetSlot; }
    public void storePetSlot(boolean on) { storePetSlot = on; petsChanged(); }
    public boolean hidePets() { return hidePets; }
    public void hidePets(boolean hide) { hidePets = hide; dirty = true; }

    // ---- 25B rings: "type_zone_stars" -> how many you own; equipped holds keys (a key can be equipped more than once) ----
    private final Map<String, Integer> rings = new HashMap<>();
    private final java.util.List<String> equippedRings = new java.util.ArrayList<>();
    private int ringZone;        // the zone picked at the Ring Zones NPC, 0 = always the newest unlocked
    private long ringsFound;
    public Map<String, Integer> rings() { return Collections.unmodifiableMap(rings); }
    public int ringCount(String key) { return rings.getOrDefault(key, 0); }
    public int totalRings() {
        int total = 0;
        for (int c : rings.values()) total += c;
        return total;
    }
    public void addRing(String key, int amount) {
        int now = rings.getOrDefault(key, 0) + amount;
        if (now <= 0) rings.remove(key); else rings.put(key, now);
        int equipped = 0;                                  // never more equipped than owned
        for (java.util.Iterator<String> it = equippedRings.iterator(); it.hasNext(); ) {
            if (it.next().equals(key) && ++equipped > Math.max(0, now)) it.remove();
        }
        dirty = true;
    }
    public java.util.List<String> equippedRings() { return Collections.unmodifiableList(equippedRings); }
    public int ringEquipped(String key) {
        int n = 0;
        for (String k : equippedRings) if (k.equals(key)) n++;
        return n;
    }
    // 26F: which ring power scale this player's stored ring boosts are on (2 = after the 2x buff). Old files load as 1.
    private int ringScale = 3;
    public int ringScale() { return ringScale; }
    public void ringScale(int scale) { ringScale = scale; dirty = true; }
    /** 26B: moves every copy (and every equipped copy) of one ring key to another key. */
    public void renameRing(String from, String to) {
        if (from.equals(to)) return;
        Integer count = rings.remove(from);
        if (count == null || count <= 0) return;
        rings.merge(to, count, Integer::sum);
        equippedRings.replaceAll(k -> k.equals(from) ? to : k);
        dirty = true;
    }
    public void equipRing(String key) { equippedRings.add(key); dirty = true; }
    public void unequipRing(String key) { equippedRings.remove(key); dirty = true; }
    public void unequipRingAt(int index) { if (index >= 0 && index < equippedRings.size()) { equippedRings.remove(index); dirty = true; } }
    public void unequipAllRings() { equippedRings.clear(); dirty = true; }
    public int ringZone() { return ringZone; }
    public void ringZone(int zone) { ringZone = Math.max(0, zone); dirty = true; }
    public long ringsFound() { return ringsFound; }
    public void ringsFound(long n) { ringsFound = Math.max(0, n); dirty = true; }
    // 25C: Ring Finder upgrade level (bought with Shards) and rings forged
    private int ringFinder;
    private long ringsForged;
    public int ringFinder() { return ringFinder; }
    public void ringFinder(int level) { ringFinder = Math.max(0, level); dirty = true; }
    public long ringsForged() { return ringsForged; }
    public void ringsForged(long n) { ringsForged = Math.max(0, n); dirty = true; }

    // ---- /toggles (stored as the set of toggles switched OFF) and /prefix name style ----
    /** Toggles switched away from their default (most are on by default). */
    private final java.util.EnumSet<Toggle> flipped = java.util.EnumSet.noneOf(Toggle.class);
    public boolean on(Toggle t) { return t == Toggle.PETS ? !hidePets : t.defaultOn != flipped.contains(t); }
    public void set(Toggle t, boolean on) {
        if (t == Toggle.PETS) { hidePets(!on); return; }
        if (on == t.defaultOn) flipped.remove(t); else flipped.add(t);
        dirty = true;
    }
    /** Toggles that are off / on, for saving. */
    public java.util.List<Toggle> toggles(boolean on) {
        java.util.List<Toggle> out = new java.util.ArrayList<>();
        for (Toggle t : Toggle.values()) if (t != Toggle.PETS && on(t) == on) out.add(t);
        return out;
    }



    // ---- 16C: tutorial ----
    /** -1 = not started; otherwise the index of the current step. */
    private int tutorialStep = -1;
    private boolean tutorialDone;
    public int tutorialStep() { return tutorialStep; }
    public void tutorialStep(int step) { tutorialStep = step; dirty = true; }
    public boolean tutorialDone() { return tutorialDone; }
    public void tutorialDone(boolean done) { tutorialDone = done; dirty = true; }
    public int petUpgrade(String id) { return petUpgrades.getOrDefault(id, 0); }
    public void petUpgrade(String id, int level) {
        if (level <= 0) petUpgrades.remove(id); else petUpgrades.put(id, level);
        petsChanged();
    }
    public Map<String, Integer> petUpgrades() { return Collections.unmodifiableMap(petUpgrades); }

    // ---- Prestige Shop (Phase 7D) ----
    private long prestigePoints;
    private final Map<String, Integer> prestigeShop = new HashMap<>();
    public long prestigePoints() { return prestigePoints; }
    public void prestigePoints(long n) { prestigePoints = Math.max(0, n); dirty = true; }
    public int prestigeShop(String id) { return prestigeShop.getOrDefault(id, 0); }
    public void prestigeShop(String id, int level) {
        if (level <= 0) prestigeShop.remove(id); else prestigeShop.put(id, level);
        dirty = true;
    }
    public Map<String, Integer> prestigeShopLevels() { return Collections.unmodifiableMap(prestigeShop); }

    // ---- Armor (Phase 9B): current set (0-based) and the level of its 4 pieces ----
    private int armorSet;
    private final int[] armorLevels = new int[4];
    public int armorSet() { return armorSet; }
    public void armorSet(int set) { armorSet = Math.max(0, set); dirty = true; }
    public int armorLevel(int piece) { return armorLevels[piece]; }
    public void armorLevel(int piece, int level) { armorLevels[piece] = Math.max(0, level); dirty = true; }

    // ---- Crates (Phase 7E) ----
    /** An active potion: reward key (MONEY / TOKENS / PEARLS / XP / ALL), multiplier, end time (epoch ms). */
    public record Potion(String reward, double multi, long ends) {}

    private final Map<String, Long> keys = new HashMap<>();
    private final java.util.List<Potion> potions = new java.util.ArrayList<>();
    private final Set<String> seasonalRanks = new java.util.LinkedHashSet<>();

    public long keys(String id) { return keys.getOrDefault(id, 0L); }
    public void keys(String id, long amount) {
        if (amount <= 0) keys.remove(id); else keys.put(id, amount);
        dirty = true;
    }
    public Map<String, Long> allKeys() { return Collections.unmodifiableMap(keys); }

    /** Active potions (expired ones are dropped here). */
    public java.util.List<Potion> potions() {
        long now = System.currentTimeMillis();
        if (potions.removeIf(p -> p.ends() <= now)) dirty = true;
        return Collections.unmodifiableList(potions);
    }
    /** Adds a potion; the same reward + multi just gets more time. */
    public void addPotion(String reward, double multi, long millis) {
        long now = System.currentTimeMillis();
        potions.removeIf(p -> p.ends() <= now);
        for (int i = 0; i < potions.size(); i++) {
            Potion p = potions.get(i);
            if (p.reward().equals(reward) && p.multi() == multi) {
                potions.set(i, new Potion(reward, multi, p.ends() + millis));
                dirty = true;
                return;
            }
        }
        potions.add(new Potion(reward, multi, now + millis));
        dirty = true;
    }
    public void loadPotion(Potion p) { potions.add(p); }

    // ---- 22B: the Booster Backpack (/boosterbackpack) ----
    /** A stored potion: reward key, multiplier and minutes. Stacks by all three. */
    public record StoredBooster(String reward, double multi, double minutes) {}

    private final Map<StoredBooster, Long> backpack = new java.util.LinkedHashMap<>();
    /** Paused potions: here `ends` is the time left in milliseconds, not an end time. */
    private final java.util.List<Potion> pausedPotions = new java.util.ArrayList<>();

    public Map<StoredBooster, Long> backpack() { return Collections.unmodifiableMap(backpack); }
    public long stored(StoredBooster b) { return backpack.getOrDefault(b, 0L); }
    public void storeBooster(StoredBooster b, long amount) {
        if (amount <= 0) return;
        backpack.merge(b, amount, Long::sum);
        dirty = true;
    }
    public boolean takeBooster(StoredBooster b, long amount) {
        long have = stored(b);
        if (amount <= 0 || have < amount) return false;
        if (have == amount) backpack.remove(b); else backpack.put(b, have - amount);
        dirty = true;
        return true;
    }
    /**
     * Merges every stored booster with the same reward and multi into one, adding up the time
     * (two x3 Shards 20m = one x3 Shards 40m). Returns how many groups were merged.
     */
    public int mergeBoosters() {
        Map<String, double[]> groups = new java.util.LinkedHashMap<>();
        Map<String, Integer> entries = new HashMap<>();
        for (Map.Entry<StoredBooster, Long> e : backpack.entrySet()) {
            String k = e.getKey().reward() + "|" + e.getKey().multi();
            groups.computeIfAbsent(k, x -> new double[1])[0] += e.getKey().minutes() * e.getValue();
            entries.merge(k, e.getValue() > 1 ? 2 : 1, Integer::sum);
        }
        int merged = 0;
        Map<StoredBooster, Long> out = new java.util.LinkedHashMap<>();
        for (Map.Entry<StoredBooster, Long> e : backpack.entrySet()) {
            String k = e.getKey().reward() + "|" + e.getKey().multi();
            if (entries.getOrDefault(k, 1) <= 1) { out.merge(e.getKey(), e.getValue(), Long::sum); continue; }
            double[] total = groups.remove(k);
            if (total == null) continue;
            out.merge(new StoredBooster(e.getKey().reward(), e.getKey().multi(), Math.round(total[0] * 100) / 100.0), 1L, Long::sum);
            merged++;
        }
        if (merged > 0) {
            backpack.clear();
            backpack.putAll(out);
            dirty = true;
        }
        return merged;
    }
    public void loadStoredBooster(StoredBooster b, long amount) { if (amount > 0) backpack.merge(b, amount, Long::sum); }

    public java.util.List<Potion> pausedPotions() { return Collections.unmodifiableList(pausedPotions); }
    public boolean potionsPaused() { return !pausedPotions.isEmpty(); }
    public void loadPausedPotion(Potion p) { if (p.ends() > 0) pausedPotions.add(p); }
    /** Stops the clock on every active potion. Returns how many were paused. */
    public int pausePotions() {
        long now = System.currentTimeMillis();
        int n = 0;
        for (Potion p : potions) {
            long left = p.ends() - now;
            if (left <= 0) continue;
            boolean added = false;
            for (int i = 0; i < pausedPotions.size(); i++) {
                Potion q = pausedPotions.get(i);
                if (q.reward().equals(p.reward()) && q.multi() == p.multi()) {
                    pausedPotions.set(i, new Potion(q.reward(), q.multi(), q.ends() + left));
                    added = true;
                    break;
                }
            }
            if (!added) pausedPotions.add(new Potion(p.reward(), p.multi(), left));
            n++;
        }
        potions.clear();
        dirty = true;
        return n;
    }
    /** Starts every paused potion again with the time it had left. Returns how many. */
    public int resumePotions() {
        int n = pausedPotions.size();
        for (Potion p : pausedPotions) addPotion(p.reward(), p.multi(), p.ends());
        pausedPotions.clear();
        dirty = true;
        return n;
    }
    /** A copy of the unexpired potions, without changing anything (safe for saving). */
    public java.util.List<Potion> potionSnapshot() {
        long now = System.currentTimeMillis();
        return new java.util.ArrayList<>(potions).stream().filter(p -> p.ends() > now).toList();
    }

    // ---- temporary store ranks from crates (rank id -> ends, epoch ms). Kept on /wipe like the real ranks ----
    private final Map<String, Long> tempRanks = new HashMap<>();
    /** Unexpired temporary ranks (expired ones are dropped here). */
    public Map<String, Long> tempRanks() {
        long now = System.currentTimeMillis();
        if (tempRanks.values().removeIf(end -> end <= now)) dirty = true;
        return Collections.unmodifiableMap(tempRanks);
    }
    /** Adds time to a temporary rank (a new one starts now). */
    public void addTempRank(String id, long millis) {
        long now = System.currentTimeMillis();
        long from = Math.max(now, tempRanks.getOrDefault(id, 0L));
        tempRanks.put(id, from + millis);
        dirty = true;
    }
    void loadTempRank(String id, long ends) { if (ends > System.currentTimeMillis()) tempRanks.put(id, ends); }
    /** 38: the temporary ranks as LuckPerms has them right now (this copy is used while the player is offline). */
    public void replaceTempRanks(Map<String, Long> ranks) {
        if (tempRanks.equals(ranks)) return;
        tempRanks.clear();
        tempRanks.putAll(ranks);
        dirty = true;
    }

    // ---- 38: this player's store ranks have been moved into LuckPerms (from then on LuckPerms is the truth) ----
    private boolean ranksInLuckPerms;
    public boolean ranksInLuckPerms() { return ranksInLuckPerms; }
    public void ranksInLuckPerms(boolean moved) { ranksInLuckPerms = moved; dirty = true; }

    // ---- starter pack (10 tier-1 gens on the first join) ----
    private boolean starterGiven;
    public boolean starterGiven() { return starterGiven; }
    public void starterGiven(boolean given) { starterGiven = given; dirty = true; }

    /** Old seasonal ranks (Frostbite...). No longer used: crates give 1-week real ranks now. */
    public Set<String> seasonalRanks() { return Collections.unmodifiableSet(seasonalRanks); }
    public boolean addSeasonalRank(String id) {
        boolean added = seasonalRanks.add(id);
        if (added) dirty = true;
        return added;
    }
    /** Egg picked in the Egg Selector, or null for the best one unlocked. */
    public String selectedEgg() { return selectedEgg; }
    public void selectedEgg(String id) { selectedEgg = id; dirty = true; }
    /** Cached pet multiplier (NaN = needs recalculating). */
    public double petMultiCache() { return petMultiCache; }
    public void petMultiCache(double v) { petMultiCache = v; }
    public void petsChanged() { petMultiCache = Double.NaN; dirty = true; }

    // ---- tool upgrades ----
    public int toolLevel(ToolMode mode) { return toolLevels.getOrDefault(mode, 0); }
    public void toolLevel(ToolMode mode, int level) { toolLevels.put(mode, Math.max(0, level)); dirty = true; }
    /** Index of the skin the player chose to wear, or -1 for their newest. */
    // 27B: Tool Ascends (every tool reset for x2 prices and +25% tool buff each)
    /** 29D: staff took this player's Omnitool (/omnitool take); it isn't given back until /omnitool give. */
    private boolean toolTaken;
    public boolean toolTaken() { return toolTaken; }
    public void toolTaken(boolean taken) { toolTaken = taken; dirty = true; }

    // ---- economy overhaul ----
    /** Which economy migration this player's data has had (24 = the v24 enchant / slot migration ran). */
    // ---- 2026-12-13: Credits from fixed rewards this season (com.ascendinggens.store.SeasonCredits) ----
    private int creditSeason;
    private long seasonCredits;
    /** Credits from fixed rewards in this season (0 if the saved count is from another season). */
    public long seasonCredits(int season) { return season == creditSeason ? seasonCredits : 0; }
    public void seasonCredits(int season, long earned) { creditSeason = season; seasonCredits = Math.max(0, earned); dirty = true; }
    public int creditSeason() { return creditSeason; }
    public long seasonCreditsRaw() { return seasonCredits; }

    private int economyVersion;
    public int economyVersion() { return economyVersion; }
    public void economyVersion(int v) { economyVersion = Math.max(0, v); dirty = true; }
    /** Generator Overclock level (multiplies generator Money, see generators.yml overclock). */
    private int genOverclock;
    public int genOverclock() { return genOverclock; }
    public void genOverclock(int v) { genOverclock = Math.max(0, v); dirty = true; }

    private int toolAscends;
    public int toolAscends() { return toolAscends; }
    public void toolAscends(int n) { toolAscends = Math.max(0, n); dirty = true; }
    public int toolSkin(ToolMode mode) { return toolSkins.getOrDefault(mode, -1); }
    public void toolSkin(ToolMode mode, int skin) { toolSkins.put(mode, skin); dirty = true; }
    /** 41: which upgrade level (1-5) of the worn tool's look is shown; 0 = the newest one. */
    private final Map<ToolMode, Integer> toolStages = new EnumMap<>(ToolMode.class);
    public int toolStage(ToolMode mode) { return toolStages.getOrDefault(mode, 0); }
    public void toolStage(ToolMode mode, int stage) { toolStages.put(mode, Math.max(0, stage)); dirty = true; }

    // ---- store ----
    public String rank() { return rank; }
    public void rank(String id) { rank = id; dirty = true; }
    // staff rank id (staff.yml), shown instead of the store rank; null = none
    private String staffRank;
    public String staffRank() { return staffRank; }
    public void staffRank(String id) { staffRank = id; dirty = true; }

    /** /multi set: an extra multiplier an admin gave this player, per reward (missing = x1). /wipe removes it. */
    private final Map<com.abyssalgens.currency.Reward, Double> adminMultis =
            new java.util.concurrent.ConcurrentHashMap<>();
    public double adminMulti(com.abyssalgens.currency.Reward r) { return adminMultis.getOrDefault(r, 1.0); }
    public void adminMulti(com.abyssalgens.currency.Reward r, double multi) {
        if (multi == 1) adminMultis.remove(r); else adminMultis.put(r, multi);
        dirty = true;
    }
    public Map<com.abyssalgens.currency.Reward, Double> adminMultis() { return Collections.unmodifiableMap(adminMultis); }

    /**
     * /wipe: resets every stat back to a new player. KEPT: store rank, staff rank, gamepasses,
     * seasonal ranks, Credits, pet slots paid for, and personal settings.
     */
    public void wipe(Map<Currency, Double> starting, int genSlots) {
        double credits = get(Currency.CREDITS);
        for (Currency c : Currency.values()) balances.put(c, starting.getOrDefault(c, 0.0));
        balances.put(Currency.CREDITS, credits);
        genSlotsUsed = 0;
        genSlotsMax = genSlots;
        xp = 0;
        prestigeReady = false;
        prestige = 0;
        level = 0;
        mode = ToolMode.PICKAXE;
        enchants.clear();
        enchantPrestige.clear();
        perkRolls = 0;
        perkTotalRolls = 0;
        perkPity = 0;
        perkSaves = 0;
        savedPerk = null;
        equippedPerks.clear();
        pendingPerks.clear();
        selected.clear();
        pets.clear();
        equippedPets.clear();
        discovered.clear();
        autoDelete.clear();
        petUpgrades.clear();
        selectedEgg = null;
        petMultiCache = Double.NaN;
        petSlotsBought = 0;   // 12A: bought pet slots and gamepasses are wiped too
        gamepasses.clear();
        adminMultis.clear();        // /multi set
        toolLevels.clear();
        toolSkins.clear();
        toolStages.clear();         // 41
        toolAscends = 0;            // 27B
        genOverclock = 0;           // economy overhaul
        prestigePoints = 0;
        prestigeShop.clear();
        armorSet = 0;
        java.util.Arrays.fill(armorLevels, 0);
        keys.clear();
        potions.clear();
        backpack.clear();           // 22B
        pausedPotions.clear();
        blocksMined = 0;
        cropsHarvested = 0;
        fishCaught = 0;
        moneySpent = 0;
        abilities.clear();          // 19A: abilities are wiped too
        equippedAbility.clear();
        rings.clear();              // 25B: rings are wiped too
        equippedRings.clear();
        ringZone = 0;
        ringsFound = 0;
        ringFinder = 0;             // 25C
        ringsForged = 0;
        dirty = true;
    }
    /**
     * Season reset (com.ascendinggens.season): resets the systems in {@code reset} (season-reset.yml names) and keeps
     * everything else. Celestial Jade, the store rank, gamepasses, bought pet slots and AFK pad levels are never
     * touched here. {@code inventorySeason} > 0 marks the inventory to be cleared on the next join.
     */
    public void seasonReset(java.util.Set<String> reset, Map<Currency, Double> starting, int genSlots, int inventorySeason) {
        if (reset.contains("currencies")) {
            for (Currency c : Currency.values()) if (c != Currency.CREDITS) balances.put(c, starting.getOrDefault(c, 0.0));
        }
        if (reset.contains("prestige")) {
            xp = 0;
            prestigeReady = false;
            prestige = 0;
            level = 0;
            prestigePoints = 0;
            prestigeShop.clear();
            selected.clear();           // ore / crop / zone selections follow the unlocks
            adminMultis.clear();
        }
        if (reset.contains("enchants")) {
            enchants.clear();
            enchantPrestige.clear();
        }
        if (reset.contains("tools")) {
            mode = ToolMode.PICKAXE;
            toolLevels.clear();
            toolSkins.clear();
            toolStages.clear();
            toolAscends = 0;
        }
        if (reset.contains("generators")) {
            genSlotsUsed = 0;
            genSlotsMax = genSlots;
            genOverclock = 0;
        }
        if (reset.contains("pets")) {
            pets.clear();
            equippedPets.clear();
            discovered.clear();
            autoDelete.clear();
            petUpgrades.clear();
            selectedEgg = null;
            petMultiCache = Double.NaN;
        }
        if (reset.contains("armor")) {
            armorSet = 0;
            java.util.Arrays.fill(armorLevels, 0);
        }
        if (reset.contains("rings")) {
            rings.clear();
            equippedRings.clear();
            ringZone = 0;
            ringsFound = 0;
            ringFinder = 0;
            ringsForged = 0;
        }
        if (reset.contains("crate-items")) {
            keys.clear();
            potions.clear();
            backpack.clear();
            pausedPotions.clear();
        }
        if (reset.contains("abilities")) {
            abilities.clear();
            equippedAbility.clear();
        }
        if (reset.contains("tool-perks")) {
            perkRolls = 0;
            perkTotalRolls = 0;
            perkPity = 0;
            perkSaves = 0;
            savedPerk = null;
            equippedPerks.clear();
            pendingPerks.clear();
        }
        if (reset.contains("milestones")) milestones.clear();
        if (reset.contains("stats")) {
            blocksMined = 0;
            cropsHarvested = 0;
            fishCaught = 0;
            moneySpent = 0;
        }
        if (reset.contains("starter")) starterGiven = false;
        if (reset.contains("inventories") && inventorySeason > 0) pendingInventoryReset = inventorySeason;
        dirty = true;
    }

    /** Season whose inventory reset is still to be done on this player's next join (0 = none). */
    private int pendingInventoryReset;
    public int pendingInventoryReset() { return pendingInventoryReset; }
    public void pendingInventoryReset(int season) { pendingInventoryReset = Math.max(0, season); dirty = true; }

    public boolean hasGamepass(String id) { return gamepasses.contains(id); }
    public void addGamepass(String id) { if (gamepasses.add(id)) dirty = true; }
    public void removeGamepass(String id) { if (gamepasses.remove(id)) dirty = true; }
    public Set<String> gamepasses() { return Collections.unmodifiableSet(gamepasses); }

    // ---- stats ----
    public long blocksMined() { return blocksMined; }
    public long cropsHarvested() { return cropsHarvested; }
    public long fishCaught() { return fishCaught; }
    public void addStat(ToolMode mode, long amount) {
        switch (mode) {
            case PICKAXE -> blocksMined += amount;
            case HOE -> cropsHarvested += amount;
            case ROD -> fishCaught += amount;
        }
        dirty = true;
    }
    // ---- AFK zone upgrades (bought with Credits, so kept on /wipe): mode -> level ----
    private final Map<ToolMode, Integer> afkLevels = new EnumMap<>(ToolMode.class);
    public int afkLevel(ToolMode mode) { return afkLevels.getOrDefault(mode, 0); }
    public void afkLevel(ToolMode mode, int level) { afkLevels.put(mode, Math.max(0, level)); dirty = true; }
    void loadAfkLevel(ToolMode mode, int level) { afkLevels.put(mode, Math.max(0, level)); }

    // ---- 17A abilities (won from the Monthly Crate, so kept on /wipe): owned ids + the one equipped per tool ----
    private final Set<String> abilities = new HashSet<>();
    private final Map<ToolMode, String> equippedAbility = new EnumMap<>(ToolMode.class);
    public boolean hasAbility(String id) { return abilities.contains(id); }
    public boolean addAbility(String id) { boolean added = abilities.add(id); if (added) dirty = true; return added; }
    public void removeAbility(String id) {
        if (abilities.remove(id)) dirty = true;
        equippedAbility.values().removeIf(id::equals);
    }
    public Set<String> abilities() { return Collections.unmodifiableSet(abilities); }
    public String equippedAbility(ToolMode mode) { return equippedAbility.get(mode); }
    public void equipAbility(ToolMode mode, String id) {
        if (id == null) equippedAbility.remove(mode); else equippedAbility.put(mode, id);
        dirty = true;
    }
    void loadAbilities(java.util.Collection<String> owned, Map<ToolMode, String> equipped) {
        abilities.addAll(owned);
        for (Map.Entry<ToolMode, String> e : equipped.entrySet()) {
            if (abilities.contains(e.getValue())) equippedAbility.put(e.getKey(), e.getValue());
        }
    }
    public Map<ToolMode, String> equippedAbilities() { return Collections.unmodifiableMap(equippedAbility); }

    // ---- 18A cosmetics (won from the Christmas Case, kept on /wipe): owned ids ("style:pink") + equipped per kind ----
    // 18G: you can own several copies of a set (id -> how many); extras can be sold on the AH
    private final Map<String, Integer> cosmetics = new java.util.LinkedHashMap<>();
    private final Map<String, String> equippedCosmetics = new HashMap<>();
    public boolean hasCosmetic(String id) { return cosmetics.getOrDefault(id, 0) > 0; }
    public int cosmeticCount(String id) { return cosmetics.getOrDefault(id, 0); }
    /** Adds one copy. True if it's the first copy (the set is new to the player). */
    public boolean addCosmetic(String id) {
        int before = cosmetics.getOrDefault(id, 0);
        cosmetics.put(id, before + 1);
        dirty = true;
        return before == 0;
    }
    /** Takes away one copy (the last copy also takes it off if worn). */
    public boolean removeCosmetic(String id) {
        int before = cosmetics.getOrDefault(id, 0);
        if (before <= 0) return false;
        if (before == 1) {
            cosmetics.remove(id);
            equippedCosmetics.values().removeIf(id::equals);
        } else {
            cosmetics.put(id, before - 1);
        }
        dirty = true;
        return true;
    }
    /** Takes away every copy. */
    public boolean removeAllCosmetic(String id) {
        boolean removed = cosmetics.remove(id) != null;
        if (equippedCosmetics.values().removeIf(id::equals)) removed = true;
        if (removed) dirty = true;
        return removed;
    }
    public Set<String> cosmetics() { return Collections.unmodifiableSet(cosmetics.keySet()); }
    /** Every copy, one id per copy (how they're saved). */
    public java.util.List<String> cosmeticCopies() {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (var e : cosmetics.entrySet()) for (int i = 0; i < e.getValue(); i++) out.add(e.getKey());
        return out;
    }
    /** kind key (style, chat, glow) -> the cosmetic id worn. */
    public String equippedCosmetic(String kind) { return equippedCosmetics.get(kind); }
    public void equipCosmetic(String kind, String id) {
        if (id == null) equippedCosmetics.remove(kind); else equippedCosmetics.put(kind, id);
        dirty = true;
    }
    public Map<String, String> equippedCosmetics() { return Collections.unmodifiableMap(equippedCosmetics); }
    void loadCosmetics(java.util.Collection<String> owned, Map<String, String> equipped) {
        for (String id : owned) cosmetics.merge(id, 1, Integer::sum);
        equippedCosmetics.putAll(equipped);
    }

    // ---- 14F milestones: category -> bitmask of claimed milestones. Kept on /wipe (like Credits) ----
    private final Map<String, Long> milestones = new HashMap<>();
    public boolean milestoneClaimed(String category, int index) {
        return (milestones.getOrDefault(category, 0L) & (1L << index)) != 0;
    }
    public void claimMilestone(String category, int index) {
        milestones.merge(category, 1L << index, (a, b) -> a | b);
        dirty = true;
    }
    public Map<String, Long> milestoneMasks() { return Collections.unmodifiableMap(milestones); }
    void loadMilestones(String category, long mask) { milestones.put(category, mask); }

    void stats(long mined, long harvested, long caught) {
        blocksMined = mined;
        cropsHarvested = harvested;
        fishCaught = caught;
    }

    boolean dirty() { return dirty; }
    void clean() { dirty = false; }
    void markDirty() { dirty = true; }
}
