package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.Egg;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Every egg on one page, in order. Click an egg you have the prestige for to hatch from it; locked eggs can still be
 * opened to look at their pets.
 */
public final class EggSelectMenu extends Menu {

    /** Two rows of seven, left to right. More than 14 eggs spill onto pages. */
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25};

    private int page;

    public EggSelectMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 4, Text.parse("All Eggs"));
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data != null) page = plugin.pets().selectedEgg(data).index() / SLOTS.length;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();
        List<Egg> eggs = pets.eggs();
        int pages = Math.max(1, (eggs.size() + SLOTS.length - 1) / SLOTS.length);
        page = Math.max(0, Math.min(page, pages - 1));
        Egg selected = pets.selectedEgg(data);

        for (int i = 0; i < SLOTS.length; i++) {
            int index = page * SLOTS.length + i;
            if (index >= eggs.size()) break;
            Egg egg = eggs.get(index);
            boolean open = pets.canOpen(data, egg);
            set(SLOTS[i], eggIcon(data, egg, egg.id().equals(selected.id())), e -> {
                if (open) {
                    data.selectedEgg(egg.id());
                    viewer.playSound(viewer.getLocation(), Sound.BLOCK_SNIFFER_EGG_PLOP, 1f, 1.2f);
                } else {
                    click();
                }
                new EggMenu(plugin, viewer, egg).open();
            });
        }

        if (page > 0) set(28, ui(Items.icon(Material.ARROW, "<white>Previous Page", List.of()), "prev"), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(34, ui(Items.icon(Material.ARROW, "<white>Next Page", List.of()), "next"), e -> { page++; click(); redraw(); });
        set(27, ui(Items.icon(Material.ARROW, "<white>Back", List.of()), "back"), e -> {
            click();
            new EggMenu(plugin, viewer, pets.selectedEgg(data)).open();
        });
        set(30, ui(Items.icon(Material.BONE, "<#5EE6B0><bold>Your Pets", List.of("<yellow>Click <gray>to open")), "pets"), e -> {
            click();
            new PetMenu(plugin, viewer).open();
        });
        set(32, ui(Items.icon(Material.BLAZE_POWDER, "<#FFD54F><bold>Pet Upgrades", List.of("<yellow>Click <gray>to open")), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, false).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private ItemStack eggIcon(PlayerData data, Egg egg, boolean selected) {
        PetManager pets = plugin.pets();
        boolean open = pets.canOpen(data, egg);
        Pet top = null, huge = null;
        for (Pet p : egg.pets()) {
            if (p.huge()) { if (huge == null || p.multi() > huge.multi()) huge = p; }
            else if (top == null || p.multi() > top.multi()) top = p;
        }
        int found = 0;
        for (Pet p : egg.pets()) if (data.discovered(p.id())) found++;
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Price: <#C77DFF>◉ " + Format.compact(egg.price()));
        if (top != null) lore.add("<gray>Best pet: " + pets.multiText(top.multi()));
        if (huge != null) lore.add("<gray>Huge pet: " + pets.multiText(huge.multi()));
        lore.add("<gray>Pets found: <white>" + found + "<dark_gray>/" + egg.pets().size());
        lore.add("");
        if (!open) lore.add("<red>🔒 Unlocks at Prestige " + Format.full(egg.prestige()));
        if (selected) lore.add("<green>✔ Selected");
        lore.add("<yellow>Click <gray>to " + (open ? "open" : "look inside"));
        ItemStack icon = Items.icon(open ? egg.icon() : Material.GRAY_DYE, (open ? egg.tag() : "<red>") + "<bold>" + egg.name(), lore, selected);
        return plugin.models().apply(icon, open ? plugin.models().egg(egg.id()) : plugin.models().eggLocked(egg.id()));
    }

    private ItemStack ui(ItemStack item, String name) {
        return plugin.models().ui(item, name);
    }
}
