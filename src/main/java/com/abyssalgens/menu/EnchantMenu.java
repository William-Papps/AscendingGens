package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.currency.Currency;
import com.abyssalgens.currency.Reward;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.enchant.Enchant;
import com.abyssalgens.enchant.EnchantKind;
import com.abyssalgens.enchant.EnchantPrestige;
import com.abyssalgens.gameplay.RewardEngine;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import com.ascendinggens.enchant.EnchantTooltip;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The enchantment shop. Top row: the three tools. Below: every enchant of that tool on one page, in the order it
 * unlocks. Top right: all enchant animations on / off. Bottom row: the Omnitool's other menus, the filter, proc
 * messages and your Qi.
 * Left-click = +1 level, shift-click = as many as you can afford, right-click = the upgrade page (amounts, enchant
 * prestige, proc message, animation). Prices, levels and requirements come from {@link Enchant}; this class only shows them.
 */
public final class EnchantMenu extends Menu {

    private static final int[] MODE_SLOTS = {2, 4, 6};
    /** Four rows of seven; a tool with more enchants (custom enchants.yml) gets pages. */
    private static final int COLUMNS = 7, PER_PAGE = 4 * COLUMNS;
    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    /** What the grid shows. */
    private enum Show {
        ALL("All enchants"), UNLOCKED("Unlocked"), READY("Can upgrade now");
        final String label;
        Show(String label) { this.label = label; }
    }

    /** Where an enchant stands for this player: it picks the colour, the badge on the icon and the action lines. */
    private enum State {
        LOCKED("<red>", "locked"), TOO_EXPENSIVE("<white>", null), READY("<green>", "ready"), MAXED("<gold>", "max");
        final String color, badge;
        State(String color, String badge) { this.color = color; this.badge = badge; }
    }

    private ToolMode mode;
    private Show show = Show.ALL;
    private int page;

