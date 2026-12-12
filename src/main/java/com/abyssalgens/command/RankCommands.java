package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.store.RankPerks;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The rank commands: /fly, /feed, /nick, /fix hand|all, /enderchest, /craft. Who may use them comes from
 * store.yml ranks.&lt;id&gt;.perks.commands, or a LuckPerms node abyssalgens.command.&lt;fly|feed|nick|fix.hand|fix.all|enderchest|craft&gt;
 * (true gives it, false takes it away). /sell hand and /sell all are in ShopCommand.
 */
public final class RankCommands implements TabExecutor, Listener {

    private static final Pattern NICK = Pattern.compile("[A-Za-z0-9_]{3,16}");

    private final AbyssalGens plugin;

    public RankCommands(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private RankPerks perks() { return plugin.store().perks(); }

    /** False (and the "you need a rank" line) when the player may not use it. */
    private boolean allowed(Player p, String command) {
        if (perks().has(p, command)) return true;
        Text.send(plugin, p, perks().refusal(command));
        p.playSound(p.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
        return false;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("nick")) {
            nick(sender, args);
            return true;
        }
        if (!(sender instanceof Player p)) {
            Text.send(plugin, sender, "<red>Players only.");
            return true;
        }
        switch (name) {
            case "fly" -> fly(p);
            case "feed" -> {
                if (!allowed(p, "feed")) return true;
                p.setFoodLevel(20);
                p.setSaturation(20f);
                p.setExhaustion(0f);
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_BURP, 0.7f, 1.1f);
                Text.send(plugin, p, "<green>You've been fed.");
            }
            case "fix" -> fix(p, args.length == 0 ? "hand" : args[0].toLowerCase(Locale.ROOT));
            case "enderchest" -> {
                if (!allowed(p, "enderchest")) return true;
                p.openInventory(p.getEnderChest());
                p.playSound(p.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.6f, 1f);
            }
            case "craft" -> {
                if (!allowed(p, "craft")) return true;
                p.openWorkbench(null, true);
            }
            default -> { }
        }
        return true;
    }

    // ------------------------------------------------------------------ /fly

    private void fly(Player p) {
        if (!allowed(p, "fly")) return;
        if (p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) {
            Text.send(plugin, p, "<gray>You can already fly in this game mode.");
            return;
        }
        boolean on = !p.getAllowFlight();
        p.setAllowFlight(on);
        if (!on) {
            p.setFlying(false);
            p.setFallDistance(0);
        }
        perks().markFly(p, on);
        p.playSound(p.getLocation(), on ? Sound.ENTITY_PHANTOM_FLAP : Sound.BLOCK_WOOL_PLACE, 0.6f, 1.3f);
        Text.send(plugin, p, on ? "<green>Flight on. <gray>Double-tap jump to fly." : "<gray>Flight off.");
    }

