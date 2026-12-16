package com.abyssalgens;

import com.abyssalgens.ambience.AmbienceListener;
import com.abyssalgens.ambience.AmbienceManager;
import com.abyssalgens.command.AbyssCommand;
import com.abyssalgens.command.CurrencyCommand;
import com.abyssalgens.command.GenSlotsCommand;
import com.abyssalgens.command.GensCommand;
import com.abyssalgens.command.IslandCommand;
import com.abyssalgens.command.MultiCommand;
import com.abyssalgens.config.ConfigUpgrade;
import com.abyssalgens.gameplay.MineViews;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.island.IslandListener;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.island.IslandSettings;
import com.abyssalgens.command.OmnitoolCommand;
import com.abyssalgens.command.PrestigeCommand;
import com.abyssalgens.command.SelectorCommand;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.DataManager;
import com.abyssalgens.enchant.EnchantRegistry;
import com.abyssalgens.gameplay.ActivityListener;
import com.abyssalgens.gameplay.GameplaySettings;
import com.abyssalgens.gameplay.Leveling;
import com.abyssalgens.gameplay.RegenManager;
import com.abyssalgens.gameplay.RewardEngine;
import com.abyssalgens.gameplay.Selectors;
import com.abyssalgens.listener.PlayerListener;
import com.abyssalgens.menu.MenuListener;
import com.abyssalgens.rank.RankProvider;
import com.abyssalgens.scoreboard.BoardManager;
import com.abyssalgens.tool.ToolListener;
import com.abyssalgens.tool.ToolManager;
import com.abyssalgens.gameplay.SelectorNpcs;
import com.abyssalgens.world.IslandPortal;
import com.abyssalgens.world.SpawnProtection;
import com.abyssalgens.world.VoidGenerator;
import com.abyssalgens.world.WorldSetup;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

public final class AbyssalGens extends JavaPlugin {

    private DataManager dataManager;
    private RankProvider rankProvider;
    private BoardManager boardManager;
    private AmbienceManager ambienceManager;

    private GameplaySettings gameplay;
    private EnchantRegistry enchants;
    private Selectors selectors;
    private Leveling leveling;
    private RegenManager regen;
    private RewardEngine rewards;
    private ToolManager tools;
    private ToolListener toolListener;
    private IslandSettings islandSettings;
    private IslandManager islands;
    private com.abyssalgens.milestone.Milestones milestones;
    private com.abyssalgens.leaderboard.Leaderboards leaderboards;
    private com.abyssalgens.afk.AfkZone afkZone;
    private com.abyssalgens.menu.MenuCompass compass;
    private com.abyssalgens.menu.CollectorItem collectorItem;
    private com.abyssalgens.shop.SellWands sellWands;
    private Multipliers multipliers;
    private MineViews views;
    private com.abyssalgens.pet.PetManager pets;
    private com.abyssalgens.pet.PetEggs petEggs;
    private com.abyssalgens.pet.PetFollowers followers;
    private com.abyssalgens.staff.StaffTools staffTools; // 26A
    private com.abyssalgens.staff.StaffLog staffLog;             // 33A
    private com.abyssalgens.staff.StaffNotes staffNotes;         // 33A
    private com.abyssalgens.staff.InventoryHistory invHistory;   // 33A
    private com.abyssalgens.staff.PunishCategories punishCategories; // 33B
    private com.abyssalgens.staff.Reports reports;               // 33C
    private com.abyssalgens.staff.AcFlags acFlags;               // 33C
    private com.abyssalgens.staff.StaffMode staffMode;           // 33D
    private com.abyssalgens.kit.Kits kits;                       // rank kits (/kit)
    private com.abyssalgens.pwarp.PlayerWarps playerWarps;       // /pwarp
    private com.abyssalgens.store.Store store;
    private com.abyssalgens.tool.ToolUpgrades toolUpgrades;
    private com.abyssalgens.store.RankDisplay rankDisplay;
    private com.abyssalgens.perk.Perks perks;
    private com.abyssalgens.gameplay.Momentum momentum;
    private com.abyssalgens.gameplay.AutoFishing autoFishing;
    private com.abyssalgens.gameplay.FishingMinigames fishingGames;
    private com.abyssalgens.world.ResourcePack resourcePack;
    private com.abyssalgens.store.GlobalBoosters boosters;
    private com.abyssalgens.armor.Armor armor;
    private com.abyssalgens.prestige.PrestigeShop prestigeShop;
    private com.abyssalgens.crate.Crates crates;
    private com.abyssalgens.crate.CrateItems crateItems;
    private com.abyssalgens.vault.PlayerVaults vaults;
    private com.abyssalgens.world.Warps warps;
    private com.abyssalgens.anticheat.AntiCheat antiCheat;
    private com.abyssalgens.gameplay.EarningsSummary summary;
    private com.abyssalgens.ability.Abilities abilities;
    private com.abyssalgens.island.IslandTrophies trophies;
    private com.abyssalgens.tutorial.Tutorial tutorial;
    private com.abyssalgens.util.CustomModels models;
    private com.abyssalgens.cosmetic.Cosmetics cosmetics;
    private com.abyssalgens.cosmetic.CosmeticAuction cosmeticAuction;
    private com.abyssalgens.ring.Rings rings;
    /** AscendingGens: spiritual technique animation framework. */
    private com.ascendinggens.fx.bukkit.FxDriver fx;
    private com.ascendinggens.assets.Assets assets;
    private com.ascendinggens.present.Presentation presentation;
    private com.ascendinggens.profile.Profiles profiles;
    private com.ascendinggens.core.ActionBus bus;
    private com.ascendinggens.realm.bukkit.Realms realms;
    private com.ascendinggens.showroom.Showroom showroom;
    private com.ascendinggens.technique.bukkit.Techniques techniques;
    private com.ascendinggens.rune.bukkit.Runes runes;
    private com.ascendinggens.dao.bukkit.Daos daos;
    private com.ascendinggens.mutation.bukkit.Mutations mutations;
    private com.ascendinggens.tribulation.Tribulations tribulations;
    private com.ascendinggens.devtools.DevProfiles devProfiles;
    private com.ascendinggens.collect.bukkit.Essence essence;
    private com.ascendinggens.collect.bukkit.CollectionSystem bloodlines;
    private com.ascendinggens.collect.bukkit.Companions companions;
    private com.ascendinggens.collect.bukkit.Artefacts artefacts;
    private com.ascendinggens.constellation.Constellations constellations;
    private com.ascendinggens.collect.bukkit.CollectionLog collectionLog;
    private com.ascendinggens.store.JadeLedger jadeLedger;
    private com.ascendinggens.season.bukkit.SeasonReset seasons;
    private final java.util.List<com.ascendinggens.devtools.DevProfiles.Hook> devProfileHooks = new java.util.ArrayList<>();

