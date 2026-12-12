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

    public static Component parse(String miniMessage, TagResolver... resolvers) {
        if (resolvers.length > 0) return MM.deserialize(miniMessage, resolvers);
        return cached(PARSED, miniMessage, () -> MM.deserialize(miniMessage));
    }

    /**
     * 28A: for text that changes every time (numbers in action bars and boss bars): parsed without going into
     * the cache, so it doesn't push the fixed text out of it.
     */
    public static Component parseFresh(String miniMessage) {
        return MM.deserialize(miniMessage);
    }

    /** For item names and lore: same as parse, but not italic. */
    public static Component item(String miniMessage, TagResolver... resolvers) {
        if (resolvers.length > 0) {
            return MM.deserialize(miniMessage, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
        }
        return cached(ITEMS, miniMessage, () -> MM.deserialize(miniMessage)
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
