package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.pet.PetDefs.Egg;
import com.abyssalgens.pet.PetDefs.ForgeLevel;
import com.abyssalgens.pet.PetDefs.Pet;
import com.abyssalgens.pet.PetManager;
import com.abyssalgens.pet.PetRarity;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The pet shop: opened by clicking the Pet Egg at the lake. Top: the egg, with arrows to the one before and after.
 * Middle: its 7 pets with their boost and chance (??? until found; click one to auto-delete it). Below: Hatch x1 / x3 /
 * x9 (9x = gamepass or 2nd-best rank and up). Bottom row: every egg, your pets, upgrades and the hatching switches.
 */
public final class EggMenu extends Menu {

    private static final int[] PET_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] HATCH = {1, 3, 9};
    private static final int[] HATCH_SLOTS = {21, 22, 23};
    /** only stops double-clicks now (was 1 second) */
    private static final long HATCH_COOLDOWN_MS = 50;
    /** players with Auto Hatch running, and its task */
    private static final Map<java.util.UUID, org.bukkit.scheduler.BukkitTask> AUTO = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<java.util.UUID, Long> LAST_HATCH = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String PEARL = "<#C77DFF>◉ ";

    private final Egg egg;

    public EggMenu(AbyssalGens plugin, Player viewer, Egg egg) {
        super(plugin, viewer, 5, Text.parse(egg.tag() + egg.name()));
        this.egg = egg;
    }

    @Override
    protected void draw() {
        if (plugin.tutorial() != null) plugin.tutorial().trigger(viewer, "egg"); // 16C
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        PetManager pets = plugin.pets();
        boolean open = pets.canOpen(data, egg);
        double pearls = data.get(Currency.PEARLS);

        // ---- the egg, and the ones before and after it ----
        List<String> info = new ArrayList<>();
        info.add("<gray>Each hatch gives 1 random pet from below.");
        info.add("");
        info.add("<gray>Price: " + PEARL + Format.compact(egg.price()));
        info.add("<gray>You have: " + PEARL + Format.compact(pearls));
        info.add("<gray>Pets found: <white>" + found(data) + "<dark_gray>/" + egg.pets().size());
        if (!open) {
            info.add("");
            info.add("<red>🔒 Unlocks at Prestige " + Format.full(egg.prestige()));
            info.add("<gray>You are at Prestige <white>" + Format.full(data.prestige()));
        }
        set(4, open ? eggIcon(egg, egg.tag() + "<bold>" + egg.name(), info, false)
                : lockedEggIcon(egg, egg.tag() + "<bold>" + egg.name(), info));
        List<Egg> eggs = pets.eggs();
        if (egg.index() > 0) set(3, flip(data, eggs.get(egg.index() - 1), "prev"), e -> switchTo(data, eggs.get(egg.index() - 1)));
        if (egg.index() < eggs.size() - 1) set(5, flip(data, eggs.get(egg.index() + 1), "next"), e -> switchTo(data, eggs.get(egg.index() + 1)));

        // ---- the 7 pets ----
        double total = egg.totalChance();
        List<Pet> list = egg.pets();
        for (int i = 0; i < list.size() && i < PET_SLOTS.length; i++) {
            Pet pet = list.get(i);
            double chance = total <= 0 ? 0 : pet.chance() / total * 100;
            set(PET_SLOTS[i], petIcon(data, pet, chance), e -> {
                boolean on = data.toggleAutoDelete(pet.id());
                click();
                viewer.sendActionBar(Text.parse(on ? "<red>Auto-delete ON <gray>for " + pet.rarity().styled(data.discovered(pet.id()) ? pet.name() : "???")
                        : "<green>Auto-delete OFF <gray>for " + pet.rarity().styled(data.discovered(pet.id()) ? pet.name() : "???")));
                redraw();
            });
        }

        // ---- hatch buttons ----
        for (int i = 0; i < HATCH.length; i++) {
            int n = HATCH[i];
            set(HATCH_SLOTS[i], hatchButton(data, n, open), e -> hatch(n));
        }

        // ---- bottom row ----
        set(36, ui(Items.icon(Material.SPYGLASS, "<white><bold>All Eggs", List.of(
                "<gray>See all <white>" + eggs.size() + " <gray>eggs and pick one.", "", "<yellow>Click <gray>to open")), "selector"), e -> {
            click();
            new EggSelectMenu(plugin, viewer).open();
        });
        int slots = pets.slots(data);
        set(38, ui(Items.icon(Material.BONE, "<#5EE6B0><bold>Your Pets", List.of(
                "<gray>Pet multi: " + pets.multiText(pets.multi(data)),
                "<gray>Equipped: <white>" + Math.min(slots, data.equippedPets().size()) + "<dark_gray>/" + slots,
                "<gray>Storage: <white>" + data.totalPets() + "<dark_gray>/" + pets.maxPets(data)
                        + (data.totalPets() >= pets.maxPets(data) ? " <red>(full)" : ""),
                "", "<yellow>Click <gray>to open")), "pets"), e -> {
            click();
            new PetMenu(plugin, viewer).open();
        });
        List<String> luck = new ArrayList<>();
        luck.add("<gray>Stronger pets and lucky hatches.");
        luck.add("");
        luck.add("<gray>Pet Power: <white>+" + Format.compact((pets.powerFactor(data) - 1) * 100) + "%");
        for (int l = 1; l <= 3 && l < pets.levels().size(); l++) {
            ForgeLevel f = pets.level(l);
            luck.add("<gray>Chance for " + f.styled(f.name()) + "<gray>: <white>" + pct(pets.hatchChance(data, l)));
        }
        luck.add("");
        luck.add("<yellow>Click <gray>to open");
        set(39, ui(Items.icon(Material.BLAZE_POWDER, "<#FFD54F><bold>Pet Upgrades", luck), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, false).open();
        });
        boolean auto = AUTO.containsKey(viewer.getUniqueId());
        set(40, Items.icon(auto ? Material.REDSTONE_TORCH : Material.LEVER, "<white><bold>Auto Hatch: " + state(auto), List.of(
                "<gray>Keeps hatching <white>x" + autoAmount(data) + " <gray>until you run out",
                "<gray>of Spirit Pearls or pet storage.",
                "", "<yellow>Click <gray>to " + (auto ? "stop" : "start")), auto), e -> {
            click();
            if (AUTO.containsKey(viewer.getUniqueId())) stopAuto(viewer.getUniqueId());
            else startAuto();
            redraw();
        });
        boolean merge = data.on(com.abyssalgens.data.Toggle.AUTO_FORGE);
        set(41, Items.icon(merge ? Material.ANVIL : Material.CHIPPED_ANVIL, "<white><bold>Auto Merge: " + state(merge), List.of(
                "<gray>Merges every " + pets.forgeCost() + " of the same pet into",
                "<gray>1 of the next level after a hatch.",
                "", "<yellow>Click <gray>to turn " + (merge ? "off" : "on"))), e -> {
            click();
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.AUTO_FORGE, !merge);
            if (!merge) {
                int n = plugin.pets().forgeAll(data);
                if (n > 0) Text.send(plugin, viewer, "<gold>Merged <white>" + n + " <gold>times. <gray>Auto Merge keeps doing it after every hatch.");
            }
            redraw();
        });
        boolean anim = data.on(com.abyssalgens.data.Toggle.HATCH_ANIMATION);
        set(42, ui(Items.icon(anim ? Material.LIME_DYE : Material.GRAY_DYE, "<white><bold>Hatch Animation: " + state(anim), List.of(
                anim ? "<gray>Pets spin past before you see yours." : "<gray>Hatches instantly on this page.",
                "", "<yellow>Click <gray>to turn " + (anim ? "off" : "on"))), anim ? "anim_on" : "anim_off"), e -> {
            click();
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.HATCH_ANIMATION, !anim);
            redraw();
        });
        set(44, ui(Items.icon(Material.KNOWLEDGE_BOOK, "<white><bold>How Pets Work", howTo()), "howto"));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }

    private static String state(boolean on) { return on ? "<green>On" : "<red>Off"; }

    /** An arrow to another egg. */
    private ItemStack flip(PlayerData data, Egg other, String look) {
        boolean open = plugin.pets().canOpen(data, other);
        return ui(Items.icon(Material.ARROW, other.tag() + "<bold>" + other.name(), List.of(
                "<gray>Price: " + PEARL + Format.compact(other.price()),
                open ? "<green>✔ Unlocked" : "<red>🔒 Prestige " + Format.full(other.prestige()),
                "", "<yellow>Click <gray>to " + (open ? "switch" : "look inside"))), look);
    }

    // ------------------------------------------------------------------ items

    /** The egg as an item (its own texture with the resource pack). */
    private ItemStack eggIcon(Egg e, String name, List<String> lore, boolean glow) {
        return plugin.models().apply(Items.icon(e.icon(), name, lore, glow), plugin.models().egg(e.id()));
    }

    /** An egg the player has not reached: greyed with a padlock (with the pack), a grey dye without. */
    private ItemStack lockedEggIcon(Egg e, String name, List<String> lore) {
        String model = plugin.models().eggLocked(e.id());
        return plugin.models().apply(Items.icon(model == null ? e.icon() : Material.GRAY_DYE, name, lore, false), model);
    }

    private ItemStack ui(ItemStack item, String name) {
        return plugin.models().ui(item, name);
    }

    private ItemStack petIcon(PlayerData data, Pet pet, double chance) {
        PetManager pets = plugin.pets();
        PetRarity r = pet.rarity();
        boolean known = data.discovered(pet.id());
        List<String> lore = new ArrayList<>();
        lore.add(r.tag());
        lore.add("");
        lore.add("<gray>Boost: " + pets.multiText(pet.multi()));
        lore.add("<gray>Chance: <yellow>" + pct(chance) + " <dark_gray>(" + oneIn(chance) + ")");
        lore.add("<gray>You own: <white>" + (known ? ownedOf(data, pet) : 0));
        boolean del = data.autoDeletes(pet.id());
        lore.add("");
        lore.add("<gray>Auto-delete: " + (del ? "<red>On" : "<white>Off"));
        lore.add(del ? "<yellow>Click <gray>to keep this pet again" : "<yellow>Click <gray>to delete it whenever it hatches");
        String name = del ? "<red><st>" : "";
        if (!known) return ui(Items.icon(Material.GRAY_DYE, r.styled("<bold>" + name + "???"), lore), "unknown");
        ItemStack item = Items.icon(del ? Material.BARRIER : pet.icon(), r.styled("<bold>" + name + pet.name()), lore);
        return del ? item : plugin.models().apply(item, plugin.models().petIcon(pet.id()));
    }

    private List<String> howTo() {
        List<String> lore = new ArrayList<>();
        lore.add("<#FFD54F>1. <gray>Hatch eggs with " + PEARL + "Spirit Pearls<gray>.");
        lore.add("<#FFD54F>2. <gray>Equip your best pets in <white>/pets<gray>. They boost");
        lore.add("<gray>    your <#4FC3F7>Qi <gray>and <#3DDC84>Spirit Stones<gray>.");
        lore.add("<#FFD54F>3. <gray>Forge " + plugin.pets().forgeCost() + " of the same pet into 1 stronger one.");
        lore.add("");
        lore.add("<gray>Better eggs unlock as you prestige.");
        return lore;
    }

    private ItemStack hatchButton(PlayerData data, int n, boolean open) {
        double cost = egg.price() * n;
        boolean pass = n < 9 || plugin.store().canHatch9(data);
        boolean afford = data.has(Currency.PEARLS, cost);
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Cost: " + (afford ? PEARL : "<red>◉ ") + Format.compact(cost));
        lore.add("");
        if (!open) {
            lore.add("<red>🔒 Unlocks at Prestige " + Format.full(egg.prestige()));
        } else if (!pass) {
            lore.add("<red>🔒 Needs the 9x Egg Hatch gamepass");
            lore.add("<gray>or the " + plugin.store().hatch9RankName() + " <gray>rank and up. <dark_gray>(/store)");
        } else if (!afford) {
            lore.add("<red>✘ You need ◉ " + Format.compact(cost - data.get(Currency.PEARLS)) + " more");
        } else {
            lore.add("<yellow>Click <gray>to hatch");
        }
        boolean ok = open && pass && afford;
        ItemStack button = !open ? lockedEggIcon(egg, "<red><bold>Hatch x" + n, lore)
                : eggIcon(egg, (ok ? "<green>" : "<red>") + "<bold>Hatch x" + n, lore, false);
        button.setAmount(n);
        return button;
    }

    // ------------------------------------------------------------------ helpers

    private void switchTo(PlayerData data, Egg other) {
        click();
        if (plugin.pets().canOpen(data, other)) data.selectedEgg(other.id());
        new EggMenu(plugin, viewer, other).open();
    }

    private int found(PlayerData data) {
        int n = 0;
        for (Pet p : egg.pets()) if (data.discovered(p.id())) n++;
        return n;
    }

    static String pct(double chance) {
        if (chance <= 0) return "0%";
        return (chance >= 1 ? Format.compact(Math.round(chance * 10) / 10.0) : String.format(Locale.ROOT, "%.2f", chance)) + "%";
    }

    private static String oneIn(double chance) {
        if (chance <= 0) return "never";
        double n = 100 / chance;
        return "1 in " + (n < 10 ? String.format(Locale.ROOT, "%.1f", n).replace(".0", "") : Format.compact(Math.round(n)));
    }

    private int ownedOf(PlayerData data, Pet pet) {
        int n = 0;
        for (int l = 0; l < plugin.pets().levels().size(); l++) n += data.petCount(PetManager.key(pet.id(), l));
        return n;
    }

    private void hatch(int amount) {
        hatch(amount, false);
    }

    /** The amount Auto Hatch uses: the biggest button you can use. */
    private int autoAmount(PlayerData data) {
        return plugin.store().canHatch9(data) ? 9 : 3;
    }

    private void startAuto() {
        java.util.UUID id = viewer.getUniqueId();
        stopAuto(id);
        AUTO.put(id, org.bukkit.Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            PlayerData data = plugin.data().get(id);
            // stops when the menu is closed, or nothing could be hatched
            if (data == null || !viewer.isOnline() || viewer.getOpenInventory().getTopInventory().getHolder() != this
                    || !hatch(autoAmount(data), true)) {
                stopAuto(id);
                if (viewer.isOnline() && viewer.getOpenInventory().getTopInventory().getHolder() == this) redraw();
            }
        }, 1L, 1L));
    }

    private static void stopAuto(java.util.UUID id) {
        org.bukkit.scheduler.BukkitTask t = AUTO.remove(id);
        if (t != null) t.cancel();
    }

    /** Returns false if nothing was hatched. Auto Hatch skips the animation and the chat summary. */
    private boolean hatch(int amount, boolean auto) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return false;
        PetManager pets = plugin.pets();
        if (!pets.canOpen(data, egg)) {
            deny();
            Text.send(plugin, viewer, "<red>This egg unlocks at Prestige <p>.", Text.ph("p", Format.full(egg.prestige())));
            return false;
        }
        if (amount >= 9 && !plugin.store().canHatch9(data)) {
            deny();
            Text.send(plugin, viewer, "<red>Hatching 9 at once needs the <white>9x Egg Hatch</white> gamepass or the "
                    + plugin.store().hatch9RankName() + " <red>rank and up. <gray>(/store)");
            return false;
        }
        long now = System.currentTimeMillis();
        Long last = LAST_HATCH.get(viewer.getUniqueId());
        if (!auto && last != null && now - last < HATCH_COOLDOWN_MS) return false;
        int max = pets.maxPets(data);
        boolean allDeleted = true;
        for (Pet p : egg.pets()) if (!data.autoDeletes(p.id())) { allDeleted = false; break; }
        if (!allDeleted && data.totalPets() >= max) {
            deny();
            Text.send(plugin, viewer, "<red>Your pet storage is full (<max> pets). <gray>Forge or delete some in <white>/pets</white>, "
                    + "auto-delete pets by clicking them here, or get a rank for more storage <dark_gray>(/store)<gray>.", Text.ph("max", max));
            return false;
        }
        double cost = egg.price() * amount;
        if (!data.take(Currency.PEARLS, cost)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#C77DFF>◉ <cost> Spirit Pearls</#C77DFF>.", Text.ph("cost", Format.compact(cost)));
            return false;
        }
        LAST_HATCH.put(viewer.getUniqueId(), now);
        data.selectedEgg(egg.id());

        Map<String, Integer> got = new LinkedHashMap<>();
        String best = null;
        int deleted = 0;
        boolean wasEmpty = data.equippedPets().isEmpty();
        for (int i = 0; i < amount; i++) {
            Pet pet = pets.roll(egg);
            int level = pets.rollHatchLevel(data);
            boolean isNew = !data.discovered(pet.id());
            if (data.autoDeletes(pet.id())) { // every version of it (Golden, Rainbow, Void ...) is deleted too
                data.discover(pet.id()); // still counts as found
                deleted++;
                continue;
            }
            if (data.totalPets() >= max) {
                // storage filled up part-way: give back the Pearls for the rest
                data.add(Currency.PEARLS, egg.price() * (amount - i));
                break;
            }
            pets.give(data, pet, level, 1);
            String key = PetManager.key(pet.id(), level);
            got.merge(key, 1, Integer::sum);
            if (best == null || pets.value(key) > pets.value(best)) best = key;
            if (isNew) Text.send(plugin, viewer, "<gold>✦ New pet discovered: " + pet.rarity().styled(pet.name()) + " <dark_gray>("
                    + pet.rarity().title + ")");
            if (pet.huge() || level >= 3) {
                com.abyssalgens.util.Notify.broadcast(plugin, com.abyssalgens.data.Toggle.HATCH_BROADCASTS, Text.parse((pet.huge() ? "<gradient:#FFD54F:#FF6D00><bold>HUGE!</bold></gradient> " : "")
                        + "<white><player> <gray>hatched a " + pets.display(key) + " <gray>from the " + egg.tag() + "<egg><gray>!",
                        Text.ph("player", viewer.getName()), Text.ph("egg", egg.name())));
            } else if (level > 0 && !auto) {
                viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>Lucky! You hatched a " + pets.display(key) + "<gray>!"));
            }
        }
        // a player's first pets go straight onto them
        if (wasEmpty && !got.isEmpty()) pets.equipBest(data);
        // Auto Merge: 5 of the same pet become 1 of the next level right away
        int merged = !got.isEmpty() && data.on(com.abyssalgens.data.Toggle.AUTO_FORGE) ? pets.forgeAll(data) : 0;

        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : got.entrySet()) {
            if (!sb.isEmpty()) sb.append("<gray>, ");
            sb.append(pets.display(e.getKey())).append(" <gray>x").append(e.getValue());
        }
        String del = (deleted > 0 ? (sb.isEmpty() ? "" : " ") + "<dark_gray>(" + deleted + " auto-deleted)" : "")
                + (merged > 0 ? " <gold>(" + merged + " merged)" : "");
        if (auto) viewer.sendActionBar(Text.parse("<gold>⟳ Auto Hatch <dark_gray>» " + (sb.isEmpty() ? "" : "<gray>" + sb) + del));
        else viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "") + "<gray>Hatched: " + sb + del));
        if (wasEmpty && !got.isEmpty()) Text.send(plugin, viewer, "<gray>Your pets were equipped. Manage them with <white>/pets<gray>.");
        if (!got.isEmpty()) plugin.followers().refresh(viewer);
        // the hatching animation (the pets are already given); with it off (or auto), stay here and hatch again
        if (!auto && data.on(com.abyssalgens.data.Toggle.HATCH_ANIMATION) && best != null) {
            new HatchRevealMenu(plugin, viewer, egg, got, best).open();
        } else {
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_SNIFFER_EGG_HATCH, auto ? 0.3f : 0.8f, 1.2f);
            redraw();
        }
        return true;
    }
}