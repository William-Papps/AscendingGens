package com.abyssalgens.util;

import com.abyssalgens.AbyssalGens;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * 20A: asks a player to type something in chat (closing their menu first). Their next chat line goes to the
 * callback on the main thread instead of into chat. "cancel" (or waiting 60 seconds) gives up.
 */
public final class ChatPrompt implements Listener {

    private static final long TIMEOUT_MS = 60_000;
    private static final Map<UUID, Pending> WAITING = new ConcurrentHashMap<>();

    private record Pending(Consumer<String> answer, Runnable cancelled, long until) {}

    private final AbyssalGens plugin;

    public ChatPrompt(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** Asks the question; answer gets the typed text, cancelled runs on "cancel" (both on the main thread). */
    public static void ask(AbyssalGens plugin, Player player, String question, Consumer<String> answer, Runnable cancelled) {
        WAITING.put(player.getUniqueId(), new Pending(answer, cancelled, System.currentTimeMillis() + TIMEOUT_MS));
        player.closeInventory();
        Text.send(plugin, player, question);
        Text.send(plugin, player, "<gray>Type it in chat, or type <red>cancel<gray>. <dark_gray>(60 seconds)");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        Pending pending = WAITING.remove(player.getUniqueId());
        if (pending == null) return;
        if (System.currentTimeMillis() > pending.until()) return; // too late: it's a normal chat message
        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) return;
            if (text.equalsIgnoreCase("cancel")) {
                Text.send(plugin, player, "<gray>Cancelled.");
                if (pending.cancelled() != null) pending.cancelled().run();
                return;
            }
            pending.answer().accept(text);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        WAITING.remove(event.getPlayer().getUniqueId());
    }
}
