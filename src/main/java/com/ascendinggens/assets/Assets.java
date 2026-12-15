package com.ascendinggens.assets;

import com.abyssalgens.util.CustomModels;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.logging.Logger;

/**
 * The central asset registry (Bukkit side). Loads assets.yml (jar defaults, overridable by
 * plugins/AscendingGens/assets.yml) and turns asset IDs into things the game can show.
 *
 * <p>Rules: gameplay code never names a texture, model key, glyph or vanilla material for a replaceable visual; it asks
 * here by ID. An unknown ID logs once and shows a BARRIER, so a typo is visible in-game instead of silently wrong.
 */
public final class Assets {

    private static Assets instance;

    private final Logger log;
    private final BooleanSupplier packOn;
    private AssetCatalog catalog = new AssetCatalog(Map.of(), Map.of());
    private final java.util.Set<String> warned = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public Assets(Logger log, BooleanSupplier packOn) {
        this.log = log;
        this.packOn = packOn;
        instance = this;
    }

    /** The registry of the running plugin (set when it starts). */
    public static Assets get() { return instance; }

    public void load(JavaPlugin plugin) {
        YamlConfiguration y = newYaml();
        try (var in = plugin.getResource("assets.yml")) {
            if (in != null) y.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (Exception e) {
            log.warning("assets.yml in the jar can't be read: " + e.getMessage());
        }
        // a server can override single entries (e.g. to try new art) in plugins/AscendingGens/assets.yml
        File override = new File(plugin.getDataFolder(), "assets.yml");
        if (override.exists()) {
            try {
                YamlConfiguration o = newYaml();
                o.load(override);
                for (String path : o.getKeys(true)) if (!o.isConfigurationSection(path)) y.set(path, o.get(path));
            } catch (Exception e) {
                log.warning("plugins/AscendingGens/assets.yml can't be read: " + e.getMessage());
            }
        }
        catalog = parse(y);
        log.info("assets.yml: " + catalog.itemIds().size() + " item assets, " + catalog.glyphIds().size() + " glyph assets.");
    }

    /** Asset IDs contain dots, so assets.yml is read with '/' as the path separator. */
    public static YamlConfiguration newYaml() {
        YamlConfiguration y = new YamlConfiguration();
        y.options().pathSeparator('/');
        return y;
    }

    /** Reads an assets.yml file (used by the unit tests). */
    public static AssetCatalog parse(File file) {
        try {
            YamlConfiguration y = newYaml();
            y.load(file);
            return parse(y);
        } catch (Exception e) {
            throw new IllegalArgumentException("can't read " + file + ": " + e.getMessage(), e);
        }
    }

    /** Parses an assets.yml (also used by the unit tests). */
    public static AssetCatalog parse(YamlConfiguration y) {
        Map<String, AssetCatalog.ItemAsset> items = new LinkedHashMap<>();
        ConfigurationSection is = y.getConfigurationSection("items");
        if (is != null) for (String id : is.getKeys(false)) {
            ConfigurationSection e = is.getConfigurationSection(id);
            if (e == null) continue;
            items.put(id, new AssetCatalog.ItemAsset(id, e.getString("placeholder", "BARRIER"), e.getString("model", "")));
        }
        Map<String, AssetCatalog.GlyphAsset> glyphs = new LinkedHashMap<>();
        ConfigurationSection gs = y.getConfigurationSection("glyphs");
        if (gs != null) for (String id : gs.getKeys(false)) {
            ConfigurationSection e = gs.getConfigurationSection(id);
            if (e == null) continue;
            glyphs.put(id, new AssetCatalog.GlyphAsset(id, e.getString("font", ""), e.getString("char", ""),
                    e.getInt("width", 0), e.getInt("top", 0)));
        }
        Map<String, AssetCatalog.SoundAsset> sounds = new LinkedHashMap<>();
        ConfigurationSection ss = y.getConfigurationSection("sounds");
        if (ss != null) for (String id : ss.getKeys(false)) {
            ConfigurationSection e = ss.getConfigurationSection(id);
            if (e == null) continue;
            sounds.put(id, new AssetCatalog.SoundAsset(id, e.getString("vanilla", "block.note_block.chime"), e.getString("sound", "")));
        }
        return new AssetCatalog(items, glyphs, sounds);
    }

    public AssetCatalog catalog() { return catalog; }

    /** A fresh item for an asset ID: the delivered model when the pack is on, else the placeholder material. */
    public ItemStack item(String id) {
        AssetCatalog.ItemAsset a = catalog.item(id);
        if (a == null) {
            if (warned.add(id)) log.warning("Unknown asset id '" + id + "' (add it to assets.yml and docs/ASSET_SPECIFICATION.md)");
            return new ItemStack(Material.BARRIER);
        }
        Material m = Material.matchMaterial(a.placeholder());
        if (m == null || !m.isItem()) {
            if (warned.add(id)) log.warning("assets.yml: '" + id + "' has no valid placeholder material: " + a.placeholder());
            m = Material.BARRIER;
        }
        ItemStack item = new ItemStack(m);
        if (a.hasModel() && packOn.getAsBoolean()) CustomModels.setModel(item, a.model());
        return item;
    }

    /**
     * A generated variant of an asset's model: the same model key with {@code suffix} appended (the VFX pipeline writes
     * dissolve frames {@code _f1.._f3} and flipbook frames {@code _0.._n} next to every sprite). Without the pack it is
     * the plain placeholder.
     */
    public ItemStack variant(String id, String suffix) {
        ItemStack item = item(id);
        AssetCatalog.ItemAsset a = catalog.item(id);
        if (a != null && a.hasModel() && packOn.getAsBoolean()) CustomModels.setModel(item, a.model() + suffix);
        return item;
    }

    /** The item of an evolution-stage variant ({@code id.s<stage>}) when registered, else of {@code id}. */
    public ItemStack staged(String id, int stage) {
        if (stage > 0 && catalog.item(id + ".s" + stage) != null) return item(id + ".s" + stage);
        return item(id);
    }

    /**
     * The sound key for a sound asset: the pack's own sound when it is delivered and the pack is on, else its vanilla
     * fallback (a namespaced key Bukkit's playSound(Location, String, ...) accepts).
     */
    public String sound(String id) {
        AssetCatalog.SoundAsset s = catalog.sound(id);
        if (s == null) {
            if (warned.add(id)) log.warning("Unknown sound asset id '" + id + "' (add it to assets.yml sounds:)");
            return "minecraft:block.note_block.chime";
        }
        if (s.delivered() && packOn.getAsBoolean()) return s.sound();
        return s.vanilla().contains(":") ? s.vanilla() : "minecraft:" + s.vanilla();
    }

    /** Plays a sound asset at a location for everyone near it. */
    public void play(org.bukkit.Location at, String id, float volume, float pitch) {
        if (at.getWorld() != null) at.getWorld().playSound(at, sound(id), org.bukkit.SoundCategory.PLAYERS, volume, pitch);
    }

    /** Plays a sound asset to one player. */
    public void play(org.bukkit.entity.Player p, String id, float volume, float pitch) {
        p.playSound(p.getLocation(), sound(id), org.bukkit.SoundCategory.PLAYERS, volume, pitch);
    }

    /** The placeholder material alone (e.g. for blocks in the world). */
    public Material material(String id) {
        AssetCatalog.ItemAsset a = catalog.item(id);
        Material m = a == null ? null : Material.matchMaterial(a.placeholder());
        return m == null ? Material.BARRIER : m;
    }

    /** The glyph for an asset as a text component, or null when it isn't delivered (callers fall back to plain UI). */
    public Component glyph(String id) {
        AssetCatalog.GlyphAsset g = catalog.glyph(id);
        if (g == null || !g.delivered() || !packOn.getAsBoolean()) return null;
        try {
            String ch = Character.toString(Integer.parseInt(g.character().trim(), 16));
            return Component.text(ch).font(Key.key(g.font())).color(NamedTextColor.WHITE);
        } catch (IllegalArgumentException e) {
            if (warned.add(id)) log.warning("assets.yml: bad glyph for '" + id + "': " + g.character());
            return null;
        }
    }
}
