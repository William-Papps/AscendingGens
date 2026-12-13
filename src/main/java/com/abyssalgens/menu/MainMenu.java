package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * The compass menu (/menu): every feature on the server, in two pages of colour-coded rows.
 * 24J: every button has its own picture from the pack (abyssal:menu_<id>, a rounded tile in its row's colour), a
 * label down the side of each row, live info (balances, gen slots, level...) and its command.
 * With the pack off the buttons fall back to normal items.
 */
public final class MainMenu extends Menu {

    /** One row of buttons: its pack emblem (gui_cat_<id>), label colour, name, the glass on the sides, and a short line about it. */
    private record Category(String id, String color, String name, Material glass, String about) {}

    private static final Category TRAVEL = new Category("travel", "#5EE6B0", "Getting Around", Material.LIGHT_BLUE_STAINED_GLASS_PANE, "Warps to every part of the server.");
    private static final Category ISLAND = new Category("island", "#3DDC84", "Your Domain", Material.LIME_STAINED_GLASS_PANE, "Generators, selling and your team.");
    private static final Category TOOL = new Category("tool", "#B388FF", "Your Tool", Material.PURPLE_STAINED_GLASS_PANE, "Omnitool, enchants, pets and armor.");
    private static final Category PROGRESS = new Category("progress", "#FFC83D", "Progress", Material.YELLOW_STAINED_GLASS_PANE, "Levels, prestige, multis and crates.");
    private static final Category SHOP = new Category("shop", "#FF8A3D", "Shops & Spirit Stones", Material.ORANGE_STAINED_GLASS_PANE, "Spend, pay and store your stuff.");
    private static final Category STYLE = new Category("style", "#FF6FB0", "Style & Tops", Material.PINK_STAINED_GLASS_PANE, "Cosmetics and leaderboards.");
    private static final Category HELP = new Category("help", "#90A4AE", "Help & Settings", Material.LIGHT_GRAY_STAINED_GLASS_PANE, "Learn the server, change your settings.");
    private static final Category RINGS = new Category("rings", "#E879F9", "Rings", Material.MAGENTA_STAINED_GLASS_PANE, "Rings found while mining boost your rewards.");

    /** A button: where, its pack picture (menu_<id>), the item without the pack, its name, row and command. */
    private record Button(int slot, String id, Material icon, String name, Category cat, String command, String... desc) {}

    private static final List<List<Button>> PAGES = List.of(
            List.of(
                    // ---- getting around ----
                    new Button(10, "warps", Material.COMPASS, "Warps", TRAVEL, "warps", "Spawn, the Mine, Farm, Lake,", "AFK zones and your domain."),
                    new Button(11, "spawn", Material.LODESTONE, "Spawn", TRAVEL, "warp spawn", "Back to the main hub."),
                    new Button(12, "mine", Material.DIAMOND_PICKAXE, "The Mine", TRAVEL, "mine", "Mine ores for <#4FC3F7>⛃ Qi<gray>", "and <#FF5C8A>❖ Soul Shards<gray>."),
                    new Button(13, "farm", Material.WHEAT, "The Farm", TRAVEL, "farm", "Harvest crops for <#9CF250>Insight<gray>", "and some <#4FC3F7>⛃ Qi<gray>."),
                    new Button(14, "lake", Material.TROPICAL_FISH, "The Lake", TRAVEL, "lake", "Fish for <#C77DFF>◉ Spirit Pearls<gray>."),
                    new Button(15, "afk", Material.RED_CARPET, "AFK Zones", TRAVEL, "afk", "Stand on the red carpet and", "earn while you're away."),
                    new Button(16, "island", Material.GRASS_BLOCK, "Your Domain", TRAVEL, "is", "Where your generators live.", "<dark_gray>/is help for every domain command."),
                    // ---- your island ----
                    new Button(19, "island_upgrades", Material.HEART_OF_THE_SEA, "Domain Upgrades", ISLAND, "is upgrades", "The Spirit Pearl skill tree: more Spirit Stones,", "Qi, Spirit Pearls and Gen Speed."),
                    new Button(20, "gen_shop", Material.HOPPER, "Generator Shop", ISLAND, "gens", "Buy generators for your domain."),
                    new Button(21, "my_gens", Material.BEACON, "Your Generators", ISLAND, "genmenu", "Every generator on your island:", "catch up the lowest or pick them all up."),
                    new Button(22, "collector", Material.CHEST, "Collector", ISLAND, "collector", "Your generator drops, ready to sell."),
                    new Button(23, "sell", Material.GOLD_INGOT, "Sell All", ISLAND, "sell", "Sells the drops in your inventory", "and your Collector at once."),
                    new Button(24, "gen_slots", Material.STONE_BRICKS, "Gen Slots", ISLAND, "genslots", "How many generators you can place."),
                    new Button(25, "team", Material.PLAYER_HEAD, "Domain Team", ISLAND, "is team", "Your domain's team.", "<dark_gray>Invite with /is invite \\<player>."),
                    // ---- your tool ----
                    new Button(28, "omnitool", Material.NETHERITE_PICKAXE, "Omnitool", TOOL, "omnitool", "Your tool: skins, upgrades,", "perks and modes."),
                    new Button(29, "enchants", Material.ENCHANTED_BOOK, "Enchants", TOOL, "enchants", "Upgrade your Omnitool's enchants", "for <#4FC3F7>⛃ Qi<gray>."),
                    new Button(30, "selector", Material.SPYGLASS, "Selector", TOOL, "selector", "Pick your ore, crop and fish."),
                    new Button(31, "abilities", Material.BLAZE_ROD, "Abilities", TOOL, "abilities", "Your tool abilities: pick one", "and fire it."),
                    new Button(32, "pets", Material.BONE, "Pets", TOOL, "pets", "Hatch eggs, equip, forge", "and buy pet slots."),
                    new Button(33, "armor", Material.DIAMOND_CHESTPLATE, "Armor", TOOL, "armor", "Level up your armor with", "<#FF5C8A>❖ Soul Shards<gray>."),
                    new Button(34, "sell_wands", Material.BLAZE_POWDER, "Sell Wands", TOOL, "sellwands", "Sell chests' drops with a tap.", "Bought with <#C77DFF>◉ Spirit Pearls<gray>."),
                    // ---- progress ----
                    new Button(37, "level", Material.EXPERIENCE_BOTTLE, "Level", PROGRESS, "level", "Your Insight and how close you", "are to your next prestige."),
                    new Button(38, "prestige", Material.NETHER_STAR, "Prestige", PROGRESS, "prestige", "Spend Insight to prestige for", "Prestige Points and bigger multis."),
                    new Button(39, "prestige_shop", Material.GOLDEN_HELMET, "Prestige Shop", PROGRESS, "prestigeshop", "Spend Prestige Points on", "permanent multis."),
                    new Button(40, "multi", Material.FIREWORK_STAR, "Multipliers", PROGRESS, "multi", "Every multiplier you have,", "and where it comes from."),
                    new Button(41, "milestones", Material.WRITABLE_BOOK, "Milestones", PROGRESS, "milestones", "Mining, Farming, Fishing and", "Prestige goals: <#FFD54F>Celestial Jade<gray>, Ring Boxes and more."),
                    new Button(42, "crates", Material.TRIAL_KEY, "Crates", PROGRESS, "crates", "Open crates with the keys", "your enchants find."),
                    new Button(43, "boosters", Material.POTION, "Booster Backpack", PROGRESS, "boosterbackpack", "Store, drink, pause and merge", "your crate potions.")),
            List.of(
                    // ---- shops & money ----
                    new Button(10, "shop", Material.EMERALD, "Shop", SHOP, "shop", "Blocks, decoration, water,", "Netherite tools and Sell Wands."),
                    new Button(11, "store", Material.DIAMOND, "Store", SHOP, "store", "<#FFD54F>✦ Celestial Jade<gray>, ranks and gamepasses.", "Supports the server!"),
                    new Button(12, "ranks", Material.NAME_TAG, "Ranks", SHOP, "ranks", "See every rank and its perks."),
                    new Button(13, "gamepasses", Material.PAPER, "Gamepasses", SHOP, "gamepasses", "Permanent boosts for your account."),
                    new Button(14, "pay", Material.SUNFLOWER, "Pay a Player", SHOP, "pay", "Send any currency to a player:", "<white>/pay \\<player> \\<amount> [currency]"),
                    new Button(15, "balances", Material.GOLD_NUGGET, "Balances", SHOP, "balance", "Everything you have."),
                    new Button(16, "vaults", Material.ENDER_CHEST, "Player Vaults", SHOP, "pv", "Extra storage that's always", "with you (more with ranks)."),
                    // ---- style & tops ----
                    new Button(20, "cosmetics", Material.LEATHER_CHESTPLATE, "Cosmetics", STYLE, "cosmetics", "Wear or sell your cosmetic sets."),
                    new Button(21, "cosmetic_ah", Material.ANVIL, "Cosmetic AH", STYLE, "ah", "Buy and sell cosmetic sets", "for <#FFD54F>✦ Celestial Jade<gray>."),
                    new Button(22, "case", Material.RED_SHULKER_BOX, "Christmas Case", STYLE, "case", "Go to the Christmas Case", "and win a cosmetic set."),
                    new Button(23, "leaderboards", Material.TOTEM_OF_UNDYING, "Leaderboards", STYLE, "leaderboards", "The top 10 of every board,", "and your place."),
                    new Button(24, "island_top", Material.GOLD_BLOCK, "Domain Top", STYLE, "istop", "Domains ranked by the Spirit Stones,", "Qi and Spirit Pearls their team earned."),
                    // ---- help & settings ----
                    new Button(29, "tutorial", Material.OAK_SIGN, "Tutorial", HELP, "tutorial", "A quick tour of the server.", "<dark_gray>/tutorial skip to stop it."),
                    new Button(30, "toggles", Material.LEVER, "Settings", HELP, "toggles", "Turn messages, sounds, pets, the", "summary and the sidebar on or off."),
                    new Button(31, "fish_game", Material.FISHING_ROD, "Fishing Minigame", HELP, "fishgame info", "Sometimes, while fishing, you're", "offered a minigame for a big reward."),
                    new Button(32, "commands", Material.BOOK, "All Commands", HELP, "commands", "Every command, in chat."),
                    new Button(33, "is_help", Material.KNOWLEDGE_BOOK, "Domain Help", HELP, "is help", "Every /is command: home, invite,", "kick, upgrades and more."),
                    // ---- 25B rings ----
                    new Button(39, "rings", Material.GOLD_NUGGET, "Your Rings", RINGS, "rings", "Equip the rings you find", "while mining, and upgrade the Ring Finder."),
                    new Button(40, "ring_zones", Material.ENDER_EYE, "Ring Zones", RINGS, "ringzones", "Pick the zone your rings", "come from. More unlock with prestige."),
                    new Button(41, "ring_forge", Material.ANVIL, "Ring Forge", RINGS, "forge", "Fuse 2 rings of the same type", "into one ring with stars.")));

    private static final Category[][] ROWS = {{TRAVEL, ISLAND, TOOL, PROGRESS}, {SHOP, STYLE, HELP, RINGS}};
    private static final int[] DOTS = {48, 50};

    private static final String[][] COMMANDS = {
            {"/menu", "this menu (or the compass)"}, {"/warps /spawn", "warp menu"}, {"/mine /farm /lake /afk", "warps"},
            {"/is", "island: create, home, team, invite, upgrades"}, {"/gens /genmenu /genslots", "your generators"},
            {"/collector /sell /shop /sellwands", "selling and shops"},
            {"/omnitool /enchants /selector /abilities", "your tool"}, {"/pets /armor", "pets and armor"},
            {"/rings /ringzones /forge", "rings found while mining"},
            {"/level /prestige /pshop /multi", "progress"}, {"/milestones /crates /boosters", "goals, keys and potions"},
            {"/pay <player> <amount> [currency]", "send any currency"},
            {"/money /tokens /pearls /shards /credits", "balances (and pay, top)"},
            {"/store /ranks /gamepasses /pv", "store and vaults"}, {"/cosmetics /ah /case", "cosmetics"},
            {"/leaderboards /istop /moneytop ...", "leaderboards"}, {"/toggles /tutorial /fishgame", "settings and help"}};

    private int page;

    public MainMenu(AbyssalGens plugin, Player viewer) {
        this(plugin, viewer, 0);
    }

    public MainMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, plugin.models().gui().title("main_" + (Math.max(0, Math.min(PAGES.size() - 1, page)) + 1), "AscendingGens"),
                Text.parse("<gradient:#7DF0C4:#B388FF><bold>✦ AscendingGens</bold></gradient> <dark_gray>· " + (page + 1) + "/" + PAGES.size()));
        this.page = Math.max(0, Math.min(PAGES.size() - 1, page));
    }

    private ItemStack look(ItemStack item, String id) {
        return plugin.models().apply(item, plugin.models().crateItem("menu_" + id));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;

        // ---- you ----
        List<String> stats = new ArrayList<>();
        stats.add("<dark_gray><strikethrough>                         </strikethrough>");
        for (Currency c : Currency.values()) {
            stats.add("<gray>" + c.displayName() + ": " + c.tag() + c.symbol() + Format.compact(data.get(c)));
        }
        stats.add("");
        stats.add("<gray>Prestige: <white>" + Format.full(data.prestige()) + " <dark_gray>· <gray>Level <white>" + data.level());
        stats.add("<dark_gray><strikethrough>                         </strikethrough>");
        ItemStack head = Items.icon(Material.PLAYER_HEAD, "<#5EE6B0><bold>" + viewer.getName(), stats, false);
        head.editMeta(SkullMeta.class, m -> m.setOwningPlayer(viewer));
        set(4, head);

        // ---- row labels down both sides ----
        Category[] rows = ROWS[page];
        for (int r = 0; r < rows.length; r++) {
            Category cat = rows[r];
            if (cat == null) continue;
            ItemStack label = plugin.models().apply(Items.icon(cat.glass(), "<" + cat.color() + "><bold>" + cat.name(),
                    List.of("<gray>" + cat.about()), false), plugin.models().guiIcon("cat_" + cat.id()));
            set(9 + r * 9, label);
            set(17 + r * 9, label.clone());
        }

        // ---- the buttons ----
        for (Button b : PAGES.get(page)) set(b.slot(), button(b, data), e -> press(b, e));

        // ---- bottom bar ----
        if (page > 0) {
            set(45, look(Items.icon(Material.ARROW, "<#5EE6B0><bold>← Previous page", List.of("<gray>Page " + page + "/" + PAGES.size()
                    + ": " + names(page - 1))), "prev"), e -> { click(); new MainMenu(plugin, viewer, page - 1).open(); });
        }
        if (page < PAGES.size() - 1) {
            set(53, look(Items.icon(Material.ARROW, "<#5EE6B0><bold>Next page →", List.of("<gray>Page " + (page + 2) + "/" + PAGES.size()
                    + ": " + names(page + 1))), "next"), e -> { click(); new MainMenu(plugin, viewer, page + 1).open(); });
        }
        for (int p = 0; p < PAGES.size(); p++) {                // page dots either side of Close
            final int target = p;
            boolean here = p == page;
            int slot = DOTS[p];
            ItemStack dot = Items.icon(here ? Material.LIGHT_BLUE_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE,
                    (here ? "<#5EE6B0><bold>● " : "<gray>○ ") + "Page " + (p + 1) + "<dark_gray> · <gray>" + names(p),
                    here ? List.of("<dark_gray>You're here") : List.of("<#2FBF8A>Click <gray>to go there"), false);
            plugin.models().apply(dot, plugin.models().guiIcon(here ? "dot_on" : "dot_off"));
            set(slot, dot, e -> { if (target != page) { click(); new MainMenu(plugin, viewer, target).open(); } });
        }
        set(49, look(Items.icon(Material.BARRIER, "<red><bold>Close", List.of("<dark_gray>Open again with the compass or /menu")), "close"),
                e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private static String names(int p) {
        List<String> n = new ArrayList<>();
        for (Category c : ROWS[p]) if (c != null) n.add(c.name());
        return String.join(", ", n);
    }

    private ItemStack button(Button b, PlayerData data) {
        List<String> lore = new ArrayList<>();
        lore.add("<" + b.cat().color() + ">▍ <gray>" + b.cat().name());
        lore.add("");
        for (String d : b.desc()) lore.add("<gray>" + d);
        List<String> live = live(b.id(), data);
        if (!live.isEmpty()) {
            lore.add("");
            lore.addAll(live);
        }
        lore.add("");
        lore.addAll(clicks(b));
        return look(Items.icon(b.icon(), "<" + b.cat().color() + "><bold>" + b.name(), lore, false), b.id());
    }

    /** Info that changes: balances, gen slots, level, the island... */
    private List<String> live(String id, PlayerData data) {
        List<String> out = new ArrayList<>();
        Island island = plugin.islands() == null ? null : plugin.islands().islandOf(viewer.getUniqueId());
        switch (id) {
            case "island" -> out.add(island == null ? "<yellow>You don't have a domain yet: <white>click to make one!"
                    : "<gray>Island: <white>" + island.name());
            case "my_gens" -> { if (island != null) out.add("<gray>Placed: <white>" + Format.full(island.totalGenerators()) + " <gray>generators"); }
            case "gen_slots" -> {
                PlayerData owner = island == null ? data : plugin.islands().ownerData(island);
                if (owner == null) owner = data;
                out.add("<gray>Used: <#5EE6B0>" + Format.full(owner.genSlotsUsed()) + "<dark_gray>/<#2FBF8A>" + Format.full(owner.genSlotsTotal()));
            }
            case "level" -> out.add("<gray>Level <white>" + data.level() + " <dark_gray>· <gray>Prestige <white>" + Format.full(data.prestige()));
            case "prestige" -> out.add("<gray>Your prestige: <#FFD54F>" + Format.full(data.prestige()));
            case "rings" -> {
                var rings = plugin.rings();
                out.add("<gray>Equipped: <white>" + Math.min(data.equippedRings().size(), rings.slots(data)) + "<dark_gray>/<white>" + rings.slots(data)
                        + " <dark_gray>· <gray>owned: <white>" + Format.full(data.totalRings()));
                out.add("<gray>Find chance: <white>1 in " + Format.full(rings.findChance(data)));
            }
            case "ring_zones" -> {
                var rings = plugin.rings();
                int z = rings.current(data);
                out.add("<gray>Now: " + rings.zoneTag(z) + "Zone " + z + " <dark_gray>· <gray>unlocked: <white>" + rings.newest(data) + "<dark_gray>/" + rings.zoneCount());
            }
            case "ring_forge" -> out.add("<gray>Rings forged: <white>" + Format.full(data.ringsForged()));
            case "balances", "pay" -> {
                for (Currency c : Currency.values()) {
                    if (id.equals("pay") && !com.abyssalgens.command.CurrencyCommand.payable(plugin, c)) continue;
                    out.add("<gray>" + c.displayName() + ": " + c.tag() + c.symbol() + Format.compact(data.get(c)));
                }
            }
            default -> { }
        }
        return out;
    }

    private List<String> clicks(Button b) {
        return switch (b.id()) {
            case "afk" -> List.of("<dark_gray>/afk", "<#2FBF8A>Click <gray>to pick an AFK zone");
            case "pay" -> List.of("<dark_gray>/pay", "<#2FBF8A>Click <gray>to type a /pay in chat");
            case "balances" -> List.of("<dark_gray>/money /tokens /pearls /shards /credits", "<#2FBF8A>Click <gray>to show them in chat");
            case "commands" -> List.of("<#2FBF8A>Click <gray>to show them in chat");
            default -> List.of("<dark_gray>/" + b.command(), "<#2FBF8A>Click <gray>to open");
        };
    }

    private void press(Button b, InventoryClickEvent e) {
        click();
        switch (b.id()) {
            case "afk" -> new AfkPickMenu(plugin, viewer).open();
            case "pay" -> {
                viewer.closeInventory();
                viewer.sendMessage(Text.parse("<gray>Send money, Qi, Spirit Pearls, Soul Shards or Celestial Jade: "
                        + "<click:suggest_command:'/pay '><hover:show_text:'<gray>Click to start typing'><#5EE6B0><u>/pay \\<player> \\<amount> [currency]</u></hover></click>"));
                viewer.sendMessage(Text.parse("<dark_gray>e.g. /pay Steve 1.5m · /pay Steve 500 tokens"));
            }
            case "balances" -> {
                viewer.closeInventory();
                PlayerData data = plugin.data().get(viewer.getUniqueId());
                if (data == null) return;
                Text.send(plugin, viewer, "<gradient:#7DF0C4:#B388FF><bold>Your balances</bold></gradient>");
                for (Currency c : Currency.values()) {
                    viewer.sendMessage(Text.parse("<dark_gray> ▪ <gray>" + c.displayName() + ": " + c.tag() + c.symbol() + Format.full(data.get(c))));
                }
            }
            case "commands" -> {
                viewer.closeInventory();
                Text.send(plugin, viewer, "<gradient:#7DF0C4:#B388FF><bold>Commands</bold></gradient>");
                for (String[] c : COMMANDS) {
                    viewer.sendMessage(Text.parse("<dark_gray> ▪ <#5EE6B0><cmd> <dark_gray>- <gray><desc>",
                            Text.ph("cmd", c[0]), Text.ph("desc", c[1])));
                }
            }
            default -> run(b.command());
        }
    }

    private void run(String command) {
        viewer.closeInventory();
        viewer.performCommand(command);
    }
}
