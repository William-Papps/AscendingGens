package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.island.Island;
import com.abyssalgens.island.IslandUpgrades;
import com.abyssalgens.island.IslandUpgrades.Branch;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * /is upgrades (14E): a Pearl skill tree with four branches that climb up the menu.
 * Each node needs the one below it; anyone on the team can buy the next node with their Pearls.
 */
public final class IslandUpgradeMenu extends Menu {

    /** Left column of each branch's two-column path. */
    private static final int[] COLUMNS = {0, 2, 5, 7};
    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    private final Island island;

    public IslandUpgradeMenu(AbyssalGens plugin, Player viewer, Island island) {
        super(plugin, viewer, 6, Text.parse("<gradient:#C77DFF:#5EE6B0><bold>Domain Upgrades"));
        this.island = island;
    }

    /** Where node {@code level} (1..10) of a branch sits: a path snaking up two columns. */
    private static int slot(int column, int level) {
        int pair = (level - 1) / 2;
        int row = 4 - pair;
        boolean first = (level - 1) % 2 == 0;
        boolean left = (pair % 2 == 0) == first;
        return row * 9 + column + (left ? 0 : 1);
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || plugin.islands().islandOf(viewer.getUniqueId()) != island) {
            viewer.closeInventory();
            return;
        }
        double pearls = data.get(Currency.PEARLS);

        for (int b = 0; b < IslandUpgrades.BRANCHES.size(); b++) {
            Branch branch = IslandUpgrades.BRANCHES.get(b);
            int col = COLUMNS[b];
            int level = island.upgrade(branch.id());
            for (int n = 1; n <= IslandUpgrades.LEVELS; n++) node(branch, col, n, level, pearls);

            List<String> lore = new ArrayList<>();
            lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + IslandUpgrades.LEVELS);
            lore.add("<gray>Now: <" + branch.color() + ">" + branch.describe(level));
            lore.add("<gray>Max: <" + branch.color() + ">" + branch.describe(IslandUpgrades.LEVELS));
            lore.add("");
            lore.add(branch.speed() ? "<dark_gray>Your generators make drops faster." : "<dark_gray>For everyone on the team, everywhere.");
            lore.add("<dark_gray>Path goes up ↑");
            set(45 + col, Items.icon(branch.icon(), "<" + branch.color() + "><bold>" + branch.name(), lore, level >= IslandUpgrades.LEVELS));
            set(45 + col + 1, Items.icon(Material.BLACK_STAINED_GLASS_PANE, " ", List.of()));
        }

        // middle column: info
        List<String> info = new ArrayList<>();
        info.add("<gray>Island: <#5EE6B0>" + island.name());
        info.add("<gray>Your Spirit Pearls: <#C77DFF>◉" + Format.compact(pearls));
        info.add("");
        for (Branch b : IslandUpgrades.BRANCHES) info.add("<" + b.color() + ">" + b.describe(island.upgrade(b.id())));
        info.add("");
        info.add("<gray>Each node costs Spirit Pearls and needs");
        info.add("<gray>the node below it. Costs go from");
        info.add("<#C77DFF>◉" + Format.compact(IslandUpgrades.FIRST_COST) + " <gray>to <#C77DFF>◉" + Format.compact(IslandUpgrades.LAST_COST) + "<gray>.");
        info.add("<gray>Anyone on the team can buy.");
        set(4, Items.icon(Material.HEART_OF_THE_SEA, "<gradient:#C77DFF:#5EE6B0><bold>Domain Upgrades", info, true));
        for (int row = 1; row < 5; row++) set(row * 9 + 4, Items.icon(Material.PURPLE_STAINED_GLASS_PANE, " ", List.of()));
        set(49, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private void node(Branch branch, int col, int n, int level, double pearls) {
        int slot = slot(col, n);
        String title = branch.name() + " " + ROMAN[n];
        double cost = IslandUpgrades.cost(n);
        String gives = branch.speed()
                ? "+" + Math.round(branch.perLevel() * 1000) / 10.0 + "% gen speed"
                : "+" + Math.round(branch.perLevel() * 100) + "% " + branch.name();
        if (n <= level) {
            set(slot, Items.icon(branch.owned(), "<" + branch.color() + ">✔ " + title, List.of(
                    "<gray>" + gives,
                    "<gray>Total at this node: <" + branch.color() + ">" + branch.describe(n),
                    "", "<green>Unlocked")));
            return;
        }
        if (n == level + 1) {
            boolean afford = pearls >= cost;
            set(slot, Items.icon(branch.icon(), "<" + branch.color() + "><bold>" + title, List.of(
                    "<gray>" + gives,
                    "<gray>Total after: <" + branch.color() + ">" + branch.describe(n),
                    "",
                    "<gray>Cost: <#C77DFF>◉" + Format.compact(cost),
                    "",
                    afford ? "<yellow>➜ Click to unlock" : "<red>You need <#C77DFF>◉" + Format.compact(cost - pearls) + "</#C77DFF> more"),
                    true), e -> buy(branch, n));
            return;
        }
        set(slot, Items.icon(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray>🔒 " + title, List.of(
                "<gray>" + gives,
                "<gray>Cost: <#C77DFF>◉" + Format.compact(cost),
                "", "<red>Unlock " + branch.name() + " " + ROMAN[n - 1] + " first")), e -> deny());
    }

    private void buy(Branch branch, int n) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null || plugin.islands().islandOf(viewer.getUniqueId()) != island || island.upgrade(branch.id()) != n - 1) {
            deny();
            redraw();
            return;
        }
        double cost = IslandUpgrades.cost(n);
        if (!data.take(Currency.PEARLS, cost)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#C77DFF>◉<cost></#C77DFF> Spirit Pearls for <name>.",
                    Text.ph("cost", Format.compact(cost)), Text.ph("name", branch.name() + " " + ROMAN[n]));
            return;
        }
        plugin.islands().setUpgrade(island, branch, n);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.7f, 1.4f);
        List<UUID> team = new ArrayList<>(island.members().keySet());
        team.add(island.owner());
        for (UUID id : team) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Text.send(plugin, p, "<#5EE6B0><who> <gray>unlocked <" + branch.color() + "><name></" + branch.color() + "> <gray>for the domain! <dark_gray>(<now>)",
                    Text.ph("who", viewer.getName()), Text.ph("name", branch.name() + " " + ROMAN[n]),
                    Text.ph("now", branch.describe(n)));
        }
        redraw();
    }
}
