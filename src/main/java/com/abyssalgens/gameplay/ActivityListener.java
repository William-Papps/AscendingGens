package com.abyssalgens.gameplay;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Text;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * The three gameplay loops:
 *   Mine - insta-break, block turns into a placeholder and regenerates.
 *   Farm - fully grown crops harvest instantly and regrow.
 *   Pond - catches pay out instead of dropping items.
 * With the Omnitool in hand this also applies in Creative; a Creative player holding anything else is ignored, so staff
 * can still build.
 */
public final class ActivityListener implements Listener {

    private final AbyssalGens plugin;

    public ActivityListener(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private GameplaySettings s() {
        return plugin.gameplay();
    }

    /** Staff building in the mine or farm: in Creative with anything but the Omnitool in hand. */
    private boolean building(Player player) {
        return player.getGameMode() == GameMode.CREATIVE && !plugin.tools().isHolding(player);
    }

    // ------------------------------------------------------------------ insta-break

    @EventHandler(priority = EventPriority.HIGH)
    public void onDamage(BlockDamageEvent event) {
        Player player = event.getPlayer();
        if (building(player)) return;
        Block block = event.getBlock();
        boolean mine = s().in("mine", block);
        boolean farm = s().in("farm", block);
        if (!mine && !farm) {
            // bigger crop hitbox: hitting the ground under a crop harvests the crop (the ground never breaks)
            if (underCrop(block)) {
                event.setCancelled(true);
                if (!plugin.tools().isHolding(player)) {
                    player.sendActionBar(Text.parse("<red>Use your Omnitool here! <gray>(/omnitool)"));
                    return;
                }
                Block crop = block.getRelative(BlockFace.UP);
                if (harvestable(crop) && !plugin.views().isHarvested(player, crop)) farmBreak(player, crop);
            }
            return;
        }

        if (!plugin.tools().isHolding(player)) {
            event.setCancelled(true);
            player.sendActionBar(Text.parse("<red>Use your Omnitool here! <gray>(/omnitool)"));
            return;
        }
        if (mine) {
            if (!mineable(block) || plugin.views().isHarvested(player, block)) {
                event.setCancelled(true);
                return;
            }
            if (s().autoSwitch) plugin.tools().setMode(player, ToolMode.PICKAXE, false);
            event.setInstaBreak(true);
        } else {
            if (!harvestable(block)) {
                event.setCancelled(true);
                return;
            }
            if (s().autoSwitch) plugin.tools().setMode(player, ToolMode.HOE, false);
            event.setInstaBreak(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        if (building(player)) return;
        Block block = event.getBlock();
        boolean mine = s().in("mine", block);
        boolean farm = s().in("farm", block);
        if (!mine && !farm) {
            if (!underCrop(block)) return;
            event.setCancelled(true); // the ground under the farm never breaks
            // Creative sends no BlockDamageEvent, so the bigger crop hitbox (see onDamage) is handled here
            Block crop = block.getRelative(BlockFace.UP);
            if (player.getGameMode() == GameMode.CREATIVE && harvestable(crop) && !plugin.views().isHarvested(player, crop)) {
                farmBreak(player, crop);
            }
            return;
        }

        event.setCancelled(true); // we handle everything ourselves: no drops, no holes
        if (!plugin.tools().isHolding(player)) return;
        if (farm) {
            farmBreak(player, block);
            return;
        }
        // 14C: nuker / fast break / reach - refused, nothing paid
        if (plugin.antiCheat().denyBreak(player, block)) {
            if (mine) reshowMine(player, block); else reshowFarm(player, block);
            return;
        }
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        ToolMode needed = mine ? ToolMode.PICKAXE : ToolMode.HOE;
        if (data.mode() != needed) {
            if (!s().autoSwitch) {
                player.sendActionBar(Text.parse("<red>Switch your Omnitool to <mode> <gray>(press F)",
                        Text.ph("mode", needed.display())));
                return;
            }
            plugin.tools().setMode(player, needed, false);
        }

        if (mine) {
            // 27A: mined for this player only (the real block never changes, so nobody else sees it go)
            if (!mineable(block) || !plugin.views().mineFor(player, block)) { reshowMine(player, block); return; }
            plugin.rewards().reward(player, data, ToolMode.PICKAXE, 1, mineArea(block, player));
        } else {
            if (!harvestFor(player, block)) { reshowFarm(player, block); return; }
            plugin.rewards().reward(player, data, ToolMode.HOE, 1, farmArea(block, player.getFacing(), player));
        }
    }

    /** The ground block right under a farm crop spot (it counts as part of the crop's hitbox). */
    private boolean underCrop(Block block) {
        return s().in("farm", block.getRelative(BlockFace.UP));
    }

    /** Harvests one crop for this player and pays it (their own hoe, or a hit on the ground under it). */
    private void farmBreak(Player player, Block block) {
        if (plugin.antiCheat().denyBreak(player, block)) {
            reshowFarm(player, block);
            return;
        }
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        if (data.mode() != ToolMode.HOE) {
            if (!s().autoSwitch) {
                player.sendActionBar(Text.parse("<red>Switch your Omnitool to <mode> <gray>(press F)",
                        Text.ph("mode", ToolMode.HOE.display())));
                return;
            }
            plugin.tools().setMode(player, ToolMode.HOE, false);
        }
        if (!harvestFor(player, block)) { reshowFarm(player, block); return; }
        plugin.rewards().reward(player, data, ToolMode.HOE, 1, farmArea(block, player.getFacing(), player));
    }

    /** A break that did nothing: show the player what they should see there again (now and next tick). */
    private void reshowMine(Player player, Block block) {
        plugin.views().showMine(player, java.util.List.of(block));
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) plugin.views().showMine(player, java.util.List.of(block));
        });
    }

