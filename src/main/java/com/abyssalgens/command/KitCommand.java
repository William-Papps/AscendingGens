package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.kit.Kits;
import com.abyssalgens.menu.KitMenu;
import com.abyssalgens.staff.StaffTools;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Text;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Rank kits.
 *   /kit                          the kit menu (rewards and cooldowns)
 *   /kit claim                    claim every kit that is ready (all kits up to your rank)
 *   /kit <rank>                   claim that kit (any kit up to your rank)
 *   /kit list                     every kit and its cooldown, in chat
 *   /kit check <player>           (admin) their highest rank and every kit's cooldown
 *   /kit reset <player> [kit|all] (admin) clear their kit cooldowns
 */
public final class KitCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public KitCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        Kits kits = plugin.kits();
        if (kits == null) {
            Text.send(plugin, sender, "<red>Kits aren't ready yet.");
            return true;
        }
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        boolean admin = plugin.store().isAdmin(sender);
        if (sub.equals("reset") && admin) return reset(sender, label, args);
        if (sub.equals("check") && admin) return check(sender, label, args);
        if (!(sender instanceof Player p)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " check <player> | reset <player> [kit|all]");
            return true;
        }
        switch (sub) {
            case "" -> new KitMenu(plugin, p).open();
            case "list" -> list(p);
            case "claim", "all" -> claimAll(p);
            default -> claim(p, sub);
        }
        return true;
    }

    private void claim(Player p, String kit) {
        Kits.Claim c = plugin.kits().claim(p, kit);
        if (!c.ok()) {
            Text.send(plugin, p, "<red>" + c.message());
            return;
        }
        p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f);
        KitMenu.announce(plugin, p, c);
    }

    /** Claims every kit that's ready; with none ready, says when the next one is. */
    private void claimAll(Player p) {
        Kits kits = plugin.kits();
        Store.Rank best = kits.eligible(p);
        int n = 0;
        for (Kits.Kit kit : kits.all()) {
            if (kits.status(p, kit, best).state() != Kits.State.READY) continue;
            Kits.Claim c = kits.claim(p, kit.id());
            if (c.ok()) { KitMenu.announce(plugin, p, c); n++; }
        }
        if (n > 0) { p.playSound(p.getLocation(), org.bukkit.Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.2f); return; }
        claim(p, null); // nothing ready: shows why (cooldown, no rank ...)
    }

    private void list(Player p) {
        Kits kits = plugin.kits();
        Store.Rank best = kits.eligible(p);
        Text.send(plugin, p, "<gradient:#5EE6B0:#7C4DFF><bold>Rank Kits</bold></gradient> <dark_gray>· <gray>your rank: "
                + (best == null ? "<red>none" : best.styled()));
        for (Kits.Kit kit : kits.all()) {
            Kits.Status s = kits.status(p, kit, best);
            String state = switch (s.state()) {
                case READY -> "<#3DDC84>ready! <gray>/kit " + kit.id();
                case COOLDOWN -> "<#FFB74D>" + com.abyssalgens.kit.Kits.time(s.left()) + " left";
                case USED -> "<gray>claimed (once only)";
                case LOWER_RANK -> "<dark_gray>lower than your rank";
                case LOCKED -> "<red>locked";
            };
            p.sendMessage(Text.parse("<dark_gray> ▪ " + kit.rank().styled() + " <dark_gray>- " + state));
            p.sendMessage(Text.parse("<dark_gray>    " + String.join("<dark_gray>, ", kits.rewardLines(kit))
                    + " <dark_gray>· every " + (kit.once() ? "once only" : com.abyssalgens.kit.Kits.time(kit.cooldown()))));
        }
    }

    private boolean check(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " check <player>");
            return true;
        }
        OfflinePlayer op = Targets.find(args[1]);
        if (op == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
            return true;
        }
        Kits kits = plugin.kits();
        String name = Targets.nameOf(op, args[1]);
        Player online = op.getPlayer();
        Store.Rank best = online == null ? null : kits.eligible(online);
        Text.send(plugin, sender, "<white><name><gray>'s kits <dark_gray>· <gray>highest rank: "
                + (online == null ? "<dark_gray>(offline: shown when they're online)" : best == null ? "<red>none" : best.styled()), Text.ph("name", name));
        Map<String, Long> claimed = kits.claims().of(op.getUniqueId());
        long now = System.currentTimeMillis();
        for (Kits.Kit kit : kits.all()) {
            Long last = claimed.get(kit.id());
            String state;
            if (online != null) {
                Kits.Status s = Kits.status(kit, best, last, now);
                state = s.state().name().toLowerCase(Locale.ROOT).replace('_', ' ') + (s.left() > 0 ? " <gray>(" + com.abyssalgens.kit.Kits.time(s.left()) + " left)" : "");
            } else {
                long left = Kits.left(last, kit.cooldown(), now);
                state = left == 0 ? "no cooldown" : left < 0 ? "claimed (once only)" : com.abyssalgens.kit.Kits.time(left) + " left";
            }
            sender.sendMessage(Text.parse("<dark_gray> ▪ " + kit.rank().styled() + " <white>" + state
                    + (last == null ? " <dark_gray>· never claimed" : " <dark_gray>· last " + StaffTools.date(last))));
        }
        return true;
    }

    private boolean reset(CommandSender sender, String label, String[] args) {
        if (args.length < 2) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " reset <player> [kit|all]");
            return true;
        }
        OfflinePlayer op = Targets.find(args[1]);
        if (op == null) {
            Text.send(plugin, sender, "<red><name> has never joined.", Text.ph("name", args[1]));
            return true;
        }
        String name = Targets.nameOf(op, args[1]);
        String kit = args.length < 3 || args[2].equalsIgnoreCase("all") ? null : args[2].toLowerCase(Locale.ROOT);
        if (kit != null && plugin.kits().kit(kit) == null) {
            Text.send(plugin, sender, "<red>There's no kit called <white><kit><red>.", Text.ph("kit", kit));
            return true;
        }
        boolean changed = plugin.kits().reset(op.getUniqueId(), kit);
        Text.send(plugin, sender, changed
                ? "<#3DDC84>Reset <white><name><#3DDC84>'s " + (kit == null ? "kit cooldowns" : kit + " kit cooldown") + "."
                : "<gray><name> had no " + (kit == null ? "kit" : kit) + " cooldown to reset.", Text.ph("name", name));
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        Kits kits = plugin.kits();
        if (kits == null) return List.of();
        boolean admin = plugin.store().isAdmin(sender);
        List<String> ids = new ArrayList<>();
        for (Kits.Kit k : kits.all()) ids.add(k.id());
        if (args.length == 1) {
            List<String> opts = new ArrayList<>(List.of("claim", "list"));
            opts.addAll(ids);
            if (admin) opts.addAll(List.of("check", "reset"));
            return Targets.filter(opts, args[0]);
        }
        if (!admin) return List.of();
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 2 && (sub.equals("check") || sub.equals("reset"))) return Targets.onlineNames(args[1]);
        if (args.length == 3 && sub.equals("reset")) {
            List<String> opts = new ArrayList<>(ids);
            opts.add("all");
            return Targets.filter(opts, args[2]);
        }
        return List.of();
    }
}
