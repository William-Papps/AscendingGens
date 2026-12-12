package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.VaultMenu;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/** 23A: /pv [number] (aliases pvs, vault, vaults). Admins: /pv <number> <player> opens someone else's vault. */
public final class VaultCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public VaultCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        if (args.length == 0) {
            new VaultMenu(plugin, player).open();
            return true;
        }
        int n;
        try {
            n = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            Text.send(plugin, player, "<red>Usage: /" + label + " [1-10]");
            return true;
        }
        if (n < 1 || n > com.abyssalgens.vault.PlayerVaults.MAX_VAULTS) {
            Text.send(plugin, player, "<red>Vaults go from 1 to " + com.abyssalgens.vault.PlayerVaults.MAX_VAULTS + ".");
            return true;
        }
        if (args.length > 1) {
            if (!plugin.store().isAdmin(player)) {
                Text.send(plugin, player, "<red>Only admins can open other players' vaults.");
                return true;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[1]);
            if (target == null) {
                Text.send(plugin, player, "<red>No player called " + args[1] + " has played here.");
                return true;
            }
            plugin.vaults().open(player, target.getUniqueId(), target.getName() == null ? args[1] : target.getName(), n);
            return true;
        }
        int allowed = plugin.vaults().allowed(player, plugin.data().get(player.getUniqueId()));
        if (n > allowed) {
            Text.send(plugin, player, "<red>You have " + allowed + " vault" + (allowed == 1 ? "" : "s")
                    + ". <gray>Better ranks open more: <white>/store<gray>, or see <white>/pv<gray>.");
            return true;
        }
        plugin.vaults().open(player, player.getUniqueId(), player.getName(), n);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) {
            List<String> out = new ArrayList<>();
            for (int i = 1; i <= com.abyssalgens.vault.PlayerVaults.MAX_VAULTS; i++) out.add(String.valueOf(i));
            return Targets.filter(out, args[0]);
        }
        if (args.length == 2 && plugin.store().isAdmin(sender)) return null; // player names
        return List.of();
    }
}