    @Override
    public void onLoad() {
        // AscendingGens rebrand: the plugin used to be called AbyssalGens, so its data lived in plugins/AbyssalGens.
        com.ascendinggens.brand.LegacyDataFolder.migrate(getDataFolder(), getLogger());
        // season reset: a restore scheduled with /agadmin season restore runs here, before any world is loaded
        com.ascendinggens.season.bukkit.SeasonReset.performPendingRestore(this);
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ConfigUpgrade.run(this);
        // first, so every other handler sees tags written before the AbyssalGens -> AscendingGens rename under the new name
        getServer().getPluginManager().registerEvents(new com.ascendinggens.brand.LegacyKeys(this), this);

        dataManager = new DataManager(this);
        rankProvider = RankProvider.create(this);
        boardManager = new BoardManager(this);
        ambienceManager = new AmbienceManager(this);

        models = new com.abyssalgens.util.CustomModels(this);
        gameplay = new GameplaySettings(this);
        enchants = new EnchantRegistry(this);
        selectors = new Selectors(this);
        islandSettings = new IslandSettings(this);
        loadContent();
        islands = new IslandManager(this, islandSettings);
        islands.loadAll();
        leveling = new Leveling(this);
        multipliers = new Multipliers(this);
        multipliers.register(islands.upgradeSource());
        multipliers.register(islandSettings.overclock().source()); // economy overhaul: Generator Overclock
        com.abyssalgens.data.PlayerData.earnListener = islands::earned;
        pets = new com.abyssalgens.pet.PetManager(this);
        pets.load();
        toolUpgrades = new com.abyssalgens.tool.ToolUpgrades(this);
        toolUpgrades.load();
        store = new com.abyssalgens.store.Store(this);
        store.load();
        perks = new com.abyssalgens.perk.Perks(this);
        perks.load();
        prestigeShop = new com.abyssalgens.prestige.PrestigeShop(this);
        prestigeShop.load();
        crates = new com.abyssalgens.crate.Crates(this);
        crateItems = new com.abyssalgens.crate.CrateItems(this);
        crates.load();
        getServer().getPluginManager().registerEvents(crateItems, this);
        vaults = new com.abyssalgens.vault.PlayerVaults(this);
        getServer().getPluginManager().registerEvents(vaults, this);
        boosters = new com.abyssalgens.store.GlobalBoosters(this);
        boosters.load();
        armor = new com.abyssalgens.armor.Armor(this);
        armor.load();
        rings = new com.abyssalgens.ring.Rings(this);   // 25B
        rings.load();
        cosmetics = new com.abyssalgens.cosmetic.Cosmetics(this);
        cosmeticAuction = new com.abyssalgens.cosmetic.CosmeticAuction(this);
        rankDisplay = new com.abyssalgens.store.RankDisplay(this);
        petEggs = new com.abyssalgens.pet.PetEggs(this);
        followers = new com.abyssalgens.pet.PetFollowers(this);
        views = new MineViews(this);
        regen = new RegenManager(this);
        rewards = new RewardEngine(this);
        getServer().getPluginManager().registerEvents(rewards, this); // economy overhaul: drops temporary enchant state on quit
        summary = new com.abyssalgens.gameplay.EarningsSummary(this);
        tutorial = new com.abyssalgens.tutorial.Tutorial(this);
        abilities = new com.abyssalgens.ability.Abilities(this);
        trophies = new com.abyssalgens.island.IslandTrophies(this);
        momentum = new com.abyssalgens.gameplay.Momentum(this);
        autoFishing = new com.abyssalgens.gameplay.AutoFishing(this);
        fishingGames = new com.abyssalgens.gameplay.FishingMinigames(this);
        tools = new ToolManager(this);
        toolListener = new ToolListener(this);
        warps = new com.abyssalgens.world.Warps(this);
        antiCheat = new com.abyssalgens.anticheat.AntiCheat(this);
        milestones = new com.abyssalgens.milestone.Milestones(this);
        leaderboards = new com.abyssalgens.leaderboard.Leaderboards(this);
        afkZone = new com.abyssalgens.afk.AfkZone(this);
        compass = new com.abyssalgens.menu.MenuCompass(this);
        sellWands = new com.abyssalgens.shop.SellWands(this);

        for (Currency currency : Currency.values()) {
            register(currency.command(), new CurrencyCommand(this, currency));
        }
        register("pay", new com.abyssalgens.command.PayCommand(this)); // 24I
        register("genslots", new GenSlotsCommand(this));
        register("abyss", new AbyssCommand(this));
        OmnitoolCommand omnitool = new OmnitoolCommand(this);
        register("omnitool", omnitool);
        register("enchants", omnitool);
        register("selector", new SelectorCommand(this));
        PrestigeCommand prestige = new PrestigeCommand(this);
        register("prestige", prestige);
        register("level", prestige);
        register("prestigeshop", prestige);
        register("crates", new com.abyssalgens.command.CrateCommand(this));
        register("pv", new com.abyssalgens.command.VaultCommand(this));
        register("fishgame", new com.abyssalgens.command.FishGameCommand(this));
        register("genmenu", new com.abyssalgens.command.GenMenuCommand(this));
        register("multi", new MultiCommand(this));
        ggWave = new com.abyssalgens.store.GgWave(this);
        getServer().getPluginManager().registerEvents(ggWave, this);
        register("storeannounce", new com.abyssalgens.store.PurchaseAnnounce(this));
        register("buy", new com.abyssalgens.command.BuyCommand(this));
        register("armor", new com.abyssalgens.command.ArmorCommand(this));
        // /setrank removed 2026-12-07 at the owner's request. SetRankCommand.java is kept: to bring it back, add this
        // line again plus the setrank entry in plugin.yml:
        // register("setrank", new com.abyssalgens.command.SetRankCommand(this));
        register("wipe", new com.abyssalgens.command.WipeCommand(this));
        register("istop", new com.abyssalgens.command.IslandTopCommand(this));
        register("island", new IslandCommand(this));
        GensCommand gens = new GensCommand(this);
        register("gens", gens);
        register("collector", gens);
        register("pets", new com.abyssalgens.command.PetCommand(this));
        var storeCommand = new com.abyssalgens.command.StoreCommand(this);
        register("store", storeCommand);
        register("ranks", storeCommand);
        register("gamepasses", storeCommand);
        var warpCommand = new com.abyssalgens.command.WarpCommand(this);
        for (String c : new String[]{"warps", "warp", "mine", "farm", "lake", "afk"}) register(c, warpCommand);
        register("anticheat", new com.abyssalgens.command.AntiCheatCommand(this));
        register("milestones", new com.abyssalgens.command.MilestoneCommand(this));
        var lbCommand = new com.abyssalgens.command.LeaderboardCommand(this);
        register("leaderboards", lbCommand);
        for (var board : com.abyssalgens.leaderboard.Leaderboards.Board.values()) register(board.commands.get(0), lbCommand);
        var shopCommand = new com.abyssalgens.command.ShopCommand(this);
        for (String c : new String[]{"shop", "sellwands", "menu", "sell", "boosterbackpack"}) register(c, shopCommand);
        var settingsCommand = new com.abyssalgens.command.SettingsCommand(this);
        register("toggles", settingsCommand);
        var cosmeticCommand = new com.abyssalgens.command.CosmeticCommand(this);
        for (String c : new String[]{"cosmetics", "case", "staff", "ah"}) register(c, cosmeticCommand);
        register("tutorial", new com.abyssalgens.command.TutorialCommand(this));
        register("abilities", new com.abyssalgens.command.AbilityCommand(this));
        var ringCommand = new com.abyssalgens.command.RingCommand(this);   // 25B
        register("rings", ringCommand);
        register("ringzones", ringCommand);
        register("forge", ringCommand);                                     // 25C
        staffLog = new com.abyssalgens.staff.StaffLog(this);               // 33A
        staffNotes = new com.abyssalgens.staff.StaffNotes(this);
        invHistory = new com.abyssalgens.staff.InventoryHistory(this);
        punishCategories = new com.abyssalgens.staff.PunishCategories(this); // 33B
        reports = new com.abyssalgens.staff.Reports(this);                 // 33C
        acFlags = new com.abyssalgens.staff.AcFlags(this);
        staffMode = new com.abyssalgens.staff.StaffMode(this);             // 33D
        staffMode.actions(com.abyssalgens.menu.StaffTeleportMenu.actions(this));
        var reportCommand = new com.abyssalgens.command.ReportCommand(this);
        register("report", reportCommand);
        staffTools = new com.abyssalgens.staff.StaffTools(this);           // 26A
        var staffCommand = new com.abyssalgens.command.StaffCommand(this);
        register("s", staffCommand);
        // direct staff commands: the /staff punishments and the /s tools as plain commands
        var punishCommand = new com.abyssalgens.command.PunishCommand(this, staffCommand);
        for (String c : new String[]{"punish", "warn", "kick", "mute", "tempmute", "unmute", "ban", "tempban", "unban",
                "freeze", "unfreeze", "resetoffenses"}) register(c, punishCommand);
        kits = new com.abyssalgens.kit.Kits(this);                         // rank kits
        register("kit", new com.abyssalgens.command.KitCommand(this));
        // rank commands (store.yml ranks.<id>.perks.commands or abyssalgens.command.<cmd>)
        var rankCommands = new com.abyssalgens.command.RankCommands(this);
        for (String c : new String[]{"fly", "feed", "nick", "fix", "enderchest", "craft"}) register(c, rankCommands);
        // public player warps (on your own island)
        playerWarps = new com.abyssalgens.pwarp.PlayerWarps(this);
        var pwarpCommand = new com.abyssalgens.pwarp.PlayerWarpCommand(this);
        register("pwarp", pwarpCommand);
        register("pwarps", pwarpCommand);

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new PlayerListener(this), this);
        pm.registerEvents(abilities, this);
        pm.registerEvents(new AmbienceListener(ambienceManager), this);
        pm.registerEvents(new MenuListener(), this);
        pm.registerEvents(toolListener, this);
        pm.registerEvents(new ActivityListener(this), this);
        pm.registerEvents(new IslandListener(this, islands), this);
        pm.registerEvents(islands.drops(), this);
        pm.registerEvents(new SelectorNpcs(this), this);
        pm.registerEvents(new SpawnProtection(this), this);
        pm.registerEvents(new com.abyssalgens.world.SpawnLabels(this), this);
        pm.registerEvents(new com.abyssalgens.world.SafeJoin(this), this); // 24F
        pm.registerEvents(new IslandPortal(this), this);
        pm.registerEvents(new com.abyssalgens.world.FlightKeeper(this), this); // 29B
        pm.registerEvents(warps, this);
        pm.registerEvents(antiCheat, this);
        pm.registerEvents(afkZone, this);
        pm.registerEvents(compass, this);
        pm.registerEvents(tutorial, this);
        collectorItem = new com.abyssalgens.menu.CollectorItem(this);
        pm.registerEvents(collectorItem, this);
        pm.registerEvents(views, this);
        pm.registerEvents(petEggs, this);
        pm.registerEvents(followers, this);
        pm.registerEvents(new com.abyssalgens.util.ChatPrompt(this), this); // 20A
        pm.registerEvents(rankDisplay, this);
        pm.registerEvents(leveling, this);
        resourcePack = new com.abyssalgens.world.ResourcePack(this);
        pm.registerEvents(resourcePack, this);
        pm.registerEvents(autoFishing, this);
        pm.registerEvents(fishingGames, this);
        pm.registerEvents(boosters, this);
        pm.registerEvents(armor, this);
        pm.registerEvents(cosmetics, this);
        pm.registerEvents(staffTools, this);
        staffTools.start();
        pm.registerEvents(invHistory, this); // 33A
        invHistory.start();
        pm.registerEvents(reportCommand, this); // 33C
        pm.registerEvents(staffMode, this);     // 33D
        acFlags.start();
        pm.registerEvents(rankCommands, this);  // /fly back on after relogging

