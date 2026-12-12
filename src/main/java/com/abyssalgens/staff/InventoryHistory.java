package com.abyssalgens.staff;

import com.abyssalgens.AbyssalGens;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Phase 33A: inventory snapshots for staff. Saved every few minutes (only when the inventory changed), on logout,
 * on death (with world, position and cause) and right before a restore. Stored in plugins/AscendingGens/inventories/<uuid>.yml.
 *
 * Restoring REPLACES the player's whole inventory (after saving it as a "Before restore" snapshot), and each snapshot
 * can only be restored once. Items a player dropped on death are tagged with their death snapshot; restoring that
 * snapshot removes the tagged items still on the ground or carried by online players, so they can't be duplicated.
 */
public final class InventoryHistory implements Listener {

    /** Why a snapshot was saved. */
    public enum Reason {
        PERIODIC("Autosave"), LOGOUT("Logout"), DEATH("Death"), PRE_RESTORE("Before restore"), MANUAL("Saved by staff");
        public final String label;
        Reason(String label) { this.label = label; }
    }

    /**
     * One snapshot. items: 41 slots (0-35 inventory, 36 boots, 37 leggings, 38 chestplate, 39 helmet, 40 offhand),
     * Base64 item bytes, "" = empty. kept: death only, true if keep-inventory kept the items (nothing dropped).
     */
    public static final class Snapshot {
        public final long id;
        public final Reason reason;
        public final String world;
        public final double x, y, z;
        public final String cause;
        public final boolean kept;
        public final String by;
        final List<String> items;
        public String restoredBy = "";
        public long restoredAt;

        Snapshot(long id, Reason reason, String world, double x, double y, double z, String cause, boolean kept, String by, List<String> items) {
            this.id = id; this.reason = reason; this.world = world; this.x = x; this.y = y; this.z = z;
            this.cause = cause; this.kept = kept; this.by = by; this.items = items;
        }

        public boolean restored() { return restoredAt > 0; }

        /** The 41 items (nulls for empty slots). */
        public ItemStack[] contents() {
            ItemStack[] out = new ItemStack[SLOTS];
            for (int i = 0; i < Math.min(SLOTS, items.size()); i++) {
                String s = items.get(i);
                if (s == null || s.isEmpty()) continue;
                try {
                    out[i] = ItemStack.deserializeBytes(Base64.getDecoder().decode(s));
                } catch (RuntimeException ignored) { }
            }
            return out;
        }

        public int itemCount() {
            int n = 0;
            for (String s : items) if (s != null && !s.isEmpty()) n++;
            return n;
        }
    }

    /** What a restore did, for the staff member's chat line. */
    public record RestoreResult(boolean ok, String message, int purged) {}

    public static final int SLOTS = 41;

    private final AbyssalGens plugin;
    private final File dir;
    private final NamespacedKey deathKey;
    private final Map<UUID, List<Snapshot>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> lastSignature = new ConcurrentHashMap<>();
    private final Map<UUID, Long> saveSeq = new ConcurrentHashMap<>();
    private BukkitTask task;

    public InventoryHistory(AbyssalGens plugin) {
        this.plugin = plugin;
        this.dir = new File(plugin.getDataFolder(), "inventories");
        this.deathKey = new NamespacedKey(plugin, "death_snapshot");
    }

    private int maxSnapshots() { return Math.max(10, plugin.getConfig().getInt("staff-suite.snapshots.max-per-player", 54)); }
    private int maxDeaths() { return Math.max(1, plugin.getConfig().getInt("staff-suite.snapshots.max-deaths", 20)); }

