package com.abyssalgens.listener;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PlayerListener implements Listener {

    private final AbyssalGens plugin;

    public PlayerListener(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    /** Load data from disk before the player is even in the world (runs off the main thread). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) return;
        plugin.data().preload(event.getUniqueId(), event.getName());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.data().getOrLoad(player.getUniqueId(), player.getName());
        data.name(player.getName());
        // season reset: the first join of a new season clears the inventory before the starter items are given
        if (plugin.seasons() != null) plugin.seasons().onJoin(player, data);
        // 24E: EssentialsX gives new players a "tools" kit of stone tools. Take them away on the first join
        // (twice, in case the kit comes late). The Omnitool is never touched.
        if (!player.hasPlayedBefore()) {
            for (long delay : new long[]{20L, 100L}) {
                org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> removeStoneTools(player), delay);
            }
        }
        plugin.boards().show(player);
        player.setFoodLevel(20);
        player.setSaturation(20f);
        // Economy overhaul (v24): generator slots from prestige follow the new curve, and every old enchant level is
        // refunded at its old price (the enchant list was rebuilt). Runs once per player.
        boolean economyMigration = data.economyVersion() < plugin.enchants().migrationVersion();
        // AscendingGens onboarding: a brand-new player has nothing to migrate, so no "update" notices for them
        boolean returning = data.starterGiven();
        if (economyMigration) {
            int legacySlots = plugin.leveling().legacyGenSlotsFor(data.prestige());
            int newSlots = plugin.leveling().genSlotsFor(data.prestige());
            data.genSlotsMax(Math.max(0, data.genSlotsMax() - legacySlots + newSlots));
        }
        double economyRefund = plugin.enchants().migrateEconomy(data);
        if (economyMigration && returning) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                com.abyssalgens.util.Text.send(plugin, player, "<gradient:#7DF0C4:#B388FF><bold>ECONOMY UPDATE</bold></gradient> "
                        + "<gray>Enchants were rebuilt with new mechanics (/enchants).");
                if (economyRefund > 0) com.abyssalgens.util.Text.send(plugin, player, "<gray>Every enchant level you bought was refunded: "
                        + "<#4FC3F7>⛃ " + com.abyssalgens.util.Format.compact(economyRefund) + " Qi<gray>.");
            }, 80L);
        }
        // 2026-12-13: the currency gamepasses (2x Money, 2x Tokens, +50% Pearls) left the store; their owners get the Credits back once
        long passRefund = plugin.store().refundRetired(data);
        if (passRefund > 0) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                com.abyssalgens.util.Text.send(plugin, player, "<gray>The 2x Spirit Stones, 2x Qi and +50% Spirit Pearls gamepasses were removed from the store. "
                        + "You got back <#FFD54F>✦" + com.abyssalgens.util.Format.compact(passRefund) + " Celestial Jade<gray> you spent on them.");
            }, 70L);
        }
        // 20A: the potion-effect enchants were removed (Tokens paid back), and pets from removed eggs change
        double refund = plugin.enchants().refundRetired(data);
        int movedPets = plugin.pets().migrate(data);
        if (refund > 0 || movedPets > 0) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline()) return;
                if (refund > 0) com.abyssalgens.util.Text.send(plugin, player, "<gray>The potion-effect enchants were removed. "
                        + "You got back <#4FC3F7>⛃ " + com.abyssalgens.util.Format.compact(refund) + " Qi<gray> you spent on them.");
                if (movedPets > 0) com.abyssalgens.util.Text.send(plugin, player, "<gray>The pet eggs were remade: <white>" + movedPets
                        + " <gray>of your pets from removed eggs became pets of the same rarity from the new eggs. <white>/pets");
            }, 60L);
        }
        // brand-new players get some tier-1 generators so they can start making Money right away
        if (!data.starterGiven()) {
            org.bukkit.Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (!player.isOnline() || data.starterGiven() || plugin.islands() == null) return;
                int amount = Math.max(0, plugin.getConfig().getInt("starter.generators", 10));
                data.starterGiven(true);
                if (amount <= 0) return;
                var tier = plugin.islands().settings().tier(1);
                plugin.islands().give(player, tier, amount);
                com.abyssalgens.util.Text.send(plugin, player, "<green>Welcome! <gray>Here are <white>" + amount + "x "
                        + tier.name() + "<gray> to get you started.");
                com.abyssalgens.util.Text.send(plugin, player, "<gray>Next: <white><click:suggest_command:/domain create >/domain create <name></click>"
                        + "<gray>, place them there, then mine at <white><click:run_command:/mine>/mine</click><gray> with your Omnitool. "
                        + "Full bar? <white>/prestige<gray>. Everything else: <white>/ascend");
            }, 40L);
        }
    }

    /** Nobody gets hungry: food never goes down (eating still works). */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getFoodLevel() < player.getFoodLevel()) {
            event.setCancelled(true);
            player.setSaturation(20f);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.boards().hide(player);
        plugin.boards().forget(player);
        plugin.data().unload(player.getUniqueId());
    }

    private static final java.util.Set<org.bukkit.Material> STONE_TOOLS = java.util.EnumSet.of(
            org.bukkit.Material.STONE_SWORD, org.bukkit.Material.STONE_SHOVEL, org.bukkit.Material.STONE_PICKAXE,
            org.bukkit.Material.STONE_AXE, org.bukkit.Material.STONE_HOE);

    /** 24E: removes plain stone tools (a starter kit) from a new player's inventory. Never the Omnitool. */
    private void removeStoneTools(Player player) {
        if (!player.isOnline()) return;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            org.bukkit.inventory.ItemStack item = inv.getItem(i);
            if (item == null || !STONE_TOOLS.contains(item.getType())) continue;
            if (plugin.tools().isTool(item)) continue;
            inv.setItem(i, null);
        }
    }
}
