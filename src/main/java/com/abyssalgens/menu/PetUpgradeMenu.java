package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.ForgeLevel;
import com.abyssalgens.pet.PetDefs.Upgrade;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Pet Upgrades bought with Pearls: Pet Power (boosts every equipped pet) and Golden / Rainbow / Void
 * hatch chances. Click buys one level, shift-click buys as many as you can afford.
 */
public final class PetUpgradeMenu extends Menu {

    private static final int[] SLOTS = {19, 21, 23, 25};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    private final boolean fromPets;

    public PetUpgradeMenu(AbyssalGens plugin, Player viewer, boolean fromPets) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FF8A65:#FFC400:#7C4DFF><bold>Pet Upgrades"));
        this.fromPets = fromPets;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();

        set(4, Items.icon(Material.NETHER_STAR, "<gradient:#7DF0C4:#B388FF><bold>Pet Multi x" + Format.compact(pets.multi(data)), List.of(
                LINE,
                "<gray>Your Spirit Pearls: <#C77DFF>◉ " + Format.compact(data.get(Currency.PEARLS)),
                "<gray>Pet Power: <white>+" + Format.compact((pets.powerFactor(data) - 1) * 100) + "%",
                LINE,
                "<dark_gray>Click: buy 1 level  •  Shift-click: buy max"), true));

        List<Upgrade> list = pets.upgrades();
        for (int i = 0; i < list.size() && i < SLOTS.length; i++) {
            Upgrade u = list.get(i);
            int index = PetManager.UPGRADE_IDS.indexOf(u.id());
            set(SLOTS[i], Items.icon(u.icon(), u.styled("<bold>" + u.name() + "</bold>"), lore(data, u, index),
                    pets.upgradeLevel(data, u) >= u.maxLevel()), e -> buy(u, e.isShiftClick()));
            // a level bar under each upgrade
            int level = pets.upgradeLevel(data, u);
            double ratio = u.maxLevel() == 0 ? 1 : level / (double) u.maxLevel();
            Material bar = ratio >= 1 ? Material.LIME_STAINED_GLASS_PANE : ratio >= 0.5 ? Material.YELLOW_STAINED_GLASS_PANE
                    : ratio > 0 ? Material.ORANGE_STAINED_GLASS_PANE : Material.GRAY_STAINED_GLASS_PANE;
            set(SLOTS[i] + 9, Items.icon(bar, "<gray>Level <white>" + level + "<dark_gray>/" + u.maxLevel(), List.of()));
        }

        set(40, plugin.models().ui(Items.icon(Material.ARROW, "<white>Back", List.of(fromPets ? "<gray>Back to your pets" : "<gray>Back to the egg")), "back"), e -> {
            click();
            if (fromPets) new PetMenu(plugin, viewer).open();
            else new EggMenu(plugin, viewer, pets.selectedEgg(data)).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private List<String> lore(PlayerData data, Upgrade u, int index) {
        PetManager pets = plugin.pets();
        int level = pets.upgradeLevel(data, u);
        double now = pets.upgradeValue(u, level);
        double next = pets.upgradeValue(u, Math.min(u.maxLevel(), level + 1));
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        if (index <= 0) {
            lore.add("<gray>Boosts the bonus of <white>every");
            lore.add("<gray>equipped pet. (x7 pets at +100%");
            lore.add("<gray>become x13.)");
            lore.add("");
            lore.add("<gray>Now: <white>+" + Format.compact(now) + "% pet power");
            if (level < u.maxLevel()) lore.add("<gray>Next: <green>+" + Format.compact(next) + "% pet power");
        } else {
            ForgeLevel f = pets.level(index);
            lore.add("<gray>Chance that a hatched pet");
            lore.add("<gray>is born " + f.styled(f.name()) + " <dark_gray>(x" + Format.compact(f.multiplier()) + " multi)<gray>.");
            lore.add("");
            lore.add("<gray>Now: <white>" + pct(now));
            if (level < u.maxLevel()) lore.add("<gray>Next: <green>" + pct(next));
        }
        lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + u.maxLevel());
        lore.add(LINE);
        double cost = pets.nextUpgradeCost(data, u);
        if (cost < 0) {
            lore.add("<light_purple><bold>MAXED");
        } else {
            lore.add("<gray>Cost: <#C77DFF>◉ " + Format.compact(cost) + " Spirit Pearls");
            lore.add(data.has(Currency.PEARLS, cost) ? "<yellow>➜ Click to upgrade" : "<red>Not enough Spirit Pearls");
        }
        return lore;
    }

    private static String pct(double v) {
        return (v >= 1 || v == 0 ? Format.compact(v) : String.format(java.util.Locale.ROOT, "%.2f", v)) + "%";
    }

    private void buy(Upgrade u, boolean max) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();
        int bought = 0;
        while (pets.buyUpgrade(data, u)) {
            bought++;
            if (!max) break;
        }
        if (bought == 0) {
            deny();
            double cost = pets.nextUpgradeCost(data, u);
            if (cost < 0) Text.send(plugin, viewer, "<light_purple>" + u.name() + " is already maxed!");
            else Text.send(plugin, viewer, "<red>You need <#C77DFF>◉ <cost> Spirit Pearls</#C77DFF>.", Text.ph("cost", Format.compact(cost)));
            return;
        }
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.5f);
        viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>Upgraded " + u.styled(u.name())
                + " <gray>to level <white>" + pets.upgradeLevel(data, u) + "<gray>!"));
        redraw();
    }
}
