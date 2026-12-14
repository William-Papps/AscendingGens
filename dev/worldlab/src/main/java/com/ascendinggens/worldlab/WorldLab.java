package com.ascendinggens.worldlab;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.command.RemoteConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Locale;
import java.util.Random;

/**
 * Dev-only: the world-building lab. Worlds are written offline as region files (worldforge/); this plugin only
 * unloads a world so its files can be replaced and loads it again, so the test client stays connected.
 *
 * /lab unload <world>   players in it go to the lobby; the world is unloaded WITHOUT saving
 * /lab load <world>     loads (or creates) a void world: fixed noon, clear weather, no mobs
 * /lab list
 */
public final class WorldLab extends JavaPlugin implements Listener {

    /** An empty world: only the chunks written offline hold blocks. */
    private static final class Void extends ChunkGenerator {
        @Override public boolean shouldGenerateNoise() { return false; }
        @Override public boolean shouldGenerateSurface() { return false; }
        @Override public boolean shouldGenerateCaves() { return false; }
        @Override public boolean shouldGenerateDecorations() { return false; }
        @Override public boolean shouldGenerateMobs() { return false; }
        @Override public boolean shouldGenerateStructures() { return false; }
        @Override public Location getFixedSpawnLocation(World world, Random random) {
            return new Location(world, 0.5, 101, 0.5);
        }
    }

    @Override
    public void onEnable() {
        getLogger().warning("AscendingGensWorldLab is a DEV-ONLY plugin. Never install it on a live server.");
        Bukkit.getPluginManager().registerEvents(this, this);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        e.getPlayer().setGameMode(GameMode.CREATIVE);
        e.getPlayer().setFlying(true);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof ConsoleCommandSender) && !(sender instanceof RemoteConsoleCommandSender)) {
            sender.sendMessage("lab is console/RCON only.");
            return true;
        }
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "list";
        switch (sub) {
            case "load" -> {
                if (args.length < 2) return false;
                World w = new WorldCreator(args[1]).generator(new Void()).generateStructures(false).createWorld();
                if (w == null) {
                    sender.sendMessage("could not load " + args[1]);
                    return true;
                }
                long time = args.length > 2 ? Long.parseLong(args[2]) : 6000L;
                w.setGameRule(GameRules.ADVANCE_TIME, false);
                w.setGameRule(GameRules.ADVANCE_WEATHER, false);
                w.setGameRule(GameRules.SPAWN_MOBS, false);
                w.setGameRule(GameRules.MOB_GRIEFING, false);
                w.setTime(time);
                w.setStorm(false);
                w.setThundering(false);
                w.setAutoSave(false);
                sender.sendMessage("loaded " + w.getName());
            }
            case "unload" -> {
                if (args.length < 2) return false;
                World w = Bukkit.getWorld(args[1]);
                if (w == null) {
                    sender.sendMessage("not loaded: " + args[1]);
                    return true;
                }
                World lobby = Bukkit.getWorlds().get(0);
                for (Player p : w.getPlayers()) p.teleport(lobby.getSpawnLocation().add(0.5, 30, 0.5));
                sender.sendMessage(Bukkit.unloadWorld(w, false) ? "unloaded " + args[1] : "could not unload " + args[1]);
            }
            default -> {
                StringBuilder sb = new StringBuilder("worlds:");
                for (World w : Bukkit.getWorlds()) sb.append(' ').append(w.getName());
                sender.sendMessage(sb.toString());
            }
        }
        return true;
    }
}