        // Handles /reload or a late enable: load anyone who is already online.
        for (Player player : Bukkit.getOnlinePlayers()) {
            dataManager.getOrLoad(player.getUniqueId(), player.getName());
        }

        dataManager.startAutosave();
        regen.start();
        views.startHeal();
        armor.startGuard();
        // Wait one tick so worlds loaded by Multiverse exist before we touch them.
        Bukkit.getScheduler().runTask(this, () -> {
            WorldSetup.apply(this);
            // zones are built but the saved regions/warps were lost or old: put them back
            org.bukkit.World spawnWorld = Bukkit.getWorld(getConfig().getString("spawn-world.name", "spawn"));
            if (com.abyssalgens.world.SpawnBuilder.repairIfNeeded(this, spawnWorld)) {
                getLogger().warning("The Mine/Farm/Lake regions or warps didn't match the built zones - fixed them.");
            }
            int converted = gameplay.convertFarm();
            if (converted > 0) {
                getLogger().info("Turned " + converted + " old farm blocks into " + gameplay.farmBase + ".");
                views.invalidate();
            }
            boardManager.start();
            ambienceManager.start();
            islands.startMoves();
            islands.start();
            petEggs.spawnAll();
            followers.start();
            rankDisplay.start();
            autoFishing.start();
            fishingGames.start();
            resourcePack.check(null, false); // 24B: is the pack at the url the one config.yml's sha1 says?
            boosters.start();
            milestones.start();
            leaderboards.start();
            afkZone.start();
            summary.start();
            abilities.start();
            trophies.start();
            tutorial.start();
            // 18A: build the Christmas Case area once (or again with /abyss buildcase)
            // 18D: built again once as the closed Christmas room
            if ((cosmetics.caseBlock() == null || getConfig().getInt("cosmetics.case.room", 1) < 2) && spawnWorld != null) {
                com.abyssalgens.world.CaseBuilder.build(this, spawnWorld);
                getConfig().set("cosmetics.case.room", 2);
                saveConfig();
                getLogger().info("Built the Christmas Case room (warp: /case).");
            }
            cosmetics.start();
            rings.placeNpcOnce(spawnWorld); // 25B
            rings.placeForgerOnce(spawnWorld); // 25C
            for (Player player : Bukkit.getOnlinePlayers()) {
                tools.ensure(player);
                compass.ensure(player);
                collectorItem.ensure(player);
                islands.syncSlots(player);
                islands.updateBorder(player);
            }
        });

