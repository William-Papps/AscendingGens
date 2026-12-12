package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.ability.Abilities;
import com.abyssalgens.ability.Ability;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 17A: a tool's two abilities (left and right), equip one, fire it by hand, the Auto Abilities toggle,
 * and the Attributes info that used to be its own button.
 */
public final class AbilityMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";
    private static final int[] ABILITY_SLOTS = {20, 24};
    private static final int[] MODE_SLOTS = {2, 4, 6};

    private ToolMode mode;

    public AbilityMenu(AbyssalGens plugin, Player viewer, ToolMode mode) {
        super(plugin, viewer, 5, Text.parse("<gradient:#FF6D00:#C77DFF><bold>⚡ Abilities"));
        this.mode = mode;
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        if (data == null) return;
        Abilities abilities = plugin.abilities();

        // ---- tool tabs ----
        ToolMode[] modes = ToolMode.values();
        for (int i = 0; i < modes.length && i < MODE_SLOTS.length; i++) {
            ToolMode m = modes[i];
            boolean open = m == mode;
            Ability eq = Ability.parse(data.equippedAbility(m));
            set(MODE_SLOTS[i], Items.icon(m.material(), (open ? "<aqua><bold>" : "<white>") + m.display() + " Abilities", List.of(
                    "<gray>Equipped: " + (eq == null ? "<dark_gray>None" : eq.styled()),
                    "",
                    open ? "<green>✓ Showing" : "<yellow>➜ Click to view"), open), e -> {
                if (mode == m) return;
                click();
                mode = m;
                redraw();
            });
        }

        // ---- the two abilities ----
        List<Ability> list = Ability.of(mode);
        Ability equipped = Ability.parse(data.equippedAbility(mode));
        for (int i = 0; i < list.size() && i < ABILITY_SLOTS.length; i++) {
            Ability a = list.get(i);
            boolean owned = data.hasAbility(a.id());
            boolean on = a == equipped;
            List<String> lore = new ArrayList<>();
            lore.add(LINE);
            for (String line : a.description()) lore.add("<gray>" + line);
            lore.add("");
            lore.add("<gray>Lasts: <white>" + abilities.duration(a) + "s");
            lore.add("<gray>Cooldown: <white>" + Abilities.time(abilities.cooldown(a)));
            lore.add(LINE);
            if (!owned) {
                lore.add("<red>✘ Locked");
                lore.add("<gray>Win it from the <#FFD740><bold>Monthly Crate</bold> <gray>(/crates)");
            } else if (on) {
                lore.add("<green>✔ Equipped");
                lore.add("<yellow>➜ Click to unequip");
            } else {
                lore.add("<green>✔ Owned");
                lore.add("<yellow>➜ Click to equip " + (equipped == null ? "" : "<gray>(replaces " + equipped.display + ")"));
            }
            ItemStack abilityIcon = Items.icon(owned ? a.icon : Material.GRAY_DYE,
                    (owned ? a.styled() : "<dark_gray><bold>" + a.display) + (i == 0 ? " <dark_gray>◀" : " <dark_gray>▶"), lore, on);
            if (owned) plugin.models().apply(abilityIcon, plugin.models().ability(a.id()));   // 19B: animated badge
            set(ABILITY_SLOTS[i], abilityIcon, e -> {
                if (!data.hasAbility(a.id())) { deny(); return; }
                data.equipAbility(mode, on ? null : a.id());
                viewer.playSound(viewer.getLocation(), on ? Sound.UI_BUTTON_CLICK : Sound.ITEM_ARMOR_EQUIP_NETHERITE, 0.7f, 1.3f);
                redraw();
            });
        }

        // ---- status / activate (middle) ----
        long running = abilities.activeLeft(viewer, mode);
        long cooldown = abilities.cooldownLeft(viewer, mode);
        List<String> status = new ArrayList<>();
        status.add(LINE);
        Material statusIcon;
        if (equipped == null) {
            status.add("<gray>Equip an ability on the left or right.");
            statusIcon = Material.GRAY_STAINED_GLASS_PANE;
        } else if (running > 0) {
            status.add(equipped.styled() + " <gray>is running: <white>" + running + "s <gray>left");
            statusIcon = Material.LIME_STAINED_GLASS_PANE;
        } else if (cooldown > 0) {
            status.add("<gray>Ready in <white>" + Abilities.time(cooldown));
            statusIcon = Material.ORANGE_STAINED_GLASS_PANE;
        } else {
            status.add(equipped.styled() + " <green>is ready!");
            status.add(data.on(Toggle.AUTO_ABILITIES) ? "<gray>It fires the next time you use your " + mode.display().toLowerCase()
                    : "<yellow>➜ Click to activate it now");
            statusIcon = Material.LIGHT_BLUE_STAINED_GLASS_PANE;
        }
        status.add(LINE);
        status.add("<dark_gray>Both abilities of a tool share one cooldown.");
        set(22, Items.icon(statusIcon, "<white><bold>Status", status, running > 0), e -> {
            String why = abilities.activate(viewer, data, mode);
            if (why != null) {
                deny();
                viewer.sendActionBar(Text.parse("<red>" + why));
                return;
            }
            viewer.closeInventory();
        });

        // ---- bottom row ----
        set(38, Items.icon(Material.ARROW, "<white>Back to Enchants", List.of()), e -> {
            click();
            new EnchantMenu(plugin, viewer, mode).open();
        });
        boolean auto = data.on(Toggle.AUTO_ABILITIES);
        set(40, Items.icon(auto ? Material.LIME_DYE : Material.GRAY_DYE,
                auto ? "<green><bold>Auto Abilities: ON" : "<red><bold>Auto Abilities: OFF", List.of(
                        "<gray>On: your equipped ability fires by",
                        "<gray>itself as soon as it's ready, while",
                        "<gray>you use that tool.",
                        "<gray>Off: fire it with the Status button",
                        "<gray>or <white>/abilities use<gray>.",
                        "",
                        "<yellow>➜ Click to turn " + (auto ? "off" : "on")), auto), e -> {
            data.set(Toggle.AUTO_ABILITIES, !auto);
            click();
            redraw();
        });
        set(42, Items.icon(Material.GOLD_INGOT, "<gold><bold>Attributes", EnchantMenu.attributes(plugin, data, mode), false));
        fill(Material.BLACK_STAINED_GLASS_PANE);
    }
}
