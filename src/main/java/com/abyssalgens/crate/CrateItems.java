package com.abyssalgens.crate;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.ability.Ability;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import io.papermc.paper.datacomponent.DataComponentTypes;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 22A: crate prizes as items. Potions, Perk Tickets, ranks, abilities and Gen Slots won from crates go into your
 * inventory (custom textures with the pack) and are used with a right-click: in your hand, or on the item in your
 * inventory. Shift-right-click uses the whole stack; Perk Tickets and Gen Slots always claim the whole stack.
 * An Ability Crate gives one ability voucher (one you don't own), which you right-click to claim.
 *
 * The item keeps what it is in its PDC (key "crate_item"):
 *   potion|REWARD|multi|minutes, tickets|n, trank|rank|minutes, rank|rank, abox, ability|id, slots|n
 */
public final class CrateItems implements Listener {

    private static final String LINE = "<dark_gray><strikethrough>                         </strikethrough>";

    private final AbyssalGens plugin;
    private final NamespacedKey key;
    private final Map<UUID, Long> lastUse = new HashMap<>();

    public CrateItems(AbyssalGens plugin) {
        this.plugin = plugin;
        this.key = new NamespacedKey(plugin, "crate_item");
    }

    // ------------------------------------------------------------------ prizes -> items

    /** The item spec for a prize, or null when the prize isn't given as an item. */
    public String spec(Crates.Prize p) {
        return switch (p.type()) {
            case POTION -> "potion|" + p.reward() + "|" + num(p.multi()) + "|" + num(p.minutes());
            case PERK_TICKETS -> "tickets|" + Math.max(1, p.amount());
            case SEASONAL_RANK -> "trank|" + p.rank() + "|" + num(p.minutes());
            case STORE_RANK -> "rank|" + p.rank();
            case ABILITY -> p.ability() == null || p.ability().equals("random") ? "abox" : "ability|" + p.ability();
            case GEN_SLOTS -> "slots|" + Math.max(1, p.amount());
            case RING_BOX -> "ringbox|" + Math.max(1, p.amount());
            default -> null;
        };
    }

    /** Gives the prize as an item. Returns the chat line, or null if this prize isn't an item. */
    public String giveFor(Player player, Crates.Prize p) {
        String spec = spec(p);
        if (spec == null) return null;
        // 22B: potions can go straight into the Booster Backpack
        PlayerData data = plugin.data().get(player.getUniqueId());
        PlayerData.StoredBooster stored = booster(spec);
        if (stored != null && data != null && data.on(com.abyssalgens.data.Toggle.BOOSTERS_TO_BACKPACK)) {
            data.storeBooster(stored, 1);
            return label(spec) + " <dark_gray>(in your /boosterbackpack)";
        }
        ItemStack item = item(spec);
        if (item == null) return null;
        give(player, item);
        return label(spec) + " <dark_gray>(item: right-click to use)";
    }

    /** The resource-pack look for a prize (crate preview), or null. */
    public String model(Crates.Prize p) {
        String spec = spec(p);
        return spec == null ? null : model(spec.split("\\|"));
    }

    /** Puts the item in the player's inventory; what doesn't fit drops at their feet, only they can pick it up. */
    public void give(Player player, ItemStack item) {
        var left = player.getInventory().addItem(item);
        if (left.isEmpty()) return;
        for (ItemStack rest : left.values()) {
            Item drop = player.getWorld().dropItem(player.getLocation(), rest);
            drop.setOwner(player.getUniqueId());
            drop.setCanMobPickup(false);
        }
        Text.send(plugin, player, "<red>Your inventory is full: the prize dropped at your feet.");
    }

    // ------------------------------------------------------------------ the items

    /** Builds the item for a spec (null if the spec is broken). */
    public ItemStack item(String spec) {
        String[] s = spec.split("\\|");
        List<String> lore = new ArrayList<>();
        lore.add(LINE);
        String name;
        Material base = Material.PAPER;
        boolean glow = true;
        switch (s[0]) {
            case "potion" -> {
                if (s.length < 4) return null;
                double multi = dbl(s[2]), minutes = dbl(s[3]);
                Reward r = Reward.parse(s[1]);
                String what = r == null ? "<gradient:#FF80AB:#B388FF>all rewards</gradient>" : r.tag() + r.displayName();
                name = Crates.potionName(s[1], multi);
                base = Material.POTION;
                glow = false;
                lore.add("<gray>Boosts " + what + " <white>x" + Format.compact(multi) + " <gray>for <white>" + Format.compact(minutes) + "m<gray>.");
                lore.add("<gray>The same potion again adds more time.");
                lore.add("<gray>Only the strongest potion of each reward counts.");
            }
            case "tickets" -> {
                int n = s.length > 1 ? (int) dbl(s[1]) : 1;
                name = "<light_purple><bold>" + n + " Perk Ticket" + (n == 1 ? "" : "s") + " Voucher";
                lore.add("<gray>Gives <light_purple>" + n + " Perk Ticket" + (n == 1 ? "" : "s") + "<gray> for the");
                lore.add("<gray>Tool Perks roller (right-click your tool).");
            }
            case "trank", "rank" -> {
                var rank = s.length > 1 ? plugin.store().rank(s[1]) : null;
                if (rank == null) return null;
                boolean temp = s[0].equals("trank");
                name = rank.styled() + " <white><bold>Rank Voucher" + (temp ? " <gray>(" + Crates.durationText(s.length > 2 ? dbl(s[2]) : 10080) + ")" : "");
                lore.add(temp ? "<gray>Gives you the " + rank.styled() + " <gray>rank for <white>" + Crates.durationText(s.length > 2 ? dbl(s[2]) : 10080) + "<gray>."
                        : "<gray>Gives you the " + rank.styled() + " <gray>rank <white>for good<gray>.");
                lore.add(temp ? "<gray>Claiming another adds more time." : "<gray>Only if it's better than the rank you have.");
                lore.add(temp ? "<gray>If you own it or better: <light_purple>Perk Tickets<gray>." : "<gray>Otherwise: <#FFD54F>⛃ Celestial Jade<gray>.");
            }
            case "abox" -> {
                name = "<gradient:#FF6D00:#C77DFF><bold>Ability Crate</gradient>";
                lore.add("<gray>Right-click to open: you get one");
                lore.add("<gray>random <#FF6D00>Ability Voucher <gray>for an");
                lore.add("<gray>ability you don't own yet.");
                lore.add("<dark_gray>Own them all? You get a copy of one");
                lore.add("<dark_gray>to trade to another player.");
            }
            case "ability" -> {
                Ability a = s.length > 1 ? Ability.parse(s[1]) : null;
                if (a == null) return null;
                name = a.styled() + " <white><bold>Ability Voucher";
                lore.add("<gray>Unlocks the " + a.mode.display() + " ability " + a.styled() + "<gray>.");
                for (String d : a.description()) lore.add("<dark_gray>" + d);
                lore.add("<gray>Equip it in <white>/abilities<gray>.");
                lore.add("<dark_gray>Already own it? Keep it as a copy and");
                lore.add("<dark_gray>trade it to someone who doesn't.");
            }
            case "slots" -> {
                int n = s.length > 1 ? (int) dbl(s[1]) : 1;
                name = "<#5EE6B0><bold>+" + n + " Gen Slot" + (n == 1 ? "" : "s") + " Voucher";
                lore.add("<gray>Gives you <#5EE6B0>" + n + " more Generator Slot" + (n == 1 ? "" : "s") + "<gray>,");
                lore.add("<gray>so you can place more gens.");
            }
            case "ringbox" -> {
                int tier = s.length > 1 ? (int) dbl(s[1]) : 1;
                var rings = plugin.rings();
                name = rings.boxName(tier);
                base = com.abyssalgens.ring.Rings.boxIcon(tier);
                lore.add("<gray>Right-click to open: you get");
                lore.add("<gray>" + rings.boxText(tier) + "<gray>.");
                lore.add("<dark_gray>Its type is random (Spirit Stones, Qi, Spirit Pearls ...).");
                lore.add("<dark_gray>It goes into /rings, and is equipped if a slot is free.");
            }
            default -> {
                return null;
            }
        }
        boolean wholeStack = s[0].equals("tickets") || s[0].equals("slots");
        lore.add(LINE);
        lore.add(wholeStack ? "<yellow>➜ Right-click to claim them all" : "<yellow>➜ Right-click to " + (s[0].equals("potion") ? "drink"
                : s[0].equals("abox") || s[0].equals("ringbox") ? "open" : "claim"));
        if (!wholeStack) lore.add("<yellow>➜ Shift-right-click: the whole stack");
        lore.add("<dark_gray>Works in your hand or in your inventory.");

        ItemStack item = Items.icon(base, name, lore, glow);
        String model = model(s);
        if (model != null) plugin.models().apply(item, model);
        if (base == Material.POTION) {
            // a look, not a drink: no drinking animation, and it stacks to 64
            item.unsetData(DataComponentTypes.CONSUMABLE);
            Reward r = Reward.parse(s[1]);
            item.editMeta(PotionMeta.class, m -> m.setColor(potionColor(r)));
        }
        item.editMeta(m -> {
            m.setMaxStackSize(64);
            m.getPersistentDataContainer().set(key, PersistentDataType.STRING, spec);
        });
        return item;
    }

    private String model(String[] s) {
        var models = plugin.models();
        return switch (s[0]) {
            case "potion" -> {
                Reward r = s.length > 1 ? Reward.parse(s[1]) : null;
                yield models.crateItem("crate_potion_" + (r == null ? "all" : r.name().toLowerCase(Locale.ROOT)));
            }
            case "tickets" -> models.crateItem("voucher_perk_tickets");
            case "trank" -> models.crateItem("voucher_temprank_" + (s.length > 1 ? s[1] : "disciple"));
            case "rank" -> models.crateItem("voucher_rank_" + (s.length > 1 ? s[1] : "disciple"));
            case "abox" -> models.crateItem("voucher_ability_box");
            case "ability" -> models.ability(s.length > 1 ? s[1] : null);
            case "slots" -> models.crateItem("voucher_gen_slots");
            default -> null;
        };
    }

    /** The chat text for a won item. */
    private String label(String spec) {
        String[] s = spec.split("\\|");
        return switch (s[0]) {
            case "potion" -> Crates.potionName(s[1], dbl(s[2])) + " <dark_gray>(" + Format.compact(dbl(s[3])) + "m)";
            case "tickets" -> "<light_purple>" + s[1] + " Perk Ticket" + (s[1].equals("1") ? "" : "s");
            case "trank", "rank" -> {
                var r = plugin.store().rank(s[1]);
                yield (r == null ? s[1] : r.styled()) + " <white>Rank Voucher" + (s[0].equals("trank") ? " <gray>(" + Crates.durationText(dbl(s[2])) + ")" : "");
            }
            case "abox" -> "<gradient:#FF6D00:#C77DFF>Ability Crate</gradient>";
            case "ability" -> {
                Ability a = Ability.parse(s[1]);
                yield (a == null ? s[1] : a.styled()) + " <white>Ability Voucher";
            }
            case "slots" -> "<#5EE6B0>+" + s[1] + " Gen Slot" + (s[1].equals("1") ? "" : "s");
            case "ringbox" -> plugin.rings().boxName((int) dbl(s[1]));
            default -> spec;
        };
    }

    private static Color potionColor(Reward r) {
        if (r == null) return Color.fromRGB(0xFF80AB);
        return switch (r.name()) {
            case "MONEY" -> Color.fromRGB(0x3DDC84);
            case "TOKENS" -> Color.fromRGB(0x4FC3F7);
            case "PEARLS" -> Color.fromRGB(0xC77DFF);
            case "XP" -> Color.fromRGB(0x9CF250);
            case "SHARDS" -> Color.fromRGB(0xFF5C8A);
            default -> Color.fromRGB(0xFFD54F);
        };
    }

    // ------------------------------------------------------------------ 22B: the Booster Backpack

    /** The stored booster a potion spec stands for, or null if it isn't a potion. */
    public static PlayerData.StoredBooster booster(String spec) {
        if (spec == null || !spec.startsWith("potion|")) return null;
        String[] s = spec.split("\\|");
        if (s.length < 4) return null;
        return new PlayerData.StoredBooster(s[1], dbl(s[2]), dbl(s[3]));
    }

    /** The potion item spec for a stored booster. */
    public static String potionSpec(PlayerData.StoredBooster b) {
        return "potion|" + b.reward() + "|" + num(b.multi()) + "|" + num(b.minutes());
    }

    /** Moves every crate potion in the player's inventory into the backpack. Returns how many. */
    public long depositAll(Player player, PlayerData data) {
        long moved = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack it = inv.getItem(i);
            PlayerData.StoredBooster b = booster(specOf(it));
            if (b == null) continue;
            data.storeBooster(b, it.getAmount());
            moved += it.getAmount();
            inv.setItem(i, null);
        }
        return moved;
    }

    /** Takes up to `amount` out of the backpack as items; only what fits. Returns how many came out. */
    public long withdraw(Player player, PlayerData data, PlayerData.StoredBooster b, long amount) {
        long n = Math.min(amount, data.stored(b));
        if (n <= 0) return 0;
        long given = 0;
        while (given < n) {
            int part = (int) Math.min(64, n - given);
            ItemStack stack = item(potionSpec(b));
            if (stack == null) break;
            stack.setAmount(part);
            int left = player.getInventory().addItem(stack).values().stream().mapToInt(ItemStack::getAmount).sum();
            given += part - left;
            if (left > 0) break;
        }
        data.takeBooster(b, given);
        return given;
    }

    public String specOf(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(key, PersistentDataType.STRING);
    }

    // ------------------------------------------------------------------ using them

    /** Uses `count` of the item; returns how many were used up. */
    private int use(Player player, String spec, int count) {
        PlayerData data = plugin.data().get(player.getUniqueId());
        if (data == null || count <= 0) return 0;
        String[] s = spec.split("\\|");
        Crates crates = plugin.crates();
        List<String> lines = new ArrayList<>();
        int used = 0;
        try {
            for (int i = 0; i < count; i++) {
                switch (s[0]) {
                    case "abox" -> {
                        Ability a = crates.pickAbility(data, "random");
                        if (a == null) {
                            // 23A: you own every ability: a tradeable copy of a random one, no Credits
                            Ability[] all = Ability.values();
                            Ability copy = all[java.util.concurrent.ThreadLocalRandom.current().nextInt(all.length)];
                            give(player, item("ability|" + copy.id()));
                            lines.add(copy.styled() + " <white>Ability Voucher <dark_gray>(a copy to trade: you own every ability)");
                        } else {
                            give(player, item("ability|" + a.id()));
                            lines.add(a.styled() + " <white>Ability Voucher <dark_gray>(right-click it to claim)");
                        }
                    }
                    case "potion" -> {
                        data.addPotion(s[1], dbl(s[2]), Math.round(dbl(s[3]) * 60_000));
                        lines.add(label(spec));
                    }
                    case "tickets" -> lines.add(crates.apply(player, data, amountPrize(Crates.Type.PERK_TICKETS, (int) dbl(s[1]))));
                    case "slots" -> lines.add(crates.apply(player, data, amountPrize(Crates.Type.GEN_SLOTS, (int) dbl(s[1]))));
                    case "ringbox" -> lines.add(crates.apply(player, data, amountPrize(Crates.Type.RING_BOX, (int) dbl(s[1]))));
                    case "trank" -> lines.add(crates.apply(player, data, new Crates.Prize(Crates.Type.SEASONAL_RANK, 1, "ALL", 1,
                            dbl(s[2]), 1, 0, s[1], "", "", 1, "random")));
                    case "rank" -> lines.add(crates.apply(player, data, new Crates.Prize(Crates.Type.STORE_RANK, 1, "ALL", 1,
                            0, 1, 0, s[1], "", "", 1, "random")));
                    case "ability" -> {
                        // 23A: an ability you already own stays a voucher you can trade, no Credits
                        Ability a = Ability.parse(s[1]);
                        if (a != null && data.hasAbility(a.id())) {
                            if (used == 0) {
                                player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
                                Text.send(plugin, player, "<gray>You already own " + a.styled() + "<gray>. This voucher is a <white>copy<gray>: "
                                        + "trade it to a player who doesn't have it.");
                            }
                            return used;
                        }
                        lines.add(crates.apply(player, data, prize(Crates.Type.ABILITY, s[1])));
                    }
                    default -> { return used; }
                }
                used++;
            }
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Could not use crate item '" + spec + "': " + e.getMessage());
        }
        if (used == 0) return 0;
        plugin.multipliers().invalidate(data);
        player.playSound(player.getLocation(), s[0].equals("potion") ? Sound.ENTITY_GENERIC_DRINK : Sound.ENTITY_PLAYER_LEVELUP, 0.7f, 1.3f);
        if (lines.size() == 1) {
            Text.send(plugin, player, "<gray>" + (s[0].equals("potion") ? "You drank: " : s[0].equals("abox") ? "You opened an Ability Crate: "
                    : s[0].equals("ringbox") ? "You opened a " + label(spec) + "<gray>: " : "Claimed: ") + lines.get(0));
        } else {
            // the same results grouped: "3x +x2 Money Potion (15m)"
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (String l : lines) counts.merge(l, 1, Integer::sum);
            Text.send(plugin, player, "<gray>You used <white>" + used + "x " + label(spec) + "<gray>:");
            int shown = 0;
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                if (shown++ >= 8) {
                    player.sendMessage(Text.parse("<dark_gray>  ... and more"));
                    break;
                }
                player.sendMessage(Text.parse("<dark_gray>  ▪ " + (e.getValue() > 1 ? "<white>" + e.getValue() + "x " : "") + e.getKey()));
            }
        }
        return used;
    }

    /** How many of a stack one right-click uses. */
    private static int countFor(String spec, int stack, boolean shift) {
        return shift || spec.startsWith("tickets|") || spec.startsWith("slots|") ? stack : 1;
    }

    private boolean throttled(Player player) {
        long now = System.currentTimeMillis();
        Long last = lastUse.put(player.getUniqueId(), now);
        return last != null && now - last < 200;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        EquipmentSlot hand = event.getHand();
        if (hand == null) return;
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItem(hand);
        String spec = specOf(held);
        if (spec == null) return;
        event.setCancelled(true);
        event.setUseItemInHand(Event.Result.DENY);
        event.setUseInteractedBlock(Event.Result.DENY);
        if (throttled(player)) return;
        int used = use(player, spec, countFor(spec, held.getAmount(), player.isSneaking()));
        if (used <= 0) return;
        // the stack may have moved while giving items, so take from the same hand again
        ItemStack now = player.getInventory().getItem(hand);
        if (spec.equals(specOf(now))) {
            now.setAmount(now.getAmount() - used);
            player.getInventory().setItem(hand, now.getAmount() <= 0 ? null : now);
        }
    }

    /** Right-click the item in your own inventory screen. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClick() != ClickType.RIGHT && event.getClick() != ClickType.SHIFT_RIGHT) return;
        if (event.getClickedInventory() != player.getInventory()) return;
        InventoryType top = event.getView().getTopInventory().getType();
        if (top != InventoryType.CRAFTING) return;
        if (event.getCursor() != null && !event.getCursor().getType().isAir()) return;
        ItemStack clicked = event.getCurrentItem();
        String spec = specOf(clicked);
        if (spec == null) return;
        event.setCancelled(true);
        if (throttled(player)) return;
        int slot = event.getSlot();
        int count = countFor(spec, clicked.getAmount(), event.getClick() == ClickType.SHIFT_RIGHT);
        // take them out first, so items given while using them can use the slot
        ItemStack rest = clicked.clone();
        rest.setAmount(clicked.getAmount() - count);
        player.getInventory().setItem(slot, rest.getAmount() <= 0 ? null : rest);
        int used = use(player, spec, count);
        if (used < count) {
            ItemStack back = clicked.clone();
            back.setAmount(count - used);
            give(player, back);
        }
        plugin.getServer().getScheduler().runTask(plugin, player::updateInventory);
    }

    @EventHandler(ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        if (specOf(event.getItem()) != null) event.setCancelled(true);
    }

    // ------------------------------------------------------------------ helpers

    private static Crates.Prize prize(Crates.Type type, String ability) {
        return new Crates.Prize(type, 1, "ALL", 1, 0, 1, 0, "", "", "", 1, ability);
    }

    private static Crates.Prize amountPrize(Crates.Type type, int amount) {
        return new Crates.Prize(type, 1, "ALL", 1, 0, Math.max(1, amount), 0, "", "", "", amount, "random");
    }

    private static String num(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    private static double dbl(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
