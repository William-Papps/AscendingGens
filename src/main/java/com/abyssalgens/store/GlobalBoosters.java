package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Phase 8D: server-wide boosters (boosters.yml). Anyone buys one in /store (Credits) or the external store
 * runs "abyss booster <id> {player}", and every player gets the multi for a while, shown on a boss bar.
 * Buying a booster that is already running adds its time; different boosters multiply together.
 * Time left is saved on shutdown and continues after a restart.
 */
public final class GlobalBoosters implements Listener {

    public record Booster(String id, String name, Set<Reward> rewards, double multi, double minutes,
                          long price, Material icon, String color, int slot) {
        public boolean all() {
            return rewards.size() >= 5;
        }

        public String label() {
            return "x" + Format.compact(multi) + " " + (all() ? "Everything" : rewards.iterator().next().displayName());
        }
    }

    private static final class Active {
        final Booster booster;
        long endsAt;      // epoch ms
        long total;       // ms
        String by;
        final BossBar bar;

        Active(Booster booster, long endsAt, long total, String by) {
            this.booster = booster;
            this.endsAt = endsAt;
            this.total = total;
            this.by = by;
            this.bar = BossBar.bossBar(Text.parse(booster.name()), 1f,
                    booster.all() ? BossBar.Color.PURPLE : barColor(booster), BossBar.Overlay.NOTCHED_10);
        }
    }

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final File stateFile;
    private final Map<String, Booster> boosters = new LinkedHashMap<>();
    private final Map<String, Active> active = new LinkedHashMap<>();
    private BukkitTask task;

