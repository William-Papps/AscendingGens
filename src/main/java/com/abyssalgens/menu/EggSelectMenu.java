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
 * The Egg Selector (20A): all 18 eggs on one page, in order (top row 1-9, second row 10-18). Click an egg you have
 * the prestige for to hatch from it; locked eggs can still be opened to look at their pets.
 */
public final class EggSelectMenu extends Menu {

    /** Rows 2 and 3, left to right. More than 18 eggs spill onto pages. */
    private static final int[] SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26};
    private static final String LINE = "<dark_gray><strikethrough>                                </strikethrough>";

    private int page;

    public EggSelectMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 5, Text.parse("<gradient:#D500F9:#7C4DFF:#5EE6B0><bold>Egg Selector"));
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
        int unlocked = 0;
        Egg next = null;
        for (Egg e : eggs) {
            if (pets.canOpen(data, e)) unlocked++;
            else if (next == null) next = e;
        }

        List<String> head = new ArrayList<>();
        head.add(LINE);
        head.add("<gray>Click an egg to hatch from it.");
        head.add("<gray>Eggs further along cost more but");
        head.add("<gray>have much stronger pets.");
        head.add("");
        head.add("<gray>Selected: " + selected.tag() + selected.name());
        head.add("<gray>Your Prestige: <white>" + Format.full(data.prestige()));
        head.add("<gray>Unlocked: <white>" + unlocked + "<dark_gray>/" + eggs.size());
        if (next != null) head.add("<gray>Next: " + next.tag() + next.name() + " <gray>at Prestige <white>" + Format.full(next.prestige()));
        head.add(LINE);
        set(4, ui(Items.icon(Material.SPYGLASS, "<aqua><bold>Egg Selector" + (pages > 1 ? " <dark_gray>(" + (page + 1) + "/" + pages + ")" : ""),
                head, false), "selector"));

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

        if (page > 0) set(36, ui(Items.icon(Material.ARROW, "<white>Previous Page", List.of()), "prev"), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(44, ui(Items.icon(Material.ARROW, "<white>Next Page", List.of()), "next"), e -> { page++; click(); redraw(); });
        set(40, ui(Items.icon(Material.OAK_DOOR, "<white>Back", List.of("<gray>Back to the " + selected.name())), "back"), e -> {
            click();
            new EggMenu(plugin, viewer, pets.selectedEgg(data)).open();
        });
        set(38, ui(Items.icon(Material.BONE, "<#5EE6B0><bold>Your Pets", List.of("<gray>Open <white>/pets")), "pets"), e -> {
            click();
            new PetMenu(plugin, viewer).open();
        });
        set(42, ui(Items.icon(Material.BLAZE_POWDER, "<gold><bold>Pet Upgrades", List.of("<gray>Pet Power and lucky hatches.")), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, false).open();
        });
        for (int s = 0; s < 9; s++) if (getInventory().getItem(s) == null) set(s, Items.filler(s % 2 == 0
                ? Material.PURPLE_STAINED_GLASS_PANE : Material.MAGENTA_STAINED_GLASS_PANE));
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
        lore.add("<dark_gray>Egg " + (egg.index() + 1) + " of " + pets.eggs().size());
        lore.add(LINE);
        lore.add("<gray>Price: <#C77DFF>◉ " + Format.compact(egg.price()) + " Spirit Pearls <gray>per hatch");
        lore.add(egg.prestige() <= 0 ? "<gray>Prestige: <green>✔ none needed"
                : open ? "<gray>Prestige: <green>✔ " + Format.full(egg.prestige())
                : "<gray>Prestige: <red>🔒 " + Format.full(egg.prestige()) + " <dark_gray>(" + Format.full(egg.prestige() - data.prestige()) + " to go)");
        if (top != null) lore.add("<gray>Best pet: " + pets.multiText(top.multi()));
        if (huge != null) lore.add("<gray>Huge pet: " + pets.multiText(huge.multi()));
        lore.add("<gray>Pets found: <white>" + found + "<dark_gray>/" + egg.pets().size());
        lore.add(LINE);
        lore.add(selected ? "<green>▶ Selected <gray>- click to open" : open ? "<yellow>➜ Click to hatch from this egg" : "<red>🔒 Locked <gray>- click to look inside");
        String name = (open ? egg.tag() : "<gray>") + "<bold>" + egg.name() + (open ? "" : " 🔒");
        ItemStack icon = Items.icon(open ? egg.icon() : Material.GRAY_DYE, name, lore, selected);
        plugin.models().apply(icon, open ? plugin.models().egg(egg.id()) : plugin.models().eggLocked(egg.id()));
        icon.setAmount(Math.min(64, egg.index() + 1));
        return icon;
    }

    private ItemStack ui(ItemStack item, String name) {
        return plugin.models().ui(item, name);
    }
}
