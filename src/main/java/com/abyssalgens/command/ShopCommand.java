package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.menu.MainMenu;
import com.abyssalgens.menu.SellWandMenu;
import com.abyssalgens.menu.ShopMenu;
import com.abyssalgens.util.Text;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /shop, /sellwands, /menu and (phase 21) /sell. */
public final class ShopCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public ShopCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        switch (command.getName()) {
            case "menu" -> {
                plugin.compass().ensure(player);
                new MainMenu(plugin, player).open();
            }
            case "sellwands" -> new SellWandMenu(plugin, player).open();
            case "sell" -> sell(player, args.length == 0 ? "" : args[0].toLowerCase(java.util.Locale.ROOT));
            case "boosterbackpack" -> new com.abyssalgens.menu.BoosterBackpackMenu(plugin, player).open();
            default -> new ShopMenu(plugin, player).open();
        }
        return true;
    }

    /**
     * /sell: everyone sells their Collector. /sell hand (rank perk) sells the gen drops in your hand,
     * /sell all (rank perk) every gen drop in your inventory plus the Collector.
     */
    private void sell(Player player, String mode) {
        var data = plugin.data().get(player.getUniqueId());
        var islands = plugin.islands();
        if (data == null || islands == null) return;
        var perks = plugin.store().perks();
        String money$ = "<#3DDC84>$";
        switch (mode) {
            case "hand" -> {
                if (!perks.has(player, "sell.hand")) {
                    Text.send(plugin, player, perks.refusal("sell.hand"));
                    return;
                }
                double money = islands.drops().sellHand(player, data, 1);
                if (money <= 0) {
                    Text.send(plugin, player, "<red>Hold generator drops in your hand to sell them.");
                    return;
                }
                Text.send(plugin, player, "<gray>Sold the drops in your hand for " + money$ + com.abyssalgens.util.Format.compact(money) + "<gray>.");
                player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.1f);
            }
            case "all" -> {
                if (!perks.has(player, "sell.all")) {
                    Text.send(plugin, player, perks.refusal("sell.all"));
                    return;
                }
                double fromInv = islands.drops().sellInventory(player, data, 1);
                var island = islands.islandOf(player.getUniqueId());
                double fromCollector = island == null ? 0 : islands.sell(island, data, 0);
                double total = fromInv + fromCollector;
                if (total <= 0) {
                    Text.send(plugin, player, "<red>You have no generator drops to sell. <gray>Pick them up from your gens first.");
                    return;
                }
                StringBuilder msg = new StringBuilder("<gray>Sold everything for " + money$ + com.abyssalgens.util.Format.compact(total) + "</#3DDC84>");
                if (fromInv > 0 && fromCollector > 0) {
                    msg.append(" <dark_gray>(inventory $").append(com.abyssalgens.util.Format.compact(fromInv))
                            .append(", Collector $").append(com.abyssalgens.util.Format.compact(fromCollector)).append(")");
                } else if (fromCollector > 0) {
                    msg.append(" <dark_gray>(from your Collector)");
                } else {
                    msg.append(" <dark_gray>(from your inventory)");
                }
                Text.send(plugin, player, msg.toString());
                player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.1f);
            }
            case "", "collector" -> {
                var island = islands.islandOf(player.getUniqueId());
                double money = island == null ? 0 : islands.sell(island, data, 0);
                // AscendingGens onboarding: drops picked up from your own generators sell with plain /sell for everyone
                // (the tutorial and generators.yml say so; a new player has no Pearls for a Sell Wand yet).
                // config.yml sell.inventory-for-everyone: false restores the old rule (inventory only with a rank perk).
                if (mode.isEmpty() && plugin.getConfig().getBoolean("sell.inventory-for-everyone", true)) {
                    money += islands.drops().sellInventory(player, data, 1);
                }
                boolean inInventory = hasDrops(player);
                if (money <= 0) {
                    Text.send(plugin, player, "<red>Your Collector is empty." + tip(player, inInventory));
                    return;
                }
                Text.send(plugin, player, "<gray>Sold your drops for " + money$ + com.abyssalgens.util.Format.compact(money) + "<gray>."
                        + tip(player, inInventory));
                player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8f, 1.1f);
            }
            default -> Text.send(plugin, player, "<gray>Use <white>/sell <gray>(your Collector), <white>/sell hand <gray>or <white>/sell all<gray>.");
        }
    }

    private boolean hasDrops(Player player) {
        var drops = plugin.islands().drops();
        for (var item : player.getInventory().getStorageContents()) if (drops.tierOf(item) > 0) return true;
        return false;
    }

    /** What to say about the gen drops still in the inventory after /sell. */
    private String tip(Player player, boolean inInventory) {
        if (!inInventory) return "";
        var perks = plugin.store().perks();
        if (perks.has(player, "sell.all")) return " <gray>Drops in your inventory: <white>/sell all<gray>.";
        if (perks.has(player, "sell.hand")) return " <gray>Drops in your inventory: <white>/sell hand <gray>(hold them).";
        return " <gray>Drops in your inventory: sell them with a <white>Sell Wand <gray>or get <white>/sell hand <gray>with a rank <dark_gray>(/store)<gray>.";
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (command.getName().equals("sell") && args.length == 1) {
            return Targets.filter(List.of("hand", "all"), args[0]);
        }
        return List.of();
    }
}
