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
 * Opened by clicking the Dragon Egg at the lake (20A rework). Top: the selected egg with its price and your Pearls.
 * Middle: its 7 pets (??? until found) with their rarity, boost, chance and how many you own, and a coloured
 * chance bar under each one. Below: how pets work, your lucky-hatch chances, your pets, the next egg, and the
 * Hatch x1 / x3 / x9 buttons (9x = gamepass or 2nd-best rank and up), Auto Hatch, and click a pet to auto-delete it. Arrows flip between eggs.
 */
public final class EggMenu extends Menu {

    private static final int[] PET_SLOTS = {10, 11, 12, 13, 14, 15, 16};
    private static final int[] BAR_SLOTS = {19, 20, 21, 22, 23, 24, 25};
    private static final int[] HATCH = {1, 3, 9};
    private static final int[] HATCH_SLOTS = {39, 40, 41};
    /** only stops double-clicks now (was 1 second) */
    private static final long HATCH_COOLDOWN_MS = 50;
    /** players with Auto Hatch running, and its task */
    private static final Map<java.util.UUID, org.bukkit.scheduler.BukkitTask> AUTO = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<java.util.UUID, Long> LAST_HATCH = new java.util.concurrent.ConcurrentHashMap<>();
    private static final String LINE = "<dark_gray><strikethrough>                                </strikethrough>";
    private static final String PEARL = "<#C77DFF>◉ ";

    private final Egg egg;

    public EggMenu(AbyssalGens plugin, Player viewer, Egg egg) {
        super(plugin, viewer, 6, Text.parse(egg.tag() + "<bold>" + egg.name() + " <dark_gray>(" + (egg.index() + 1) + "/"
                + plugin.pets().eggs().size() + ")"));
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
        long canHatch = egg.price() <= 0 ? 0 : (long) Math.floor(pearls / egg.price());

        // ---- the egg ----
        List<String> info = new ArrayList<>();
        info.add(LINE);
        info.add("<gray>Price: " + PEARL + Format.compact(egg.price()) + " Spirit Pearls <gray>per hatch");
        info.add("<gray>Your Spirit Pearls: " + PEARL + Format.compact(pearls)
                + (open ? " <dark_gray>(" + (canHatch > 0 ? "<green>" + Format.compact(canHatch) + " hatch" + (canHatch == 1 ? "" : "es")
                : "<red>not enough") + "<dark_gray>)" : ""));
        info.add(egg.prestige() <= 0 ? "<gray>Prestige: <green>✔ none needed"
                : open ? "<gray>Prestige: <green>✔ " + Format.full(egg.prestige())
                : "<gray>Prestige: <red>🔒 " + Format.full(egg.prestige()) + " <dark_gray>(you have " + Format.full(data.prestige()) + ")");
        info.add("<gray>Pets found: <white>" + found(data) + "<dark_gray>/" + egg.pets().size());
        info.add(LINE);
        info.add("<gray>Every hatch gives you <white>1 random pet");
        info.add("<gray>from the 7 below. Rarer pets are");
        info.add("<gray>stronger. Pets boost <#4FC3F7>Qi <gray>and <#3DDC84>Spirit Stones<gray>.");
        set(4, open ? eggIcon(egg, egg.tag() + "<bold>" + egg.name(), info, true)
                : lockedEggIcon(egg, egg.tag() + "<bold>" + egg.name(), info));

        // ---- the 7 pets and their chance bars ----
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
            set(BAR_SLOTS[i], bar(pet, chance));
        }

