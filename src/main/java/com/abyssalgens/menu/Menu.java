package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Base chest GUI. Subclasses draw items with click actions; every click is cancelled by MenuListener. */
public abstract class Menu implements InventoryHolder {

    protected final AbyssalGens plugin;
    protected final Player viewer;
    private final Inventory inventory;
    private final Map<Integer, Consumer<InventoryClickEvent>> actions = new HashMap<>();
    /** 44: the title carries a textured background (GuiSkins), so the glass fillers are left out. */
    protected final boolean skinned;

    protected Menu(AbyssalGens plugin, Player viewer, int rows, Component title) {
        this(plugin, viewer, rows, null, title);
    }

    /** 44: uses the skinned title when there is one (pack on), else the plain title with the usual glass. */
    protected Menu(AbyssalGens plugin, Player viewer, int rows, Component skinnedTitle, Component plainTitle) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.skinned = skinnedTitle != null;
        this.inventory = Bukkit.createInventory(this, rows * 9, skinned ? skinnedTitle : readable(plugin, plainTitle));
    }

    /** Vanilla's dark grey container-title colour: bright or pastel titles are unreadable on the light chest. */
    private static final net.kyori.adventure.text.format.TextColor TITLE = net.kyori.adventure.text.format.TextColor.color(0x404040);

    /** A plain menu's title in the vanilla title colour, its words kept (config ui.readable-titles, default on). */
    private static Component readable(AbyssalGens plugin, Component title) {
        if (!plugin.getConfig().getBoolean("ui.readable-titles", true)) return title;
        String text = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText().serialize(title);
        return Component.text(text.strip(), TITLE);
    }

    protected abstract void draw();

    public void open() {
        redraw();
        viewer.openInventory(inventory);
    }

    public void redraw() {
        // something may have been bought: show (and pay) the new multis straight away
        var data = plugin.data().get(viewer.getUniqueId());
        if (data != null) plugin.multipliers().invalidate(data);
        inventory.clear();
        actions.clear();
        draw();
    }

    protected void set(int slot, ItemStack item) {
        inventory.setItem(slot, item);
    }

    protected void set(int slot, ItemStack item, Consumer<InventoryClickEvent> action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    /**
     * Whether decorative glass is drawn. Off by default (config ui.glass-fillers): ordinary menus are clean vanilla
     * chests where empty slots stay empty (docs/UI_DESIGN_STANDARDS.md). Functional glass (progress bars, roulette
     * lights, reveal rings) doesn't go through here.
     */
    protected boolean decorative() {
        return !skinned && plugin.getConfig().getBoolean("ui.glass-fillers", false);
    }

    /** A glass filler, or nothing on a plain or skinned menu. */
    protected ItemStack pane(Material material) {
        return decorative() ? Items.filler(material) : null;
    }

    protected void fill(Material material) {
        if (!decorative()) return;
        ItemStack filler = Items.filler(material);
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) inventory.setItem(i, filler);
        }
    }

    protected void click() {
        var assets = com.ascendinggens.assets.Assets.get();
        if (assets != null) assets.play(viewer, "ui.click", 0.6f, 1f);
        else viewer.playSound(viewer.getLocation(), Sound.UI_BUTTON_CLICK, 0.5f, 1.4f);
    }

    protected void deny() {
        viewer.playSound(viewer.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.6f, 1f);
    }

    /** 22B: a click in the player's own inventory below the menu (the click is already cancelled). */
    protected void bottomClick(InventoryClickEvent event) { }

    void handle(InventoryClickEvent event) {
        Consumer<InventoryClickEvent> action = actions.get(event.getRawSlot());
        if (action != null) action.accept(event);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
