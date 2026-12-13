package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Phase 7C fishing:
 *  - Auto fishing: cast the Omnitool rod into the pond once and it keeps catching by itself
 *    (enchants proc on every catch). Reeling in, switching tool or walking away stops it.
 *  - Fishing events: every 20-40 minutes all fishing rewards are x2 / x4 / x6 / x10 for a few minutes.
 *  - Hotspot (8C): every 30 minutes a glowing patch with a hologram shows up for 10 minutes and moves
 *    around the pond; catches inside it multiply Pearls.
 *  - Catch pop-up (8C): a fish jumps out of the water on every catch with the Pearls you got.
 */
public final class AutoFishing implements Listener {

    private static final long PERIOD = 5L;

    private static final class Session {
        final FishHook hook;
        long next;
        boolean warned;

        Session(FishHook hook, long next) {
            this.hook = hook;
            this.next = next;
        }
    }

    private final AbyssalGens plugin;
    private final Map<UUID, Session> sessions = new HashMap<>();
    private BukkitTask task;
    private long tick;

    // event
    private double eventMulti = 1;
    private long eventEnds;        // tick
    private long eventLength = 1;  // ticks
    private long nextEvent;        // tick
    private BossBar eventBar;

    // hotspot
    private boolean hotspotOn;
    private Location hotspot;
    private long hotspotMoves;     // tick
    private long hotspotEnds;      // tick
    private long hotspotLength = 1;
    private long nextHotspot;      // tick
    private TextDisplay hologram;

    public AutoFishing(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private GameplaySettings s() {
        return plugin.gameplay();
    }

    public void start() {
        stop();
        tick = 0;
        nextEvent = scheduleNextEvent();
        hotspotOn = false;
        hotspot = null;
        nextHotspot = tick + minutes(s().hotspotEveryMinutes);
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, PERIOD, PERIOD);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        sessions.clear();
        endEvent(false);
        endHotspot(false);
    }

    // ------------------------------------------------------------------ auto fishing

    /** Called when a player casts the Omnitool rod. */
    public void cast(Player player, FishHook hook) {
        // vanilla bites never come: we do the catching
        hook.setApplyLure(false);
        hook.setWaitTime(72_000, 72_001);
        sessions.put(player.getUniqueId(), new Session(hook, tick + interval(player)));
    }

    /** Ticks between catches for this player (Lure makes it faster). Also used by the AFK zone. */
    public long interval(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        double lure = data == null ? 0 : plugin.rewards().mods(data, ToolMode.ROD).lure();
        double ticks = s().fishIntervalTicks * (1 - lure / 100.0);
        ticks *= 0.8 + ThreadLocalRandom.current().nextDouble() * 0.4; // a little random
        double speed = plugin.abilities() == null ? 1 : plugin.abilities().fishSpeed(player); // 17A Tidal Wave
        return Math.max(4, Math.round(Math.max(10, ticks) / speed));
    }