    /** /fly stays on after relogging (as long as the player still has it). */
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline() || !perks().flyMarked(p) || p.getAllowFlight()) return;
            if (p.getGameMode() != GameMode.SURVIVAL && p.getGameMode() != GameMode.ADVENTURE) return;
            if (perks().has(p, "fly")) p.setAllowFlight(true);
        }, 60L);
    }

    // ------------------------------------------------------------------ /fix

    private void fix(Player p, String what) {
        boolean all = what.equals("all");
        if (!all && !what.equals("hand")) {
            Text.send(plugin, p, "<gray>Use <white>/fix hand <gray>or <white>/fix all<gray>.");
            return;
        }
        if (!allowed(p, all ? "fix.all" : "fix.hand")) return;
        int fixed = 0;
        if (all) {
            ItemStack[] contents = p.getInventory().getContents();
            for (ItemStack item : contents) if (repair(item)) fixed++;
        } else {
            if (repair(p.getInventory().getItemInMainHand())) fixed++;
        }
        if (fixed == 0) {
            Text.send(plugin, p, all ? "<gray>Nothing in your inventory needs fixing." : "<gray>The item in your hand doesn't need fixing.");
            return;
        }
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.5f, 1.4f);
        Text.send(plugin, p, "<green>Fixed " + (all ? fixed + " item" + (fixed == 1 ? "" : "s") : "the item in your hand") + ".");
    }

    /** Sets a damaged item back to full durability. True if it was damaged. */
    private static boolean repair(ItemStack item) {
        if (item == null || item.getType().isAir() || item.getType().getMaxDurability() <= 0) return false;
        if (!(item.getItemMeta() instanceof Damageable meta) || !meta.hasDamage() || meta.getDamage() <= 0) return false;
        meta.setDamage(0);
        item.setItemMeta(meta);
        return true;
    }

    // ------------------------------------------------------------------ /nick

    private void nick(CommandSender sender, String[] args) {
        boolean admin = plugin.store().isAdmin(sender);
        if (args.length == 0) {
            Text.send(plugin, sender, "<gray>Use <white>/nick <name> <gray>or <white>/nick off<gray>."
                    + (admin ? " <dark_gray>Staff: /nick <name|off> <player>" : ""));
            return;
        }
        Player target;
        if (args.length >= 2) {
            if (!admin) {
                Text.send(plugin, sender, "<red>You can only change your own nickname.");
                return;
            }
            target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                Text.send(plugin, sender, "<red>" + args[1] + " isn't online.");
                return;
            }
        } else if (sender instanceof Player p) {
            if (!allowed(p, "nick")) return;
            target = p;
        } else {
            Text.send(plugin, sender, "<red>Use /nick <name|off> <player>.");
            return;
        }
        PlayerData data = plugin.data().get(target.getUniqueId());
        if (data == null) return;
        String wanted = args[0];
        boolean self = sender instanceof Player sp && sp.getUniqueId().equals(target.getUniqueId());
        if (wanted.equalsIgnoreCase("off") || wanted.equalsIgnoreCase("reset") || wanted.equalsIgnoreCase(target.getName())) {
            data.nick(null);
            Text.send(plugin, target, "<gray>Your nickname is off: you show as <white>" + target.getName() + "<gray>.");
            if (!self) Text.send(plugin, sender, "<gray>Took off " + target.getName() + "'s nickname.");
            return;
        }
        String problem = nickProblem(wanted, target);
        if (problem != null) {
            Text.send(plugin, sender, "<red>" + problem);
            return;
        }
        data.nick(wanted);
        Text.send(plugin, target, "<green>You now show as <white>" + wanted + "<green>. <dark_gray>(/nick off to go back)");
        if (!self) Text.send(plugin, sender, "<gray>" + target.getName() + " now shows as <white>" + wanted + "<gray>.");
    }

    /** Why this nickname can't be used, or null if it's fine. */
    String nickProblem(String wanted, Player target) {
        if (!NICK.matcher(wanted).matches()) return "Nicknames are 3-16 letters, numbers or _ (no colours or spaces).";
        String lower = wanted.toLowerCase(Locale.ROOT);
        // someone else's real name (online, or anyone who has played here)
        OfflinePlayer other = Bukkit.getPlayerExact(wanted);
        if (other == null) other = Bukkit.getOfflinePlayerIfCached(wanted);
        if (other != null && !other.getUniqueId().equals(target.getUniqueId())) return "That's another player's name.";
        // another online player's nickname
        for (Player online : Bukkit.getOnlinePlayers()) {
            if (online.getUniqueId().equals(target.getUniqueId())) continue;
            PlayerData d = plugin.data().get(online.getUniqueId());
            if (d != null && d.nick() != null && d.nick().toLowerCase(Locale.ROOT).equals(lower)) return "Someone online already uses that nickname.";
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String @NotNull [] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("fix") && args.length == 1) return Targets.filter(List.of("hand", "all"), args[0]);
        if (name.equals("nick")) {
            if (args.length == 1) return Targets.filter(List.of("off"), args[0]);
            if (args.length == 2 && plugin.store().isAdmin(sender)) return Targets.onlineNames(args[1]);
        }
        return new ArrayList<>();
    }
}
