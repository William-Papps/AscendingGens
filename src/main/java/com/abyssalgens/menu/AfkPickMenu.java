package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.tool.ToolMode;
import com.abyssalgens.util.Items;
import com.abyssalgens.util.Text;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;

/** Phase 32: pick which AFK zone to warp to (compass AFK Zones button and plain /afk). */
public final class AfkPickMenu extends Menu {

    private static final String LINE = "<dark_gray><strikethrough>                              </strikethrough>";

    public AfkPickMenu(AbyssalGens plugin, Player viewer) {
        super(plugin, viewer, 3, Text.parse("<#FF5252><bold>AFK Zones"));
    }

    @Override
    protected void draw() {
        PlayerData data = plugin.data().get(viewer.getUniqueId());
        int mine = data == null ? 0 : data.afkLevel(ToolMode.PICKAXE);
        int farm = data == null ? 0 : data.afkLevel(ToolMode.HOE);

        set(11, Items.icon(Material.DIAMOND_PICKAXE, "<#00B4FF><bold>AFK Mining", List.of(
                LINE,
                "<gray>Stand on the red carpet by the Mine",
                "<gray>and keep mining while you're away.",
                "",
                "<gray>Your AFK Mining level: <white>" + mine,
                LINE,
                "<yellow>➜ Click to warp"), false), e -> go("afk mine"));

        set(15, Items.icon(Material.GOLDEN_HOE, "<#3DDC84><bold>AFK Farming", List.of(
                LINE,
                "<gray>Stand on the red carpet by the Farm",
                "<gray>and keep farming while you're away.",
                "",
                "<gray>Your AFK Farming level: <white>" + farm,
                LINE,
                "<yellow>➜ Click to warp"), false), e -> go("afk farm"));

        set(22, Items.icon(Material.ARROW, "<gray>Back", List.of()), e -> {
            click();
            new MainMenu(plugin, viewer).open();
        });
        fill(Material.RED_STAINED_GLASS_PANE);
    }

    private void go(String command) {
        click();
        viewer.closeInventory();
        viewer.performCommand(command);
    }
}
