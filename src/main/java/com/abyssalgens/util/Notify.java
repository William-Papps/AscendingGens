package com.abyssalgens.util;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** Messages that players can switch off in /toggles. */
public final class Notify {

    private Notify() {}

    /** True if the player has this toggle on (or isn't loaded yet). */
    public static boolean on(AbyssalGens plugin, Player player, Toggle toggle) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        return data == null || data.on(toggle);
    }

    /** Sends to every online player who has the toggle on, and to the console. */
    public static void broadcast(AbyssalGens plugin, Toggle toggle, Component message) {
        for (Player p : Bukkit.getOnlinePlayers()) if (on(plugin, p, toggle)) p.sendMessage(message);
        Bukkit.getConsoleSender().sendMessage(message);
    }
}
