package com.abyssalgens.store;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.SetFx;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.util.Text;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * The GG wave: after a store purchase (/storeannounce), for a few seconds every "gg" in chat is drawn in moving
 * rainbow letters with a glow, and each player who says it gets a Credit (once per wave). Settings: store.yml gg-wave.
 */
public final class GgWave implements Listener {

    /** "gg", "GG", "ggg", "ggs", "gg gg", "gg!" ... but not "egg" or "gg ez noob". */
    private static final Pattern GG = Pattern.compile("^(g{2,}s?)+$");

    private final AbyssalGens plugin;
    private volatile long endsAt;
    private volatile String buyer;
    private final Set<UUID> paid = ConcurrentHashMap.newKeySet();
    private BossBar bar;
    private BukkitTask ticker;

    public GgWave(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private ConfigurationSection cfg() {
        ConfigurationSection s = plugin.store().yaml().getConfigurationSection("gg-wave");
        return s != null ? s : new org.bukkit.configuration.MemoryConfiguration();
    }

    public boolean enabled() { return cfg().getBoolean("enabled", true); }
    public int seconds() { return Math.max(5, cfg().getInt("seconds", 30)); }
    public long reward() { return Math.max(0, cfg().getLong("reward", 1)); }

    public boolean active() { return System.currentTimeMillis() < endsAt; }

    /** Is this chat message a GG? */
    public static boolean isGg(String message) {
        String s = message.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        return !s.isEmpty() && GG.matcher(s).matches();
    }

    // ------------------------------------------------------------------ the wave

    /** Starts a wave (or restarts the timer if one is running). Main thread. */
    public void start(String buyerName) {
        if (!enabled()) return;
        boolean fresh = !active();
        buyer = buyerName;
        endsAt = System.currentTimeMillis() + seconds() * 1000L;
        if (fresh) paid.clear();
        long reward = reward();
        String line = cfg().getString("start-message",
                "<bold><rainbow>GG WAVE!</rainbow></bold> <gray>Type <bold><rainbow>gg</rainbow></bold> <gray>in chat"
                        + " for <#FFD54F>✦<reward> Celestial Jade</#FFD54F><gray>! <dark_gray>(<seconds>s)");
        Bukkit.getServer().sendMessage(Text.parse(line, Text.ph("reward", String.valueOf(reward)),
                Text.ph("s", reward == 1 ? "" : "s"), Text.ph("seconds", String.valueOf(seconds())),
                Text.ph("player", buyerName)));
        if (bar == null) {
            bar = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.PINK, BossBar.Overlay.NOTCHED_10);
        }
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
        if (ticker == null) ticker = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 0L, 2L);
    }

    private int frame;

    private void tick() {
        long left = endsAt - System.currentTimeMillis();
        if (left <= 0) {
            stop();
            return;
        }
        frame++;
        float progress = Math.max(0f, Math.min(1f, left / (seconds() * 1000f)));
        bar.progress(progress);
        bar.name(Component.text().append(rainbow("✦ GG WAVE ✦", frame, true))
                .append(Component.text("  " + (left / 1000 + 1) + "s", TextColor.color(0xAAAAAA))).build());
        BossBar.Color[] colors = {BossBar.Color.RED, BossBar.Color.YELLOW, BossBar.Color.GREEN, BossBar.Color.BLUE, BossBar.Color.PURPLE, BossBar.Color.PINK};
        bar.color(colors[(frame / 3) % colors.length]);
        // late joiners see it too
        if (frame % 10 == 0) for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(bar);
    }

    /** Ends the wave now (also on disable). */
    public void stop() {
        endsAt = 0;
        if (ticker != null) { ticker.cancel(); ticker = null; }
        if (bar != null) for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(bar);
        if (!paid.isEmpty()) {
            String end = cfg().getString("end-message", "<gray>The GG wave is over! <white><count></white> players said GG.");
            if (!end.isEmpty()) Bukkit.getServer().sendMessage(Text.parse(end, Text.ph("count", String.valueOf(paid.size()))));
        }
        paid.clear();
    }

    // ------------------------------------------------------------------ the look

    /**
     * The message in moving rainbow letters, bold, with a glow (each letter's shadow is a soft version of its colour).
     * The colours are marked for the resource pack, so in chat a white shine keeps sweeping through them.
     */
    public static Component paint(String text, int t) {
        return SetFx.recolor(rainbow(text, t, true), 0).decorate(TextDecoration.BOLD);
    }

    /** Rainbow letters for frame t (the colours slide along as t goes up), with a glow shadow. */
    public static Component rainbow(String text, int t, boolean glow) {
        TextComponent.Builder out = Component.text();
        int i = 0;
        for (int off = 0; off < text.length(); ) {
            int cp = text.codePointAt(off);
            off += Character.charCount(cp);
            float hue = (((i * 0.09f) - t * 0.03f) % 1f + 1f) % 1f;
            int rgb = java.awt.Color.HSBtoRGB(hue, 0.75f, 1f) & 0xFFFFFF;
            Component letter = Component.text(new String(Character.toChars(cp)), TextColor.color(rgb));
            if (glow) letter = letter.shadowColor(ShadowColor.shadowColor((0x99 << 24) | glowOf(rgb)));
            out.append(letter);
            i++;
        }
        return out.build();
    }

    /** A darker shade of the colour for the shadow, so the letter looks lit from behind. */
    private static int glowOf(int rgb) {
        int r = (int) (((rgb >> 16) & 255) * 0.55), g = (int) (((rgb >> 8) & 255) * 0.55), b = (int) ((rgb & 255) * 0.55);
        // never the resource pack's animation mark (red low bits 1010 + blue low bits 0101)
        if ((r & 15) == 0xA && (b & 15) == 0x5) b ^= 1;
        return (r << 16) | (g << 8) | b;
    }

    // ------------------------------------------------------------------ rewards

    /** After every other plugin (mutes, staff chat...) had its say: pay for a GG once per wave. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        if (!active()) return;
        String plain = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(event.originalMessage());
        if (!isGg(plain)) return;
        Player p = event.getPlayer();
        if (!paid.add(p.getUniqueId())) return;
        long reward = reward();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (reward > 0) {
                plugin.data().edit(p.getUniqueId(), p.getName(), d -> d.set(Currency.CREDITS, d.get(Currency.CREDITS) + reward));
                String msg = cfg().getString("reward-message", "<gray>+<#FFD54F>✦<reward> Celestial Jade</#FFD54F> <gray>for the GG!");
                if (!msg.isEmpty()) Text.send(plugin, p, msg, Text.ph("reward", String.valueOf(reward)), Text.ph("s", reward == 1 ? "" : "s"));
            }
            if (p.isOnline()) {
                p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.6f);
                p.getWorld().spawnParticle(Particle.FIREWORK, p.getLocation().add(0, 2.1, 0), 12, 0.3, 0.2, 0.3, 0.05);
            }
        });
    }

    /** Has this player already been paid this wave (for the test)? */
    public boolean paid(UUID id) { return paid.contains(id); }

    /** Who the current wave is for. */
    public String buyer() { return buyer; }
}
