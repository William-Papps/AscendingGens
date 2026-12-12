package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandTrophies;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 22C Island Top, restyled in 40: the top 12 islands as their owners' heads (#1-#7 on row 2, #8-#12 on row 3).
 * Hovering an island shows its card: place, Total Points, the members and their roles, and each stat (Money,
 * Tokens and Pearls earned) with the Points it gives, the amount and the island's place in it. In each stat
 * 1st gets 100 Points, 2nd 99 ... 100th 1, so 300 is the most an island can have. Tabs sort by one stat.
 */
public final class IslandTopMenu extends Menu {

    private static final String LINE = "<gray><strikethrough>                                        </strikethrough>";
    private static final String HEAD = "<#55FFFF><bold>";
    private static final String SECTION = "<#3DDC84><bold>";
    /** #1 .. #12 */
    private static final int[] PLACES = {10, 11, 12, 13, 14, 15, 16, 20, 21, 22, 23, 24};
    /** null = Total Points; else one stat. */
    private static final Currency[] TABS = {null, Currency.MONEY, Currency.TOKENS, Currency.PEARLS};
    private static final int[] TAB_SLOTS = {37, 39, 41, 43};
    private static final int MAX_MEMBER_LINES = 8;

    private final Currency tab;

    public IslandTopMenu(AbyssalGens plugin, Player viewer) {
        this(plugin, viewer, null);
    }

    public IslandTopMenu(AbyssalGens plugin, Player viewer, Currency tab) {
        super(plugin, viewer, 6, Text.parse(tab == null ? "Island Top" : "Island Top - " + stat(tab)));
        this.tab = tab;
    }

