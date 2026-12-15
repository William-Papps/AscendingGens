package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.pet.PetRarity;
import com.abyssalgens.util.ChatPrompt;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 20A: Delete Pets (from /pets). Mark pets, then confirm:
 *  - one by one: left-click marks 1 more copy, right-click unmarks 1, shift-click marks / unmarks every copy;
 *  - by rarity: the 7 rarity buttons mark every spare pet of that rarity (click again to unmark);
 *  - below a multi: type a multi in chat and every spare pet weaker than it is marked.
 * Equipped copies can never be marked. Bulk marks skip forged (Golden+) pets unless "Forged pets" is on.
 */
public final class PetDeleteMenu extends Menu {

    private static final int PER_PAGE = 36;
    private static final int[] RARITY_SLOTS = {36, 37, 38, 39, 40, 41, 42};
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    /** pet key -> copies marked for deleting. */
    private final Map<String, Integer> marked = new LinkedHashMap<>();
    private boolean includeForged;
    private int page;

    public PetDeleteMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FF5252:#FF8A65><bold>Delete Pets"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();
        clean(data);

        // weakest first: those are the ones you usually want gone
        List<String> owned = new ArrayList<>(data.pets().keySet());
        owned.sort(Comparator.comparingDouble(pets::value).thenComparing(k -> k));
        int pages = Math.max(1, (owned.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE; i++) {
            int index = page * PER_PAGE + i;
            if (index >= owned.size()) break;
            String key = owned.get(index);
            set(i, petIcon(data, key), e -> petClick(e, data, key));
        }
        if (owned.isEmpty()) {
            set(13, ui(plugin, Items.icon(Material.SNIFFER_EGG, "<gray><bold>No pets", List.of("<gray>You don't have any pets to delete.")), "pets"));
        }

        // ---- bulk: by rarity ----
        for (int i = 0; i < RARITY_SLOTS.length; i++) {
            PetRarity r = PetRarity.values()[i];
            set(RARITY_SLOTS[i], rarityButton(data, r), e -> {
                click();
                List<String> keys = bulkKeys(data, k -> pets.rarity(k) == r);
                boolean all = !keys.isEmpty() && keys.stream().allMatch(k -> marked.getOrDefault(k, 0) >= pets.spare(data, k));
                for (String k : keys) {
                    if (all) marked.remove(k);
                    else marked.put(k, pets.spare(data, k));
                }
                redraw();
            });
        }
        // ---- bulk: below a multi ----
        set(43, ui(plugin, Items.icon(Material.COMPARATOR, "<#FFD54F><bold>Below a Multi...", List.of(
                LINE,
                "<gray>Type a multi in chat, like <white>25<gray>,",
                "<gray><white>2.5<gray> or <white>1.5k<gray>. Every spare pet with",
                "<gray>a lower multi gets marked.",
                "",
                "<gray>Forged pets: " + (includeForged ? "<green>included" : "<red>skipped"),
                LINE,
                "<yellow>➜ Click, then type the multi"), false), "below_multi"), e -> askMulti());
        set(44, ui(plugin, Items.icon(includeForged ? Material.GOLD_BLOCK : Material.GOLD_NUGGET,
                includeForged ? "<gold><bold>Forged Pets: INCLUDED" : "<gray><bold>Forged Pets: SKIPPED", List.of(
                        LINE,
                        "<gray>Do the rarity and multi buttons",
                        "<gray>also mark Golden, Rainbow, Void",
                        "<gray>and Celestial pets?",
                        "",
                        "<gray>Picking pets one by one always works.",
                        LINE,
                        "<yellow>➜ Click to " + (includeForged ? "skip" : "include") + " them"), includeForged), includeForged ? "forged_on" : "forged_off"), e -> {
            click();
            includeForged = !includeForged;
            redraw();
        });

        // ---- bottom row ----
        if (page > 0) set(45, ui(plugin, Items.icon(Material.ARROW, "<white>Previous Page", List.of()), "prev"), e -> { page--; click(); redraw(); });
        if (page < pages - 1) set(53, ui(plugin, Items.icon(Material.ARROW, "<white>Next Page", List.of()), "next"), e -> { page++; click(); redraw(); });
        set(46, ui(plugin, Items.icon(Material.OAK_DOOR, "<white>Back to /pets", List.of()), "back"), e -> {
            click();
            new PetMenu(plugin, viewer).open();
        });
        set(47, ui(plugin, Items.icon(Material.KNOWLEDGE_BOOK, "<#FFD54F><bold>How to delete", List.of(
                LINE,
                "<white>Pick pets: <gray>click a pet above",
                "<gray> Left-click: mark <white>1 <gray>more copy",
                "<gray> Right-click: unmark <white>1 <gray>copy",
                "<gray> Shift-click: mark / unmark <white>all <gray>copies",
                "<white>Bulk: <gray>a rarity button marks every",
                "<gray> spare pet of that rarity. Or use",
                "<gray> <white>Below a Multi <gray>and type a number.",
                "",
                "<gray>Equipped pets are never deleted.",
                "<gray>Nothing goes until you <red>confirm<gray>.",
                LINE), false), "howto"));
        int count = total();
        set(49, ui(plugin, Items.icon(count > 0 ? Material.LAVA_BUCKET : Material.BUCKET,
                count > 0 ? "<red><bold>Delete " + count + " Pet" + (count == 1 ? "" : "s") : "<gray><bold>Nothing marked", List.of(
                        LINE,
                        count > 0 ? "<gray>Marked: <white>" + count + " <gray>pet" + (count == 1 ? "" : "s") : "<gray>Mark pets above first.",
                        count > 0 ? "<gray>Their multi together: <white>+" + Format.compact(markedBonus()) : "",
                        LINE,
                        count > 0 ? "<yellow>➜ Click to check and confirm" : "<dark_gray>Nothing to delete yet"), count > 0), count > 0 ? "delete" : "delete_off"), e -> {
            if (total() <= 0) {
                deny();
                return;
            }
            click();
            new Confirm(plugin, viewer, this).open();
        });
        set(51, ui(plugin, Items.icon(Material.MILK_BUCKET, "<white><bold>Clear Marks", List.of("<gray>Unmark every pet.")), "clear"), e -> {
            click();
            marked.clear();
            redraw();
        });
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    // ------------------------------------------------------------------ items

    private ItemStack petIcon(PlayerData data, String key) {
        PetManager pets = plugin.pets();
        Pet pet = pets.pet(PetManager.petId(key));
        int count = data.petCount(key), equipped = data.equippedCount(key), spare = pets.spare(data, key);
        int mark = Math.min(marked.getOrDefault(key, 0), spare);
        List<String> lore = new ArrayList<>();
        lore.add(pets.rarity(key).tag());
        lore.add("<gray>Multi: " + pets.multiText(pets.value(key)));
        lore.add("<gray>Owned: <white>" + count + (equipped > 0 ? " <green>(" + equipped + " equipped - kept)" : ""));
        lore.add("");
        if (mark > 0) lore.add("<red><bold>✖ Marked: " + mark + "<dark_gray>/" + spare);
        if (spare <= 0) {
            lore.add("<green>All copies are equipped, so they");
            lore.add("<green>can't be deleted.");
        } else {
            lore.add("<yellow>Left-click <gray>mark 1  <yellow>Right-click <gray>unmark 1");
            lore.add("<yellow>Shift-click <gray>mark / unmark all " + spare);
        }
        String name = (mark > 0 ? "<red>✖ </red>" : "") + pets.display(key);
        Material m = pet == null ? Material.BARRIER : pet.icon();
        ItemStack item = Items.icon(m, name, lore, mark > 0);
        if (pet != null) plugin.models().apply(item, plugin.models().petIcon(pet.id(), mark > 0 ? "x" : null));
        item.setAmount(Math.max(1, Math.min(64, mark > 0 ? mark : count)));
        return item;
    }

    private ItemStack rarityButton(PlayerData data, PetRarity r) {
        PetManager pets = plugin.pets();
        List<String> keys = bulkKeys(data, k -> pets.rarity(k) == r);
        int spare = 0, markedHere = 0;
        for (String k : keys) {
            spare += pets.spare(data, k);
            markedHere += Math.min(marked.getOrDefault(k, 0), pets.spare(data, k));
        }
        boolean all = spare > 0 && markedHere >= spare;
        ItemStack item = Items.icon(r.pane, r.styled("<bold>All " + r.title + (r == PetRarity.HUGE ? " Pets" : "s")), List.of(
                LINE,
                "<gray>Spare " + r.title + " pets: <white>" + spare,
                "<gray>Marked: <white>" + markedHere,
                "<dark_gray>" + (includeForged ? "Forged ones included." : "Forged (Golden+) ones skipped."),
                LINE,
                spare <= 0 ? "<dark_gray>None to mark" : all ? "<yellow>➜ Click to unmark them" : "<yellow>➜ Click to mark them all"), all);
        item.setAmount(Math.max(1, Math.min(64, spare)));
        return ui(plugin, item, "rarity_" + r.name().toLowerCase(java.util.Locale.ROOT));
    }

    private static ItemStack ui(AbyssalGens plugin, ItemStack item, String name) {
        return plugin.models().ui(item, name);
    }

    // ------------------------------------------------------------------ actions

    private void petClick(InventoryClickEvent e, PlayerData data, String key) {
        int spare = plugin.pets().spare(data, key);
        int now = Math.min(marked.getOrDefault(key, 0), spare);
        int next;
        if (e.isShiftClick()) next = now >= spare ? 0 : spare;
        else if (e.isRightClick()) next = now - 1;
        else next = now + 1;
        next = Math.max(0, Math.min(spare, next));
        if (next == now) {
            deny();
            if (spare <= 0) viewer.sendActionBar(Text.parse("<red>Every copy of this pet is equipped. Unequip it in /pets first."));
            return;
        }
        if (next == 0) marked.remove(key); else marked.put(key, next);
        click();
        redraw();
    }

    private void askMulti() {
        ChatPrompt.ask(plugin, viewer, "<#FFD54F>Type a multi. <gray>Every spare pet <white>below <gray>it gets marked to delete "
                + "<dark_gray>(e.g. 25, 2.5 or 1.5k)<gray>.", text -> {
            Double limit = Format.parse(text.trim().replaceFirst("^[xX]\\s*", ""));
            PlayerData data = plugin.data().get(viewer.getUniqueId());
            if (limit == null || data == null) {
                Text.send(plugin, viewer, "<red>That's not a number. <gray>Try again with a multi like 25.");
                open();
                return;
            }
            int n = 0;
            for (String k : bulkKeys(data, k -> plugin.pets().value(k) < limit)) {
                int spare = plugin.pets().spare(data, k);
                n += spare - Math.min(marked.getOrDefault(k, 0), spare);
                marked.put(k, spare);
            }
            Text.send(plugin, viewer, "<gray>Marked <white>" + n + " <gray>more pet" + (n == 1 ? "" : "s") + " below <white>x"
                    + Format.compact(limit) + "<gray>. Check them and press <red>Delete<gray>.");
            open();
        }, this::open);
    }

    /** Owned pets with spare copies that bulk buttons may mark (forged ones only when included). */
    private List<String> bulkKeys(PlayerData data, java.util.function.Predicate<String> test) {
        List<String> out = new ArrayList<>();
        for (String k : data.pets().keySet()) {
            if (!includeForged && PetManager.levelOf(k) > 0) continue;
            if (plugin.pets().spare(data, k) <= 0) continue;
            if (test.test(k)) out.add(k);
        }
        return out;
    }

    /** Drops marks for pets that are gone or have become equipped. */
    private void clean(PlayerData data) {
        marked.entrySet().removeIf(e -> {
            int spare = plugin.pets().spare(data, e.getKey());
            if (spare <= 0) return true;
            if (e.getValue() > spare) e.setValue(spare);
            return false;
        });
    }

    private int total() {
        int n = 0;
        for (int v : marked.values()) n += v;
        return n;
    }

    /** The multi bonus the marked pets add up to (each pet adds multi - 1). */
    private double markedBonus() {
        double b = 0;
        for (Map.Entry<String, Integer> e : marked.entrySet()) b += (plugin.pets().value(e.getKey()) - 1) * e.getValue();
        return b;
    }

    private void doDelete() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        clean(data);
        int n = plugin.pets().delete(data, marked);
        marked.clear();
        plugin.followers().refresh(viewer);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_LAVA_EXTINGUISH, 0.7f, 1.1f);
        Text.send(plugin, viewer, "<gray>Deleted <red>" + n + " <gray>pet" + (n == 1 ? "" : "s") + ". You have <white>"
                + data.totalPets() + "<dark_gray>/" + plugin.pets().maxPets(data) + " <gray>pets now.");
        page = 0;
        open();
    }

    // ------------------------------------------------------------------ the "are you sure?" screen

    private static final class Confirm extends Menu {
        private final PetDeleteMenu back;

        Confirm(AbyssalGens plugin, Player viewer, PetDeleteMenu back) {
            super(plugin, viewer, 3, Text.parse("<red><bold>Delete " + back.total() + " pets?"));
            this.back = back;
        }

        @Override
        protected void draw() {
            PlayerData data = plugin.data().get(viewer.getUniqueId());
            if (data == null) return;
            back.clean(data);
            PetManager pets = plugin.pets();
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            // count per rarity, then the biggest pets marked
            Map<PetRarity, Integer> byRarity = new java.util.EnumMap<>(PetRarity.class);
            for (Map.Entry<String, Integer> e : back.marked.entrySet()) byRarity.merge(pets.rarity(e.getKey()), e.getValue(), Integer::sum);
            for (Map.Entry<PetRarity, Integer> e : byRarity.entrySet()) {
                lore.add(" " + e.getKey().styled(e.getKey().title) + " <dark_gray>x<white>" + e.getValue());
            }
            List<String> keys = new ArrayList<>(back.marked.keySet());
            keys.sort(Comparator.comparingDouble(pets::value).reversed());
            lore.add("");
            lore.add("<gray>Strongest ones marked:");
            for (int i = 0; i < keys.size() && i < 5; i++) {
                lore.add(" " + pets.display(keys.get(i)) + " <dark_gray>x" + back.marked.get(keys.get(i))
                        + " <gray>(x" + Format.compact(pets.value(keys.get(i))) + ")");
            }
            if (keys.size() > 5) lore.add("<dark_gray> ... and " + (keys.size() - 5) + " more kinds");
            lore.add(LINE);
            lore.add("<red>This can't be undone!");
            set(13, ui(plugin, Items.icon(Material.LAVA_BUCKET, "<red><bold>Delete " + back.total() + " pets", lore, true), "delete"));
            set(11, ui(plugin, Items.icon(Material.LIME_CONCRETE, "<green><bold>✔ Yes, delete them", List.of(
                    "<gray>Deletes " + back.total() + " pets for good."), false), "confirm"), e -> back.doDelete());
            set(15, ui(plugin, Items.icon(Material.RED_CONCRETE, "<red><bold>✖ No, go back", List.of(
                    "<gray>Nothing is deleted."), false), "cancel"), e -> {
                click();
                back.open();
            });
            fill(Material.BLACK_STAINED_GLASS_PANE);
        }
    }
}