        // AscendingGens: technique animation framework (budgets, quality settings, cleanup, /fx).
        fx = new com.ascendinggens.fx.bukkit.FxDriver(this);
        fx.start();
        register("fx", new com.ascendinggens.fx.bukkit.FxCommand(fx));
        // AscendingGens: shared per-player profiles (typed components) and the gameplay event bus
        profiles = new com.ascendinggens.profile.Profiles(this);
        // each player's animation settings (/fx) live in their profile
        profiles.store().register(com.ascendinggens.fx.bukkit.FxPrefs.COMPONENT);
        fx.prefs(id -> profiles.store().state(id, com.ascendinggens.fx.bukkit.FxPrefs.COMPONENT), id -> profiles.store().markDirty(id));
        bus = new com.ascendinggens.core.ActionBus(getLogger());
        // AscendingGens: central asset registry (every replaceable visual by ID, docs/ASSET_SPECIFICATION.md)
        assets = new com.ascendinggens.assets.Assets(getLogger(), () -> models.packOn());
        assets.load(this);
        // AscendingGens: the one owner of story titles, the story boss bar and notes (docs/STORY_UI_STYLE.md)
        presentation = new com.ascendinggens.present.Presentation(this);
        presentation.start();
        new com.ascendinggens.storyui.StoryUi(this, presentation);
        // AscendingGens: cultivation realms on top of prestige (/realm)
        realms = new com.ascendinggens.realm.bukkit.Realms(this);
        realms.load();
        register("realm", new com.ascendinggens.realm.bukkit.RealmCommand(this));
        // AscendingGens: developer showroom (/showroom), every system registers its previews
        showroom = new com.ascendinggens.showroom.Showroom();
        register("showroom", showroom);
        com.ascendinggens.realm.bukkit.RealmShowroom.register(this, showroom);
        // AscendingGens: Heavenly Tribulations (major breakthroughs), Phase 2
        tribulations = new com.ascendinggens.tribulation.Tribulations(this);
        tribulations.load();
        tribulations.start();
        tribulations.registerShowroom(showroom);
        com.ascendinggens.ui.Layouts.load(this);
        // AscendingGens: Spiritual Runes (/runes), Phase 2
        runes = new com.ascendinggens.rune.bukkit.Runes(this);
        runes.load();
        runes.start();
        register("runes", new com.ascendinggens.rune.bukkit.RuneCommand(this));
        runes.registerShowroom(showroom);
        // AscendingGens: Dao Mastery (/dao), Phase 2
        daos = new com.ascendinggens.dao.bukkit.Daos(this);
        daos.load();
        daos.start();
        register("dao", daos.command());
        daos.registerShowroom(showroom);
        // AscendingGens: Generator Mutations (/mutations), Phase 2
        mutations = new com.ascendinggens.mutation.bukkit.Mutations(this);
        mutations.load();
        mutations.start();
        register("mutations", com.ascendinggens.core.Commands.forPlayer(p -> new com.ascendinggens.mutation.bukkit.Mutations.MutationMenu(this, p).open()));
        mutations.registerShowroom(showroom);
        // AscendingGens: Phase 3 collections (Spirit Essence, Bloodlines, Companions, Artefacts) and the /ascend hub
        essence = new com.ascendinggens.collect.bukkit.Essence(this);
        essence.load();
        essence.start();
        bloodlines = new com.ascendinggens.collect.bukkit.CollectionSystem(this, "bloodlines", "bloodlines", "Spiritual Bloodlines", "bloodline");
        companions = new com.ascendinggens.collect.bukkit.Companions(this);
        artefacts = new com.ascendinggens.collect.bukkit.Artefacts(this);
        for (var c : java.util.List.of(bloodlines, companions, artefacts)) {
            c.load();
            c.start();
            c.registerShowroom(showroom);
        }
        register("bloodlines", bloodlines.command());
        register("companions", companions.command());
        register("artefacts", artefacts.command());
        register("ascend", com.ascendinggens.core.Commands.forPlayer(p -> com.ascendinggens.ui.Hub.open(this, p)));
        // AscendingGens: Heavenly Constellations (/constellations), Phase 4
        constellations = new com.ascendinggens.constellation.Constellations(this);
        constellations.load();
        constellations.start();
        register("constellations", constellations.command());
        constellations.registerShowroom(showroom);
        showroom.register("interface", "hub", "Open the /ascend hub", (p, a) -> com.ascendinggens.ui.Hub.open(this, p));
        showroom.register("essence", "give", "Give yourself Spirit Essence", (p, a) -> essence.add(p.getUniqueId(), a.length > 0 ? Double.parseDouble(a[0]) : 100), "[n]");
        // AscendingGens: spiritual techniques (animations over enchant procs, techniques.yml)
        techniques = new com.ascendinggens.technique.bukkit.Techniques(this);
        techniques.load();
        techniques.start();
        register("techniques", techniques.command());
        getServer().getPluginManager().registerEvents(techniques, this);
        techniques.registerShowroom(showroom);
        showroom.register("fx", "formation", "The FX framework test formation", (p, a) -> fx.play(
                com.ascendinggens.fx.bukkit.FormationTestFx.create(), p, p.getLocation().add(p.getLocation().getDirection().setY(0).normalize().multiply(4))));
        // AscendingGens: Collection Log (/collection)
        collectionLog = new com.ascendinggens.collect.bukkit.CollectionLog(this);
        collectionLog.load();
        collectionLog.start();
        register("collection", collectionLog.command());
        collectionLog.registerShowroom(showroom);
        // Celestial Jade ledger (/jade history): every Jade change, for players and staff (compliance)
        jadeLedger = new com.ascendinggens.store.JadeLedger(this);
        jadeLedger.start();
        // season reset (/agadmin season plan | confirm | status | resume | restore), docs/SEASON_RESET.md
        seasons = new com.ascendinggens.season.bukkit.SeasonReset(this);
        seasons.start();
        register("agadmin", new com.ascendinggens.devtools.AdminCommand(this));
        // AscendingGens: developer profiles (/showroom profile apply early|mid|end|reset)
        devProfiles = new com.ascendinggens.devtools.DevProfiles(this);
        devProfiles.registerShowroom(showroom);
        getLogger().info("AscendingGens core enabled. From Mortal to Divine.");
    }

    @Override
    public void onDisable() {
        if (jadeLedger != null) jadeLedger.stop();   // finishes the queued ledger writes
        if (momentum != null) momentum.save();   // momentum is kept over a restart
        if (ggWave != null) ggWave.stop();
        if (vaults != null) vaults.saveAll();
        if (staffMode != null) staffMode.stop();   // 33D: everyone in staff mode gets their things back first
        if (staffTools != null) staffTools.stop();
        if (kits != null) kits.stop();             // waits for the last kit-claims.yml write
        if (playerWarps != null) playerWarps.save();
        if (store != null) store.perks().stop();
        if (invHistory != null) invHistory.stop(); // 33A
        if (acFlags != null) acFlags.stop();       // 33C
        if (rankDisplay != null) rankDisplay.stop();
        if (fishingGames != null) fishingGames.stop();
        if (autoFishing != null) autoFishing.stop();
        if (boosters != null) boosters.stop();
        if (milestones != null) milestones.stop();
        if (leaderboards != null) leaderboards.stop();
        if (afkZone != null) afkZone.stop();
        if (summary != null) summary.stop();
        if (tutorial != null) tutorial.stop();
        if (abilities != null) abilities.stop();
        if (trophies != null) trophies.stop();
        if (cosmetics != null) cosmetics.stop();
        if (presentation != null) presentation.stop();
        if (leveling != null) leveling.shutdown();
        if (followers != null) followers.stop();
        if (petEggs != null) petEggs.shutdown();
        if (companions != null) companions.shutdown();  // AscendingGens: followers removed
        if (profiles != null) profiles.shutdown();  // AscendingGens: every profile written
        if (fx != null) fx.stop();                 // AscendingGens: removes every effect entity
        if (regen != null) regen.restoreAll();
        com.abyssalgens.data.PlayerData.earnListener = null;
        if (islands != null) islands.shutdown();
        if (ambienceManager != null) ambienceManager.stop();
        if (boardManager != null) boardManager.stop();
        if (dataManager != null) dataManager.shutdown();
    }

    /** Lets Multiverse create a void ocean world: /mv create spawn normal -g AscendingGens */
    @Override
    public ChunkGenerator getDefaultWorldGenerator(String worldName, String id) {
        return new VoidGenerator();
    }

    /** Reloads every yml file and restarts everything that reads them. */
    /** ui-palette.yml: text colours the visual session can remap without code changes (Text.recolour). */
    private void loadPalette() {
        var yaml = new com.abyssalgens.config.ConfigFile(this, "ui-palette.yml").loadVersioned();
        java.util.Map<String, String> map = new java.util.HashMap<>();
        var section = yaml.getConfigurationSection("colors");
        if (section != null) for (String k : section.getKeys(false)) map.put(k, section.getString(k, k));
        com.abyssalgens.util.Text.palette(map);
        long changed = map.entrySet().stream().filter(e -> !e.getKey().equalsIgnoreCase(e.getValue())).count();
        if (changed > 0) getLogger().info("ui-palette.yml: " + changed + " text colours remapped.");
    }

    public void reloadAll() {
        reloadConfig();
        loadContent();
        WorldSetup.apply(this);
        boardManager.start();
        ambienceManager.start();
        islands.start();
        pets.load();
        toolUpgrades.load();
        store.load();
        perks.load();
        prestigeShop.load();
        crates.load();
        boosters.load();
        armor.load();
        rings.load();
        if (milestones != null) milestones.load();
        if (punishCategories != null) punishCategories.load(); // 33B
        if (kits != null) kits.load();                          // after store + crates
        petEggs.spawnAll();
        followers.start();
        rankDisplay.start();
        autoFishing.moveHotspot(); // the pond may have moved; an event in progress keeps going
        leveling.refreshAll();
        trophies.start(); // config.yml trophies.* goals may have changed
        resourcePack.check(null, false); // 45: the pack link may have changed (decides the textured sidebar)
        for (Player player : Bukkit.getOnlinePlayers()) {
            tools.refresh(player);
            islands.syncSlots(player);
            views.refresh(player);
        }
    }

    private void loadContent() {
        loadPalette();
        models.load();
        gameplay.load();
        enchants.load();
        selectors.load();
        islandSettings.load();
    }

    private void register(String name, TabExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().severe("Command '" + name + "' is missing from plugin.yml!");
            return;
        }
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    public DataManager data() { return dataManager; }
    public RankProvider ranks() { return rankProvider; }
    public BoardManager boards() { return boardManager; }
    public AmbienceManager ambience() { return ambienceManager; }
    public GameplaySettings gameplay() { return gameplay; }
    public EnchantRegistry enchants() { return enchants; }
    public Selectors selectors() { return selectors; }
    public Leveling leveling() { return leveling; }
    public RegenManager regen() { return regen; }
    public RewardEngine rewards() { return rewards; }
    public ToolManager tools() { return tools; }
    public IslandManager islands() { return islands; }
    public com.abyssalgens.milestone.Milestones milestones() { return milestones; }
    public com.abyssalgens.leaderboard.Leaderboards leaderboards() { return leaderboards; }
    public com.abyssalgens.afk.AfkZone afkZone() { return afkZone; }
    public com.abyssalgens.menu.MenuCompass compass() { return compass; }
    public com.abyssalgens.menu.CollectorItem collectorItem() { return collectorItem; }
    public com.abyssalgens.shop.SellWands sellWands() { return sellWands; }
    public com.abyssalgens.world.Warps warps() { return warps; }
    public com.abyssalgens.anticheat.AntiCheat antiCheat() { return antiCheat; }
    public com.abyssalgens.gameplay.EarningsSummary summary() { return summary; }
    public com.abyssalgens.ability.Abilities abilities() { return abilities; }
    public com.abyssalgens.island.IslandTrophies trophies() { return trophies; }
    public com.abyssalgens.tutorial.Tutorial tutorial() { return tutorial; }
    public com.abyssalgens.util.CustomModels models() { return models; }
    public com.abyssalgens.cosmetic.Cosmetics cosmetics() { return cosmetics; }
    public com.abyssalgens.cosmetic.CosmeticAuction cosmeticAuction() { return cosmeticAuction; }
    public Multipliers multipliers() { return multipliers; }
    public com.ascendinggens.fx.bukkit.FxDriver fx() { return fx; }
    public com.ascendinggens.assets.Assets assets() { return assets; }
    public com.ascendinggens.profile.ProfileStore profiles() { return profiles == null ? null : profiles.store(); }
    public com.ascendinggens.core.ActionBus bus() { return bus; }
    public com.ascendinggens.realm.bukkit.Realms realms() { return realms; }
    public com.ascendinggens.showroom.Showroom showroom() { return showroom; }
    public com.ascendinggens.technique.bukkit.Techniques techniques() { return techniques; }
    public com.ascendinggens.rune.bukkit.Runes runes() { return runes; }
    public com.ascendinggens.dao.bukkit.Daos daos() { return daos; }
    public com.ascendinggens.mutation.bukkit.Mutations mutations() { return mutations; }
    public com.ascendinggens.tribulation.Tribulations tribulations() { return tribulations; }
    public java.util.List<com.ascendinggens.devtools.DevProfiles.Hook> devProfileHooks() { return devProfileHooks; }
    public com.ascendinggens.devtools.DevProfiles devProfiles() { return devProfiles; }
    public com.ascendinggens.collect.bukkit.Essence essence() { return essence; }
    public com.ascendinggens.collect.bukkit.CollectionSystem bloodlines() { return bloodlines; }
    public com.ascendinggens.collect.bukkit.Companions companions() { return companions; }
    public com.ascendinggens.collect.bukkit.Artefacts artefacts() { return artefacts; }
    public com.ascendinggens.constellation.Constellations constellations() { return constellations; }
    public com.ascendinggens.collect.bukkit.CollectionLog collectionLog() { return collectionLog; }
    public com.ascendinggens.store.JadeLedger jadeLedger() { return jadeLedger; }
    public com.ascendinggens.season.bukkit.SeasonReset seasons() { return seasons; }
    private com.abyssalgens.store.GgWave ggWave;
    /** The GG wave after a store purchase (null before enable). */
    public com.abyssalgens.store.GgWave ggWave() { return ggWave; }
    public MineViews views() { return views; }
    public com.abyssalgens.pet.PetManager pets() { return pets; }
    public com.abyssalgens.pet.PetEggs petEggs() { return petEggs; }
    public com.abyssalgens.pet.PetFollowers followers() { return followers; }
    public com.abyssalgens.staff.StaffTools staffTools() { return staffTools; }
    public com.abyssalgens.staff.StaffLog staffLog() { return staffLog; }
    public com.abyssalgens.staff.StaffNotes staffNotes() { return staffNotes; }
    public com.abyssalgens.staff.InventoryHistory invHistory() { return invHistory; }
    public com.abyssalgens.staff.PunishCategories punishCategories() { return punishCategories; }
    public com.abyssalgens.staff.Reports reports() { return reports; }
    public com.abyssalgens.staff.AcFlags acFlags() { return acFlags; }
    public com.abyssalgens.staff.StaffMode staffMode() { return staffMode; }
    public com.abyssalgens.kit.Kits kits() { return kits; }
    public com.abyssalgens.pwarp.PlayerWarps playerWarps() { return playerWarps; }
    public com.abyssalgens.store.Store store() { return store; }
    public com.abyssalgens.tool.ToolUpgrades toolUpgrades() { return toolUpgrades; }
    public com.abyssalgens.perk.Perks perks() { return perks; }
    public com.abyssalgens.gameplay.Momentum momentum() { return momentum; }
    public com.abyssalgens.gameplay.AutoFishing autoFishing() { return autoFishing; }
    public com.abyssalgens.gameplay.FishingMinigames fishingGames() { return fishingGames; }
    public com.abyssalgens.world.ResourcePack resourcePack() { return resourcePack; }
    public com.abyssalgens.prestige.PrestigeShop prestigeShop() { return prestigeShop; }
    public com.abyssalgens.crate.Crates crates() { return crates; }
    public com.abyssalgens.crate.CrateItems crateItems() { return crateItems; }
    public com.abyssalgens.vault.PlayerVaults vaults() { return vaults; }
    public com.abyssalgens.store.GlobalBoosters boosters() { return boosters; }
    public com.abyssalgens.armor.Armor armor() { return armor; }
    public com.abyssalgens.ring.Rings rings() { return rings; }
}
