package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.FishFrenzyMenu;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 23C fishing minigames. While you fish in the pond, a catch sometimes brings up a minigame offer: sneak (or click
 * [PLAY]) within a few seconds to play. AFK fishers never sneak, so only active players get them.
 * A finished game pays Pearls worth about 2 minutes of your own fishing (your average Pearls per catch x the catches
 * you'd make in that time), so it scales with every multi you have. Doing well pays up to 125%.
 * Games: Reel Rush (timing bar), Jumping Fish (punch fish that jump out of the water), Fish Frenzy (click fish in a menu).
 * Settings: config.yml fishing-minigames.*
 */
public final class FishingMinigames implements Listener {

    public enum Type {
        REEL("Reel Rush", "#40C4FF", BossBar.Color.BLUE, "Left-click when the <white>◆</white> is in the <#69F0AE>green zone</#69F0AE>!"),
        JUMP("Jumping Fish", "#69F0AE", BossBar.Color.GREEN, "Left-click the fish as they jump out of the water!"),
        FRENZY("Fish Frenzy", "#FFD740", BossBar.Color.YELLOW, "Click the fish before they swim away! Avoid the pufferfish.");

        public final String display;
        public final String color;
        final BossBar.Color bar;
        public final String help;

        Type(String display, String color, BossBar.Color bar, String help) {
            this.display = display;
            this.color = color;
            this.bar = bar;
            this.help = help;
        }

        public String id() { return name().toLowerCase(Locale.ROOT); }

        public String styled() { return "<" + color + "><bold>" + display + "</bold></" + color + ">"; }

        public static Type of(String s) {
            for (Type t : values()) if (t.id().equalsIgnoreCase(s) || t.display.replace(" ", "").equalsIgnoreCase(s)) return t;
            return null;
        }
    }

    private record Offer(Type type, Location water, long expires) {}

    private final AbyssalGens plugin;
    private final Map<UUID, Offer> offers = new HashMap<>();
    private final Map<UUID, Game> games = new HashMap<>();
    /** {average Pearls per catch, catches counted} */
    private final Map<UUID, double[]> average = new HashMap<>();
    private final Map<UUID, Long> cooldown = new HashMap<>();
    private BukkitTask task;

    public FishingMinigames(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private FileConfiguration cfg() { return plugin.getConfig(); }

    private String key(String path) { return "fishing-minigames." + path; }

    public boolean enabled() { return cfg().getBoolean(key("enabled"), true); }

    private boolean enabled(Type t) { return cfg().getBoolean(key("games." + t.id()), true); }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (Game g : new ArrayList<>(games.values())) g.cleanup();
        games.clear();
        offers.clear();
    }

    // ------------------------------------------------------------------ catches and offers

    /** Called on every pond catch (auto or by hand) with the Pearls it paid. */
    public void onCatch(Player player, PlayerData data, Location at, double pearls) {
        UUID id = player.getUniqueId();
        double[] a = average.computeIfAbsent(id, k -> new double[2]);
        double sample = pearls;
        if (a[1] >= 5 && a[0] > 0) sample = Math.min(sample, a[0] * 4); // a lucky Secret fish doesn't skew it
        a[1]++;
        a[0] += (sample - a[0]) * Math.max(0.05, 1 / a[1]);

        if (!enabled() || a[1] < cfg().getInt(key("min-catches"), 10)) return;
        if (games.containsKey(id) || offers.containsKey(id)) return;
        if (System.currentTimeMillis() < cooldown.getOrDefault(id, 0L)) return;
        if (ThreadLocalRandom.current().nextDouble() * 100 >= cfg().getDouble(key("chance"), 2.0)) return;
        Type type = randomType();
        if (type != null) offer(player, type, at);
    }

    private Type randomType() {
        List<Type> on = new ArrayList<>();
        for (Type t : Type.values()) if (enabled(t)) on.add(t);
        return on.isEmpty() ? null : on.get(ThreadLocalRandom.current().nextInt(on.size()));
    }

    private int offerSeconds() { return Math.max(3, cfg().getInt(key("offer-seconds"), 15)); }

    public void offer(Player player, Type type, Location water) {
        offers.put(player.getUniqueId(), new Offer(type, water.clone(), System.currentTimeMillis() + offerSeconds() * 1000L));
        PlayerData data = plugin.data().get(player.getUniqueId());
        Currency c = Reward.PEARLS.currency();
        String worth = data == null ? "" : " <gray>Worth up to " + c.tag() + Format.compact(worth(player, data) * 1.25) + " " + c.symbol() + " <gray>Spirit Pearls.";
        player.showTitle(Title.title(Text.parse("<gradient:#5EE6B0:#69F0AE><bold>🎣 MINIGAME!</bold></gradient>"),
                Text.parse(type.styled() + " <dark_gray>• <white>Sneak <gray>to play"),
                Title.Times.times(Duration.ofMillis(150), Duration.ofMillis(2500), Duration.ofMillis(400))));
        Text.send(plugin, player, "<#5EE6B0>🎣 A fishing minigame appeared: " + type.styled() + "<gray>! <white>Sneak<gray> or "
                + "<click:run_command:'/fishgame play'><hover:show_text:'<gray>Start " + type.display + "'><#69F0AE><bold>[PLAY]</bold></hover></click>"
                + " <gray>within " + offerSeconds() + "s." + worth);
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.4f);
        Bukkit.getScheduler().runTaskLater(plugin, () -> player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.8f, 1.9f), 3L);
    }

    /** Starts the minigame you were offered. */
    public void play(Player player) {
        UUID id = player.getUniqueId();
        if (games.containsKey(id)) {
            Text.send(plugin, player, "<red>You're already playing a minigame!");
            return;
        }
        Offer offer = offers.remove(id);
        if (offer == null || offer.expires() < System.currentTimeMillis()) {
            Text.send(plugin, player, "<red>No minigame to play right now. <gray>They show up now and then while you fish in the pond.");
            return;
        }
        begin(player, offer.type(), offer.water());
    }

    /** Admin/testing: starts a game straight away. */
    public void begin(Player player, Type type, Location water) {
        UUID id = player.getUniqueId();
        offers.remove(id);
        Game old = games.remove(id);
        if (old != null) old.cleanup();
        Game game = switch (type) {
            case REEL -> new ReelGame(player, water);
            case JUMP -> new JumpGame(player, water);
            case FRENZY -> new FrenzyGame(player, water);
        };
        games.put(id, game);
        player.showTitle(Title.title(Text.parse(type.styled()), Text.parse("<gray>" + type.help),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2000), Duration.ofMillis(300))));
        Text.send(plugin, player, type.styled() + " <dark_gray>» <gray>" + type.help);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.6f, 1.6f);
        game.begin();
    }

    public boolean playing(Player player) { return games.containsKey(player.getUniqueId()); }

    /**
     * Pearls a 100% game pays: your average Pearls per catch x the catches you'd make in reward-minutes (2) of
     * fishing. Before 5 catches it works it out from your fish tier and multis instead.
     */
    public double worth(Player player, PlayerData data) {
        double[] a = average.get(player.getUniqueId());
        double perCatch;
        if (a != null && a[1] >= 5) {
            perCatch = a[0];
        } else {
            var tier = plugin.selectors().selected(data, ToolMode.ROD);
            perCatch = tier.reward(Reward.PEARLS) * plugin.rewards().mods(data, ToolMode.ROD).factor(Reward.PEARLS)
                    * plugin.multipliers().total(data, Reward.PEARLS) * plugin.autoFishing().eventMulti();
        }
        double minutes = cfg().getDouble(key("reward-minutes"), 2.0);
        double catches = minutes * 1200.0 / plugin.autoFishing().averageInterval(player);
        return Math.max(0, perCatch * catches);
    }

    // ------------------------------------------------------------------ the loop

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Offer>> oi = offers.entrySet().iterator();
        while (oi.hasNext()) {
            Map.Entry<UUID, Offer> e = oi.next();
            if (e.getValue().expires() >= now) continue;
            oi.remove();
            Player p = Bukkit.getPlayer(e.getKey());
            if (p != null) Text.send(plugin, p, "<gray>The " + e.getValue().type().styled() + " <gray>minigame swam away...");
        }
        for (Game g : new ArrayList<>(games.values())) {
            if (!g.player.isOnline()) {
                games.remove(g.player.getUniqueId());
                g.cleanup();
                continue;
            }
            g.age++;
            g.tick();
            if (g.done || g.age >= g.length) finish(g);
        }
    }

    private void finish(Game g) {
        Player player = g.player;
        if (games.get(player.getUniqueId()) != g) return;
        games.remove(player.getUniqueId());
        g.cleanup();
        cooldown.put(player.getUniqueId(), System.currentTimeMillis() + cfg().getLong(key("cooldown-seconds"), 150) * 1000L);
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        double fraction = Math.max(0, Math.min(1.25, g.fraction()));
        double pearls = worth(player, data) * fraction;
        Currency c = Reward.PEARLS.currency();
        if (pearls > 0) data.add(c, pearls);
        String head = fraction >= 1.25 ? "<gradient:#FFD740:#FF6E40><bold>PERFECT!</bold></gradient>"
                : fraction >= 1 ? "<#69F0AE><bold>NICE CATCH!</bold>"
                : fraction > 0 ? "<#FFD740><bold>NOT BAD!</bold>" : "<red><bold>IT GOT AWAY!</bold>";
        String got = pearls > 0 ? c.tag() + "+" + Format.compact(pearls) + " " + c.symbol() + " <gray>Spirit Pearls" : "<gray>No Spirit Pearls this time";
        player.showTitle(Title.title(Text.parse(head), Text.parse(got),
                Title.Times.times(Duration.ofMillis(100), Duration.ofMillis(2200), Duration.ofMillis(500))));
        Text.send(plugin, player, g.type.styled() + " <dark_gray>» <white>" + g.result() + " <dark_gray>(" + Math.round(fraction * 100) + "%) <dark_gray>» " + got);
        player.playSound(player.getLocation(), fraction >= 1 ? Sound.UI_TOAST_CHALLENGE_COMPLETE : fraction > 0 ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_VILLAGER_NO,
                0.7f, fraction >= 1 ? 1.3f : 1f);
    }

    // ------------------------------------------------------------------ input

    @EventHandler(priority = EventPriority.LOW)
    public void onLeftClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_AIR && event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        Game g = games.get(event.getPlayer().getUniqueId());
        if (g == null) return;
        if (g instanceof ReelGame || g instanceof JumpGame) event.setCancelled(true);
        g.leftClick();
    }

    @EventHandler(ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Offer offer = offers.get(event.getPlayer().getUniqueId());
        if (offer != null && !games.containsKey(event.getPlayer().getUniqueId())) play(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        offers.remove(id);
        average.remove(id);
        Game g = games.remove(id);
        if (g != null) g.cleanup();
    }

    @EventHandler
    public void onWorld(PlayerChangedWorldEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        offers.remove(id);
        Game g = games.get(id);
        if (g != null) g.done = true;
    }

    // ------------------------------------------------------------------ helpers

    /** A fish item: the 3D rarity fish with the pack, or a vanilla fish. */
    private ItemStack fishItem(FishRarity r) {
        String model = plugin.models().crateItem("fish/" + r.id());
        Material fallback = switch (r) {
            case COMMON -> Material.COD;
            case UNCOMMON, RARE -> Material.SALMON;
            default -> Material.TROPICAL_FISH;
        };
        ItemStack item = new ItemStack(model != null ? Material.COD : fallback);
        if (model != null) plugin.models().apply(item, model);
        return item;
    }

    private static FishRarity smallFish() {
        FishRarity[] small = {FishRarity.COMMON, FishRarity.UNCOMMON, FishRarity.RARE, FishRarity.EPIC};
        return small[ThreadLocalRandom.current().nextInt(small.length)];
    }

    private static int color(FishRarity r) { return Integer.parseInt(r.color.substring(1), 16); }

    // ================================================================== games

    private abstract class Game {
        final Player player;
        final Type type;
        final Location water;
        final int length;
        final BossBar bar;
        int age;
        boolean done;

        Game(Player player, Type type, Location water, int seconds) {
            this.player = player;
            this.type = type;
            this.water = water.clone();
            this.length = seconds * 20;
            this.bar = BossBar.bossBar(Component.empty(), 1f, type.bar, BossBar.Overlay.PROGRESS);
        }

        void begin() { player.showBossBar(bar); }

        abstract void tick();

        void leftClick() { }

        /** 0 = nothing, 1 = a full reward, up to 1.25 for a great game. */
        abstract double fraction();

        abstract String result();

        void cleanup() { player.hideBossBar(bar); }

        float timeLeft() { return Math.max(0f, Math.min(1f, 1f - (float) age / length)); }

        void bar(String mini) {
            bar.name(Text.MM.deserialize(mini));
            bar.progress(timeLeft());
        }
    }

    // ------------------------------------------------------------------ Reel Rush

    /** A ◆ sweeps along a bar: left-click while it's in the green zone. 5 reels win, 3 misses lose. */
    private final class ReelGame extends Game {
        static final int CELLS = 27, GOAL = 5, MAX_MISSES = 3;
        double pos;
        double speed = 0.6;
        int dir = 1;
        int zoneStart, zoneSize;
        int hits, misses, wait;

        ReelGame(Player player, Location water) {
            super(player, Type.REEL, water, 20);
            newZone();
        }

        void newZone() {
            zoneSize = Math.max(3, 7 - hits);
            int start;
            do {
                start = ThreadLocalRandom.current().nextInt(1, CELLS - zoneSize - 1);
            } while (Math.abs(start + zoneSize / 2.0 - pos) < 4); // never right under the ◆
            zoneStart = start;
        }

        @Override
        void tick() {
            pos += speed * dir;
            if (pos >= CELLS - 1) { pos = CELLS - 1; dir = -1; }
            if (pos <= 0) { pos = 0; dir = 1; }
            if (wait > 0) wait--;
            if (age % 10 == 0) water.getWorld().spawnParticle(Particle.SPLASH, water, 8, 0.25, 0.05, 0.25, 0.1);
            int at = (int) Math.round(pos);
            StringBuilder sb = new StringBuilder("<dark_gray>[");
            for (int i = 0; i < CELLS; i++) {
                boolean zone = i >= zoneStart && i < zoneStart + zoneSize;
                if (i == at) sb.append(zone ? "<#FFFFFF><bold>◆</bold>" : "<#FF5252><bold>◆</bold>");
                else sb.append(zone ? "<#69F0AE>▌" : "<#37474F>▌");
            }
            sb.append("<dark_gray>]  <white>").append(hits).append("<gray>/").append(GOAL).append(" reels  ");
            for (int i = 0; i < MAX_MISSES; i++) sb.append(i < misses ? "<red>✖" : "<dark_gray>✖");
            bar(sb.toString());
        }

        @Override
        void leftClick() {
            if (wait > 0 || done) return;
            wait = 4;
            int at = (int) Math.round(pos);
            if (at >= zoneStart && at < zoneStart + zoneSize) {
                hits++;
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.9f, 0.8f + hits * 0.2f);
                water.getWorld().spawnParticle(Particle.SPLASH, water.clone().add(0, 0.3, 0), 25, 0.3, 0.2, 0.3, 0.2);
                water.getWorld().spawnParticle(Particle.BUBBLE_POP, water, 10, 0.3, 0.1, 0.3, 0.05);
                speed += 0.13;
                if (hits >= GOAL) done = true;
                else newZone();
            } else {
                misses++;
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 0.9f, 0.6f);
                if (misses >= MAX_MISSES) done = true;
            }
        }

        @Override
        double fraction() {
            if (hits >= GOAL) return misses == 0 ? 1.25 : 1.0;
            return (double) hits / GOAL;
        }

        @Override
        String result() {
            return hits + "/" + GOAL + " reels" + (hits >= GOAL && misses == 0 ? " <gold>no misses!" : "");
        }
    }

    // ------------------------------------------------------------------ Jumping Fish

    /** Fish leap out of the water around your bobber: left-click them mid-air. Golden fish count double. */
    private final class JumpGame extends Game {
        static final int GOAL = 8;
        final List<Jumper> fish = new ArrayList<>();
        int score, nextSpawn = 15;

        final class Jumper {
            final ItemDisplay display;
            final Location from, to;
            final int duration;
            final double peak;
            final boolean gold;
            int t;

            Jumper(ItemDisplay display, Location from, Location to, int duration, double peak, boolean gold) {
                this.display = display;
                this.from = from;
                this.to = to;
                this.duration = duration;
                this.peak = peak;
                this.gold = gold;
            }

            Vector at(int time) {
                double f = Math.max(0, Math.min(1, time / (double) duration));
                Vector a = from.toVector(), b = to.toVector();
                return a.clone().add(b.subtract(a).multiply(f)).add(new Vector(0, 4 * peak * f * (1 - f), 0));
            }

            Location place() {
                Vector p = at(t), next = at(t + 1);
                Vector d = next.clone().subtract(p);
                Location l = p.toLocation(from.getWorld());
                double horiz = Math.hypot(d.getX(), d.getZ());
                l.setYaw((float) Math.toDegrees(Math.atan2(-d.getX(), d.getZ())));
                l.setPitch((float) -Math.toDegrees(Math.atan2(d.getY(), Math.max(1e-4, horiz))));
                return l;
            }
        }

        JumpGame(Player player, Location water) {
            super(player, Type.JUMP, water, 25);
        }

        Location waterSpot(Location near, double min, double max) {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            for (int i = 0; i < 14; i++) {
                double ang = r.nextDouble() * Math.PI * 2, dist = min + r.nextDouble() * (max - min);
                Location l = near.clone().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
                l.setY(water.getY());
                Block b = l.getBlock();
                if (b.getType() == Material.WATER || b.getRelative(BlockFace.DOWN).getType() == Material.WATER) return l;
            }
            return null;
        }

        void spawn() {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            Location from = waterSpot(water, 0.5, 4.5);
            if (from == null) from = water.clone();
            Location to = waterSpot(from, 1.5, 3.2);
            if (to == null) {
                double ang = r.nextDouble() * Math.PI * 2;
                to = from.clone().add(Math.cos(ang) * 2, 0, Math.sin(ang) * 2);
            }
            boolean gold = r.nextDouble() < 0.15;
            FishRarity rarity = gold ? FishRarity.LEGENDARY : smallFish();
            int duration = Math.max(16, 30 - age / 50) + r.nextInt(6);
            double peak = 1.8 + r.nextDouble() * 1.2;
            ItemStack item = fishItem(rarity);
            float size = gold ? 0.85f : 0.7f;
            Location start = from.clone();
            ItemDisplay d = from.getWorld().spawn(start, ItemDisplay.class, e -> {
                e.setPersistent(false);
                e.setVisibleByDefault(false);
                e.setItemStack(item);
                e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
                e.setBillboard(Display.Billboard.FIXED);
                e.setTeleportDuration(2);
                e.setBrightness(new Display.Brightness(15, 15));
                e.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf()));
                if (gold) {
                    e.setGlowing(true);
                    e.setGlowColorOverride(Color.fromRGB(color(FishRarity.LEGENDARY)));
                }
            });
            player.showEntity(plugin, d);
            fish.add(new Jumper(d, from, to, duration, peak, gold));
            from.getWorld().spawnParticle(Particle.SPLASH, from, 14, 0.2, 0.05, 0.2, 0.15);
            player.playSound(from, Sound.ENTITY_FISH_SWIM, 0.8f, 1.2f);
        }

        @Override
        void tick() {
            if (age < length - 30 && --nextSpawn <= 0 && fish.size() < 3) {
                spawn();
                nextSpawn = Math.max(8, 22 - age / 40) + ThreadLocalRandom.current().nextInt(10);
            }
            Iterator<Jumper> it = fish.iterator();
            while (it.hasNext()) {
                Jumper j = it.next();
                j.t++;
                if (j.t >= j.duration || !j.display.isValid()) {
                    j.to.getWorld().spawnParticle(Particle.SPLASH, j.to, 12, 0.2, 0.05, 0.2, 0.12);
                    j.display.remove();
                    it.remove();
                    continue;
                }
                j.display.teleport(j.place());
            }
            bar("<#69F0AE><bold>Jumping Fish</bold> <dark_gray>• <white>" + score + "<gray>/" + GOAL + " fish"
                    + (score >= GOAL ? " <gold>Bonus!" : "") + " <dark_gray>• <gray>Golden fish count double");
            if (score >= Math.ceil(GOAL * 1.25)) done = true;
        }

        @Override
        void leftClick() {
            Location eye = player.getEyeLocation();
            Vector origin = eye.toVector(), dir = eye.getDirection().normalize();
            Jumper best = null;
            double bestAlong = Double.MAX_VALUE;
            for (Jumper j : fish) {
                // the client sees the fish a tick or two late: check where it was too
                for (int back = 0; back <= 4; back += 2) {
                    Vector v = j.at(j.t - back).subtract(origin);
                    double along = v.dot(dir);
                    if (along < 0 || along > 24) continue;
                    double off = v.clone().subtract(dir.clone().multiply(along)).length();
                    if (off <= 0.85 + along * 0.02 && along < bestAlong) {
                        best = j;
                        bestAlong = along;
                    }
                }
            }
            if (best == null) return;
            fish.remove(best);
            Location at = best.at(best.t).toLocation(water.getWorld());
            best.display.remove();
            score += best.gold ? 2 : 1;
            at.getWorld().spawnParticle(Particle.SPLASH, at, 20, 0.2, 0.2, 0.2, 0.2);
            at.getWorld().spawnParticle(Particle.CRIT, at, 12, 0.2, 0.2, 0.2, 0.3);
            if (best.gold) at.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, at, 20, 0.2, 0.2, 0.2, 0.3);
            player.playSound(player.getLocation(), best.gold ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                    0.8f, 1.0f + Math.min(1f, score * 0.08f));
        }

        @Override
        double fraction() { return (double) score / GOAL; }

        @Override
        String result() { return score + " fish hit"; }

        @Override
        void cleanup() {
            super.cleanup();
            for (Jumper j : fish) j.display.remove();
            fish.clear();
        }
    }

    // ------------------------------------------------------------------ Fish Frenzy

    /** A menu full of water: fish pop up and swim away. Click them; golden fish +3, pufferfish -2. */
    private final class FrenzyGame extends Game {
        static final int GOAL = 20;
        final FishFrenzyMenu menu;
        final int[] kind = new int[FishFrenzyMenu.SIZE];   // 0 water, 1 fish, 2 golden, 3 pufferfish
        final int[] life = new int[FishFrenzyMenu.SIZE];
        int score, caught, nextSpawn = 10;

        FrenzyGame(Player player, Location water) {
            super(player, Type.FRENZY, water, 20);
            menu = new FishFrenzyMenu(plugin, player, this::click);
        }

        @Override
        void begin() {
            super.begin();
            menu.open();
        }

        boolean open() {
            return player.getOpenInventory().getTopInventory().getHolder(false) == menu;
        }

        void place() {
            ThreadLocalRandom r = ThreadLocalRandom.current();
            for (int tries = 0; tries < 20; tries++) {
                int slot = r.nextInt(FishFrenzyMenu.SIZE);
                if (kind[slot] != 0) continue;
                double roll = r.nextDouble();
                int k = roll < 0.1 ? 2 : roll < 0.27 ? 3 : 1;
                kind[slot] = k;
                life[slot] = Math.max(12, 30 - age / 25) + r.nextInt(8);
                ItemStack item = switch (k) {
                    case 2 -> named(fishItem(FishRarity.LEGENDARY), "<#FFD740><bold>" + FishRarity.LEGENDARY.name(cfg()) + "</bold> <white>+3");
                    case 3 -> named(new ItemStack(Material.PUFFERFISH), "<#FF5252><bold>Pufferfish!</bold> <gray>Don't click: <red>-2");
                    default -> {
                        FishRarity fr = smallFish();
                        yield named(fishItem(fr), "<" + fr.color + ">" + fr.name(cfg()) + " <white>+1");
                    }
                };
                menu.show(slot, item);
                return;
            }
        }

        ItemStack named(ItemStack item, String name) {
            item.editMeta(m -> m.displayName(Text.item(name)));
            return item;
        }

        void click(int slot) {
            if (done || slot < 0 || slot >= FishFrenzyMenu.SIZE) return;
            int k = kind[slot];
            if (k == 0) return;
            kind[slot] = 0;
            menu.show(slot, null);
            if (k == 3) {
                score = Math.max(0, score - 2);
                player.playSound(player.getLocation(), Sound.ENTITY_PUFFER_FISH_STING, 0.9f, 1f);
                return;
            }
            caught++;
            score += k == 2 ? 3 : 1;
            player.playSound(player.getLocation(), k == 2 ? Sound.ENTITY_PLAYER_LEVELUP : Sound.ENTITY_EXPERIENCE_ORB_PICKUP,
                    0.7f, 1.0f + Math.min(1f, score * 0.04f));
        }

        @Override
        void tick() {
            if (age > 2 && !open()) { // closed the menu: the game ends with what you have
                done = true;
                return;
            }
            for (int i = 0; i < FishFrenzyMenu.SIZE; i++) {
                if (kind[i] == 0) continue;
                if (--life[i] <= 0) {
                    kind[i] = 0;
                    menu.show(i, null);
                }
            }
            if (age < length - 10 && --nextSpawn <= 0) {
                place();
                if (age > 120 && ThreadLocalRandom.current().nextDouble() < 0.4) place();
                nextSpawn = Math.max(4, 11 - age / 50);
            }
            bar("<#FFD740><bold>Fish Frenzy</bold> <dark_gray>• <white>" + score + "<gray>/" + GOAL + " points"
                    + (score >= GOAL ? " <gold>Bonus!" : "") + " <dark_gray>• <gray>Golden +3, <red>Pufferfish -2");
        }

        @Override
        double fraction() { return (double) score / GOAL; }

        @Override
        String result() { return score + " points (" + caught + " fish)"; }

        @Override
        void cleanup() {
            super.cleanup();
            if (open()) player.closeInventory();
        }
    }
}