    /** No trampling farmland in the farm. */
    @EventHandler(ignoreCancelled = true)
    public void onTrample(PlayerInteractEvent event) {
        if (event.getAction() != Action.PHYSICAL || event.getClickedBlock() == null) return;
        Block block = event.getClickedBlock();
        if (block.getType() == Material.FARMLAND && s().in("farm", block.getRelative(BlockFace.UP))) {
            event.setCancelled(true);
        }
    }

    // ------------------------------------------------------------------ fishing

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        boolean tool = plugin.tools().isHolding(player);
        FishHook hook = event.getHook();

        if (event.getState() == PlayerFishEvent.State.FISHING && tool) {
            // Phase 7C: cast once, the rod keeps catching by itself (AutoFishing)
            if (player.getWorld().getName().equals(s().world)) plugin.autoFishing().cast(player, hook);
            return;
        }
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH) return;
        if (!player.getWorld().getName().equals(s().world)) return;

        if (event.getCaught() != null) event.getCaught().remove();
        event.setExpToDrop(0);
        if (!tool) {
            player.sendActionBar(Text.parse("<red>Use your Omnitool to fish here! <gray>(/omnitool)"));
            return;
        }
        if (!s().in("pond", hook.getLocation())) {
            player.sendActionBar(Text.parse("<red>Fish in the Fishing Pond for rewards!"));
            return;
        }
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null) return;
        // a vanilla bite slipped through (very rare with auto fishing): pay it like an auto catch
        player.playSound(player.getLocation(), Sound.ENTITY_FISHING_BOBBER_SPLASH, 0.8f, 1.2f);
        plugin.autoFishing().catchAt(player, data, hook.getLocation());
    }

    // ------------------------------------------------------------------ mine helpers

    /** Only the mine's base block is ore: the pit's outline is irregular, so its region box also holds scenery. */
    private boolean mineable(Block block) {
        return block.getType() == s().mineBase && !plugin.regen().isPending(block);
    }

    private RewardEngine.Area mineArea(Block center, Player player) {
        Region mine = s().region("mine");
        return new RewardEngine.Area() {
            @Override
            public org.bukkit.Location center() { return center.getLocation().add(0.5, 0.5, 0.5); }

            @Override
            public double fill(int radius) {
                int total = 0, real = 0, r2 = radius * radius;
                for (int dx = -radius; dx <= radius; dx++) for (int dy = -radius; dy <= radius; dy++) for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r2) continue;
                    total++;
                    Block b = center.getRelative(dx, dy, dz);
                    if (mine.contains(b) && mineable(b) && !plugin.views().isHarvested(player, b)) real++;
                }
                return total == 0 ? 1 : real / (double) total;
            }

            @Override
            public double line(int length) {
                BlockFace f = player.getFacing();
                int real = 0;
                Block b = center;
                for (int i = 0; i < length; i++) {
                    if (!mine.contains(b)) break;
                    if (mineable(b) && !plugin.views().isHarvested(player, b)) real++;
                    b = b.getRelative(f);
                }
                return real / (double) Math.max(1, length);
            }

            @Override
            public int explode(int radius) {
                int count = 0;
                int r2 = radius * radius;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dy = -radius; dy <= radius; dy++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            if (dx * dx + dy * dy + dz * dz > r2) continue;
                            Block b = center.getRelative(dx, dy, dz);
                            if (mine.contains(b) && mineable(b)) count++; // virtual: counted, not broken
                        }
                    }
                }
                // 27A: only the player who blasted sees and hears it
                player.spawnParticle(Particle.EXPLOSION, center.getLocation().add(0.5, 0.5, 0.5), 1);
                player.playSound(center.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.4f, 1.3f);
                return count;
            }

            @Override
            public int layer(int layers) {
                int count = 0;
                for (int l = 0; l < layers; l++) {
                    int y = center.getY() - l;
                    if (y < mine.minY()) break;
                    for (int x = mine.minX(); x <= mine.maxX(); x++) {
                        for (int z = mine.minZ(); z <= mine.maxZ(); z++) {
                            if (count >= s().maxLayerBlocks) return count;
                            if (mineable(center.getWorld().getBlockAt(x, y, z))) count++;
                        }
                    }
                }
                player.playSound(center.getLocation(), Sound.ENTITY_WARDEN_SONIC_BOOM, 0.4f, 1.5f);
                return count;
            }
        };
    }

    // ------------------------------------------------------------------ farm helpers

    /** A grown crop on the farm: the farm's base block (everyone sees their own crop on top of it). */
    private boolean harvestable(Block block) {
        return !plugin.regen().isPending(block) && block.getType() == s().farmBase;
    }

    // Phase 8A/10A: farm harvests are per player (state kept in MineViews). The real block never
    // changes. The empty spot is sent straight away (same tick as Paper's re-send of the real grass,
    // so it wins) and again a tick later; the crop is sent when it regrows and once more after that.
    private boolean harvestFor(Player player, Block block) {
        return plugin.views().harvestFor(player, block);
    }

    /** A break that did nothing: show the player what they should see there again. */
    private void reshowFarm(Player player, Block block) {
        plugin.views().showCrops(player, java.util.List.of(block));
        org.bukkit.Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) plugin.views().showCrops(player, java.util.List.of(block));
        });
    }

    @org.bukkit.event.EventHandler
    public void onQuit(org.bukkit.event.player.PlayerQuitEvent event) {
        plugin.views().forget(event.getPlayer());
    }
    private RewardEngine.Area farmArea(Block center, BlockFace facing, Player player) {
        Region farm = s().region("farm");
        return new RewardEngine.Area() {
            @Override
            public org.bukkit.Location center() { return center.getLocation().add(0.5, 0.5, 0.5); }

            @Override
            public double fill(int radius) {
                int total = 0, real = 0;
                for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                    total++;
                    Block b = center.getRelative(dx, 0, dz);
                    if (farm.contains(b) && harvestable(b) && !plugin.views().isHarvested(player, b)) real++;
                }
                return total == 0 ? 1 : real / (double) total;
            }

            @Override
            public double line(int length) {
                int real = 0;
                Block b = center;
                for (int i = 0; i < length; i++) {
                    if (!farm.contains(b)) break;
                    if (harvestable(b) && !plugin.views().isHarvested(player, b)) real++;
                    b = b.getRelative(facing);
                }
                return real / (double) Math.max(1, length);
            }

            @Override
            public int explode(int radius) {
                int count = 0;
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        Block b = center.getRelative(dx, 0, dz);
                        if (farm.contains(b) && harvestable(b)) count++; // virtual: counted, not broken
                    }
                }
                player.spawnParticle(Particle.HAPPY_VILLAGER, center.getLocation().add(0.5, 0.5, 0.5),
                        20, radius, 0.3, radius);
                player.playSound(center.getLocation(), Sound.ITEM_CROP_PLANT, 1f, 0.8f);
                return count;
            }

            @Override
            public int layer(int length) {
                int count = 0;
                for (int i = 1; i <= length; i++) {
                    Block b = center.getRelative(facing, i);
                    if (!farm.contains(b)) break;
                    if (harvestable(b)) count++;
                }
                player.playSound(center.getLocation(), Sound.ITEM_HOE_TILL, 1f, 0.7f);
                return count;
            }
        };
    }
}
