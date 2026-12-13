package com.abyssalgens.cosmetic;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic.Rarity;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Lidded;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Phase 18A/18C: cosmetic sets and the Christmas Case.
 *  - 10 sets. Each is won, worn and sold as one: an animated Rank Style (rank tag, name, prestige), a matching
 *    animated Chat Color and a matching Glow.
 *  - The case is a chest at the Christmas Case warp: right-click for the sets and chances, then open one for
 *    300 Credits (config.yml cosmetics.case.price). It stays locked until an admin does /case release.
 *  - Admin+ staff own every set.
 */
public final class Cosmetics implements Listener {

    /** The key of the worn set in PlayerData's equipped map. */
    public static final String WORN = "set";
    private static final String TEAM_PREFIX = "agglow_";

    private final AbyssalGens plugin;
    private final Map<String, Cosmetic> sets = new LinkedHashMap<>();
    private double totalWeight;
    private final Set<UUID> glowing = new HashSet<>();
    private final Set<UUID> spinning = new HashSet<>();
    private BukkitTask task;
    private TextDisplay hologram;
    /** 18D: the custom 3D Christmas chest (shown when the resource pack is on; a barrier takes the clicks). */
    private org.bukkit.entity.ItemDisplay chestModel;
    private boolean lidOpen;
    private int tick;
    public static final String CHEST_MODEL = "abyssal:christmas_case";

    /** 18E: the first 5 players to win each set from the case ("uuid|name", in order). */
    public static final int WINNER_SPOTS = 5;
    private final Map<String, List<String>> winners = new LinkedHashMap<>();
    private final java.io.File winnersFile;

    public Cosmetics(AbyssalGens plugin) {
        this.plugin = plugin;
        this.winnersFile = new java.io.File(plugin.getDataFolder(), "cosmetic-winners.yml");
        define();
        loadWinners();
    }

    // ------------------------------------------------------------------ 18E: winners and set icons

    private void loadWinners() {
        winners.clear();
        if (!winnersFile.exists()) return;
        var yml = org.bukkit.configuration.file.YamlConfiguration.loadConfiguration(winnersFile);
        for (String key : yml.getKeys(false)) {
            Cosmetic c = byKey(key);
            if (c != null) winners.put(c.id(), new ArrayList<>(yml.getStringList(key)));
        }
    }

    private void saveWinners() {
        var yml = new org.bukkit.configuration.file.YamlConfiguration();
        for (var e : winners.entrySet()) yml.set(e.getKey().substring(e.getKey().indexOf(':') + 1), e.getValue());
        try {
            yml.save(winnersFile);
        } catch (java.io.IOException ex) {
            plugin.getLogger().warning("Couldn't save cosmetic-winners.yml: " + ex.getMessage());
        }
    }

    /** Names of the set's winners so far (up to 5, first first). */
    public List<String> winners(Cosmetic c) {
        List<String> names = new ArrayList<>();
        for (String w : winners.getOrDefault(c.id(), List.of())) names.add(w.substring(w.indexOf('|') + 1));
        return names;
    }

    /**
     * Claims a winner spot when a player wins the set from the case. Only once released (admin test opens before
     * that don't count), once per player, and only while one of the 5 spots is free. Returns the spot (1-5) or 0.
     */
    public int claimWinner(Player player, Cosmetic c) {
        if (!released()) return 0;
        List<String> list = winners.computeIfAbsent(c.id(), k -> new ArrayList<>());
        String uuid = player.getUniqueId().toString();
        for (String w : list) if (w.startsWith(uuid + "|")) return 0;
        if (list.size() >= WINNER_SPOTS) return 0;
        list.add(uuid + "|" + player.getName());
        saveWinners();
        return list.size();
    }

    /** Clears the winners of one set, or of every set when c is null. */
    public void resetWinners(Cosmetic c) {
        if (c == null) winners.clear(); else winners.remove(c.id());
        saveWinners();
    }

    /** The lore lines of a set's 5 winner spots. */
    public List<String> winnerLore(Cosmetic c) {
        List<String> lore = new ArrayList<>();
        lore.add("<#FFD54F>🏆 Winners:");
        List<String> names = winners(c);
        for (int i = 0; i < WINNER_SPOTS; i++) {
            lore.add(i < names.size() ? "<gray> #" + (i + 1) + " <white>" + names.get(i) : "<dark_gray> #" + (i + 1) + " No one");
        }
        return lore;
    }

    public static String iconModel(Cosmetic c) { return c.isSkin() ? c.toolModel() : "abyssal:set_" + c.key(); }

