package com.abyssalgens.world;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.gameplay.Region;
import com.abyssalgens.util.Teleports;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.List;
import java.util.Locale;

/**
 * Phase 14B: warps (config.yml "warps.<id>") for /warps, /warp, /mine, /farm and /lake, and the
 * pads at spawn ("warp-pads.<id>") that send you to the Mine / Farm when you step on them.
 * /abyss buildspawn sets them all; /abyss setwarp <id> moves one to where you stand.
 */
public final class Warps implements Listener {

    public static final List<String> IDS = List.of("spawn", "mine", "farm", "lake", "afkmine", "afkfarm", "case");

    private final AbyssalGens plugin;

    public Warps(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public static String display(String id) {
        return switch (id) {
            case "spawn" -> "Spawn";
            case "mine" -> "The Mine";
            case "farm" -> "The Farm";
            case "lake" -> "The Lake";
            case "afkmine" -> "AFK Mining";
            case "afkfarm" -> "AFK Farming";
            case "case" -> "the Christmas Case";
            default -> id;
        };
    }

    /** "pond" -> "lake" etc. Returns null for an unknown warp. */
    public static String normalize(String name) {
        String id = name.toLowerCase(Locale.ROOT);
        return switch (id) {
            case "pond", "fish", "fishing" -> "lake";
            case "mines", "mining" -> "mine";
            case "farms", "farming" -> "farm";
            case "hub" -> "spawn";
            case "christmas", "christmascase", "cosmetics", "cosmetic", "cases" -> "case";
            case "afkmining", "afk-mine", "afkmines" -> "afkmine";
            case "afkfarming", "afk-farm", "afkfarms" -> "afkfarm";
            default -> IDS.contains(id) ? id : null;
        };
    }

    private World spawnWorld() {
        return Bukkit.getWorld(plugin.getConfig().getString("spawn-world.name", "spawn"));
    }

    /** Where the warp goes: the saved spot, or (before /abyss buildspawn) the middle of the area. */
    public Location get(String id) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("warps." + id);
        if (s != null) {
            World w = Bukkit.getWorld(s.getString("world", plugin.getConfig().getString("spawn-world.name", "spawn")));
            if (w != null) {
                return new Location(w, s.getDouble("x"), s.getDouble("y"), s.getDouble("z"),
                        (float) s.getDouble("yaw"), (float) s.getDouble("pitch"));
            }
        }
        World spawn = spawnWorld();
        if (spawn == null) return null;
        if (id.equals("spawn")) return spawn.getSpawnLocation().add(0.5, 0, 0.5);
        if (id.startsWith("afk")) return null; // set by /abyss buildspawn or /abyss buildafk
        Region r = plugin.gameplay().region(id.equals("lake") ? "pond" : id);
        World w = r == null ? null : Bukkit.getWorld(plugin.gameplay().world);
        if (r == null || w == null) return null;
        int x = (r.minX() + r.maxX()) / 2, z = (r.minZ() + r.maxZ()) / 2;
        return new Location(w, x + 0.5, w.getHighestBlockYAt(x, z) + 1, z + 0.5);
    }

    public void set(String id, Location at) {
        String base = "warps." + id;
        plugin.getConfig().set(base + ".world", at.getWorld().getName());
        plugin.getConfig().set(base + ".x", at.getX());
        plugin.getConfig().set(base + ".y", at.getY());
        plugin.getConfig().set(base + ".z", at.getZ());
        plugin.getConfig().set(base + ".yaw", (double) at.getYaw());
        plugin.getConfig().set(base + ".pitch", (double) at.getPitch());
        plugin.saveConfig();
    }

    public void setPad(String id, int x, int y, int z) {
        plugin.getConfig().set("warp-pads." + id + ".x", x);
        plugin.getConfig().set("warp-pads." + id + ".y", y);
        plugin.getConfig().set("warp-pads." + id + ".z", z);
        plugin.saveConfig();
        padsFrom = null; // re-read the pads
    }

    /** Teleports the player to a warp. */
    public void warp(Player player, String id) {
        Location to = get(id);
        if (to == null) {
            Text.send(plugin, player, "<red>" + display(id) + " isn't set up yet. <gray>(Admins: /abyss buildspawn or /abyss setwarp " + id + ")");
            return;
        }
        player.setFallDistance(0);
        player.playSound(player.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.5f, 1.3f);
        Teleports.send(plugin, player, to);
        Text.send(plugin, player, "<gray>Warped to <#00E5FF>" + display(id) + "<gray>.");
    }

    /** The warp closest to this spot (used when someone falls into the void). */
    public Location nearest(Location from) {
        Location best = null;
        double bestDist = Double.MAX_VALUE;
        for (String id : IDS) {
            Location l = get(id);
            if (l == null || !l.getWorld().equals(from.getWorld())) continue;
            double d = l.distanceSquared(from.clone().set(from.getX(), l.getY(), from.getZ()));
            if (d < bestDist) {
                bestDist = d;
                best = l;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ pads

    private record Pad(String id, int x, int y, int z) {}

    /** The pads, read from config.yml once (again after a reload or setPad), not on every step. */
    private List<Pad> pads = List.of();
    private String padWorld = "spawn";
    private Object padsFrom;

    private List<Pad> pads() {
        var config = plugin.getConfig();
        if (padsFrom != config) {
            padsFrom = config;
            padWorld = config.getString("spawn-world.name", "spawn");
            List<Pad> list = new java.util.ArrayList<>();
            ConfigurationSection section = config.getConfigurationSection("warp-pads");
            if (section != null) {
                for (String id : section.getKeys(false)) {
                    ConfigurationSection p = section.getConfigurationSection(id);
                    if (p != null) list.add(new Pad(id, p.getInt("x"), p.getInt("y"), p.getInt("z")));
                }
            }
            pads = List.copyOf(list);
        }
        return pads;
    }

    private String padAt(Location loc) {
        List<Pad> list = pads();
        if (list.isEmpty() || !loc.getWorld().getName().equals(padWorld)) return null;
        int bx = loc.getBlockX(), by = loc.getBlockY(), bz = loc.getBlockZ();
        for (Pad p : list) {
            if (Math.abs(bx - p.x()) <= 1 && Math.abs(bz - p.z()) <= 1 && by >= p.y() && by <= p.y() + 2) return p.id();
        }
        return null;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo(), from = event.getFrom();
        if (to.getBlockX() == from.getBlockX() && to.getBlockY() == from.getBlockY() && to.getBlockZ() == from.getBlockZ()) return;
        String pad = padAt(to);
        if (pad == null || pad.equals(padAt(from))) return; // only when stepping onto the pad
        warp(event.getPlayer(), pad);
    }
}
