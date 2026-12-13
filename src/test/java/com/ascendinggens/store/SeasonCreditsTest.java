package com.ascendinggens.store;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** The season Credit cap (owner decision 2026-12-13). */
class SeasonCreditsTest {

    static final File RES = new File("src/main/resources");

    @Test
    void capLimitsFixedRewards() {
        assertEquals(150, SeasonCredits.allowed(3000, 0, 150));
        assertEquals(100, SeasonCredits.allowed(3000, 2900, 150));
        assertEquals(0, SeasonCredits.allowed(3000, 3000, 150));
        assertEquals(0, SeasonCredits.allowed(3000, 5000, 150));
        assertEquals(150, SeasonCredits.allowed(0, 99999, 150));    // 0 = no cap
        assertEquals(0, SeasonCredits.allowed(3000, 0, -5));
    }

    /** Every fixed Credit reward of a season together is exactly the cap, and crates and kits give none. */
    @Test
    void fixedRewardsAddUpToTheCap() {
        long cap = YamlConfiguration.loadConfiguration(new File(RES, "config.yml")).getLong("season-credits.cap");
        long total = 0;
        YamlConfiguration ms = YamlConfiguration.loadConfiguration(new File(RES, "milestones.yml"));
        for (String track : ms.getConfigurationSection("tracks").getKeys(false)) {
            for (Map<?, ?> m : ms.getMapList("tracks." + track)) total += credits(m.get("rewards"));
        }
        for (Map<?, ?> m : YamlConfiguration.loadConfiguration(new File(RES, "collection.yml")).getMapList("milestones")) {
            if (m.get("credits") instanceof Number n) total += n.longValue();
        }
        assertEquals(3000, cap);
        assertEquals(cap, total, "milestones + Collection Log Credits per season");

        YamlConfiguration crates = YamlConfiguration.loadConfiguration(new File(RES, "crates.yml"));
        for (String id : crates.getConfigurationSection("keys").getKeys(false)) {
            assertEquals(0, credits(crates.getList("keys." + id + ".rewards")), "crate " + id + " gives Credits");
        }
        assertFalse(crates.contains("duplicate-credits"), "duplicate ranks must not turn into Credits");
    }

    private static long credits(Object rewards) {
        long t = 0;
        if (rewards instanceof java.util.List<?> l) {
            for (Object o : l) {
                if (o instanceof Map<?, ?> r && "CREDITS".equalsIgnoreCase(String.valueOf(r.get("type"))) && r.get("amount") instanceof Number n) {
                    t += n.longValue();
                }
            }
        }
        return t;
    }
}