    public void start() {
        long minutes = Math.max(1, plugin.getConfig().getLong("staff-suite.snapshots.every-minutes", 10));
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                int sig = signature(p);
                Integer last = lastSignature.get(p.getUniqueId());
                if (last != null && last == sig) continue;
                lastSignature.put(p.getUniqueId(), sig);
                if (last == null && empty(p)) continue; // empty inventory, nothing worth saving
                take(p, Reason.PERIODIC, null, false, "");
            }
        }, minutes * 1200L, minutes * 1200L);
    }

    public void stop() {
        if (task != null) task.cancel();
        for (Player p : Bukkit.getOnlinePlayers()) take(p, Reason.LOGOUT, null, false, "", true);
    }

    private static boolean empty(Player p) {
        for (ItemStack it : p.getInventory().getContents()) if (it != null && !it.getType().isAir()) return false;
        return true;
    }

    private static int signature(Player p) {
        return Arrays.hashCode(p.getInventory().getContents());
    }

    // ------------------------------------------------------------------ snapshots

    /** Newest first. */
    public List<Snapshot> of(UUID id) {
        List<Snapshot> list = load(id);
        synchronized (list) {
            List<Snapshot> out = new ArrayList<>(list);
            java.util.Collections.reverse(out);
            return out;
        }
    }

    public Snapshot find(UUID id, long snapshotId) {
        for (Snapshot s : of(id)) if (s.id == snapshotId) return s;
        return null;
    }

    public Snapshot take(Player p, Reason reason, String cause, boolean kept, String by) {
        return take(p, reason, cause, kept, by, false);
    }

    private Snapshot take(Player p, Reason reason, String cause, boolean kept, String by, boolean syncWrite) {
        ItemStack[] contents = p.getInventory().getContents();
        List<String> items = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack it = i < contents.length ? contents[i] : null;
            items.add(it == null || it.getType().isAir() ? "" : Base64.getEncoder().encodeToString(it.serializeAsBytes()));
        }
        Location l = p.getLocation();
        List<Snapshot> list = load(p.getUniqueId());
        Snapshot s;
        synchronized (list) {
            long id = System.currentTimeMillis();
            for (Snapshot o : list) if (o.id >= id) id = o.id + 1;
            s = new Snapshot(id, reason, l.getWorld() == null ? "?" : l.getWorld().getName(), l.getX(), l.getY(), l.getZ(),
                    cause == null ? "" : cause, kept, by == null ? "" : by, items);
            list.add(s);
            prune(list);
        }
        if (reason != Reason.PERIODIC) lastSignature.put(p.getUniqueId(), signature(p));
        save(p.getUniqueId(), syncWrite);
        return s;
    }

    /** Too many: drop the oldest autosaves first, then deaths over max-deaths, then the oldest of anything. */
    private void prune(List<Snapshot> list) {
        int deaths = 0;
        for (Snapshot s : list) if (s.reason == Reason.DEATH) deaths++;
        while (deaths > maxDeaths()) {
            for (int i = 0; i < list.size(); i++) if (list.get(i).reason == Reason.DEATH) { list.remove(i); break; }
            deaths--;
        }
        while (list.size() > maxSnapshots()) {
            int drop = 0;
            for (int i = 0; i < list.size(); i++) if (list.get(i).reason == Reason.PERIODIC) { drop = i; break; }
            list.remove(drop);
        }
    }

    // ------------------------------------------------------------------ events

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        take(event.getPlayer(), Reason.LOGOUT, null, false, "");
        lastSignature.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player p = event.getPlayer();
        boolean kept = event.getKeepInventory();
        Snapshot s = take(p, Reason.DEATH, cause(p), kept, "");
        if (kept) return;
        // tag every dropped item with this death, so restoring it can find and remove the drops
        String tag = p.getUniqueId() + ":" + s.id;
        for (ItemStack drop : event.getDrops()) {
            if (drop == null || drop.getType().isAir()) continue;
            ItemMeta meta = drop.getItemMeta();
            if (meta == null) continue;
            meta.getPersistentDataContainer().set(deathKey, PersistentDataType.STRING, tag);
            drop.setItemMeta(meta);
        }
    }

    private static String cause(Player p) {
        EntityDamageEvent last = p.getLastDamageCause();
        String base = last == null ? "Unknown" : pretty(last.getCause().name());
        Player killer = p.getKiller();
        if (killer != null) return base + " (killed by " + killer.getName() + ")";
        if (last instanceof EntityDamageByEntityEvent by) {
            Entity d = by.getDamager();
            return base + " (" + pretty(d.getType().name()) + ")";
        }
        return base;
    }

    private static String pretty(String enumName) {
        String s = enumName.toLowerCase(Locale.ROOT).replace('_', ' ');
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------------ restore

    /**
     * Replaces the target's inventory with the snapshot. Main thread only. Refused if the snapshot was already
     * restored or the target is offline. Saves the current inventory first.
     */
    public RestoreResult restore(Player staff, UUID targetId, long snapshotId) {
        Player target = Bukkit.getPlayer(targetId);
        if (target == null) return new RestoreResult(false, "The player must be online to restore.", 0);
        List<Snapshot> list = load(targetId);
        Snapshot s;
        synchronized (list) {
            s = null;
            for (Snapshot o : list) if (o.id == snapshotId) s = o;
            if (s == null) return new RestoreResult(false, "That snapshot no longer exists.", 0);
            if (s.restored()) return new RestoreResult(false, "That snapshot was already restored by " + s.restoredBy
                    + " (" + StaffTools.date(s.restoredAt) + ").", 0);
            // mark first: a second click (or a second staff member) can never restore it again
            s.restoredBy = staff.getName();
            s.restoredAt = System.currentTimeMillis();
        }
        // the cursor item goes back into the inventory, so it's part of the "before" snapshot
        target.closeInventory();
        take(target, Reason.PRE_RESTORE, null, false, staff.getName());
        int purged = 0;
        if (s.reason == Reason.DEATH && !s.kept) purged = purgeDrops(targetId + ":" + s.id);
        ItemStack[] items = s.contents();
        target.getInventory().clear();
        target.getInventory().setContents(Arrays.copyOf(items, target.getInventory().getSize()));
        target.updateInventory();
        save(targetId, false);
        plugin.tools().refresh(target);
        return new RestoreResult(true, "Restored.", purged);
    }

    /** Removes items tagged with this death: on the ground (loaded chunks) and in online players' inventories. */
    private int purgeDrops(String tag) {
        int removed = 0;
        for (World w : Bukkit.getWorlds()) {
            for (Item item : w.getEntitiesByClass(Item.class)) {
                if (tagged(item.getItemStack(), tag)) {
                    removed += item.getItemStack().getAmount();
                    item.remove();
                }
            }
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            removed += purge(p.getInventory(), tag);
            removed += purge(p.getEnderChest(), tag);
            if (tagged(p.getItemOnCursor(), tag)) {
                removed += p.getItemOnCursor().getAmount();
                p.setItemOnCursor(null);
            }
        }
        return removed;
    }

    private int purge(Inventory inv, String tag) {
        int removed = 0;
        ItemStack[] c = inv.getContents();
        for (int i = 0; i < c.length; i++) {
            if (tagged(c[i], tag)) {
                removed += c[i].getAmount();
                inv.setItem(i, null);
            }
        }
        return removed;
    }

    private boolean tagged(ItemStack it, String tag) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return false;
        return tag.equals(it.getItemMeta().getPersistentDataContainer().get(deathKey, PersistentDataType.STRING));
    }

    // ------------------------------------------------------------------ storage

    private File file(UUID id) { return new File(dir, id + ".yml"); }

    private List<Snapshot> load(UUID id) {
        return cache.computeIfAbsent(id, k -> {
            List<Snapshot> list = java.util.Collections.synchronizedList(new ArrayList<>());
            File f = file(k);
            if (!f.exists()) return list;
            YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
            for (Map<?, ?> m : y.getMapList("snapshots")) {
                try {
                    Reason r = Reason.valueOf(String.valueOf(m.get("reason")));
                    List<String> items = new ArrayList<>();
                    if (m.get("items") instanceof List<?> l) for (Object o : l) items.add(o == null ? "" : String.valueOf(o));
                    Snapshot s = new Snapshot(num(m.get("id")), r, str(m.get("world")), dbl(m.get("x")), dbl(m.get("y")), dbl(m.get("z")),
                            str(m.get("cause")), Boolean.TRUE.equals(m.get("kept")), str(m.get("by")), items);
                    s.restoredBy = str(m.get("restored-by"));
                    s.restoredAt = num(m.get("restored-at"));
                    list.add(s);
                } catch (IllegalArgumentException ignored) { }
            }
            return list;
        });
    }

    private void save(UUID id, boolean sync) {
        List<Snapshot> list = load(id);
        YamlConfiguration y = new YamlConfiguration();
        List<Map<String, Object>> out = new ArrayList<>();
        synchronized (list) {
            for (Snapshot s : list) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", s.id);
                m.put("reason", s.reason.name());
                m.put("world", s.world);
                m.put("x", Math.round(s.x * 10) / 10.0);
                m.put("y", Math.round(s.y * 10) / 10.0);
                m.put("z", Math.round(s.z * 10) / 10.0);
                if (!s.cause.isEmpty()) m.put("cause", s.cause);
                if (s.reason == Reason.DEATH) m.put("kept", s.kept);
                if (!s.by.isEmpty()) m.put("by", s.by);
                if (s.restored()) {
                    m.put("restored-by", s.restoredBy);
                    m.put("restored-at", s.restoredAt);
                }
                m.put("items", new ArrayList<>(s.items));
                out.add(m);
            }
        }
        y.set("snapshots", out);
        String text = y.saveToString();
        File f = file(id);
        long seq = saveSeq.merge(id, 1L, Long::sum);
        Runnable write = () -> {
            synchronized (this) {
                if (saveSeq.getOrDefault(id, 0L) != seq) return; // a newer save of this player is on its way
                try {
                    dir.mkdirs();
                    Files.writeString(f.toPath(), text, StandardCharsets.UTF_8);
                } catch (IOException e) {
                    plugin.getLogger().log(Level.WARNING, "Could not save " + f.getName(), e);
                }
            }
        };
        if (sync || !plugin.isEnabled()) write.run();
        else Bukkit.getScheduler().runTaskAsynchronously(plugin, write);
    }

    private static String str(Object o) { return o == null ? "" : String.valueOf(o); }
    private static long num(Object o) { return o instanceof Number n ? n.longValue() : 0; }
    private static double dbl(Object o) { return o instanceof Number n ? n.doubleValue() : 0; }
}
