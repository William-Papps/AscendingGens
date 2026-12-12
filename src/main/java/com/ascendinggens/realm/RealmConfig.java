package com.ascendinggens.realm;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Reads realms.yml into a {@link RealmLadder} (Bukkit config API only, so tests can use it too). */
public final class RealmConfig {
    private RealmConfig() {}

    @SuppressWarnings("unchecked")
    public static RealmLadder parse(ConfigurationSection y) {
        List<Realm> realms = new ArrayList<>();
        for (Map<?, ?> m : y.getMapList("realms")) {
            Object stages = m.get("stages");
            List<String> st = new ArrayList<>();
            if (stages instanceof List<?> l) for (Object o : l) st.add(String.valueOf(o));
            List<String> features = new ArrayList<>();
            if (m.get("features") instanceof List<?> fl) for (Object o : fl) features.add(String.valueOf(o));
            realms.add(new Realm(str(m, "key"), str(m, "name"), str(m, "short"), str(m, "color"),
                    ((Number) ((Map<String, Object>) m).getOrDefault("prestige", 0)).longValue(), st, str(m, "unlocks"), features));
        }
        return new RealmLadder(realms, y.getDouble("endless-step", 1.5));
    }

    private static String str(Map<?, ?> m, String k) {
        Object v = m.get(k);
        return v == null ? null : String.valueOf(v);
    }
}
