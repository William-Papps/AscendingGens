package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** 16C: /tutorial [start|next|skip] */
public final class TutorialCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public TutorialCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        String sub = args.length == 0 ? "start" : args[0].toLowerCase(java.util.Locale.ROOT);
        switch (sub) {
            case "next" -> plugin.tutorial().next(player);
            case "skip", "quit", "stop" -> plugin.tutorial().skip(player);
            default -> plugin.tutorial().begin(player);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return Targets.filter(List.of("start", "next", "skip"), args[0]);
        return List.of();
    }
}
