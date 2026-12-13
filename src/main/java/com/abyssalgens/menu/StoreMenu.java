package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.store.Store;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * /store, 30C: a webstore-style menu. The home page has a gray frame, a pink band with the store book and
 * one icon per category (Credits, Ranks, Gamepasses, Global Boosters, Crate Keys). Each category opens its own
 * page with its packages in a grid and a back arrow. Every package shows "1x | Name", what it is, an
 * Information block with its exact price (the price charged) and type, and "CLICK ME". Buying takes two clicks.
 */
public final class StoreMenu extends Menu {

    public enum Tab { HOME, CREDITS, RANKS, GAMEPASSES, BOOSTERS, KEYS, BUNDLES }

    private static final String ACCENT = "#FF5C8A";
    /** The package grid on a category page: 3 rows of 7. */
    private static final int[] GRID = {10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34};
    private static final int BACK = 36, BALANCE = 40;

    private final Tab tab;
    private String pending; // id of a package waiting for its confirm click

    public StoreMenu(AbyssalGens plugin, Player viewer, Tab tab) {
        super(plugin, viewer, 5, Text.parse("<dark_gray>" + title(tab)));
        this.tab = tab;
    }

    private static String title(Tab tab) {
        return switch (tab) {
            case HOME -> "Server Store";
            case CREDITS -> "Celestial Jade";
            case RANKS -> "Ranks";
            case GAMEPASSES -> "Gamepasses";
            case BOOSTERS -> "Global Boosters";
            case KEYS -> "Crate Keys";
            case BUNDLES -> "Bundles";
        };
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        switch (tab) {
            case HOME -> home(data);
            case CREDITS -> credits();
            case RANKS -> ranks(data);
            case GAMEPASSES -> gamepasses(data);
            case BOOSTERS -> boosters(data);
            case KEYS -> keys(data);
            case BUNDLES -> bundles(data);
        }
        if (tab != Tab.HOME) {
            set(BACK, plugin.models().apply(Items.icon(Material.ARROW, "<white><bold>Back", List.of("<gray>To the store categories")),
                    plugin.models().petUi("back")), e -> open(Tab.HOME));
            set(BALANCE, balance(data));
        }
        fill(Material.GRAY_STAINED_GLASS_PANE);
    }

    private void open(Tab t) {
        click();
        new StoreMenu(plugin, viewer, t).open();
    }

    private ItemStack balance(PlayerData data) {
        return Items.icon(Material.SUNFLOWER, "<#FFD54F><bold>Your Celestial Jade: ⛃ " + Format.full(data.get(Currency.CREDITS)), List.of(
                "<gray>Get Celestial Jade from Celestial Jade packs,",
                "<gray>milestones (/milestones) and events."));
    }

    // ------------------------------------------------------------------ home

    private void home(PlayerData data) {
        if (decorative()) for (int i = 9; i < 18; i++) set(i, Items.filler(Material.PINK_STAINED_GLASS_PANE));
        set(13, Items.icon(Material.BOOK, "<" + ACCENT + "><bold>Server Store", List.of(
                "<gray>Ranks, gamepasses, global boosters",
                "<gray>and crate keys, bought with <#FFD54F>⛃ Celestial Jade<gray>.",
                "",
                "<gray>Get Celestial Jade with a Celestial Jade pack on",
                "<gray>the webstore, or from <white>/milestones<gray>."), true));

        Store store = plugin.store();
        long passes = store.gamepasses().stream().filter(g -> !g.petSlot()).count() + 1;
        long keys = plugin.crates().keys().stream().filter(k -> k.storePrice() > 0).count();
        long boosters = plugin.boosters() == null ? 0 : plugin.boosters().boosters().size();
        category(19, Tab.CREDITS, Material.GOLD_INGOT, "<#FFD54F>", "Celestial Jade", store.packs().size(),
                "Celestial Jade packs from the webstore.", "Celestial Jade buy everything in here.");
        category(20, Tab.RANKS, Material.NAME_TAG, "<#5EE6B0>", "Ranks", store.ranks().size(),
                "Sect ranks with Spirit Stones, Qi,", "Spirit Pearl and Insight multis and a chat tag.");
        category(21, Tab.GAMEPASSES, Material.TOTEM_OF_UNDYING, "<gold>", "Gamepasses", passes,
                "Permanent boosts, pet slots", "and an extra ring slot.");
        category(23, Tab.BOOSTERS, Material.BEACON, "<#E040FB>", "Global Boosters", boosters,
                "Boost the WHOLE server for", "30 minutes, with your name on it.");
        category(25, Tab.KEYS, Material.TRIPWIRE_HOOK, "<#3DDC84>", "Crate Keys", keys,
                "Keys for /crates: potions, ranks,", "abilities, Perk Tickets and more.");
        category(22, Tab.BUNDLES, Material.CHEST_MINECART, "<#FF5C8A>", "Bundles", 1,
                "Every gamepass at once for", "<green>" + Math.round(store.bundleDiscount() * 100) + "% off<gray>!");
        set(31, balance(data));
        set(44, Items.icon(Material.BARRIER, "<red><bold>Close", List.of()), e -> viewer.closeInventory());
    }

