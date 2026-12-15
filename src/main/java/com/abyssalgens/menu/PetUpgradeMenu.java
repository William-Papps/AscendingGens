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

    private static final int[] SLOTS = {10, 12, 14, 16};

    private final boolean fromPets;

    public PetUpgradeMenu(AbyssalGens plugin, Player viewer, boolean fromPets) {
        super(plugin, viewer, 3, Text.parse("Pet Upgrades"));
        this.fromPets = fromPets;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();

        List<Upgrade> list = pets.upgrades();
        for (int i = 0; i < list.size() && i < SLOTS.length; i++) {
            Upgrade u = list.get(i);
            int index = PetManager.UPGRADE_IDS.indexOf(u.id());
            set(SLOTS[i], Items.icon(u.icon(), u.styled("<bold>" + u.name() + "</bold>"), lore(data, u, index),
                    pets.upgradeLevel(data, u) >= u.maxLevel()), e -> buy(u, e.isShiftClick()));
        }

        set(18, plugin.models().ui(Items.icon(Material.ARROW, fromPets ? "<white>Back to Your Pets" : "<white>Back to the Egg", List.of()), "back"), e -> {
            click();
            if (fromPets) new PetMenu(plugin, viewer).open();
            else new EggMenu(plugin, viewer, pets.selectedEgg(data)).open();
        });
        set(26, Items.icon(Material.AMETHYST_SHARD, "<#C77DFF><bold>◉ " + Format.compact(data.get(Currency.PEARLS)) + " Spirit Pearls",
                List.of("<gray>Fish at the lake to earn more.")));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private List<String> lore(PlayerData data, Upgrade u, int index) {
        PetManager pets = plugin.pets();
        int level = pets.upgradeLevel(data, u);
        double now = pets.upgradeValue(u, level);
        double next = pets.upgradeValue(u, Math.min(u.maxLevel(), level + 1));
        List<String> lore = new ArrayList<>();
        boolean maxed = level >= u.maxLevel();
        if (index <= 0) {
            lore.add("<gray>Makes every equipped pet stronger.");
        } else {
            ForgeLevel f = pets.level(index);
            lore.add("<gray>The chance that a pet hatches as " + f.styled(f.name()));
            lore.add("<gray>already <dark_gray>(x" + Format.compact(f.multiplier()) + " multi)<gray>.");
        }
        lore.add("");
        lore.add("<gray>Level: <white>" + level + "<dark_gray>/" + u.maxLevel());
        lore.add("<gray>" + (index <= 0 ? "Pet power: <white>+" + Format.compact(now) + "%" : "Chance: <white>" + pct(now))
                + (maxed ? "" : " <dark_gray>→ <green>" + (index <= 0 ? "+" + Format.compact(next) + "%" : pct(next))));
        lore.add("");
        double cost = pets.nextUpgradeCost(data, u);
        if (cost < 0) {
            lore.add("<gold>✔ Max level");
        } else {
            boolean can = data.has(Currency.PEARLS, cost);
            lore.add("<gray>Cost: " + (can ? "<#C77DFF>" : "<red>") + "◉ " + Format.compact(cost));
            if (can) {
                lore.add("");
                lore.add("<yellow>Left-click <gray>+1 level");
                lore.add("<yellow>Shift-click <gray>as many as you can afford");
            } else {
                lore.add("<red>✘ You need ◉ " + Format.compact(cost - data.get(Currency.PEARLS)) + " more");
            }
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
