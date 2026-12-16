package com.ascendinggens.hud;

import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The line above the hotbar while you earn: for everything you got in the last minute, what you have and what you
 * make per minute, e.g. "1.2M Qi (+340K/min) | 12 Shards (+3/min) | 4.5K Insight (+900/min)".
 * <p>
 * Built straight from components: it is sent many times a second per player.
 */
public final class EarnBar {

    private static final Component SEPARATOR = Component.text(" | ", NamedTextColor.DARK_GRAY);

    private final Map<UUID, EarnRates> rates = new HashMap<>();

    public void record(UUID player, Map<Reward, Double> gained) {
        rates.computeIfAbsent(player, id -> new EarnRates()).add(now(), gained);
    }

    public void forget(UUID player) {
        rates.remove(player);
    }

    /** The currency segments, empty when nothing was earned in the last minute. */
    public Component line(UUID player, PlayerData data) {
        EarnRates earned = rates.get(player);
        TextComponent.Builder line = Component.text();
        if (earned == null) return line.build();
        long second = now();
        boolean first = true;
        for (Reward r : Reward.values()) {
            double perMinute = earned.perMinute(r, second);
            if (perMinute <= 0) continue;
            double have = r.currency() == null ? data.xp() : data.get(r.currency());
            if (!first) line.append(SEPARATOR);
            first = false;
            line.append(Component.text(Format.compact(have) + " " + label(r), color(r)));
            line.append(Component.text(" (+" + Format.compact(perMinute) + "/min)", NamedTextColor.GRAY));
        }
        return line.build();
    }

    /** One word each, so the whole line fits above the hotbar. */
    private static String label(Reward r) {
        return switch (r) {
            case MONEY -> "Stones";
            case TOKENS -> "Qi";
            case PEARLS -> "Pearls";
            case SHARDS -> "Shards";
            case CREDITS -> "Jade";
            case XP -> "Insight";
        };
    }

    private static TextColor color(Reward r) {
        Currency c = r.currency();
        TextColor color = c == null ? TextColor.color(0xB388FF) : TextColor.fromHexString(c.hex());
        return color == null ? NamedTextColor.WHITE : color;
    }

    private static long now() {
        return System.currentTimeMillis() / 1000;
    }
}
