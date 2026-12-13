package com.ascendinggens.assets;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Every replaceable visual, by stable ID (docs/ASSET_SPECIFICATION.md). Gameplay code asks for an ID; this catalog
 * says what to show for it right now: a vanilla placeholder material, and once the visual session has delivered art,
 * an item model key and/or a font glyph. Pure data (no Bukkit), loaded from assets.yml by {@link Assets}.
 */
public final class AssetCatalog {

    /** An item-like visual: menu icons, items, display-entity models. */
    public record ItemAsset(String id, String placeholder, String model) {
        public boolean hasModel() { return model != null && !model.isBlank(); }
    }

    /** A font glyph placed in text (menu backgrounds, bars, inline icons). Empty char = not delivered yet. */
    public record GlyphAsset(String id, String font, String character, int width, int top) {
        public boolean delivered() { return character != null && !character.isBlank() && font != null && !font.isBlank(); }
    }

    /** A sound: the pack's event (ascending:...) and the vanilla sound used without the pack. */
    public record SoundAsset(String id, String vanilla, String sound) {
        public boolean delivered() { return sound != null && !sound.isBlank(); }
    }

    private final Map<String, ItemAsset> items;
    private final Map<String, GlyphAsset> glyphs;
    private final Map<String, SoundAsset> sounds;

    public AssetCatalog(Map<String, ItemAsset> items, Map<String, GlyphAsset> glyphs) {
        this(items, glyphs, Map.of());
    }

    public AssetCatalog(Map<String, ItemAsset> items, Map<String, GlyphAsset> glyphs, Map<String, SoundAsset> sounds) {
        this.items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
        this.glyphs = Collections.unmodifiableMap(new LinkedHashMap<>(glyphs));
        this.sounds = Collections.unmodifiableMap(new LinkedHashMap<>(sounds));
    }

    public SoundAsset sound(String id) { return sounds.get(id); }

    public Set<String> soundIds() { return sounds.keySet(); }

    public ItemAsset item(String id) { return items.get(id); }

    public GlyphAsset glyph(String id) { return glyphs.get(id); }

    public Set<String> itemIds() { return items.keySet(); }

    public Set<String> glyphIds() { return glyphs.keySet(); }

    public boolean has(String id) { return items.containsKey(id) || glyphs.containsKey(id) || sounds.containsKey(id); }
}
