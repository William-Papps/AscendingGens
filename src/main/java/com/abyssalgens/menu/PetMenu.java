package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.ForgeLevel;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * /pets - every pet you own (strongest first, 36 per page), your 8 pet slots, equip best, forge all, delete pets (20A).
 * Left-click a pet to equip a copy, right-click to unequip one, shift-click to forge 5 into the next level.
 */
public final class PetMenu extends Menu {

    private static final int PER_PAGE = 36;
    private static final int SLOT_ROW = 37; // slots 37..44 are the 8 pet slot cells
    private static final int SLOT_CELLS = 8;

    private int page;
    /** 0 = slots 1-8, 1 = slots 9-14 (only with more than 8 slots). */
    private int slotPage;

    public PetMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, plugin.models().gui().title("pets", "Your Pets"), Text.parse("Your Pets"));
    }

    @Override
    protected void draw() {
        if (plugin.tutorial() != null) plugin.tutorial().trigger(viewer, "pets"); // 16C
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();

        List<String> owned = pets.sortedOwned(data);
        int pages = Math.max(1, (owned.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= owned.size()) break;
            String key = owned.get(index);
            set(i, petIcon(data, key), e -> petClick(e, key));
        }
        if (owned.isEmpty()) {
            set(22, ui(Items.icon(Material.SNIFFER_EGG, "<gray><bold>No pets yet", List.of(
                    "<gray>Hatch eggs at the <#5EE6B0>Pet Egg <gray>at the <white>/lake",
                    "<gray>with <#C77DFF>◉ Spirit Pearls <gray>from fishing.")), "pets"));
        }

        // ---- the pet slots: 8 cells, a second page (slots 9-14) once a rank gives more than 8 ----
        int slots = pets.slots(data);
        List<String> equipped = data.equippedPets();
        // once the first 8 cells are all open, a second page shows slots 9-14 (rank slots)
        boolean twoPages = slots >= SLOT_CELLS;
        if (!twoPages) slotPage = 0;
        List<String> slotLore = new ArrayList<>();
        slotLore.add("<gray>Using: <white>" + Math.min(equipped.size(), slots) + "<dark_gray>/" + slots);
        slotLore.add("<gray>Pet multi: " + pets.multiText(pets.multi(data)));
        slotLore.add("");
        slotLore.add("<gray>Get more slots in the <white>/store<gray>.");
        if (twoPages) {
            String first = "1-" + SLOT_CELLS, second = (SLOT_CELLS + 1) + "-" + PetManager.MAX_SLOTS;
            slotLore.add("");
            slotLore.add("<yellow>Click <gray>for slots " + (slotPage == 0 ? second : first));
        }
        ItemStack slotLabel = ui(Items.icon(Material.NAME_TAG, "<#5EE6B0><bold>Pet Slots", slotLore), "slots");
        if (twoPages) set(36, slotLabel, e -> { slotPage = 1 - slotPage; click(); redraw(); });
        else set(36, slotLabel);
        int firstSlot = slotPage * SLOT_CELLS;
        for (int s = firstSlot; s < Math.min(PetManager.MAX_SLOTS, firstSlot + SLOT_CELLS); s++) {
            int slot = SLOT_ROW + s - firstSlot;
            if (s < slots) {
                if (s < equipped.size()) {
                    String key = equipped.get(s);
                    ItemStack icon = icon(key, List.of(
                            "<gray>Multi: " + pets.multiText(pets.value(key)),
                            "",
                            "<yellow>Click <gray>to unequip"), false);
                    set(slot, icon, e -> {
                        data.unequipPet(key);
                        changed();
                    });
                } else {
                    set(slot, ui(Items.icon(Material.LIME_STAINED_GLASS_PANE, "<green>Empty Slot", List.of(
                            "<gray>Click a pet above to equip it.")), "slot_empty"));
                }
            } else if (s >= PetManager.BUY_SLOTS || (s == slots && pets.nextSlotPrice(data) < 0)) {
                // past the 8 you can buy: only a rank opens these
                set(slot, ui(Items.icon(Material.PURPLE_STAINED_GLASS_PANE, "<red>🔒 Rank Slot", List.of(
                        "<gray>Ranks give extra pet slots.",
                        "",
                        "<yellow>Click <gray>to see the ranks")), "slot_locked"), e -> {
                    click();
                    new StoreMenu(plugin, viewer, StoreMenu.Tab.RANKS).open();
                });
            } else if (s == slots) {
                int price = pets.nextSlotPrice(data);
                set(slot, ui(Items.icon(Material.ORANGE_STAINED_GLASS_PANE, "<gold><bold>Buy Slot " + (s + 1), List.of(
                        "<gray>Cost: <#FFD54F>✦ " + Format.full(price) + " Celestial Jade",
                        "",
                        "<yellow>Click <gray>to open the store")), "slot_buy"), e -> {
                    click();
                    new StoreMenu(plugin, viewer, StoreMenu.Tab.GAMEPASSES).open();
                });
            } else {
                set(slot, ui(Items.icon(Material.GRAY_STAINED_GLASS_PANE, "<red>🔒 Slot " + (s + 1), List.of(
                        "<gray>Buy the slot before this one first.")), "slot_locked"));
            }
        }

        // ---- controls ----
        if (page > 0) set(45, ui(Items.icon(Material.ARROW, "<white>Previous Page", List.of()), "prev"), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(53, ui(Items.icon(Material.ARROW, "<white>Next Page", List.of()), "next"), e -> { page++; click(); redraw(); });
        set(46, ui(Items.icon(Material.DIAMOND, "<green><bold>Equip Best", List.of(
                "<gray>Fills your slots with your strongest pets.", "", "<yellow>Click <gray>to equip")), "equip_best"), e -> {
            pets.equipBest(data);
            viewer.playSound(viewer.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 0.7f, 1.2f);
            changed();
        });
        set(47, ui(Items.icon(Material.BARRIER, "<white><bold>Unequip All", List.of("<yellow>Click <gray>to unequip every pet")), "unequip_all"), e -> {
            data.unequipAllPets();
            changed();
        });
        set(48, ui(Items.icon(Material.ANVIL, "<gold><bold>Forge All", forgeLore(), false), "forge"), e -> {
            int forged = pets.forgeAll(data);
            if (forged == 0) {
                deny();
                Text.send(plugin, viewer, "<red>You need <n> of the same pet to forge.", Text.ph("n", pets.forgeCost()));
                return;
            }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.3f);
            Text.send(plugin, viewer, "<gold>Forged <n> times<gray> and equipped your best pets.", Text.ph("n", forged));
            changed();
        });
        set(49, ui(Items.icon(Material.NETHER_STAR, "<#5EE6B0><bold>Pet Multi: x" + Format.compact(pets.multi(data)), List.of(
                "<gray>Multiplies your <#4FC3F7>Qi <gray>and <#3DDC84>Spirit Stones<gray>.",
                "",
                "<gray>Pet Power: <white>+" + Format.compact((pets.powerFactor(data) - 1) * 100) + "%",
                "<gray>Storage: <white>" + data.totalPets() + "<dark_gray>/" + pets.maxPets(data)
                        + (data.totalPets() >= pets.maxPets(data) ? " <red>(full)" : ""))), "multi"));
        set(50, ui(Items.icon(Material.BLAZE_POWDER, "<#FFD54F><bold>Pet Upgrades", List.of(
                "<gray>Stronger pets and lucky hatches,", "<gray>for <#C77DFF>◉ Spirit Pearls<gray>.", "", "<yellow>Click <gray>to open")), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, true).open();
        });
        boolean shown = !data.hidePets();
        set(51, ui(Items.icon(shown ? Material.ENDER_PEARL : Material.ENDER_EYE, "<white><bold>Show My Pets: " + (shown ? "<green>On" : "<red>Off"),
                List.of("<gray>Your best equipped pets follow you.", "", "<yellow>Click <gray>to turn " + (shown ? "off" : "on"))),
                shown ? "show_on" : "show_off"), e -> {
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.PETS, data.hidePets());
            click();
            redraw();
        });
        set(52, ui(Items.icon(Material.LAVA_BUCKET, "<red><bold>Delete Pets", List.of(
                "<gray>Pick pets to delete. Equipped ones are",
                "<gray>kept, and you confirm first.", "", "<yellow>Click <gray>to open")), "delete"), e -> {
            click();
            new PetDeleteMenu(plugin, viewer).open();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private List<String> forgeLore() {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Turns every " + plugin.pets().forgeCost() + " copies of a pet");
        lore.add("<gray>into 1 of the next level:");
        for (ForgeLevel f : plugin.pets().levels()) {
            lore.add(" " + f.styled(f.name()) + " <dark_gray>- <white>x" + Format.compact(f.multiplier()));
        }
        return lore;
    }

    private ItemStack petIcon(PlayerData data, String key) {
        PetManager pets = plugin.pets();
        int count = data.petCount(key);
        int equipped = data.equippedCount(key);
        int lvl = PetManager.levelOf(key);
        List<String> lore = new ArrayList<>();
        Pet pet = pets.pet(PetManager.petId(key));
        if (pet != null) {
            lore.add(pet.rarity().tag());
            lore.add("");
        }
        lore.add("<gray>Multi: " + pets.multiText(pets.value(key)));
        lore.add("<gray>Owned: <white>" + count + (equipped > 0 ? " <green>(" + equipped + " equipped)" : ""));
        lore.add("");
        if (equipped < count) lore.add("<yellow>Left-click <gray>to equip");
        if (equipped > 0) lore.add("<yellow>Right-click <gray>to unequip");
        if (lvl < pets.levels().size() - 1) {
            ForgeLevel next = pets.level(lvl + 1);
            lore.add(count >= pets.forgeCost() ? "<yellow>Shift-click <gray>to forge " + pets.forgeCost() + " into 1 " + next.styled(next.name())
                    : "<dark_gray>" + count + "/" + pets.forgeCost() + " to forge " + next.name());
        } else {
            lore.add("<gold>✔ Max forge level");
        }
        ItemStack item = icon(key, lore, equipped > 0);
        item.setAmount(Math.max(1, Math.min(64, count)));
        return item;
    }

    private ItemStack icon(String key, List<String> lore, boolean equipped) {
        Pet pet = plugin.pets().pet(PetManager.petId(key));
        Material m = pet == null ? Material.BARRIER : pet.icon();
        return plugin.models().apply(Items.icon(m, plugin.pets().display(key), lore, equipped),
                pet == null ? null : plugin.models().petIcon(pet.id(), equipped ? "on" : null));
    }

    private ItemStack ui(ItemStack item, String name) {
        return plugin.models().ui(item, name);
    }

    private void petClick(InventoryClickEvent e, String key) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();
        if (e.isShiftClick()) {
            String next = pets.forge(data, key);
            if (next == null) {
                deny();
                Text.send(plugin, viewer, "<red>You need <n> of this pet to forge it (or it's already max level).",
                        Text.ph("n", pets.forgeCost()));
                return;
            }
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.3f);
            viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>Forged a " + pets.display(next) + "<gray>!"));
            changed();
        } else if (e.isRightClick()) {
            if (data.equippedCount(key) == 0) {
                deny();
                return;
            }
            data.unequipPet(key);
            changed();
        } else {
            if (data.equippedCount(key) >= data.petCount(key)) {
                deny();
                return;
            }
            if (data.equippedPets().size() >= pets.slots(data)) {
                deny();
                Text.send(plugin, viewer, "<red>All your pet slots are full. Unequip one or buy another slot.");
                return;
            }
            data.equipPet(key);
            changed();
        }
    }

    private void changed() {
        click();
        plugin.followers().refresh(viewer);
        redraw();
    }
}