    public EnchantMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 6, plugin.models().gui().title("enchants", "Enchants"), Text.parse("<dark_aqua>Enchants"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        double discount = plugin.rewards().mods(data, mode).discount();
        drawModes(data);
        drawAnimationButton();

        // the order it unlocks (the registry's tier and kind order breaks ties)
        List<Enchant> list = new ArrayList<>(plugin.enchants().enchants(mode));
        list.sort(java.util.Comparator.comparingInt(Enchant::prestige));
        list.removeIf(e -> {
            State s = state(data, e, discount);
            return show == Show.READY ? s != State.READY : show == Show.UNLOCKED && s == State.LOCKED;
        });
        int pages = Math.max(1, (list.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < list.size(); i++) {
            Enchant e = list.get(page * PER_PAGE + i);
            set(10 + i / COLUMNS * 9 + i % COLUMNS, icon(data, e, discount), click -> press(click, e));
        }
        if (list.isEmpty()) {
            set(22, Items.icon(Material.GRAY_DYE, "<white>Nothing to show", List.of(
                    "<gray>You can't afford an upgrade right now.", "<gray>Change the filter to see every enchant.")));
        }
        if (page > 0) {
            set(46, Items.icon(Material.SPECTRAL_ARROW, "<white>Previous Page <dark_gray>(" + page + "/" + pages + ")", List.of()),
                    ev -> { click(); page--; redraw(); });
        }
        if (page < pages - 1) {
            set(52, Items.icon(Material.SPECTRAL_ARROW, "<white>Next Page <dark_gray>(" + (page + 2) + "/" + pages + ")", List.of()),
                    ev -> { click(); page++; redraw(); });
        }
        drawButtons(data);
    }

    private static State state(PlayerData data, Enchant e, double discount) {
        int level = data.enchant(e.id());
        if (data.prestige() < e.prestige()) return State.LOCKED;
        if (level >= e.max()) return State.MAXED;
        return data.get(Currency.TOKENS) >= e.priceFor(level, 1, discount) ? State.READY : State.TOO_EXPENSIVE;
    }

    // ------------------------------------------------------------------ top row: the tools

    private void drawModes(PlayerData data) {
        ToolMode[] modes = ToolMode.values();
        for (int i = 0; i < modes.length && i < MODE_SLOTS.length; i++) {
            ToolMode m = modes[i];
            boolean viewing = m == mode;
            boolean held = data.mode() == m;
            double discount = plugin.rewards().mods(data, m).discount();
            List<Enchant> all = plugin.enchants().enchants(m);
            long owned = all.stream().filter(e -> data.enchant(e.id()) > 0).count();
            long ready = all.stream().filter(e -> state(data, e, discount) == State.READY).count();
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Earns " + switch (m) {
                case PICKAXE -> "<#4FC3F7>Qi";
                case HOE -> "<#B388FF>Insight";
                case ROD -> "<#C77DFF>Spirit Pearls";
            } + " <gray>at the <white>" + m.area());
            lore.add("");
            lore.add("<gray>Owned: <white>" + owned + "<dark_gray>/" + all.size());
            lore.add("<gray>Can upgrade now: " + (ready > 0 ? "<green>" : "<white>") + ready);
            lore.add("");
            if (held) lore.add("<green>✔ Your Omnitool is in this mode");
            if (viewing && !held) lore.add("<yellow>Click <gray>to switch your Omnitool");
            if (!viewing) lore.add("<yellow>Click <gray>to view" + (held ? "" : " and switch your Omnitool"));
            String name = (viewing ? "<aqua><bold>" : "<white>") + m.display() + " Enchants";
            ItemStack tab = plugin.models().packOn()
                    ? flat(Items.icon(Material.IRON_PICKAXE, name, lore), plugin.models().crateItem("shop_tab_" + m.key() + (viewing ? "_on" : "")))
                    : plugin.tools().skinIcon(plugin.toolUpgrades().worn(data, m), name, lore, viewing);
            set(MODE_SLOTS[i], tab, e -> {
                click();
                if (data.mode() != m) plugin.tools().setMode(viewer, m, true);
                mode = m;
                page = 0;
                redraw();
            });
        }
    }

    /** The old Attributes button text: your currencies and this tool's bonuses (shown in the Abilities menu now). */
    public static List<String> attributes(AbyssalGens plugin, PlayerData data, ToolMode mode) {
        RewardEngine.Mods mods = plugin.rewards().mods(data, mode);
        double discount = mods.discount();
        List<String> attributes = new ArrayList<>();
        attributes.add(LINE);
        for (Currency c : Currency.values()) {
            attributes.add(c.tag() + c.symbol() + " <gray>" + c.displayName() + ": <white>" + Format.compact(data.get(c)));
        }
        attributes.add("");
        attributes.add("<gray>" + mode.display() + " bonuses:");
        boolean any = false;
        for (Reward r : Reward.values()) {
            double b = mods.boost(r);
            if (b <= 0) continue;
            any = true;
            attributes.add(" <dark_gray>• " + r.tag() + r.displayName() + " <white>+" + Format.full(Math.round(b * 10) / 10.0) + "%");
        }
        if (mods.enchantMulti() > 0) {
            any = true;
            attributes.add(" <dark_gray>• <aqua>Enchant Multi <white>+" + Format.full(Math.round(mods.enchantMulti() * 1000) / 10.0)
                    + "% <dark_gray>(procs more often)");
        }
        if (mods.lure() > 0) {
            any = true;
            attributes.add(" <dark_gray>• <aqua>Bite speed <white>+" + Format.full(Math.round(mods.lure() * 10) / 10.0) + "%");
        }
        if (discount > 0) {
            any = true;
            attributes.add(" <dark_gray>• <green>Enchant discount <white>" + Format.full(discount * 100) + "%");
        }
        if (!any) attributes.add(" <dark_gray>None yet - buy some enchants!");
        attributes.add(LINE);
        return attributes;
    }

    // ------------------------------------------------------------------ bottom row

    private void drawButtons(PlayerData data) {
        set(45, Items.icon(Material.ARROW, "<white>Main Menu", List.of()), e -> {
            click();
            new MainMenu(plugin, viewer).open();
        });

        var up = plugin.toolUpgrades();
        int toolLevel = data.toolLevel(mode);
        List<String> toolLore = new ArrayList<>();
        toolLore.add("<gray>Better tools, bigger multis.");
        toolLore.add("");
        toolLore.add("<gray>Now: " + up.skins(mode).get(up.skinIndex(mode, toolLevel)).styled()
                + " <gray>Tier <white>" + up.tierOn(mode, toolLevel) + "<dark_gray>/" + com.abyssalgens.tool.ToolUpgrades.TIERS_PER_TOOL);
        for (Reward r : up.boosts(mode)) {
            toolLore.add("<gray>" + r.displayName() + ": " + r.tag() + "x" + Format.compact(up.multi(mode, toolLevel, r)));
        }
        if (toolLevel < up.maxLevel(mode)) toolLore.add("<gray>Next tier: <#3DDC84>◆ " + Format.compact(up.price(data, mode, toolLevel + 1)));
        toolLore.add("");
        toolLore.add("<yellow>Click <gray>to open");
        set(47, Items.icon(Material.ANVIL, "<#FFD54F><bold>Tool Upgrades", toolLore), e -> {
            click();
            new ToolUpgradeMenu(plugin, viewer, mode).open();
        });

        var equipped = com.abyssalgens.ability.Ability.parse(data.equippedAbility(mode));
        List<String> abilityLore = new ArrayList<>();
        abilityLore.add("<gray>Won from the <#FFD740>Monthly Crate<gray>.");
        abilityLore.add("<gray>The equipped one fires by itself.");
        abilityLore.add("");
        for (var a : com.abyssalgens.ability.Ability.of(mode)) {
            abilityLore.add((data.hasAbility(a.id()) ? "<green>✔ " : "<red>✘ ") + a.styled() + (a == equipped ? " <gray>(equipped)" : ""));
        }
        abilityLore.add("");
        abilityLore.add("<yellow>Click <gray>to open <dark_gray>(also your Attributes)");
        set(48, Items.icon(Material.BLAZE_POWDER, "<#FF9E40><bold>Abilities", abilityLore), e -> {
            click();
            new AbilityMenu(plugin, viewer, mode).open();
        });

        List<String> filter = new ArrayList<>();
        for (Show s : Show.values()) filter.add(s == show ? "<green>▶ " + s.label : "<gray>   " + s.label);
        filter.add("");
        filter.add("<yellow>Click <gray>to change");
        set(49, Items.icon(Material.HOPPER, "<white><bold>Filter", filter), e -> {
            click();
            show = Show.values()[(show.ordinal() + (e.isRightClick() ? Show.values().length - 1 : 1)) % Show.values().length];
            page = 0;
            redraw();
        });

        com.abyssalgens.perk.Perks.Rolled perk = plugin.perks().equipped(data, mode);
        set(50, Items.icon(Material.EMERALD, "<green><bold>Perks", List.of(
                "<gray>Roll a bonus with <light_purple>Perk Tickets<gray>.",
                "",
                "<gray>Current: " + (perk == null ? "<white>None" : plugin.perks().display(perk)),
                "<gray>Tickets: <white>" + data.perkRolls(),
                "",
                "<yellow>Click <gray>to open")), e -> {
            click();
            new PerkMenu(plugin, viewer, mode).open();
        });

        drawProcButton(data);
        set(53, qi(data));
    }

    /** Your Qi, the currency every enchant costs. */
    static ItemStack qi(PlayerData data) {
        return Items.icon(Material.PRISMARINE_CRYSTALS, "<#4FC3F7><bold>⛃ " + Format.compact(data.get(Currency.TOKENS)) + " Qi",
                List.of("<gray>Buys enchant levels.", "<gray>Mine to earn more."));
    }

    /** 19C: proc messages on / off for every enchant; right-click turns this tool's muted enchants back on. */
    private void drawProcButton(PlayerData data) {
        boolean on = data.on(com.abyssalgens.data.Toggle.PROC_MESSAGES);
        List<String> muted = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) if (data.procMuted(e.id())) muted.add(e.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>A chat line when an enchant");
        lore.add("<gray>triggers, with what it gave you.");
        if (!muted.isEmpty()) {
            lore.add("<gray>Turned off for <white>" + muted.size() + " <gray>" + mode.display().toLowerCase()
                    + " enchant" + (muted.size() == 1 ? "" : "s") + ".");
        }
        if (!plugin.gameplay().procMessages) lore.add("<red>Turned off on this server.");
        lore.add("");
        lore.add("<yellow>Click <gray>to turn " + (on ? "off" : "on"));
        if (!muted.isEmpty()) lore.add("<yellow>Right-click <gray>to turn them all back on");
        set(51, Items.icon(on ? Material.BELL : Material.GRAY_DYE,
                "<white><bold>Proc Messages: " + (on ? "<green>On" : "<red>Off"), lore), e -> {
            click();
            if (e.isRightClick() && !muted.isEmpty()) {
                for (String id : muted) data.procMuted(id, false);
                Text.send(plugin, viewer, "<green>Proc messages are back on for every " + mode.display().toLowerCase() + " enchant.");
            } else {
                ToggleMenu.set(plugin, viewer, com.abyssalgens.data.Toggle.PROC_MESSAGES, !on);
            }
            redraw();
        });
    }

    // ------------------------------------------------------------------ animations

    /** Whether an enchant has anything to animate: a technique, or the area effect of a blast / line / chain. */
    static boolean hasAnimation(AbyssalGens plugin, Enchant e) {
        return plugin.fx() != null && (e.kind() == EnchantKind.EXPLOSION || e.kind() == EnchantKind.LAYER
                || e.kind() == EnchantKind.CHAIN || (plugin.techniques() != null && plugin.techniques().forEnchant(e.id()) != null));
    }

    /** Every enchant animation on / off; right-click turns this tool's switched-off enchants back on. */
    private void drawAnimationButton() {
        if (plugin.fx() == null) return;
        var prefs = plugin.fx().prefs(viewer.getUniqueId());
        boolean on = !prefs.enchantsOff;
        List<String> off = new ArrayList<>();
        for (Enchant e : plugin.enchants().enchants(mode)) if (prefs.enchantOff.contains(e.id())) off.add(e.id());
        List<String> lore = new ArrayList<>();
        lore.add("<gray>The effects enchants play when");
        lore.add("<gray>they trigger, other players' too.");
        if (!off.isEmpty()) {
            lore.add("<gray>Turned off for <white>" + off.size() + " <gray>" + mode.display().toLowerCase()
                    + " enchant" + (off.size() == 1 ? "" : "s") + ".");
        }
        if (plugin.fx().isOff(viewer.getUniqueId())) lore.add("<red>All effects are off (/fx on).");
        lore.add("");
        lore.add("<yellow>Click <gray>to turn all " + (on ? "off" : "on"));
        if (!off.isEmpty()) lore.add("<yellow>Right-click <gray>to reset single enchants");
        set(8, Items.icon(on ? Material.FIREWORK_ROCKET : Material.GRAY_DYE,
                "<white><bold>Animations: " + (on ? "<green>On" : "<red>Off"), lore), e -> {
            click();
            if (e.isRightClick() && !off.isEmpty()) off.forEach(prefs.enchantOff::remove);
            else prefs.enchantsOff = on;
            plugin.fx().prefsChanged(viewer.getUniqueId());
            redraw();
        });
    }

    // ------------------------------------------------------------------ enchants

    /** The enchant in the grid: what it does, level, now → next, cost and what a click does. */
    private ItemStack icon(PlayerData data, Enchant e, double discount) {
        int level = data.enchant(e.id());
        State state = state(data, e, discount);
        List<String> lore = new ArrayList<>(EnchantTooltip.wrap(EnchantTooltip.summary(e), "<gray>"));
        lore.add("");
        addLevel(lore, data, e);
        addBenefits(lore, data, e);
        String milestone = EnchantTooltip.nextMilestone(e, level);
        if (milestone != null && state != State.LOCKED) lore.add("<gray>Next milestone: <#FFD54F>" + milestone);
        lore.add("");
        switch (state) {
            case LOCKED -> {
                lore.add("<red>🔒 Unlocks at Prestige " + Format.full(e.prestige()));
                lore.add("<gray>You are at Prestige <white>" + Format.full(data.prestige()));
            }
            case MAXED -> {
                lore.add("<gold>✔ Max level");
                boolean more = EnchantPrestige.eligible(e) && data.enchantPrestige(e.id()) < EnchantPrestige.MAX;
                lore.add("<yellow>Click <gray>" + (more ? "to prestige this enchant" : "for details"));
            }
            case TOO_EXPENSIVE -> {
                double cost = e.priceFor(level, 1, discount);
                lore.add("<gray>Cost: <red>⛃ " + Format.compact(cost) + " Qi");
                lore.add("<red>✘ You need ⛃ " + Format.compact(cost - data.get(Currency.TOKENS)) + " more");
                lore.add("");
                lore.add("<yellow>Right-click <gray>for details");
            }
            case READY -> {
                lore.add("<gray>Cost: <#4FC3F7>⛃ " + Format.compact(e.priceFor(level, 1, discount)) + " Qi");
                lore.add("");
                lore.add("<yellow>Left-click <gray>+1 level");
                int most = e.maxAffordable(level, e.max() - level, data.get(Currency.TOKENS), discount);
                if (most > 1) {
                    lore.add("<yellow>Shift-click <gray>+" + Format.full(most) + " levels <dark_gray>(⛃ "
                            + Format.compact(e.priceFor(level, most, discount)) + ")");
                }
                lore.add("<yellow>Right-click <gray>to choose an amount");
            }
        }
        // without the pack the vanilla glint marks a maxed enchant; with it the icon carries a star
        return flat(Items.icon(material(e), state.color + "<bold>" + e.name(), lore, state == State.MAXED),
                plugin.models().enchant(e.id(), state.badge));
    }

    /** The enchant on its upgrade page: the full description and every milestone. */
    ItemStack detailIcon(PlayerData data, Enchant e) {
        int level = data.enchant(e.id());
        List<String> lore = new ArrayList<>(EnchantTooltip.wrap(e.description(), "<gray>"));
        lore.add("");
        lore.add("<gray>Type: <white>" + e.type().replace(" Enchant", ""));
        addLevel(lore, data, e);
        addBenefits(lore, data, e);
        if (!e.milestones().isEmpty()) {
            lore.add("");
            lore.add("<#FFD54F>Milestones");
            for (com.abyssalgens.economy.Milestone m : e.milestones()) {
                lore.add((level >= m.level() ? "<green>✔ <white>" : "<dark_gray>✘ <gray>") + "Lv " + m.level() + " " + m.name()
                        + " <dark_gray>(" + Enchant.milestoneText(m) + ")");
            }
        }
        return flat(Items.icon(material(e), (level >= e.max() ? "<gold>" : "<aqua>") + "<bold>" + e.name(), lore),
                plugin.models().enchant(e.id()));
    }

    /** Puts the pack's flat picture on an item, without the shimmer some base items (End Crystal) always have. */
    private ItemStack flat(ItemStack item, String model) {
        if (model == null || !plugin.models().packOn()) return item;
        item.editMeta(meta -> meta.setEnchantmentGlintOverride(false));
        return plugin.models().apply(item, model);
    }

    private static Material material(Enchant e) {
        return e.icon() != null ? e.icon() : Material.ENCHANTED_BOOK;
    }

    private void addLevel(List<String> lore, PlayerData data, Enchant e) {
        lore.add("<gray>Level: <white>" + Format.full(data.enchant(e.id())) + "<dark_gray>/" + Format.full(e.max()));
        int stars = data.enchantPrestige(e.id());
        if (EnchantPrestige.eligible(e) && stars > 0) {
            lore.add("<gray>Prestige: " + EnchantPrestige.stars(stars) + " <#FFD54F>+"
                    + Format.full(Math.round(stars * EnchantPrestige.PER_PRESTIGE * 100)) + "%");
        }
    }

    /** The enchant's numbers now and after one more level, then what they are worth or doing right now. */
    private void addBenefits(List<String> lore, PlayerData data, Enchant e) {
        int level = data.enchant(e.id());
        if (level <= 0) lore.add("<dark_gray>At level 1:");
        lore.addAll(EnchantTooltip.benefits(e, level, new EnchantTooltip.Factors(EnchantPrestige.factor(data, e),
                plugin.rewards().mods(data, e.mode()).enchantMulti(), plugin.enchants().boostCap())));
        if (level <= 0) return;
        String worth = payNow(data, e);
        if (worth != null) lore.add(worth);
        if (e.kind() == EnchantKind.CHARGE) {
            double secs = plugin.rewards().secondsLeft(viewer.getUniqueId(), e);
            double pct = plugin.rewards().chargeProgress(viewer.getUniqueId(), e);
            lore.add(secs > 0 ? "<#B388FF>Running: " + Format.compact(Math.ceil(secs)) + "s left"
                    : "<gray>Charge: " + bar(pct) + " <white>" + Math.round(pct * 100) + "%");
        }
        if (e.kind() == EnchantKind.KEY_FINDER) {
            var key = plugin.crates().key(e.key());
            if (key != null) lore.add("<gray>You have: <white>" + Format.full(data.keys(key.id())) + " " + key.name() + "s");
        }
        if (e.kind() == EnchantKind.MOMENTUM) {
            var m = plugin.momentum();
            lore.add("<gray>Right now: <#FF9E40>x" + Format.compact(Math.floor(m.multiplier(data, viewer.getUniqueId(), e.mode()) * 100) / 100)
                    + " <dark_gray>(" + Format.full(Math.floor(m.minutes(viewer.getUniqueId(), e.mode()) * 10) / 10)
                    + "/" + Format.full(e.power()) + " min)");
        }
    }

    /**
     * "Worth now: +2.6K Qi a proc": what one proc of a paying enchant is worth with every current multi
     * (economy overhaul: covers blasts, layers, chains, jackpots, discovery and temporary effects).
     */
    private String payNow(PlayerData data, Enchant e) {
        ToolMode mode = e.mode();
        int level = Math.max(1, data.enchant(e.id()));
        double pf = EnchantPrestige.factor(data, e) * e.milestonePower(level);
        Reward main = switch (mode) {
            case PICKAXE -> Reward.TOKENS;
            case HOE -> Reward.XP;
            case ROD -> Reward.PEARLS;
        };
        Reward r = main;
        double units;
        switch (e.kind()) {
            case PROC_BONUS -> {
                if (e.flat() || e.reward() == null || e.reward() == Reward.CREDITS) return null;
                r = e.reward();
                units = e.power() * pf;
            }
            case EXPLOSION -> units = e.blastBlocks(level) * pf * (1 + e.repeats(level));
            case LAYER, MULTI_CATCH -> units = e.power() * pf;
            case CHAIN -> units = e.power() * pf * com.abyssalgens.economy.EnchantMath.chainExpected(e.spreadAt(level), e.linksAt(level));
            case JACKPOT -> units = e.power() * pf * (1 + e.repeats(level));
            case DISCOVERY -> {
                if (e.reward() == null) return null;
                double amount = e.power() * pf * plugin.rewards().discoveryWorth(data, e.reward()) * plugin.multipliers().total(data, e.reward());
                return amount <= 0 ? null : "<gray>Worth now: " + e.reward().tag() + "+" + Format.compact(amount) + " " + e.reward().displayName() + " <gray>a find";
            }
            default -> { return null; }
        }
        double amount = plugin.rewards().unitWorth(data, mode, r) * units * plugin.rewards().mods(data, mode).factor(r)
                * plugin.multipliers().total(data, r);
        if (amount <= 0) return null;
        return "<gray>Worth now: " + r.tag() + "+" + Format.compact(amount) + " " + r.displayName() + " <gray>a proc";
    }

    private static String bar(double pct) {
        int filled = (int) Math.round(Math.max(0, Math.min(1, pct)) * 10);
        return "<#B388FF>" + "■".repeat(filled) + "<dark_gray>" + "■".repeat(10 - filled);
    }

    /** Left = +1 level, shift = as many as you can afford, right = the upgrade page. */
    private void press(InventoryClickEvent event, Enchant e) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        ClickType type = event.getClick();
        // a fast double click also sends DOUBLE_CLICK, and number keys and drops send their own: none of them buys
        if (type != ClickType.LEFT && type != ClickType.SHIFT_LEFT && !type.isRightClick()) return;
        State state = state(data, e, plugin.rewards().mods(data, e.mode()).discount());
        if (state == State.LOCKED) {
            deny();
            Text.send(plugin, viewer, "<red>" + e.name() + " unlocks at Prestige " + Format.full(e.prestige()) + ".");
            return;
        }
        if (type.isRightClick() || state == State.MAXED) {
            click();
            new EnchantUpgradeMenu(plugin, viewer, e, this).open();
            return;
        }
        if (upgrade(plugin, viewer, e, type == ClickType.SHIFT_LEFT ? Integer.MAX_VALUE : 1) <= 0) deny();
        redraw();
    }

    /**
     * Buys `amount` levels of `e` (Integer.MAX_VALUE = as many as you can afford), paying Tokens.
     * Returns the levels bought (0 = nothing; a message was sent).
     */
    public static int upgrade(AbyssalGens plugin, Player viewer, Enchant e, int wanted) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return 0;
        int level = data.enchant(e.id());
        int room = e.max() - level;
        if (room <= 0) return 0;
        double discount = plugin.rewards().mods(data, e.mode()).discount();
        double tokens = data.get(Currency.TOKENS);
        int amount = Math.min(wanted, room);
        if (e.priceFor(level, amount, discount) > tokens) amount = e.maxAffordable(level, amount, tokens, discount);
        if (amount <= 0) {
            Text.send(plugin, viewer, "<red>You need <#4FC3F7>⛃ <cost><red> Qi for the next level.",
                    Text.ph("cost", Format.compact(e.priceFor(level, 1, discount))));
            return 0;
        }
        double price = e.priceFor(level, amount, discount);
        if (!data.take(Currency.TOKENS, price)) return 0;
        data.enchant(e.id(), level + amount);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 0.7f, 1.3f);
        Text.send(plugin, viewer, "<gray>Upgraded <#4FC3F7><name><gray> to level <white><level> <dark_gray>(-⛃<cost>)",
                Text.ph("name", e.name()), Text.ph("level", level + amount), Text.ph("cost", Format.compact(price)));
        // economy overhaul: a milestone reached changes how the enchant works: say so
        if (plugin.enchants().feedback("milestone-messages")) {
            for (com.abyssalgens.economy.Milestone m : e.milestones()) {
                if (m.level() <= level || m.level() > level + amount) continue;
                Text.send(plugin, viewer, "<gradient:#FFD54F:#FF6D00><bold>MILESTONE!</bold></gradient> " + e.mark() + " <white>" + e.name()
                        + " <gray>Lv " + m.level() + ": <#FFD54F>" + m.name() + " <dark_gray>(" + Enchant.milestoneText(m) + ")");
                if (data.on(com.abyssalgens.data.Toggle.ENCHANT_EVENTS)) viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.6f, 1.5f);
            }
        }
        plugin.tools().refresh(viewer);
        return amount;
    }
}
