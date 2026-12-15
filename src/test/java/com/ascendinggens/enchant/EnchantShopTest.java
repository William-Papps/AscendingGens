package com.ascendinggens.enchant;

import com.abyssalgens.currency.Reward;
import com.abyssalgens.economy.Milestone;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantIcons;
import com.abyssalgens.enchant.EnchantKind;
import com.abyssalgens.tool.ToolMode;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The enchantment shop's icons and tooltips cover every enchant in enchants.yml. */
class EnchantShopTest {

    private static final File PACK = new File("resourcepack/pack/assets/abyssal");

    private static double num(Map<?, ?> m, String k, double def) { return m.get(k) instanceof Number n ? n.doubleValue() : def; }

    private static String str(Map<?, ?> m, String k) { return m.get(k) == null ? null : String.valueOf(m.get(k)); }

    static List<Enchant> all() {
        YamlConfiguration y = YamlConfiguration.loadConfiguration(new File("src/main/resources/enchants.yml"));
        List<Enchant> out = new ArrayList<>();
        for (ToolMode mode : ToolMode.values()) {
            for (Map<?, ?> m : y.getMapList(mode.key())) {
                List<Milestone> milestones = new ArrayList<>();
                if (m.get("milestones") instanceof List<?> list) {
                    for (Object o : list) {
                        Map<?, ?> mm = (Map<?, ?>) o;
                        milestones.add(new Milestone((int) num(mm, "level", 1), Milestone.Effect.parse(str(mm, "effect")), num(mm, "value", 1), str(mm, "name")));
                    }
                }
                Map<String, Integer> keys = new HashMap<>();
                if (m.get("keys") instanceof Map<?, ?> km) km.forEach((k, v) -> keys.put(String.valueOf(k), ((Number) v).intValue()));
                out.add(new Enchant(str(m, "id"), str(m, "name"), mode, (int) num(m, "tier", 1), EnchantKind.valueOf(str(m, "kind")),
                        Reward.parse(str(m, "reward")), (int) num(m, "max", 1000), num(m, "cost", 100), num(m, "inc", 0.02), num(m, "value", 0),
                        num(m, "chance", 0), num(m, "cap", 25), num(m, "power", 1), Boolean.TRUE.equals(m.get("flat")), (int) num(m, "prestige", 0),
                        null, str(m, "key"), str(m, "type"), str(m, "desc"), "*",
                        new Enchant.Mechanics(num(m, "growth", 0), num(m, "radius", 0), (int) num(m, "links", 0), num(m, "spread", 0),
                                num(m, "duration", 0), num(m, "actions", 0), num(m, "threshold", 0), num(m, "charge", 0), num(m, "proc-boost", 1),
                                str(m, "target"), num(m, "pity", 0), num(m, "pity-max", 1), keys, milestones)));
            }
        }
        return out;
    }

    @Test
    void everyEnchantHasItsOwnFlatIconInEveryState() throws Exception {
        Set<String> ids = new HashSet<>();
        Set<String> pictures = new HashSet<>();
        for (Enchant e : all()) {
            ids.add(e.id());
            for (String state : List.of("", "_ready", "_max", "_locked")) {
                assertTrue(new File(PACK, "items/ench_" + e.id() + state + ".json").isFile(), e.id() + state + ": no item definition");
            }
            File texture = new File(PACK, "textures/item/ench_" + e.id() + ".png");
            var image = javax.imageio.ImageIO.read(texture);
            assertEquals(16, image.getWidth(), e.id());
            assertEquals(16, image.getHeight(), e.id());
            assertTrue(pictures.add(java.util.Arrays.toString(java.nio.file.Files.readAllBytes(texture.toPath()))), e.id() + ": same picture as another enchant");
        }
        assertEquals(ids, EnchantIcons.SHOP_ART, "EnchantIcons.SHOP_ART and enchants.yml list different enchants");
    }

    @Test
    void tooltipsAreShortAndCompareTheNextLevel() {
        for (Enchant e : all()) {
            String summary = EnchantTooltip.summary(e);
            assertTrue(summary.length() >= 12 && EnchantTooltip.wrap(summary, "").size() <= 4, e.id() + ": " + summary);
            for (int level : new int[]{0, 1, e.max() / 2, e.max() - 1, e.max()}) {
                List<String> lines = EnchantTooltip.benefits(e, level, EnchantTooltip.Factors.NONE);
                assertTrue(!lines.isEmpty() || e.flat(), e.id() + ": no benefit shown");
                assertTrue(lines.size() <= 4, e.id() + ": " + lines);
                boolean arrow = lines.stream().anyMatch(s -> s.contains("→"));
                if (level == 0 || level == e.max()) assertFalse(arrow, e.id() + " at " + level + ": " + lines);
            }
            assertTrue(EnchantTooltip.benefits(e, 1, EnchantTooltip.Factors.NONE).stream().anyMatch(s -> s.contains("→")),
                    e.id() + ": the next level shows no change");
        }
    }
}
