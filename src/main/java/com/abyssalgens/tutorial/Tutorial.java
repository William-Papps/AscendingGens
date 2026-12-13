package com.abyssalgens.tutorial;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Region;
import com.abyssalgens.island.GenStack;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Text;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

/**
 * 16C: the new-player tutorial. Offered on a player's first join (start or skip), or any time with /tutorial.
 * Each step has a boss bar with an arrow and the distance to where to go, a floating "Here!" marker
 * only that player sees, and a short particle trail. Steps finish by themselves when the player does them
 * (polled every half second, or triggered by menus and commands). Any step can be skipped.
 */
public final class Tutorial implements Listener {

    private static final String[] ARROWS = {"⬆", "⬈", "➡", "⬊", "⬇", "⬋", "⬅", "⬉"};

    /** Where the arrow points for a step (null = nowhere, e.g. a command). */
    private interface Target extends BiFunction<Tutorial, Player, Location> { }

    private enum Step {
        ISLAND("Create your domain", "<gray>Your domain is where your generators make Spirit Stones.",
                "<gray>Click <click:run_command:'/is'><#5EE6B0><u>/is</u></#5EE6B0></click><gray> and create one, then go there.", "/is", null),
        SHOP("Look at the Shop", "<gray>The Shop sells generators, blocks and Sell Wands.",
                "<gray>Click <click:run_command:'/shop'><#5EE6B0><u>/shop</u></#5EE6B0></click><gray> to open it.", "/shop", null),
        BUY_GEN("Buy a generator", "<gray>Generators make drops worth Spirit Stones, all the time.",
                "<gray>In <click:run_command:'/gens'><#5EE6B0><u>/gens</u></#5EE6B0></click><gray> buy the first generator.", "/gens", null),
        PLACE_GEN("Place your generator", "<gray>Place the generator anywhere on your domain.",
                "<gray>It drops items on top: walk over them, then <white>/sell<gray>.", "/is", (t, p) -> t.islandHome(p)),
        STACK_GEN("Stack your generators", "<gray>Generators of the same tier stack into one block.",
                "<gray>Buy another one and right-click your generator with it.", "/gens", (t, p) -> t.firstGen(p)),
        UPGRADE_GEN("Upgrade a generator", "<gray>Better generators make more Spirit Stones.",
                "<gray>Right-click your generator and click <white>Upgrade<gray>.", null, (t, p) -> t.firstGen(p)),
        COLLECTOR("Open your Collector", "<gray>While you're away, drops go into the Infinite Collector.",
                "<gray>Right-click it to sell them or turn on auto-sell.", "/collector", null),
        GO_MINE("Go to the Mine", "<gray>Mining with your Omnitool gives <#4FC3F7>Qi<gray> for enchants.",
                "<gray>Follow the arrow, or click <click:run_command:'/mine'><#5EE6B0><u>/mine</u></#5EE6B0></click><gray>.", "/mine", (t, p) -> t.center(p, "mine")),
        MINE("Mine 25 blocks", "<gray>Every block pays <#4FC3F7>Qi<gray>. Spend them on enchants:",
                "<gray>right-click your Omnitool and pick Enchants.", null, (t, p) -> t.center(p, "mine")),
        GO_FARM("Go to the Farm", "<gray>Farming gives <#3DDC84>Insight<gray>. Insight gives Levels, and Levels let you prestige.",
                "<gray>Follow the arrow, or click <click:run_command:'/farm'><#5EE6B0><u>/farm</u></#5EE6B0></click><gray>.", "/farm", (t, p) -> t.center(p, "farm")),
        FARM("Harvest 25 crops", "<gray>Hit crops with your Omnitool (it turns into a hoe by itself).",
                "<gray>Watch your Level go up on the XP bar.", null, (t, p) -> t.center(p, "farm")),
        PRESTIGE("Learn about Prestige", "<gray>At a high enough Level you can <white>Prestige<gray>: rewards x1.01 each time,",
                "<gray>better ores, crops and fish, and Gen Slots. Click <click:run_command:'/prestige'><#5EE6B0><u>/prestige</u></#5EE6B0></click><gray>.", "/prestige", null),
        GO_LAKE("Go to the Lake", "<gray>Fishing gives <#C77DFF>Spirit Pearls<gray>, which hatch pets.",
                "<gray>Follow the arrow, or click <click:run_command:'/lake'><#5EE6B0><u>/lake</u></#5EE6B0></click><gray>.", "/lake", (t, p) -> t.center(p, "pond")),
        FISH("Catch 5 fish", "<gray>Right-click the water with your Omnitool once:",
                "<gray>it keeps catching by itself.", null, (t, p) -> t.center(p, "pond")),
        PET_EGG("Visit the Pet Egg", "<gray>Spend Spirit Pearls on the big egg by the lake to hatch pets.",
                "<gray>Click the egg to open it.", null, (t, p) -> t.egg(p)),
        PETS("Look at your pets", "<gray>Pets boost your Qi and Spirit Stones. Equip your best ones,",
                "<gray>and forge duplicates into stronger pets. Click <click:run_command:'/pets'><#5EE6B0><u>/pets</u></#5EE6B0></click><gray>.", "/pets", null);

