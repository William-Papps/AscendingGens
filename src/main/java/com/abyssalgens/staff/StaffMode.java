package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Teleports;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Phase 33D: staff mode. Entering saves the staff member's inventory, location, game mode and flight to
 * plugins/AscendingGens/staffmode/<uuid>.yml (straight away, so a crash can't lose it), clears the inventory and gives
 * the staff hotbar (slot 8 stays empty: the menu compass lives there). Leaving (or joining again after a logout or crash) puts everything back and deletes the file.
 * While in staff mode: adventure mode with flight, no damage, no breaking, placing, dropping or picking up.
 */
public final class StaffMode implements Listener {

    /** What the hotbar tools do when used. target is the clicked player, or null for a click in the air. */
    public interface Actions {
        void teleportMenu(Player staff);
        void profile(Player staff, Player target);
        void invsee(Player staff, Player target);
        void panel(Player staff);
    }

    private final AbyssalGens plugin;
    private final File dir;
    private final NamespacedKey toolKey;
    private final Set<UUID> active = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> lastUse = new ConcurrentHashMap<>();
    private Actions actions;

    public StaffMode(AbyssalGens plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "staffmode");
        this.toolKey = new NamespacedKey(plugin, "staff_tool");
    }

    public void actions(Actions actions) { this.actions = actions; }

    public boolean active(UUID id) { return active.contains(id); }

    private File file(UUID id) { return new File(dir, id + ".yml"); }

    // ------------------------------------------------------------------ enter / leave

    public void enter(Player p) {
        if (active.contains(p.getUniqueId())) return;
        p.closeInventory();
        StaffTools st = plugin.staffTools();
        YamlConfiguration y = new YamlConfiguration();
        ItemStack[] contents = p.getInventory().getContents();
        List<String> items = new ArrayList<>();
        for (ItemStack it : contents) items.add(it == null || it.getType().isAir() ? "" : Base64.getEncoder().encodeToString(it.serializeAsBytes()));
        y.set("items", items);
        Location l = p.getLocation();
        y.set("world", l.getWorld() == null ? "" : l.getWorld().getName());
        y.set("x", l.getX());
        y.set("y", l.getY());
        y.set("z", l.getZ());
        y.set("yaw", (double) l.getYaw());
        y.set("pitch", (double) l.getPitch());
        y.set("gamemode", p.getGameMode().name());
        y.set("allow-flight", p.getAllowFlight());
        y.set("flying", p.isFlying());
        y.set("was-vanished", st.vanished(p.getUniqueId()));
        try {
            dir.mkdirs();
            y.save(file(p.getUniqueId())); // written before anything changes
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not save staff mode state for " + p.getName(), e);
            Text.send(plugin, p, "<red>Could not save your inventory, so staff mode was not turned on.");
            return;
        }
        active.add(p.getUniqueId());
        p.getInventory().clear();
        giveTools(p);
        p.setGameMode(GameMode.ADVENTURE);
        p.setAllowFlight(true);
        p.setFlying(true);
        p.setInvulnerable(true);
        p.setFireTicks(0);
        if (plugin.getConfig().getBoolean("staff-suite.staff-mode.vanish", true) && !st.vanished(p.getUniqueId()) && st.can(p, "vanish")) {
            st.toggleVanish(p);
        }
        plugin.staffLog().log("STAFF_MODE", p.getName(), p.getName(), "on");
        Text.send(plugin, p, "<#FF5252><bold>Staff mode ON.</bold> <gray>Your inventory, location and game mode are saved. "
                + "<white>/staff mode<gray> to leave.");
    }

    /** Puts everything back. Works from the saved file, so it also works after a reconnect or crash. */
    public boolean leave(Player p) {
        return leave(p, false);
    }

    /** now: the plugin is shutting down, so nothing may be scheduled (teleport and flight happen at once). */
    private boolean leave(Player p, boolean now) {
        File f = file(p.getUniqueId());
        active.remove(p.getUniqueId());
        if (!f.exists()) {
            purgeTools(p);
            return false;
        }
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        p.closeInventory();
        GameMode gm;
        try { gm = GameMode.valueOf(y.getString("gamemode", "SURVIVAL")); } catch (IllegalArgumentException e) { gm = GameMode.SURVIVAL; }
        p.setGameMode(gm);
        p.setInvulnerable(false);
        List<String> items = y.getStringList("items");
        ItemStack[] contents = new ItemStack[p.getInventory().getSize()];
        for (int i = 0; i < Math.min(items.size(), contents.length); i++) {
            String s = items.get(i);
            if (s == null || s.isEmpty()) continue;
            try {
                contents[i] = ItemStack.deserializeBytes(Base64.getDecoder().decode(s));
            } catch (RuntimeException ignored) { }
        }
        p.setItemOnCursor(null);
        p.getInventory().clear();
        p.getInventory().setContents(contents);
        p.updateInventory();
        boolean allow = y.getBoolean("allow-flight", false), flying = y.getBoolean("flying", false);
        World w = Bukkit.getWorld(y.getString("world", ""));
        if (w != null) {
            Location back = new Location(w, y.getDouble("x"), y.getDouble("y"), y.getDouble("z"), (float) y.getDouble("yaw"), (float) y.getDouble("pitch"));
            if (now) p.teleport(back);
            else Teleports.send(plugin, p, back);
        }
        Runnable flight = () -> {
            if (!p.isOnline() || active(p.getUniqueId())) return;
            p.setAllowFlight(allow || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR);
            if (p.getAllowFlight()) p.setFlying(flying);
        };
        if (now) flight.run();
        else Bukkit.getScheduler().runTaskLater(plugin, flight, 5L);
        StaffTools st = plugin.staffTools();
        if (!y.getBoolean("was-vanished", false) && st.vanished(p.getUniqueId())) st.toggleVanish(p);
        if (!f.delete()) plugin.getLogger().warning("Could not delete " + f.getName());
        if (!now) plugin.tools().refresh(p);
        plugin.staffLog().log("STAFF_MODE", p.getName(), p.getName(), "off");
        Text.send(plugin, p, "<#FF5252><bold>Staff mode OFF.</bold> <gray>Your inventory, location and game mode are back.");
        return true;
    }

    public void toggle(Player p) {
        if (active(p.getUniqueId())) leave(p);
        else enter(p);
    }

    /** Spectator on/off while in staff mode (turns staff mode on first if needed). */
    public void toggleSpectator(Player p) {
        if (!active(p.getUniqueId())) enter(p);
        if (!active(p.getUniqueId())) return;
        if (p.getGameMode() == GameMode.SPECTATOR) {
            p.setGameMode(GameMode.ADVENTURE);
            p.setAllowFlight(true);
            p.setFlying(true);
            Text.send(plugin, p, "<gray>Spectator <red>off<gray>. Your staff tools are back.");
        } else {
            p.setGameMode(GameMode.SPECTATOR);
            Text.send(plugin, p, "<gray>Spectator <green>on<gray>. Tools don't work in spectator: <white>/staff spectate<gray> to go back.");
        }
    }

    /** Server stopping or plugin reloading: give everyone their things back now. */
    public void stop() {
        for (Player p : Bukkit.getOnlinePlayers()) if (active(p.getUniqueId())) leave(p, true);
    }

    // ------------------------------------------------------------------ hotbar

    private void giveTools(Player p) {
        StaffTools st = plugin.staffTools();
        p.getInventory().setItem(0, tool("teleport", Material.COMPASS, "<#FF5252><bold>Teleport", "Right-click: pick a player to teleport to."));
        p.getInventory().setItem(1, tool("random", Material.ENDER_EYE, "<#FF5252><bold>Random Teleport", "Right-click: go to a random player."));
        p.getInventory().setItem(2, tool("inspect", Material.BOOK, "<#FF5252><bold>Inspect", "Right-click a player: open their profile."));
        p.getInventory().setItem(3, tool("invsee", Material.CHEST, "<#FF5252><bold>Inventory", "Right-click a player: see their inventory."));
        if (st.can(p, "freeze")) p.getInventory().setItem(4, tool("freeze", Material.PACKED_ICE, "<#5EE6B0><bold>Freeze", "Right-click a player: freeze / unfreeze."));
        if (st.can(p, "vanish")) p.getInventory().setItem(6, tool("vanish", Material.ENDER_PEARL, "<#B388FF><bold>Vanish", "Right-click: vanish on / off."));
        if (st.can(p, "spectate")) p.getInventory().setItem(7, tool("spectate", Material.PHANTOM_MEMBRANE, "<white><bold>Spectator",
                "Right-click: spectator mode. /staff spectate to come back."));
        p.getInventory().setItem(5, tool("panel", Material.NETHER_STAR, "<#FF5252><bold>Staff Panel", "Right-click: open /staff. Leave with /staff mode."));
    }

    private ItemStack tool(String id, Material m, String name, String use) {
        ItemStack it = Items.icon(m, name, List.of("<gray>" + use, "<dark_gray>Staff mode tool"), false);
        ItemMeta meta = it.getItemMeta();
        meta.getPersistentDataContainer().set(toolKey, PersistentDataType.STRING, id);
        it.setItemMeta(meta);
        return it;
    }

    private String toolId(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(toolKey, PersistentDataType.STRING);
    }

    private void purgeTools(Player p) {
        ItemStack[] c = p.getInventory().getContents();
        for (int i = 0; i < c.length; i++) if (toolId(c[i]) != null) p.getInventory().setItem(i, null);
    }

    private boolean debounce(Player p) {
        long now = System.currentTimeMillis();
        Long last = lastUse.put(p.getUniqueId(), now);
        return last != null && now - last < 250;
    }

    private void use(Player p, String id, Player target) {
        if (debounce(p) || actions == null) return;
        StaffTools st = plugin.staffTools();
        switch (id) {
            case "teleport" -> actions.teleportMenu(p);
            case "random" -> {
                List<Player> pool = new ArrayList<>();
                for (Player o : Bukkit.getOnlinePlayers()) if (!o.equals(p) && !st.isStaff(o)) pool.add(o);
                if (pool.isEmpty()) {
                    Text.send(plugin, p, "<gray>No players to teleport to.");
                    return;
                }
                Player to = pool.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(pool.size()));
                Teleports.send(plugin, p, to.getLocation());
                Text.send(plugin, p, "<gray>Teleported to <white>" + to.getName() + "<gray>.");
            }
            case "inspect" -> {
                if (target == null) actions.panel(p);
                else actions.profile(p, target);
            }
            case "invsee" -> {
                if (target == null) Text.send(plugin, p, "<gray>Right-click a player to see their inventory.");
                else if (!st.can(p, "invsee")) Text.send(plugin, p, "<red>You can't see inventories.");
                else actions.invsee(p, target);
            }
            case "freeze" -> {
                if (target == null) {
                    Text.send(plugin, p, "<gray>Right-click a player to freeze them.");
                    return;
                }
                String why = st.cantPunish(p, target.getUniqueId(), target.getName());
                if (why != null || !st.can(p, "freeze")) {
                    Text.send(plugin, p, "<red>" + (why != null ? why : "You can't freeze players."));
                    return;
                }
                boolean on = st.toggleFreeze(target);
                st.notifyStaff("<white><by> " + (on ? "<#5EE6B0>froze" : "<#3DDC84>unfroze") + " <white><name>",
                        Text.ph("by", p.getName()), Text.ph("name", target.getName()));
            }
            case "vanish" -> {
                boolean on = st.toggleVanish(p);
                Text.send(plugin, p, on ? "<green>You are vanished." : "<red>You are visible again.");
            }
            case "spectate" -> toggleSpectator(p);
            case "panel" -> actions.panel(p);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ events

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        String id = toolId(event.getItem());
        Player p = event.getPlayer();
        if (id == null) {
            if (active(p.getUniqueId())) event.setCancelled(true);
            return;
        }
        event.setCancelled(true);
        if (!active(p.getUniqueId())) {
            purgeTools(p); // a staff tool outside staff mode (e.g. from an old snapshot) just disappears
            return;
        }
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) use(p, id, null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        Player p = event.getPlayer();
        if (!active(p.getUniqueId())) return;
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;
        String id = toolId(p.getInventory().getItemInMainHand());
        if (id == null) return;
        use(p, id, event.getRightClicked() instanceof Player target ? target : null);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player p && active(p.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player p && active(p.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrop(PlayerDropItemEvent event) {
        if (active(event.getPlayer().getUniqueId()) || toolId(event.getItemDrop().getItemStack()) != null) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onSwap(PlayerSwapHandItemsEvent event) {
        if (active(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPickup(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player p && active(p.getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onBreak(BlockBreakEvent event) {
        if (active(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlace(BlockPlaceEvent event) {
        if (active(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player p && active(p.getUniqueId())) event.setCancelled(true);
        if (event instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Player d && active(d.getUniqueId())) event.setCancelled(true);
    }

    /** Logged out (or crashed) in staff mode: put everything back as soon as they're in. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            if (file(p.getUniqueId()).exists()) {
                leave(p);
                Text.send(plugin, p, "<gray>(You left while in staff mode, so it was turned off.)");
            } else {
                purgeTools(p);
            }
        }, 10L);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        // the saved file stays: they get everything back when they join again
        active.remove(event.getPlayer().getUniqueId());
        lastUse.remove(event.getPlayer().getUniqueId());
    }
}
