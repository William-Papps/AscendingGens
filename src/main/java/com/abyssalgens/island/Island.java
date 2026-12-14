package com.abyssalgens.island;

import com.abyssalgens.currency.Currency;
import org.bukkit.block.Block;
import org.bukkit.entity.TextDisplay;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** One player's island (its own world since 14E): generators, Infinite Collector, team and upgrades. Main thread only. */
public final class Island {

    private final UUID owner;
    private String ownerName;
    private String name;
    /** Old plot number in the shared islands world (only used to move old islands into their own world). */
    private final int index;
    private final long created;

    /** The island's own world, and the plot's north-west corner in it. */
    String worldName;
    int x0, z0;
    /** True until an old island's blocks have been copied from the shared world. */
    boolean needsMove;
    /** Version of the sanctuary scenery laid around the plot (0 = none yet). See DomainScenery. */
    int scenery;

    // home (absolute coordinates in the island's world)
    double homeX, homeY, homeZ;
    float homeYaw, homePitch;
    // collector block
    int collectorX, collectorY, collectorZ;
    TextDisplay collectorHologram;

    private final Map<Long, GenStack> gens = new HashMap<>();
    /** Collector storage: tier level -> drops waiting to be sold. */
    private final Map<Integer, Long> storage = new TreeMap<>();
    private boolean autosell;
    private double earned;

    /** Team members (not the owner): uuid -> last known name. */
    private final Map<UUID, String> members = new LinkedHashMap<>();
    /** Everything the team earned while on this island (for /istop). */
    private final Map<Currency, Double> totals = new EnumMap<>(Currency.class);
    /** /is upgrades: branch id -> level. */
    private final Map<String, Integer> upgrades = new HashMap<>();
    /** Leftover part of a generation cycle from the gen speed upgrade. */
    double genCarry;
    /** When a player was last in the island's world (to unload it when it's been empty a while). */
    long lastUsed = System.currentTimeMillis();

    private boolean dirty;

    public Island(UUID owner, String ownerName, String name, int index, long created) {
        this.owner = owner;
        this.ownerName = ownerName;
        this.name = name;
        this.index = index;
        this.created = created;
    }

    public UUID owner() { return owner; }
    public String ownerName() { return ownerName; }
    public void ownerName(String n) { if (n != null && !n.equals(ownerName)) { ownerName = n; dirty = true; } }
    public String name() { return name; }
    public void name(String name) { this.name = name; dirty = true; }
    public int index() { return index; }
    public long created() { return created; }
    public String worldName() { return worldName; }
    public int x0() { return x0; }
    public int z0() { return z0; }

    // ---- team ----
    public boolean isOwner(UUID id) { return owner.equals(id); }
    public boolean isMember(UUID id) { return owner.equals(id) || members.containsKey(id); }
    public Map<UUID, String> members() { return Collections.unmodifiableMap(members); }
    public int teamSize() { return 1 + members.size(); }
    void addMember(UUID id, String name) { members.put(id, name); dirty = true; }
    void removeMember(UUID id) { if (members.remove(id) != null) dirty = true; }
    public void memberName(UUID id, String name) {
        if (members.containsKey(id) && name != null && !name.equals(members.get(id))) { members.put(id, name); dirty = true; }
    }

    // ---- totals ----
    public double total(Currency c) { return totals.getOrDefault(c, 0.0); }
    void addTotal(Currency c, double amount) { totals.merge(c, amount, Double::sum); dirty = true; }
    Map<Currency, Double> totals() { return totals; }

    // ---- upgrades ----
    public int upgrade(String branch) { return upgrades.getOrDefault(branch, 0); }
    void upgrade(String branch, int level) { upgrades.put(branch, level); dirty = true; }
    Map<String, Integer> upgrades() { return upgrades; }

    // ---- generators ----
    public Collection<GenStack> gens() { return Collections.unmodifiableCollection(gens.values()); }
    public GenStack gen(Block block) { return gens.get(GenStack.key(block)); }
    public void addGen(GenStack stack) { gens.put(stack.key(), stack); dirty = true; }
    public void removeGen(GenStack stack) { gens.remove(stack.key()); dirty = true; }
    /** True while this exact stack is still on the island (AscendingGens: queued production skips removed stacks). */
    public boolean hasGen(GenStack stack) { return gens.get(stack.key()) == stack; }

    public int totalGenerators() {
        int total = 0;
        for (GenStack s : gens.values()) total += s.amount();
        return total;
    }

    public int stackCount() { return gens.size(); }

    // ---- collector ----
    /** collectorY is NO_COLLECTOR while the owner has picked the collector up to move it. */
    public static final int NO_COLLECTOR = Integer.MIN_VALUE;

    public boolean hasCollector() { return collectorY != NO_COLLECTOR; }

    public boolean isCollector(Block block) {
        return hasCollector() && block.getX() == collectorX && block.getY() == collectorY && block.getZ() == collectorZ;
    }

    public void collector(int x, int y, int z) {
        collectorX = x;
        collectorY = y;
        collectorZ = z;
        dirty = true;
    }

    public Map<Integer, Long> storage() { return Collections.unmodifiableMap(storage); }
    public void store(int tier, long amount) {
        if (amount <= 0) return;
        storage.merge(tier, amount, Long::sum);
        dirty = true;
    }
    public long takeStored(int tier) {
        Long amount = storage.remove(tier);
        if (amount != null) dirty = true;
        return amount == null ? 0 : amount;
    }
    public boolean autosell() { return autosell; }
    public void autosell(boolean on) { autosell = on; dirty = true; }
    public double earned() { return earned; }
    public void addEarned(double amount) { earned += amount; dirty = true; }

    public void markDirty() { dirty = true; }
    boolean dirty() { return dirty; }
    void clean() { dirty = false; }

    // loading helpers
    void loadStorage(int tier, long amount) { storage.put(tier, amount); }
    void loadEarned(double amount) { earned = amount; }
    void loadAutosell(boolean on) { autosell = on; }
}