    /** A set's menu icon: its own symbol from the resource pack (on paper), or its normal item with the pack off. Skins show the tool. */
    public org.bukkit.inventory.ItemStack icon(Cosmetic c, String name, List<String> lore, boolean glow) {
        boolean pack = customChest();
        org.bukkit.inventory.ItemStack item = com.abyssalgens.util.Items.icon(pack && !c.isSkin() ? Material.PAPER : c.icon(), name, lore, glow);
        if (pack) com.abyssalgens.util.CustomModels.setModel(item, iconModel(c));
        return item;
    }

    // ------------------------------------------------------------------ the cosmetics

    private void define() {
        // 39: the 10 chat / tab sets (rank style, chat colour, glow) were deleted; only the Omnitool skins are left.
        // 18H: Christmas Omnitool skins, won from the case
        skin("candy_cane_hoe", "Candy Cane Hoe", com.abyssalgens.tool.ToolMode.HOE, Material.DIAMOND_HOE, "#FF1744", "#FFFFFF");
        skin("reindeer_pickaxe", "Rudolph Pickaxe", com.abyssalgens.tool.ToolMode.PICKAXE, Material.DIAMOND_PICKAXE, "#8D5524", "#FF1744", "#D7B98E");
        skin("lights_rod", "Christmas Lights Rod", com.abyssalgens.tool.ToolMode.ROD, Material.FISHING_ROD, "#43A047", "#FFEA00", "#FF1744", "#5EE6B0");
        totalWeight = sets.values().stream().mapToDouble(s -> s.rarity().weight).sum();
    }

    private void skin(String key, String name, com.abyssalgens.tool.ToolMode tool, Material icon, String... colors) {
        String id = "skin:" + key;
        sets.put(id, new Cosmetic(id, name, icon, Rarity.EPIC, List.of(colors), List.of(), tool));
    }

    /** Finds a set or skin by its short key ("blue", "candy_cane_hoe"). */
    public Cosmetic byKey(String key) {
        for (Cosmetic c : sets.values()) if (c.key().equalsIgnoreCase(key)) return c;
        return null;
    }

    /** The key of the skin worn on this Omnitool mode in PlayerData's equipped map. */
    public static String skinSlot(com.abyssalgens.tool.ToolMode mode) { return "skin_" + mode.key(); }

    /** The Christmas skin model the player's Omnitool wears in this mode, or null (pack off / none worn). */
    public String toolModel(PlayerData data, com.abyssalgens.tool.ToolMode mode) {
        if (data == null || !customChest()) return null;
        Cosmetic c = get(data.equippedCosmetic(skinSlot(mode)));
        return c != null && c.isSkin() && owns(data, c) ? c.toolModel() : null;
    }

    public boolean wearing(PlayerData data, Cosmetic c) {
        if (data == null || c == null) return false;
        return c.id().equals(data.equippedCosmetic(c.isSkin() ? skinSlot(c.tool()) : WORN));
    }

    // ------------------------------------------------------------------ queries

    public Collection<Cosmetic> all() { return sets.values(); }
    public Cosmetic get(String id) { return id == null ? null : sets.get(id); }
    public double chance(Cosmetic c) { return c.rarity().weight / totalWeight * 100; }

    /** Online players with the LuckPerms node abyssalgens.staff.cosmetics (or abyssalgens.admin when it isn't set) own every set. */
    public boolean allAccess(PlayerData data) {
        if (data == null || plugin.staffTools() == null) return false;
        Player p = Bukkit.getPlayer(data.uuid());
        return p != null && plugin.staffTools().can(p, "cosmetics");
    }

    public boolean owns(PlayerData data, Cosmetic c) {
        return data != null && c != null && (data.hasCosmetic(c.id()) || allAccess(data));
    }

    public int ownedCount(PlayerData data) {
        int n = 0;
        for (Cosmetic c : sets.values()) if (owns(data, c)) n++;
        return n;
    }

    /** The set the player wears (null if none, or no longer owned). */
    public Cosmetic equipped(PlayerData data) {
        if (data == null) return null;
        Cosmetic c = get(data.equippedCosmetic(WORN));
        return c != null && !c.isSkin() && owns(data, c) ? c : null;
    }

    /** Rank Style colours (rank tag, name, prestige) of the worn set, or null. */
    public List<String> styleColors(PlayerData data) {
        Cosmetic c = equipped(data);
        return c == null ? null : c.colors();
    }

