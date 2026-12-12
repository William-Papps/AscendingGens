package com.ascendinggens.dao.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.core.GameAction;
import com.ascendinggens.dao.DaoConfig;
import com.ascendinggens.dao.DaoMath;
import com.ascendinggens.dao.DaoState;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Dao Mastery: passive levels from play (ActionBus). Bonuses go through the modifier engine as additive group "dao"
 * (stats: rewards, generator_value, proc_chance) and, for rune luck, through Runes.addLuckSource.
 */
public final class Daos {

    public static final String FEATURE = "dao";

    private final AbyssalGens plugin;
    private DaoConfig config;

    public Daos(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        config = DaoConfig.parse(new ConfigFile(plugin, "dao.yml").loadVersioned());
        plugin.getLogger().info("dao.yml: " + config.daos().size() + " Daos.");
    }

    public void start() {
        plugin.profiles().register(DaoState.COMPONENT);
        var bus = plugin.bus();
        bus.onAction(this::onAction);
        bus.onSale(s -> grow(s.player(), "selling", Math.log10(1 + Math.max(0, s.money())), false));
        bus.onRuneRolls(r -> grow(r.player(), "runes", r.runes(), false));
        bus.onGenerator(g -> { if (g.player() != null) grow(g.player(), "generators", g.count(), false); });
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !plugin.profiles().isLoaded(data.uuid()) || !unlocked(data)) return;
            DaoState st = state(data.uuid());
            for (DaoConfig.Dao d : config.daos()) {
                if (!d.stat().equals(stat)) continue;
                double b = DaoMath.bonus(d, st.level(d.key()));
                if (b > 0) out.accept(Modifier.additive("dao:" + d.key(), "dao", stat, b));
            }
        });
        if (plugin.runes() != null) plugin.runes().addLuckSource(data -> {
            if (!plugin.profiles().isLoaded(data.uuid()) || !unlocked(data)) return 0;
            double extra = 0;
            for (DaoConfig.Dao d : config.daos()) if (d.stat().equals("rune_luck")) extra += DaoMath.bonus(d, state(data.uuid()).level(d.key()));
            return extra;
        });
    }

    public DaoConfig config() { return config; }

    public DaoState state(UUID id) { return plugin.profiles().state(id, DaoState.COMPONENT); }

    public boolean unlocked(PlayerData data) { return plugin.realms().unlocked(data, FEATURE); }

    private void onAction(GameAction a) {
        String source = switch (a.mode()) {
            case PICKAXE -> "mining";
            case HOE -> "farming";
            default -> "fishing";
        };
        grow(a.player(), source, a.units(), a.passive());
        if (!a.procs().isEmpty()) grow(a.player(), "procs", a.procs().size(), a.passive());
    }

    /** Adds XP to every Dao fed by {@code source}. */
    public void grow(Player p, String source, double amount, boolean passive) {
        if (p == null || amount <= 0) return;
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (data == null || !unlocked(data)) return;
        DaoState st = state(p.getUniqueId());
        for (DaoConfig.Dao d : config.daos()) {
            if (!d.source().equals(source)) continue;
            int gained = DaoMath.addXp(config, st, d.key(), amount * d.xpScale() * (passive ? config.afkFactor() : 1));
            if (gained > 0) levelled(p, data, d, st.level(d.key()));
        }
        plugin.profiles().markDirty(p.getUniqueId());
    }

    private void levelled(Player p, PlayerData data, DaoConfig.Dao d, int level) {
        plugin.multipliers().invalidate(data);
        String before = DaoMath.tier(config, level - 1), now = DaoMath.tier(config, level);
        if (!before.equals(now)) {
            p.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<" + d.color() + "><bold>" + d.name()),
                    Text.parse("<gray>" + now + " <dark_gray>· <white>Level " + level)));
            p.playSound(p.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 0.8f, 1.3f);
        } else if (level % 5 == 0) {
            p.sendActionBar(Text.parse("<" + d.color() + ">" + d.name() + " <gray>reached level <white>" + level));
        }
    }

    public String describe(DaoConfig.Dao d, int level) {
        double b = DaoMath.bonus(d, level);
        return switch (d.stat()) {
            case "rune_luck" -> "+" + Format.compact(b) + " rune luck";
            case "generator_value" -> "+" + Format.compact(b * 100) + "% generator drop value";
            case "proc_chance" -> "+" + Format.compact(b * 100) + "% enchant proc chance";
            default -> "+" + Format.compact(b * 100) + "% " + d.stat();
        };
    }

    /** Dev / admin: set a Dao level. */
    public void setLevel(UUID id, String dao, int level) {
        plugin.profiles().edit(id, DaoState.COMPONENT, s -> {
            s.level.put(dao, Math.max(0, Math.min(config.maxLevel(), level)));
            s.xp.put(dao, 0.0);
        });
        var data = plugin.data().get(id);
        if (data != null) plugin.multipliers().invalidate(data);
    }

    public void registerShowroom(Showroom showroom) {
        showroom.register("interface", "dao", "Open the Dao Mastery menu", (p, a) -> new DaoMenu(plugin, p).open());
        showroom.register("dao", "set", "Set one of your Dao levels", (p, a) -> {
            setLevel(p.getUniqueId(), a[0], Integer.parseInt(a[1]));
            p.sendActionBar(Text.parse("<green>" + a[0] + " = " + a[1]));
        }, "<" + String.join("|", config.daos().stream().map(DaoConfig.Dao::key).toList()) + ">", "<level>");
    }

    /** /dao menu. Elements (layouts.yml "dao"): info, daos[], back, close. */
    public static final class DaoMenu extends AscendMenu {
        public DaoMenu(AbyssalGens plugin, Player viewer) { super(plugin, viewer, "dao", 4, "Dao Mastery"); }

        @Override
        protected void draw() {
            Daos daos = plugin.daos();
            DaoConfig c = daos.config();
            var data = plugin.data().get(viewer.getUniqueId());
            fillBackground(36);
            if (!daos.unlocked(data)) {
                set(slot("info", 4), UiItems.of("ui.dao.locked", "<red><bold>The Dao is beyond you",
                        List.of(plugin.realms().lockedMessage(FEATURE, "Dao Mastery"))));
            } else {
                DaoState st = daos.state(viewer.getUniqueId());
                set(slot("info", 4), UiItems.of("ui.dao.info", "<white><bold>Dao Mastery", List.of(
                        "<gray>Every Dao grows by itself as you play.", "<gray>Nothing to manage: just cultivate.")));
                List<Integer> s = slots("daos", List.of(19, 20, 21, 23, 24, 25));
                for (int i = 0; i < c.daos().size() && i < s.size(); i++) {
                    DaoConfig.Dao d = c.daos().get(i);
                    int lv = st.level(d.key());
                    List<String> lore = new ArrayList<>();
                    lore.add("<gray>" + DaoMath.tier(c, lv) + " <dark_gray>· <white>Level " + lv + "<dark_gray>/" + c.maxLevel());
                    lore.add(UiItems.bar(DaoMath.progress(c, st, d.key()), 20, d.color(), "#3A3A3A"));
                    lore.add("<gray>Grows from: <white>" + d.source());
                    lore.add("<gray>Gives: <green>" + daos.describe(d, lv));
                    set(s.get(i), UiItems.of("dao." + d.key(), "<" + d.color() + "><bold>" + d.name(), lore, lv >= 50));
                }
            }
            set(slot("back", 27), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); new com.abyssalgens.menu.MainMenu(plugin, viewer).open(); });
            set(slot("close", 31), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
        }
    }

    /** /dao */
    public org.bukkit.command.TabExecutor command() {
        return new org.bukkit.command.TabExecutor() {
            @Override public boolean onCommand(org.bukkit.command.CommandSender s, org.bukkit.command.Command c, String l, String[] a) {
                if (a.length >= 4 && a[0].equalsIgnoreCase("set") && s.hasPermission("abyssalgens.admin")) {
                    @SuppressWarnings("deprecation") var t = Bukkit.getOfflinePlayer(a[1]);
                    setLevel(t.getUniqueId(), a[2], Integer.parseInt(a[3]));
                    Text.send(plugin, s, "<gray>Set " + a[2] + " to " + a[3] + " for " + a[1] + ".");
                    return true;
                }
                if (s instanceof Player p) new DaoMenu(plugin, p).open();
                return true;
            }
            @Override public List<String> onTabComplete(org.bukkit.command.CommandSender s, org.bukkit.command.Command c, String l, String[] a) {
                return List.of();
            }
        };
    }
}
