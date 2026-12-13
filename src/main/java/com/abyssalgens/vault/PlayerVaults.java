package com.abyssalgens.vault;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 23A Player Vaults (/pv): 54-slot private storage. How many vaults you get depends on your rank
 * (config.yml vaults.*: default 1, Disciple 2 ... Emperor 10; admins get the most). Vaults above your current
 * number (a 1-week rank ran out) keep their items, locked until you have the rank again.
 * Saved in plugins/AscendingGens/vaults/<uuid>.yml (each slot as Base64 item bytes).
 */
public final class PlayerVaults implements Listener {

    public static final int MAX_VAULTS = 10;
    public static final int SIZE = 54;
    private static final Map<String, Integer> DEFAULT_RANKS = Map.of(
            "disciple", 2, "adept", 3, "elder", 4, "sage", 5, "saint", 7, "emperor", 10);

    /** One open vault (shared if an admin and the owner look at it together). */
    public static final class Vault implements InventoryHolder {
        final UUID owner;
        final int number;
        Inventory inventory;

        Vault(UUID owner, int number) {
            this.owner = owner;
            this.number = number;
        }

        @Override
        public @NotNull Inventory getInventory() { return inventory; }
    }

    private final AbyssalGens plugin;
    private final File folder;
    private final Map<String, Vault> open = new HashMap<>();

    public PlayerVaults(AbyssalGens plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "vaults");
    }

    // ------------------------------------------------------------------ how many

    /** How many vaults this player may open (0-10). */
    public int allowed(Player player, PlayerData data) {
        var cfg = plugin.getConfig();
        int n = Math.max(0, cfg.getInt("vaults.default", 1));
        if (plugin.store().isAdmin(player)) return Math.min(MAX_VAULTS, cfg.getInt("vaults.admin", MAX_VAULTS));
        var rank = data == null ? null : plugin.store().rank(data);
        if (rank != null) n = Math.max(n, vaultsFor(rank.id()));
        // LuckPerms abyssalgens.vaults.<n>
        n = Math.max(n, plugin.store().perks().nodeAmount(player, com.abyssalgens.store.RankPerks.Amount.VAULTS));
        return Math.min(MAX_VAULTS, n);
    }

    /** Vaults a store rank gives. */
    public int vaultsFor(String rankId) {
        String id = rankId.toLowerCase(Locale.ROOT);
        return plugin.getConfig().getInt("vaults.ranks." + id, DEFAULT_RANKS.getOrDefault(id, 1));
    }

    // ------------------------------------------------------------------ open / save

    /** Opens vault `number` of `owner` for `viewer` (staff may open other players' vaults). */
    public void open(Player viewer, UUID owner, String ownerName, int number) {
        String key = owner + "#" + number;
        Vault vault = open.get(key);
        if (vault == null) {
            vault = new Vault(owner, number);
            boolean own = owner.equals(viewer.getUniqueId());
            vault.inventory = Bukkit.createInventory(vault, SIZE, Text.parse(own
                    ? "<gradient:#5EE6B0:#7C4DFF><bold>Vault #" + number
                    : "<gradient:#5EE6B0:#7C4DFF><bold>Vault #" + number + "</gradient> <dark_gray>(" + ownerName + ")"));
            vault.inventory.setContents(load(owner, number));
            open.put(key, vault);
        }
        viewer.openInventory(vault.inventory);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.6f, 1.2f);
    }

    /** How many slots of each vault are used (for the /pv menu). */
    public int[] used(UUID owner) {
        int[] out = new int[MAX_VAULTS];
        YamlConfiguration yaml = file(owner).exists() ? YamlConfiguration.loadConfiguration(file(owner)) : new YamlConfiguration();
        for (int n = 1; n <= MAX_VAULTS; n++) {
            Vault v = open.get(owner + "#" + n);
            if (v != null) {
                for (ItemStack it : v.inventory.getContents()) if (it != null && !it.getType().isAir()) out[n - 1]++;
            } else {
                var sec = yaml.getConfigurationSection("vault-" + n);
                out[n - 1] = sec == null ? 0 : sec.getKeys(false).size();
            }
        }
        return out;
    }

    private File file(UUID owner) {
        return new File(folder, owner + ".yml");
    }

    private ItemStack[] load(UUID owner, int number) {
        ItemStack[] items = new ItemStack[SIZE];
        File f = file(owner);
        if (!f.exists()) return items;
        var sec = YamlConfiguration.loadConfiguration(f).getConfigurationSection("vault-" + number);
        if (sec == null) return items;
        for (String slot : sec.getKeys(false)) {
            try {
                int i = Integer.parseInt(slot);
                if (i >= 0 && i < SIZE) items[i] = ItemStack.deserializeBytes(Base64.getDecoder().decode(sec.getString(slot, "")));
            } catch (RuntimeException e) {
                plugin.getLogger().warning("Vault " + owner + " #" + number + " slot " + slot + " could not be read: " + e.getMessage());
            }
        }
        return items;
    }

    /** Writes one vault into its owner's file (the other vaults in the file are kept). */
    private void save(Vault vault) {
        File f = file(vault.owner);
        YamlConfiguration yaml = f.exists() ? YamlConfiguration.loadConfiguration(f) : new YamlConfiguration();
        String path = "vault-" + vault.number;
        yaml.set(path, null);
        ItemStack[] items = vault.inventory.getContents();
        for (int i = 0; i < items.length; i++) {
            if (items[i] == null || items[i].getType().isAir()) continue;
            yaml.set(path + "." + i, Base64.getEncoder().encodeToString(items[i].serializeAsBytes()));
        }
        String text = yaml.saveToString();
        try {
            Files.createDirectories(folder.toPath());
            Files.writeString(f.toPath(), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().severe("Could not save vault " + vault.owner + " #" + vault.number + ": " + e.getMessage());
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof Vault vault)) return;
        save(vault);
        // AscendingGens (exploit audit): save the player's own inventory at the same moment, so a crash can't keep
        // the items both in the vault (saved) and in the inventory (not saved yet)
        for (var viewer : java.util.List.copyOf(vault.inventory.getViewers())) if (viewer instanceof Player vp) vp.saveData();
        // the closing player still counts as a viewer here
        if (vault.inventory.getViewers().size() <= 1) open.remove(vault.owner + "#" + vault.number);
        if (event.getPlayer() instanceof Player p) p.playSound(p.getLocation(), Sound.BLOCK_ENDER_CHEST_CLOSE, 0.6f, 1.2f);
    }

    /** Season reset: empties every vault of this player (open copies are cleared too). Returns the items removed. */
    public int clear(UUID owner) {
        int removed = 0;
        for (int n : used(owner)) removed += n;
        for (var it = open.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!e.getKey().startsWith(owner + "#")) continue;
            e.getValue().inventory.clear();
            it.remove();
        }
        File f = file(owner);
        if (f.exists() && !f.delete()) plugin.getLogger().warning("Could not delete vault file " + f);
        return removed;
    }

    /** Saves every open vault (plugin shutdown). */
    public void saveAll() {
        for (Vault v : open.values()) save(v);
    }
}
