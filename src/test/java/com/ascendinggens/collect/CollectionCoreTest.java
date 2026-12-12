package com.ascendinggens.collect;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CollectionCoreTest {

    static CollectionCore.Config load(String id) {
        return CollectionCore.Config.parse(id, YamlConfiguration.loadConfiguration(new File("src/main/resources/" + id + ".yml")));
    }

    @Test
    void shippedConfigsParse() {
        assertEquals(6, load("bloodlines").entries().size());
        assertEquals(7, load("companions").entries().size());
        assertEquals(7, load("artefacts").entries().size());
    }

    @Test
    void slotsFollowRealms() {
        var c = load("artefacts");
        Map<String, Integer> idx = Map.of("immortal", 6, "celestial_sovereign", 7, "divinity", 8);
        assertEquals(0, CollectionCore.slots(c, 5, k -> idx.getOrDefault(k, 99)));
        assertEquals(2, CollectionCore.slots(c, 6, k -> idx.getOrDefault(k, 99)));
        assertEquals(4, CollectionCore.slots(c, 8, k -> idx.getOrDefault(k, 99)));
    }

    @Test
    void levelsAndBonuses() {
        var c = load("bloodlines");
        var s = new CollectionCore.State();
        s.level.put("azure_dragon", 1);
        assertEquals(1, CollectionCore.addXp(c, s, "azure_dragon", CollectionCore.xpFor(c, 1)));
        assertEquals(2, s.level.get("azure_dragon"));
        assertEquals(0, CollectionCore.addXp(c, s, "golden_phoenix", 1e9), "not owned");
        var e = c.get("azure_dragon");
        double b = CollectionCore.bonus(e, "generator_value", 2);
        assertTrue(b > CollectionCore.bonus(e, "generator_value", 1));
        assertEquals(0, CollectionCore.activeBonuses(c, s).size(), "inactive gives nothing");
        assertNull(CollectionCore.toggle(c, s, "azure_dragon", 1, 0));
        assertEquals(b, CollectionCore.activeBonuses(c, s).get("generator_value"), 1e-9);
    }

    @Test
    void toggleRespectsSlotsAndCooldown() {
        var c = load("bloodlines");
        var s = new CollectionCore.State();
        s.level.put("azure_dragon", 1);
        s.level.put("golden_phoenix", 1);
        assertNull(CollectionCore.toggle(c, s, "azure_dragon", 1, 10_000));
        assertTrue(CollectionCore.toggle(c, s, "golden_phoenix", 1, 11_000).startsWith("cooldown"));
        assertNull(CollectionCore.toggle(c, s, "golden_phoenix", 1, 10_000_000));
        assertEquals(1, s.active.size(), "one slot: the old one leaves");
        assertEquals("golden_phoenix", s.active.get(0));
        assertEquals("not owned", CollectionCore.toggle(c, s, "void_serpent", 1, 2_000_000));
    }

    @Test
    void costsGrowAndStagesName() {
        var c = load("companions");
        assertTrue(CollectionCore.cost(c, 2) > CollectionCore.cost(c, 1));
        assertEquals(c.stages().get(0).name(), CollectionCore.stage(c, 1));
        assertEquals(c.stages().get(c.stages().size() - 1).name(), CollectionCore.stage(c, c.maxLevel()));
    }

    /** Regression (exploit audit): resting the active bloodline and activating another must not skip the cooldown. */
    @Test
    void restThenActivateStillWaitsForTheCooldown() {
        var c = load("bloodlines");
        var s = new CollectionCore.State();
        s.level.put("azure_dragon", 1);
        s.level.put("golden_phoenix", 1);
        assertNull(CollectionCore.toggle(c, s, "azure_dragon", 1, 10_000));
        assertNull(CollectionCore.toggle(c, s, "azure_dragon", 1, 11_000), "resting is always allowed");
        assertTrue(s.active.isEmpty());
        String r = CollectionCore.toggle(c, s, "golden_phoenix", 1, 12_000);
        assertNotNull(r);
        assertTrue(r.startsWith("cooldown"), r);
        assertNull(CollectionCore.toggle(c, s, "golden_phoenix", 1, 11_000 + c.switchCooldownSeconds() * 1000L + 1));
    }
}
