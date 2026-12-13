package com.ascendinggens.assets;

import com.ascendinggens.realm.Realm;
import com.ascendinggens.realm.RealmConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Keeps the art handover honest: every asset ID in assets.yml is documented in docs/ASSET_SPECIFICATION.md and the
 * other way round, every placeholder is a real item, and every content system has the IDs its code will ask for.
 */
class AssetContractTest {

    static AssetCatalog catalog() {
        return Assets.parse(new File("src/main/resources/assets.yml"));
    }

    /** IDs written as `id` in the first column of a table row in the specification. */
    static Set<String> specIds() throws Exception {
        Set<String> out = new TreeSet<>();
        Pattern row = Pattern.compile("^\\|\\s*`([a-z0-9_.]+)`\\s*\\|", Pattern.MULTILINE);
        Matcher m = row.matcher(Files.readString(Path.of("docs/ASSET_SPECIFICATION.md")));
        while (m.find()) out.add(m.group(1));
        return out;
    }

    @Test
    void registryAndSpecificationListTheSameIds() throws Exception {
        Set<String> yml = new TreeSet<>(catalog().itemIds());
        yml.addAll(catalog().glyphIds());
        yml.addAll(catalog().soundIds());
        Set<String> spec = specIds();
        Set<String> undocumented = new TreeSet<>(yml);
        undocumented.removeAll(spec);
        Set<String> unregistered = new TreeSet<>(spec);
        unregistered.removeAll(yml);
        assertTrue(undocumented.isEmpty(), "in assets.yml but not in docs/ASSET_SPECIFICATION.md: " + undocumented);
        assertTrue(unregistered.isEmpty(), "in docs/ASSET_SPECIFICATION.md but not in assets.yml: " + unregistered);
    }

    @Test
    void everyPlaceholderIsARealMaterial() {
        AssetCatalog c = catalog();
        for (String id : c.itemIds()) {
            Material m = Material.matchMaterial(c.item(id).placeholder());
            assertNotNull(m, id + ": unknown placeholder " + c.item(id).placeholder());
            assertFalse(m.isLegacy(), id + ": legacy material");
        }
    }

    @Test
    void modelKeysAreNamespaced() {
        AssetCatalog c = catalog();
        for (String id : c.itemIds()) {
            String model = c.item(id).model();
            if (model != null && !model.isBlank()) assertTrue(model.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"), id + ": bad model key " + model);
        }
    }

    @Test
    void everyRealmHasAnEmblem() {
        AssetCatalog c = catalog();
        var ladder = RealmConfig.parse(YamlConfiguration.loadConfiguration(new File("src/main/resources/realms.yml")));
        for (Realm r : ladder.realms()) assertNotNull(c.item(r.emblemAsset()), "missing asset " + r.emblemAsset());
    }
}
