package com.abyssalgens.menu;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Phase 33A: online players as heads; click one to open their staff profile. */
public final class StaffPlayersMenu extends Menu {

    private static final int PER_PAGE = 45;
    private final int page;

    public StaffPlayersMenu(AbyssalGens plugin, Player viewer, int page) {
        super(plugin, viewer, 6, StaffUi.title("Online Players"));
        this.page = Math.max(0, page);
    }

    @Override
    protected void draw() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        players.sort(Comparator.comparing(p -> p.getName().toLowerCase(java.util.Locale.ROOT)));
        int pages = Math.max(1, (players.size() + PER_PAGE - 1) / PER_PAGE);
        int from = Math.min(page, pages - 1) * PER_PAGE;
        for (int i = 0; i < PER_PAGE && from + i < players.size(); i++) {
            Player p = players.get(from + i);
            PlayerData data = plugin.data().get(p.getUniqueId());
            var st = plugin.staffTools();
            List<String> lore = new ArrayList<>();
            lore.add(StaffUi.LINE);
            lore.add("<gray>Ascension: <white>" + (data == null ? "?" : Format.full(data.prestige())));
            lore.add("<gray>World: <white>" + p.getWorld().getName());
            lore.add("<gray>Ping: <white>" + p.getPing() + "ms");
            if (st.isStaff(p)) lore.add("<#FF5252>Staff");
            if (st.mute(p.getUniqueId()) != null) lore.add("<gold>Muted");
            if (st.frozen(p.getUniqueId())) lore.add("<aqua>Frozen");
            lore.add(StaffUi.LINE);
            lore.add("<yellow>➜ Click to open profile");
            set(i, StaffUi.head(p.getUniqueId(), "<white><bold>" + p.getName(), lore), e -> {
                click();
                new StaffProfileMenu(plugin, viewer, new StaffUi.Target(p.getUniqueId(), p.getName())).open();
            });
        }
        if (page > 0) set(45, StaffUi.page(false, page, pages), e -> new StaffPlayersMenu(plugin, viewer, page - 1).open());
        if (page + 1 < pages) set(53, StaffUi.page(true, page, pages), e -> new StaffPlayersMenu(plugin, viewer, page + 1).open());
        set(49, StaffUi.back("the control panel"), e -> {
            click();
            new StaffPanelMenu(plugin, viewer).open();
        });
        fill(StaffUi.FRAME_DARK);
    }
}
