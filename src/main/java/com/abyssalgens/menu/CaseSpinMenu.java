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
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Phase 18A: the Christmas Case spin. A row of prizes slides past the arrows, slows down and stops on what you
 * won. The prize is given before the spin starts, so closing the menu early loses nothing.
 */
public final class CaseSpinMenu extends Menu {

    private static final int REEL = 70, WIN = 60, START = 4;
    private static final Material[] PANES = {Material.RED_STAINED_GLASS_PANE, Material.WHITE_STAINED_GLASS_PANE,
            Material.LIME_STAINED_GLASS_PANE};

    private final Cosmetic prize;
    private final List<Cosmetic> reel = new ArrayList<>();
    private final String result;
    private int pos = START;
    private boolean done;

    public CaseSpinMenu(AbyssalGens plugin, Player viewer, Cosmetic prize) {
        super(plugin, viewer, 3, Text.parse(CaseMenu.TITLE));
        this.prize = prize;
        Cosmetics cosmetics = plugin.cosmetics();
        for (int i = 0; i < REEL; i++) reel.add(i == WIN ? prize : cosmetics.roll());
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        this.result = data == null ? prize.styled(0) : cosmetics.give(viewer, data, prize);
        this.winnerSpot = cosmetics.claimWinner(viewer, prize);
    }

    private final int winnerSpot;

    @Override
    public void open() {
        super.open();
        plugin.cosmetics().lid(true);
        viewer.playSound(viewer.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.8f, 1.2f);
        step(0);
    }

    @Override
    protected void draw() {
        drawReel(false);
    }

    private void drawReel(boolean finished) {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        Cosmetics cosmetics = plugin.cosmetics();
        for (int k = 0; k < 9; k++) {
            Cosmetic p = reel.get(Math.min(REEL - 1, pos - 4 + k));
            boolean middle = k == 4;
            ItemStack icon = cosmetics.icon(p, p.styled(pos), CaseMenu.lore(plugin, viewer, data, p, false, pos), middle && finished);
            set(9 + k, icon);
        }
        ItemStack pointer = Items.icon(finished ? Material.LIME_STAINED_GLASS_PANE : Material.HOPPER,
                finished ? "<#3DDC84><bold>You won!" : "<white><bold>▼", List.of());
        set(4, pointer);
        set(22, Items.icon(finished ? Material.LIME_STAINED_GLASS_PANE : Material.LIGHTNING_ROD,
                finished ? "<#3DDC84><bold>You won!" : "<white><bold>▲", List.of()));
        Material pane = finished ? Material.LIME_STAINED_GLASS_PANE : PANES[Math.floorMod(pos, PANES.length)];
        for (int s : new int[]{0, 1, 2, 3, 5, 6, 7, 8, 18, 19, 20, 21, 23, 24, 25, 26}) set(s, Items.filler(pane));
        if (finished) {
            set(18, Items.icon(Material.ARROW, "<white>Back to the case", List.of()), e -> {
                click();
                new CaseMenu(plugin, viewer).open();
            });
            set(26, Items.icon(Material.LIME_CANDLE, "<gradient:#FF1744:#00E676><bold>Open another", List.of(
                    "<gray>Cost: <#FFD54F>⛃ " + com.abyssalgens.util.Format.full(cosmetics.price()) + " Celestial Jade",
                    "", "<yellow>➜ Click")), e -> {
                String why = cosmetics.cantOpen(viewer, data);
                if (why != null) {
                    deny();
                    Text.send(plugin, viewer, "<red>" + why);
                    return;
                }
                Cosmetic next = cosmetics.buyAndRoll(viewer, data);
                if (next == null) {
                    deny();
                    return;
                }
                new CaseSpinMenu(plugin, viewer, next).open();
            });
        }
    }

    /** Delay before the next slide: quick at first, slower and slower at the end. */
    private static long delay(int step) {
        double t = step / (double) (WIN - START);
        return Math.max(1, Math.round(1 + t * t * t * 9));
    }

    private void step(int n) {
        if (pos >= WIN) {
            finish();
            return;
        }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!viewer.isOnline()) {
                plugin.cosmetics().doneSpinning(viewer);
                return;
            }
            pos++;
            drawReel(false);
            float pitch = 0.6f + 1.2f * pos / WIN;
            viewer.playSound(viewer.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, pitch);
            step(n + 1);
        }, delay(n));
    }

    private void finish() {
        if (done) return;
        done = true;
        Cosmetics cosmetics = plugin.cosmetics();
        cosmetics.doneSpinning(viewer);
        cosmetics.lid(false);
        drawReel(true);
        boolean big = prize.rarity().ordinal() >= Cosmetic.Rarity.EPIC.ordinal();
        viewer.playSound(viewer.getLocation(), big ? Sound.UI_TOAST_CHALLENGE_COMPLETE : Sound.ENTITY_PLAYER_LEVELUP, 0.9f, 1.2f);
        Text.send(plugin, viewer, "<gray>You won " + result + "<gray>! <dark_gray>(/cosmetics to equip)");
        if (winnerSpot > 0) {
            plugin.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<#FFD54F>🏆 <#5EE6B0><player> <gray>claimed <#FFD54F>Winner #" + winnerSpot + " <gray>of the "
                    + prize.styled(0) + "<gray>! <dark_gray>(" + (Cosmetics.WINNER_SPOTS - winnerSpot) + " spots left)",
                    Text.ph("player", viewer.getName())));
        }
        if (big) {
            plugin.getServer().sendMessage(Text.parse(plugin.getConfig().getString("prefix", "")
                    + "<#5EE6B0><player> <gray>won " + prize.styled(0) + " <gray>from the "
                    + "<gradient:#FF1744:#FFFFFF:#00E676><bold>Christmas Case</bold></gradient><gray>!",
                    Text.ph("player", viewer.getName())));
        }
    }
}
