package com.abyssalgens.rank;

import com.abyssalgens.AbyssalGens;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Supplies the "Rank" shown on the scoreboard and (34) the LuckPerms prefix used as the rank tag. */
public interface RankProvider {

    Component rank(Player player);

    /** 34: the player's LuckPerms prefix, or null when they have none (or LuckPerms isn't installed). */
    default Component prefix(Player player) { return null; }

    /** The player's LuckPerms prefix (or suffix) exactly as set, spaces kept, or null when they have none. */
    default String meta(Player player, boolean suffix) { return null; }

    /** A prefix or suffix as text: MiniMessage (<red>, <gradient:...>) and classic & / § colour codes both work. */
    static Component parseMeta(String raw) {
        boolean legacy = raw.indexOf('&') >= 0 || raw.indexOf('§') >= 0;
        if (legacy && raw.indexOf('<') < 0) {
            return net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.legacyAmpersand().deserialize(raw.replace('§', '&'));
        }
        return com.abyssalgens.util.Text.parseFresh(raw);
    }

    // ---- 38: store ranks live in LuckPerms as groups ----

    /** True when LuckPerms is installed and holds the store ranks. */
    default boolean managesGroups() { return false; }

    /** The player's own group memberships: permanent group names, and temporary ones with their end (epoch ms). */
    record Groups(java.util.Set<String> permanent, java.util.Map<String, Long> temporary) {}

    /** The online player's groups, or null when unknown. */
    default Groups groups(Player player) { return null; }

    /** Makes sure these groups exist in LuckPerms (created empty if missing). */
    default void ensureGroups(java.util.Collection<String> groups) {}

    /** Removes the permanent memberships in `remove`, then adds `add` (null = none). Works for offline players. */
    default java.util.concurrent.CompletableFuture<Void> setPermanent(java.util.UUID id, java.util.Collection<String> remove, String add) {
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }

    /** Adds time to a temporary membership (a new one starts now). Works for offline players. */
    default java.util.concurrent.CompletableFuture<Void> addTemporary(java.util.UUID id, String group, long millis) {
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }

    /** One-time move: adds a permanent group and temporary ones (group -> end, epoch ms) without removing anything. */
    default java.util.concurrent.CompletableFuture<Void> migrate(java.util.UUID id, String permanent, java.util.Map<String, Long> temporary) {
        return java.util.concurrent.CompletableFuture.completedFuture(null);
    }

    static RankProvider create(AbyssalGens plugin) {
        if (Bukkit.getPluginManager().isPluginEnabled("LuckPerms")) {
            plugin.getLogger().info("Hooked into LuckPerms for ranks.");
            return new LuckPermsRank(plugin);
        }
        plugin.getLogger().info("LuckPerms not found - everyone shows the default rank.");
        return player -> Component.text(plugin.getConfig().getString("default-rank", "Member"));
    }
}
