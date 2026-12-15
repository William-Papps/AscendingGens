package com.ascendinggens.collect.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import com.ascendinggens.collect.CollectionCore;
import com.ascendinggens.core.GameAction;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.profile.ProfileComponent;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A collectible progression system on the server (bloodlines, companions, artefacts): stat bonuses of the active
 * entries (modifier group = id, capped), mastery XP from actions, obtaining by Spirit Essence or as rare drops
 * (duplicates refine), its menu, showroom entries and developer-profile hook. Subclasses add their own behaviour.
 */
public class CollectionSystem {

    protected final AbyssalGens plugin;
    protected final String id, feature, title, noun;
    protected CollectionCore.Config config;
    protected YamlConfiguration yaml;
    protected final ProfileComponent<CollectionCore.State> component;

    /**
     * @param id      config file / profile section / asset prefix / menu id (bloodlines, companions, artefacts)
     * @param feature realms.yml feature that unlocks it
     * @param title   menu title
     * @param noun    singular noun for messages ("bloodline")
     */
    public CollectionSystem(AbyssalGens plugin, String id, String feature, String title, String noun) {
        this.plugin = plugin;
        this.id = id;
        this.feature = feature;
        this.title = title;
        this.noun = noun;
        this.component = CollectionCore.component(id);
    }

    /** The asset id of an entry's icon. */
    protected String asset(String key) { return id.substring(0, id.length() - 1) + "." + key; }

    public void load() {
        yaml = new ConfigFile(plugin, id + ".yml").loadVersioned();
        config = CollectionCore.Config.parse(id, yaml);
        plugin.multipliers().engine().capGroup(id, config.groupCap());
        plugin.getLogger().info(id + ".yml: " + config.entries().size() + " " + noun + "s.");
    }

