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
 * /fx technique <id> [mastery 0-3] [size] [world x y z [headless]] - previews a technique (ascendinggens.fx.admin)
 * /fx test [world x y z [headless]]      - plays the framework test formation (ascendinggens.fx.admin)
 */
public final class FxCommand implements TabExecutor {

    private final FxDriver driver;
    private final java.util.function.Supplier<com.ascendinggens.technique.Techniques> techniques;

    public FxCommand(FxDriver driver, java.util.function.Supplier<com.ascendinggens.technique.Techniques> techniques) {
        this.driver = driver;
        this.techniques = techniques;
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
            case "technique" -> {
                if (!sender.hasPermission("ascendinggens.fx.admin")) return deny(sender);
                var t = techniques.get();
                if (t == null || args.length < 2) {
                    sender.sendMessage("Usage: /fx technique <" + (t == null ? "id" : String.join("|", t.ids())) + "> [mastery 0-3] [size] [world x y z [headless]]");
                    return true;
                }
                int mastery = 0;
                double size = 3;
                try {
                    if (args.length >= 3) mastery = Integer.parseInt(args[2]);
                    if (args.length >= 4) size = Double.parseDouble(args[3]);
                } catch (NumberFormatException e) {
                    sender.sendMessage("mastery and size must be numbers");
                    return true;
                }
                Player owner = sender instanceof Player p ? p : null;
                Location at;
                if (args.length >= 8) {
                    World w = Bukkit.getWorld(args[4]);
                    if (w == null) { sender.sendMessage("No world " + args[4]); return true; }
                    try {
                        at = new Location(w, Double.parseDouble(args[5]), Double.parseDouble(args[6]), Double.parseDouble(args[7]));
                    } catch (NumberFormatException e) { sender.sendMessage("Bad coordinates"); return true; }
                } else if (owner != null) {
                    var b = owner.getTargetBlockExact(8);
                    at = b != null ? b.getLocation().add(0.5, 0.5, 0.5)
                            : owner.getLocation().add(owner.getLocation().getDirection().setY(0).normalize().multiply(4));
                } else {
                    sender.sendMessage("From the console give a location: /fx technique <id> <mastery> <size> <world> <x> <y> <z> headless");
                    return true;
                }
                boolean headless = args.length >= 9 && args[8].equalsIgnoreCase("headless");
                WorldFx fx = t.preview(owner, args[1].toLowerCase(Locale.ROOT), mastery, at, size, headless);
                sender.sendMessage(fx == null ? "[fx] Not played (unknown technique, nobody in range, or a budget is full)."
                        : "[fx] " + args[1] + " (mastery " + mastery + ") at quality " + fx.quality() + " for " + fx.viewers().size() + " viewer(s).");
            }
            default -> sender.sendMessage("Usage: /fx quality|stats|test|technique");
        }
        return true;
    }

    private static boolean deny(CommandSender sender) {
        sender.sendMessage("You don't have permission.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("quality", "stats", "test", "technique");
        if (args.length == 2 && args[0].equalsIgnoreCase("technique") && techniques.get() != null) return List.copyOf(techniques.get().ids());
        if (args.length == 2 && args[0].equalsIgnoreCase("quality")) return List.of("full", "reduced", "minimal", "off");
        return List.of();
    }
}
