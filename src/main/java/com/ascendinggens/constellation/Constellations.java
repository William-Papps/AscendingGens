package com.ascendinggens.constellation;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Heavenly Constellations on the server: modifier group "constellation", the star-tree menu, showroom entries. */
public final class Constellations {

    public static final String FEATURE = "constellations";

    private final AbyssalGens plugin;
    private ConstellationCore.Config config;

    public Constellations(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        config = ConstellationCore.Config.parse(new ConfigFile(plugin, "constellations.yml").loadVersioned());
        plugin.multipliers().engine().capGroup("constellation", config.groupCap());
        plugin.getLogger().info("constellations.yml: " + config.paths().size() + " paths.");
    }

    public void start() {
        plugin.profiles().register(ConstellationCore.COMPONENT);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !plugin.profiles().isLoaded(data.uuid()) || !plugin.realms().unlocked(data, FEATURE)) return;
            Double b = ConstellationCore.bonuses(config, state(data.uuid())).get(stat);
            if (b != null && b > 0) out.accept(Modifier.additive("constellation", "constellation", stat, b));
        });
        plugin.devProfileHooks().add((p, prestige) -> plugin.profiles().edit(p.getUniqueId(), ConstellationCore.COMPONENT, s -> {
            s.stars.clear();
            s.lastReset = 0;
            for (var path : config.paths()) while (ConstellationCore.buy(config, s, path.key(), prestige) == null) { /* fills what the points allow */ }
        }));
    }

    public ConstellationCore.State state(UUID id) { return plugin.profiles().state(id, ConstellationCore.COMPONENT); }

    public void registerShowroom(Showroom showroom) {
        showroom.register("interface", "constellations", "Open the Heavenly Constellations menu", (p, a) -> new Menu(p).open());
    }

    public org.bukkit.command.TabExecutor command() { return com.ascendinggens.core.Commands.forPlayer(p -> new Menu(p).open()); }

    /**
     * The star tree: one column per path, stars rising from the bottom (star 1) to the top (star 5).
     * Elements (layouts.yml "constellations"): path.<key> (5 slots, star 1 first), info, reset, back, close.
     */
    public final class Menu extends AscendMenu {
        Menu(Player viewer) { super(Constellations.this.plugin, viewer, "constellations", 6, "Heavenly Constellations"); }

        @Override
        protected void draw() {
            PlayerData d = plugin.data().get(viewer.getUniqueId());
            fillBackground(54);
            boolean open = plugin.realms().unlocked(d, FEATURE);
            ConstellationCore.State st = state(viewer.getUniqueId());
            long prestige = d == null ? 0 : d.prestige();
            List<String> info = new ArrayList<>();
            if (!open) info.add(plugin.realms().lockedMessage(FEATURE, "Heavenly Constellations"));
            else {
                info.add("<gray>Star points: <white>" + ConstellationCore.available(config, st, prestige)
                        + " <dark_gray>(" + ConstellationCore.earned(config, prestige) + " earned)");
                info.add("<gray>+1 point every <white>" + Format.full(config.prestigePerPoint()) + "<gray> prestige");
                ConstellationCore.bonuses(config, st).forEach((k, v) -> info.add("<gray>" + com.ascendinggens.ui.StatNames.of(k) + ": <green>+" + Format.compact(v * 100) + "%"));
            }
            set(slot("info", 49), UiItems.of(open ? "ui.constellations.info" : "ui.constellations.locked", "<white><bold>Heavenly Constellations", info));
            for (int i = 0; i < config.paths().size(); i++) {
                ConstellationCore.Path path = config.paths().get(i);
                int c = i + 1;
                List<Integer> slots = slots("path." + path.key(), List.of(36 + c, 27 + c, 18 + c, 9 + c, c));
                int have = st.stars(path.key());
                for (int k = 0; k < path.costs().size() && k < slots.size(); k++) {
                    boolean lit = k < have, next = k == have;
                    List<String> lore = new ArrayList<>();
                    lore.add("<gray>" + com.ascendinggens.ui.StatNames.of(path.stat()) + ": <green>+" + Format.compact(path.perStar() * 100) + "%");
                    if (k == path.costs().size() - 1) lore.add("<gray>Completes the path: <green>+" + Format.compact(path.completion() * 100) + "% more");
                    lore.add("<gray>Cost: <white>" + path.costs().get(k) + " star point" + (path.costs().get(k) == 1 ? "" : "s"));
                    lore.add(lit ? "<green>✔ Lit" : next ? "<yellow>Click <gray>to light this star" : "<gray>Light the stars below it first");
                    String asset = lit ? "constellation." + path.key() : next ? "ui.constellations.next" : "constellation." + path.key() + ".unlit";
                    set(slots.get(k), UiItems.of(asset, "<" + path.color() + "><bold>" + path.name() + " " + roman(k + 1), lore), e -> {
                        if (!open || !next) { deny(); return; }
                        String r = ConstellationCore.buy(config, st, path.key(), prestige);
                        if (r != null) { deny(); Text.send(plugin, viewer, "<red>" + Character.toUpperCase(r.charAt(0)) + r.substring(1) + "."); return; }
                        plugin.profiles().markDirty(viewer.getUniqueId());
                        if (d != null) plugin.multipliers().invalidate(d);
                        viewer.playSound(viewer.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1f, 1.5f);
                        redraw();
                    });
                }
            }
            set(slot("reset", 47), UiItems.of("ui.constellations.reset", "<white><bold>Reset the stars", List.of("<gray>Every star point back. Free,", "<gray>once an hour.")), e -> {
                String r = ConstellationCore.reset(config, st, System.currentTimeMillis());
                if (r != null) { deny(); Text.send(plugin, viewer, "<red>" + r + "."); return; }
                plugin.profiles().markDirty(viewer.getUniqueId());
                if (d != null) plugin.multipliers().invalidate(d);
                click();
                redraw();
            });
            set(slot("back", 45), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); com.ascendinggens.ui.Hub.open(plugin, viewer); });
            set(slot("close", 53), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
        }
    }

    static String roman(int n) { return com.ascendinggens.realm.RealmLadder.roman(n); }
}