        final String title, line1, line2, command;
        final Target target;

        Step(String title, String line1, String line2, String command, Target target) {
            this.title = title;
            this.line1 = line1;
            this.line2 = line2;
            this.command = command;
            this.target = target;
        }
    }

    private static final Step[] STEPS = Step.values();
    private static final int COUNT_GOAL_BLOCKS = 25, COUNT_GOAL_CROPS = 25, COUNT_GOAL_FISH = 5;

    private final AbyssalGens plugin;
    private final Map<UUID, BossBar> bars = new HashMap<>();
    private final Map<UUID, TextDisplay> markers = new HashMap<>();
    /** Stat values when a counting step started. */
    private final Map<UUID, Long> baseline = new HashMap<>();
    private BukkitTask task;
    private int tick;

    public Tutorial(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void start() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 20L, 10L);
        for (Player p : Bukkit.getOnlinePlayers()) resume(p);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        for (UUID id : new java.util.ArrayList<>(bars.keySet())) clear(id);
    }

    // ------------------------------------------------------------------ public api

    public boolean active(PlayerData data) {
        return data != null && !data.tutorialDone() && data.tutorialStep() >= 0 && data.tutorialStep() < STEPS.length;
    }

    /** Starts (or restarts) the tutorial from step 1. */
    public void begin(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        data.tutorialDone(false);
        player.sendMessage(Text.parse("<gradient:#7DF0C4:#B388FF><bold>✦ TUTORIAL ✦</bold></gradient> <gray>Follow the arrow at the top of your screen."
                + " <click:run_command:'/tutorial skip'><red>[Quit]</red></click>"));
        go(player, data, 0);
    }

    /** Ends it without finishing (no more offers). */
    public void skip(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        data.tutorialDone(true);
        data.tutorialStep(-1);
        clear(player.getUniqueId());
        Text.send(plugin, player, "<gray>Tutorial skipped. Start it again any time with <click:run_command:'/tutorial'><#5EE6B0><u>/tutorial</u></#5EE6B0></click><gray>.");
    }

    /** Skips just the current step. */
    public void next(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (!active(data)) {
            Text.send(plugin, player, "<gray>You're not doing the tutorial. Start it with <#5EE6B0>/tutorial<gray>.");
            return;
        }
        complete(player, data, false);
    }

    /** Called by menus and commands: "shop", "collector", "prestige", "egg", "pets". */
    public void trigger(Player player, String what) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (!active(data)) return;
        Step step = STEPS[data.tutorialStep()];
        boolean hit = switch (step) {
            case SHOP -> what.equals("shop");
            case COLLECTOR -> what.equals("collector");
            case PRESTIGE -> what.equals("prestige");
            case PET_EGG -> what.equals("egg");
            case PETS -> what.equals("pets");
            default -> false;
        };
        // run after the menu has opened so the chat line shows under it
        if (hit) Bukkit.getScheduler().runTask(plugin, () -> {
            PlayerData d = plugin.data().get(player.getUniqueId());
            if (active(d) && d.tutorialStep() == step.ordinal()) complete(player, d, true);
        });
    }

    // ------------------------------------------------------------------ flow

    private void go(Player player, PlayerData data, int index) {
        if (index >= STEPS.length) {
            finish(player, data);
            return;
        }
        data.tutorialStep(index);
        Step step = STEPS[index];
        baseline.put(player.getUniqueId(), stat(data, step));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.7f, 1.4f);
        player.sendMessage(Text.parse(""));
        player.sendMessage(Text.parse("<gradient:#7DF0C4:#B388FF><bold>Tutorial " + (index + 1) + "/" + STEPS.length
                + ":</bold></gradient> <white><bold>" + step.title));
        player.sendMessage(Text.parse(" " + step.line1));
        player.sendMessage(Text.parse(" " + step.line2));
        player.sendMessage(Text.parse(" <click:run_command:'/tutorial next'><yellow>[Skip this step]</yellow></click>"
                + " <click:run_command:'/tutorial skip'><red>[Quit tutorial]</red></click>"));
        removeMarker(player.getUniqueId());
        update(player, data);
    }

    private void complete(Player player, PlayerData data, boolean done) {
        if (done) {
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.2f);
            player.sendActionBar(Text.parse("<green>✔ " + STEPS[data.tutorialStep()].title));
        }
        go(player, data, data.tutorialStep() + 1);
    }

    private void finish(Player player, PlayerData data) {
        data.tutorialDone(true);
        data.tutorialStep(-1);
        clear(player.getUniqueId());
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
        player.showTitle(net.kyori.adventure.title.Title.title(
                Text.parse("<gradient:#7DF0C4:#B388FF><bold>TUTORIAL DONE!"),
                Text.parse("<gray>May your Dao flourish!")));
        player.sendMessage(Text.parse(""));
        player.sendMessage(Text.parse("<gradient:#7DF0C4:#B388FF><bold>✦ You finished the tutorial! ✦"));
        player.sendMessage(Text.parse(" <gray>Generators → <#3DDC84>Spirit Stones<gray>  ·  Mining → <#4FC3F7>Qi<gray>  ·  Farming → <#3DDC84>Insight<gray>  ·  Fishing → <#C77DFF>Spirit Pearls"));
        player.sendMessage(Text.parse(" <gray>Everything is in the <white>Menu compass<gray> (hotbar slot 9). Replay with <#5EE6B0>/tutorial<gray>."));
    }

    /** Join: offer it to new players, or bring back the boss bar for players in the middle of it. */
    private void resume(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || data.tutorialDone()) return;
        if (active(data)) {
            baseline.put(player.getUniqueId(), stat(data, STEPS[data.tutorialStep()]));
            update(player, data);
            return;
        }
        player.sendMessage(Text.parse(""));
        player.sendMessage(Text.parse("<gradient:#7DF0C4:#B388FF><bold>✦ Welcome to AscendingGens! ✦"));
        player.sendMessage(Text.parse(" <gray>New here? A quick tutorial shows you around: your domain, the shop, the worlds, prestige and pets."));
        player.sendMessage(Text.parse(" <click:run_command:'/tutorial start'><hover:show_text:'<gray>Start the tutorial'><green><bold>[Start Tutorial]</bold></green></hover></click>"
                + "   <click:run_command:'/tutorial skip'><hover:show_text:'<gray>You can start it later with /tutorial'><red>[Skip]</red></hover></click>"));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> { if (player.isOnline()) resume(player); }, 60L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clear(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ the loop

    private void update() {
        tick++;
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (!active(data)) {
                if (bars.containsKey(player.getUniqueId())) clear(player.getUniqueId());
                continue;
            }
            if (done(player, data, STEPS[data.tutorialStep()])) complete(player, data, true);
            else update(player, data);
        }
    }

    private boolean done(Player player, PlayerData data, Step step) {
        Island island = plugin.islands().islandOf(player.getUniqueId());
        long base = baseline.getOrDefault(player.getUniqueId(), 0L);
        return switch (step) {
            case ISLAND -> island != null && plugin.islands().islandOfWorld(player.getWorld()) == island;
            case BUY_GEN -> (island != null && !island.gens().isEmpty()) || hasGenItem(player);
            case PLACE_GEN -> island != null && !island.gens().isEmpty();
            case STACK_GEN -> island != null && island.gens().stream().anyMatch(s -> s.amount() >= 2);
            case UPGRADE_GEN -> island != null && island.gens().stream().anyMatch(s -> s.tier() >= 2);
            case GO_MINE -> near(player, "mine");
            case GO_FARM -> near(player, "farm");
            case GO_LAKE -> near(player, "pond");
            case MINE -> data.blocksMined() - base >= COUNT_GOAL_BLOCKS;
            case FARM -> data.cropsHarvested() - base >= COUNT_GOAL_CROPS;
            case FISH -> data.fishCaught() - base >= COUNT_GOAL_FISH;
            default -> false; // triggered by menus / commands
        };
    }

    private long stat(PlayerData data, Step step) {
        return switch (step) {
            case MINE -> data.blocksMined();
            case FARM -> data.cropsHarvested();
            case FISH -> data.fishCaught();
            default -> 0;
        };
    }

    private String progress(Player player, PlayerData data, Step step) {
        long base = baseline.getOrDefault(player.getUniqueId(), 0L);
        return switch (step) {
            case MINE -> " <white>" + Math.min(COUNT_GOAL_BLOCKS, data.blocksMined() - base) + "/" + COUNT_GOAL_BLOCKS;
            case FARM -> " <white>" + Math.min(COUNT_GOAL_CROPS, data.cropsHarvested() - base) + "/" + COUNT_GOAL_CROPS;
            case FISH -> " <white>" + Math.min(COUNT_GOAL_FISH, data.fishCaught() - base) + "/" + COUNT_GOAL_FISH;
            default -> "";
        };
    }

    private void update(Player player, PlayerData data) {
        int index = data.tutorialStep();
        Step step = STEPS[index];
        Location target = step.target == null ? null : step.target.apply(this, player);
        if (target != null && target.getWorld() != player.getWorld()) target = null;

        StringBuilder title = new StringBuilder("<#B388FF><bold>Tutorial " + (index + 1) + "/" + STEPS.length + "</bold> <dark_gray>» <white>" + step.title);
        title.append(progress(player, data, step));
        if (target != null) {
            double dist = player.getLocation().distance(target);
            if (dist > 3) title.append("  <#5EE6B0><bold>").append(arrow(player, target)).append("</bold> <gray>").append((int) dist).append("m");
            else title.append("  <green>You're here!");
        } else if (step.command != null) {
            title.append("  <gray>(").append(step.command).append(")");
        }
        BossBar bar = bars.computeIfAbsent(player.getUniqueId(), id -> {
            BossBar b = BossBar.bossBar(Text.parse(""), 0f, BossBar.Color.PURPLE, BossBar.Overlay.NOTCHED_20);
            player.showBossBar(b);
            return b;
        });
        bar.name(Text.parse(title.toString()));
        bar.progress((float) Math.min(1, (index + 0.0) / STEPS.length));

        if (target == null) {
            removeMarker(player.getUniqueId());
            return;
        }
        marker(player, target, step.title);
        trail(player, target);
    }

    // ------------------------------------------------------------------ arrows

    private static String arrow(Player player, Location target) {
        Location eye = player.getLocation();
        double dx = target.getX() - eye.getX(), dz = target.getZ() - eye.getZ();
        double yawTo = Math.toDegrees(Math.atan2(-dx, dz));
        double diff = ((yawTo - eye.getYaw()) % 360 + 540) % 360 - 180; // -180..180, positive = to the right
        int index = (int) Math.round(diff / 45.0);
        return ARROWS[((index % 8) + 8) % 8];
    }

    /** A short dotted line from the player towards the target (only they see it). */
    private void trail(Player player, Location target) {
        if (tick % 2 != 0) return;
        Location from = player.getLocation().add(0, 1.1, 0);
        Vector dir = target.clone().add(0, 0.5, 0).toVector().subtract(from.toVector());
        double dist = dir.length();
        if (dist < 4) return;
        dir.normalize();
        Particle.DustOptions dust = new Particle.DustOptions(Color.fromRGB(0x00, 0xE5, 0xFF), 1.1f);
        for (double d = 1.5; d <= Math.min(7.5, dist - 1); d += 1.0) {
            player.spawnParticle(Particle.DUST, from.clone().add(dir.clone().multiply(d)), 1, 0, 0, 0, 0, dust);
        }
    }

    /** A floating "▼ step" text above the target that only this player can see. */
    private void marker(Player player, Location target, String text) {
        Location at = target.clone().add(0, 3, 0);
        TextDisplay display = markers.get(player.getUniqueId());
        if (display != null && display.isValid() && display.getWorld() == at.getWorld()) {
            if (display.getLocation().distanceSquared(at) > 0.25) display.teleport(at);
            return;
        }
        removeMarker(player.getUniqueId());
        World world = at.getWorld();
        if (world == null || !world.isChunkLoaded(at.getBlockX() >> 4, at.getBlockZ() >> 4)) return;
        TextDisplay spawned = world.spawn(at, TextDisplay.class, d -> {
            d.setPersistent(false);
            d.setVisibleByDefault(false);
            d.text(Text.parse("<gradient:#7DF0C4:#B388FF><bold>" + text + "</bold></gradient>\n<#5EE6B0><bold>▼ ▼ ▼"));
            d.setBillboard(Display.Billboard.CENTER);
            d.setAlignment(TextDisplay.TextAlignment.CENTER);
            d.setShadowed(true);
            d.setSeeThrough(true);
            d.setDefaultBackground(false);
            d.setBackgroundColor(Color.fromARGB(90, 0, 0, 0));
            d.setViewRange(4f);
            d.setTransformation(new org.bukkit.util.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(),
                    new org.joml.Vector3f(1.6f, 1.6f, 1.6f), new org.joml.Quaternionf()));
        });
        player.showEntity(plugin, spawned);
        markers.put(player.getUniqueId(), spawned);
    }

    private void removeMarker(UUID id) {
        TextDisplay old = markers.remove(id);
        if (old != null) old.remove();
    }

    private void clear(UUID id) {
        removeMarker(id);
        baseline.remove(id);
        BossBar bar = bars.remove(id);
        Player player = Bukkit.getPlayer(id);
        if (bar != null && player != null) player.hideBossBar(bar);
    }

    // ------------------------------------------------------------------ targets

    private Location center(Player player, String area) {
        Region r = plugin.gameplay().region(area);
        if (r == null) return null;
        World w = Bukkit.getWorld(r.world());
        if (w == null) return null;
        return new Location(w, (r.minX() + r.maxX()) / 2.0 + 0.5, r.maxY() + 1, (r.minZ() + r.maxZ()) / 2.0 + 0.5);
    }

    private boolean near(Player player, String area) {
        Region r = plugin.gameplay().region(area);
        return r != null && r.near(player.getLocation(), 6);
    }

    private Location islandHome(Player player) {
        Island island = plugin.islands().islandOf(player.getUniqueId());
        return island == null ? null : plugin.islands().home(island);
    }

    private Location firstGen(Player player) {
        Island island = plugin.islands().islandOf(player.getUniqueId());
        if (island == null || island.gens().isEmpty()) return islandHome(player);
        World w = plugin.islands().islandOfWorld(player.getWorld()) == island ? player.getWorld() : null;
        if (w == null) return null;
        GenStack s = island.gens().iterator().next();
        return new Location(w, s.x() + 0.5, s.y() + 0.5, s.z() + 0.5);
    }

    private Location egg(Player player) {
        return plugin.petEggs() == null ? null : plugin.petEggs().location();
    }

    private boolean hasGenItem(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (plugin.islands().tierOf(item) > 0) return true;
        }
        return false;
    }
}
