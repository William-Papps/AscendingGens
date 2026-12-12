package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.cosmetic.Cosmetic;
import com.abyssalgens.cosmetic.Cosmetics;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 18A: /cosmetics clear <player> (admins). Every cosmetic the player has won: click one to take it
 * away, or Remove All (click twice). Works on offline players too.
 */
public final class CosmeticClearMenu extends Menu {

    private final UUID target;
    private final String name;
    private final PlayerData data;
    private boolean armed;

    public CosmeticClearMenu(AbyssalGens plugin, Player viewer, UUID target, String name) {
        super(plugin, viewer, 6, Text.parse("<red><bold>Clear Cosmetics: <white>" + name));
        this.target = target;
        this.name = name;
        this.data = plugin.data().getOrLoad(target, name);
    }

    /** Saves the change (an offline player's file is written straight away). */
    private void commit() {
        if (Bukkit.getPlayer(target) != null) return;
        if (plugin.data().get(target) != null) plugin.data().unload(target);
        else plugin.data().save(data);
    }

    private void tell(String what) {
        Player online = Bukkit.getPlayer(target);
        if (online != null && !online.equals(viewer)) Text.send(plugin, online, "<gray>An admin removed " + what + " <gray>from your cosmetics.");
    }

    @Override
    protected void draw() {
        Cosmetics cosmetics = plugin.cosmetics();
        List<Cosmetic> owned = new ArrayList<>();
        for (String id : data.cosmetics()) {
            Cosmetic c = cosmetics.get(id);
            if (c != null) owned.add(c);
        }
        for (int i = 0; i < owned.size() && i < 45; i++) {
            Cosmetic c = owned.get(i);
            boolean worn = cosmetics.wearing(data, c);
            int copies = data.cosmeticCount(c.id());
            var icon = plugin.cosmetics().icon(c, c.styled(0), List.of(
                    c.isSkin() ? "<gray>Omnitool Skin" : "<gray>Cosmetic Set",
                    "<gray>Copies: <white>x" + copies,
                    worn ? "<gray>They're wearing it." : "",
                    "",
                    "<red>➜ Click to remove one copy",
                    "<red>➜ Shift-click to remove every copy"), false);
            icon.setAmount(Math.max(1, Math.min(99, copies)));
            set(i, icon, e -> {
                if (e.isShiftClick()) data.removeAllCosmetic(c.id()); else data.removeCosmetic(c.id());
                commit();
                viewer.playSound(viewer.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.6f, 1.2f);
                Text.send(plugin, viewer, "<gray>Removed " + c.styled(0) + " <gray>from <white>" + name + "<gray>.");
                tell(c.styled(0));
                armed = false;
                redraw();
            });
        }
        if (owned.isEmpty()) {
            set(22, Items.icon(Material.BARRIER, "<gray>" + name + " has no cosmetics.", List.of()));
        }
        set(49, Items.icon(Material.TNT, "<red><bold>Remove All", List.of(
                "<gray>Takes every cosmetic (" + owned.size() + ") from " + name + ".",
                "",
                armed ? "<red><bold>Click again to confirm!" : "<yellow>➜ Click (then click again)"), armed), e -> {
            if (!armed) {
                armed = true;
                click();
                redraw();
                return;
            }
            for (Cosmetic c : owned) data.removeAllCosmetic(c.id());
            commit();
            armed = false;
            viewer.playSound(viewer.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5f, 1.4f);
            Text.send(plugin, viewer, "<gray>Removed all <white>" + owned.size() + " <gray>cosmetics from <white>" + name + "<gray>.");
            tell("all your cosmetics");
            redraw();
        });
        set(45, Items.icon(Material.ARROW, "<gray>Close", List.of()), e -> viewer.closeInventory());
        fill(Material.RED_STAINED_GLASS_PANE);
    }
}