    /** Chat Color colours (messages) of the worn set, or null. */
    public List<String> chatColors(PlayerData data) {
        return styleColors(data);
    }

    // ------------------------------------------------------------------ wearing

    /** Wears it (or takes it off if it's already worn). Returns true if it's now worn. */
    public boolean toggle(Player player, PlayerData data, Cosmetic c) {
        if (!owns(data, c)) return false;
        String slot = c.isSkin() ? skinSlot(c.tool()) : WORN;
        boolean on = !c.id().equals(data.equippedCosmetic(slot));
        data.equipCosmetic(slot, on ? c.id() : null);
        if (c.isSkin()) refreshTool(player);
        else updateGlow(player, data);
        return on;
    }

    /** Rebuilds the player's Omnitool so a skin change shows straight away. */
    public void refreshTool(Player player) {
        if (player != null && plugin.tools() != null) plugin.tools().refresh(player);
    }

    public void takeOff(Player player, PlayerData data) {
        data.equipCosmetic(WORN, null);
        if (player != null) updateGlow(player, data);
    }

    // ------------------------------------------------------------------ 39: chat / tab cosmetics deleted

    /**
     * 39: the chat / tab sets (and the old 18A pieces) were deleted at the owner's request, with no refund. Every
     * owned copy and anything worn from them is removed from the player's data; Omnitool skins are kept.
     */
    public void migrate(PlayerData data) {
        List<String> gone = new ArrayList<>();
        for (String id : data.cosmetics()) if (!id.startsWith("skin:")) gone.add(id);
        boolean wore = false;
        for (String kind : new String[]{WORN, "style", "chat", "glow", "emoji"}) {
            if (data.equippedCosmetic(kind) != null) {
                data.equipCosmetic(kind, null);
                wore = true;
            }
        }
        for (String id : gone) data.removeAllCosmetic(id);
        if (gone.isEmpty() && !wore) return;
        Player p = Bukkit.getPlayer(data.uuid());
        if (p != null) {
            updateGlow(p, data);
            Text.send(plugin, p, "<gray>Chat and tab cosmetics were removed from the server, so your sets are gone. "
                    + "<gray>Omnitool skins are still yours. <dark_gray>(/cosmetics)");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        PlayerData data = plugin.data().get(event.getPlayer().getUniqueId());
        if (data != null) migrate(data);
    }

    // ------------------------------------------------------------------ the case

    public long price() { return Math.max(0, plugin.getConfig().getLong("cosmetics.case.price", 300)); }
    public long duplicateRefund() { return Math.max(0, plugin.getConfig().getLong("cosmetics.case.duplicate-refund", 100)); }
    public boolean released() { return plugin.getConfig().getBoolean("cosmetics.case.released", false); }

    public void release(boolean on) {
        plugin.getConfig().set("cosmetics.case.released", on);
        plugin.saveConfig();
        updateHologram();
    }

    public boolean spinning(Player player) { return spinning.contains(player.getUniqueId()); }
    public void doneSpinning(Player player) { spinning.remove(player.getUniqueId()); }

    public Cosmetic roll() {
        double r = ThreadLocalRandom.current().nextDouble() * totalWeight;
        Cosmetic last = null;
        for (Cosmetic c : sets.values()) {
            last = c;
            r -= c.rarity().weight;
            if (r < 0) return c;
        }
        return last;
    }

    /** Why this player can't open a case right now, or null if they can. */
    public String cantOpen(Player player, PlayerData data) {
        if (data == null) return "Your data isn't loaded yet.";
        if (!released() && !plugin.store().isAdmin(player)) return "The Christmas Case is locked! It opens soon...";
        if (spinning(player)) return "Your case is still opening!";
        if (data.get(Currency.CREDITS) < price()) return "You need ⛃ " + Format.full(price()) + " Celestial Jade to open one.";
        return null;
    }

    /** Takes the Credits and picks the set (CaseSpinMenu gives it before the spin). Null if they couldn't pay. */
    public Cosmetic buyAndRoll(Player player, PlayerData data) {
        if (cantOpen(player, data) != null || !data.take(Currency.CREDITS, price())) return null;
        spinning.add(player.getUniqueId());
        return roll();
    }

    /** Gives a set. Returns what the player got, for the chat message. */
    /** 18G: winning a set you already have gives you another copy (to sell on the AH), not Credits. */
    public String give(Player player, PlayerData data, Cosmetic set) {
        if (!data.addCosmetic(set.id())) {
            return set.styled(0) + " <gray>(another copy! you have <white>x" + data.cosmeticCount(set.id())
                    + "<gray> - sell extras with <white>/ah<gray>)";
        }
        return set.styled(0);
    }

    // ------------------------------------------------------------------ case block

    public Location caseBlock() {
        var s = plugin.getConfig().getConfigurationSection("cosmetics.case.block");
        if (s == null) return null;
        World w = Bukkit.getWorld(s.getString("world", "spawn"));
        return w == null ? null : new Location(w, s.getInt("x"), s.getInt("y"), s.getInt("z"));
    }

    public void setCaseBlock(Location at) {
        String base = "cosmetics.case.block.";
        plugin.getConfig().set(base + "world", at.getWorld().getName());
        plugin.getConfig().set(base + "x", at.getBlockX());
        plugin.getConfig().set(base + "y", at.getBlockY());
        plugin.getConfig().set(base + "z", at.getBlockZ());
        plugin.saveConfig();
        removeHologram();
        removeChestModel();
    }

    /** Opens or shuts the chest lid (while a case spins). The custom chest lifts up and spins instead. */
    public void lid(boolean open) {
        lidOpen = open;
        Location at = caseBlock();
        if (at == null || !at.isChunkLoaded()) return;
        if (at.getBlock().getState() instanceof Lidded lidded) {
            if (open) lidded.open(); else lidded.close();
        }
        animateChest();
    }

    private boolean customChest() {
        return plugin.models() != null && plugin.models().packOn();
    }

    /**
     * Keeps the case block right for the pack setting: with the pack on, an invisible barrier (to click) and the
     * custom 3D chest on top of it; with it off, a normal chest.
     */
    private void updateChest() {
        Location at = caseBlock();
        if (at == null || !at.isChunkLoaded()) return;
        Block b = at.getBlock();
        if (!customChest()) {
            removeChestModel();
            if (b.getType() == Material.BARRIER) {
                var data = Material.CHEST.createBlockData();
                if (data instanceof org.bukkit.block.data.Directional d) d.setFacing(org.bukkit.block.BlockFace.SOUTH);
                b.setBlockData(data, false);
            }
            return;
        }
        if (b.getType() == Material.CHEST) b.setType(Material.BARRIER, false);
        if (chestModel == null || !chestModel.isValid()) {
            org.bukkit.inventory.ItemStack item = new org.bukkit.inventory.ItemStack(Material.PAPER);
            com.abyssalgens.util.CustomModels.setModel(item, CHEST_MODEL);
            chestModel = at.getWorld().spawn(at.clone().add(0.5, 0.5, 0.5), org.bukkit.entity.ItemDisplay.class, d -> {
                d.setPersistent(false);
                d.setItemStack(item);
                d.setItemDisplayTransform(org.bukkit.entity.ItemDisplay.ItemDisplayTransform.NONE);
                d.setBrightness(new Display.Brightness(15, 15));
                d.setShadowRadius(0.6f);
                d.setShadowStrength(0.6f);
            });
        }
        animateChest();
    }

    /** Idle: a gentle bob. Opening: lifts up, grows a little and spins. Smoothed over the 10-tick update. */
    private void animateChest() {
        if (chestModel == null || !chestModel.isValid()) return;
        float lift = lidOpen ? 0.35f : (float) (Math.sin(tick * 0.4) * 0.03);
        float scale = lidOpen ? 1.12f : 1f;
        float angle = lidOpen ? (float) (tick * 0.9) : 0f;
        chestModel.setInterpolationDelay(0);
        chestModel.setInterpolationDuration(10);
        chestModel.setTransformation(new Transformation(new Vector3f(0, lift, 0), new AxisAngle4f(angle, 0, 1, 0),
                new Vector3f(scale, scale, scale), new AxisAngle4f()));
    }

    private void removeChestModel() {
        if (chestModel != null) chestModel.remove();
        chestModel = null;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getClickedBlock() == null) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK && event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        Location at = caseBlock();
        Block b = event.getClickedBlock();
        if (at == null || !b.getWorld().equals(at.getWorld()) || b.getX() != at.getBlockX()
                || b.getY() != at.getBlockY() || b.getZ() != at.getBlockZ()) return;
        event.setCancelled(true);
        Player player = event.getPlayer();
        player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1.4f);
        new com.abyssalgens.menu.CaseMenu(plugin, player).open();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        spinning.remove(event.getPlayer().getUniqueId());
        glowing.remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ ticking: glows, hologram, snow

