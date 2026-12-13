package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Generator drops as real items. Each cycle a generator drops its item on top of itself; if something
 * is on top it pops out of a free side and falls straight down. Each item entity carries a count, so
 * a stack of 10,000 generators is still one item (and one entity). Same-tier drops on the ground merge.
 * <p>
 * Phase 21: the island's team picks them up into their inventory as normal stacks (as many as fit; the rest
 * stays on the ground) and sells them with /sell or a Sell Wand. Drops that fall into the Collector block still
 * go into it. Nobody else can pick them up, and they never despawn.
 */
public final class GenDrops implements Listener {

    private static final BlockFace[] SIDES = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};

    private final AbyssalGens plugin;
    private final IslandManager islands;
    private final NamespacedKey tierKey, countKey;
    /** The last item each generator dropped, so drops that haven't moved yet just grow. */
    private final Map<Long, UUID> lastDrop = new HashMap<>();

    GenDrops(AbyssalGens plugin, IslandManager islands) {
        this.plugin = plugin;
        this.islands = islands;
        this.tierKey = new NamespacedKey(plugin, "drop_tier");
        this.countKey = new NamespacedKey(plugin, "drop_count");
    }

    // ================================================================== dropping

    /** Drops `count` items for this stack. Returns false if there's no room around it (caller collects directly). */
    boolean drop(World world, GenStack stack, GenTier tier, long count) {
        Location at = spawnPoint(world.getBlockAt(stack.x(), stack.y(), stack.z()));
        if (at == null) return false;

        UUID previous = lastDrop.get(stack.key());
        if (previous != null && Bukkit.getEntity(previous) instanceof Item old && old.isValid()
                && old.getLocation().distanceSquared(at) < 0.6) {
            setCount(old, count(old) + count, tier);
            return true;
        }
        ItemStack stackItem = item(tier);
        Item item = world.dropItem(at, stackItem, i -> {
            i.setVelocity(new Vector(0, 0, 0));
            i.setCanPlayerPickup(true);
            i.setCanMobPickup(false);
            i.setPickupDelay(10);
            i.setUnlimitedLifetime(true);
            i.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, tier.level());
        });
        item.setVelocity(new Vector(0, 0, 0));
        setCount(item, count, tier);
        lastDrop.put(stack.key(), item.getUniqueId());
        return true;
    }

    /** On top of the generator, or (if blocked) in the middle of a free block beside it so it drops straight down. */
    private static Location spawnPoint(Block gen) {
        Block above = gen.getRelative(BlockFace.UP);
        if (above.isPassable()) return gen.getLocation().add(0.5, 1.02, 0.5);
        for (BlockFace face : SIDES) {
            Block side = gen.getRelative(face);
            if (side.isPassable()) return side.getLocation().add(0.5, 0.3, 0.5);
        }
        return null;
    }

    // ================================================================== item data

    public boolean isDrop(Entity entity) {
        return entity instanceof Item && entity.getPersistentDataContainer().has(countKey, PersistentDataType.LONG);
    }

    /** The generator tier of a drop item stack (e.g. one in a chest), or 0 if it isn't a gen drop. */
    public int tierOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return 0;
        Integer t = stack.getItemMeta().getPersistentDataContainer().get(tierKey, PersistentDataType.INTEGER);
        return t == null ? 0 : t;
    }

    private long count(Item item) {
        Long c = item.getPersistentDataContainer().get(countKey, PersistentDataType.LONG);
        return c == null ? 0 : c;
    }

    private int tier(Item item) {
        Integer t = item.getPersistentDataContainer().get(tierKey, PersistentDataType.INTEGER);
        return t == null ? 0 : t;
    }

    private void setCount(Item item, long count, GenTier tier) {
        PersistentDataContainer pdc = item.getPersistentDataContainer();
        pdc.set(countKey, PersistentDataType.LONG, count);
        if (islands.settings().dropNames) {
            // 28A: "<white><drop> <aqua>x<count>" built directly (every gen, every cycle): no MiniMessage parse
            item.customName(net.kyori.adventure.text.Component.text(tier.dropName() + " ", net.kyori.adventure.text.format.NamedTextColor.WHITE)
                    .append(net.kyori.adventure.text.Component.text("x" + Format.compact(count), net.kyori.adventure.text.format.NamedTextColor.AQUA)));
            if (!item.isCustomNameVisible()) item.setCustomNameVisible(true);
        }
    }

    // ================================================================== events

    /** Two drops of the same tier touching: add the counts into one item. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMerge(ItemMergeEvent event) {
        Item from = event.getEntity(), into = event.getTarget();
        boolean a = isDrop(from), b = isDrop(into);
        if (!a && !b) return;
        event.setCancelled(true);
        if (!a || !b || tier(from) != tier(into)) return;
        setCount(into, count(into) + count(from), islands.settings().tier(tier(into)));
        from.remove();
    }

    /** A hopper touching a drop: only the island's Collector takes it, everything else ignores it. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHopper(InventoryPickupItemEvent event) {
        Item item = event.getItem();
        if (!isDrop(item)) return;
        event.setCancelled(true);
        Location loc = event.getInventory().getLocation();
        if (loc == null) return;
        Block block = loc.getBlock();
        Island island = islands.islandAt(block);
        if (island == null || !island.isCollector(block)) return;

        long count = count(item);
        int tier = tier(item);
        item.remove();
        if (count > 0 && tier > 0) islands.collect(island, tier, count);
        block.getWorld().spawnParticle(Particle.BUBBLE_POP, block.getLocation().add(0.5, 1.1, 0.5), 3, 0.2, 0.05, 0.2, 0);
    }

    /** Phase 21: the island team picks drops up as normal stacks; everyone and everything else can't. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        Item item = event.getItem();
        if (!isDrop(item)) return;
        event.setCancelled(true);
        if (!(event.getEntity() instanceof org.bukkit.entity.Player player)) return;
        Island island = islands.islandAt(item.getLocation().getBlock());
        if (island == null || !island.isMember(player.getUniqueId())) return;
        long count = count(item);
        int tierLevel = tier(item);
        if (count <= 0 || tierLevel <= 0) {
            item.remove();
            return;
        }
        GenTier tier = islands.settings().tier(tierLevel);
        long given = give(player, tier, count);
        if (given <= 0) {
            Long last = fullWarned.get(player.getUniqueId());
            long now = System.currentTimeMillis();
            if (last == null || now - last > 3000) {
                fullWarned.put(player.getUniqueId(), now);
                player.sendActionBar(Text.parse("<red>Your inventory is full! <gray>Sell your drops with <white>/sell<gray>."));
            }
            return;
        }
        if (given >= count) {
            item.remove();
            lastDrop.values().remove(item.getUniqueId());
        } else {
            setCount(item, count - given, tier);
        }
        player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_ITEM_PICKUP, 0.3f, 1.4f);
    }

    private final Map<UUID, Long> fullWarned = new HashMap<>();

    /** 28A: one finished drop item per tier (copied on use), instead of building and parsing it every time. */
    private final Map<GenTier, ItemStack> itemCache = new HashMap<>();

    /** The drop as an inventory item: named, with its value, and tagged with its tier so /sell knows it. */
    public ItemStack item(GenTier tier) {
        ItemStack cached = itemCache.get(tier);
        if (cached == null) {
            if (itemCache.size() > 256) itemCache.clear(); // tiers changed a lot (reloads): start over
            cached = buildItem(tier);
            itemCache.put(tier, cached);
        }
        return cached.clone();
    }

    private ItemStack buildItem(GenTier tier) {
        ItemStack stack = new ItemStack(tier.drop());
        stack.editMeta(meta -> {
            meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, tier.level());
            meta.displayName(Text.parse("<!italic><white>" + tier.dropName()));
            meta.lore(java.util.List.of(
                    Text.parse("<!italic><gray>Generator drop <dark_gray>(Tier " + tier.level() + ")"),
                    Text.parse("<!italic><gray>Worth <#3DDC84>◆" + Format.compact(tier.value()) + " <gray>each <dark_gray>(x your Spirit Stones multi)"),
                    Text.parse("<!italic><dark_gray>Same price as in the Collector"),
                    Text.parse("<!italic><yellow>Sell with /sell <gray>or a <white>Sell Wand")));
            meta.setMaxStackSize(64);
        });
        return stack;
    }

    /** Puts up to `count` drops into the player's inventory (only as many as fit). Returns how many went in. */
    private long give(org.bukkit.entity.Player player, GenTier tier, long count) {
        ItemStack template = item(tier);
        int max = template.getMaxStackSize();
        var inv = player.getInventory();
        long room = 0;
        for (ItemStack s : inv.getStorageContents()) {
            if (s == null || s.getType().isAir()) room += max;
            else if (s.isSimilar(template)) room += Math.max(0, max - s.getAmount());
            if (room >= count) break;
        }
        long give = Math.min(count, room);
        long left = give;
        while (left > 0) {
            ItemStack part = template.clone();
            part.setAmount((int) Math.min(max, left));
            var over = inv.addItem(part);
            int notAdded = over.values().stream().mapToInt(ItemStack::getAmount).sum();
            left -= part.getAmount() - notAdded;
            if (notAdded > 0) break;
        }
        return give - left;
    }

    /** Phase 21: drops in your hand can't be placed as blocks. */
    @EventHandler(ignoreCancelled = true)
    public void onPlace(org.bukkit.event.block.BlockPlaceEvent event) {
        if (tierOf(event.getItemInHand()) > 0) event.setCancelled(true);
    }

    /** Sells every gen drop in this player's inventory (Money goes through their island's multis). Returns the Money. */
    public double sellInventory(org.bukkit.entity.Player player, com.abyssalgens.data.PlayerData data, double extra) {
        var inv = player.getInventory();
        Map<Integer, Long> counts = new HashMap<>();
        ItemStack[] contents = inv.getStorageContents();
        for (int i = 0; i < contents.length; i++) {
            int tier = tierOf(contents[i]);
            if (tier <= 0) continue;
            counts.merge(tier, (long) contents[i].getAmount(), Long::sum);
            contents[i] = null;
        }
        if (counts.isEmpty()) return 0;
        inv.setStorageContents(contents);
        return islands.sellDrops(islands.islandOf(player.getUniqueId()), data, counts, extra);
    }

    /** /sell hand: sells the gen drops in the player's main hand. Returns the Money (0 = nothing to sell). */
    public double sellHand(org.bukkit.entity.Player player, com.abyssalgens.data.PlayerData data, double extra) {
        var inv = player.getInventory();
        ItemStack hand = inv.getItemInMainHand();
        int tier = tierOf(hand);
        if (tier <= 0) return 0;
        Map<Integer, Long> counts = new HashMap<>();
        counts.put(tier, (long) hand.getAmount());
        inv.setItemInMainHand(null);
        return islands.sellDrops(islands.islandOf(player.getUniqueId()), data, counts, extra);
    }

    /** The collector hopper never passes items on or pulls them from chests. */
    @EventHandler(ignoreCancelled = true)
    public void onMove(InventoryMoveItemEvent event) {
        if (isCollector(event.getSource().getLocation()) || isCollector(event.getDestination().getLocation())) {
            event.setCancelled(true);
        }
    }

    private boolean isCollector(Location loc) {
        if (loc == null || !islands.isIslandWorld(loc.getWorld())) return false;
        Block block = loc.getBlock();
        Island island = islands.islandAt(block);
        return island != null && island.isCollector(block);
    }

    void forget(GenStack stack) {
        lastDrop.remove(stack.key());
    }
}
