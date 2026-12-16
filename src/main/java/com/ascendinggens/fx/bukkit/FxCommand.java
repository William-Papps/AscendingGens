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
import java.util.UUID;

/**
 * Every player's own animation settings (they change only what that player is sent, never a reward):
 * <pre>
 * /fx                                                 - your settings
 * /fx quality cinematic|standard|minimal|off          - your own techniques and everybody else's at once
 * /fx own     cinematic|standard|minimal|off|default  - your own techniques
 * /fx others  cinematic|standard|minimal|off|default  - other players' techniques
 * /fx flash   on|off                                  - bright flashes (off = reduced flash)
 * /fx volume  0-100                                   - technique sounds (0 mutes them)
 * </pre>
 * Admin (ascendinggens.fx.admin): /fx stats, /fx test [world x y z [headless]].
 */
public final class FxCommand implements TabExecutor {

    private static final List<String> LEVELS = List.of("cinematic", "standard", "minimal", "off");
    private static final String USAGE = "Use /fx quality|own|others <cinematic|standard|minimal|off>, /fx flash <on|off>, /fx volume <0-100>, /fx breakthrough <full|short|off>";

    private final FxDriver driver;

    public FxCommand(FxDriver driver) {
        this.driver = driver;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "show" : args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "show", "settings" -> {
                if (!(sender instanceof Player p)) return playersOnly(sender);
                show(p);
            }
            case "quality", "own", "others" -> {
                if (!(sender instanceof Player p)) return playersOnly(sender);
                if (args.length < 2) {
                    show(p);
                    return true;
                }
                UUID id = p.getUniqueId();
                FxPrefs prefs = driver.prefs(id);
                String v = args[1].toLowerCase(Locale.ROOT);
                boolean off = v.equals("off"), dflt = v.equals("default");
                Quality q = off || dflt ? null : Quality.parse(v, null);
                if (!off && !dflt && q == null || dflt && sub.equals("quality")) {
                    p.sendMessage(USAGE);
                    return true;
                }
                if (!sub.equals("others")) {
                    prefs.own = q;
                    prefs.ownOff = off;
                }
                if (!sub.equals("own")) {
                    prefs.others = q;
                    prefs.othersOff = off;
                }
                driver.prefsChanged(id);
                show(p);
            }
            case "flash" -> {
                if (!(sender instanceof Player p)) return playersOnly(sender);
                if (args.length < 2 || !(args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("off"))) {
                    p.sendMessage("Use /fx flash on|off (off: no screen flashes and no flash sprites)");
                    return true;
                }
                driver.prefs(p.getUniqueId()).reduceFlash = args[1].equalsIgnoreCase("off");
                driver.prefsChanged(p.getUniqueId());
                show(p);
            }
            case "breakthrough" -> {
                if (!(sender instanceof Player p)) return playersOnly(sender);
                for (FxPrefs.Ceremony c : FxPrefs.Ceremony.values()) {
                    if (args.length < 2 || !args[1].equalsIgnoreCase(c.name())) continue;
                    driver.prefs(p.getUniqueId()).ceremony = c;
                    driver.prefsChanged(p.getUniqueId());
                    show(p);
                    return true;
                }
                p.sendMessage("Use /fx breakthrough full|short|off (your own realm breakthroughs)");
            }
            case "volume" -> {
                if (!(sender instanceof Player p)) return playersOnly(sender);
                int percent;
                try {
                    percent = Integer.parseInt(args.length < 2 ? "" : args[1].replace("%", ""));
                } catch (NumberFormatException e) {
                    p.sendMessage("Use /fx volume 0-100 (0 mutes technique sounds)");
                    return true;
                }
                driver.prefs(p.getUniqueId()).volume = Math.max(0, Math.min(100, percent)) / 100f;
                driver.prefsChanged(p.getUniqueId());
                show(p);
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
            default -> sender.sendMessage(USAGE);
        }
        return true;
    }

    private void show(Player p) {
        FxPrefs s = driver.prefs(p.getUniqueId());
        p.sendMessage("Technique animations (rewards never depend on these):");
        p.sendMessage("  Your own: " + level(s.own, s.ownOff) + "   Other players': " + level(s.others, s.othersOff));
        p.sendMessage("  Flashes: " + (s.reduceFlash ? "reduced" : "on") + "   Sound: " + Math.round(s.volume * 100) + "%   Breakthroughs: " + s.ceremony.name().toLowerCase(Locale.ROOT));
        p.sendMessage("  " + USAGE);
    }

    private String level(Quality q, boolean off) {
        if (off) return "Off";
        return q == null ? driver.defaultQuality().label() + " (default)" : q.label();
    }

    private static boolean playersOnly(CommandSender sender) {
        sender.sendMessage("Players only.");
        return true;
    }

    private static boolean deny(CommandSender sender) {
        sender.sendMessage("You don't have permission.");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return sender.hasPermission("ascendinggens.fx.admin")
                    ? List.of("quality", "own", "others", "flash", "volume", "breakthrough", "stats", "test")
                    : List.of("quality", "own", "others", "flash", "volume", "breakthrough");
        }
        if (args.length == 2) {
            switch (args[0].toLowerCase(Locale.ROOT)) {
                case "quality": return LEVELS;
                case "own", "others": return List.of("cinematic", "standard", "minimal", "off", "default");
                case "flash": return List.of("on", "off");
                case "breakthrough": return List.of("full", "short", "off");
                case "volume": return List.of("100", "50", "0");
                default: return List.of();
            }
        }
        return List.of();
    }
}