    private void category(int slot, Tab t, Material icon, String color, String name, long count, String... desc) {
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>Category: " + name);
        lore.add("");
        for (String d : desc) lore.add("<gray>" + d);
        lore.add("");
        lore.add("<" + ACCENT + ">* <gray>Contains: <white>" + count + " package" + (count == 1 ? "" : "s"));
        lore.add("");
        lore.add("<" + ACCENT + "><bold>CLICK ME");
        lore.add("<gray>To view the " + name.toLowerCase(java.util.Locale.ROOT) + " category");
        set(slot, Items.icon(icon, color + "<bold>" + name, lore, false), e -> open(t));
    }

    // ------------------------------------------------------------------ packages

    /**
     * One package: "1x | Name", its type, a description, the Information block (price and type) and the
     * action line. price < 0 hides the price line (owned / maxed).
     */
    private ItemStack pkg(Material icon, String name, String type, List<String> desc, long price, String priceNote,
                          String kind, List<String> state, boolean glow) {
        List<String> lore = new ArrayList<>();
        lore.add("<dark_gray>" + type);
        lore.add("");
        for (String d : desc) lore.add(d.startsWith("<") ? d : "<gray>" + d);
        lore.add("");
        lore.add("<" + ACCENT + ">| <white><bold>Information");
        if (price >= 0) {
            lore.add("<" + ACCENT + ">| <gray>Price: <" + ACCENT + ">" + Format.full(price) + " Celestial Jade" + (priceNote == null ? "" : " <dark_gray>" + priceNote));
        }
        lore.add("<" + ACCENT + ">| <gray>Type: <white>" + kind);
        lore.add("");
        lore.addAll(state);
        return Items.icon(icon, "<white>1x <dark_gray>| " + name, lore, glow);
    }

    /** The action lines for a package the player can still buy. */
    private List<String> buyState(PlayerData data, String id, long price) {
        if (id.equals(pending)) return List.of("<gold><bold>CLICK AGAIN", "<gray>To confirm: <" + ACCENT + ">" + Format.full(price) + " Celestial Jade");
        if (!data.has(Currency.CREDITS, price)) return List.of("<red><bold>NOT ENOUGH CREDITS", "<gray>You need <#FFD54F>⛃ "
                + Format.full(price - (long) Math.floor(data.get(Currency.CREDITS))) + " <gray>more.");
        return List.of("<" + ACCENT + "><bold>CLICK ME", "<gray>Click to purchase this package!");
    }

    /** First click marks it, the second buys. buy returns false when the purchase failed. */
    private void buyClick(PlayerData data, String id, long price, BooleanSupplier buy, Runnable done) {
        if (!data.has(Currency.CREDITS, price)) {
            deny();
            Text.send(plugin, viewer, "<red>You need <#FFD54F>⛃ <cost> Celestial Jade</#FFD54F>. Get more in the Celestial Jade category.",
                    Text.ph("cost", Format.full(price)));
            return;
        }
        if (!id.equals(pending)) {
            pending = id;
            click();
            redraw();
            return;
        }
        pending = null;
        if (!buy.getAsBoolean()) {
            deny();
            redraw();
            return;
        }
        done.run();
        redraw();
    }

