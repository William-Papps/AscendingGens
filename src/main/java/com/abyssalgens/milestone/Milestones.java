package com.abyssalgens.milestone;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.crate.Crates;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToLongFunction;

/**
 * Mining / Farming / Fishing / Prestige milestones. 30C: the goals and rewards come from milestones.yml
 * (20 Mining, 20 Farming, 20 Fishing, 40 Prestige). Each milestone gives one or more prizes in the crates.yml
 * format: Credits on 8 per track, the rest boosters, Perk Tickets, Shards, Gen Slots, Ring Boxes and keys.
 * Claims are stored under "v2_<track>" (the old 40-step tracks used "<track>"), and are kept on /wipe.
 */
public final class Milestones {

    /** The claim namespace of the 30C tracks. */
    private static final String CLAIM_PREFIX = "v2_";
    /** Bitmask of claims: at most 64 milestones per track. */
    public static final int MAX_PER_TRACK = 63;

    public record Milestone(long goal, List<Crates.Prize> rewards) {}

    public record Category(String id, String name, String color, Material icon, String unit,
                           ToLongFunction<PlayerData> stat, List<Milestone> milestones) {
        public int size() { return milestones.size(); }
        public long goal(int index) { return milestones.get(index).goal(); }
        public String claimKey() { return CLAIM_PREFIX + id; }
    }

    private record Base(String id, String name, String color, Material icon, String unit, ToLongFunction<PlayerData> stat) {}

    private static final List<Base> BASES = List.of(
            new Base("mining", "Mining", "#00E5FF", Material.DIAMOND_PICKAXE, "blocks mined", PlayerData::blocksMined),
            new Base("farming", "Farming", "#3DDC84", Material.DIAMOND_HOE, "crops harvested", PlayerData::cropsHarvested),
            new Base("fishing", "Fishing", "#4FC3F7", Material.FISHING_ROD, "fish caught", PlayerData::fishCaught),
            new Base("prestige", "Ascension", "#FFD54F", Material.NETHER_STAR, "prestige", PlayerData::prestige));

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private List<Category> categories = List.of();
    private final Map<UUID, Integer> lastReminded = new HashMap<>();
    private BukkitTask task;

