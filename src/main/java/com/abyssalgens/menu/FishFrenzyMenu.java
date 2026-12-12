package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.IntConsumer;

/**
 * 23C Fish Frenzy: the board for the fishing minigame. FishingMinigames runs the game; this only shows the slots
 * and passes clicks on. Every slot has a click action, so items can change without touching the actions.
 */
public final class FishFrenzyMenu extends Menu {

    public static final int SIZE = 54;

    private final IntConsumer onClick;
    private final ItemStack water;
    private final ItemStack deep;

    public FishFrenzyMenu(AbyssalGens plugin, Player viewer, IntConsumer onClick) {
        super(plugin, viewer, 6, Text.parse("<gradient:#FFD740:#FF6E40><bold>🐟 Fish Frenzy!</bold></gradient>"));
        this.onClick = onClick;
        this.water = Items.filler(Material.LIGHT_BLUE_STAINED_GLASS_PANE);
        this.deep = Items.filler(Material.BLUE_STAINED_GLASS_PANE);
    }

    @Override
    protected void draw() {
        for (int i = 0; i < SIZE; i++) {
            final int slot = i;
            set(i, empty(i), e -> onClick.accept(slot));
        }
    }

    /** The water at this slot (a light/dark wave pattern). */
    public ItemStack empty(int slot) {
        int row = slot / 9, col = slot % 9;
        return (row + col / 3) % 2 == 0 ? water : deep;
    }

    /** Puts an item in a slot, keeping its click action. */
    public void show(int slot, ItemStack item) {
        set(slot, item == null ? empty(slot) : item);
    }
}
