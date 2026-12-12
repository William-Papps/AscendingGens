package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Every 60 seconds, each player gets one chat line with the Money, Tokens and Pearls they earned.
 * Hovering over it lists every enchant that procced and how many times.
 */
public final class EarningsSummary {

    private static final long PERIOD = 20L * 60;

    private static final class Tally {
        final Map<Reward, Double> earned = new EnumMap<>(Reward.class);
        final Map<String, Integer> procs = new LinkedHashMap<>();
        long actions;
    }

    private final AbyssalGens plugin;
    private final Map<UUID, Tally> tallies = new HashMap<>();
    private BukkitTask task;

    public EarningsSummary(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::flush, PERIOD, PERIOD);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        tallies.clear();
    }

    /** Called by the RewardEngine for every reward. */
    public void record(Player player, Map<Reward, Double> gained, List<String> procs) {
        Tally t = tallies.computeIfAbsent(player.getUniqueId(), id -> new Tally());
        for (Reward r : new Reward[]{Reward.MONEY, Reward.TOKENS, Reward.PEARLS}) {
            Double v = gained.get(r);
            if (v != null) t.earned.merge(r, v, Double::sum);
        }
        for (String p : procs) t.procs.merge(p, 1, Integer::sum);
        t.actions++;
    }

    private void flush() {
        Map<UUID, Tally> done = new HashMap<>(tallies);
        tallies.clear();
        for (Map.Entry<UUID, Tally> entry : done.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !Notify.on(plugin, player, Toggle.SUMMARY)) continue;
            Tally t = entry.getValue();
            if (t.earned.isEmpty() && t.procs.isEmpty()) continue;
            player.sendMessage(line(t));
        }
    }

    private Component line(Tally t) {
        StringBuilder text = new StringBuilder("<gradient:#5EE6B0:#C77DFF><bold>⏱ Last 60s</bold></gradient> <dark_gray>»");
        for (Reward r : new Reward[]{Reward.MONEY, Reward.TOKENS, Reward.PEARLS}) {
            double v = t.earned.getOrDefault(r, 0.0);
            text.append(" ").append(r.tag()).append(r.symbol()).append(Format.compact(v));
        }
        int total = t.procs.values().stream().mapToInt(Integer::intValue).sum();
        text.append(" <dark_gray>| <#B388FF>").append(total).append(" proc").append(total == 1 ? "" : "s")
                .append(" <dark_gray><italic>(hover)");

        List<String> hover = new ArrayList<>();
        hover.add("<gradient:#5EE6B0:#C77DFF><bold>Last 60 seconds</bold></gradient>");
        hover.add("");
        for (Reward r : new Reward[]{Reward.MONEY, Reward.TOKENS, Reward.PEARLS}) {
            hover.add("<gray>" + r.displayName() + ": " + r.tag() + r.symbol() + Format.compact(t.earned.getOrDefault(r, 0.0)));
        }
        hover.add("<gray>Actions: <white>" + Format.full(t.actions));
        hover.add("");
        if (t.procs.isEmpty()) {
            hover.add("<dark_gray>No enchants procced.");
        } else {
            hover.add("<#B388FF><bold>Enchants procced");
            t.procs.entrySet().stream()
                    .sorted((a, b) -> b.getValue() - a.getValue())
                    .forEach(e -> hover.add("<dark_gray>• <white>" + e.getKey() + " <gray>x" + Format.full(e.getValue())));
        }
        hover.add("");
        hover.add("<dark_gray>Turn this off in /toggles");
        Component hoverText = Text.parse(String.join("<newline>", hover));
        return Text.parse(text.toString()).hoverEvent(HoverEvent.showText(hoverText));
    }
}
