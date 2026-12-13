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
        super(plugin, viewer, 6, plugin.models().gui().title("pets", "Your Pets"), Text.parse("<gradient:#7DF0C4:#B388FF><bold>Your Pets"));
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
        int free = pets.freeSlots();
        int rankSlots = pets.rankSlots(data);
        // once the first 8 cells are all open, a second page shows slots 9-14 (rank slots)
        boolean twoPages = slots >= SLOT_CELLS;
        if (!twoPages) slotPage = 0;
        List<String> slotLore = new ArrayList<>();
        slotLore.add("<gray>Using <white>" + Math.min(equipped.size(), slots) + "<dark_gray>/" + slots);
        if (rankSlots > 0) slotLore.add("<gray>Your rank adds <white>+" + rankSlots + " <gray>slots.");
        slotLore.add("");
        slotLore.add("<gray>" + free + " slots are free. Buy more");
        slotLore.add("<gray>(up to " + PetManager.BUY_SLOTS + ") in the <gold>/store <gray>with <#FFD54F>Celestial Jade<gray>.");
        slotLore.add("<gray>Ranks add up to <white>+" + (PetManager.MAX_SLOTS - PetManager.BUY_SLOTS) + " <gray>more.");
        if (twoPages) {
            slotLore.add("");
            String first = "1-" + SLOT_CELLS, second = (SLOT_CELLS + 1) + "-" + PetManager.MAX_SLOTS;
            slotLore.add("<gray>Showing slots <white>" + (slotPage == 0 ? first : second));
            slotLore.add("<yellow>➜ Click for slots " + (slotPage == 0 ? second : first));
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
                            "<yellow>Click to unequip"), true);
                    set(slot, icon, e -> {
                        data.unequipPet(key);
                        changed();
                    });
                } else {
                    set(slot, ui(Items.icon(Material.LIME_STAINED_GLASS_PANE, "<green>Empty Slot", List.of(
                            "<gray>Left-click a pet above to equip it.")), "slot_empty"));
                }
            } else if (s >= PetManager.BUY_SLOTS || (s == slots && pets.nextSlotPrice(data) < 0)) {
                // past the 8 you can buy: only a rank opens these
                set(slot, ui(Items.icon(Material.PURPLE_STAINED_GLASS_PANE, "<light_purple>🔒 Rank Slot " + (s + 1), List.of(
                        "<gray>Store ranks give extra pet slots",
                        "<gray>(Disciple +2 ... Emperor +6).",
                        "",
                        "<yellow>Click to see the ranks")), "slot_locked"), e -> {
                    click();
                    new StoreMenu(plugin, viewer, StoreMenu.Tab.RANKS).open();
                });
            } else if (s == slots) {
                int price = pets.nextSlotPrice(data);
                set(slot, ui(Items.icon(Material.ORANGE_STAINED_GLASS_PANE, "<gold><bold>🔒 Slot " + (s + 1), List.of(
                        "<gray>Buy it in the <gold>/store <gray>(Gamepasses tab)",
                        "<gray>for <#FFD54F>⛃ " + Format.full(price) + " Celestial Jade<gray>.",
                        "",
                        "<yellow>Click to open the store")), "slot_buy"), e -> {
                    click();
                    new StoreMenu(plugin, viewer, StoreMenu.Tab.GAMEPASSES).open();
                });
            } else {
                set(slot, ui(Items.icon(Material.GRAY_STAINED_GLASS_PANE, "<dark_gray>🔒 Slot " + (s + 1), List.of(
                        "<gray>Buy the slots before this one",
                        "<gray>first, in the <gold>/store<gray>.")), "slot_locked"));
            }
        }

        // ---- controls ----
        if (page > 0) set(45, ui(Items.icon(Material.ARROW, "<white>Previous Page", List.of()), "prev"), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(53, ui(Items.icon(Material.ARROW, "<white>Next Page", List.of()), "next"), e -> { page++; click(); redraw(); });
        set(46, ui(Items.icon(data.hidePets() ? Material.ENDER_EYE : Material.ENDER_PEARL,
                data.hidePets() ? "<red><bold>Show My Pets: OFF" : "<green><bold>Show My Pets: ON",
                List.of("<gray>Your best equipped pets follow you.", "<gray>Hide other players' pets in <white>/toggles<gray>.",
                        "", "<yellow>➜ Click to turn " + (data.hidePets() ? "on" : "off"))), data.hidePets() ? "show_off" : "show_on"), e -> {
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.PETS, data.hidePets());
            click();
            redraw();
        });
        set(50, ui(Items.icon(Material.LAVA_BUCKET, "<red><bold>Delete Pets", List.of(
                "<gray>Get rid of pets you don't need:",
                "<gray> • pick pets one by one",
                "<gray> • all of a rarity (all Commons ...)",
                "<gray> • every pet below a multi you type",
                "",
                "<gray>Equipped pets are always kept.",
                "<gray>You confirm before anything is deleted.",
                "", "<yellow>➜ Click to open")), "delete"), e -> {
            click();
            new PetDeleteMenu(plugin, viewer).open();
        });
        set(47, ui(Items.icon(Material.DIAMOND, "<aqua><bold>Equip Best", List.of(
                "<gray>Fills your slots with your", "<gray>strongest pets."), false), "equip_best"), e -> {
            pets.equipBest(data);
            viewer.playSound(viewer.getLocation(), Sound.ITEM_ARMOR_EQUIP_DIAMOND, 0.7f, 1.2f);
            changed();
        });
        set(48, ui(Items.icon(Material.BLAZE_POWDER, "<gold><bold>Pet Upgrades", List.of(
                "<gray>Pet Power and Golden / Rainbow /",
                "<gray>Void hatch chances, for <#C77DFF>◉ Spirit Pearls<gray>.",
                "", "<yellow>➜ Click to open"), true), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, true).open();
        });
        double multi = pets.multi(data);
        set(49, ui(Items.icon(Material.NETHER_STAR, "<gradient:#7DF0C4:#B388FF><bold>Pet Multi x" + Format.compact(multi), List.of(
                "<gray>Boosts <#4FC3F7>Qi <gray>and <#3DDC84>Spirit Stones<gray>.",
                "<gray>Equipped pets add together, then",
                "<gray>multiply with all your other multis.",
                "<gray>Pet Power: <white>+" + Format.compact((pets.powerFactor(data) - 1) * 100) + "%",
                "",
                "<gray>Pet Storage: <white>" + data.totalPets() + "<dark_gray>/" + pets.maxPets(data)
                        + (data.totalPets() >= pets.maxPets(data) ? " <red>(full)" : ""),
                "<dark_gray>Ranks store more pets (/store).",
                "",
                "<dark_gray>Left-click: equip  •  Right-click: unequip",
                "<dark_gray>Shift-click: forge " + pets.forgeCost() + " into 1"), true), "multi"));
        set(51, ui(Items.icon(Material.ANVIL, "<gold><bold>Forge All", forgeLore(), false), "forge"), e -> {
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
        set(52, ui(Items.icon(Material.BARRIER, "<red>Unequip All", List.of()), "unequip_all"), e -> {
            data.unequipAllPets();
            changed();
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
            var egg = pets.egg(pet.eggId());
            if (egg != null) lore.add("<dark_gray>From the " + egg.name());
        }
        lore.add("<gray>Multi: " + pets.multiText(pets.value(key)));
        lore.add("<gray>Owned: <white>" + count + (equipped > 0 ? " <green>(" + equipped + " equipped)" : ""));
        lore.add("");
        if (equipped < count) lore.add("<yellow>Left-click <gray>to equip");
        if (equipped > 0) lore.add("<yellow>Right-click <gray>to unequip");
        if (lvl < pets.levels().size() - 1) {
            ForgeLevel next = pets.level(lvl + 1);
            lore.add((count >= pets.forgeCost() ? "<gold>" : "<dark_gray>") + "Shift-click <gray>to forge " + pets.forgeCost()
                    + " → 1 " + next.styled(next.name()) + " <dark_gray>(" + count + "/" + pets.forgeCost() + ")");
        } else {
            lore.add("<light_purple>Max forge level!");
        }
        ItemStack item = icon(key, lore, equipped > 0);
        item.setAmount(Math.max(1, Math.min(64, count)));
        return item;
    }

    private ItemStack icon(String key, List<String> lore, boolean glow) {
        Pet pet = plugin.pets().pet(PetManager.petId(key));
        Material m = pet == null ? Material.BARRIER : pet.icon();
        return plugin.models().apply(Items.icon(m, plugin.pets().display(key), lore, glow || (pet != null && pet.huge())),
                pet == null ? null : plugin.models().petIcon(pet.id()));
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
