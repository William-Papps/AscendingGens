package com.abyssalgens.sim;

import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.constellation.ConstellationCore;
import com.ascendinggens.dao.DaoConfig;
import com.ascendinggens.mutation.MutationCore;
import com.ascendinggens.realm.RealmConfig;
import com.ascendinggens.realm.RealmLadder;
import com.ascendinggens.rune.RuneConfig;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The AscendingGens Phase 2-4 configs, parsed with the plugin's own parsers (realms, runes, Dao, mutations, essence,
 * bloodlines, companions, artefacts, constellations, collection log, tribulation blessing, technique enchants).
 * Null in {@link Cfg} when the config folder has no runes.yml (the original economy) or with --no-ascension.
 */
final class AscCfg {

    /** Off with --no-ascension (to measure what the new systems add). */
    static boolean enabled = true;

    record Milestone(int score, double essence, long runeRolls, String stat, double bonus) {}

    final RealmLadder realms;
    final RuneConfig runes;
    final DaoConfig dao;
    final MutationCore.Config mutations;
    final CollectionCore.Config bloodlines, companions, artefacts;
    final ConstellationCore.Config stars;
    final double essenceChance, essencePerFind, essenceAfk, essencePerTribulationRealm, essenceMythic;
    final String essenceFeature;
    final List<Milestone> milestones = new ArrayList<>();
    final double collectionCap;
    final double lotusBonus, lotusSeconds, lotusCooldown, lotusPerLevel;
    final int tribulationFrom;
    final double blessingPerRealm, blessingSeconds;
    /** enchant id of every technique (a technique counts as evolved in the Collection Log once its enchant is owned). */
    final List<String> techniqueEnchants = new ArrayList<>();

    private AscCfg(File dir) {
        realms = RealmConfig.parse(yml(dir, "realms.yml"));
        runes = RuneConfig.parse(yml(dir, "runes.yml"));
        dao = DaoConfig.parse(yml(dir, "dao.yml"));
        mutations = MutationCore.Config.parse(yml(dir, "mutations.yml"));
        bloodlines = CollectionCore.Config.parse("bloodlines", yml(dir, "bloodlines.yml"));
        companions = CollectionCore.Config.parse("companions", yml(dir, "companions.yml"));
        artefacts = CollectionCore.Config.parse("artefacts", yml(dir, "artefacts.yml"));
        stars = ConstellationCore.Config.parse(yml(dir, "constellations.yml"));
        YamlConfiguration e = yml(dir, "essence.yml");
        essenceFeature = e.getString("found-from", "companions");
        essenceChance = e.getDouble("find-chance", 0.002);
        essencePerFind = e.getDouble("per-find", 1);
        essenceAfk = e.getDouble("afk-factor", 0.25);
        essencePerTribulationRealm = e.getDouble("per-tribulation-realm", 5);
        essenceMythic = e.getDouble("mythic-rune", 3);
        YamlConfiguration col = yml(dir, "collection.yml");
        collectionCap = col.getDouble("group-cap", 1.0);
        for (Map<?, ?> m : col.getMapList("milestones")) {
            milestones.add(new Milestone(((Number) m.get("score")).intValue(), num(m, "essence"), (long) num(m, "rune-rolls"),
                    m.get("stat") == null ? null : String.valueOf(m.get("stat")), num(m, "bonus")));
        }
        YamlConfiguration art = yml(dir, "artefacts.yml");
        lotusBonus = art.getDouble("lotus.bonus", 1.0);
        lotusSeconds = art.getDouble("lotus.seconds", 60);
        lotusCooldown = art.getDouble("lotus.cooldown-seconds", 900);
        lotusPerLevel = art.getDouble("lotus.per-level-seconds", 6);
        YamlConfiguration tr = yml(dir, "tribulations.yml");
        tribulationFrom = tr.getInt("from-realm-index", 2);
        blessingPerRealm = tr.getDouble("blessing.per-realm", 0.15);
        blessingSeconds = tr.getDouble("blessing.seconds", 120);
        YamlConfiguration tech = yml(dir, "techniques.yml");
        var ts = tech.getConfigurationSection("techniques");
        if (ts != null) for (String k : ts.getKeys(false)) {
            String en = ts.getString(k + ".enchant");
            if (en != null) techniqueEnchants.add(en);
        }
    }

    static AscCfg load(File dir) {
        if (!enabled || !new File(dir, "runes.yml").exists()) return null;
        return new AscCfg(dir);
    }

    private static double num(Map<?, ?> m, String k) { return m.get(k) instanceof Number x ? x.doubleValue() : 0; }

    private static YamlConfiguration yml(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) throw new IllegalStateException("missing " + f);
        return YamlConfiguration.loadConfiguration(f);
    }
}
