package com.abyssalgens.command;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/** /buy (/donate, /webstore): the webstore link in chat, click to open it. The link and text: store.yml. */
public final class BuyCommand implements TabExecutor {

    private final AbyssalGens plugin;

    public BuyCommand(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, String @NotNull [] args) {
        for (Component line : lines()) sender.sendMessage(line);
        if (sender instanceof Player p) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, 1.4f);
        return true;
    }

    /** The chat lines, the link clickable (public for the test). */
    public List<Component> lines() {
        var yaml = plugin.store().yaml();
        String url = plugin.store().storeUrl();
        List<String> text = yaml.getStringList("buy-command.lines");
        if (text.isEmpty()) text = List.of("", "<gradient:#FFD54F:#FF9100><bold>✦ ASCENDINGGENS STORE ✦</bold></gradient>",
                "<gray>Ranks, Celestial Jade, gamepasses and more!", "<gray>Click: <#5EE6B0><u><url></u></#5EE6B0>", "");
        HoverEvent<Component> hover = HoverEvent.showText(Text.parse("<#5EE6B0>Click to open the store"));
        ClickEvent click = ClickEvent.openUrl(url);
        return text.stream().map(line -> {
            Component c = Text.parse(line, Text.ph("url", url));
            // every line is clickable, so a miss on the link itself still opens it
            return line.isEmpty() ? c : c.clickEvent(click).hoverEvent(hover);
        }).toList();
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                      @NotNull String label, String @NotNull [] args) {
        return List.of();
    }
}
