package com.abyssalgens.island;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.menu.CollectorMenu;
import com.abyssalgens.menu.GeneratorMenu;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Island protection (only the owner builds on their plot), placing and stacking generators,
 * the generator / collector right-click menus, the personal world border and void rescue.
 */
public final class IslandListener implements Listener {

    private final AbyssalGens plugin;
    private final IslandManager islands;

    private final org.bukkit.NamespacedKey lastSpot;

    public IslandListener(AbyssalGens plugin, IslandManager islands) {
        this.plugin = plugin;
        this.islands = islands;
        this.lastSpot = new org.bukkit.NamespacedKey(plugin, "island_last_spot");
    }

    private boolean inIslands(Location loc) {
        return islands.isIslandWorld(loc.getWorld());
    }

    private void denyBar(Player player, String message) {
        player.sendActionBar(Text.parse(message));
    }

    // ================================================================= border + slots

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        islands.syncSlots(player);
        later(player);
        // 14E: island worlds are unloaded while empty, so a player who logged out on their island is put
        // at the main spawn by the server. Send them back to where they were.
        String saved = player.getPersistentDataContainer().get(lastSpot, org.bukkit.persistence.PersistentDataType.STRING);
        if (saved != null) player.getPersistentDataContainer().remove(lastSpot);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!player.isOnline()) return;
            Island here = islands.islandOfWorld(player.getWorld());
            boolean legacy = player.getWorld().getName().equals(islands.settings().world);
            if ((here != null && !islands.canEnter(player, here)) || (legacy && !player.hasPermission("abyssalgens.admin"))) {
                Island own = islands.islandOf(player.getUniqueId());
                Location home = own == null ? null : islands.home(own);
                com.abyssalgens.util.Teleports.send(plugin, player, home != null ? home : islands.spawn());
                return;
            }
            if (saved == null) return;
            String[] p = saved.split(";");
            Island own = islands.islandOf(player.getUniqueId());
            if (p.length != 6 || own == null || !p[0].equals(own.worldName()) || player.getWorld().getName().equals(p[0])) return;
            Location home = islands.home(own);
            if (home == null) return;
            try {
                Location back = new Location(home.getWorld(), Double.parseDouble(p[1]), Double.parseDouble(p[2]),
                        Double.parseDouble(p[3]), Float.parseFloat(p[4]), Float.parseFloat(p[5]));
                com.abyssalgens.util.Teleports.send(plugin, player, islands.islandAt(back) == own ? back : home);
            } catch (NumberFormatException e) {
                com.abyssalgens.util.Teleports.send(plugin, player, home);
            }
        }, 5L);
    }

    @EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Island here = islands.islandOfWorld(player.getWorld());
        if (here == null || !here.isMember(player.getUniqueId())) return;
        Location l = player.getLocation();
        player.getPersistentDataContainer().set(lastSpot, org.bukkit.persistence.PersistentDataType.STRING,
                here.worldName() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch());
    }

    /** 14E: islands are private. Only the team (and admins) can go to an island's world. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onTeleportGuard(PlayerTeleportEvent event) {
        if (event.getTo().getWorld() == event.getFrom().getWorld()) return;
        Player player = event.getPlayer();
        Island target = islands.islandOfWorld(event.getTo().getWorld());
        boolean legacy = event.getTo().getWorld().getName().equals(islands.settings().world);
        if (target != null && islands.canEnter(player, target)) return;
        // a public player warp (/pwarp) lets visitors in: they can look around, the build protection still applies
        if (target != null && plugin.playerWarps() != null && plugin.playerWarps().hasPass(player, event.getTo().getWorld())) return;
        if (target == null && !legacy) return;
        if (legacy && player.hasPermission("abyssalgens.admin")) return;
        event.setCancelled(true);
        Text.send(plugin, player, "<red>You can't teleport to other players' islands.");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        later(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        later(event.getPlayer());
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        later(event.getPlayer());
    }

    private void later(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) islands.updateBorder(player);
        });
    }

    // ================================================================= movement

    @EventHandler(ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (!inIslands(to)) return;
        Location from = event.getFrom();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ()) return;
        Player player = event.getPlayer();

        if (to.getY() < islands.settings().minY() - 30) {
            rescue(player);
            return;
        }
        if (islands.canBypass(player) || islands.islandAt(to) != null) return;
        if (islands.islandAt(from) != null) {
            event.setTo(from.clone().setDirection(to.getDirection()));
        } else {
            rescue(player);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onVoid(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.VOID) return;
        if (!(event.getEntity() instanceof Player player) || !inIslands(player.getLocation())) return;
        event.setCancelled(true);
        rescue(player);
    }

    /** Back to the island they fell from, else their own island, else spawn. */
    private void rescue(Player player) {
        Island island = islands.islandOfWorld(player.getWorld());
        if (island == null || !islands.canEnter(player, island)) island = islands.islandOf(player.getUniqueId());
        Location home = island != null ? islands.home(island) : null;
        Location target = home != null ? home : islands.spawn();
        player.setFallDistance(0);
        com.abyssalgens.util.Teleports.send(plugin, player, target);
    }

    // ================================================================= placing generators

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlockPlaced();
        ItemStack hand = event.getItemInHand();
        int tier = islands.tierOf(hand);
        boolean islandWorld = inIslands(block.getLocation());

        if (islandWorld && !islands.canBuild(player, block)) {
            event.setCancelled(true);
            denyBar(player, "<red>You can only build on your own island.");
            return;
        }
        if (islands.isCollectorItem(hand)) {
            event.setCancelled(true); // 15E: the collector stays in your inventory
            return;
        }
        if (tier <= 0) return;

        Island island = islandWorld ? islands.islandAt(block) : null;
        if (island == null || !island.isMember(player.getUniqueId())) {
            event.setCancelled(true);
            denyBar(player, "<red>Generators can only be placed on your own island. <gray>(/is)");
            return;
        }
        PlayerData data = islands.ownerData(island); // Gen Slots are the owner's
        if (data == null) {
            event.setCancelled(true);
            denyBar(player, "<red>The island owner has to be online to add generators (they use their Gen Slots).");
            return;
        }
        GenTier genTier = islands.settings().tier(tier);
        // economy overhaul: a traded / gifted generator can't skip the prestige gate (prestige-locks)
        if (data.prestige() < genTier.prestige()) {
            event.setCancelled(true);
            denyBar(player, "<red>" + genTier.name() + " needs Ascension " + com.abyssalgens.util.Format.full(genTier.prestige())
                    + " (the island owner's).");
            return;
        }

        // 24D: a bundle places every generator it holds (what doesn't fit comes back as items)
        int count = islands.countOf(hand);
        if (count > 1) {
            GenStack nearBundle = islands.nearbyStack(island, block, tier);
            int roomNear = nearBundle == null ? 0 : islands.room(data, island, nearBundle);
            if (roomNear >= 1) {
                event.setCancelled(true);
                int add = Math.min(count, roomNear);
                hand.setAmount(hand.getAmount() - 1);
                islands.addGenerators(island, nearBundle, add);
                if (count - add > 0) islands.give(player, genTier, count - add);
                stacked(player, genTier, nearBundle);
                return;
            }
            int roomNew = islands.room(data, island, null);
            if (roomNew < 1) {
                event.setCancelled(true);
                outOfSlots(player, data);
                return;
            }
            int put = Math.min(count, roomNew);
            islands.placeGen(island, block, genTier, put); // the server uses up the bundle item
            if (count - put > 0) {
                int rest = count - put;
                Bukkit.getScheduler().runTask(plugin, () -> islands.give(player, genTier, rest));
                Text.send(plugin, player, "<gray>Only <white><put></white> fit, so <white><rest></white> came back to you.",
                        Text.ph("put", Format.full(put)), Text.ph("rest", Format.full(rest)));
            }
            player.playSound(block.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
            player.sendActionBar(Text.parse("<#00E5FF>Placed <white><name> <dark_gray>× <#00E5FF><amount>",
                    Text.ph("name", genTier.name()), Text.ph("amount", Format.full(put))));
            return;
        }

        GenStack near = islands.nearbyStack(island, block, tier);
        if (near != null && islands.room(data, island, near) >= 1) {
            event.setCancelled(true);
            hand.setAmount(hand.getAmount() - 1);
            islands.addGenerators(island, near, 1);
            stacked(player, genTier, near);
            return;
        }
        if (islands.room(data, island, null) < 1) {
            event.setCancelled(true);
            outOfSlots(player, data);
            return;
        }
        islands.placeGen(island, block, genTier, 1);
        player.playSound(block.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.2f);
        player.sendActionBar(Text.parse("<#00E5FF>Placed <white><name><gray> · right-click it to upgrade or add more",
                Text.ph("name", genTier.name())));
    }

    /** 24D: the whole stack back as items (a normal stack up to 64, else bundles of up to 512). */
    public static void pickUpAll(Player player, Island island, GenStack stack) {
        AbyssalGens plugin = AbyssalGens.getPlugin(AbyssalGens.class);
        IslandManager islands = plugin.islands();
        int amount = stack.amount();
        if (amount <= 0) return;
        GenTier tier = islands.settings().tier(stack.tier());
        islands.removeGenerators(island, stack, amount);
        islands.give(player, tier, amount);
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 0.9f);
        Text.send(plugin, player, "<gray>Picked up the whole stack: <white><amount>x <tier></white>.",
                Text.ph("amount", Format.full(amount)), Text.ph("tier", tier.name()));
    }

    private void stacked(Player player, GenTier tier, GenStack stack) {
        player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.6f);
        player.sendActionBar(Text.parse("<#00E5FF>Stacked! <white><name> <dark_gray>× <#00E5FF><amount>",
                Text.ph("name", tier.name()), Text.ph("amount", stack.amount())));
    }

    private void outOfSlots(Player player, PlayerData data) {
        player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        Text.send(plugin, player, "<red>You're out of Gen Slots (<used>/<max>).",
                Text.ph("used", data.genSlotsUsed()), Text.ph("max", data.genSlotsTotal()));
    }

    // ================================================================= breaking

    @EventHandler(priority = EventPriority.LOW)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (!inIslands(block.getLocation())) return;
        Player player = event.getPlayer();
        Island island = islands.islandAt(block);

        if (island != null && island.isCollector(block)) {
            event.setCancelled(true);
            if (!island.isMember(player.getUniqueId())) {
                denyBar(player, "<red>That's not your Collector.");
                return;
            }
            // breaking it gives the Collector item back (to place it somewhere else); nothing stored is lost
            islands.removeCollectorBlock(island);
            if (plugin.collectorItem() != null) plugin.collectorItem().ensureTeam(island);
            player.sendActionBar(Text.parse("<gray>Collector picked up. <dark_gray>(right-click a block to place it again, drops are kept)"));
            return;
        }
        GenStack stack = island == null ? null : island.gen(block);
        if (stack != null) {
            if (islands.canBypass(player) && !island.isMember(player.getUniqueId())) {
                // admin clean-up: removes the stack without giving items
                islands.removeGenerators(island, stack, stack.amount());
                event.setDropItems(false);
                return;
            }
            event.setCancelled(true);
            denyBar(player, island.isMember(player.getUniqueId())
                    ? "<gray>Right-click the generator to upgrade it or pick it up."
                    : "<red>That's not your generator.");
            return;
        }
        if (!islands.canBuild(player, block)) {
            event.setCancelled(true);
            denyBar(player, "<red>You can only build on your own island.");
        }
    }

    // ================================================================= right-click menus

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block == null || !inIslands(block.getLocation())) return;
        Player player = event.getPlayer();

        if (event.getAction() == Action.PHYSICAL) {
            if (!islands.canBuild(player, block)) event.setCancelled(true);
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (plugin.sellWands() != null && plugin.sellWands().isWand(event.getItem())) {
            event.setCancelled(true);
            if (event.getHand() == EquipmentSlot.HAND) plugin.sellWands().use(player, block);
            return;
        }

        Island island = islands.islandAt(block);
        boolean special = island != null && (island.isCollector(block) || island.gen(block) != null);
        if (!special) {
            if (!islands.canBuild(player, block)) event.setUseInteractedBlock(Event.Result.DENY);
            return;
        }
        event.setCancelled(true);
        if (event.getHand() != EquipmentSlot.HAND) return;

        if (!island.isMember(player.getUniqueId())) {
            player.sendActionBar(Text.parse("<gray>This belongs to <#00E5FF><owner><gray>'s island.",
                    Text.ph("owner", island.ownerName())));
            return;
        }
        if (island.isCollector(block)) {
            player.playSound(block.getLocation(), Sound.BLOCK_CONDUIT_ACTIVATE, 0.5f, 1.5f);
            new CollectorMenu(plugin, player, island).open();
            return;
        }

        GenStack stack = island.gen(block);
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (islands.tierOf(hand) == stack.tier()) {
            PlayerData data = islands.ownerData(island);
            if (data == null) {
                denyBar(player, "<red>The island owner has to be online to add generators (they use their Gen Slots).");
                return;
            }
            // 24D: one item (a bundle = all it holds), or sneak for everything in your hand
            long want = player.isSneaking() ? islands.gensIn(hand) : islands.countOf(hand);
            int amount = (int) Math.min(want, islands.room(data, island, stack));
            if (amount <= 0) {
                outOfSlots(player, data);
                return;
            }
            islands.takeFromHand(player, amount);
            islands.addGenerators(island, stack, amount);
            stacked(player, islands.settings().tier(stack.tier()), stack);
            return;
        }
        // 24D: sneak + right-click with an empty hand picks the whole stack up at once
        if (player.isSneaking() && (hand == null || hand.getType().isAir())) {
            pickUpAll(player, island, stack);
            return;
        }
        new GeneratorMenu(plugin, player, island, stack).open();
    }

    // ================================================================= other protection

    @EventHandler(ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (!islands.canBuild(event.getPlayer(), event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (!islands.canBuild(event.getPlayer(), event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (inIslands(event.getLocation())) event.blockList().removeIf(islands::isSpecial);
    }

    @EventHandler(ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (inIslands(event.getBlock().getLocation())) event.blockList().removeIf(islands::isSpecial);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (pistonBlocked(event.getBlock(), event.getBlocks())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (pistonBlocked(event.getBlock(), event.getBlocks())) event.setCancelled(true);
    }

    private boolean pistonBlocked(Block piston, List<Block> moved) {
        if (!inIslands(piston.getLocation())) return false;
        Island home = islands.islandAt(piston);
        for (Block b : moved) {
            if (islands.isSpecial(b) || islands.islandAt(b) != home) return true;
        }
        return false;
    }

    /** Stops water/lava running off the edge of a plot into the gap. */
    @EventHandler(ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (!inIslands(event.getBlock().getLocation())) return;
        if (islands.islandAt(event.getToBlock()) != islands.islandAt(event.getBlock())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityInteract(PlayerInteractEntityEvent event) {
        if (!canTouch(event.getPlayer(), event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        if (!canTouch(event.getPlayer(), event.getRightClicked())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onDamageEntity(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player) return;
        Player attacker = attacker(event.getDamager());
        if (attacker != null && !canTouch(attacker, event.getEntity())) event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onHangingBreak(HangingBreakByEntityEvent event) {
        Player attacker = attacker(event.getRemover());
        if (attacker != null && !canTouch(attacker, event.getEntity())) event.setCancelled(true);
    }

    private Player attacker(Entity damager) {
        if (damager instanceof Player p) return p;
        if (damager instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        return null;
    }

    private boolean canTouch(Player player, Entity entity) {
        return !inIslands(entity.getLocation()) || islands.canBuild(player, entity.getLocation().getBlock());
    }
}
