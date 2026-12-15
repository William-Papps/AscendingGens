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
 * The compass menu (/menu). Page 1 has the 28 things players use all the time in four rows of seven (places, your
 * Domain, your tool, progress); "More" has the rest. Every button has its own flat picture (abyssal:menu_<id>,
 * art/ui/menu_icons.py) or the plain item without the pack.
 */
public final class MainMenu extends Menu {

    /** A button: its pack picture (menu_<id>), the item without the pack, name, command and what it is. */
    private record Button(String id, Material icon, String name, String command, String... desc) {}

    /** Rows of up to seven buttons, from the second row of the chest down. */
    private static final List<List<List<Button>>> PAGES = List.of(
            List.of(
                    List.of(
                            new Button("warps", Material.COMPASS, "Warps", "warps", "Every place on the server."),
                            new Button("spawn", Material.LODESTONE, "Spawn", "warp spawn", "Back to the main hub."),
                            new Button("mine", Material.DIAMOND_PICKAXE, "The Mine", "mine", "Mine ores for <#4FC3F7>⛃ Qi<gray>."),
                            new Button("farm", Material.WHEAT, "The Farm", "farm", "Harvest crops for <#B388FF>Insight<gray>."),
                            new Button("lake", Material.FISHING_ROD, "The Lake", "lake", "Fish for <#C77DFF>◉ Spirit Pearls<gray>.", "The Pet Egg is here too."),
                            new Button("afk", Material.RED_CARPET, "AFK Zones", "afk", "Earn while you're away."),
                            new Button("island", Material.GRASS_BLOCK, "Your Domain", "is", "Where your generators live.")),
                    List.of(
                            new Button("gen_shop", Material.HOPPER, "Generator Shop", "gens", "Buy generators for your Domain."),
                            new Button("my_gens", Material.BLAST_FURNACE, "Your Generators", "genmenu", "Upgrade or pick up your generators."),
                            new Button("island_upgrades", Material.HEART_OF_THE_SEA, "Domain Upgrades", "is upgrades", "Boost your whole Domain with", "<#C77DFF>◉ Spirit Pearls<gray>."),
                            new Button("collector", Material.CHEST, "Collector", "collector", "Your generator drops, ready to sell."),
                            new Button("sell", Material.GOLD_INGOT, "Sell All", "sell", "Sells your drops and your Collector."),
                            new Button("shop", Material.EMERALD, "Shop", "shop", "Blocks, tools and Sell Wands."),
                            new Button("store", Material.DIAMOND, "Store", "store", "<#FFD54F>✦ Celestial Jade<gray>, ranks and gamepasses.")),
                    List.of(
                            new Button("enchants", Material.ENCHANTED_BOOK, "Enchants", "enchants", "Upgrade your Omnitool with <#4FC3F7>⛃ Qi<gray>."),
                            new Button("selector", Material.SPYGLASS, "Selector", "selector", "Pick your ore, crop and fish."),
                            new Button("abilities", Material.BLAZE_POWDER, "Abilities", "abilities", "Pick your tool's ability."),
                            new Button("armor", Material.DIAMOND_CHESTPLATE, "Armor", "armor", "Level up your armor with", "<#FF5C8A>❖ Soul Shards<gray>."),
                            new Button("pets", Material.BONE, "Pets", "pets", "Equip and forge your pets."),
                            new Button("rings", Material.GOLD_NUGGET, "Rings", "rings", "Equip the rings you find while mining."),
                            new Button("crates", Material.TRIAL_KEY, "Crates", "crates", "Open crates with your keys.")),
                    List.of(
                            new Button("prestige", Material.NETHER_STAR, "Prestige", "prestige", "Spend Insight for bigger multis."),
                            new Button("multi", Material.FIREWORK_STAR, "Multipliers", "multi", "Every multiplier you have."),
                            new Button("milestones", Material.WRITABLE_BOOK, "Milestones", "milestones", "Goals with rewards to claim."),
                            new Button("boosters", Material.POTION, "Booster Backpack", "boosterbackpack", "Your stored boosters."),
                            new Button("leaderboards", Material.TOTEM_OF_UNDYING, "Leaderboards", "leaderboards", "The top 10 of every board."),
                            new Button("cosmetics", Material.ARMOR_STAND, "Cosmetics", "cosmetics", "Wear your cosmetic sets."),
                            new Button("toggles", Material.COMPARATOR, "Settings", "toggles", "Messages, sounds and display."))),
            List.of(
                    List.of(
                            new Button("level", Material.EXPERIENCE_BOTTLE, "Level", "level", "How close you are to your", "next prestige."),
                            new Button("prestige_shop", Material.GOLDEN_HELMET, "Prestige Shop", "prestigeshop", "Permanent multis for Prestige Points."),
                            new Button("gen_slots", Material.STONE_BRICKS, "Gen Slots", "genslots", "How many generators you can place."),
                            new Button("team", Material.PLAYER_HEAD, "Domain Team", "is team", "See and manage your team."),
                            new Button("island_top", Material.GOLD_BLOCK, "Domain Top", "istop", "The best Domains this season."),
                            new Button("ring_zones", Material.ENDER_EYE, "Ring Zones", "ringzones", "Pick where your rings come from."),
                            new Button("ring_forge", Material.ANVIL, "Ring Forge", "forge", "Fuse two rings into a better one.")),
                    List.of(
                            new Button("ranks", Material.NAME_TAG, "Ranks", "ranks", "Every rank and its perks."),
                            new Button("gamepasses", Material.PAPER, "Gamepasses", "gamepasses", "Permanent boosts for your account."),
                            new Button("balances", Material.GOLD_NUGGET, "Balances", "balance", "Everything you have."),
                            new Button("pay", Material.SUNFLOWER, "Pay a Player", "pay", "Send a currency to another player."),
                            new Button("vaults", Material.ENDER_CHEST, "Player Vaults", "pv", "Storage that's always with you."),
                            new Button("sell_wands", Material.BLAZE_ROD, "Sell Wands", "sellwands", "Sell a chest's drops with a tap."),
                            new Button("cosmetic_ah", Material.ANVIL, "Cosmetic AH", "ah", "Trade cosmetic sets for", "<#FFD54F>✦ Celestial Jade<gray>.")),
                    List.of(
                            new Button("case", Material.RED_SHULKER_BOX, "Christmas Case", "case", "Win a cosmetic set."),
                            new Button("fish_game", Material.FISHING_ROD, "Fishing Minigame", "fishgame info", "How the fishing minigame works."),
                            new Button("tutorial", Material.OAK_SIGN, "Tutorial", "tutorial", "A quick tour of the server."),
                            new Button("commands", Material.WRITABLE_BOOK, "All Commands", "commands", "Every command, in chat."),
                            new Button("is_help", Material.KNOWLEDGE_BOOK, "Domain Help", "is help", "Every Domain command."))));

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
                Text.parse(page <= 0 ? "AscendingGens" : "More"));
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
        stats.add("<gray>Prestige: <white>" + Format.full(data.prestige()));
        stats.add("<gray>Level: <white>" + data.level());
        stats.add("");
        for (Currency c : Currency.values()) {
            stats.add("<gray>" + c.displayName() + ": " + c.tag() + c.symbol() + " " + Format.compact(data.get(c)));
        }
        ItemStack head = Items.icon(Material.PLAYER_HEAD, "<#5EE6B0><bold>" + viewer.getName(), stats, false);
        head.editMeta(SkullMeta.class, m -> m.setOwningPlayer(viewer));
        set(4, head);

        // ---- the buttons, seven to a row ----
        List<List<Button>> rows = PAGES.get(page);
        for (int r = 0; r < rows.size(); r++) {
            List<Button> row = rows.get(r);
            int first = 9 + r * 9 + (9 - row.size()) / 2;          // a shorter row is centred
            for (int i = 0; i < row.size(); i++) {
                Button b = row.get(i);
                set(first + i, button(b, data), e -> press(b, e));
            }
        }

        // ---- bottom bar ----
        if (page > 0) {
            set(45, look(Items.icon(Material.ARROW, "<white>Back", List.of()), "prev"), e -> { click(); new MainMenu(plugin, viewer, page - 1).open(); });
        }
        if (page < PAGES.size() - 1) {
            set(53, look(Items.icon(Material.ARROW, "<white>More", List.of("<gray>Team, vaults, ranks, help ...")), "next"),
                    e -> { click(); new MainMenu(plugin, viewer, page + 1).open(); });
        }
        set(49, look(Items.icon(Material.BARRIER, "<red>Close", List.of()), "close"), e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private ItemStack button(Button b, PlayerData data) {
        List<String> lore = new ArrayList<>();
        for (String d : b.desc()) lore.add("<gray>" + d);
        List<String> live = live(b.id(), data);
        if (!live.isEmpty()) {
            lore.add("");
            lore.addAll(live);
        }
        lore.add("");
        lore.add("<yellow>Click <gray>" + switch (b.id()) {
            case "afk" -> "to pick a zone";
            case "pay" -> "to type a /pay in chat";
            case "balances", "commands" -> "to show them in chat";
            case "sell" -> "to sell";
            case "spawn", "mine", "farm", "lake" -> "to go there";
            default -> "to open";
        } + (b.id().equals("commands") ? "" : " <dark_gray>/" + b.command()));
        return look(Items.icon(b.icon(), "<#5EE6B0><bold>" + b.name(), lore, false), b.id());
    }

    /** Info that changes: balances, gen slots, level, the island... */
    private List<String> live(String id, PlayerData data) {
        List<String> out = new ArrayList<>();
        Island island = plugin.islands() == null ? null : plugin.islands().islandOf(viewer.getUniqueId());
        switch (id) {
            case "island" -> out.add(island == null ? "<yellow>You don't have one yet: click to make it."
                    : "<gray>Name: <white>" + island.name());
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
