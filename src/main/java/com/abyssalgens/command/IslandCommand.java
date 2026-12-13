package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandManager;
import com.abyssalgens.island.IslandUpgrades;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 *   /is                       go home (or help if you have no island)
 *   /is create <name>         make your island (its own world)
 *   /is home | sethome
 *   /is team | invite <player> | accept | deny | kick <player> | leave
 *   /is upgrades              the Pearl skill tree
 *   /is top | info [player] | rename <name> | delete [confirm]
 * Islands are private (14E): there's no /is visit, and only the team can go to an island.
 */
public final class IslandCommand implements TabExecutor {

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9 _'\\-!]+");
    private static final List<String> SUBS = List.of("create", "home", "sethome", "team", "invite", "accept", "deny",
            "kick", "leave", "upgrades", "top", "info", "rename", "delete", "help");
    private static final long CONFIRM_MS = 30_000, INVITE_MS = 60_000;

    private record Invite(UUID owner, long at) {}

    private final AbyssalGens plugin;
    private final Map<UUID, Long> pendingDelete = new HashMap<>();
    private final Map<UUID, Invite> invites = new HashMap<>();

    public IslandCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    private IslandManager islands() { return plugin.islands(); }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        if (sub.equals("info")) {
            info(sender, args);
            return true;
        }
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return true;
        }
        Island own = islands().island(player.getUniqueId());
        Island island = islands().islandOf(player.getUniqueId());
        switch (sub) {
            case "" -> {
                if (island == null) help(player, label);
                else home(player, island);
            }
            case "create" -> create(player, island, args);
            case "home", "go", "tp" -> {
                if (island == null) Text.send(plugin, player, "<red>You don't have a domain yet. <gray>/<label> create <name>", Text.ph("label", label));
                else home(player, island);
            }
            case "sethome" -> setHome(player, own);
            case "team", "members", "coop" -> team(player, island);
            case "invite", "add" -> invite(player, own, args);
            case "accept", "join" -> accept(player, args);
            case "deny", "decline" -> deny(player);
            case "kick", "remove" -> kick(player, own, args);
            case "leave" -> leave(player, own, island);
            case "upgrades", "upgrade", "skills", "tree" -> {
                if (island == null) Text.send(plugin, player, "<red>You need a domain first: <white>/is create <name>");
                else new com.abyssalgens.menu.IslandUpgradeMenu(plugin, player, island).open();
            }
            case "top", "leaderboard", "lb" -> new com.abyssalgens.menu.IslandTopMenu(plugin, player).open();
            case "visit", "warp" -> Text.send(plugin, player, "<red>Domains are private: only a domain's team can go there.");
            case "rename", "name" -> rename(player, own, args);
            case "delete" -> delete(player, own, island, args, label);
            default -> help(player, label);
        }
        return true;
    }

    private void help(Player player, String label) {
        Text.send(plugin, player, "<gradient:#7DF0C4:#F2C14E><bold>Domains</bold></gradient>");
        String[][] lines = {
                {"create <name>", "Make your domain (its own world)"},
                {"home", "Teleport to your domain"},
                {"sethome", "Set your domain spawn point"},
                {"team", "Your team (max " + islands().maxTeam() + " players)"},
                {"invite <player>", "Invite someone to your team"},
                {"accept / deny", "Answer an invite"},
                {"kick <player> / leave", "Remove a member / leave a team"},
                {"upgrades", "Spirit Pearl skill tree: Spirit Stones, Qi, Spirit Pearls, Gen Speed"},
                {"top", "Domains ranked by Spirit Stones / Qi / Spirit Pearls earned"},
                {"info [player]", "Domain stats"},
                {"rename <name>", "Rename your domain"},
                {"delete", "Delete your domain"},
        };
        for (String[] line : lines) {
            player.sendMessage(Text.parse("<dark_gray> ▪ <#5EE6B0>/" + label + " <cmd> <dark_gray>- <gray><desc>",
                    Text.ph("cmd", line[0]), Text.ph("desc", line[1])));
        }
        player.sendMessage(Text.parse("<dark_gray> ▪ <#5EE6B0>/gens <dark_gray>- <gray>Buy generators   <#5EE6B0>/collector <dark_gray>- <gray>Sell your drops"));
    }

    private String name(Player player, String[] args) {
        String name = String.join(" ", Arrays.copyOfRange(args, 1, args.length)).trim();
        int min = islands().settings().nameMin, max = islands().settings().nameMax;
        if (name.length() < min || name.length() > max || !NAME.matcher(name).matches()) {
            Text.send(plugin, player, "<red>Domain names must be <min>-<max> characters: letters, numbers, spaces and _ ' - !",
                    Text.ph("min", min), Text.ph("max", max));
            return null;
        }
        return name;
    }

    private void create(Player player, Island island, String[] args) {
        if (island != null) {
            Text.send(plugin, player, island.isOwner(player.getUniqueId())
                    ? "<red>You already have an island: <white><name></white>. <gray>Use /is home"
                    : "<red>You're in <white><name></white>'s team. <gray>Leave it first with /is leave", Text.ph("name", island.name()));
            return;
        }
        if (args.length < 2) {
            Text.send(plugin, player, "<red>Usage: /is create <name>");
            return;
        }
        String name = name(player, args);
        if (name == null) return;
        invites.remove(player.getUniqueId());
        Island created = islands().create(player, name);
        if (created == null) {
            Text.send(plugin, player, "<red>Your domain world couldn't be made. Tell an admin to check the console.");
            return;
        }
        Text.send(plugin, player, "<gray>Building <#5EE6B0><name><gray> in its own world... you'll be teleported in a moment.",
                Text.ph("name", name));
    }

    private void home(Player player, Island island) {
        Location home = islands().home(island);
        if (home == null) {
            Text.send(plugin, player, "<gray>Your domain is still being set up, one moment...");
            return;
        }
        com.abyssalgens.util.Teleports.send(plugin, player, home);
        Text.send(plugin, player, "<gray>Welcome home to <#5EE6B0><name><gray>.", Text.ph("name", island.name()));
    }

    private void setHome(Player player, Island own) {
        if (own == null || islands().islandAt(player.getLocation()) != own) {
            Text.send(plugin, player, "<red>Only the domain owner can set its home, standing on the domain.");
            return;
        }
        islands().setHome(own, player.getLocation());
        Text.send(plugin, player, "<#5EE6B0>Domain home set.");
    }

    // ================================================================= team

    private void team(Player player, Island island) {
        if (island == null) {
            Text.send(plugin, player, "<red>You're not on a domain team. <gray>Make a domain or ask for an invite.");
            return;
        }
        Text.send(plugin, player, "<gradient:#7DF0C4:#F2C14E><bold><name></bold></gradient> <gray>team <dark_gray>(<size>/<max>)",
                Text.ph("name", island.name()), Text.ph("size", island.teamSize()), Text.ph("max", islands().maxTeam()));
        player.sendMessage(Text.parse("<dark_gray> ▪ <gold>★ <white><owner> <dark_gray>(owner)" + online(island.owner()),
                Text.ph("owner", island.ownerName())));
        for (Map.Entry<UUID, String> e : island.members().entrySet()) {
            player.sendMessage(Text.parse("<dark_gray> ▪ <white><name>" + online(e.getKey()), Text.ph("name", e.getValue())));
        }
        if (island.isOwner(player.getUniqueId())) {
            player.sendMessage(Text.parse("<dark_gray>/is invite <player> · /is kick <player>"));
        } else {
            player.sendMessage(Text.parse("<dark_gray>/is leave"));
        }
    }

    private static String online(UUID id) {
        return Bukkit.getPlayer(id) != null ? " <green>●" : " <dark_gray>●";
    }

    private void invite(Player player, Island own, String[] args) {
        if (own == null) {
            Text.send(plugin, player, "<red>Only a domain owner can invite players.");
            return;
        }
        if (args.length < 2) {
            Text.send(plugin, player, "<red>Usage: /is invite <player>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            Text.send(plugin, player, "<red><name> isn't online.", Text.ph("name", args[1]));
            return;
        }
        if (target.equals(player)) {
            Text.send(plugin, player, "<red>You can't invite yourself.");
            return;
        }
        if (own.teamSize() >= islands().maxTeam()) {
            Text.send(plugin, player, "<red>Your team is full (<max> players max).", Text.ph("max", islands().maxTeam()));
            return;
        }
        Island theirs = islands().islandOf(target.getUniqueId());
        if (theirs != null) {
            Text.send(plugin, player, theirs == own ? "<red><name> is already on your team."
                    : "<red><name> already has a domain or is on a team.", Text.ph("name", target.getName()));
            return;
        }
        invites.put(target.getUniqueId(), new Invite(player.getUniqueId(), System.currentTimeMillis()));
        Text.send(plugin, player, "<gray>Invited <white><name></white> to your team. The invite lasts 60 seconds.",
                Text.ph("name", target.getName()));
        Text.send(plugin, target, "<#5EE6B0><owner> <gray>invited you to join their domain <#5EE6B0><domain><gray>!",
                Text.ph("owner", player.getName()), Text.ph("island", own.name()));
        target.sendMessage(Text.parse("<green><bold>[Accept]</bold></green>").clickEvent(ClickEvent.runCommand("/is accept"))
                .append(Component.text("  "))
                .append(Text.parse("<red><bold>[Deny]</bold></red>").clickEvent(ClickEvent.runCommand("/is deny")))
                .append(Text.parse(" <dark_gray>(60s)")));
        target.playSound(target.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
    }

    private void accept(Player player, String[] args) {
        Invite invite = invites.remove(player.getUniqueId());
        if (invite == null || System.currentTimeMillis() - invite.at() > INVITE_MS) {
            Text.send(plugin, player, "<red>You don't have a domain invite (they last 60 seconds).");
            return;
        }
        if (islands().islandOf(player.getUniqueId()) != null) {
            Text.send(plugin, player, "<red>You already have a domain or are on a team.");
            return;
        }
        Island island = islands().island(invite.owner());
        if (island == null) {
            Text.send(plugin, player, "<red>That domain doesn't exist anymore.");
            return;
        }
        if (island.teamSize() >= islands().maxTeam()) {
            Text.send(plugin, player, "<red>That team is full.");
            return;
        }
        islands().addMember(island, player.getUniqueId(), player.getName());
        tellTeam(island, "<#5EE6B0><name> <gray>joined the domain team!", player.getName());
        Text.send(plugin, player, "<gray>You joined <#5EE6B0><domain><gray>! <dark_gray>/is home · /is team",
                Text.ph("island", island.name()));
        Location home = islands().home(island);
        if (home != null) com.abyssalgens.util.Teleports.send(plugin, player, home);
    }

    private void deny(Player player) {
        Invite invite = invites.remove(player.getUniqueId());
        if (invite == null) {
            Text.send(plugin, player, "<red>You don't have a domain invite.");
            return;
        }
        Text.send(plugin, player, "<gray>Invite declined.");
        Player owner = Bukkit.getPlayer(invite.owner());
        if (owner != null) Text.send(plugin, owner, "<white><name> <gray>declined your domain invite.", Text.ph("name", player.getName()));
    }

    private void kick(Player player, Island own, String[] args) {
        if (own == null) {
            Text.send(plugin, player, "<red>Only a domain owner can kick members.");
            return;
        }
        if (args.length < 2) {
            Text.send(plugin, player, "<red>Usage: /is kick <player>");
            return;
        }
        UUID target = null;
        String name = args[1];
        for (Map.Entry<UUID, String> e : own.members().entrySet()) {
            if (e.getValue().equalsIgnoreCase(args[1])) {
                target = e.getKey();
                name = e.getValue();
            }
        }
        if (target == null) {
            Text.send(plugin, player, "<red><name> isn't on your team.", Text.ph("name", args[1]));
            return;
        }
        islands().removeMember(own, target);
        tellTeam(own, "<white><name> <gray>was removed from the domain team.", name);
        Player kicked = Bukkit.getPlayer(target);
        if (kicked != null) Text.send(plugin, kicked, "<red>You were removed from <white><domain></white>'s team.", Text.ph("island", own.name()));
    }

    private void leave(Player player, Island own, Island island) {
        if (own != null) {
            Text.send(plugin, player, "<red>You own this domain. Kick your members or delete it instead.");
            return;
        }
        if (island == null) {
            Text.send(plugin, player, "<red>You're not on a domain team.");
            return;
        }
        islands().removeMember(island, player.getUniqueId());
        Text.send(plugin, player, "<gray>You left <#5EE6B0><domain><gray>.", Text.ph("island", island.name()));
        tellTeam(island, "<white><name> <gray>left the domain team.", player.getName());
    }

    private void tellTeam(Island island, String message, String name) {
        List<UUID> team = new ArrayList<>(island.members().keySet());
        team.add(island.owner());
        for (UUID id : team) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) Text.send(plugin, p, message, Text.ph("name", name));
        }
    }

    // ================================================================= owner things

    private void rename(Player player, Island own, String[] args) {
        if (own == null) {
            Text.send(plugin, player, "<red>Only the domain owner can rename it.");
            return;
        }
        if (args.length < 2) {
            Text.send(plugin, player, "<red>Usage: /is rename <name>");
            return;
        }
        String name = name(player, args);
        if (name == null) return;
        own.name(name);
        Text.send(plugin, player, "<gray>Your domain is now called <#5EE6B0><name><gray>.", Text.ph("name", name));
    }

    private void delete(Player player, Island own, Island island, String[] args, String label) {
        if (own == null) {
            Text.send(plugin, player, island != null ? "<red>Only the domain owner can delete it. <gray>(/is leave to leave the team)"
                    : "<red>You don't have a domain.");
            return;
        }
        if (islands().isBusy(own)) {
            Text.send(plugin, player, "<red>Your domain is still being set up.");
            return;
        }
        Long asked = pendingDelete.get(player.getUniqueId());
        boolean confirmed = args.length > 1 && args[1].equalsIgnoreCase("confirm")
                && asked != null && System.currentTimeMillis() - asked < CONFIRM_MS;
        if (!confirmed) {
            pendingDelete.put(player.getUniqueId(), System.currentTimeMillis());
            Text.send(plugin, player, "<red><bold>Are you sure?</bold> <gray>This wipes your domain world, <white>every generator on it</white>, "
                    + "your collector, your <white>/is upgrades</white> and your team. It can't be undone.");
            Text.send(plugin, player, "<gray>Type <red>/<label> delete confirm</red> within 30 seconds.", Text.ph("label", label));
            return;
        }
        pendingDelete.remove(player.getUniqueId());
        for (UUID member : own.members().keySet()) {
            Player p = Bukkit.getPlayer(member);
            if (p != null) Text.send(plugin, p, "<red><white><owner></white> deleted the domain you were on.", Text.ph("owner", player.getName()));
        }
        islands().delete(own);
        Text.send(plugin, player, "<gray>Your domain has been deleted. Make a new one with <#5EE6B0>/<label> create <name><gray>.",
                Text.ph("label", label));
    }

    private void info(CommandSender sender, String[] args) {
        Island island;
        if (args.length > 1) {
            OfflinePlayer target = Targets.find(args[1]);
            island = target == null ? null : islands().islandOf(target.getUniqueId());
        } else if (sender instanceof Player player) {
            island = islands().islandOf(player.getUniqueId());
        } else {
            Text.send(plugin, sender, "<red>Usage: /is info <player>");
            return;
        }
        if (island == null) {
            Text.send(plugin, sender, "<red>No domain found.");
            return;
        }
        PlayerData data = plugin.data().get(island.owner());
        Text.send(plugin, sender, "<gradient:#7DF0C4:#F2C14E><bold><name></bold></gradient> <gray>by <white><owner>",
                Text.ph("name", island.name()), Text.ph("owner", island.ownerName()));
        if (!island.members().isEmpty()) {
            sender.sendMessage(Text.parse("<dark_gray> ▪ <gray>Team: <white><members>",
                    Text.ph("members", String.join(", ", island.members().values()))));
        }
        sender.sendMessage(Text.parse("<dark_gray> ▪ <gray>Generators: <white><gens> <dark_gray>(<stacks> stacks)",
                Text.ph("gens", Format.full(island.totalGenerators())), Text.ph("stacks", island.stackCount())));
        if (data != null) {
            sender.sendMessage(Text.parse("<dark_gray> ▪ <gray>Earning: <#3DDC84>◆<rate><gray>/min",
                    Text.ph("rate", Format.compact(islands().perMinute(island, data)))));
        }
        sender.sendMessage(Text.parse("<dark_gray> ▪ <gray>Earned: <#3DDC84>◆<money> <#4FC3F7>⛃<tokens> <#C77DFF>◉<pearls>",
                Text.ph("money", Format.compact(island.total(Currency.MONEY))),
                Text.ph("tokens", Format.compact(island.total(Currency.TOKENS))),
                Text.ph("pearls", Format.compact(island.total(Currency.PEARLS)))));
        StringBuilder ups = new StringBuilder();
        for (IslandUpgrades.Branch b : IslandUpgrades.BRANCHES) {
            if (!ups.isEmpty()) ups.append("<dark_gray>, ");
            ups.append("<").append(b.color()).append(">").append(b.describe(island.upgrade(b.id())));
        }
        sender.sendMessage(Text.parse("<dark_gray> ▪ <gray>Upgrades: " + ups));
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 1) return Targets.filter(SUBS, args[0]);
        if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            if (sub.equals("invite") || sub.equals("info")) return Targets.onlineNames(args[1]);
            if (sub.equals("kick") && sender instanceof Player p) {
                Island own = islands().island(p.getUniqueId());
                if (own != null) return Targets.filter(new ArrayList<>(own.members().values()), args[1]);
            }
            if (sub.equals("delete")) return Targets.filter(List.of("confirm"), args[1]);
        }
        return List.of();
    }
}
