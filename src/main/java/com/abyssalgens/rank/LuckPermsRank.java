package com.abyssalgens.rank;

import com.abyssalgens.AbyssalGens;
import net.kyori.adventure.text.Component;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Only loaded when LuckPerms is installed, so the plugin still works without it. */
final class LuckPermsRank implements RankProvider {

    private final AbyssalGens plugin;
    private final LuckPerms luckPerms;
    /** Parsed prefixes by their raw text (there are only a handful, and chat asks from its own thread). */
    private final Map<String, Component> parsed = new ConcurrentHashMap<>();

    LuckPermsRank(AbyssalGens plugin) {
        this.plugin = plugin;
        this.luckPerms = LuckPermsProvider.get();
    }

    @Override
    public Component rank(Player player) {
        String fallback = plugin.getConfig().getString("default-rank", "Member");
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return Component.text(fallback);

        if ("prefix".equalsIgnoreCase(plugin.getConfig().getString("rank-source"))) {
            Component prefix = prefix(player);
            if (prefix != null) return prefix;
        }
        String group = user.getPrimaryGroup();
        if (group.equalsIgnoreCase("default")) return Component.text(fallback);
        return Component.text(Character.toUpperCase(group.charAt(0)) + group.substring(1));
    }

    @Override
    public Component prefix(Player player) {
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return null;
        String raw = user.getCachedData().getMetaData().getPrefix();
        if (raw == null || raw.isBlank()) return null;
        return parsed.computeIfAbsent(raw.trim(), RankProvider::parseMeta);
    }

    @Override
    public String meta(Player player, boolean suffix) {
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return null;
        var meta = user.getCachedData().getMetaData();
        String raw = suffix ? meta.getSuffix() : meta.getPrefix();
        return raw == null || raw.isBlank() ? null : raw;
    }

    // ------------------------------------------------------------------ 38: store-rank groups

    @Override
    public boolean managesGroups() { return true; }

    @Override
    public Groups groups(Player player) {
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user == null) return null;
        java.util.Set<String> permanent = new java.util.HashSet<>();
        java.util.Map<String, Long> temporary = new java.util.HashMap<>();
        for (net.luckperms.api.node.types.InheritanceNode n : user.getNodes(net.luckperms.api.node.NodeType.INHERITANCE)) {
            if (!n.getValue() || n.hasExpired()) continue;
            String g = n.getGroupName().toLowerCase(java.util.Locale.ROOT);
            if (n.hasExpiry()) temporary.merge(g, n.getExpiry().toEpochMilli(), Math::max);
            else permanent.add(g);
        }
        return new Groups(permanent, temporary);
    }

    @Override
    public void ensureGroups(java.util.Collection<String> groups) {
        for (String g : groups) {
            luckPerms.getGroupManager().loadGroup(g).thenAccept(found -> {
                if (found.isEmpty()) {
                    luckPerms.getGroupManager().createAndLoadGroup(g);
                    plugin.getLogger().info("Created the LuckPerms group '" + g + "' for the store rank.");
                }
            });
        }
    }

    @Override
    public java.util.concurrent.CompletableFuture<Void> setPermanent(java.util.UUID id, java.util.Collection<String> remove, String add) {
        return luckPerms.getUserManager().modifyUser(id, user -> {
            user.data().clear(n -> n instanceof net.luckperms.api.node.types.InheritanceNode in && !in.hasExpiry()
                    && remove.contains(in.getGroupName().toLowerCase(java.util.Locale.ROOT)));
            if (add != null) user.data().add(net.luckperms.api.node.types.InheritanceNode.builder(add).build());
        });
    }

    @Override
    public java.util.concurrent.CompletableFuture<Void> addTemporary(java.util.UUID id, String group, long millis) {
        return luckPerms.getUserManager().modifyUser(id, user -> user.data().add(
                net.luckperms.api.node.types.InheritanceNode.builder(group).expiry(java.time.Duration.ofMillis(millis)).build(),
                net.luckperms.api.model.data.TemporaryNodeMergeStrategy.ADD_NEW_DURATION_TO_EXISTING));
    }

    @Override
    public java.util.concurrent.CompletableFuture<Void> migrate(java.util.UUID id, String permanent, java.util.Map<String, Long> temporary) {
        return luckPerms.getUserManager().modifyUser(id, user -> {
            if (permanent != null) user.data().add(net.luckperms.api.node.types.InheritanceNode.builder(permanent).build());
            long now = System.currentTimeMillis();
            for (java.util.Map.Entry<String, Long> e : temporary.entrySet()) {
                if (e.getValue() <= now) continue;
                user.data().add(net.luckperms.api.node.types.InheritanceNode.builder(e.getKey())
                                .expiry(java.time.Instant.ofEpochMilli(e.getValue())).build(),
                        net.luckperms.api.model.data.TemporaryNodeMergeStrategy.REPLACE_EXISTING_IF_DURATION_LONGER);
            }
        });
    }
}