    @Override
    protected void draw() {
        IslandTrophies trophies = plugin.trophies();
        Island mine = plugin.islands().islandOf(viewer.getUniqueId());

        // ---- the top 12
        boolean empty = true;
        if (tab == null) {
            List<IslandTrophies.Entry> top = trophies.ranking();
            for (int i = 0; i < PLACES.length && i < top.size(); i++) {
                IslandTrophies.Entry e = top.get(i);
                if (e.total() <= 0) break;
                set(PLACES[i], card(e.island(), i + 1, false, null));
                empty = false;
            }
        } else {
            List<IslandTrophies.RaceEntry> race = trophies.race(tab);
            for (int i = 0; i < PLACES.length && i < race.size(); i++) {
                Island island = race.get(i).island();
                int overall = trophies.place(island);
                set(PLACES[i], card(island, i + 1, false,
                        overall > 0 && trophies.total(island) > 0 ? "<gray>(#" + overall + " overall)" : null));
                empty = false;
            }
        }
        if (empty) {
            set(13, Items.icon(Material.BARRIER, "<gray>Nobody on the board yet", List.of(
                    "<gray>Earn on your island to get in!"), false));
        }

        // ---- tabs
        for (int i = 0; i < TABS.length; i++) {
            Currency c = TABS[i];
            boolean on = c == tab;
            String name = c == null ? SECTION + "Total Points" : c.tag() + "<bold>" + stat(c);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            if (c == null) {
                lore.add("<gray>Islands by Total Points.");
                lore.add("<gray>Most possible: <white>" + IslandTrophies.MAX + " Points");
            } else {
                lore.add("<gray>Islands by " + c.displayName() + " earned.");
                lore.add("<gray>1st gets <white>" + IslandTrophies.GOALS + " Points<gray>, 2nd <white>"
                        + (IslandTrophies.GOALS - 1) + "<gray> ...");
            }
            lore.add(LINE);
            lore.add(on ? "<green>✔ Showing this" : "<yellow>➜ Click to show");
            ItemStack icon = model(Items.icon(c == null ? Material.GOLD_BLOCK : icon(c), name, lore, on),
                    c == null ? "istop_overall" : "istop_" + c.key());
            set(TAB_SLOTS[i], icon, ev -> {
                click();
                new IslandTopMenu(plugin, viewer, c).open();
            });
        }

        // ---- how it works
        set(45, model(Items.icon(Material.BOOK, HEAD + "How Points Work", List.of(LINE,
                "<gray>Islands race in three stats, earned",
                "<gray>by the whole team:",
                " <gray>- " + Currency.MONEY.tag() + stat(Currency.MONEY),
                " <gray>- " + Currency.TOKENS.tag() + stat(Currency.TOKENS),
                " <gray>- " + Currency.PEARLS.tag() + stat(Currency.PEARLS),
                "",
                "<gray>In each stat:",
                " <gray>- <white>1st <gray>gets <white>" + IslandTrophies.GOALS + " Points",
                " <gray>- <white>2nd <gray>gets <white>" + (IslandTrophies.GOALS - 1) + "<gray>, <white>3rd <gray>gets <white>"
                        + (IslandTrophies.GOALS - 2) + "<gray> ...",
                " <gray>- <white>" + ordinal(IslandTrophies.GOALS) + " <gray>gets <white>1 Point",
                "",
                "<gray>Islands are ranked by <white>Total Points<gray>.",
                "<gray>Most possible: <white>" + IslandTrophies.MAX + " Points <gray>(1st in all three).",
                LINE), false), "istop_info"));

        // ---- your island
        set(49, yourIsland(trophies, mine));

        set(53, model(Items.icon(Material.CLOCK, HEAD + "Next Update", List.of(LINE,
                "<gray>The board updates every <white>" + plugin.getConfig().getInt("trophies.update-minutes", 5) + " minutes<gray>.",
                "<gray>Next update in: <white>" + trophies.nextIn(),
                LINE,
                "<yellow>➜ Click to refresh this menu"), false), "istop_refresh"), ev -> {
            click();
            redraw();
        });
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    /**
     * One island's card, like: "[!] Island: Name (#1)", Total Points, Members (with roles) and Stats.
     * {@code place} is the place on the board being shown; {@code note} goes after the Total Points.
     */
    private ItemStack card(Island island, int place, boolean yours, String note) {
        IslandTrophies trophies = plugin.trophies();
        IslandTrophies.Entry e = trophies.entry(island);
        int total = e == null ? 0 : e.total();

        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add(SECTION + "Total Points:");
        lore.add(" <gray>- <white>" + points(total) + (note == null ? "" : " " + note));
        lore.add(LINE);
        lore.add(SECTION + "Members:");
        lore.add(" <gray>- <white>" + island.ownerName() + " <gray>(Leader)");
        int shown = 1;
        for (String member : island.members().values()) {
            if (shown >= MAX_MEMBER_LINES) {
                lore.add(" <gray>- and " + (island.teamSize() - shown) + " more");
                break;
            }
            lore.add(" <gray>- <white>" + member + " <gray>(Member)");
            shown++;
        }
        lore.add(LINE);
        lore.add(SECTION + "Stats:");
        Map<Currency, Integer> per = e == null ? Map.of() : e.per();
        Map<Currency, Integer> places = e == null ? Map.of() : e.place();
        for (int i = 0; i < IslandTrophies.CURRENCIES.length; i++) {
            Currency c = IslandTrophies.CURRENCIES[i];
            int at = places.getOrDefault(c, 0);
            if (i > 0) lore.add("");
            lore.add(" <gray>- " + c.tag() + "<bold>" + stat(c) + ":</bold> <white>" + points(per.getOrDefault(c, 0)));
            lore.add("   " + c.tag() + "(" + amount(c, island.total(c)) + ", " + (at > 0 ? ordinal(at) : "unranked") + ")");
        }
        if (yours) lore.addAll(moveUp(trophies, island, e));
        lore.add(LINE);

        String header = HEAD + "[!] " + (yours ? "Your Island:" : "Island:") + "</bold> <white><underlined>" + island.name()
                + "</underlined> <gray>(" + (place > 0 ? "#" + place : "unranked") + ")";
        ItemStack head = Items.icon(Material.PLAYER_HEAD, header, lore, false);
        OfflinePlayer owner = yours ? viewer : Bukkit.getOfflinePlayer(island.owner());
        head.editMeta(SkullMeta.class, m -> m.setOwningPlayer(owner));
        if (!yours && place > 0) head.setAmount(Math.min(64, place));
        return head;
    }

    /** Your own island: its card, plus what it takes to move up. */
    private ItemStack yourIsland(IslandTrophies trophies, Island mine) {
        if (mine == null) {
            ItemStack head = Items.icon(Material.PLAYER_HEAD, HEAD + "[!] Your Island", List.of(LINE,
                    "<gray>You don't have an island yet.",
                    "<gray>Make one: <white>/is create <name>",
                    LINE), false);
            head.editMeta(SkullMeta.class, m -> m.setOwningPlayer(viewer));
            return head;
        }
        int place = trophies.total(mine) > 0 ? trophies.place(mine) : 0;
        return card(mine, place, true, null);
    }

    private List<String> moveUp(IslandTrophies trophies, Island mine, IslandTrophies.Entry e) {
        List<String> lines = new ArrayList<>();
        for (Currency c : IslandTrophies.CURRENCIES) {
            List<IslandTrophies.RaceEntry> race = trophies.race(c);
            int at = -1;
            for (int i = 0; i < race.size(); i++) if (race.get(i).island() == mine) { at = i; break; }
            if (at > 0) {
                double gap = race.get(at - 1).earned() - mine.total(c);
                lines.add(" <gray>- " + c.tag() + stat(c) + "<gray>: earn " + c.tag() + amount(c, Math.max(1, gap))
                        + " <gray>more to pass " + ordinal(at));
            }
        }
        int place = trophies.place(mine);
        if (place > 1 && e != null && e.total() > 0) {
            int ahead = trophies.ranking().get(place - 2).total() - e.total();
            lines.add(" <gray>- <white>Total<gray>: " + points(Math.max(1, ahead)) + " more to pass #" + (place - 1));
        }
        if (lines.isEmpty()) return lines;
        List<String> out = new ArrayList<>();
        out.add(LINE);
        out.add(SECTION + "To Move Up:");
        out.addAll(lines);
        return out;
    }

    // ------------------------------------------------------------------ text

    private static String stat(Currency c) {
        return c.displayName() + " Earned";
    }

    private static String points(int n) {
        return n + (n == 1 ? " Point" : " Points");
    }

    /** "$9.6M Money", "1.2K Tokens", "500 Pearls" */
    private static String amount(Currency c, double v) {
        return (c == Currency.MONEY ? "$" : "") + Format.compact(v) + " " + c.displayName();
    }

    /** 1st, 2nd, 3rd, 4th ... 11th, 12th, 13th ... 21st */
    static String ordinal(int n) {
        int mod100 = n % 100;
        if (mod100 >= 11 && mod100 <= 13) return n + "th";
        return switch (n % 10) {
            case 1 -> n + "st";
            case 2 -> n + "nd";
            case 3 -> n + "rd";
            default -> n + "th";
        };
    }

    private ItemStack model(ItemStack item, String name) {
        return plugin.models().apply(item, plugin.models().crateItem(name));
    }

    private static Material icon(Currency c) {
        return switch (c) {
            case MONEY -> Material.GOLD_INGOT;
            case TOKENS -> Material.SUNFLOWER;
            default -> Material.ENDER_PEARL;
        };
    }
}
