package com.abyssalgens.armor;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.trim.ArmorTrim;
import org.bukkit.inventory.meta.trim.TrimMaterial;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Phase 9B: Shard armor (armor.yml). 120 sets x 4 pieces (18L: 30 Atlantic themes with 3D hats), each piece levels up to 10 with Shards;
 * a full set unlocks the next. The levels bought give Money / XP / Token / Shard multis
 * (the "Armor" multiplier source). The current set is worn as locked, unbreakable armor.
 */
public final class Armor implements Listener {

    public enum Piece {
        HELMET("Helmet", "_HELMET", EquipmentSlot.HEAD),
        CHESTPLATE("Chestplate", "_CHESTPLATE", EquipmentSlot.CHEST),
        LEGGINGS("Leggings", "_LEGGINGS", EquipmentSlot.LEGS),
        BOOTS("Boots", "_BOOTS", EquipmentSlot.FEET);

        public final String display;
        final String suffix;
        public final EquipmentSlot slot;

        Piece(String display, String suffix, EquipmentSlot slot) {
            this.display = display;
            this.suffix = suffix;
            this.slot = slot;
        }
    }

    /** model: the resource-pack set key (e.g. atl_castaway_1) for the 3D hat and custom armor, or null. */
    /**
     * renderer3d (armor.yml {@code renderer: obj3}): the set is real worn 3D armour from the obj3 pipeline
     * (tools/objcubed). Each piece then uses its own equipment asset {@code <model>_<piece>} (the helmet too), is
     * never dyed (the shader reads the dye as data), and {@code icon} (optional) names the inventory icons as
     * {@code <icon>/<piece>}.
     */
    public record ArmorSet(int index, String name, String material, String color, String trim, String trimMaterial,
                           String model, boolean modelHelmet, boolean renderer3d, String icon) {
        public String styled() {
            return "<" + color + "><bold>" + name + "</bold>";
        }
    }

    /** Rewards armor boosts, in display order. */
    public static final Reward[] REWARDS = {Reward.MONEY, Reward.XP, Reward.TOKENS, Reward.SHARDS};

    private final AbyssalGens plugin;
    private final ConfigFile file;
    private final NamespacedKey tag;
    private final List<ArmorSet> sets = new ArrayList<>();
    private final Map<Reward, Double> maxMulti = new EnumMap<>(Reward.class);
    private int levelsPerPiece = 10;
    private double baseCost = 25, costGrowth = 1.0038;
    /** 30B: armor bonuses are this share of the max-multi curve (1/3 = a third of every bonus). */
    private double bonusScale = 1;
    private boolean wear = true;

