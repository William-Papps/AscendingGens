package com.abyssalgens.util;

import com.abyssalgens.AbyssalGens;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/** MiniMessage helpers. Player-supplied values always go through {@link #ph} so they cannot inject tags. */
public final class Text {

    public static final MiniMessage MM = MiniMessage.miniMessage();

    private Text() {}

    /**
     * Text without placeholders is parsed once and reused (components can't be changed, so sharing is safe).
     * Cleared when it gets big, so text with changing numbers in it can't fill memory.
     */
    private static final int CACHE_MAX = 4096;
    private static final java.util.concurrent.ConcurrentHashMap<String, Component> PARSED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, Component> ITEMS = new java.util.concurrent.ConcurrentHashMap<>();

    // ------------------------------------------------------------------ UI palette (ui-palette.yml)

    private static final java.util.regex.Pattern HEX = java.util.regex.Pattern.compile("#[0-9A-Fa-f]{6}\\b");
    /** Current colour (upper case) -> replacement; only the colours that actually change. Empty = no remapping. */
    private static volatile java.util.Map<String, String> palette = java.util.Map.of();

    /**
     * Sets the UI palette (ui-palette.yml colors: current -> new). Entries that keep their colour are dropped, so an
     * untouched palette costs nothing. Clears the parse caches.
     */
    public static void palette(java.util.Map<String, String> map) {
        java.util.Map<String, String> out = new java.util.HashMap<>();
        for (var e : map.entrySet()) {
            String from = e.getKey().toUpperCase(java.util.Locale.ROOT), to = e.getValue().toUpperCase(java.util.Locale.ROOT);
            if (HEX.matcher(from).matches() && HEX.matcher(to).matches() && !from.equals(to)) out.put(from, to);
        }
        palette = java.util.Map.copyOf(out);
        PARSED.clear();
        ITEMS.clear();
    }

    /** The text with every remapped colour replaced (MiniMessage <#hex> tags, gradients, transitions). */
    public static String recolour(String miniMessage) {
        java.util.Map<String, String> p = palette;
        if (p.isEmpty() || miniMessage == null || miniMessage.indexOf('#') < 0) return miniMessage;
        java.util.regex.Matcher m = HEX.matcher(miniMessage);
        StringBuilder sb = null;
        while (m.find()) {
            String to = p.get(m.group().toUpperCase(java.util.Locale.ROOT));
            if (to == null) continue;
            if (sb == null) sb = new StringBuilder();
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(to));
        }
        if (sb == null) return miniMessage;
        m.appendTail(sb);
        return sb.toString();
    }

    public static Component parse(String miniMessage, TagResolver... resolvers) {
        if (resolvers.length > 0) return MM.deserialize(recolour(miniMessage), resolvers);
        return cached(PARSED, miniMessage, () -> MM.deserialize(recolour(miniMessage)));
    }

    /**
     * 28A: for text that changes every time (numbers in action bars and boss bars): parsed without going into
     * the cache, so it doesn't push the fixed text out of it.
     */
    public static Component parseFresh(String miniMessage) {
        return MM.deserialize(recolour(miniMessage));
    }

    /** For item names and lore: same as parse, but not italic. */
    public static Component item(String miniMessage, TagResolver... resolvers) {
        if (resolvers.length > 0) {
            return MM.deserialize(recolour(miniMessage), resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
        }
        return cached(ITEMS, miniMessage, () -> MM.deserialize(recolour(miniMessage))
                .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
    }

    private static Component cached(java.util.concurrent.ConcurrentHashMap<String, Component> map, String key,
                                    java.util.function.Supplier<Component> parse) {
        Component c = map.get(key);
        if (c != null) return c;
        c = parse.get();
        if (map.size() >= CACHE_MAX) map.clear();
        map.put(key, c);
        return c;
    }

    /** Sends a message with the configured prefix. */
    public static void send(AbyssalGens plugin, CommandSender to, String miniMessage, TagResolver... resolvers) {
        String prefix = plugin.getConfig().getString("prefix", "");
        to.sendMessage(parse(prefix + miniMessage, resolvers));
    }

    /** Plain-text placeholder: &lt;key&gt; is replaced by value without parsing tags inside it. */
    public static TagResolver ph(String key, Object value) {
        return Placeholder.unparsed(key, String.valueOf(value));
    }
}
