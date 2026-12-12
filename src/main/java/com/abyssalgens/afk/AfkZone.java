package com.abyssalgens.afk;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.abyssalgens.world.SpawnBuilder;
import net.kyori.adventure.bossbar.BossBar;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Directional;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * AFK pads: a red carpet square inside the Mine zone (AFK Mining) and one inside the Farm zone (AFK Farming).
 * Stand on the carpet and you earn blocks / crops every second as if you were mining or farming (your enchants proc).
 * The Upgrade Anvil next to each pad sells that pad's upgrades: +0.5 a second and +10% proc chance each
 * (6 a second and +100% procs at max). Built by /abyss buildspawn, or on its own with /abyss buildafk.
 */
public final class AfkZone implements Listener {

    public static final int FLOOR = 100, PAD = 5;
    /** Area cleared and flattened around each pad. */
    private static final int AREA = PAD + 5;
    /** The old stand-alone AFK square (removed when the pads are built). */
    private static final int OLD_X = 0, OLD_Z = 600, OLD_R = 31;

    public enum Pad {
        MINING(ToolMode.PICKAXE, SpawnBuilder.MX, SpawnBuilder.MZ + 63, SpawnBuilder.MX + PAD + 2, SpawnBuilder.MZ + 63,
                BlockFace.WEST, "afkmine", SpawnBuilder.MX + 0.5, SpawnBuilder.MZ + 56.5, 0f,
                "<gradient:#00F5FF:#0066FF><bold>⛏ AFK Mining", "blocks", "block"),
        FARMING(ToolMode.HOE, SpawnBuilder.FX - 124, SpawnBuilder.FZ, SpawnBuilder.FX - 124, SpawnBuilder.FZ - PAD - 2,
                BlockFace.SOUTH, "afkfarm", SpawnBuilder.FX - 124 + PAD + 3.5, SpawnBuilder.FZ + 0.5, 90f,
                "<gradient:#3DDC84:#00B4FF><bold>🌾 AFK Farming", "crops", "crop");

        public final ToolMode mode;
        public final int x, z, anvilX, anvilZ;
        final BlockFace anvilFacing;
        public final String warp;
        final double warpX, warpZ;
        final float warpYaw;
        public final String title, unit, unitOne;

        Pad(ToolMode mode, int x, int z, int anvilX, int anvilZ, BlockFace anvilFacing, String warp,
            double warpX, double warpZ, float warpYaw, String title, String unit, String unitOne) {
            this.mode = mode;
            this.x = x;
            this.z = z;
            this.anvilX = anvilX;
            this.anvilZ = anvilZ;
            this.anvilFacing = anvilFacing;
            this.warp = warp;
            this.warpX = warpX;
            this.warpZ = warpZ;
            this.warpYaw = warpYaw;
            this.title = title;
            this.unit = unit;
            this.unitOne = unitOne;
        }

        public static Pad of(ToolMode mode) {
            for (Pad p : values()) if (p.mode == mode) return p;
            return null;
        }
    }

    /** Columns the spawn builder must keep free of decorations. */
    public static boolean reserved(int x, int z) {
        for (Pad p : Pad.values()) if (Math.abs(x - p.x) <= AREA + 2 && Math.abs(z - p.z) <= AREA + 2) return true;
        return false;
    }

    private static final class State {
        Pad pad;
        double acc;
        BossBar bar;
        String text;
    }

    private final AbyssalGens plugin;
    private final NamespacedKey holoKey;
    private final Map<UUID, State> states = new HashMap<>();
    private final Map<Pad, List<TextDisplay>> holograms = new EnumMap<>(Pad.class);
    private BukkitTask task, holoTask;
    private long tick;

    public AfkZone(AbyssalGens plugin) {
        this.plugin = plugin;
        this.holoKey = new NamespacedKey(plugin, "afk_hologram");
    }

    // ================================================================= settings (config.yml afk.*)

    public int maxLevel() { return Math.max(1, plugin.getConfig().getInt("afk.max-level", 10)); }
    public double cost() { return Math.max(0, plugin.getConfig().getDouble("afk.cost-credits", 50)); }
    public double baseRate() { return Math.max(0.1, plugin.getConfig().getDouble("afk.base-per-second", 1)); }
    public double ratePerLevel() { return plugin.getConfig().getDouble("afk.per-second-per-level", 0.5); }
    public double procPerLevel() { return plugin.getConfig().getDouble("afk.proc-percent-per-level", 10); }

    /** Blocks / crops a second at this upgrade level (1 -> 6). */
    public double rate(int level) { return baseRate() + ratePerLevel() * Math.min(level, maxLevel()); }