    private void place(int index, ItemStack item, java.util.function.Consumer<org.bukkit.event.inventory.InventoryClickEvent> action) {
        if (index < GRID.length) set(GRID[index], item, action);
    }

    // ------------------------------------------------------------------ credits

    private void credits() {
        List<Store.Pack> packs = plugin.store().packs();
        for (int i = 0; i < packs.size(); i++) {
            Store.Pack p = packs.get(i);
            List<String> desc = new ArrayList<>();
            desc.add("<gray>Celestial Jade: <#FFD54F>⛃ " + Format.full(p.credits()));
            if (p.bonus() > 0) desc.add("<gray>Bonus: <green>+" + Format.full(p.bonus()) + " free!");
            desc.add("<gray>Total: <#FFD54F><bold>⛃ " + Format.full(p.total()));
            List<String> lore = new ArrayList<>();
            lore.add("<dark_gray>Celestial Jade Pack");
            lore.add("");
            lore.addAll(desc);
            lore.add("");
            lore.add("<" + ACCENT + ">| <white><bold>Information");
            lore.add("<" + ACCENT + ">| <gray>Price: <" + ACCENT + ">" + p.price() + " <dark_gray>(real money, on the webstore)");
            lore.add("<" + ACCENT + ">| <gray>Type: <white>Currency");
            lore.add("");
            lore.add("<" + ACCENT + "><bold>CLICK ME");
            lore.add("<gray>Click for the webstore link!");
            ItemStack item = Items.icon(p.icon(), "<white>1x <dark_gray>| <#FFD54F><bold>" + Format.full(p.total()) + " Celestial Jade", lore, p.bonus() > 0);
            place(i + 1, item, e -> {
                click();
                viewer.closeInventory();
                String url = plugin.store().storeUrl();
                viewer.sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                                + "<gray>Buy <#FFD54F>⛃ <total> Celestial Jade</#FFD54F> for <green><price></green> at ", Text.ph("total", Format.full(p.total())),
                        Text.ph("price", p.price()))
                        .append(Text.parse("<#5EE6B0><u><url>", Text.ph("url", url)).clickEvent(ClickEvent.openUrl(url))));
            });
        }
    }

    // ------------------------------------------------------------------ ranks

    private void ranks(PlayerData data) {
        Store store = plugin.store();
        Store.Rank current = store.permanentRank(data);
        var temp = data.tempRanks();
        List<Store.Rank> ranks = store.ranks();
        for (int i = 0; i < ranks.size(); i++) {
            Store.Rank r = ranks.get(i);
            List<String> desc = new ArrayList<>();
            desc.add("<" + ACCENT + ">| <white><bold>Perks");
            desc.add("<" + ACCENT + ">| " + multiLine(r.multi(Reward.MONEY), r.multi(Reward.TOKENS), r.multi(Reward.PEARLS), r.multi(Reward.XP)));
            for (String line : store.perks().storeLines(r.id())) desc.add("<" + ACCENT + ">| " + line);
            rankCommands(desc, store.perks().of(r.id()).commands());
            rankKit(desc, r);
            desc.add("<" + ACCENT + ">| <gray>Chat colour: <" + r.chatColor() + ">Hello!");
            desc.add("<" + ACCENT + ">| <gray>Animated tag in chat, tab and above your head");
            Long ends = temp.get(r.id());
            if (ends != null) {
                desc.add("");
                desc.add("<#FFD740>⌛ You have it from a crate for " + com.abyssalgens.crate.Crates.timeLeft(ends - System.currentTimeMillis()));
            }
            long cost = store.upgradeCost(data, r);
            boolean owned = current != null && current.index() >= r.index();
            List<String> state;
            if (current == r) state = List.of("<green><bold>✔ YOUR RANK");
            else if (owned) state = List.of("<dark_green><bold>✔ YOU HAVE A HIGHER RANK");
            else state = buyState(data, r.id(), cost);
            String note = !owned && current != null && cost != r.price() ? "(upgrade from " + current.name() + ")" : null;
            ItemStack item = pkg(r.icon(), r.styled() + " <white>Rank", "Rank", desc, owned ? -1 : cost, note, "Permanent", state, current == r);
            place(i, item, e -> {
                if (owned) {
                    deny();
                    return;
                }
                buyClick(data, r.id(), cost, () -> store.buyRank(data, r), () -> {
                    viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.1f);
                    Bukkit.broadcast(Text.parse("<white><player> <gray>is now " + r.styled() + "<gray>! <dark_gray>(/store)",
                            Text.ph("player", viewer.getName())));
                });
            });
        }
    }

    /** "Commands: /fly /feed /nick" wrapped 4 to a line. */
    private static void rankCommands(List<String> desc, java.util.Set<String> commands) {
        if (commands.isEmpty()) return;
        List<String> labels = new ArrayList<>();
        for (String c : com.abyssalgens.store.RankPerks.COMMANDS) if (commands.contains(c)) labels.add(com.abyssalgens.store.RankPerks.label(c));
        boolean all = labels.size() == com.abyssalgens.store.RankPerks.COMMANDS.size();
        desc.add("<" + ACCENT + ">| <gray>" + (all ? "Every rank command:" : "Commands:"));
        for (int i = 0; i < labels.size(); i += 4) {
            desc.add("<" + ACCENT + ">|  <white>" + String.join(" <dark_gray>• <white>", labels.subList(i, Math.min(labels.size(), i + 4))));
        }
    }

    /** "Kit (/kit, every 30d):" and its rewards, 2 to a line. */
    private void rankKit(List<String> desc, Store.Rank r) {
        var kits = plugin.kits();
        var kit = kits == null ? null : kits.kit(r.id());
        if (kit == null || kit.rewards().isEmpty()) return;
        desc.add("<" + ACCENT + ">| <gray>Kit <dark_gray>(/kit, " + (kit.once() ? "once" : "every " + com.abyssalgens.kit.Kits.time(kit.cooldown())) + ")<gray>:");
        List<String> lines = kits.rewardLines(kit);
        for (int i = 0; i < lines.size(); i += 2) {
            desc.add("<" + ACCENT + ">|  " + String.join("<dark_gray>, ", lines.subList(i, Math.min(lines.size(), i + 2))));
        }
    }

    private static String multiLine(double money, double tokens, double pearls, double xp) {
        StringBuilder sb = new StringBuilder();
        if (money != 1) sb.append("<#3DDC84>x").append(Format.compact(money)).append(" Spirit Stones  ");
        if (tokens != 1) sb.append("<#4FC3F7>x").append(Format.compact(tokens)).append(" Qi  ");
        if (pearls != 1) sb.append("<#C77DFF>x").append(Format.compact(pearls)).append(" Spirit Pearls  ");
        if (xp != 1) sb.append("<#B2FF59>x").append(Format.compact(xp)).append(" Insight");
        return sb.isEmpty() ? "<dark_gray>No multis" : sb.toString().trim();
    }

    // ------------------------------------------------------------------ gamepasses

    private void gamepasses(PlayerData data) {
        Store store = plugin.store();
        // the old one-off "Extra Pet Slot" gamepass is replaced by the Pet Slot package (owners keep their slot)
        List<Store.Gamepass> passes = new ArrayList<>(store.gamepasses());
        passes.removeIf(Store.Gamepass::petSlot);
        int index = 0;
        for (Store.Gamepass g : passes) {
            // 16B: the 2nd-best rank and up already include 9x hatching
            boolean owned = data.hasGamepass(g.id()) || (g.id().equals(Store.HATCH_9X) && store.canHatch9(data));
            List<String> desc = new ArrayList<>();
            if (!g.description().isEmpty()) desc.add("<gray>" + g.description());
            String multis = multiLine(g.multi(Reward.MONEY), g.multi(Reward.TOKENS), g.multi(Reward.PEARLS), g.multi(Reward.XP));
            if (!multis.startsWith("<dark_gray>")) desc.add(multis);
            List<String> state = owned ? List.of("<green><bold>✔ OWNED") : buyState(data, g.id(), g.price());
            ItemStack item = pkg(g.icon(), (owned ? "<green>" : "<gold>") + "<bold>" + g.name(), "Gamepass", desc,
                    owned ? -1 : g.price(), null, "Permanent", state, owned);
            place(index++, item, e -> {
                if (owned) {
                    deny();
                    return;
                }
                buyClick(data, g.id(), g.price(), () -> store.buyGamepass(data, g), () -> {
                    viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.3f);
                    Text.send(plugin, viewer, "<green>You bought <gold><pass></gold>! It's active right now.", Text.ph("pass", g.name()));
                });
            });
        }
        petSlot(data, index);
    }

    /** Pet Slots: bought one at a time with Credits, up to 8. The only place to buy them. */
    private void petSlot(PlayerData data, int index) {
        var pets = plugin.pets();
        int have = pets.baseSlots(data);
        int price = pets.nextSlotPrice(data);
        int rank = pets.rankSlots(data);
        List<String> desc = new ArrayList<>(List.of("<gray>One more pet slot: equip more pets at once.",
                "<gray>Bought slots: <white>" + have + "<dark_gray>/" + com.abyssalgens.pet.PetManager.BUY_SLOTS,
                "<dark_gray>Every slot costs the same.",
                "<dark_gray>Ranks add their own slots on top."));
        if (rank > 0) desc.add("<gray>Your rank: <white>+" + rank + " <gray>(total <white>" + pets.slots(data) + "<gray>)");
        List<String> state = price < 0 ? List.of("<green><bold>✔ ALL SLOTS UNLOCKED") : buyState(data, "pet_slot", price);
        ItemStack item = pkg(Material.LEAD, (price < 0 ? "<green>" : "<gold>") + "<bold>Pet Slot", "Gamepass", desc,
                price, price < 0 ? null : "(slot " + (have + 1) + ")", "Permanent", state, price < 0);
        place(index, item, e -> {
            if (price < 0) {
                deny();
                return;
            }
            buyClick(data, "pet_slot", price, () -> pets.buySlot(data), () -> {
                pets.equipBest(data);
                viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.3f);
                Text.send(plugin, viewer, "<green>Unlocked pet slot <gold><n></gold>! Your best pets were equipped.",
                        Text.ph("n", pets.slots(data)));
            });
        });
    }

    // ------------------------------------------------------------------ bundles

    /** The Gamepass Bundle: every gamepass you don't have yet, bought at once for 30% off. */
    private void bundles(PlayerData data) {
        Store store = plugin.store();
        List<Store.Gamepass> missing = store.bundleMissing(data);
        long full = store.bundleFullPrice(data);
        long price = store.bundlePrice(data);
        int off = (int) Math.round(store.bundleDiscount() * 100);
        List<String> desc = new ArrayList<>();
        desc.add("<gray>Every gamepass at once, <green><bold>" + off + "% off<gray>!");
        desc.add("");
        desc.add("<" + ACCENT + ">| <white><bold>You get");
        for (Store.Gamepass g : missing) desc.add("<" + ACCENT + ">|  <gold>" + g.name() + " <dark_gray>(<st>" + Format.full(g.price()) + "</st>)");
        if (missing.isEmpty()) desc.add("<" + ACCENT + ">|  <green>You own every gamepass!");
        if (!missing.isEmpty()) {
            desc.add("");
            desc.add("<gray>Normal price: <dark_gray><st>" + Format.full(full) + " Celestial Jade</st>");
            desc.add("<gray>You save: <green>" + Format.full(full - price) + " Celestial Jade");
            desc.add("<dark_gray>Only the gamepasses you don't own are counted.");
        }
        List<String> state = missing.isEmpty() ? List.of("<green><bold>✔ ALL OWNED")
                : missing.size() < 2 ? List.of("<gray>Only 1 gamepass left:", "<gray>buy it in the Gamepasses category.")
                : buyState(data, "bundle", price);
        boolean can = missing.size() >= 2;
        ItemStack item = pkg(Material.CHEST_MINECART, "<#FF5C8A><bold>Gamepass Bundle", "Bundle", desc,
                can ? price : -1, can ? "(" + off + "% off)" : null, "Permanent", state, can);
        set(22, item, e -> {
            if (!can) {
                deny();
                return;
            }
            buyClick(data, "bundle", price, () -> store.buyBundle(data), () -> {
                viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1.2f);
                Text.send(plugin, viewer, "<green>You bought the <#FF5C8A>Gamepass Bundle<green>! Every gamepass is active right now.");
                Bukkit.broadcast(Text.parse("<white><player> <gray>bought the <#FF5C8A>Gamepass Bundle<gray>! <dark_gray>(/store)",
                        Text.ph("player", viewer.getName())));
            });
        });
    }

    // ------------------------------------------------------------------ global boosters

    private void boosters(PlayerData data) {
        var global = plugin.boosters();
        if (global == null) return;
        // individual boosters first (2x then 3x per reward), then the Everything boosters
        List<com.abyssalgens.store.GlobalBoosters.Booster> list = new ArrayList<>(global.boosters());
        list.sort(java.util.Comparator.comparing((com.abyssalgens.store.GlobalBoosters.Booster b) -> b.id().startsWith("everything"))
                .thenComparingInt(b -> b.slot()));
        int index = 0;
        for (var b : list) {
            long left = global.remaining(b);
            List<String> desc = new ArrayList<>();
            desc.add("<gray>Gives <white>EVERY player<gray> on the server");
            desc.add("<" + b.color() + ">" + b.label() + " <gray>for <white>" + Format.compact(b.minutes()) + " minutes<gray>.");
            desc.add("<gray>Shows on everyone's boss bar with your name!");
            if (left > 0) {
                desc.add("");
                desc.add("<green>● Running: <white>" + com.abyssalgens.store.GlobalBoosters.time(left) + " <gray>left");
                desc.add("<gray>Buying it now <white>adds<gray> " + Format.compact(b.minutes()) + " minutes.");
            }
            ItemStack item = pkg(b.icon(), b.name() + " <white>Booster <gray>(Global)", "Booster", desc, b.price(), null,
                    "Booster (" + Format.compact(b.minutes()) + " min)", buyState(data, b.id(), b.price()), left > 0);
            place(index++, item, e -> buyClick(data, b.id(), b.price(), () -> global.buy(data, viewer, b), () -> { }));
        }
    }

    // ------------------------------------------------------------------ crate keys

    private void keys(PlayerData data) {
        int index = 0;
        for (var key : plugin.crates().keys()) {
            if (key.storePrice() <= 0) continue;
            String id = "key:" + key.id();
            List<String> desc = new ArrayList<>(key.about());
            if (!desc.isEmpty()) desc.add("");
            desc.add("<gray>You have: <white>" + Format.full(data.keys(key.id())));
            desc.add("<dark_gray>Right-click it in /crates to see the prizes.");
            ItemStack item = pkg(key.icon(), key.styled() + " <white>Key", "Crate Key", desc, key.storePrice(), null,
                    "Item", buyState(data, id, key.storePrice()), true);
            place(index++, item, e -> buyClick(data, id, key.storePrice(), () -> plugin.crates().buy(data, key), () -> {
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.4f);
                Text.send(plugin, viewer, "<gray>Bought a " + key.styled() + " <gray>key! Open it in <white>/crates<gray>.");
            }));
        }
        if (index == 0) {
            set(22, Items.icon(Material.BARRIER, "<gray>No keys for sale right now", List.of()));
        }
    }
}