        // ---- info row ----
        set(28, ui(Items.icon(Material.KNOWLEDGE_BOOK, "<#FFD54F><bold>How Pets Work", howTo(), false), "howto"));
        set(30, luckIcon(data), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, false).open();
        });
        set(32, petsIcon(data), e -> {
            click();
            new PetMenu(plugin, viewer).open();
        });
        set(34, nextEggIcon(data));

        // ---- hatch buttons ----
        boolean anim = data.on(com.abyssalgens.data.Toggle.HATCH_ANIMATION);
        for (int i = 0; i < HATCH.length; i++) {
            int n = HATCH[i];
            set(HATCH_SLOTS[i], hatchButton(data, n, open, anim), e -> hatch(n));
        }
        // flip to the egg before / after this one
        List<Egg> eggs = pets.eggs();
        if (egg.index() > 0) {
            Egg prev = eggs.get(egg.index() - 1);
            set(37, ui(Items.icon(Material.ARROW, "<white><bold>◀ Previous Egg", List.of(
                    prev.tag() + prev.name(),
                    "<gray>Price: " + PEARL + Format.compact(prev.price()),
                    "", "<yellow>➜ Click to switch")), "prev"), e -> switchTo(data, prev));
        }
        if (egg.index() < eggs.size() - 1) {
            Egg next = eggs.get(egg.index() + 1);
            boolean nextOpen = pets.canOpen(data, next);
            set(43, ui(Items.icon(Material.ARROW, "<white><bold>Next Egg ▶", List.of(
                    next.tag() + next.name(),
                    "<gray>Price: " + PEARL + Format.compact(next.price()),
                    nextOpen ? "<green>✔ Unlocked" : "<red>🔒 Prestige " + Format.full(next.prestige()),
                    "", nextOpen ? "<yellow>➜ Click to switch" : "<yellow>➜ Click to look inside")), "next"), e -> switchTo(data, next));
        }

        // ---- bottom row ----
        set(45, ui(Items.icon(Material.SPYGLASS, "<aqua><bold>Egg Selector", List.of(
                LINE,
                "<gray>See all <white>" + eggs.size() + " <gray>eggs at once and",
                "<gray>pick the one you want to hatch.",
                "",
                "<gray>Selected: " + egg.tag() + egg.name(),
                LINE,
                "<yellow>➜ Click to open"), true), "selector"), e -> {
            click();
            new EggSelectMenu(plugin, viewer).open();
        });
        set(47, ui(Items.icon(anim ? Material.LIME_DYE : Material.GRAY_DYE,
                anim ? "<green><bold>Hatch Animation: ON" : "<red><bold>Hatch Animation: OFF", List.of(
                        "<gray>On: watch the egg spin and crack.",
                        "<gray>Off: hatch instantly, stay on this page.",
                        "",
                        "<yellow>➜ Click to turn " + (anim ? "off" : "on")), anim), anim ? "anim_on" : "anim_off"), e -> {
            click();
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.HATCH_ANIMATION, !anim);
            redraw();
        });
        boolean merge = data.on(com.abyssalgens.data.Toggle.AUTO_FORGE);
        set(46, Items.icon(merge ? Material.ANVIL : Material.CHIPPED_ANVIL,
                merge ? "<green><bold>Auto Merge: ON" : "<red><bold>Auto Merge: OFF", List.of(
                        "<gray>After every hatch, " + pets.forgeCost() + " of the same pet",
                        "<gray>merge into 1 of the next level",
                        "<gray>(Golden, Rainbow, Void ...) by themselves.",
                        "",
                        "<yellow>➜ Click to turn " + (merge ? "off" : "on")), merge), e -> {
            click();
            ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.AUTO_FORGE, !merge);
            if (!merge) {
                int n = plugin.pets().forgeAll(data);
                if (n > 0) Text.send(plugin, viewer, "<gold>Merged <white>" + n + " <gold>times. <gray>Auto Merge keeps doing it after every hatch.");
            }
            redraw();
        });
        boolean auto = AUTO.containsKey(viewer.getUniqueId());
        int autoAmount = autoAmount(data);
        set(49, Items.icon(auto ? Material.REDSTONE_TORCH : Material.LEVER,
                auto ? "<green><bold>⟳ Auto Hatch: ON" : "<gold><bold>⟳ Auto Hatch: OFF", List.of(
                        LINE,
                        "<gray>Hatches <white>x" + autoAmount + " <gray>over and over with",
                        "<gray>no delay until you run out of",
                        "<gray>Spirit Pearls or pet storage.",
                        "",
                        "<gray>Tip: click a pet above to <red>auto-delete",
                        "<gray>it so your storage doesn't fill up.",
                        LINE,
                        auto ? "<red>➜ Click to stop" : "<yellow>➜ Click to start"), auto), e -> {
            click();
            if (AUTO.containsKey(viewer.getUniqueId())) stopAuto(viewer.getUniqueId());
            else startAuto();
            redraw();
        });
        set(51, ui(Items.icon(Material.BLAZE_POWDER, "<gold><bold>Pet Upgrades", List.of(
                LINE,
                "<gray>Spend " + PEARL + "Spirit Pearls <gray>on Pet Power",
                "<gray>and Golden / Rainbow / Void",
                "<gray>hatch chances.",
                LINE,
                "<yellow>➜ Click to open"), true), "upgrades"), e -> {
            click();
            new PetUpgradeMenu(plugin, viewer, false).open();
        });
        set(53, ui(Items.icon(Material.BARRIER, "<red>Close", List.of()), "close"), e -> viewer.closeInventory());
        frame();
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
        lore.add(LINE);
        lore.add("<gray>Boost: " + pets.multiText(pet.multi()));
        lore.add("<gray>Chance: <yellow>" + pct(chance) + " <dark_gray>(" + oneIn(chance) + ")");
        if (known) {
            int owned = ownedOf(data, pet);
            lore.add("<gray>You own: <white>" + owned);
            for (int l = 1; l < pets.levels().size(); l++) {
                int n = data.petCount(PetManager.key(pet.id(), l));
                if (n > 0) {
                    ForgeLevel f = pets.level(l);
                    lore.add("<dark_gray> • " + f.styled(f.name()) + " <dark_gray>x" + n + " <gray>(x"
                            + Format.compact(pets.value(PetManager.key(pet.id(), l))) + ")");
                }
            }
        } else {
            lore.add("<gray>You own: <white>0");
        }
        lore.add(LINE);
        if (pet.huge()) lore.add("<gradient:#FFD54F:#FF6D00>The rarest pet in this egg!");
        lore.add(known ? "<dark_gray>Forge 5 into 1 Golden (x3) in /pets." : "<dark_gray>Hatch it to find out what it is!");
        boolean del = data.autoDeletes(pet.id());
        lore.add("");
        lore.add(del ? "<red><bold>✖ AUTO-DELETE ON" : "<gray>Auto-delete: <white>off");
        lore.add("<dark_gray>(also its Golden, Rainbow and Void hatches)");
        lore.add(del ? "<yellow>➜ Click to keep this pet again" : "<yellow>➜ Click to auto-delete it when hatched");
        String name = del ? "<red><st>" : "";
        if (!known) {
            return ui(Items.icon(Material.GRAY_DYE, r.styled("<bold>" + name + "???"), lore, false), "unknown");
        }
        ItemStack item = Items.icon(del ? Material.BARRIER : pet.icon(), r.styled("<bold>" + name + pet.name()), lore, pet.huge());
        if (del) return item;
        return plugin.models().apply(item, plugin.models().petIcon(pet.id()));
    }

    /** A pane in the rarity's colour; the stack size shows the % chance. */
    private ItemStack bar(Pet pet, double chance) {
        PetRarity r = pet.rarity();
        ItemStack pane = Items.icon(r.pane, r.styled("<bold>" + r.title) + " <dark_gray>• <yellow>" + pct(chance), List.of(
                "<gray>Each hatch has a <yellow>" + pct(chance) + " <gray>chance",
                "<gray>to give this pet <dark_gray>(" + oneIn(chance) + ")<gray>.",
                "",
                "<dark_gray>The number on this pane is the % chance."), false);
        pane.setAmount((int) Math.max(1, Math.min(64, Math.round(chance))));
        return ui(pane, "rarity_" + r.name().toLowerCase(Locale.ROOT));
    }

    private List<String> howTo() {
        int forge = plugin.pets().forgeCost();
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<#FFD54F>1. Hatch <gray>- click a <white>Hatch <gray>button below.");
        lore.add("<gray>   Each hatch costs " + PEARL + "Spirit Pearls <gray>and gives");
        lore.add("<gray>   1 random pet from this egg.");
        lore.add("<#FFD54F>2. Equip <gray>- your first pets go on by");
        lore.add("<gray>   themselves. Swap them in <white>/pets<gray>.");
        lore.add("<#FFD54F>3. Boost <gray>- every equipped pet adds its");
        lore.add("<gray>   multi, and the total multiplies your");
        lore.add("<gray>   <#4FC3F7>Qi <gray>and <#3DDC84>Spirit Stones<gray>. They follow you too!");
        lore.add("<#FFD54F>4. Forge <gray>- " + forge + " of the same pet make 1 of");
        StringBuilder chain = new StringBuilder("<gray>   the next level: ");
        List<ForgeLevel> levels = plugin.pets().levels();
        for (int l = 1; l < levels.size(); l++) {
            if (l > 1) chain.append("<dark_gray> → ");
            chain.append(levels.get(l).styled(levels.get(l).name()));
            if (l == 2 && levels.size() > 3) {
                lore.add(chain.toString());
                chain = new StringBuilder("<gray>  ");
            }
        }
        lore.add(chain.toString());
        lore.add("<#FFD54F>5. Clean up <gray>- delete pets you don't need");
        lore.add("<gray>   in <white>/pets <gray>→ <red>Delete Pets<gray>.");
        lore.add(LINE);
        lore.add("<gray>Better eggs unlock as you <white>prestige<gray>.");
        return lore;
    }

    private ItemStack luckIcon(PlayerData data) {
        PetManager pets = plugin.pets();
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>Every pet you hatch can come out");
        lore.add("<gray>already forged:");
        for (int l = 1; l <= 3 && l < pets.levels().size(); l++) {
            ForgeLevel f = pets.level(l);
            lore.add(" " + f.styled(f.name()) + " <dark_gray>(x" + Format.compact(f.multiplier()) + ") <gray>- <white>"
                    + pct(pets.hatchChance(data, l)) + " <gray>chance");
        }
        lore.add("");
        lore.add("<gray>Pet Power: <white>+" + Format.compact((pets.powerFactor(data) - 1) * 100) + "% <gray>to all pets");
        lore.add(LINE);
        lore.add("<yellow>➜ Click to raise them in Pet Upgrades");
        return ui(Items.icon(Material.GOLD_INGOT, "<gradient:#FFD54F:#FF80AB><bold>Lucky Hatches", lore, true), "luck");
    }

    private ItemStack petsIcon(PlayerData data) {
        PetManager pets = plugin.pets();
        int slots = pets.slots(data);
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>Pet multi: " + pets.multiText(pets.multi(data)));
        lore.add("<gray>Pets equipped: <white>" + Math.min(slots, data.equippedPets().size()) + "<dark_gray>/" + slots);
        int max = pets.maxPets(data);
        lore.add("<gray>Pet storage: <white>" + data.totalPets() + "<dark_gray>/" + max
                + (data.totalPets() >= max ? " <red>(full!)" : ""));
        if (data.totalPets() >= max) lore.add("<gray>Forge or delete pets, or get a rank for more room. <dark_gray>(/store)");
        lore.add(LINE);
        lore.add("<yellow>➜ Click to open <white>/pets");
        return ui(Items.icon(Material.NAME_TAG, "<#5EE6B0><bold>Your Pets", lore, false), "pets");
    }

    private ItemStack nextEggIcon(PlayerData data) {
        PetManager pets = plugin.pets();
        Egg next = null;
        for (Egg e : pets.eggs()) {
            if (!pets.canOpen(data, e)) { next = e; break; }
        }
        if (next == null) {
            return ui(Items.icon(Material.NETHER_STAR, "<gradient:#FFD54F:#FF80AB><bold>Every egg unlocked!", List.of(
                    LINE, "<gray>You can hatch from all", "<gray>" + pets.eggs().size() + " eggs. Nice!", LINE), true), "all_unlocked");
        }
        Pet best = null;
        for (Pet p : next.pets()) if (!p.huge() && (best == null || p.multi() > best.multi())) best = p;
        return lockedEggIcon(next, "<gray>Next egg: " + next.tag() + "<bold>" + next.name(), List.of(
                LINE,
                "<gray>Unlocks at Prestige <white>" + Format.full(next.prestige()),
                "<gray>You need <yellow>" + Format.full(next.prestige() - data.prestige()) + " <gray>more prestiges.",
                "",
                "<gray>Price: " + PEARL + Format.compact(next.price()) + " Spirit Pearls",
                best == null ? "" : "<gray>Best pet: " + pets.multiText(best.multi()),
                LINE));
    }

    private ItemStack hatchButton(PlayerData data, int n, boolean open, boolean anim) {
        double cost = egg.price() * n;
        boolean pass = n < 9 || plugin.store().canHatch9(data);
        boolean afford = data.has(Currency.PEARLS, cost);
        boolean ok = open && pass && afford;
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        lore.add("<gray>Cost: " + PEARL + Format.compact(cost) + " Spirit Pearls");
        lore.add("<gray>You get: <white>" + n + " random pet" + (n == 1 ? "" : "s"));
        lore.add(anim ? "<gray>Watch the egg crack open!" : "<gray>Hatches instantly (animation off).");
        if (n >= 9) {
            lore.add(pass ? "<green>✔ 9x Egg Hatch" : "<gold>Needs the <white>9x Egg Hatch</white> gamepass");
            if (!pass) lore.add("<gold>or the " + plugin.store().hatch9RankName() + " <gold>rank and up <gray>(/store)");
        }
        lore.add(LINE);
        if (!open) lore.add("<red>🔒 Unlocks at Prestige " + Format.full(egg.prestige()));
        else if (!pass) lore.add("<red>Locked: <gray>/store");
        else if (!afford) lore.add("<red>You need " + PEARL + Format.compact(cost - data.get(Currency.PEARLS)) + " <red>more Spirit Pearls");
        else lore.add("<yellow>➜ Click to hatch!");
        ItemStack button = ok ? eggIcon(egg, "<gradient:#FFD54F:#FF80AB><bold>✦ Hatch x" + n + " ✦", lore, true)
                : !open ? lockedEggIcon(egg, "<red><bold>✦ Hatch x" + n + " ✦", lore)
                : ui(Items.icon(Material.BARRIER, "<red><bold>✦ Hatch x" + n + " ✦", lore, false), "cancel");
        button.setAmount(n);
        return button;
    }

    /** Purple and magenta frame (the Dragon Egg's colours) around a dark middle. */
    private void frame() {
        if (!decorative()) return;
        Material[] edge = {Material.PURPLE_STAINED_GLASS_PANE, Material.MAGENTA_STAINED_GLASS_PANE};
        for (int slot = 0; slot < 54; slot++) {
            int row = slot / 9, col = slot % 9;
            boolean border = row == 0 || row == 5 || col == 0 || col == 8;
            if (!border || getInventory().getItem(slot) != null) continue;
            set(slot, Items.filler(edge[(row + col) % edge.length]));
        }
        fill(Material.BLACK_STAINED_GLASS_PANE);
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