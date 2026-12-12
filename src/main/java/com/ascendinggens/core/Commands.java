package com.ascendinggens.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.Consumer;

/** Small command helpers for AscendingGens systems. */
public final class Commands {
    private Commands() {}

    /** A command that runs {@code open} for the player who typed it (menus). */
    public static TabExecutor forPlayer(Consumer<Player> open) {
        return new TabExecutor() {
            @Override public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
                if (s instanceof Player p) open.accept(p);
                return true;
            }
            @Override public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) { return List.of(); }
        };
    }
}