    public void start() {
        stop();
        for (Player p : Bukkit.getOnlinePlayers()) {
            PlayerData data = plugin.data().get(p.getUniqueId());
            if (data != null) migrate(data);
        }
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, 10L, 10L);
    }

    public void stop() {
        if (task != null) task.cancel();
        task = null;
        removeHologram();
        removeChestModel();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (glowing.contains(p.getUniqueId())) p.setGlowing(false);
        }
        glowing.clear();
    }

    private void update() {
        tick++;
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        Set<Scoreboard> boards = new HashSet<>();
        for (Player p : online) boards.add(p.getScoreboard());
        for (Player p : online) {
            PlayerData data = plugin.data().get(p.getUniqueId());
            if (data != null) glow(p, data, boards);
        }
        if (tick % 2 == 0) updateHologram();
        updateChest();
        Location at = caseBlock();
        if (at != null && at.isChunkLoaded()) {
            World w = at.getWorld();
            Location c = at.clone().add(0.5, 1.2, 0.5);
            w.spawnParticle(Particle.SNOWFLAKE, c.clone().add(0, 2, 0), 6, 2.5, 1.5, 2.5, 0.01);
            double a = tick * 0.35;
            for (int i = 0; i < 3; i++) {
                double ang = a + Math.PI * 2 * i / 3;
                Color col = i == 0 ? Color.fromRGB(0xFF1744) : i == 1 ? Color.fromRGB(0x00E676) : Color.WHITE;
                w.spawnParticle(Particle.DUST, c.clone().add(Math.cos(ang) * 1.1, 0.2, Math.sin(ang) * 1.1), 1,
                        0, 0, 0, 0, new Particle.DustOptions(col, 1.2f));
            }
        }
    }

    /** Glow colour now (sets with more than one colour change every second). */
    private NamedTextColor glowColor(Cosmetic c) {
        List<NamedTextColor> list = c.glow();
        return list.get(Math.floorMod(tick / 2, list.size()));
    }

    private void updateGlow(Player p, PlayerData data) {
        Set<Scoreboard> boards = new HashSet<>();
        for (Player o : Bukkit.getOnlinePlayers()) boards.add(o.getScoreboard());
        glow(p, data, boards);
    }

    /** Puts the player in the right glow team on every scoreboard (everyone has their own sidebar board). */
    private void glow(Player p, PlayerData data, Set<Scoreboard> boards) {
        Cosmetic c = equipped(data);
        String entry = p.getName();
        if (c == null) {
            if (glowing.remove(p.getUniqueId())) {
                p.setGlowing(false);
                for (Scoreboard sb : boards) {
                    Team t = sb.getEntryTeam(entry);
                    if (t != null && t.getName().startsWith(TEAM_PREFIX)) t.removeEntry(entry);
                }
            }
            return;
        }
        glowing.add(p.getUniqueId());
        if (!p.isGlowing()) p.setGlowing(true);
        NamedTextColor color = glowColor(c);
        String name = TEAM_PREFIX + color.toString();
        for (Scoreboard sb : boards) {
            Team t = sb.getTeam(name);
            if (t == null) {
                t = sb.registerNewTeam(name);
                t.color(color);
            }
            if (!t.hasEntry(entry)) t.addEntry(entry);
        }
    }

    private void updateHologram() {
        Location at = caseBlock();
        if (at == null || !at.isChunkLoaded()) return;
        Location h = at.clone().add(0.5, 2.1, 0.5);
        if (hologram == null || !hologram.isValid()) {
            hologram = at.getWorld().spawn(h, TextDisplay.class, d -> {
                d.setPersistent(false);
                d.setBillboard(Display.Billboard.CENTER);
                d.setAlignment(TextDisplay.TextAlignment.CENTER);
                d.setShadowed(true);
                d.setBackgroundColor(Color.fromARGB(120, 10, 20, 40));
                d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(1.3f, 1.3f, 1.3f), new AxisAngle4f()));
            });
        }
        hologram.text(Text.parse(com.abyssalgens.store.Store.gradient(List.of("#FF1744", "#FFFFFF", "#00E676"), tick,
                "<bold>❄ CHRISTMAS CASE ❄</bold>") + "\n"
                + "<gray>10 Sets: Rank Style • Chat Color • Glow\n"
                + "<#FFD54F>⛃ " + Format.full(price()) + " Celestial Jade\n"
                + (released() ? "<#3DDC84>Right-click to open!" : "<red><bold>🔒 LOCKED</bold> <gray>- coming soon")));
    }

    private void removeHologram() {
        if (hologram != null) hologram.remove();
        hologram = null;
    }
}