    private void update() {
        tick += PERIOD;
        updateEvent();
        updateHotspot();

        Region pond = s().region("pond");
        Iterator<Map.Entry<UUID, Session>> it = sessions.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Session> entry = it.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            Session session = entry.getValue();
            FishHook hook = session.hook;
            if (player == null || !hook.isValid() || hook.isDead() || !plugin.tools().isHolding(player)) {
                it.remove();
                continue;
            }
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null || data.mode() != ToolMode.ROD) {
                it.remove();
                continue;
            }
            if (hook.getState() != FishHook.HookState.BOBBING) continue; // still flying / sinking
            if (pond == null || !pond.contains(hook.getLocation())) {
                if (!session.warned) {
                    session.warned = true;
                    player.sendActionBar(Text.parse("<red>Cast into the Fishing Pond to auto fish!"));
                }
                continue;
            }
            if (tick < session.next) continue;
            session.next = tick + interval(player);
            catchFish(player, data, hook);
        }
    }

    private void catchFish(Player player, PlayerData data, FishHook hook) {
        catchAt(player, data, hook.getLocation());
    }

    // ------------------------------------------------------------------ 23B: fishing luck

    /**
     * Luck for the next catch (0.5 = +50%): the hotspot, a fishing event, Luck of the Sea and your store rank.
     * Amounts are in config.yml fishing-luck.* (percent).
     */
    public double luck(Player player, PlayerData data, boolean hot) {
        var cfg = plugin.getConfig();
        double pct = 0;
        if (hot) pct += cfg.getDouble("fishing-luck.hotspot", 50);
        if (eventMulti > 1) pct += cfg.getDouble("fishing-luck.event-per-x", 10) * eventMulti;
        if (plugin.abilities() != null && plugin.abilities().isActive(player, com.abyssalgens.ability.Ability.LUCK_OF_THE_SEA)) {
            pct += cfg.getDouble("fishing-luck.luck-of-the-sea", 100);
        }
        var rank = data == null ? null : plugin.store().rank(data);
        if (rank != null) pct += cfg.getDouble("fishing-luck.per-rank", 5) * (rank.index() + 1);
        if (data != null) pct += plugin.rewards().enchantLuck(data) * 100; // economy overhaul: Rare Bait (LUCK)
        return Math.max(0, pct) / 100.0;
    }

    /** One catch at this spot: rolls the fish's rarity, pays the reward and shows the fish jumping out. */
    public void catchAt(Player player, PlayerData data, Location at) {
        boolean hot = inHotspot(at);
        double luck = luck(player, data, hot);
        FishRarity rarity = plugin.rewards().charmed(player, FishRarity.roll(plugin.getConfig(), luck));  // AscendingGens: Siren's Charm
        double rarityPearls = rarity.pearls(plugin.getConfig());
        double pearls = (hot ? s().hotspotPearls : 1) * rarityPearls;
        StringBuilder tag = new StringBuilder();
        if (rarity != FishRarity.COMMON) tag.append(rarity.styled()).append(" <white>x").append(Format.compact(rarityPearls)).append(" ");
        if (eventMulti > 1) tag.append("<#5EE6B0>🎣x").append(Format.compact(eventMulti)).append(" ");
        if (hot) tag.append("<#FF6E40>🔥Hotspot ");
        if (luck > 0) tag.append("<#5CE0A0>🍀+").append(Format.compact(luck * 100)).append("%");

        at.getWorld().spawnParticle(Particle.SPLASH, at, 12, 0.2, 0.05, 0.2, 0.1);
        at.getWorld().spawnParticle(Particle.BUBBLE_POP, at, 6, 0.2, 0.1, 0.2, 0.02);
        player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.5f, 1.3f);
        Map<Reward, Double> gained = plugin.rewards().reward(player, data, ToolMode.ROD, 1, null, eventMulti, pearls, tag.toString().trim());
        popup(player, at, gained, hot, rarity);
        if (rarity.ordinal() >= FishRarity.LEGENDARY.ordinal()) bigCatch(player, at, rarity, gained);
        if (plugin.fishingGames() != null) {
            plugin.fishingGames().onCatch(player, data, at, gained == null ? 0 : gained.getOrDefault(Reward.PEARLS, 0.0));
        }
    }

    // ------------------------------------------------------------------ 23C: for the minigames

    public double eventMulti() { return eventMulti; }

    /** Ticks between catches on average (interval() without its random part). */
    public double averageInterval(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        double lure = data == null ? 0 : plugin.rewards().mods(data, ToolMode.ROD).lure();
        double ticks = Math.max(10, s().fishIntervalTicks * (1 - lure / 100.0));
        double speed = plugin.abilities() == null ? 1 : plugin.abilities().fishSpeed(player);
        return Math.max(4, ticks / Math.max(0.01, speed));
    }

    /** Where this player's auto-fishing bobber is, or null. */
    public Location hook(Player player) {
        Session s = sessions.get(player.getUniqueId());
        return s == null || !s.hook.isValid() ? null : s.hook.getLocation();
    }

    /** Legendary and up: a title, a sound and particles; Secret is announced to the whole server. */
    private void bigCatch(Player player, Location at, FishRarity rarity, Map<Reward, Double> gained) {
        double got = gained == null ? 0 : gained.getOrDefault(Reward.PEARLS, 0.0);
        Currency c = Reward.PEARLS.currency();
        String amount = c.tag() + "+" + Format.compact(got) + " " + c.symbol();
        player.showTitle(net.kyori.adventure.title.Title.title(Text.parse(rarity.styled()),
                Text.parseFresh("<" + rarity.color + ">" + rarity.name(plugin.getConfig()) + " <dark_gray>• " + amount),
                net.kyori.adventure.title.Title.Times.times(java.time.Duration.ofMillis(150), java.time.Duration.ofMillis(1600), java.time.Duration.ofMillis(400))));
        at.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, at.clone().add(0, 0.8, 0), rarity == FishRarity.SECRET ? 120 : 40, 0.4, 0.6, 0.4, 0.4);
        if (rarity.ordinal() >= FishRarity.MYTHIC.ordinal()) at.getWorld().spawnParticle(Particle.END_ROD, at.clone().add(0, 1, 0), 40, 0.5, 0.8, 0.5, 0.08);
        player.playSound(player.getLocation(), rarity == FishRarity.SECRET ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        if (rarity == FishRarity.SECRET && plugin.getConfig().getBoolean("fishing-luck.announce-secret", true)) {
            Bukkit.broadcast(Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<gradient:#FF40FF:#40C4FF>🎣</gradient> <#5EE6B0><player> <gray>pulled a " + rarity.styled()
                    + " <#FF40FF>" + rarity.name(plugin.getConfig()) + " <gray>out of the water! " + amount + " <gray>Spirit Pearls",
                    Text.ph("player", player.getName())));
            for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.BLOCK_END_PORTAL_SPAWN, 0.4f, 1.6f);
        }
    }

    // ------------------------------------------------------------------ catch pop-up

    private static final Material[] FISH = {Material.COD, Material.SALMON, Material.TROPICAL_FISH, Material.PUFFERFISH};

    /** Kept for anything that still pays a catch without a rarity. */
    public void popup(Player player, Location at, Map<Reward, Double> gained, boolean hot) {
        popup(player, at, gained, hot, FishRarity.COMMON);
    }

    /**
     * 23B: the fish (a 3D block fish of its rarity with the pack) jumps out of the water toward the player, flips
     * and dives back in, with its rarity and the Pearls above it. Only that player sees it.
     */
    public void popup(Player player, Location at, Map<Reward, Double> gained, boolean hot, FishRarity rarity) {
        if (!s().catchPopup || at.getWorld() == null) return;
        World world = at.getWorld();
        Location start = at.clone().add(0, 0.1, 0);
        // a bit toward the player so it lands in view
        org.bukkit.util.Vector toward = player.getLocation().toVector().subtract(start.toVector()).setY(0);
        if (toward.lengthSquared() > 0.01) toward.normalize().multiply(Math.min(1.5, toward.length()));
        Location top = start.clone().add(toward).add(0, 1.6, 0);
        Location splash = start.clone().add(toward.clone().multiply(1.6));

        // the fish swims across the player's view: its side faces them
        float yaw = (float) Math.atan2(toward.getX(), toward.getZ());
        float size = switch (rarity) {
            case SECRET -> 1.05f;
            case DIVINE, MYTHIC -> 0.9f;
            case LEGENDARY, EPIC -> 0.8f;
            default -> 0.7f;
        };
        String model = plugin.models().crateItem("fish/" + rarity.id());
        ItemStack stack = new ItemStack(model != null ? Material.COD : FISH[Math.min(FISH.length - 1, rarity.ordinal() / 2)]);
        if (model != null) plugin.models().apply(stack, model);
        boolean glowing = rarity.ordinal() >= FishRarity.EPIC.ordinal();
        ItemDisplay item = world.spawn(start, ItemDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.setItemStack(stack);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            d.setBillboard(model != null ? Display.Billboard.FIXED : Display.Billboard.VERTICAL);
            d.setTeleportDuration(12);
            d.setBrightness(new Display.Brightness(15, 15));
            if (glowing) {
                d.setGlowing(true);
                d.setGlowColorOverride(Color.fromRGB(Integer.parseInt(rarity.color.substring(1), 16)));
            }
            d.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(yaw).rotateX((float) Math.toRadians(35)),
                    new Vector3f(size, size, size), new Quaternionf()));
        });
        double pearls = gained == null ? 0 : gained.getOrDefault(Reward.PEARLS, 0.0);
        Currency c = Reward.PEARLS.currency();
        String line = rarity.styled() + "\n<" + rarity.color + ">" + rarity.name(plugin.getConfig()) + "\n"
                + (pearls > 0 ? c.tag() + "<bold>+" + Format.compact(pearls) + " " + c.symbol() + "</bold> <gray>Spirit Pearls" : "<gray>Nice catch!");
        if (hot) line += "\n<#FF6E40>🔥 Hotspot x" + Format.compact(s().hotspotPearls);
        String text = line;
        TextDisplay label = world.spawn(start.clone().add(0, 0.6, 0), TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.text(Text.parse(text));
            d.setBillboard(Display.Billboard.CENTER);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setTeleportDuration(12);
        });
        player.showEntity(plugin, item);
        player.showEntity(plugin, label);
        // up out of the water (nose up), over the top (flat), then a dive back in (nose down)
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (item.isValid()) item.teleport(top);
            if (label.isValid()) label.teleport(top.clone().add(0, 0.75, 0));
        }, 2L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!item.isValid()) return;
            item.setInterpolationDelay(0);
            item.setInterpolationDuration(10);
            item.setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(yaw).rotateX((float) Math.toRadians(-50)),
                    new Vector3f(size, size, size), new Quaternionf()));
        }, 10L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (item.isValid()) item.teleport(splash);
        }, 22L);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (item.isValid()) world.spawnParticle(Particle.SPLASH, splash, 10, 0.2, 0.05, 0.2, 0.1);
            item.remove();
        }, 34L);
        Bukkit.getScheduler().runTaskLater(plugin, label::remove, 44L);
    }
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
        if (eventBar != null) event.getPlayer().hideBossBar(eventBar);
    }

    private static long minutes(double m) {
        return Math.max(1, Math.round(m * 60 * 20));
    }

    // ------------------------------------------------------------------ events

    public double eventMultiplier() {
        return eventMulti;
    }

    private long scheduleNextEvent() {
        double minutes = s().eventEveryMin + ThreadLocalRandom.current().nextDouble() * (s().eventEveryMax - s().eventEveryMin);
        return tick + Math.round(minutes * 60 * 20);
    }

    private double rollMultiplier() {
        double total = 0;
        for (double w : s().eventWeights.values()) total += w;
        double r = ThreadLocalRandom.current().nextDouble() * total;
        for (Map.Entry<Double, Double> e : s().eventWeights.entrySet()) {
            r -= e.getValue();
            if (r < 0) return e.getKey();
        }
        return s().eventWeights.firstKey();
    }

    /** Starts an event now (multi <= 0 = random). */
    public void startEvent(double multi, double minutes) {
        endEvent(false);
        eventMulti = multi > 0 ? multi : rollMultiplier();
        eventLength = Math.max(1, Math.round((minutes > 0 ? minutes : s().eventMinutes) * 60 * 20));
        eventEnds = tick + eventLength;
        String color = eventMulti >= 10 ? "<gradient:#FF4081:#FFD740>" : eventMulti >= 6 ? "<gradient:#E040FB:#5EE6B0>"
                : eventMulti >= 4 ? "<gradient:#40C4FF:#B388FF>" : "<gradient:#7DF0C4:#F2C14E>";
        com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.EVENT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                + color + "<bold>FISHING FRENZY x<m>!</bold></gradient> <gray>All fishing rewards are <white>x<m><gray> for <white><min> min<gray>. Get to the pond!",
                Text.ph("m", Format.compact(eventMulti)), Text.ph("min", Format.compact(Math.round((eventEnds - tick) / 1200.0)))));
        for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.EVENT_RAID_HORN, 0.6f, 1.4f);
        eventBar = BossBar.bossBar(Text.parse(color + "<bold>🎣 Fishing Frenzy x" + Format.compact(eventMulti)),
                1f, BossBar.Color.BLUE, BossBar.Overlay.PROGRESS);
        for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(eventBar);
    }

    /** Ends the event (announce = tell everyone). */
    public void endEvent(boolean announce) {
        if (eventBar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) p.hideBossBar(eventBar);
            eventBar = null;
        }
        if (eventMulti > 1 && announce) {
            com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.EVENT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<gray>The fishing frenzy is over. The next one comes in a while!"));
        }
        eventMulti = 1;
        nextEvent = scheduleNextEvent();
    }

    private void updateEvent() {
        if (eventMulti > 1) {
            long left = eventEnds - tick;
            if (left <= 0) {
                endEvent(true);
                return;
            }
            if (eventBar != null && tick % 20 == 0) {
                eventBar.progress((float) Math.max(0, Math.min(1, left / (double) eventLength)));
                long secs = left / 20;
                eventBar.name(Text.parse("<#5EE6B0><bold>🎣 Fishing Frenzy x" + Format.compact(eventMulti)
                        + "</bold> <gray>· <white>" + (secs / 60) + ":" + String.format("%02d", secs % 60) + " <gray>left"));
                for (Player p : Bukkit.getOnlinePlayers()) p.showBossBar(eventBar); // late joiners
            }
            return;
        }
        if (s().eventsEnabled && tick >= nextEvent && !Bukkit.getOnlinePlayers().isEmpty()) startEvent(0, 0);
    }

    public String eventStatus() {
        if (eventMulti > 1) return "x" + Format.compact(eventMulti) + " for " + ((eventEnds - tick) / 20) + "s more";
        return "none (next in about " + Math.max(0, (nextEvent - tick) / 1200) + " min)";
    }

    // ------------------------------------------------------------------ hotspot

    public Location hotspot() {
        return hotspotOn ? hotspot : null;
    }

    public boolean hotspotOn() {
        return hotspotOn;
    }

    public boolean inHotspot(Location loc) {
        if (!s().hotspotEnabled || !hotspotOn || hotspot == null || loc.getWorld() != hotspot.getWorld()) return false;
        double dx = loc.getX() - hotspot.getX(), dz = loc.getZ() - hotspot.getZ();
        return dx * dx + dz * dz <= s().hotspotRadius * s().hotspotRadius && Math.abs(loc.getY() - hotspot.getY()) <= 3;
    }

    /** Starts the hotspot now (minutes <= 0 = the config length). */
    public void startHotspot(double minutes) {
        endHotspot(false);
        hotspotOn = true;
        hotspotLength = minutes(minutes > 0 ? minutes : s().hotspotDurationMinutes);
        hotspotEnds = tick + hotspotLength;
        moveHotspot();
        String where = hotspot == null ? "" : " <dark_gray>(<white>" + hotspot.getBlockX() + ", " + hotspot.getBlockZ() + "<dark_gray>)";
        com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.EVENT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                + "<gradient:#FF6E40:#FFD740><bold>🔥 PEARL HOTSPOT!</bold></gradient> <gray>Fish inside the glowing ring at the pond for <#C77DFF>x<m> Spirit Pearls<gray> for <white><min> min<gray>!" + where,
                Text.ph("m", Format.compact(s().hotspotPearls)), Text.ph("min", Format.compact(hotspotLength / 1200.0))));
        for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.6f, 1.3f);
    }

    /** Ends the hotspot (announce = tell everyone) and schedules the next one. */
    public void endHotspot(boolean announce) {
        if (hologram != null) hologram.remove();
        hologram = null;
        if (hotspotOn && announce) {
            com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.EVENT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<gray>The Spirit Pearl Hotspot has cooled down. It comes back in <white><min> min<gray>.",
                    Text.ph("min", Format.compact(s().hotspotEveryMinutes))));
        }
        hotspotOn = false;
        hotspot = null;
        nextHotspot = tick + minutes(s().hotspotEveryMinutes);
    }

    public String hotspotStatus() {
        if (hotspotOn) return "on for " + Math.max(0, (hotspotEnds - tick) / 20) + "s more";
        return "off (next in about " + Math.max(0, (nextHotspot - tick) / 1200) + " min)";
    }

    /** Moves the hotspot (when it is up) to a new random patch of water in the pond. */
    public void moveHotspot() {
        if (!hotspotOn) return;
        hotspotMoves = tick + s().hotspotMoveSeconds * 20L;
        Region pond = s().region("pond");
        World world = Bukkit.getWorld(s().world);
        hotspot = null;
        if (pond != null && world != null) {
            // the pond's chunks are loaded on purpose: before, a hotspot that started while nobody was near the
            // pond found no water (unloaded chunks were skipped), so it was announced but never showed up
            ThreadLocalRandom random = ThreadLocalRandom.current();
            int margin = (int) Math.ceil(s().hotspotRadius);
            int minX = pond.minX() + margin, maxX = pond.maxX() - margin;
            int minZ = pond.minZ() + margin, maxZ = pond.maxZ() - margin;
            if (maxX < minX) { minX = pond.minX(); maxX = pond.maxX(); }
            if (maxZ < minZ) { minZ = pond.minZ(); maxZ = pond.maxZ(); }
            for (int attempt = 0; attempt < 80 && hotspot == null; attempt++) {
                hotspot = waterAt(world, pond, random.nextInt(minX, maxX + 1), random.nextInt(minZ, maxZ + 1));
            }
            // still nothing (a pond with little water): take the water nearest the middle
            if (hotspot == null) {
                int cx = (pond.minX() + pond.maxX()) / 2, cz = (pond.minZ() + pond.maxZ()) / 2;
                int reach = Math.max(pond.maxX() - pond.minX(), pond.maxZ() - pond.minZ()) / 2 + 1;
                outer:
                for (int r = 0; r <= reach; r++) {
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dz = -r; dz <= r; dz++) {
                            if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                            int x = cx + dx, z = cz + dz;
                            if (x < pond.minX() || x > pond.maxX() || z < pond.minZ() || z > pond.maxZ()) continue;
                            hotspot = waterAt(world, pond, x, z);
                            if (hotspot != null) break outer;
                        }
                    }
                }
            }
        }
        if (hotspot == null) {
            hotspotMoves = tick + 200; // no pond set up / no water at all: try again soon
            plugin.getLogger().warning("Pearl Hotspot: no water found in the pond region; trying again in 10s.");
        }
        updateHologram();
    }

    /** The top water block of this pond column (loads the chunk), as the spot just above it; null if none. */
    private static Location waterAt(World world, Region pond, int x, int z) {
        world.getChunkAt(x >> 4, z >> 4); // make sure it's loaded
        for (int y = pond.maxY(); y >= pond.minY(); y--) {
            Block b = world.getBlockAt(x, y, z);
            if (b.getType() == Material.WATER) return new Location(world, x + 0.5, y + 1.0, z + 0.5);
            if (b.getType().isAir() || !b.getType().isSolid()) continue; // lily pads, plants above the water
            break;
        }
        return null;
    }

    private void updateHologram() {
        if (hotspot == null) {
            if (hologram != null) hologram.remove();
            hologram = null;
            return;
        }
        Location at = hotspot.clone().add(0, 2.4, 0);
        if (hologram == null || !hologram.isValid()) {
            at.getChunk(); // loads it, so the hologram is there even if nobody is at the pond yet
            hologram = at.getWorld().spawn(at, TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setBillboard(Display.Billboard.CENTER);
                d.setAlignment(TextDisplay.TextAlignment.CENTER);
                d.setShadowed(true);
                d.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
                d.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.4f, 1.4f, 1.4f), new Quaternionf()));
            });
        } else if (hologram.getLocation().distanceSquared(at) > 0.01) {
            hologram.teleport(at);
        }
        long secs = Math.max(0, (hotspotEnds - tick) / 20);
        hologram.text(Text.parse("<gradient:#FF6E40:#FFD740><bold>🔥 PEARL HOTSPOT 🔥</bold></gradient>\n"
                + "<#C77DFF><bold>x" + Format.compact(s().hotspotPearls) + " Spirit Pearls</bold>\n"
                + "<gray>Fish inside the ring!\n"
                + "<white>" + (secs / 60) + ":" + String.format("%02d", secs % 60) + " <gray>left"));
    }

    private void updateHotspot() {
        if (!s().hotspotEnabled) {
            if (hotspotOn) endHotspot(false);
            return;
        }
        if (!hotspotOn) {
            if (tick >= nextHotspot && !Bukkit.getOnlinePlayers().isEmpty()) startHotspot(0);
            return;
        }
        if (tick >= hotspotEnds) {
            endHotspot(true);
            return;
        }
        if (hotspot == null || tick >= hotspotMoves) moveHotspot();
        if (hotspot == null) return;
        if (tick % 20 == 0) updateHologram();
        if (tick % 10 != 0) return;
        World world = hotspot.getWorld();
        double r = s().hotspotRadius;
        int points = (int) Math.max(12, r * 8);
        double spin = tick * 0.05;
        for (int i = 0; i < points; i++) {
            double a = spin + Math.PI * 2 * i / points;
            Location p = hotspot.clone().add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
            world.spawnParticle(Particle.GLOW, p, 1, 0, 0, 0, 0);
        }
        world.spawnParticle(Particle.BUBBLE_COLUMN_UP, hotspot.clone().add(0, -0.4, 0), 8, r / 2, 0.1, r / 2, 0.05);
        world.spawnParticle(Particle.FLAME, hotspot.clone().add(0, 0.3, 0), 2, r / 3, 0.1, r / 3, 0.01);
    }
}