    public Armor(AbyssalGens plugin) {
        this.plugin = plugin;
        this.file = new ConfigFile(plugin, "armor.yml");
        this.tag = new NamespacedKey(plugin, "armor");
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Armor"; }
            @Override public double get(PlayerData data, Reward reward) {
                return multi(reward, levels(data));
            }
        });
    }

    // ------------------------------------------------------------------ config

    public void load() {
        sets.clear();
        maxMulti.clear();
        YamlConfiguration y = file.loadVersioned();
        levelsPerPiece = Math.max(1, y.getInt("levels-per-piece", 10));
        for (Reward r : REWARDS) {
            maxMulti.put(r, Math.max(1, y.getDouble("max-multi." + r.name().toLowerCase(Locale.ROOT), 1)));
        }
        bonusScale = Math.max(0, y.getDouble("bonus-scale", 1));
        baseCost = Math.max(1, y.getDouble("base-cost", 25));
        costGrowth = Math.max(1, y.getDouble("cost-growth", 1.0038));
        wear = y.getBoolean("wear", true);
        for (Map<?, ?> m : y.getMapList("sets")) {
            String material = String.valueOf(m.containsKey("material") ? m.get("material") : "LEATHER").toUpperCase(Locale.ROOT);
            if (Material.matchMaterial(material + "_HELMET") == null) material = "LEATHER";
            sets.add(new ArmorSet(sets.size(), String.valueOf(m.containsKey("name") ? m.get("name") : "Set " + (sets.size() + 1)), material,
                    String.valueOf(m.containsKey("color") ? m.get("color") : "#FFFFFF"),
                    m.containsKey("trim") ? String.valueOf(m.get("trim")).toLowerCase(Locale.ROOT) : null,
                    m.containsKey("trim-material") ? String.valueOf(m.get("trim-material")).toLowerCase(Locale.ROOT) : null,
                    m.containsKey("model") ? String.valueOf(m.get("model")).toLowerCase(Locale.ROOT) : null,
                    Boolean.TRUE.equals(m.get("model-helmet")),
                    "obj3".equalsIgnoreCase(String.valueOf(m.get("renderer"))),
                    m.containsKey("icon") ? String.valueOf(m.get("icon")).toLowerCase(Locale.ROOT) : null));
        }
        if (sets.isEmpty()) sets.add(new ArmorSet(0, "Basic", "LEATHER", "#FFFFFF", null, null, null, false, false, null));
        for (Player p : Bukkit.getOnlinePlayers()) equip(p);
    }

    public List<ArmorSet> sets() { return Collections.unmodifiableList(sets); }
    public int levelsPerPiece() { return levelsPerPiece; }
    public int totalLevels() { return sets.size() * 4 * levelsPerPiece; }

    // ------------------------------------------------------------------ progress

    /** The player's current set (clamped to the list). */
    public ArmorSet current(PlayerData data) {
        return sets.get(Math.min(sets.size() - 1, data.armorSet()));
    }

    public int level(PlayerData data, Piece piece) {
        return Math.min(levelsPerPiece, data.armorLevel(piece.ordinal()));
    }

    /** Levels bought over every set. */
    public int levels(PlayerData data) {
        int set = Math.min(sets.size() - 1, data.armorSet());
        int sum = set * 4 * levelsPerPiece;
        for (Piece p : Piece.values()) sum += level(data, p);
        return Math.min(totalLevels(), sum);
    }

    public boolean maxed(PlayerData data) {
        return levels(data) >= totalLevels();
    }

    /** The multi for this many levels bought (x1 at 0, max-multi with everything). */
    public double multi(Reward reward, int levels) {
        double max = maxMulti.getOrDefault(reward, 1.0);
        if (max <= 1 || levels <= 0) return 1;
        double full = Math.pow(max, Math.min(1.0, levels / (double) totalLevels()));
        // 30B: bonus-scale shrinks the bonus part (1/3: +90% -> +30%) at every level
        return 1 + (full - 1) * bonusScale;
    }

    /** The multi with a whole set (0-based index) maxed. */
    public double multiAfterSet(Reward reward, int set) {
        return multi(reward, (set + 1) * 4 * levelsPerPiece);
    }

    /** Shards for the next level when `levels` are already bought. */
    public double cost(int levels) {
        return Math.ceil(baseCost * Math.pow(costGrowth, levels));
    }

    /** Shards to max every piece of the current set from where it is now. */
    public double costToFinishSet(PlayerData data) {
        int done = levels(data);
        int end = Math.min(totalLevels(), (Math.min(sets.size() - 1, data.armorSet()) + 1) * 4 * levelsPerPiece);
        double sum = 0;
        for (int l = done; l < end; l++) sum += cost(l);
        return sum;
    }

    /** Buys up to `amount` levels of one piece. Returns how many were bought. */
    public int buy(Player player, PlayerData data, Piece piece, int amount) {
        int bought = 0;
        while (bought < amount && level(data, piece) < levelsPerPiece) {
            double cost = cost(levels(data));
            if (!data.take(Currency.SHARDS, cost)) break;
            data.armorLevel(piece.ordinal(), level(data, piece) + 1);
            bought++;
        }
        if (bought > 0) afterBuy(player, data);
        return bought;
    }

    /** Buy Max: levels the lowest piece first, over every set, until the Shards run out. */
    public int buyMax(Player player, PlayerData data) {
        int bought = 0;
        while (!maxed(data)) {
            Piece lowest = Piece.HELMET;
            for (Piece p : Piece.values()) if (level(data, p) < level(data, lowest)) lowest = p;
            if (level(data, lowest) >= levelsPerPiece) {
                if (!advance(player, data)) break;
                continue;
            }
            if (!data.take(Currency.SHARDS, cost(levels(data)))) break;
            data.armorLevel(lowest.ordinal(), level(data, lowest) + 1);
            bought++;
            advance(player, data);
        }
        if (bought > 0) afterBuy(player, data);
        return bought;
    }

    /** Moves to the next set when every piece of this one is maxed. */
    private boolean advance(Player player, PlayerData data) {
        if (data.armorSet() >= sets.size() - 1) return false;
        for (Piece p : Piece.values()) if (level(data, p) < levelsPerPiece) return false;
        data.armorSet(data.armorSet() + 1);
        for (Piece p : Piece.values()) data.armorLevel(p.ordinal(), 0);
        ArmorSet next = current(data);
        if (player != null) {
            Text.send(plugin, player, "<gray>Set complete! You unlocked " + next.styled() + " <dark_gray>(Set "
                    + (next.index() + 1) + "/" + sets.size() + ")");
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.3f);
        }
        return true;
    }

    private void afterBuy(Player player, PlayerData data) {
        advance(player, data);
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_NETHERITE, 0.7f, 1.2f);
        equip(player);
        plugin.tools().refresh(player);
    }

    // ------------------------------------------------------------------ items

    /** The look of one piece of a set (no lore), for menus and for wearing. */
    public ItemStack piece(ArmorSet set, Piece piece) {
        Material mat = Material.matchMaterial(set.material() + piece.suffix);
        if (mat == null) mat = Material.matchMaterial("LEATHER" + piece.suffix);
        ItemStack item = Items.icon(mat);
        item.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay()
                .addHiddenComponents(DataComponentTypes.ATTRIBUTE_MODIFIERS, DataComponentTypes.UNBREAKABLE,
                        DataComponentTypes.ENCHANTMENTS, DataComponentTypes.DYED_COLOR, DataComponentTypes.TRIM)
                .build());
        item.editMeta(meta -> {
            meta.setUnbreakable(true);
            // Phase 11: soulbound. Curse of Binding stops the client taking it off; Vanishing for good measure
            meta.addEnchant(org.bukkit.enchantments.Enchantment.BINDING_CURSE, 1, true);
            meta.addEnchant(org.bukkit.enchantments.Enchantment.VANISHING_CURSE, 1, true);
            meta.setEnchantmentGlintOverride(false);
            if (meta instanceof LeatherArmorMeta leather && !(set.renderer3d() && custom(set))) {
                try {
                    leather.setColor(Color.fromRGB(Integer.parseInt(set.color().replace("#", ""), 16)));
                } catch (NumberFormatException ignored) { }
            }
            if (meta instanceof ArmorMeta armor && set.trim() != null && set.trimMaterial() != null && !custom(set)) {
                TrimPattern pattern = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_PATTERN)
                        .get(NamespacedKey.minecraft(set.trim()));
                TrimMaterial material = RegistryAccess.registryAccess().getRegistry(RegistryKey.TRIM_MATERIAL)
                        .get(NamespacedKey.minecraft(set.trimMaterial()));
                if (pattern != null && material != null) armor.setTrim(new ArmorTrim(material, pattern));
            }
        });
        if (custom(set) && set.renderer3d() && set.model().contains(":")) {
            // worn 3D armour (obj3): one equipment asset per piece, helmet included; the icon is a separate item model
            // The helmet is a vanilla item model worn on the head (<model>/helmet, no equipment asset): it renders far
            // cheaper than an obj3 head piece and doubles as a 3D inventory icon.
            String suffix = piece.name().toLowerCase(Locale.ROOT);
            if (piece == Piece.HELMET) {
                com.abyssalgens.util.CustomModels.setModel(item, set.model() + "/helmet");
                item.setData(DataComponentTypes.EQUIPPABLE, io.papermc.paper.datacomponent.item.Equippable.equippable(piece.slot).build());
                return item;
            }
            String icon = set.icon() != null ? set.icon() + "/" + suffix : set.model() + "/" + suffix;
            com.abyssalgens.util.CustomModels.setModel(item, icon);
            item.setData(DataComponentTypes.EQUIPPABLE, io.papermc.paper.datacomponent.item.Equippable.equippable(piece.slot)
                    .assetId(net.kyori.adventure.key.Key.key(set.model() + "_" + suffix)).build());
            return item;
        }
        if (custom(set)) {
            // Atlantic sets: the helmet is a 3D hat (an item model with no armor asset, so the game draws the
            // model on the head like a carved pumpkin); the other pieces use the set's own armor textures
            String key = set.model();
            String suffix = piece.name().toLowerCase(Locale.ROOT);
            boolean equipmentAsset = key.contains(":");
            String itemModel = equipmentAsset ? key + "/" + suffix
                    : "abyssal:" + key + (piece == Piece.HELMET ? "_hat" : "_" + suffix);
            if (com.abyssalgens.util.CustomModels.setModel(item, itemModel)) {
                io.papermc.paper.datacomponent.item.Equippable.Builder eq =
                        io.papermc.paper.datacomponent.item.Equippable.equippable(piece.slot);
                if (equipmentAsset && (piece != Piece.HELMET || !set.modelHelmet())) {
                    eq.assetId(net.kyori.adventure.key.Key.key(key));
                }
                else if (piece != Piece.HELMET) eq.assetId(net.kyori.adventure.key.Key.key("abyssal", key));
                item.setData(DataComponentTypes.EQUIPPABLE, eq.build());
            }
        }
        return item;
    }

    /** Does this set use the resource pack's 3D hat and armor (and is the pack on)? */
    private boolean custom(ArmorSet set) {
        return set.model() != null && !set.model().isBlank() && plugin.models().packOn();
    }

    public boolean isArmor(ItemStack item) {
        // cheap checks first: only wearable armor pieces can be ours (getItemMeta copies the whole item)
        if (item == null || item.isEmpty()) return false;
        String type = item.getType().name();
        if (!type.endsWith("_HELMET") && !type.endsWith("_CHESTPLATE") && !type.endsWith("_LEGGINGS") && !type.endsWith("_BOOTS")) return false;
        return item.hasItemMeta() && item.getPersistentDataContainer().has(tag, PersistentDataType.BYTE);
    }

    /** Puts the current set on the player (locked). Leaves real armor alone if wearing is off. */
    public void equip(Player player) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        var inv = player.getInventory();
        if (!wear) {
            for (Piece p : Piece.values()) if (isArmor(inv.getItem(p.slot))) inv.setItem(p.slot, null);
            return;
        }
        ArmorSet set = current(data);
        // Phase 11: the hover shows the multis the armor gives right now
        int total = levels(data);
        List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
        lore.add(Text.item("<#B388FF>✦ Soulbound <dark_gray>- can't be removed"));
        lore.add(Text.item(""));
        lore.add(Text.item("<gray>Armor multis:"));
        for (Reward r : REWARDS) {
            lore.add(Text.item(" " + r.tag() + r.symbol() + " " + r.displayName() + " <white>x" + Format.compact(multi(r, total))
                    + " <dark_gray>(max x" + Format.compact(multi(r, totalLevels())) + ")"));
        }
        lore.add(Text.item(""));
        lore.add(Text.item("<gray>Levels: <white>" + Format.full(total) + "<gray>/" + Format.full(totalLevels())
                + " <dark_gray>| Set " + (set.index() + 1) + "/" + sets.size()));
        lore.add(Text.item("<yellow>/armor <gray>to level up"));
        for (Piece p : Piece.values()) {
            ItemStack old = inv.getItem(p.slot);
            if (old != null && !old.getType().isAir() && !isArmor(old)) {
                // a real item is in the slot: move it to the inventory (or drop it) first
                var left = inv.addItem(old);
                left.values().forEach(i -> player.getWorld().dropItem(player.getLocation(), i));
            }
            ItemStack item = piece(set, p);
            int lvl = level(data, p);
            item.editMeta(meta -> {
                meta.displayName(Text.item(set.styled() + " " + p.display + " <gray>(Lvl " + lvl + "/" + levelsPerPiece + ")"));
                meta.lore(lore);
                meta.getPersistentDataContainer().set(tag, PersistentDataType.BYTE, (byte) 1);
            });
            inv.setItem(p.slot, item);
        }
    }

    public String multiLine(int levels) {
        StringBuilder sb = new StringBuilder();
        for (Reward r : REWARDS) {
            if (!sb.isEmpty()) sb.append(" ");
            sb.append(r.tag()).append(r.symbol()).append(" x").append(Format.compact(multi(r, levels)));
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ locking

    private org.bukkit.scheduler.BukkitTask guard;

    /**
     * Phase 11: once a second, anyone whose armor slots aren't their locked set gets it put back,
     * and any loose copy (inventory, cursor) is deleted. Catches every way around the click locks
     * (creative inventory, other plugins, lag).
     */
    public void startGuard() {
        if (guard != null) guard.cancel();
        guard = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!wear) return;
            for (Player player : Bukkit.getOnlinePlayers()) {
                var inv = player.getInventory();
                ItemStack[] storage = inv.getStorageContents();
                for (int i = 0; i < storage.length; i++) if (isArmor(storage[i])) inv.setItem(i, null);
                if (isArmor(inv.getItemInOffHand())) inv.setItemInOffHand(null);
                if (isArmor(player.getItemOnCursor())) player.setItemOnCursor(null);
                boolean ok = true;
                for (Piece p : Piece.values()) if (!isArmor(inv.getItem(p.slot))) ok = false;
                if (!ok) equip(player);
            }
        }, 20L, 20L);
    }

    /** A soulbound piece never exists as a dropped item. */
    @EventHandler(ignoreCancelled = true)
    public void onItemSpawn(org.bukkit.event.entity.ItemSpawnEvent event) {
        if (isArmor(event.getEntity().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onCreative(org.bukkit.event.inventory.InventoryCreativeEvent event) {
        if (!wear || !(event.getWhoClicked() instanceof Player player)) return;
        if (isArmor(event.getCurrentItem()) || isArmor(event.getCursor())) {
            event.setCancelled(true);
            Bukkit.getScheduler().runTask(plugin, () -> { if (player.isOnline()) { equip(player); player.updateInventory(); } });
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) equip(player);
        }, 2L);
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) equip(player);
        });
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(this::isArmor);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isArmor(event.getItemDrop().getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        boolean locked = isArmor(event.getCurrentItem()) || isArmor(event.getCursor())
                || (event.getSlotType() == InventoryType.SlotType.ARMOR && wear)
                || (event.getClick() == ClickType.NUMBER_KEY && isArmor(player.getInventory().getItem(event.getHotbarButton())));
        if (locked) event.setCancelled(true);
    }

    /** Right-clicking armor in your hand would swap it with the locked set: block that. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(org.bukkit.event.player.PlayerInteractEvent event) {
        if (!wear || event.getItem() == null) return;
        String name = event.getItem().getType().name();
        if (name.endsWith("_HELMET") || name.endsWith("_CHESTPLATE") || name.endsWith("_LEGGINGS")
                || name.endsWith("_BOOTS") || name.equals("ELYTRA")) {
            event.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDrag(InventoryDragEvent event) {
        if (isArmor(event.getOldCursor())) {
            event.setCancelled(true);
            return;
        }
        if (!wear || event.getView().getBottomInventory().getType() != InventoryType.PLAYER) return;
        int top = event.getView().getTopInventory().getSize();
        for (int raw : event.getRawSlots()) {
            if (raw < top) continue;
            if (event.getView().getSlotType(raw) == InventoryType.SlotType.ARMOR) {
                event.setCancelled(true);
                return;
            }
        }
    }
}
