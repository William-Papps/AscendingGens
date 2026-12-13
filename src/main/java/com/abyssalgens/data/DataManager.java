package com.abyssalgens.data;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Loads and saves one YAML file per player in plugins/AscendingGens/players/.
 * All disk access runs on a single background thread, so a save always finishes
 * before the next load of the same player (no lost money on quick rejoin).
 */
public final class DataManager {

    private final AbyssalGens plugin;
    private final File folder;
    private final Map<UUID, PlayerData> cache = new ConcurrentHashMap<>();
    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "AscendingGens-IO");
        t.setDaemon(true);
        return t;
    });
    private BukkitTask autosaveTask;

    public DataManager(AbyssalGens plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "players");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Could not create " + folder);
        }
    }

    /** Data for an online (or already loaded) player, or null. */
    public PlayerData get(UUID uuid) {
        return cache.get(uuid);
    }

    /** Everyone currently loaded (online players plus anyone being edited). */
    public Collection<PlayerData> loaded() {
        return cache.values();
    }

    /** Called off the main thread while the player is logging in. */
    public void preload(UUID uuid, String name) {
        if (cache.containsKey(uuid)) return;
        PlayerData data = waitFor(uuid, name);
        if (data != null) cache.putIfAbsent(uuid, data);
    }

    /** Returns cached data, loading it from disk if needed. */
    public PlayerData getOrLoad(UUID uuid, String name) {
        PlayerData data = cache.get(uuid);
        if (data != null) return data;
        data = waitFor(uuid, name);
        if (data == null) data = createNew(uuid, name);
        PlayerData existing = cache.putIfAbsent(uuid, data);
        return existing != null ? existing : data;
    }

    /**
     * Edits a player's data whether they are online or not. Offline players are
     * loaded, edited, saved and dropped from memory again.
     */
    public void edit(UUID uuid, String name, Consumer<PlayerData> editor) {
        boolean wasLoaded = cache.containsKey(uuid);
        PlayerData data = getOrLoad(uuid, name);
        editor.accept(data);
        boolean online = Bukkit.getPlayer(uuid) != null;
        if (!wasLoaded && !online) {
            cache.remove(uuid);
            save(data);
        }
    }

    /** Saves and forgets a player (on quit). */
    public void unload(UUID uuid) {
        PlayerData data = cache.remove(uuid);
        if (data != null) save(data);
    }

    /** Queues an asynchronous save. Builds the YAML on the calling (main) thread. */
    public void save(PlayerData data) {
        YamlConfiguration yaml = serialize(data);
        File file = fileFor(data.uuid());
        data.clean();
        if (io.isShutdown()) {
            write(yaml, file);
        } else {
            io.execute(() -> write(yaml, file));
        }
    }

    /** Season reset / backups: saves every player in memory and waits until every queued write is on disk. */
    public void flushAll() {
        for (PlayerData data : List.copyOf(cache.values())) save(data);
        if (io.isShutdown()) return;
        try {
            io.submit(() -> { }).get(60, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            plugin.getLogger().warning("Waiting for player data writes failed: " + e);
        }
    }

    /** Every player who has a data file (uuid from the file name). */
    public List<UUID> knownPlayers() {
        List<UUID> out = new ArrayList<>();
        File[] files = folder.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return out;
        for (File f : files) {
            try {
                out.add(UUID.fromString(f.getName().substring(0, f.getName().length() - 4)));
            } catch (IllegalArgumentException ignored) { }
        }
        return out;
    }

    /** The saved name of a player, or the uuid. */
    public String savedName(UUID id) {
        PlayerData d = cache.get(id);
        if (d != null) return d.name();
        File f = fileFor(id);
        return f.exists() ? YamlConfiguration.loadConfiguration(f).getString("name", id.toString()) : id.toString();
    }

    public void startAutosave() {
        long minutes = Math.max(1, plugin.getConfig().getLong("autosave-minutes", 5));
        long ticks = minutes * 60 * 20;
        autosaveTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // 28A: a few players per tick, not everyone in the same tick
            List<PlayerData> dirty = new ArrayList<>();
            for (PlayerData data : cache.values()) if (data.dirty()) dirty.add(data);
            for (int i = 0; i < dirty.size(); i++) {
                PlayerData data = dirty.get(i);
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (data.dirty() && cache.get(data.uuid()) == data) save(data);
                }, 1L + i / 5);
            }
        }, ticks, ticks);
    }

    /** Flushes everything to disk. Called from onDisable. */
    public void shutdown() {
        if (autosaveTask != null) autosaveTask.cancel();
        io.shutdown();
        try {
            if (!io.awaitTermination(10, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Timed out waiting for pending saves.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        for (PlayerData data : cache.values()) {
            write(serialize(data), fileFor(data.uuid()));
        }
        cache.clear();
    }

    // ------------------------------------------------------------------

    private PlayerData waitFor(UUID uuid, String name) {
        if (io.isShutdown()) return readFile(uuid, name);
        try {
            return io.submit(() -> readFile(uuid, name)).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load data for " + uuid, e.getCause());
            return null;
        }
    }

    private PlayerData readFile(UUID uuid, String name) {
        File file = fileFor(uuid);
        if (!file.exists()) return createNew(uuid, name);

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        PlayerData data = new PlayerData(uuid, yaml.getString("name", name));
        data.name(name);
        for (Currency c : Currency.values()) {
            String path = "balances." + c.key();
            if (!yaml.contains(path) && c.legacyKey() != null) path = "balances." + c.legacyKey();
            data.set(c, yaml.getDouble(path, 0));
        }
        data.genSlotsMax(yaml.getInt("gen-slots.max", defaultSlots()));
        data.genSlotsUsed(yaml.getInt("gen-slots.used", 0));
        data.genSlotsBonus(yaml.getInt("gen-slots.rank-bonus", 0));
        data.nick(yaml.getString("nick"));
        data.xp(yaml.getDouble("xp", 0));
        data.prestige(yaml.getInt("prestige", 0));
        var g = plugin.gameplay();
        if (yaml.getBoolean("levels-reset", false)) {
            data.level(yaml.getInt("level", 0));
        } else {
            // Phase 7A: levels go back to 0 every prestige. Before, levels kept going up (P1 at 20, P2 at 25 ...),
            // so turn the progress inside the current prestige into the same % of the new level goal.
            int p = data.prestige();
            int old = yaml.getInt("level", 0);
            int goal = g.firstLevel + g.levelStep * p;
            if (p > 0 && yaml.contains("level")) {
                int from = g.firstLevel + g.levelStep * (p - 1);
                double part = Math.max(0, Math.min(1, (old - from) / (double) g.levelStep));
                data.level((int) Math.floor(part * goal));
            } else {
                data.level(Math.min(old, goal));
            }
            // and give the "1 generator slot every 3 prestiges" reward for the prestiges they already have
            data.genSlotsMax(data.genSlotsMax() + p / g.prestigeSlotEvery * g.prestigeSlotReward);
        }
        if (yaml.contains("auto-prestige")) data.autoPrestige(yaml.getBoolean("auto-prestige"));

        data.mode(ToolMode.parse(yaml.getString("omnitool.mode"), ToolMode.PICKAXE));
        ConfigurationSection enchants = yaml.getConfigurationSection("omnitool.enchants");
        if (enchants != null) {
            for (String id : enchants.getKeys(false)) data.enchant(id, enchants.getInt(id));
        }
        ConfigurationSection eprestige = yaml.getConfigurationSection("omnitool.enchant-prestige");
        if (eprestige != null) {
            for (String id : eprestige.getKeys(false)) data.enchantPrestige(id, eprestige.getInt(id));
        }
        if (yaml.contains("perks.rolls")) {
            data.perkRolls(yaml.getInt("perks.rolls"));
        } else {
            // old bought perks are gone: 5 free rolls for each one owned
            data.perkRolls(yaml.getStringList("omnitool.perks").size() * 5);
        }
        data.perkAnimation(yaml.getBoolean("perks.animation", true));
        data.perkTotalRolls(yaml.getLong("perks.total-rolls", 0));
        data.perkPity(yaml.getInt("perks.pity", 0));
        data.perkSaves(yaml.getInt("perks.saves", 0));
        data.savedPerk(yaml.getString("perks.saved"));
        if (yaml.isList("perks.confirm")) data.perkConfirm(new java.util.HashSet<>(yaml.getStringList("perks.confirm")));
        for (ToolMode mode : ToolMode.values()) {
            String equipped = yaml.getString("omnitool.equipped-perks." + mode.key());
            if (equipped != null && equipped.contains(":")) data.equipPerk(mode, equipped);
            // (5C "waiting" perks in perks.pending are dropped: rolls now replace the perk at once)
            String tier = yaml.getString("omnitool.selected." + mode.key());
            if (tier != null) data.select(mode, tier);
            data.toolLevel(mode, yaml.getInt("omnitool.levels." + mode.key(), 0));
            data.toolSkin(mode, yaml.getInt("omnitool.skins." + mode.key(), -1));
            data.toolStage(mode, yaml.getInt("omnitool.skin-levels." + mode.key(), 0)); // 41
        }
        data.toolAscends(yaml.getInt("omnitool.ascends", 0));     // 27B
        data.economyVersion(yaml.getInt("economy.version", 0));        // economy overhaul
        data.seasonCredits(yaml.getInt("season-credits.season", 0), yaml.getLong("season-credits.earned", 0)); // 2026-12-13
        data.pendingInventoryReset(yaml.getInt("season-reset.inventory", 0));   // season reset: clear on next join
        data.genOverclock(yaml.getInt("generators.overclock", 0));
        data.toolTaken(yaml.getBoolean("omnitool.taken", false)); // 29D
        data.stats(yaml.getLong("stats.blocks-mined"), yaml.getLong("stats.crops-harvested"), yaml.getLong("stats.fish-caught"));
        data.moneySpent(yaml.getDouble("stats.money-spent", 0));
        for (ToolMode mode : ToolMode.values()) data.loadAfkLevel(mode, yaml.getInt("afk." + mode.key(), 0));
        Map<ToolMode, String> equippedAbilities = new java.util.EnumMap<>(ToolMode.class);
        for (ToolMode mode : ToolMode.values()) {
            String id = yaml.getString("abilities.equipped." + mode.key());
            if (id != null) equippedAbilities.put(mode, id);
        }
        data.loadAbilities(yaml.getStringList("abilities.owned"), equippedAbilities);
        Map<String, String> equippedCosmetics = new java.util.HashMap<>();
        ConfigurationSection worn = yaml.getConfigurationSection("cosmetics.equipped");
        if (worn != null) for (String kind : worn.getKeys(false)) equippedCosmetics.put(kind, worn.getString(kind));
        data.loadCosmetics(yaml.getStringList("cosmetics.owned"), equippedCosmetics);
        ConfigurationSection milestones = yaml.getConfigurationSection("milestones");
        if (milestones != null) {
            for (String key : milestones.getKeys(false)) data.loadMilestones(key, milestones.getLong(key));
        }
        ConfigurationSection pets = yaml.getConfigurationSection("pets.owned");
        if (pets != null) {
            for (String key : pets.getKeys(false)) data.addPet(key.replace('|', '#'), pets.getInt(key));
        }
        for (String key : yaml.getStringList("pets.equipped")) {
            if (data.equippedCount(key) < data.petCount(key)) data.equipPet(key);
        }
        for (String id : yaml.getStringList("pets.discovered")) data.discover(id);
        for (String id : yaml.getStringList("pets.auto-delete")) if (!data.autoDeletes(id)) data.toggleAutoDelete(id);
        data.petSlotsBought(yaml.getInt("pets.slots-bought", 0));
        data.storePetSlot(yaml.getBoolean("pets.store-slot", false));
        data.hidePets(yaml.getBoolean("pets.hidden", false));
        ConfigurationSection rings = yaml.getConfigurationSection("rings.owned");      // 25B
        if (rings != null) {
            for (String key : rings.getKeys(false)) data.addRing(key, rings.getInt(key));
        }
        for (String key : yaml.getStringList("rings.equipped")) {
            if (data.ringEquipped(key) < data.ringCount(key)) data.equipRing(key);
        }
        data.ringZone(yaml.getInt("rings.zone", 0));
        data.ringsFound(yaml.getLong("rings.found", 0));
        data.ringFinder(yaml.getInt("rings.finder", 0));        // 25C
        data.ringsForged(yaml.getLong("rings.forged", 0));
        data.ringScale(yaml.getInt("rings.scale", 1));             // 26F
        if (plugin.rings() != null) plugin.rings().migrate(data);    // 26B: old rings get a roll
        for (String t : yaml.getStringList("toggles.off")) {
            try { data.set(Toggle.valueOf(t), false); } catch (IllegalArgumentException ignored) { }
        }
        for (String t : yaml.getStringList("toggles.on")) {
            try { data.set(Toggle.valueOf(t), true); } catch (IllegalArgumentException ignored) { }
        }
        for (String id : yaml.getStringList("toggles.proc-muted")) data.procMuted(id, true); // 19C

        // 16C: players from before the tutorial who already played don't get it offered
        if (yaml.contains("tutorial.done")) {
            data.tutorialDone(yaml.getBoolean("tutorial.done"));
            data.tutorialStep(yaml.getInt("tutorial.step", -1));
        } else {
            data.tutorialDone(yaml.getInt("prestige", 0) > 0 || yaml.getLong("stats.blocks-mined") > 0
                    || yaml.getLong("stats.crops-harvested") > 0 || yaml.getLong("stats.fish-caught") > 0);
        }
        ConfigurationSection upgrades = yaml.getConfigurationSection("pets.upgrades");
        if (upgrades != null) {
            for (String id : upgrades.getKeys(false)) data.petUpgrade(id, upgrades.getInt(id));
        }
        data.selectedEgg(yaml.getString("pets.selected-egg"));
        // Phase 7D: Prestige Points. Players from before get 1 point for every prestige they already have.
        var gs = plugin.gameplay();
        if (yaml.getInt("prestige-shop.version", 1) >= 2) {
            data.prestigePoints(yaml.getLong("prestige-shop.points"));
            ConfigurationSection pshop = yaml.getConfigurationSection("prestige-shop.levels");
            if (pshop != null) for (String id : pshop.getKeys(false)) data.prestigeShop(id, pshop.getInt(id));
        } else {
            // Phase 8B: points are now 1 every 10 prestiges and the shop was reworked, so everyone
            // is reset once: shop levels cleared, points = what their prestige gives at the new rate.
            data.prestigePoints((long) (Math.max(0, data.prestige()) / Math.max(1, gs.prestigePointsEvery)) * gs.prestigePoints);
        }
        data.staffRank(yaml.getString("staff-rank"));
        // /multi set: admin-given multipliers
        var adminMulti = yaml.getConfigurationSection("admin-multi");
        if (adminMulti != null) for (String k : adminMulti.getKeys(false)) {
            try {
                data.adminMulti(com.abyssalgens.currency.Reward.valueOf(k.toUpperCase(java.util.Locale.ROOT)), adminMulti.getDouble(k, 1));
            } catch (IllegalArgumentException ignored) { }
        }
        // Phase 9B: armor
        data.armorSet(yaml.getInt("armor.set", 0));
        List<Integer> armorLevels = yaml.getIntegerList("armor.levels");
        for (int i = 0; i < 4 && i < armorLevels.size(); i++) data.armorLevel(i, armorLevels.get(i));
        // Phase 7E: crate keys, active potions, seasonal ranks
        ConfigurationSection keySection = yaml.getConfigurationSection("crates.keys");
        if (keySection != null) for (String id : keySection.getKeys(false)) data.keys(id, keySection.getLong(id));
        for (Map<?, ?> m : yaml.getMapList("crates.potions")) {
            try {
                data.loadPotion(new PlayerData.Potion(String.valueOf(m.get("reward")),
                        ((Number) m.get("multi")).doubleValue(), ((Number) m.get("ends")).longValue()));
            } catch (RuntimeException ignored) { }
        }
        // 22B: the Booster Backpack and paused potions
        for (Map<?, ?> m : yaml.getMapList("crates.backpack")) {
            try {
                data.loadStoredBooster(new PlayerData.StoredBooster(String.valueOf(m.get("reward")),
                        ((Number) m.get("multi")).doubleValue(), ((Number) m.get("minutes")).doubleValue()),
                        ((Number) m.get("count")).longValue());
            } catch (RuntimeException ignored) { }
        }
        for (Map<?, ?> m : yaml.getMapList("crates.paused-potions")) {
            try {
                data.loadPausedPotion(new PlayerData.Potion(String.valueOf(m.get("reward")),
                        ((Number) m.get("multi")).doubleValue(), ((Number) m.get("left")).longValue()));
            } catch (RuntimeException ignored) { }
        }
        for (String id : yaml.getStringList("crates.seasonal-ranks")) data.addSeasonalRank(id);
        data.rank(yaml.getString("store.rank"));
        ConfigurationSection temp = yaml.getConfigurationSection("store.temp-ranks");
        if (temp != null) for (String id : temp.getKeys(false)) data.loadTempRank(id, temp.getLong(id));
        if (yaml.getBoolean("store.ranks-in-luckperms", false)) data.ranksInLuckPerms(true);
        for (String id : yaml.getStringList("store.gamepasses")) data.addGamepass(id);
        // starter gens: only brand-new players (no data file yet) get them, not everyone who played before this update
        data.starterGiven(yaml.contains("starter.given") ? yaml.getBoolean("starter.given") : !yaml.getKeys(false).isEmpty());
        data.clean();
        data.startJadeTracking();
        return data;
    }

    private PlayerData createNew(UUID uuid, String name) {
        PlayerData data = new PlayerData(uuid, name);
        for (Currency c : Currency.values()) {
            data.set(c, plugin.getConfig().getDouble("starting-balances." + c.key(), 0));
        }
        data.genSlotsMax(defaultSlots());
        data.markDirty();
        data.startJadeTracking();
        return data;
    }

    private int defaultSlots() {
        return plugin.getConfig().getInt("gen-slots.default", 20);
    }

    private YamlConfiguration serialize(PlayerData data) {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.set("name", data.name());
        for (Currency c : Currency.values()) {
            yaml.set("balances." + c.key(), data.get(c));
        }
        yaml.set("gen-slots.used", data.genSlotsUsed());
        yaml.set("gen-slots.max", data.genSlotsMax());
        yaml.set("gen-slots.rank-bonus", data.genSlotsBonus());
        if (data.nick() != null) yaml.set("nick", data.nick());
        yaml.set("xp", data.xp());
        yaml.set("prestige", data.prestige());
        yaml.set("level", data.level());
        yaml.set("levels-reset", true);
        yaml.set("auto-prestige", data.autoPrestige());

        yaml.set("omnitool.mode", data.mode().key());
        for (Map.Entry<String, Integer> e : data.enchants().entrySet()) {
            yaml.set("omnitool.enchants." + e.getKey(), e.getValue());
        }
        for (Map.Entry<String, Integer> e : data.enchantPrestiges().entrySet()) {
            yaml.set("omnitool.enchant-prestige." + e.getKey(), e.getValue());
        }
        yaml.set("perks.rolls", data.perkRolls());
        yaml.set("perks.animation", data.perkAnimation());
        yaml.set("perks.total-rolls", data.perkTotalRolls());
        yaml.set("perks.pity", data.perkPity());
        yaml.set("perks.saves", data.perkSaves());
        yaml.set("perks.saved", data.savedPerk());
        yaml.set("perks.confirm", data.perkConfirm() == null ? null : new ArrayList<>(data.perkConfirm()));
        for (ToolMode mode : ToolMode.values()) {
            yaml.set("omnitool.equipped-perks." + mode.key(), data.equippedPerk(mode));
            yaml.set("omnitool.selected." + mode.key(), data.selected(mode));
            yaml.set("omnitool.levels." + mode.key(), data.toolLevel(mode));
            yaml.set("omnitool.skins." + mode.key(), data.toolSkin(mode));
            yaml.set("omnitool.skin-levels." + mode.key(), data.toolStage(mode) > 0 ? data.toolStage(mode) : null); // 41
            yaml.set("omnitool.ascends", data.toolAscends());
            yaml.set("omnitool.taken", data.toolTaken() ? true : null);
        }
        yaml.set("economy.version", data.economyVersion());   // economy overhaul
        yaml.set("season-credits.season", data.creditSeason() == 0 ? null : data.creditSeason());
        yaml.set("season-credits.earned", data.creditSeason() == 0 ? null : data.seasonCreditsRaw());
        yaml.set("season-reset.inventory", data.pendingInventoryReset() == 0 ? null : data.pendingInventoryReset());
        yaml.set("generators.overclock", data.genOverclock());
        yaml.set("stats.blocks-mined", data.blocksMined());
        yaml.set("stats.crops-harvested", data.cropsHarvested());
        yaml.set("stats.fish-caught", data.fishCaught());
        yaml.set("stats.money-spent", data.moneySpent());
        for (ToolMode mode : ToolMode.values()) {
            if (data.afkLevel(mode) > 0) yaml.set("afk." + mode.key(), data.afkLevel(mode));
        }
        yaml.set("abilities", null);
        if (!data.abilities().isEmpty()) {
            yaml.set("abilities.owned", new ArrayList<>(new java.util.TreeSet<>(data.abilities())));
            for (Map.Entry<ToolMode, String> e : data.equippedAbilities().entrySet()) {
                yaml.set("abilities.equipped." + e.getKey().key(), e.getValue());
            }
        }
        yaml.set("cosmetics.owned", data.cosmeticCopies()); // 18G: one entry per copy
        for (Map.Entry<String, String> e : data.equippedCosmetics().entrySet()) yaml.set("cosmetics.equipped." + e.getKey(), e.getValue());
        for (Map.Entry<String, Long> e : data.milestoneMasks().entrySet()) yaml.set("milestones." + e.getKey(), e.getValue());
        // '#' is fine in yml keys, but '|' avoids any confusion with comments in hand-edited files
        for (Map.Entry<String, Integer> e : data.pets().entrySet()) yaml.set("pets.owned." + e.getKey().replace('#', '|'), e.getValue());
        yaml.set("pets.equipped", new ArrayList<>(data.equippedPets()));
        yaml.set("pets.discovered", new ArrayList<>(data.discoveredPets()));
        yaml.set("pets.auto-delete", new ArrayList<>(data.autoDeletePets()));
        yaml.set("pets.slots-bought", data.petSlotsBought());
        yaml.set("pets.store-slot", data.storePetSlot());
        yaml.set("pets.hidden", data.hidePets());
        // 25B rings
        for (Map.Entry<String, Integer> e : data.rings().entrySet()) yaml.set("rings.owned." + e.getKey(), e.getValue());
        yaml.set("rings.equipped", new ArrayList<>(data.equippedRings()));
        yaml.set("rings.zone", data.ringZone());
        yaml.set("rings.found", data.ringsFound());
        yaml.set("rings.finder", data.ringFinder());
        yaml.set("rings.forged", data.ringsForged());
        yaml.set("rings.scale", data.ringScale());
        yaml.set("toggles.off", data.toggles(false).stream().filter(t -> t.defaultOn).map(Enum::name).toList());
        yaml.set("toggles.on", data.toggles(true).stream().filter(t -> !t.defaultOn).map(Enum::name).toList());
        yaml.set("toggles.proc-muted", data.procMutedIds().isEmpty() ? null : new ArrayList<>(data.procMutedIds()));

        yaml.set("tutorial.done", data.tutorialDone());
        yaml.set("tutorial.step", data.tutorialStep());
        for (Map.Entry<String, Integer> e : data.petUpgrades().entrySet()) yaml.set("pets.upgrades." + e.getKey(), e.getValue());
        yaml.set("pets.selected-egg", data.selectedEgg());
        yaml.set("prestige-shop.version", 2);
        yaml.set("prestige-shop.points", data.prestigePoints());
        yaml.set("prestige-shop.levels", null);
        for (Map.Entry<String, Integer> e : data.prestigeShopLevels().entrySet()) yaml.set("prestige-shop.levels." + e.getKey(), e.getValue());
        yaml.set("staff-rank", data.staffRank());
        yaml.set("admin-multi", null);
        for (var e : data.adminMultis().entrySet()) yaml.set("admin-multi." + e.getKey().name().toLowerCase(java.util.Locale.ROOT), e.getValue());
        yaml.set("armor.set", data.armorSet());
        yaml.set("armor.levels", List.of(data.armorLevel(0), data.armorLevel(1), data.armorLevel(2), data.armorLevel(3)));
        yaml.set("crates.keys", null);
        for (Map.Entry<String, Long> e : data.allKeys().entrySet()) yaml.set("crates.keys." + e.getKey(), e.getValue());
        List<Map<String, Object>> potionList = new ArrayList<>();
        for (PlayerData.Potion p : data.potionSnapshot()) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("reward", p.reward());
            m.put("multi", p.multi());
            m.put("ends", p.ends());
            potionList.add(m);
        }
        yaml.set("crates.potions", potionList);
        List<Map<String, Object>> stored = new ArrayList<>();
        for (Map.Entry<PlayerData.StoredBooster, Long> e : data.backpack().entrySet()) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("reward", e.getKey().reward());
            m.put("multi", e.getKey().multi());
            m.put("minutes", e.getKey().minutes());
            m.put("count", e.getValue());
            stored.add(m);
        }
        yaml.set("crates.backpack", stored);
        List<Map<String, Object>> paused = new ArrayList<>();
        for (PlayerData.Potion p : data.pausedPotions()) {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("reward", p.reward());
            m.put("multi", p.multi());
            m.put("left", p.ends());
            paused.add(m);
        }
        yaml.set("crates.paused-potions", paused);
        yaml.set("crates.seasonal-ranks", new ArrayList<>(data.seasonalRanks()));
        yaml.set("store.rank", data.rank());
        yaml.set("store.ranks-in-luckperms", data.ranksInLuckPerms() ? true : null);
        yaml.set("store.temp-ranks", null);
        for (Map.Entry<String, Long> e : new java.util.HashMap<>(data.tempRanks()).entrySet()) {
            yaml.set("store.temp-ranks." + e.getKey(), e.getValue());
        }
        yaml.set("store.gamepasses", new ArrayList<>(data.gamepasses()));
        yaml.set("starter.given", data.starterGiven());
        return yaml;
    }

    /**
     * AscendingGens: crash-safe save. The YAML is written to a temporary file next to the target and then moved over
     * it in one step, so a crash or full disk mid-write can never leave a half-written (corrupt) player file.
     */
    private void write(YamlConfiguration yaml, File file) {
        java.nio.file.Path target = file.toPath();
        java.nio.file.Path tmp = target.resolveSibling(file.getName() + ".tmp");
        try {
            java.nio.file.Files.writeString(tmp, yaml.saveToString(), java.nio.charset.StandardCharsets.UTF_8);
            try {
                java.nio.file.Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                java.nio.file.Files.move(tmp, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save " + file.getName(), e);
        }
    }

    /** Starting balances from config.yml (for /wipe). */
    public Map<Currency, Double> startingBalances() {
        Map<Currency, Double> out = new java.util.EnumMap<>(Currency.class);
        for (Currency c : Currency.values()) out.put(c, plugin.getConfig().getDouble("starting-balances." + c.key(), 0));
        return out;
    }

    public int startingSlots() {
        return defaultSlots();
    }

    /** Copies the player's data file to wipes/ before a wipe. Returns the backup, or null. */
    public File backup(UUID uuid) {
        File src = fileFor(uuid);
        if (!src.exists()) return null;
        File dir = new File(plugin.getDataFolder(), "wipes");
        if (!dir.exists() && !dir.mkdirs()) return null;
        File dst = new File(dir, uuid + "-" + System.currentTimeMillis() + ".yml");
        try {
            java.nio.file.Files.copy(src.toPath(), dst.toPath());
            return dst;
        } catch (java.io.IOException e) {
            plugin.getLogger().warning("Could not back up " + src.getName() + ": " + e.getMessage());
            return null;
        }
    }

    private File fileFor(UUID uuid) {
        return new File(folder, uuid + ".yml");
    }
}