    public GlobalBoosters(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "boosters.yml");
        this.stateFile = new File(plugin.getDataFolder(), "active-boosters.yml");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Global Booster"; }
            @Override public double get(PlayerData data, Reward reward) {
                return multiplier(reward);
            }
        });
    }

    // ------------------------------------------------------------------ config

    public void load() {
        boosters.clear();
        YamlConfiguration y = file.loadVersioned();
        ConfigurationSection section = y.getConfigurationSection("boosters");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection s = section.getConfigurationSection(id);
                if (s == null) continue;
                String rewardName = s.getString("reward", "ALL").toUpperCase(Locale.ROOT);
                Set<Reward> rewards;
                if (rewardName.equals("ALL") || rewardName.equals("EVERYTHING")) {
                    rewards = EnumSet.of(Reward.MONEY, Reward.TOKENS, Reward.PEARLS, Reward.XP, Reward.SHARDS);
                } else {
                    Reward r = Reward.parse(rewardName);
                    if (r == null || r == Reward.CREDITS) {
                        plugin.getLogger().warning("boosters.yml: '" + id + "' needs reward MONEY, TOKENS, PEARLS, XP or ALL.");
                        continue;
                    }
                    rewards = EnumSet.of(r);
                }
                Material icon = Material.matchMaterial(s.getString("icon", ""));
                String key = id.toLowerCase(Locale.ROOT);
                boosters.put(key, new Booster(key, s.getString("name", id), Collections.unmodifiableSet(rewards),
                        Math.max(1, s.getDouble("multiplier", 2)), Math.max(1, s.getDouble("minutes", 30)),
                        Math.max(0, s.getLong("price", 500)), icon == null || !icon.isItem() ? Material.BEACON : icon,
                        s.getString("color", "#FFD54F"), s.getInt("slot", -1)));
            }
        }
        // running boosters pick up the new settings (name/multi), removed ones stop
        Map<String, Active> old = new LinkedHashMap<>(active);
        active.clear();
        for (Active a : old.values()) {
            hideBar(a);
            Booster b = boosters.get(a.booster.id());
            if (b != null) active.put(b.id(), new Active(b, a.endsAt, a.total, a.by));
        }
    }

    public List<Booster> boosters() {
        return List.copyOf(boosters.values());
    }

    public Booster booster(String id) {
        return id == null ? null : boosters.get(id.toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ running

    public void start() {
        if (task != null) task.cancel();
        loadState();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 20L, 20L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        saveState();
        for (Active a : active.values()) hideBar(a);
    }

    /** Product of every running booster for this reward. */
    public double multiplier(Reward reward) {
        if (reward == Reward.CREDITS) return 1;
        double m = 1;
        long now = System.currentTimeMillis();
        for (Active a : active.values()) {
            if (a.endsAt > now && a.booster.rewards().contains(reward)) m *= a.booster.multi();
        }
        return m;
    }

    /** Milliseconds left on this booster (0 = not running). */
    public long remaining(Booster b) {
        Active a = active.get(b.id());
        return a == null ? 0 : Math.max(0, a.endsAt - System.currentTimeMillis());
    }

    public List<String> activeSummary() {
        List<String> out = new ArrayList<>();
        for (Active a : active.values()) {
            out.add(a.booster.id() + " (" + a.booster.label() + ") by " + a.by + ", " + time(a.endsAt - System.currentTimeMillis()) + " left");
        }
        return out;
    }

    /** Starts (or extends) a booster for everyone. minutes <= 0 = the booster's own length. */
    public void activate(Booster b, String by, double minutes) {
        long ms = Math.round((minutes > 0 ? minutes : b.minutes()) * 60_000);
        long now = System.currentTimeMillis();
        Active a = active.get(b.id());
        boolean extended = a != null && a.endsAt > now;
        if (extended) {
            a.endsAt += ms;
            a.total = Math.max(a.total, a.endsAt - now);
            a.by = by;
        } else {
            if (a != null) hideBar(a);
            a = new Active(b, now + ms, ms, by);
            active.put(b.id(), a);
        }
        announce(b, by, ms, extended);
        refreshBar(a, now);
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(a.bar);
        saveState();
        refreshPlayers();
    }

    /** Stops one booster (id) or all of them (null). Returns how many stopped. */
    public int stopBooster(String id) {
        int stopped = 0;
        Iterator<Active> it = active.values().iterator();
        while (it.hasNext()) {
            Active a = it.next();
            if (id != null && !a.booster.id().equalsIgnoreCase(id)) continue;
            hideBar(a);
            it.remove();
            stopped++;
        }
        if (stopped > 0) {
            saveState();
            refreshPlayers();
        }
        return stopped;
    }

    private void update() {
        long now = System.currentTimeMillis();
        boolean ended = false;
        Iterator<Active> it = active.values().iterator();
        while (it.hasNext()) {
            Active a = it.next();
            if (a.endsAt <= now) {
                hideBar(a);
                it.remove();
                ended = true;
                Bukkit.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                        + "<gray>The global " + a.booster.name() + " <gray>booster has ended. <dark_gray>(/store)"));
                continue;
            }
            refreshBar(a, now);
            for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(a.bar);
        }
        if (ended) {
            saveState();
            refreshPlayers();
        }
    }

    private void refreshBar(Active a, long now) {
        long left = Math.max(0, a.endsAt - now);
        a.bar.progress((float) Math.max(0, Math.min(1, left / (double) Math.max(1, a.total))));
        a.bar.name(Text.parse("<bold>🌍 Global " + a.booster.name() + "</bold> <dark_gray>· <gray>by <white><by> <dark_gray>· <white>"
                + time(left) + " <gray>left", Text.ph("by", a.by)));
    }

    private void hideBar(Active a) {
        for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(a.bar);
    }

    private void announce(Booster b, String by, long ms, boolean extended) {
        String length = time(ms);
        Title title = Title.title(Text.parse("<gradient:#FFD54F:#FF6D00><bold>🌍 GLOBAL BOOSTER"),
                Text.parse(b.name() + " <gray>" + (extended ? "+" : "for ") + length + " <dark_gray>· <gray>thanks <white><by>!",
                        Text.ph("by", by)),
                Title.Times.times(Duration.ofMillis(300), Duration.ofSeconds(3), Duration.ofMillis(700)));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.showTitle(title);
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
        }
        Bukkit.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                + "<white><by> <gray>" + (extended ? "added <white>" + length + "<gray> to" : "started") + " a global "
                + b.name() + " <gray>booster" + (extended ? "" : " for <white>" + length) + "<gray>! Everyone gets it. <dark_gray>(/store)",
                Text.ph("by", by)));
    }

    /** Scoreboards, tool lore and gen income use the multis: refresh them. */
    private void refreshPlayers() {
        for (Player p : Bukkit.getOnlinePlayers()) plugin.tools().refresh(p);
    }

    public static String time(long ms) {
        long secs = Math.max(0, ms / 1000);
        long h = secs / 3600, m = (secs % 3600) / 60, s = secs % 60;
        return h > 0 ? h + ":" + String.format("%02d:%02d", m, s) : m + ":" + String.format("%02d", s);
    }

    private static BossBar.Color barColor(Booster b) {
        Reward r = b.rewards().iterator().next();
        return switch (r) {
            case MONEY -> BossBar.Color.GREEN;
            case TOKENS -> BossBar.Color.BLUE;
            case PEARLS -> BossBar.Color.PINK;
            case SHARDS -> BossBar.Color.RED;
            default -> BossBar.Color.YELLOW;
        };
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        for (Active a : active.values()) event.getPlayer().showBossBar(a.bar);
    }

    // ------------------------------------------------------------------ buying

    public boolean buy(PlayerData data, Player player, Booster b) {
        if (!data.take(Currency.CREDITS, b.price())) return false;
        activate(b, player.getName(), 0);
        return true;
    }

    // ------------------------------------------------------------------ saving (time left, paused while offline)

    private void saveState() {
        YamlConfiguration y = new YamlConfiguration();
        long now = System.currentTimeMillis();
        for (Active a : active.values()) {
            long left = a.endsAt - now;
            if (left <= 0) continue;
            y.set(a.booster.id() + ".left-ms", left);
            y.set(a.booster.id() + ".total-ms", a.total);
            y.set(a.booster.id() + ".by", a.by);
        }
        try {
            y.save(stateFile);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save active-boosters.yml: " + e.getMessage());
        }
    }

    private void loadState() {
        for (Active a : active.values()) hideBar(a);
        active.clear();
        if (!stateFile.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(stateFile);
        long now = System.currentTimeMillis();
        for (String id : y.getKeys(false)) {
            Booster b = booster(id);
            long left = y.getLong(id + ".left-ms");
            if (b == null || left <= 0) continue;
            active.put(b.id(), new Active(b, now + left, Math.max(left, y.getLong(id + ".total-ms")), y.getString(id + ".by", "?")));
        }
    }
}
