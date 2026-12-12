package com.ascendinggens.fx.bukkit;

import com.ascendinggens.fx.Quality;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

/**
 * /fx quality full|reduced|minimal|off   - your own animation setting (everyone)
 * /fx stats                              - framework telemetry (ascendinggens.fx.admin)
 * /fx test [world x y z [headless]]      - plays the framework test formation (ascendinggens.fx.admin)
 */
public final class FxCommand implements TabExecutor {

    private final FxDriver driver;

    public FxCommand(FxDriver driver) {
        this.driver = driver;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "quality" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "quality" -> {
                if (!(sender instanceof Player p)) {
                    sender.sendMessage("Players only.");
                    return true;
                }
                if (args.length < 2) {
                    String now = driver.isOff(p.getUniqueId()) ? "OFF" : driver.quality(p.getUniqueId()).name();
                    p.sendMessage("Technique animations: " + now + ". Use /fx quality full|reduced|minimal|off");
                    return true;
                }
                if (args[1].equalsIgnoreCase("off")) {
                    driver.setOff(p.getUniqueId(), true);
                    p.sendMessage("Technique animations: OFF (rewards are unchanged).");
                    return true;
                }
                Quality q = Quality.parse(args[1], null);
                if (q == null) {
                    p.sendMessage("Use /fx quality full|reduced|minimal|off");
                    return true;
                }
                driver.setQuality(p.getUniqueId(), q);
                p.sendMessage("Technique animations: " + q.name() + ".");
            }
            case "stats" -> {
                if (!sender.hasPermission("ascendinggens.fx.admin")) return deny(sender);
                sender.sendMessage("[fx] " + driver.stats());
            }
            case "test" -> {
                if (!sender.hasPermission("ascendinggens.fx.admin")) return deny(sender);
                Location at;
                Player owner = sender instanceof Player p ? p : null;
                if (args.length >= 5) {
                    World w = Bukkit.getWorld(args[1]);
                    if (w == null) {
                        sender.sendMessage("No world " + args[1]);
                        return true;
                    }
                    try {
                        at = new Location(w, Double.parseDouble(args[2]), Double.parseDouble(args[3]), Double.parseDouble(args[4]));
                    } catch (NumberFormatException e) {
                        sender.sendMessage("Usage: /fx test [world x y z]");
                        return true;
                    }
                } else if (owner != null) {
                    at = owner.getLocation().add(owner.getLocation().getDirection().setY(0).normalize().multiply(4));
                } else {
                    sender.sendMessage("Usage: /fx test <world> <x> <y> <z>");
                    return true;
                }
                boolean headless = args.length >= 6 && args[5].equalsIgnoreCase("headless");
                WorldFx fx = driver.play(FormationTestFx.create(), owner, at, headless);
                sender.sendMessage(fx == null
                        ? "[fx] Not played (nobody in view distance, effects off, or a budget is full)."
                        : "[fx] Playing the framework test at quality " + fx.quality() + " for " + fx.viewers().size() + " viewer(s).");
            }
            default -> sender.sendMessage("Usage: /fx quality|stats|test");
        }
        return true;
    }

    private static boolean deny(CommandSender sender) {
        sender.sendMessage("You don't have permission.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("quality", "stats", "test");
        if (args.length == 2 && args[0].equalsIgnoreCase("quality")) return List.of("full", "reduced", "minimal", "off");
        return List.of();
    }
}
