package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.MilestoneCategoryMenu;
import com.abyssalgens.menu.MilestonesMenu;
import com.abyssalgens.milestone.Milestones;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** /milestones [mining|farming|fishing|prestige] */
public final class MilestoneCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public MilestoneCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        Milestones.Category category = args.length > 0 ? plugin.milestones().category(args[0]) : null;
        if (category != null) new MilestoneCategoryMenu(plugin, player, category).open();
        else new MilestonesMenu(plugin, player).open();
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length != 1) return List.of();
        List<String> ids = new ArrayList<>();
        for (Milestones.Category c : plugin.milestones().categories()) ids.add(c.id());
        return Targets.filter(ids, args[0]);
    }
}
