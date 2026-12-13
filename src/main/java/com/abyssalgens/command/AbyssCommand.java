package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.gameplay.GameplaySettings;
import com.abyssalgens.gameplay.SelectorNpcs;
import com.abyssalgens.util.Text;
import com.abyssalgens.world.SpawnBuilder;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Locale;

/**
 *   /abyss reload
 *   /abyss ambience respawn|clear|setcenter
 *   /abyss setregion <mine|farm|pond> <1|2>   corner = the block you're looking at
 */
public final class AbyssCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public AbyssCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        String sub = args.length > 0 ? args[0].toLowerCase(Locale.ROOT) : "";
        switch (sub) {
            case "reload" -> {
                plugin.reloadAll();
                Text.send(plugin, sender, "<#5EE6B0>Reloaded config, gameplay, enchants, perks, selectors, domains and generators.");
            }
            case "pack" -> plugin.resourcePack().check(sender, true); // 24B
            case "ambience" -> ambience(sender, args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "");
            case "setregion" -> setRegion(sender, args);
            case "buildspawn" -> buildSpawn(sender, args, label);
            case "buildafk" -> plugin.afkZone().build(sender);
            case "buildcase" -> {
                World world = spawnWorld(sender);
                if (world == null) return true;
                com.abyssalgens.world.CaseBuilder.build(plugin, world);
                Text.send(plugin, sender, "<green>Built the Christmas Case area. <gray>/case to go there.");
            }
            case "fixzones" -> {
                World world = spawnWorld(sender);
                if (world == null) return true;
                if (!SpawnBuilder.built(world)) {
                    Text.send(plugin, sender, "<red>The zones aren't built in <white>" + world.getName() + "</white> yet. <gray>Use /" + label + " buildspawn confirm.");
                    return true;
                }
                SpawnBuilder.applyLayout(plugin, world);
                for (Player p : world.getPlayers()) plugin.views().refresh(p);
                Text.send(plugin, sender, "<green>Mine, Farm and Lake regions, warps and spawn pads are pointed at the built zones again.");
            }
            case "setwarp" -> {
                if (!(sender instanceof Player player) || args.length < 2 || com.abyssalgens.world.Warps.normalize(args[1]) == null) {
                    Text.send(plugin, sender, "<red>Usage (in-game): /" + label + " setwarp <spawn|mine|farm|lake|afkmine|afkfarm>");
                    return true;
                }
                String id = com.abyssalgens.world.Warps.normalize(args[1]);
                plugin.warps().set(id, player.getLocation());
                Text.send(plugin, sender, "<#5EE6B0>Warp <white>" + id + "<#5EE6B0> set to where you stand.");
            }
            case "npcs" -> {
                World world = spawnWorld(sender);
                if (world == null) return true;
                SelectorNpcs.spawnDefaults(plugin, world);
                Text.send(plugin, sender, "<#5EE6B0>Placed the Ore, Crop and Fish Selector NPCs, the Ring Zones NPC and the Ring Forger on their pedestals.");
            }
            case "npc" -> moveNpc(sender, args, label);
            case "eggs" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("reset")) plugin.petEggs().resetPositions();
                else plugin.petEggs().spawnAll();
                Text.send(plugin, sender, "<#5EE6B0>Respawned the Pet Egg.");
            }
            case "egg" -> moveEgg(sender, args, label);
            case "givepet" -> givePet(sender, args, label);
            case "givering" -> giveRing(sender, args, label);
            case "ringbox" -> giveRingBox(sender, args, label);
            case "setrank" -> setRank(sender, args, label);
            case "gamepass" -> gamepass(sender, args, label);
            case "ability" -> ability(sender, args, label);
            case "toollevel" -> toolLevel(sender, args, label);
            case "perkrolls" -> perkRolls(sender, args, label);
            case "give" -> give(sender, args, label);
            case "fishevent" -> fishEvent(sender, args, label);
            case "ppoints" -> prestigePoints(sender, args, label);
            case "booster", "boosters" -> booster(sender, args, label);
            case "hotspot" -> {
                var fishing = plugin.autoFishing();
                String hs = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
                if (hs.equals("stop")) {
                    fishing.endHotspot(true);
                    Text.send(plugin, sender, "<#5EE6B0>Stopped the hotspot. <gray>Next: " + fishing.hotspotStatus());
                    return true;
                }
                if (hs.equals("status")) {
                    Text.send(plugin, sender, "<gray>Hotspot: <white>" + fishing.hotspotStatus());
                    return true;
                }
                if (fishing.hotspotOn() && !hs.equals("start")) fishing.moveHotspot();
                else {
                    Double minutes = args.length > 2 ? com.abyssalgens.util.Format.parse(args[2]) : null;
                    fishing.startHotspot(minutes == null ? 0 : minutes);
                }
                var at = fishing.hotspot();
                Text.send(plugin, sender, at == null ? "<red>No water found in the pond region (is it loaded?). It will keep trying."
                        : "<#5EE6B0>Hotspot at <white>" + at.getBlockX() + " " + at.getBlockY() + " " + at.getBlockZ()
                        + " <gray>(" + fishing.hotspotStatus() + ")");
            }
            default -> {
                Text.send(plugin, sender, "<gray>/" + label + " fishevent [x2|x4|x6|x10|random|stop] [minutes] <dark_gray>- fishing frenzy");
                Text.send(plugin, sender, "<gray>/" + label + " hotspot [start [minutes]|stop|status] <dark_gray>- start the pond hotspot (or move it if it is up)");
                Text.send(plugin, sender, "<gray>/" + label + " booster <id> [player] [minutes] | stop <id|all> | list <dark_gray>- global boosters");
                Text.send(plugin, sender, "<gray>/" + label + " ppoints <player> <amount> <dark_gray>- give Prestige Points (negative takes)");
                Text.send(plugin, sender, "<gray>/" + label + " perkrolls <player> <amount> <dark_gray>- give Perk Tickets (negative takes)");
                Text.send(plugin, sender, "<gray>/" + label + " give momentum <player> <percent> [pickaxe|hoe|rod|all] <dark_gray>- set their Momentum back to that %");
                Text.send(plugin, sender, "<gray>/" + label + " toollevel <player> <pickaxe|hoe|rod> <level 0-50> <dark_gray>- set Tool Upgrades");
                Text.send(plugin, sender, "<gray>/" + label + " setrank <player> <rank|none> <dark_gray>- give a store rank");
                Text.send(plugin, sender, "<gray>/" + label + " gamepass <player> <id> [remove] <dark_gray>- give/remove a gamepass");
                Text.send(plugin, sender, "<gray>/" + label + " ability <player> <id|all> [remove] <dark_gray>- give/remove a tool ability");
                Text.send(plugin, sender, "<gray>/" + label + " eggs [reset] <dark_gray>- respawn the Pet Egg (reset = back to its lake spot)");
                Text.send(plugin, sender, "<gray>/" + label + " egg <dark_gray>- move the Pet Egg to where you stand");
                Text.send(plugin, sender, "<gray>/" + label + " givepet <player> <pet> [level 0-4] [amount]");
                Text.send(plugin, sender, "<gray>/" + label + " givering <player> <xp|money|tokens|pearls|shards> <zone> [stars 0-4] [amount]");
                Text.send(plugin, sender, "<gray>/" + label + " buildspawn <dark_gray>- build the whole spawn, Mine, Farm, Lake and AFK pads automatically");
                Text.send(plugin, sender, "<gray>/" + label + " fixzones <dark_gray>- point the Mine/Farm/Lake regions and warps back at the built zones (no rebuild)");
                Text.send(plugin, sender, "<gray>/" + label + " buildafk <dark_gray>- rebuild just the AFK pads (red carpets in the Mine and Farm)");
                Text.send(plugin, sender, "<gray>/" + label + " setwarp <spawn|mine|farm|lake|afkmine|afkfarm> <dark_gray>- move a warp to where you stand");
                Text.send(plugin, sender, "<gray>/" + label + " npcs <dark_gray>- (re)place the 3 selector NPCs at spawn");
                Text.send(plugin, sender, "<gray>/" + label + " npc <ore|crop|fish> <dark_gray>- move one NPC to where you stand");
                Text.send(plugin, sender, "<gray>/" + label + " reload");
                Text.send(plugin, sender, "<gray>/" + label + " ambience <respawn|clear|setcenter>");
                Text.send(plugin, sender, "<gray>/" + label + " setregion <mine|farm|pond> <1|2>");
            }
        }
        return true;
    }

    private World spawnWorld(CommandSender sender) {
        String name = plugin.getConfig().getString("spawn-world.name", "spawn");
        World world = Bukkit.getWorld(name);
        if (world == null) {
            Text.send(plugin, sender, "<red>The world '<name>' isn't loaded. Create it first: /mv create <name> normal -g AscendingGens",
                    Text.ph("name", name));
        }
        return world;
    }

    private void buildSpawn(CommandSender sender, String[] args, String label) {
        World world = spawnWorld(sender);
        if (world == null) return;
        if (SpawnBuilder.isRunning()) {
            Text.send(plugin, sender, "<red>A spawn build is already running.");
            return;
        }
        if (args.length < 2 || !args[1].equalsIgnoreCase("confirm")) {
            Text.send(plugin, sender, "<gray>This builds the mountain sect valley spawn in <white><world></white> (plaza, cliffs, cherry trees, bamboo, peaks, domain portal, warp pads, sky logo) plus the big Mine (x 490..710), Farm (x -750..-450) and Lake (z -710..-490) zones with their AFK pads, NPCs and the Pet Egg, <red>wipes everything else in those areas</red>, and moves the mine/farm/lake regions and warps to match.",
                    Text.ph("world", world.getName()));
            Text.send(plugin, sender, "<gray>Type <#5EE6B0>/<label> buildspawn confirm</#5EE6B0> to start.", Text.ph("label", label));
            return;
        }
        SpawnBuilder.start(plugin, world, sender);
    }

    private void moveNpc(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return;
        }
        String type = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "";
        if (!List.of(SelectorNpcs.TYPES).contains(type)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " npc <ore|crop|fish|rings|forge>");
            return;
        }
        Location at = player.getLocation();
        at.setPitch(0);
        SelectorNpcs.place(plugin, type, at);
        Text.send(plugin, sender, "<#5EE6B0>Moved the <type> NPC here.", Text.ph("type", type));
    }

    private void moveEgg(CommandSender sender, String[] args, String label) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return;
        }
        plugin.petEggs().move(player.getLocation());
        Text.send(plugin, sender, "<#5EE6B0>Moved the Pet Egg here.");
    }

    private void givePet(CommandSender sender, String[] args, String label) {
        if (args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " givepet <player> <pet> [level 0-4] [amount]");
            return;
        }
        var target = Targets.find(args[1]);
        var pet = plugin.pets().pet(args[2].toLowerCase(Locale.ROOT));
        if (target == null || pet == null) {
            Text.send(plugin, sender, "<red>Unknown player or pet.");
            return;
        }
        int level, amount;
        try {
            level = args.length > 3 ? Math.max(0, Math.min(Integer.parseInt(args[3]), plugin.pets().levels().size() - 1)) : 0;
            amount = args.length > 4 ? Math.max(1, Integer.parseInt(args[4])) : 1;
        } catch (NumberFormatException e) {
            Text.send(plugin, sender, "<red>Level and amount must be numbers.");
            return;
        }
        String name = Targets.nameOf(target, args[1]);
        plugin.data().edit(target.getUniqueId(), name, data -> plugin.pets().give(data, pet, level, amount));
        Player online = target.getPlayer();
        if (online != null) plugin.followers().refresh(online);
        Text.send(plugin, sender, "<#5EE6B0>Gave <name> <amount>x <pet> (level <level>).",
                Text.ph("name", name), Text.ph("amount", amount), Text.ph("pet", pet.name()), Text.ph("level", level));
    }

    /**
     * 25B: /abyss givering <player> <type> <zone> [stars] [amount] [boost %].
     * 26C: no boost = a random roll in the zone's range (doubled per star, like fusing two of them).
     */
    private void giveRing(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        var type = args.length > 2 ? com.abyssalgens.ring.RingType.parse(args[2]) : null;
        var rings = plugin.rings();
        int zone, stars, amount;
        double boost;
        try {
            zone = args.length > 3 ? Integer.parseInt(args[3]) : -1;
            stars = args.length > 4 ? Integer.parseInt(args[4]) : 0;
            amount = args.length > 5 ? Math.max(1, Integer.parseInt(args[5])) : 1;
            boost = args.length > 6 ? Double.parseDouble(args[6].replace("%", "")) : -1;
        } catch (NumberFormatException e) {
            zone = -1;
            stars = 0;
            amount = 1;
            boost = -1;
        }
        if (target == null || type == null || zone < 1 || zone > rings.zoneCount() || stars < 0 || stars > rings.maxStars()
                || (args.length > 6 && boost <= 0)) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " givering <player> <xp|money|tokens|pearls|shards> <zone 1-"
                    + rings.zoneCount() + "> [stars 0-" + rings.maxStars() + "] [amount] [boost %]");
            return;
        }
        if (boost <= 0) boost = rings.rollRing(type, zone).percent() * Math.pow(2, stars);
        var ring = new com.abyssalgens.ring.Ring(type, zone, stars, (int) Math.min(Integer.MAX_VALUE, Math.round(boost * 10)));
        String name = Targets.nameOf(target, args[1]);
        int n = amount;
        plugin.data().edit(target.getUniqueId(), name, data -> rings.give(data, ring, n));
        Text.send(plugin, sender, "<#5EE6B0>Gave <name> <amount>x <ring>.", Text.ph("name", name), Text.ph("amount", amount),
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.component("ring", Text.parse(rings.name(ring))));
    }

    /** 30C: /abyss ringbox <player> <tier 1-10> [amount] - Ring Box items (online players). */
    private void giveRingBox(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? org.bukkit.Bukkit.getPlayerExact(args[1]) : null;
        int tier, amount;
        try {
            tier = args.length > 2 ? Integer.parseInt(args[2]) : -1;
            amount = args.length > 3 ? Math.max(1, Math.min(64, Integer.parseInt(args[3]))) : 1;
        } catch (NumberFormatException e) {
            tier = -1;
            amount = 1;
        }
        if (target == null || tier < 1 || tier > com.abyssalgens.ring.Rings.BOX_TIERS) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " ringbox <online player> <tier 1-"
                    + com.abyssalgens.ring.Rings.BOX_TIERS + "> [amount]");
            return;
        }
        var item = plugin.crateItems().item("ringbox|" + tier);
        if (item == null) return;
        item.setAmount(amount);
        plugin.crateItems().give(target, item);
        Text.send(plugin, sender, "<#5EE6B0>Gave " + target.getName() + " " + amount + "x " + plugin.rings().boxName(tier) + "<#5EE6B0>.");
    }

    private void toolLevel(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        var mode = args.length > 2 ? com.abyssalgens.tool.ToolMode.parse(args[2], null) : null;
        int level;
        try {
            level = args.length > 3 ? Integer.parseInt(args[3]) : -1;
        } catch (NumberFormatException e) {
            level = -1;
        }
        if (target == null || mode == null || level < 0) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " toollevel <player> <pickaxe|hoe|rod> <level 0-50>");
            return;
        }
        int value = Math.min(level, plugin.toolUpgrades().maxLevel(mode));
        String name = Targets.nameOf(target, args[1]);
        plugin.data().edit(target.getUniqueId(), name, data -> data.toolLevel(mode, value));
        Player online = target.getPlayer();
        if (online != null) plugin.tools().refresh(online);
        Text.send(plugin, sender, "<#5EE6B0>Set <name>'s <mode> to level <level>.", Text.ph("name", name),
                Text.ph("mode", mode.display()), Text.ph("level", value));
    }

    /** /abyss fishevent [x2|x4|x6|x10|random|stop] [minutes] */
    private void fishEvent(CommandSender sender, String[] args, String label) {
        var fishing = plugin.autoFishing();
        if (args.length < 2) {
            Text.send(plugin, sender, "<gray>Fishing event: <white>" + fishing.eventStatus());
            Text.send(plugin, sender, "<gray>/" + label + " fishevent <x2|x4|x6|x10|random|stop> [minutes]");
            return;
        }
        String what = args[1].toLowerCase(Locale.ROOT);
        if (what.equals("stop")) {
            fishing.endEvent(true);
            Text.send(plugin, sender, "<#5EE6B0>Stopped the fishing event.");
            return;
        }
        double multi = 0;
        if (!what.equals("random")) {
            try {
                multi = Double.parseDouble(what.replace("x", ""));
            } catch (NumberFormatException e) {
                Text.send(plugin, sender, "<red>Use x2, x4, x6, x10 (or any number), random or stop.");
                return;
            }
        }
        double minutes = 0;
        if (args.length > 2) {
            try {
                minutes = Double.parseDouble(args[2]);
            } catch (NumberFormatException ignored) { }
        }
        fishing.startEvent(multi, minutes);
        Text.send(plugin, sender, "<#5EE6B0>Started a fishing event: <white>" + fishing.eventStatus());
    }

    private void perkRolls(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        int amount;
        try {
            amount = args.length > 2 ? Integer.parseInt(args[2]) : 0;
        } catch (NumberFormatException e) {
            amount = 0;
        }
        if (target == null || amount == 0) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " perkrolls <player> <amount>");
            return;
        }
        int add = amount;
        String name = Targets.nameOf(target, args[1]);
        int[] now = new int[1];
        plugin.data().edit(target.getUniqueId(), name, data -> {
            data.perkRolls(data.perkRolls() + add);
            now[0] = data.perkRolls();
        });
        Text.send(plugin, sender, "<#5EE6B0>Gave <name> <amount> Perk Tickets (now <now>).", Text.ph("name", name),
                Text.ph("amount", add), Text.ph("now", now[0]));
    }

    /** /abyss give momentum <player> <percent> [pickaxe|hoe|rod|all]: sets their Momentum back to that % (default: every tool). */
    private void give(CommandSender sender, String[] args, String label) {
        String usage = "<red>Usage: /" + label + " give momentum <player> <percent> [pickaxe|hoe|rod|all]";
        if (args.length < 4 || !args[1].equalsIgnoreCase("momentum")) {
            Text.send(plugin, sender, usage);
            return;
        }
        var target = Targets.find(args[2]);
        Double pct = com.abyssalgens.util.Format.parse(args[3].replace("%", ""));
        if (target == null || pct == null || pct < 0) {
            Text.send(plugin, sender, usage);
            return;
        }
        double fraction = Math.min(100, pct) / 100.0;
        String which = args.length > 4 ? args[4].toLowerCase(Locale.ROOT) : "all";
        List<com.abyssalgens.tool.ToolMode> modes = new java.util.ArrayList<>();
        for (com.abyssalgens.tool.ToolMode m : com.abyssalgens.tool.ToolMode.values()) {
            if (which.equals("all") || m.key().equalsIgnoreCase(which) || m.name().equalsIgnoreCase(which)) modes.add(m);
        }
        if (modes.isEmpty()) {
            Text.send(plugin, sender, usage);
            return;
        }
        int done = 0;
        for (com.abyssalgens.tool.ToolMode m : modes) if (plugin.momentum().set(target.getUniqueId(), m, fraction)) done++;
        String name = Targets.nameOf(target, args[2]);
        String amount = com.abyssalgens.util.Format.compact(Math.min(100, pct));
        if (done == 0) {
            Text.send(plugin, sender, "<red>Momentum isn't set up in enchants.yml for that tool.");
            return;
        }
        Text.send(plugin, sender, "<#5EE6B0>Set <white><name><#5EE6B0>'s Momentum to <white><pct>%<#5EE6B0> on <white><tools><#5EE6B0>.",
                Text.ph("name", name), Text.ph("pct", amount), Text.ph("tools", which.equals("all") ? "every tool" : which));
        if (target instanceof Player online) {
            Text.send(plugin, online, "<#FF9E40>⚡ Your Momentum is back at <white><pct>%<#FF9E40>!", Text.ph("pct", amount));
        }
    }

    /** /abyss ppoints <player> <amount>: give (or take, negative) Prestige Points. */
    private void prestigePoints(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        long amount = 0;
        if (args.length > 2) {
            try {
                amount = Long.parseLong(args[2].replace(",", ""));
            } catch (NumberFormatException ignored) { }
        }
        if (target == null || amount == 0) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " ppoints <player> <amount>");
            return;
        }
        long add = amount;
        String name = Targets.nameOf(target, args[1]);
        long[] now = new long[1];
        plugin.data().edit(target.getUniqueId(), name, data -> {
            data.prestigePoints(data.prestigePoints() + add);
            now[0] = data.prestigePoints();
        });
        Text.send(plugin, sender, "<#5EE6B0>Gave <name> <amount> Prestige Points (now <now>).", Text.ph("name", name),
                Text.ph("amount", add), Text.ph("now", now[0]));
    }

    /**
     * /abyss booster <id> [player] [minutes]   start (or extend) a global booster, credited to player
     * /abyss booster stop <id|all>              stop one or all
     * /abyss booster list                       what is running and the ids
     * The external store runs: abyss booster <id> {player}
     */
    private void booster(CommandSender sender, String[] args, String label) {
        var global = plugin.boosters();
        String ids = String.join(", ", global.boosters().stream().map(b -> b.id()).toList());
        String sub = args.length > 1 ? args[1].toLowerCase(Locale.ROOT) : "list";
        if (sub.equals("list")) {
            var running = global.activeSummary();
            Text.send(plugin, sender, "<gray>Running: <white>" + (running.isEmpty() ? "none" : String.join("<gray>; <white>", running)));
            Text.send(plugin, sender, "<gray>Ids: <white>" + ids);
            return;
        }
        if (sub.equals("stop")) {
            String which = args.length > 2 ? args[2] : "all";
            int stopped = global.stopBooster(which.equalsIgnoreCase("all") ? null : which);
            Text.send(plugin, sender, "<#5EE6B0>Stopped <n> booster(s).", Text.ph("n", stopped));
            return;
        }
        var booster = global.booster(sub);
        if (booster == null) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " booster <id> [player] [minutes] | stop <id|all> | list  <gray>(ids: " + ids + ")");
            return;
        }
        String by = args.length > 2 ? args[2] : (sender instanceof Player p ? p.getName() : "the Server");
        double minutes = 0;
        if (args.length > 3) {
            Double parsed = com.abyssalgens.util.Format.parse(args[3]);
            if (parsed != null) minutes = parsed;
        }
        global.activate(booster, by, minutes);
        if (!(sender instanceof Player) || !sender.getName().equals(by)) {
            Text.send(plugin, sender, "<#5EE6B0>Started <id> for <by>.", Text.ph("id", booster.id()), Text.ph("by", by));
        }
    }

    private void setRank(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        if (target == null || args.length < 3) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " setrank <player> <rank|none>");
            return;
        }
        var rank = plugin.store().rank(args[2]);
        if (rank == null && !args[2].equalsIgnoreCase("none")) {
            Text.send(plugin, sender, "<red>Unknown rank. Ranks: <ranks>",
                    Text.ph("ranks", String.join(", ", plugin.store().ranks().stream().map(r -> r.id()).toList())));
            return;
        }
        String name = Targets.nameOf(target, args[1]);
        plugin.data().edit(target.getUniqueId(), name, data -> plugin.store().setRank(data, rank));
        Text.send(plugin, sender, "<#5EE6B0>Set <name>'s rank to <rank>.", Text.ph("name", name),
                Text.ph("rank", rank == null ? "none" : rank.name()));
        Player online = target.getPlayer();
        if (online != null && rank != null) {
            online.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>You are now " + rank.styled() + "<gray>!"));
        }
    }

    private void gamepass(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        var pass = args.length > 2 ? plugin.store().gamepass(args[2]) : null;
        if (target == null || pass == null) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " gamepass <player> <id> [remove]  <gray>(ids: <ids>)",
                    Text.ph("ids", String.join(", ", plugin.store().gamepasses().stream().map(g -> g.id()).toList())));
            return;
        }
        boolean remove = args.length > 3 && args[3].equalsIgnoreCase("remove");
        String name = Targets.nameOf(target, args[1]);
        plugin.data().edit(target.getUniqueId(), name, data -> {
            if (remove) plugin.store().revoke(data, pass);
            else plugin.store().grant(data, pass);
        });
        Text.send(plugin, sender, "<#5EE6B0><action> <pass> <dir> <name>.", Text.ph("action", remove ? "Removed" : "Gave"),
                Text.ph("pass", pass.name()), Text.ph("dir", remove ? "from" : "to"), Text.ph("name", name));
        Player online = target.getPlayer();
        if (online != null && !remove) {
            Text.send(plugin, online, "<green>You received the <gold><pass></gold> gamepass!", Text.ph("pass", pass.name()));
        }
    }

    /** 17A: /abyss ability <player> <id|all> [remove] */
    private void ability(CommandSender sender, String[] args, String label) {
        var target = args.length > 1 ? Targets.find(args[1]) : null;
        String id = args.length > 2 ? args[2].toLowerCase(Locale.ROOT) : "";
        var ability = com.abyssalgens.ability.Ability.parse(id);
        if (target == null || (ability == null && !id.equals("all"))) {
            Text.send(plugin, sender, "<red>Usage: /" + label + " ability <player> <id|all> [remove]  <gray>(ids: <ids>)",
                    Text.ph("ids", String.join(", ", java.util.Arrays.stream(com.abyssalgens.ability.Ability.values())
                            .map(com.abyssalgens.ability.Ability::id).toList())));
            return;
        }
        boolean remove = args.length > 3 && args[3].equalsIgnoreCase("remove");
        String name = Targets.nameOf(target, args[1]);
        List<com.abyssalgens.ability.Ability> which = ability == null
                ? List.of(com.abyssalgens.ability.Ability.values()) : List.of(ability);
        plugin.data().edit(target.getUniqueId(), name, data -> {
            for (var a : which) {
                if (remove) data.removeAbility(a.id());
                else data.addAbility(a.id());
            }
        });
        String what = ability == null ? "every ability" : ability.display;
        Text.send(plugin, sender, "<#5EE6B0>" + (remove ? "Removed " : "Gave ") + what + (remove ? " from " : " to ") + "<name>.",
                Text.ph("name", name));
        Player online = target.getPlayer();
        if (online != null && !remove) {
            Text.send(plugin, online, "<green>You unlocked " + (ability == null ? "every ability" : ability.styled())
                    + "<green>! <gray>Equip it in <white>/abilities<gray>.");
        }
    }

    private void setRegion(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            Text.send(plugin, sender, "<red>Run this in-game.");
            return;
        }
        if (args.length < 3 || !GameplaySettings.AREAS.contains(args[1].toLowerCase(Locale.ROOT))
                || !(args[2].equals("1") || args[2].equals("2"))) {
            Text.send(plugin, sender, "<red>Usage: /abyss setregion <mine|farm|pond> <1|2>");
            return;
        }
        Block target = player.getTargetBlockExact(8);
        if (target == null) target = player.getLocation().getBlock();
        plugin.gameplay().setCorner(args[1], Integer.parseInt(args[2]), target);
        Text.send(plugin, sender, "<#5EE6B0>Set <area> corner <c> to <x>, <y>, <z>.",
                Text.ph("area", args[1]), Text.ph("c", args[2]),
                Text.ph("x", target.getX()), Text.ph("y", target.getY()), Text.ph("z", target.getZ()));
    }

    private void ambience(CommandSender sender, String action) {
        switch (action) {
            case "respawn" -> {
                plugin.ambience().start();
                Text.send(plugin, sender, "<#5EE6B0>Respawned <count> sea creatures.", Text.ph("count", plugin.ambience().count()));
            }
            case "clear" -> {
                plugin.ambience().stop();
                Text.send(plugin, sender, "<#5EE6B0>Removed all flying sea creatures until the next restart/respawn.");
            }
            case "setcenter" -> {
                if (!(sender instanceof Player player)) {
                    Text.send(plugin, sender, "<red>Run this in-game where the centre should be.");
                    return;
                }
                plugin.ambience().setCenter(player.getLocation());
                Text.send(plugin, sender, "<#5EE6B0>Sea life now circles your position.");
            }
            default -> Text.send(plugin, sender, "<red>Usage: /abyss ambience <respawn|clear|setcenter>");
        }
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        if (args.length == 2 && args[0].equalsIgnoreCase("setwarp")) return Targets.filter(com.abyssalgens.world.Warps.IDS, args[1]);
        if (args.length == 1) return Targets.filter(List.of("buildspawn", "buildafk", "buildcase", "fixzones", "setwarp","npcs", "npc", "eggs", "egg", "givepet", "givering", "ringbox", "setrank", "gamepass", "ability", "toollevel", "perkrolls", "give", "reload", "pack", "ambience", "setregion", "fishevent", "hotspot", "ppoints", "booster"), args[0]);
        if (args.length == 3 && args[0].equalsIgnoreCase("ability")) {
            List<String> ids = new java.util.ArrayList<>(java.util.Arrays.stream(com.abyssalgens.ability.Ability.values())
                    .map(com.abyssalgens.ability.Ability::id).toList());
            ids.add("all");
            return Targets.filter(ids, args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("ability")) return Targets.filter(List.of("remove"), args[3]);
        if (args.length == 2 && args[0].equalsIgnoreCase("fishevent")) return Targets.filter(List.of("x2", "x4", "x6", "x10", "random", "stop"), args[1]);
        if (args.length == 2 && args[0].equalsIgnoreCase("eggs")) return Targets.filter(List.of("reset"), args[1]);
        if (args.length == 2 && args[0].equalsIgnoreCase("hotspot")) return Targets.filter(List.of("start", "stop", "status"), args[1]);
        if (args.length == 2 && args[0].equalsIgnoreCase("booster")) {
            List<String> opts = new java.util.ArrayList<>(List.of("list", "stop"));
            opts.addAll(plugin.boosters().boosters().stream().map(b -> b.id()).toList());
            return Targets.filter(opts, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("booster")) {
            if (args[1].equalsIgnoreCase("stop")) {
                List<String> opts = new java.util.ArrayList<>(List.of("all"));
                opts.addAll(plugin.boosters().boosters().stream().map(b -> b.id()).toList());
                return Targets.filter(opts, args[2]);
            }
            return Targets.onlineNames(args[2]);
        }
        if (args[0].equalsIgnoreCase("give")) {
            if (args.length == 2) return Targets.filter(List.of("momentum"), args[1]);
            if (args.length == 3) return Targets.onlineNames(args[2]);
            if (args.length == 4) return Targets.filter(List.of("25", "50", "75", "100"), args[3]);
            if (args.length == 5) return Targets.filter(List.of("all", "pickaxe", "hoe", "rod"), args[4]);
            return List.of();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("ringbox")) return Targets.filter(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10"), args[2]);
        if (args.length == 2 && List.of("givepet", "givering", "ringbox", "setrank", "gamepass", "ability", "toollevel", "perkrolls", "ppoints").contains(args[0].toLowerCase(Locale.ROOT))) {
            return Targets.onlineNames(args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("setrank")) {
            List<String> ids = new java.util.ArrayList<>(plugin.store().ranks().stream().map(r -> r.id()).toList());
            ids.add("none");
            return Targets.filter(ids, args[2]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("gamepass")) {
            return Targets.filter(plugin.store().gamepasses().stream().map(g -> g.id()).toList(), args[2]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("gamepass")) return Targets.filter(List.of("remove"), args[3]);
        if (args.length == 3 && args[0].equalsIgnoreCase("toollevel")) return Targets.filter(List.of("pickaxe", "hoe", "rod"), args[2]);
        if (args.length == 3 && args[0].equalsIgnoreCase("givepet")) {
            List<String> ids = new java.util.ArrayList<>();
            for (var egg : plugin.pets().eggs()) for (var p : egg.pets()) ids.add(p.id());
            return Targets.filter(ids, args[2]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("buildspawn")) return Targets.filter(List.of("confirm"), args[1]);
        if (args.length == 2 && args[0].equalsIgnoreCase("npc")) return Targets.filter(List.of(SelectorNpcs.TYPES), args[1]);
        if (args[0].equalsIgnoreCase("givering")) {                                   // 25B
            if (args.length == 3) return Targets.filter(java.util.Arrays.stream(com.abyssalgens.ring.RingType.values()).map(t -> t.id).toList(), args[2]);
            if (args.length == 4) {
                List<String> zones = new java.util.ArrayList<>();
                for (int z = 1; z <= plugin.rings().zoneCount(); z++) zones.add(String.valueOf(z));
                return Targets.filter(zones, args[3]);
            }
            if (args.length == 5) return Targets.filter(List.of("0", "1", "2", "3", "4"), args[4]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("ambience")) {
            return Targets.filter(List.of("respawn", "clear", "setcenter"), args[1]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("setregion")) return Targets.filter(GameplaySettings.AREAS, args[1]);
        if (args.length == 3 && args[0].equalsIgnoreCase("setregion")) return List.of("1", "2");
        return List.of();
    }
}