    public Milestones(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "milestones.yml");
        load();
    }

    public void load() {
        YamlConfiguration y = file.loadVersioned();
        List<Category> out = new ArrayList<>();
        for (Base b : BASES) {
            List<Milestone> list = new ArrayList<>();
            long prev = 0;
            for (Map<?, ?> m : y.getMapList("tracks." + b.id())) {
                if (list.size() >= MAX_PER_TRACK) {
                    plugin.getLogger().warning("milestones.yml: " + b.id() + " has more than " + MAX_PER_TRACK + " milestones; the rest are ignored.");
                    break;
                }
                Object g = m.get("goal");
                long goal = g instanceof Number n ? n.longValue() : parse(String.valueOf(g));
                if (goal <= prev) {
                    plugin.getLogger().warning("milestones.yml: " + b.id() + " goal " + g + " must be higher than the one before; skipped.");
                    continue;
                }
                List<Crates.Prize> rewards = new ArrayList<>();
                Object rs = m.get("rewards");
                if (rs instanceof List<?> l) {
                    for (Object o : l) {
                        if (!(o instanceof Map<?, ?> rm)) continue;
                        Crates.Prize p = plugin.crates().parsePrize(rm, "milestones.yml: " + b.id() + " #" + (list.size() + 1));
                        if (p != null) rewards.add(p);
                    }
                }
                list.add(new Milestone(goal, List.copyOf(rewards)));
                prev = goal;
            }
            out.add(new Category(b.id(), b.name(), b.color(), b.icon(), b.unit(), b.stat(), List.copyOf(list)));
        }
        categories = List.copyOf(out);
    }

    private static long parse(String s) {
        try {
            return Long.parseLong(s.replace(",", "").replace("_", "").trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public List<Category> categories() { return categories; }

    public Category category(String id) {
        for (Category c : categories) if (c.id().equalsIgnoreCase(id)) return c;
        return null;
    }

    public long progress(PlayerData data, Category c) {
        return Math.max(0, c.stat().applyAsLong(data));
    }

    public boolean reached(PlayerData data, Category c, int index) {
        return progress(data, c) >= c.goal(index);
    }

    public boolean isClaimed(PlayerData data, Category c, int index) {
        return data.milestoneClaimed(c.claimKey(), index);
    }

    public int claimed(PlayerData data, Category c) {
        int n = 0;
        for (int i = 0; i < c.size(); i++) if (isClaimed(data, c, i)) n++;
        return n;
    }

    public int claimable(PlayerData data, Category c) {
        int n = 0;
        for (int i = 0; i < c.size(); i++) if (!isClaimed(data, c, i) && reached(data, c, i)) n++;
        return n;
    }

    public int claimable(PlayerData data) {
        int n = 0;
        for (Category c : categories) n += claimable(data, c);
        return n;
    }

    /** Credits a milestone gives (0 if none). */
    public static long credits(Milestone m) {
        long total = 0;
        for (Crates.Prize p : m.rewards()) if (p.type() == Crates.Type.CREDITS) total += Math.round(p.value());
        return total;
    }

    /** Credits already earned from milestones, and the most there is to earn. */
    public long creditsEarned(PlayerData data) {
        long total = 0;
        for (Category c : categories) {
            for (int i = 0; i < c.size(); i++) if (isClaimed(data, c, i)) total += credits(c.milestones().get(i));
        }
        return total;
    }

    public long creditsTotal() {
        long total = 0;
        for (Category c : categories) for (Milestone m : c.milestones()) total += credits(m);
        return total;
    }

    /** The menu lines for a milestone's rewards. */
    public List<String> rewardLines(Milestone m) {
        List<String> out = new ArrayList<>();
        for (Crates.Prize p : m.rewards()) out.add("<dark_gray>▪ " + plugin.crates().describe(p));
        if (out.isEmpty()) out.add("<dark_gray>▪ nothing");
        return out;
    }

    /**
     * Claims one milestone and gives its rewards. Returns the chat lines of what was given,
     * or null if it can't be claimed.
     */
    public List<String> claim(Player player, PlayerData data, Category c, int index) {
        if (index < 0 || index >= c.size() || isClaimed(data, c, index) || !reached(data, c, index)) return null;
        data.claimMilestone(c.claimKey(), index);
        List<String> lines = new ArrayList<>();
        for (Crates.Prize p : c.milestones().get(index).rewards()) {
            try {
                lines.add(plugin.crates().givePrize(player, data, p));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Milestone " + c.id() + " #" + (index + 1) + " reward failed: " + e.getMessage());
            }
        }
        plugin.multipliers().invalidate(data);
        return lines;
    }

    /** Claims everything reached in a category (or every category when c is null). Returns the lines given. */
    public List<String> claimAll(Player player, PlayerData data, Category c) {
        List<String> lines = new ArrayList<>();
        for (Category cat : c == null ? categories : Collections.singletonList(c)) {
            for (int i = 0; i < cat.size(); i++) {
                List<String> got = claim(player, data, cat, i);
                if (got != null) lines.addAll(got);
            }
        }
        return lines;
    }

    // ------------------------------------------------------------ reminders

    /** Every 30 s: tells players when they've reached new milestones (once per new one, never spammy). */
    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::remind, 600L, 600L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
    }

    private void remind() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) continue;
            int ready = claimable(data);
            Integer before = lastReminded.put(player.getUniqueId(), ready);
            if (ready <= 0 || (before != null && ready <= before)) continue;
            if (before == null) continue; // first check after joining: don't greet with a reminder
            if (!data.on(com.abyssalgens.data.Toggle.MILESTONE_REMINDERS)) continue;
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.4f, 1.4f);
            player.sendMessage(Text.parse("<gradient:#FFD54F:#FF8A65><bold>Milestone!</bold></gradient> <gray>You have <white><n></white> milestone"
                            + (ready == 1 ? "" : "s") + " to claim. <yellow><u>/milestones</u>", Text.ph("n", ready))
                    .clickEvent(ClickEvent.runCommand("/milestones")));
        }
        lastReminded.keySet().removeIf(id -> Bukkit.getPlayer(id) == null);
    }

    public static String bar(double fraction) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, fraction)) * 20);
        return "<#3DDC84>" + "|".repeat(filled) + "<dark_gray>" + "|".repeat(20 - filled);
    }

    /** Exact numbers: 1,500,000. */
    public static String amount(long v) {
        return Format.full(v);
    }

    public List<String> summary(PlayerData data) {
        List<String> out = new ArrayList<>();
        for (Category c : categories) {
            out.add("<" + c.color() + ">" + c.name() + ": <white>" + claimed(data, c) + "<dark_gray>/" + c.size());
        }
        return out;
    }
}