    public void start() {
        plugin.profiles().register(component);
        plugin.bus().onAction(this::onAction);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !plugin.profiles().isLoaded(data.uuid()) || !unlocked(data)) return;
            Double b = CollectionCore.activeBonuses(config, state(data.uuid())).get(stat);
            if (b != null && b > 0) out.accept(Modifier.additive(id, id, stat, b));
        });
        plugin.devProfileHooks().add(this::devProfile);
    }

    public CollectionCore.Config config() { return config; }

    public CollectionCore.State state(UUID player) { return plugin.profiles().state(player, component); }

    public boolean unlocked(PlayerData data) { return plugin.realms().unlocked(data, feature); }

    public int slots(PlayerData data) {
        var ladder = plugin.realms().ladder();
        return CollectionCore.slots(config, plugin.realms().of(data).realmIndex(), ladder::indexOf);
    }

    // ------------------------------------------------------------------ play

    protected void onAction(GameAction a) {
        if (!unlocked(a.data())) return;
        UUID id = a.player().getUniqueId();
        CollectionCore.State st = state(id);
        double xp = config.xpPerAction() * (a.passive() ? config.afkFactor() : 1);
        if (xp > 0) for (String key : List.copyOf(st.active)) {
            int before = st.level.getOrDefault(key, 1);
            if (CollectionCore.addXp(config, st, key, xp) > 0) levelled(a.player(), key, before, st.level.get(key));
        }
        if ("drop".equals(config.obtainMode()) && !a.passive() && ThreadLocalRandom.current().nextDouble() < config.dropChance()) {
            var list = config.entries();
            drop(a.player(), list.get(ThreadLocalRandom.current().nextInt(list.size())).key());
        }
        onActionExtra(a, st);
        plugin.profiles().markDirty(id);
    }

    /** Subclass hook, after XP and drops. */
    protected void onActionExtra(GameAction a, CollectionCore.State st) {}

    protected void levelled(Player p, String key, int before, int now) {
        var e = config.get(key);
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d != null) plugin.multipliers().invalidate(d);
        String s0 = CollectionCore.stage(config, before), s1 = CollectionCore.stage(config, now);
        if (!s0.equals(s1)) {
            p.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<" + e.color() + "><bold>" + e.name()),
                    Text.parse("<gray>evolved: <white>" + s1)));
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.2f);
            onEvolve(p, key, CollectionCore.stageIndex(config, now));
        } else if (now % 5 == 0) {
            p.sendActionBar(Text.parse("<" + e.color() + ">" + e.name() + " <gray>reached level <white>" + now));
        }
    }

    /** Subclass hook when an entry reaches a new stage. */
    protected void onEvolve(Player p, String key, int stage) {}

    /** A drop (drop mode): new entries are obtained, duplicates refine (+1 level). */
    public void drop(Player p, String key) {
        CollectionCore.State st = state(p.getUniqueId());
        var e = config.get(key);
        if (e == null) return;
        boolean refined = st.owns(key);
        if (refined) st.level.put(key, Math.min(config.maxLevel(), st.level.get(key) + 1));
        else st.level.put(key, 1);
        plugin.profiles().markDirty(p.getUniqueId());
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d != null) plugin.multipliers().invalidate(d);
        p.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<" + e.color() + "><bold>" + e.name()),
                Text.parse(refined ? "<gray>refined to level <white>" + st.level.get(key) : "<gray>A divine " + noun + " is yours!")));
        p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.9f);
        if (!refined) Notify.broadcast(plugin, Toggle.JACKPOT_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                + "<white>" + p.getName() + " <gray>found the <" + e.color() + "><bold>" + e.name() + "</bold><gray>!"));
    }

    /** Essence mode: obtains an entry. Returns null on success, else the reason. */
    public String obtain(Player p, String key) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d == null || !unlocked(d)) return "locked";
        CollectionCore.State st = state(p.getUniqueId());
        if (st.owns(key)) return "already yours";
        double cost = CollectionCore.cost(config, st.level.size());
        if (!plugin.essence().take(p.getUniqueId(), cost)) return "needs " + Format.compact(cost) + " Spirit Essence";
        st.level.put(key, 1);
        if (st.active.size() < slots(d)) st.active.add(key);
        plugin.profiles().markDirty(p.getUniqueId());
        plugin.multipliers().invalidate(d);
        onObtained(p, key);
        return null;
    }

    protected void onObtained(Player p, String key) {
        var e = config.get(key);
        p.showTitle(net.kyori.adventure.title.Title.title(Text.parse("<" + e.color() + "><bold>" + e.name()), Text.parse("<gray>joins your cultivation")));
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 1.2f);
    }

    public String toggle(Player p, String key) {
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d == null) return "no data";
        String r = CollectionCore.toggle(config, state(p.getUniqueId()), key, slots(d), System.currentTimeMillis());
        if (r == null) {
            plugin.profiles().markDirty(p.getUniqueId());
            plugin.multipliers().invalidate(d);
            onEquipChanged(p);
        }
        return r;
    }

    /** Subclass hook after the active list changed. */
    protected void onEquipChanged(Player p) {}

    // ------------------------------------------------------------------ dev / showroom

    /** Dev: set an entry (level 0 removes it). */
    public void set(Player p, String key, int level, boolean active) {
        CollectionCore.State st = state(p.getUniqueId());
        if (level <= 0) { st.level.remove(key); st.active.remove(key); }
        else {
            st.level.put(key, Math.min(config.maxLevel(), level));
            if (active && !st.active.contains(key)) st.active.add(key);
        }
        plugin.profiles().markDirty(p.getUniqueId());
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d != null) plugin.multipliers().invalidate(d);
        onEquipChanged(p);
    }

    protected void devProfile(Player p, int prestige) {
        CollectionCore.State st = state(p.getUniqueId());
        st.level.clear();
        st.active.clear();
        PlayerData d = plugin.data().get(p.getUniqueId());
        if (d == null || !unlocked(d)) { onEquipChanged(p); return; }
        boolean end = prestige >= 1_000_000;
        int slots = slots(d);
        for (var e : config.entries()) {
            int lv = end ? config.maxLevel() : Math.max(1, config.maxLevel() / 3);
            st.level.put(e.key(), lv);
            if (st.active.size() < slots) st.active.add(e.key());
            if (!end && st.level.size() >= 3) break;
        }
        plugin.profiles().markDirty(p.getUniqueId());
        onEquipChanged(p);
    }

    public void registerShowroom(Showroom showroom) {
        String keys = "<" + String.join("|", config.entries().stream().map(CollectionCore.Entry::key).toList()) + ">";
        showroom.register("interface", id, "Open the " + title + " menu", (p, a) -> new Menu(p).open());
        showroom.register(id, "set", "Own (and activate) a " + noun + " at a level (0 removes)", (p, a) -> {
            if (config.get(a[0]) == null) throw new IllegalArgumentException("unknown " + noun);
            set(p, a[0], a.length > 1 ? Integer.parseInt(a[1]) : 1, true);
            p.sendActionBar(Text.parse("<green>" + a[0] + " set"));
        }, keys, "[level]");
        showroom.register(id, "all", "Own every " + noun + " at a level", (p, a) -> {
            int lv = a.length > 0 ? Integer.parseInt(a[0]) : config.maxLevel();
            for (var e : config.entries()) set(p, e.key(), lv, false);
        }, "[level]");
    }

    public org.bukkit.command.TabExecutor command() {
        return com.ascendinggens.core.Commands.forPlayer(p -> new Menu(p).open());
    }

    // ------------------------------------------------------------------ menu

    /** Extra lore for an entry (subclasses: ability text, follower, cooldowns ...). */
    protected List<String> extraLore(Player p, CollectionCore.Entry e, int level) { return List.of(); }

    /** Extra buttons of the subclass (slot -> action), drawn after the standard ones. */
    protected void extraButtons(Menu m) {}

    /** /<id>: entries (owned: click to activate/deactivate; essence mode: click to obtain), info, back, close. */
    public final class Menu extends AscendMenu {
        public Menu(Player viewer) { super(CollectionSystem.this.plugin, viewer, CollectionSystem.this.id, 5, CollectionSystem.this.title); }

        public void put(int slot, org.bukkit.inventory.ItemStack item, java.util.function.Consumer<org.bukkit.event.inventory.InventoryClickEvent> action) { set(slot, item, action); }

        public int at(String element, int def) { return slot(element, def); }

        public void refresh() { redraw(); }

        public Player who() { return viewer; }

        @Override
        protected void draw() {
            PlayerData d = plugin.data().get(viewer.getUniqueId());
            fillBackground(45);
            boolean open = unlocked(d);
            CollectionCore.State st = state(viewer.getUniqueId());
            List<String> info = new ArrayList<>();
            if (!open) info.add(plugin.realms().lockedMessage(feature, title));
            else {
                info.add("<gray>Active: <white>" + st.active.size() + "<dark_gray>/" + CollectionSystem.this.slots(d));
                info.add("<gray>Collected: <white>" + st.level.size() + "<dark_gray>/" + config.entries().size());
                if ("essence".equals(config.obtainMode())) {
                    info.add("<gray>Spirit Essence: <#B39DDB>" + Format.compact(plugin.essence().amount(viewer.getUniqueId())));
                    info.add("<gray>Next costs: <#B39DDB>" + Format.compact(CollectionCore.cost(config, st.level.size())));
                } else info.add("<gray>Found as rare drops while you play.");
                for (Map.Entry<String, Double> b : CollectionCore.activeBonuses(config, st).entrySet()) {
                    info.add("<gray>" + b.getKey() + ": <green>+" + Format.compact(b.getValue() * 100) + "%");
                }
            }
            set(slot("info", 4), UiItems.of(open ? "ui." + CollectionSystem.this.id + ".info" : "ui." + CollectionSystem.this.id + ".locked", "<white><bold>" + title, info));
            List<Integer> s = slots("entries", List.of(19, 20, 21, 22, 23, 24, 25));
            for (int i = 0; i < config.entries().size() && i < s.size(); i++) {
                CollectionCore.Entry e = config.entries().get(i);
                boolean owned = st.owns(e.key()), active = st.active.contains(e.key());
                int lv = st.level.getOrDefault(e.key(), 0);
                List<String> lore = new ArrayList<>();
                lore.add("<gray>" + e.desc());
                if (owned) {
                    lore.add("<gray>" + CollectionCore.stage(config, lv) + " <dark_gray>· <white>Level " + lv + "<dark_gray>/" + config.maxLevel());
                    if (config.xpPerAction() > 0 && lv < config.maxLevel()) {
                        lore.add(UiItems.bar(st.xp.getOrDefault(e.key(), 0.0) / CollectionCore.xpFor(config, lv), 16, e.color(), "#3A3A3A"));
                    }
                }
                for (String stat : e.stats().keySet()) {
                    lore.add("<gray>" + com.ascendinggens.ui.StatNames.of(stat) + ": <green>+" + Format.compact(CollectionCore.bonus(e, stat, Math.max(1, lv)) * 100) + "%"
                            + (owned ? "" : " <dark_gray>(at level 1)"));
                }
                lore.addAll(extraLore(viewer, e, lv));
                lore.add("");
                if (owned) lore.add(active ? "<green>▶ Active <dark_gray>(click to rest)" : "<yellow>Click to activate");
                else if ("essence".equals(config.obtainMode())) lore.add("<yellow>Click to obtain: <#B39DDB>" + Format.compact(CollectionCore.cost(config, st.level.size())) + " Spirit Essence");
                else lore.add("<dark_gray>Not found yet");
                set(s.get(i), UiItems.of(owned ? asset(e.key()) : "ui." + CollectionSystem.this.id + ".unknown",
                        (owned ? "<" + e.color() + ">" : "<gray>") + "<bold>" + e.name(), lore, active), ev -> {
                    if (!open) { deny(); return; }
                    String r = owned ? toggle(viewer, e.key()) : ("essence".equals(config.obtainMode()) ? obtain(viewer, e.key()) : "not found yet");
                    if (r != null) { deny(); Text.send(plugin, viewer, "<red>" + capital(r) + "."); }
                    else { click(); redraw(); }
                });
            }
            extraButtons(this);
            set(slot("back", 36), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); com.ascendinggens.ui.Hub.open(plugin, viewer); });
            set(slot("close", 40), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
        }
    }

    static String capital(String s) { return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1); }
}