    /** Proc chance bonus in % at this level (0 -> 100). */
    public double procBonus(int level) { return procPerLevel() * Math.min(level, maxLevel()); }

    private World world() {
        return Bukkit.getWorld(plugin.getConfig().getString("spawn-world.name", "spawn"));
    }

    // ================================================================= pads

    public Pad padAt(Location loc) {
        World w = world();
        if (w == null || loc.getWorld() != w) return null;
        int y = loc.getBlockY();
        if (y < FLOOR - 1 || y > FLOOR + 4) return null;
        for (Pad p : Pad.values()) {
            if (Math.abs(loc.getBlockX() - p.x) <= PAD && Math.abs(loc.getBlockZ() - p.z) <= PAD) return p;
        }
        return null;
    }

    private Pad anvilAt(Block b) {
        if (b.getWorld() != world() || b.getY() != FLOOR + 1) return null;
        for (Pad p : Pad.values()) if (b.getX() == p.anvilX && b.getZ() == p.anvilZ) return p;
        return null;
    }

    // ================================================================= tasks

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 2L, 2L);
        holoTask = Bukkit.getScheduler().runTaskTimer(plugin, this::holograms, 40L, 100L);
    }

    public void stop() {
        if (task != null) task.cancel();
        if (holoTask != null) holoTask.cancel();
        task = holoTask = null;
        removeHolograms();
        for (Map.Entry<UUID, State> e : states.entrySet()) hideBar(e.getKey(), e.getValue());
        states.clear();
    }

    /** Every 2 ticks: everyone on a pad earns. */
    private void update() {
        tick += 2;
        World w = world();
        if (w == null) return;
        for (Player player : w.getPlayers()) {
            Pad pad = player.getGameMode() == GameMode.SPECTATOR ? null : padAt(player.getLocation());
            State st = states.get(player.getUniqueId());
            if (pad == null) {
                if (st != null) {
                    hideBar(player.getUniqueId(), st);
                    states.remove(player.getUniqueId());
                }
                continue;
            }
            PlayerData data = plugin.data().get(player.getUniqueId());
            if (data == null) continue;
            if (st == null) {
                st = new State();
                states.put(player.getUniqueId(), st);
            }
            if (st.pad != pad) {
                st.pad = pad;
                st.acc = 0;
                player.sendActionBar(Text.parse(pad.title + " <gray>· you're earning while AFK"));
            }
            earn(player, data, st);
            if (tick % 20 == 0) bar(player, data, st);
        }
        states.keySet().removeIf(id -> {
            Player p = Bukkit.getPlayer(id);
            if (p == null || p.getWorld() != w) {
                State s = states.get(id);
                if (s != null) hideBar(id, s);
                return true;
            }
            return false;
        });
    }

    private void earn(Player player, PlayerData data, State st) {
        Pad pad = st.pad;
        int level = data.afkLevel(pad.mode);
        st.acc += rate(level) * 0.1; // 2 ticks = 0.1 s
        double procFactor = 1 + procBonus(level) / 100.0;
        int guard = 0;
        while (st.acc >= 1 && guard++ < 4) {
            st.acc -= 1;
            plugin.rewards().reward(player, data, pad.mode, 1, null, 1, 1, "<dark_gray>AFK", procFactor, true); // passive: no momentum / charge
        }
    }

    private void bar(Player player, PlayerData data, State st) {
        Pad pad = st.pad;
        int level = data.afkLevel(pad.mode);
        String text = pad.title + " <gray>· <white>" + Format.compact(rate(level)) + " " + pad.unit + "/s <gray>· <#FFD54F>+"
                + Format.compact(procBonus(level)) + "% procs <dark_gray>(Lv " + level + "/" + maxLevel() + ")";
        float progress = Math.min(1f, level / (float) maxLevel());
        if (st.bar == null) {
            st.bar = BossBar.bossBar(Text.parseFresh(text), progress, BossBar.Color.RED, BossBar.Overlay.NOTCHED_10);
            player.showBossBar(st.bar);
        } else if (!text.equals(st.text)) { // 28A: only re-parsed and re-sent when it changed
            st.bar.name(Text.parseFresh(text));
            st.bar.progress(progress);
        }
        st.text = text;
    }

    private void hideBar(UUID id, State st) {
        if (st.bar == null) return;
        Player p = Bukkit.getPlayer(id);
        if (p != null) p.hideBossBar(st.bar);
        st.bar = null;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        State st = states.remove(event.getPlayer().getUniqueId());
        if (st != null && st.bar != null) event.getPlayer().hideBossBar(st.bar);
    }

    // ================================================================= upgrade anvils

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Pad pad = anvilAt(event.getClickedBlock());
        if (pad == null) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        new AfkUpgradeMenu(plugin, event.getPlayer(), pad).open();
    }

    // ================================================================= holograms

    private void holograms() {
        World w = world();
        if (w == null) return;
        for (Pad p : Pad.values()) {
            List<TextDisplay> list = holograms.computeIfAbsent(p, k -> new ArrayList<>());
            list.removeIf(d -> !d.isValid());
            if (!list.isEmpty() || !w.isChunkLoaded(p.x >> 4, p.z >> 4)) continue;
            // clean up any left over (e.g. after a crash)
            for (Entity e : w.getNearbyEntities(new Location(w, p.x, FLOOR, p.z), AREA + 4, 20, AREA + 4)) {
                if (e.getPersistentDataContainer().has(holoKey, PersistentDataType.BYTE)) e.remove();
            }
            String upg = "<newline><dark_gray>Upgrade at the anvil: up to <white>" + Format.compact(rate(maxLevel())) + "/s";
            list.add(holo(w, p.x + 0.5, FLOOR + 5.5, p.z + 0.5, 1.8f,
                    "<gradient:#FF5252:#FFD54F><bold>✦ AFK ZONE ✦</bold></gradient><newline>" + p.title + "<newline>"
                            + "<gray>Stand on the <red>red carpet<gray> to earn<newline><gray>"
                            + Format.compact(baseRate()) + " " + p.unitOne + " a second, your "
                            + (p == Pad.MINING ? "Pickaxe" : "Hoe") + " enchants proc" + upg));
            list.add(holo(w, p.anvilX + 0.5, FLOOR + 2.7, p.anvilZ + 0.5, 1.1f,
                    "<gradient:#FFD54F:#FF8A65><bold>⚒ AFK Upgrade Anvil</bold></gradient><newline>"
                            + "<gray>+" + Format.compact(ratePerLevel()) + " " + p.unit + "/s and +" + Format.compact(procPerLevel())
                            + "% procs per upgrade<newline><yellow>Right-click"));
        }
    }

    private void removeHolograms() {
        for (List<TextDisplay> list : holograms.values()) for (TextDisplay d : list) d.remove();
        holograms.clear();
    }

    private TextDisplay holo(World w, double x, double y, double z, float scale, String text) {
        return w.spawn(new Location(w, x, y, z), TextDisplay.class, t -> {
            t.setPersistent(false);
            t.getPersistentDataContainer().set(holoKey, PersistentDataType.BYTE, (byte) 1);
            t.text(Text.parse(text));
            t.setBillboard(Display.Billboard.CENTER);
            t.setAlignment(TextDisplay.TextAlignment.CENTER);
            t.setShadowed(true);
            t.setDefaultBackground(false);
            t.setBackgroundColor(Color.fromARGB(90, 0, 0, 0));
            t.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(scale, scale, scale), new AxisAngle4f()));
            t.setViewRange(1.0f);
        });
    }

    // ================================================================= building

    /** Builds both pads (and removes the old AFK square). Called by /abyss buildspawn and /abyss buildafk. */
    public void build(CommandSender sender) {
        World w = world();
        if (w == null) {
            Text.send(plugin, sender, "<red>The spawn world isn't loaded.");
            return;
        }
        List<CompletableFuture<?>> loads = new ArrayList<>();
        for (Pad p : Pad.values()) loadChunks(w, loads, p.x - AREA - 2, p.z - AREA - 2, p.x + AREA + 2, p.z + AREA + 2);
        loadChunks(w, loads, OLD_X - OLD_R, OLD_Z - OLD_R, OLD_X + OLD_R, OLD_Z + OLD_R);
        Text.send(plugin, sender, "<gray>Building the AFK pads in the Mine and the Farm...");
        CompletableFuture.allOf(loads.toArray(new CompletableFuture[0])).thenRun(() ->
                Bukkit.getScheduler().runTask(plugin, () -> {
                    removeOldSquare(w);
                    for (Pad p : Pad.values()) {
                        buildPad(w, p);
                        plugin.warps().set(p.warp, new Location(w, p.warpX, FLOOR + 1, p.warpZ, p.warpYaw, 0f));
                    }
                    plugin.getConfig().set("warps.afk", null);
                    plugin.saveConfig();
                    removeHolograms();
                    holograms();
                    Text.send(plugin, sender, "<#3DDC84>AFK pads built! <gray>/afk, or the AFK buttons in /warps.");
                }));
    }

    /** Saves the /afk mine and /afk farm warps (no building). */
    public void setWarps(World w) {
        for (Pad p : Pad.values()) plugin.warps().set(p.warp, new Location(w, p.warpX, FLOOR + 1, p.warpZ, p.warpYaw, 0f));
        plugin.getConfig().set("warps.afk", null);
    }

    private static void loadChunks(World w,List<CompletableFuture<?>> loads, int x1, int z1, int x2, int z2) {
        for (int cx = x1 >> 4; cx <= x2 >> 4; cx++) {
            for (int cz = z1 >> 4; cz <= z2 >> 4; cz++) loads.add(w.getChunkAtAsync(cx, cz));
        }
    }

    private void set(World w, int x, int y, int z, Material m) {
        w.getBlockAt(x, y, z).setType(m, false);
    }

    /** Clears the old stand-alone AFK square at 0, 600 (from before the pads moved into the zones). */
    private void removeOldSquare(World w) {
        if (w.getBlockAt(OLD_X, FLOOR, OLD_Z).getType().isAir()) return;
        for (Entity e : w.getNearbyEntities(new Location(w, OLD_X, FLOOR, OLD_Z), OLD_R + 4, 20, OLD_R + 4)) {
            if (e.getPersistentDataContainer().has(holoKey, PersistentDataType.BYTE)) e.remove();
        }
        for (int x = OLD_X - OLD_R; x <= OLD_X + OLD_R; x++) {
            for (int z = OLD_Z - OLD_R; z <= OLD_Z + OLD_R; z++) {
                for (int y = FLOOR - 5; y <= FLOOR + 15; y++) set(w, x, y, z, Material.AIR);
            }
        }
    }

    private void buildPad(World w, Pad p) {
        boolean mine = p == Pad.MINING;
        Material ground = mine ? Material.POLISHED_DEEPSLATE : Material.GRASS_BLOCK;
        Material base = mine ? Material.POLISHED_BLACKSTONE_BRICKS : Material.STONE_BRICKS;
        Material ring = mine ? Material.CHISELED_POLISHED_BLACKSTONE : Material.STRIPPED_OAK_LOG;
        Material post = mine ? Material.POLISHED_BLACKSTONE_WALL : Material.STRIPPED_SPRUCE_LOG;
        // ---- clear and flatten the area ----
        for (int dx = -AREA; dx <= AREA; dx++) {
            for (int dz = -AREA; dz <= AREA; dz++) {
                int x = p.x + dx, z = p.z + dz;
                for (int y = FLOOR + 1; y <= FLOOR + 16; y++) set(w, x, y, z, Material.AIR);
                for (int y = FLOOR - 3; y < FLOOR; y++) set(w, x, y, z, mine ? Material.DEEPSLATE : Material.DIRT);
                int d = Math.max(Math.abs(dx), Math.abs(dz));
                Material m;
                if (d <= PAD) m = base;
                else if (d == PAD + 1) m = ring;
                else m = ground;
                set(w, x, FLOOR, z, m);
            }
        }
        // ---- the red carpet square ----
        for (int dx = -PAD; dx <= PAD; dx++) {
            for (int dz = -PAD; dz <= PAD; dz++) set(w, p.x + dx, FLOOR + 1, p.z + dz, Material.RED_CARPET);
        }
        // ---- corner posts with lanterns ----
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                int x = p.x + sx * (PAD + 1), z = p.z + sz * (PAD + 1);
                for (int y = FLOOR + 1; y <= FLOOR + 3; y++) set(w, x, y, z, post);
                set(w, x, FLOOR + 4, z, mine ? Material.SOUL_LANTERN : Material.LANTERN);
            }
        }
        // a glowing centre under the hologram
        set(w, p.x, FLOOR, p.z, Material.SEA_LANTERN);
        // ---- the upgrade anvil on a gold base ----
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) set(w, p.anvilX + dx, FLOOR, p.anvilZ + dz, Material.GILDED_BLACKSTONE);
        }
        Block anvil = w.getBlockAt(p.anvilX, FLOOR + 1, p.anvilZ);
        anvil.setType(Material.ANVIL, false);
        if (anvil.getBlockData() instanceof Directional dir) {
            dir.setFacing(p.anvilFacing);
            anvil.setBlockData(dir, false);
        }
        // a path from the warp spot to the pad
        int wx = (int) Math.floor(p.warpX), wz = (int) Math.floor(p.warpZ);
        set(w, wx, FLOOR, wz, mine ? Material.POLISHED_BLACKSTONE_BRICKS : Material.DIRT_PATH);
    }
}
