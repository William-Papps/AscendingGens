package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.armor.Armor;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** /armor: level the 4 pieces of your current Shard armor set (left +1, right / shift = max that piece), Buy Max, all sets. */
public final class ArmorMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    private static final int[] PIECE_SLOTS = {19, 21, 23, 25};
    private static final String SHARD = "<#FF5C8A>â– ";

    public ArmorMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FF5C8A:#B388FF><bold>Soul Shard Armor"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Armor armor = plugin.armor();
        Armor.ArmorSet set = armor.current(data);
        int levels = armor.levels(data);
        int max = armor.levelsPerPiece();
        boolean allMaxed = armor.maxed(data);

        // ---- header ----
        List<String> head = new ArrayList<>();
        head.add(LINE);
        head.add("<gray>Set: " + set.styled() + " <dark_gray>(" + (set.index() + 1) + "/" + armor.sets().size() + ")");
        head.add("<gray>Levels: <white>" + Format.full(levels) + "<dark_gray>/" + Format.full(armor.totalLevels()));
        head.add("<gray>Soul Shards: " + SHARD + Format.compact(data.get(Currency.SHARDS)));
        head.add("");
        head.add("<gray>Level every piece to <white>" + max + "<gray> to");
        head.add("<gray>unlock the next set. Soul Shards come");
        head.add("<gray>from <white>farming<gray> only.");
        head.add(LINE);
        set(4, Items.icon(Material.NETHERITE_CHESTPLATE, "<gradient:#FF5C8A:#B388FF><bold>Soul Shard Armor", head, true));

        // ---- the 4 pieces ----
        for (Armor.Piece piece : Armor.Piece.values()) {
            int lvl = armor.level(data, piece);
            boolean maxed = lvl >= max;
            double cost = armor.cost(levels);
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            lore.add("<gray>Level: <white>" + lvl + "<dark_gray>/" + max + " " + bar(lvl, max));
            lore.add("");
            if (maxed) {
                lore.add(allMaxed ? "<gold>âœ” Every set is maxed!" : "<green>âœ” Maxed for this set");
                if (!allMaxed) lore.add("<gray>Max the other pieces to unlock");
                if (!allMaxed) lore.add("<gray>the next set.");
            } else {
                lore.add("<gray>Next level: " + SHARD + Format.compact(cost)
                        + (data.has(Currency.SHARDS, cost) ? "" : " <red>(need more)"));
                lore.add("<gray>Each level raises every armor multi.");
                lore.add("");
                lore.add("<yellow>âžœ <gray>Left <white>+1 <dark_gray>Â· <gray>Right <white>max this piece");
            }
            lore.add(LINE);
            ItemStack item = armor.piece(set, piece);
            item.editMeta(meta -> {
                meta.displayName(Text.item(set.styled() + " " + piece.display + " <white>" + lvl));
                List<net.kyori.adventure.text.Component> lines = new ArrayList<>();
                for (String l : lore) lines.add(Text.item(l));
                meta.lore(lines);
                if (maxed) meta.setEnchantmentGlintOverride(true);
            });
            set(PIECE_SLOTS[piece.ordinal()], item, e -> {
                if (armor.level(data, piece) >= max) {
                    deny();
                    return;
                }
                int want = e.isRightClick() || e.isShiftClick() ? max : 1;
                int bought = armor.buy(viewer, data, piece, want);
                if (bought <= 0) {
                    deny();
                    Text.send(plugin, viewer, "<red>You need " + SHARD + "<cost> Soul Shards<red>. <gray>Mine to get more!",
                            Text.ph("cost", Format.compact(armor.cost(armor.levels(data)))));
                    return;
                }
                redraw();
            });
        }

        // ---- multis now / after this set ----
        List<String> multi = new ArrayList<>();
        multi.add(LINE);
        multi.add("<gray>Your armor multis now:");
        for (Reward r : Armor.REWARDS) {
            multi.add(" " + r.tag() + r.symbol() + " <gray>" + r.displayName() + ": " + r.tag() + "x" + Format.compact(armor.multi(r, levels)));
        }
        if (!allMaxed) {
            multi.add("");
            multi.add("<gray>With " + set.styled() + " <gray>maxed:");
            for (Reward r : Armor.REWARDS) {
                multi.add(" " + r.tag() + r.symbol() + " <gray>" + r.displayName() + ": <green>x"
                        + Format.compact(armor.multiAfterSet(r, set.index())));
            }
        }
        multi.add("");
        multi.add("<gray>Best set maxed: " + armor.multiLine(armor.totalLevels()));
        multi.add(LINE);
        set(31, Items.icon(Material.BEACON, "<#FF5C8A><bold>Armor Multis", multi, false));

        // ---- buy max ----
        double finish = armor.costToFinishSet(data);
        List<String> maxLore = new ArrayList<>();
        maxLore.add(LINE);
        maxLore.add("<gray>Buys as many levels as your Soul Shards");
        maxLore.add("<gray>allow, lowest piece first, and moves");
        maxLore.add("<gray>on to the next sets by itself.");
        maxLore.add("");
        if (allMaxed) maxLore.add("<gold>âœ” Everything is maxed!");
        else {
            maxLore.add("<gray>To finish this set: " + SHARD + Format.compact(finish));
            maxLore.add("<gray>You have: " + SHARD + Format.compact(data.get(Currency.SHARDS)));
            maxLore.add("");
            maxLore.add("<yellow>âžœ Click to buy max");
        }
        maxLore.add(LINE);
        set(40, Items.icon(Material.EMERALD_BLOCK, "<green><bold>Buy Max <gray>(all armor)", maxLore, !allMaxed), e -> {
            int levelsBefore = armor.levels(data);
            int bought = armor.buyMax(viewer, data);
            if (bought <= 0) {
                deny();
                if (!armor.maxed(data)) Text.send(plugin, viewer, "<red>You need " + SHARD + "<cost> Soul Shards<red> for the next level.",
                        Text.ph("cost", Format.compact(armor.cost(armor.levels(data)))));
                return;
            }
            Text.send(plugin, viewer, "<gray>Bought <white><n></white> armor level<s>. <dark_gray>(<from> â†’ <to>)",
                    Text.ph("n", Format.full(bought)), Text.ph("s", bought == 1 ? "" : "s"),
                    Text.ph("from", Format.full(levelsBefore)), Text.ph("to", Format.full(armor.levels(data))));
            redraw();
        });

        // ---- view all sets / next set ----
        set(38, Items.icon(Material.ARMOR_STAND, "<#B388FF><bold>View All Sets", List.of(
                "<gray>Every one of the <white>" + armor.sets().size() + "<gray> armor sets,",
                "<gray>what they look like and what",
                "<gray>maxing each one gives.", "", "<yellow>âžœ Click to open")), e -> {
            click();
            new ArmorSetsMenu(plugin, viewer).open();
        });
        if (set.index() + 1 < armor.sets().size()) {
            Armor.ArmorSet next = armor.sets().get(set.index() + 1);
            ItemStack preview = armor.piece(next, Armor.Piece.HELMET);
            preview.editMeta(meta -> {
                meta.displayName(Text.item("<gray>Next: " + next.styled()));
                meta.lore(List.of(Text.item("<gray>Unlocks when all 4 pieces"), Text.item("<gray>of " + set.styled() + " <gray>are level " + max + ".")));
            });
            set(42, preview);
        }
        set(49, Items.icon(Material.ECHO_SHARD, SHARD + "<bold>Soul Shards: " + Format.compact(data.get(Currency.SHARDS)), List.of(
                "<gray>Soul Shards come from the Soul Shard", "<gray>enchants on your pickaxe.")));
        fill(Material.PINK_STAINED_GLASS_PANE);
    }

    private static String bar(int lvl, int max) {
        StringBuilder sb = new StringBuilder("<#FF5C8A>");
        for (int i = 0; i < max; i++) {
            if (i == lvl) sb.append("<dark_gray>");
            sb.append("â– ");
        }
        return sb.toString();
    }
}
