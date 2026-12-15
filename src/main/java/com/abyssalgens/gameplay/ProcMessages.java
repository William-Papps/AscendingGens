package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 19C: a chat line when your enchants proc, showing what each one gave you, e.g.
 * "✦ Procs » ☄ Token Blast +1.2M ⛃ | ✸ Golden Harvest x3 +540K $ | ⚿ Key Finder +1 Rare Key".
 * <p>
 * Procs are gathered for a moment and sent as one line, at most one line a second per player, so fast mining,
 * AFK pads and Psycho Clones never flood chat (repeats show as "x2", amounts added up). Hovering lists every
 * enchant in full. Off with the bell in the enchant menu or in /toggles; single enchants can be turned off in
 * their upgrade page.
 */
public final class ProcMessages {

    /** At most one line per player this often (ticks). */
    private static final int GAP = 20;
    /** Enchants shown on the line itself; the rest are in the hover. */
    private static final int ON_LINE = 6;

    /** One enchant's procs since the last line. */
    private static final class Entry {
        final Enchant enchant;
        int count;
        final Map<Reward, Double> amounts = new EnumMap<>(Reward.class);
        String note;

        Entry(Enchant enchant) { this.enchant = enchant; }
    }

    private static final class Buffer {
        final Map<String, Entry> entries = new LinkedHashMap<>();
        int lastSent = Integer.MIN_VALUE / 2;
        boolean scheduled;
    }

    private final AbyssalGens plugin;
    private final Map<UUID, Buffer> buffers = new HashMap<>();

    public ProcMessages(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** Does this player want a message for this enchant? */
    public boolean wants(PlayerData data, Enchant e) {
        return plugin.gameplay().procMessages && data.on(Toggle.PROC_MESSAGES) && !data.procMuted(e.id());
    }

    /** Adds one proc: what it paid (any rewards) and/or a note ("x3", "+1 Rare Key"). */
    public void add(Player player, Enchant e, Map<Reward, Double> amounts, String note) {
        Buffer b = buffers.computeIfAbsent(player.getUniqueId(), id -> new Buffer());
        Entry entry = b.entries.computeIfAbsent(e.id(), id -> new Entry(e));
        entry.count++;
        for (Map.Entry<Reward, Double> a : amounts.entrySet()) entry.amounts.merge(a.getKey(), a.getValue(), Double::sum);
        if (note != null) entry.note = note;
        if (b.scheduled) return;
        b.scheduled = true;
        int now = Bukkit.getCurrentTick();
        long wait = Math.max(2, b.lastSent + GAP - now); // a couple of ticks so one action's procs share a line
        Bukkit.getScheduler().runTaskLater(plugin, () -> flush(player.getUniqueId()), wait);
    }

    private void flush(UUID id) {
        Buffer b = buffers.get(id);
        if (b == null) return;
        b.scheduled = false;
        Player player = Bukkit.getPlayer(id);
        if (player == null || b.entries.isEmpty()) {
            buffers.remove(id);
            return;
        }
        List<Entry> list = new ArrayList<>(b.entries.values());
        b.entries.clear();
        b.lastSent = Bukkit.getCurrentTick();

        StringBuilder line = new StringBuilder("<gradient:#7DF0C4:#B388FF><bold>✦ Procs</bold></gradient> <dark_gray>»");
        for (int i = 0; i < list.size() && i < ON_LINE; i++) {
            line.append(i == 0 ? " " : " <dark_gray>| ").append(describe(list.get(i), false));
        }
        if (list.size() > ON_LINE) line.append(" <dark_gray>| <gray>+").append(list.size() - ON_LINE).append(" more <dark_gray><italic>(hover)");

        List<String> hover = new ArrayList<>();
        hover.add("<gradient:#7DF0C4:#B388FF><bold>Enchant procs</bold></gradient>");
        hover.add("");
        for (Entry e : list) hover.add(describe(e, true));
        hover.add("");
        hover.add("<dark_gray>Turn these off with the bell in the");
        hover.add("<dark_gray>enchant menu, or in /toggles. Turn one");
        hover.add("<dark_gray>enchant off: right-click it, then its bell.");
        // 28A: the amounts change every line, so these skip the parse cache (they'd only push fixed text out of it)
        player.sendMessage(Text.parseFresh(line.toString())
                .hoverEvent(HoverEvent.showText(Text.parseFresh(String.join("<newline>", hover)))));
    }

    private static String describe(Entry e, boolean full) {
        String color = com.abyssalgens.enchant.EnchantSymbols.color(e.enchant);
        StringBuilder s = new StringBuilder();
        s.append(e.enchant.mark()).append(" <").append(color).append(">").append(e.enchant.name()).append("</").append(color).append(">");
        if (e.count > 1) s.append(" <gray>x").append(e.count);
        if (e.note != null) s.append(" ").append(e.note);
        for (Map.Entry<Reward, Double> a : e.amounts.entrySet()) {
            if (a.getValue() <= 0) continue;
            Reward r = a.getKey();
            s.append(" ").append(r.tag()).append("+").append(Format.compact(a.getValue())).append(" ").append(r.symbol());
            if (full) s.append(" ").append(r.displayName());
        }
        return s.toString();
    }
}
