package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.staff.Reports;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.List;

/** Phase 33C: /report <player> <reason>. Staff see it in /staff -> Reports and get a clickable alert. */
public final class ReportCommand implements TabExecutor, Listener {

    private final AbyssalGens plugin;

    public ReportCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        if (args.length < 2) {
            Text.send(plugin, player, "<red>Usage: /report <player> <reason>  <gray>e.g. /report Steve spamming in chat");
            return true;
        }
        OfflinePlayer target = Targets.find(args[0]);
        if (target == null) {
            Text.send(plugin, player, "<red><name> has never joined.", Text.ph("name", args[0]));
            return true;
        }
        if (target.getUniqueId().equals(player.getUniqueId())) {
            Text.send(plugin, player, "<red>You can't report yourself.");
            return true;
        }
        Reports reports = plugin.reports();
        long wait = reports.cooldownLeft(player.getUniqueId());
        if (wait > 0) {
            Text.send(plugin, player, "<red>Please wait <white>" + wait + "s<red> before reporting again.");
            return true;
        }
        String name = Targets.nameOf(target, args[0]);
        if (reports.openBy(player.getUniqueId(), target.getUniqueId()) != null) {
            Text.send(plugin, player, "<gray>You already have an open report on <white><name><gray>. Staff will look at it.", Text.ph("name", name));
            return true;
        }
        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        if (reason.length() > 200) reason = reason.substring(0, 200);
        Reports.Report r = reports.create(player.getUniqueId(), player.getName(), target.getUniqueId(), name, reason);
        Text.send(plugin, player, "<green>Thanks! Your report on <white><name><green> was sent to staff. <dark_gray>(#" + r.id + ")",
                Text.ph("name", name));

        var msg = Text.parse("<hover:show_text:'<gray>Click to open the report'><click:run_command:'/staff report " + r.id + "'>"
                        + "<#FF5252>⚑ REPORT <dark_gray>» <white><reporter> <gray>reported <white><target> <dark_gray>· <gray><reason> "
                        + "<dark_gray>(#" + r.id + ", " + reports.openCount() + " open)</click></hover>",
                Placeholder.unparsed("reporter", player.getName()), Placeholder.unparsed("target", name), Placeholder.unparsed("reason", reason));
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (plugin.staffTools().can(p, "reports")) {
                p.sendMessage(msg);
                p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 0.6f, 1.2f);
            }
        }
        Bukkit.getConsoleSender().sendMessage(msg);
        return true;
    }

    /** Staff who join see how many reports are waiting. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || !plugin.staffTools().can(p, "reports")) return;
            int open = plugin.reports().openCount();
            if (open > 0) Text.send(plugin, p, "<hover:show_text:'<gray>Click to open the queue'><click:run_command:'/staff reports'>"
                    + "<#FF5252>⚑ <white>" + open + "<gray> open report" + (open == 1 ? "" : "s") + ". <#5EE6B0><u>/staff reports</u></click></hover>");
        }, 60L);
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return args.length == 1 ? Targets.onlineNames(args[0]) : List.of();
    }
}
