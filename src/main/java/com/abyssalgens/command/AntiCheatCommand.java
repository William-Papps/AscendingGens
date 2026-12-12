package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.anticheat.AntiCheat;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Phase 14C (staff Mod and up):
 *   /ac alerts           turn your alerts on / off
 *   /ac info <player>    their violation levels
 *   /ac reset <player>   clear their violations
 *   /ac top              online players with the highest violations
 */
public final class AntiCheatCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public AntiCheatCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        AntiCheat ac = plugin.antiCheat();
        if (sender instanceof Player p && !ac.isStaff(p)) {
            Text.send(plugin, sender, "<red>You can't use that. <gray>Needs the <white>abyssalgens.anticheat.alerts<gray> permission.");
            return true;
        }
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "alerts", "notify" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(plugin, sender, "<gray>The console always gets alerts.");
                    return true;
                }
                boolean on = ac.toggleAlerts(p);
                Text.send(plugin, sender, on ? "<green>Anti-cheat alerts ON." : "<red>Anti-cheat alerts OFF. <gray>(/" + label + " alerts to turn them back on)");
            }
            case "info", "check" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    Text.send(plugin, sender, "<red>Usage: /" + label + " info <online player>");
                    return true;
                }
                Map<AntiCheat.Check, Double> vl = ac.violations(target);
                Text.send(plugin, sender, "<gray>Violations of <white>" + target.getName() + "<gray>:");
                boolean any = false;
                for (AntiCheat.Check c : AntiCheat.Check.values()) {
                    double v = vl.getOrDefault(c, 0.0);
                    if (v < 0.05) continue;
                    any = true;
                    Text.send(plugin, sender, " <dark_gray>• <white>" + c.display() + " <gray>VL <#FF5C5C>" + Format.full(Math.round(v * 10) / 10.0));
                }
                if (!any) Text.send(plugin, sender, " <green>Clean.");
                Text.send(plugin, sender, "<dark_gray>Ping " + target.getPing() + "ms · full history in plugins/AscendingGens/anticheat.log");
            }
            case "reset" -> {
                Player target = args.length > 1 ? Bukkit.getPlayerExact(args[1]) : null;
                if (target == null) {
                    Text.send(plugin, sender, "<red>Usage: /" + label + " reset <online player>");
                    return true;
                }
                ac.reset(target);
                Text.send(plugin, sender, "<gray>Cleared the violations of <white>" + target.getName() + "<gray>.");
            }
            case "top" -> {
                Text.send(plugin, sender, "<gray>Highest violations online:");
                Bukkit.getOnlinePlayers().stream()
                        .map(p -> Map.entry(p.getName(), ac.violations(p).values().stream().mapToDouble(Double::doubleValue).sum()))
                        .filter(e -> e.getValue() >= 0.5)
                        .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                        .limit(10)
                        .forEach(e -> Text.send(plugin, sender, " <dark_gray>• <white>" + e.getKey() + " <gray>total VL <#FF5C5C>" + Format.full(Math.round(e.getValue()))));
            }
            default -> {
                Text.send(plugin, sender, "<gray>/" + label + " alerts <dark_gray>- turn your alerts on / off");
                Text.send(plugin, sender, "<gray>/" + label + " info <player> <dark_gray>- their violation levels");
                Text.send(plugin, sender, "<gray>/" + label + " reset <player> <dark_gray>- clear their violations");
                Text.send(plugin, sender, "<gray>/" + label + " top <dark_gray>- most suspicious players online");
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) return Targets.filter(List.of("alerts", "info", "reset", "top"), args[0]);
        if (args.length == 2 && !args[0].equalsIgnoreCase("alerts")) return Targets.onlineNames(args[1]);
        return List.of();
    }
}
