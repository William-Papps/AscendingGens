package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * /wipe <player> [confirm] - resets ALL of a player's stats and deletes their island.
 * /wipe all [confirm] - the same for every player who has ever joined (2 per tick).
 * Kept: store rank, staff rank, seasonal ranks and Credits. Pets, pet slots, gamepasses, armor and abilities are wiped.
 * Their data file and island are copied to plugins/AscendingGens/wipes/ first.
 */
public final class WipeCommand implements TabExecutor {

    private static final long CONFIRM_MS = 30_000;

    private final AbyssalGens plugin;
    private final Map<String, Long> pending = new HashMap<>();

    public WipeCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!sender.hasPermission("abyssalgens.admin")) {
            Text.send(plugin, sender, "<red>You don't have permission.");
            return true;
        }
        if (args.length < 1) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " <player|all> <gray>(resets every stat, pets, gamepasses, armor, abilities and their domain; keeps ranks and Celestial Jade)");
            return true;
        }
        if (args[0].equalsIgnoreCase("all")) return wipeAll(sender, label, args);
        var target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[0]));
            return true;
        }
        String name = Targets.nameOf(target, args[0]);
        UUID id = target.getUniqueId();
        String key = sender.getName() + ":" + id;
        Long asked = pending.get(key);
        boolean confirmed = args.length > 1 && args[1].equalsIgnoreCase("confirm") && asked != null
                && System.currentTimeMillis() - asked < CONFIRM_MS;
        if (!confirmed) {
            pending.put(key, System.currentTimeMillis());
            Text.send(plugin, sender, "<red><bold>This wipes ALL of <name>'s stats</bold><red>: money, tokens, pearls, shards, prestige, levels, "
                    + "enchants, tools, perks, abilities, pets, pet slots, gamepasses, armor, prestige shop, keys, potions, and deletes their domain.", Text.ph("name", name));
            Text.send(plugin, sender, "<gray>Kept: store rank, staff rank, seasonal ranks, Celestial Jade. A backup goes to <white>wipes/<gray>.");
            Text.send(plugin, sender, "<yellow>Type <white>/" + label + " " + name + " confirm<yellow> within 30 seconds to do it.");
            return true;
        }
        pending.remove(key);
        wipe(id, name);
        Text.send(plugin, sender, "<#5EE6B0>Wiped <white><name></white>.<gray> Backup saved in plugins/AscendingGens/wipes/.", Text.ph("name", name));
        plugin.getLogger().info(sender.getName() + " wiped " + name + " (" + id + ").");
        return true;
    }

    /** /wipe all [confirm]: every player who has ever joined, a few per tick so the server doesn't freeze. */
    private boolean wipeAll(CommandSender sender, String label, String[] args) {
        String key = sender.getName() + ":*all*";
        Long asked = pending.get(key);
        boolean confirmed = args.length > 1 && args[1].equalsIgnoreCase("confirm") && asked != null
                && System.currentTimeMillis() - asked < CONFIRM_MS;
        if (running) {
            Text.send(plugin, sender, "<red>A wipe of everyone is already running.");
            return true;
        }
        Set<UUID> ids = new LinkedHashSet<>();
        File[] files = new File(plugin.getDataFolder(), "players").listFiles((d, n) -> n.endsWith(".yml"));
        if (files != null) for (File file : files) {
            try { ids.add(UUID.fromString(file.getName().substring(0, file.getName().length() - 4))); }
            catch (IllegalArgumentException ignored) { }
        }
        for (Player p : Bukkit.getOnlinePlayers()) ids.add(p.getUniqueId());
        if (!confirmed) {
            pending.put(key, System.currentTimeMillis());
            Text.send(plugin, sender, "<red><bold>This wipes EVERY player (" + ids.size() + ")</bold><red>: money, tokens, pearls, shards, prestige, levels, "
                    + "enchants, tools, perks, abilities, pets, pet slots, gamepasses, armor, prestige shop, keys, potions, rings, and deletes every domain.");
            Text.send(plugin, sender, "<gray>Kept: store ranks, staff ranks, seasonal ranks, Celestial Jade. Every player and domain is backed up to <white>wipes/<gray> first.");
            Text.send(plugin, sender, "<yellow>Type <white>/" + label + " all confirm<yellow> within 30 seconds to do it.");
            return true;
        }
        pending.remove(key);
        running = true;
        List<UUID> queue = new ArrayList<>(ids);
        int total = queue.size();
        Text.send(plugin, sender, "<#5EE6B0>Wiping " + total + " players...");
        plugin.getLogger().info(sender.getName() + " started a wipe of all " + total + " players.");
        new BukkitRunnable() {
            int done, failed;
            @Override public void run() {
                for (int i = 0; i < PER_TICK && !queue.isEmpty(); i++) {
                    UUID id = queue.remove(queue.size() - 1);
                    String name = Bukkit.getOfflinePlayer(id).getName();
                    try {
                        wipe(id, name == null ? id.toString() : name);
                        done++;
                    } catch (RuntimeException e) {
                        failed++;
                        plugin.getLogger().warning("Wipe all: could not wipe " + id + ": " + e);
                    }
                }
                if (!queue.isEmpty()) return;
                cancel();
                running = false;
                String msg = "<#5EE6B0>Wiped <white>" + done + "</white> players" + (failed > 0 ? " <red>(" + failed + " failed, see console)" : "")
                        + "<gray>. Backups are in plugins/AscendingGens/wipes/.";
                if (!(sender instanceof Player p) || p.isOnline()) Text.send(plugin, sender, msg);
                plugin.getLogger().info("Wipe all finished: " + done + " wiped, " + failed + " failed.");
            }
        }.runTaskTimer(plugin, 1L, 1L);
        return true;
    }

    private static final int PER_TICK = 2;
    private boolean running;

    /** Backs up and wipes one player (online or not), deletes their island and takes them off any team. */
    private void wipe(UUID id, String name) {
        // backups first
        plugin.data().backup(id);
        Island island = plugin.islands().island(id);
        if (island != null) {
            plugin.islands().backup(island);
            plugin.islands().delete(island);
        }
        Island team = plugin.islands().islandOf(id);
        if (team != null) plugin.islands().removeMember(team, id);
        // AscendingGens: the new systems' profile (runes, Dao, essence, collections, stars, mutations, claims ...)
        if (plugin.profiles() != null) {
            plugin.profiles().backup(id);
            plugin.profiles().wipe(id);
        }
        PlayerData[] wiped = new PlayerData[1];
        plugin.data().edit(id, name, data -> {
            data.wipe(plugin.data().startingBalances(), plugin.data().startingSlots());
            plugin.store().syncPetSlot(data);
            wiped[0] = data;
        });

        Player online = Bukkit.getPlayer(id);
        if (online != null) {
            PlayerData data = plugin.data().get(id);
            if (data != null) {
                plugin.momentum().forget(id);
                plugin.abilities().forget(online);
                plugin.leveling().updateBar(online, data, true);
                plugin.tools().refresh(online);
                plugin.views().refresh(online);
                plugin.followers().refresh(online);
                plugin.armor().equip(online);
            }
            Text.send(plugin, online, "<red>Your stats were wiped by staff. <gray>Your ranks and Celestial Jade were kept. You start again with <green>◆" + com.abyssalgens.util.Format.compact(plugin.data().startingBalances().getOrDefault(com.abyssalgens.currency.Currency.MONEY, 0.0)) + "<gray>.");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (!sender.hasPermission("abyssalgens.admin")) return List.of();
        if (args.length == 1) {
            List<String> out = new ArrayList<>(Targets.onlineNames(args[0]));
            if ("all".startsWith(args[0].toLowerCase(java.util.Locale.ROOT))) out.add(0, "all");
            return out;
        }
        if (args.length == 2) return Targets.filter(List.of("confirm"), args[1]);
        return List.of();
    }
}
