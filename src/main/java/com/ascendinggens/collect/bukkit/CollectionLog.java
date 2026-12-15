package com.ascendinggens.collect.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Text;
import com.ascendinggens.modifier.Modifier;
import com.ascendinggens.mutation.MutationCore;
import com.ascendinggens.profile.ProfileComponent;
import com.ascendinggens.rune.RuneConfig;
import com.ascendinggens.rune.RuneState;
import com.ascendinggens.showroom.Showroom;
import com.ascendinggens.ui.AscendMenu;
import com.ascendinggens.ui.UiItems;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The Collection Log (collection.yml): one score over everything collectible. Milestones give one-time rewards
 * (claimed from the menu) and permanent stat bonuses while the score is reached (worked out from the score, so they
 * can't be duplicated). Group "collection", capped.
 */
public final class CollectionLog {

    /** A milestone: score needed, one-time essence / rune rolls / Credits, and a permanent stat bonus. */
    record Milestone(int score, double essence, long runeRolls, long credits, String stat, double bonus) {}

    public static final ProfileComponent<Set<Integer>> CLAIMED = new ProfileComponent<>() {
        @Override public String key() { return "collection"; }
        @Override public Set<Integer> fresh() { return new LinkedHashSet<>(); }
        @Override public Set<Integer> read(ConfigurationSection in) {
            Set<Integer> s = new LinkedHashSet<>();
            if (in != null) s.addAll(in.getIntegerList("claimed"));
            return s;
        }
        @Override public void write(Set<Integer> s, ConfigurationSection out) { out.set("claimed", new ArrayList<>(s)); }
    };

    private final AbyssalGens plugin;
    private final List<Milestone> milestones = new ArrayList<>();

    public CollectionLog(AbyssalGens plugin) { this.plugin = plugin; }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "collection.yml").loadVersioned();
        milestones.clear();
        for (Map<?, ?> m : y.getMapList("milestones")) {
            milestones.add(new Milestone(((Number) m.get("score")).intValue(), n(m, "essence"), (long) n(m, "rune-rolls"), (long) n(m, "credits"),
                    m.get("stat") == null ? null : String.valueOf(m.get("stat")), n(m, "bonus")));
        }
        plugin.multipliers().engine().capGroup("collection", y.getDouble("group-cap", 1.0));
    }

    private static double n(Map<?, ?> m, String k) { return m.get(k) instanceof Number x ? x.doubleValue() : 0; }

    public void start() {
        plugin.profiles().register(CLAIMED);
        plugin.multipliers().engine().register((data, stat, activity, out) -> {
            if (data == null || !plugin.profiles().isLoaded(data.uuid())) return;
            int score = -1;
            double sum = 0;
            for (Milestone m : milestones) {
                if (m.stat() == null || !m.stat().equals(stat)) continue;
                if (score < 0) score = score(data.uuid());
                if (score >= m.score()) sum += m.bonus();
            }
            if (sum > 0) out.accept(Modifier.additive("collection", "collection", stat, sum));
        });
    }

    /** category -> {have, total} */
    public Map<String, int[]> categories(UUID id) {
        Map<String, int[]> out = new LinkedHashMap<>();
        RuneConfig rc = plugin.runes().config();
        RuneState rs = plugin.runes().state(id);
        int runes = 0;
        for (var f : rc.families()) for (var r : rc.rarities()) if (rs.copies(f.key(), r.key()) > 0) runes++;
        out.put("Runes", new int[]{runes, rc.families().size() * rc.rarities().size()});
        MutationCore.State ms = plugin.mutations().state(id);
        out.put("Mutations", new int[]{ms.discovered.size(), plugin.mutations().config().mutations().size()});
        out.put("Companions", new int[]{plugin.companions().state(id).level.size(), plugin.companions().config().entries().size()});
        out.put("Bloodlines", new int[]{plugin.bloodlines().state(id).level.size(), plugin.bloodlines().config().entries().size()});
        out.put("Artefacts", new int[]{plugin.artefacts().state(id).level.size(), plugin.artefacts().config().entries().size()});
        int evolved = 0;
        for (String t : plugin.techniques().all().keySet()) if (plugin.techniques().stage(plugin.techniques().mastery(id, t)) >= 1) evolved++;
        out.put("Evolved techniques", new int[]{evolved, plugin.techniques().all().size()});
        return out;
    }

    public int score(UUID id) {
        int s = 0;
        for (int[] v : categories(id).values()) s += v[0];
        return s;
    }

    /** Claims a milestone's one-time rewards. Returns null on success, else the reason. */
    public String claim(Player p, Milestone m) {
        Set<Integer> claimed = plugin.profiles().state(p.getUniqueId(), CLAIMED);
        if (claimed.contains(m.score())) return "already claimed";
        if (score(p.getUniqueId()) < m.score()) return "needs a collection score of " + m.score();
        claimed.add(m.score());
        if (m.essence() > 0) plugin.essence().add(p.getUniqueId(), m.essence());
        if (m.runeRolls() > 0) plugin.runes().giveRolls(p.getUniqueId(), m.runeRolls());
        PlayerData data = plugin.data().get(p.getUniqueId());
        if (m.credits() > 0 && data != null) {
            long given = com.ascendinggens.store.SeasonCredits.grant(plugin, data, m.credits());
            if (given < m.credits()) Text.send(plugin, p, com.ascendinggens.store.SeasonCredits.line(m.credits(), given));
        }
        plugin.profiles().markDirty(p.getUniqueId());
        return null;
    }

    /** Milestone scores (in order). */
    public List<Integer> milestoneScores() { return milestones.stream().map(Milestone::score).toList(); }

    /** Claims the milestone with this score (tests and admin tools). Null on success, else the reason. */
    public String claim(Player p, int score) {
        for (Milestone m : milestones) if (m.score() == score) return claim(p, m);
        return "no milestone at score " + score;
    }

    public void registerShowroom(Showroom showroom) {
        showroom.register("interface", "collection", "Open the Collection Log", (p, a) -> new Menu(p).open());
    }

    public org.bukkit.command.TabExecutor command() { return com.ascendinggens.core.Commands.forPlayer(p -> new Menu(p).open()); }

    /** /collection. Elements (layouts.yml "collection"): score, categories[6], milestones[], back, close. */
    public final class Menu extends AscendMenu {
        Menu(Player viewer) { super(CollectionLog.this.plugin, viewer, "collection", 5, "Collection Log"); }

        @Override
        protected void draw() {
            fillBackground(45);
            UUID id = viewer.getUniqueId();
            int score = score(id);
            int max = 0;
            Map<String, int[]> cats = categories(id);
            for (int[] v : cats.values()) max += v[1];
            set(slot("score", 4), UiItems.of("ui.collection.score", "<white><bold>Collection score: <gold>" + score + "<dark_gray>/" + max,
                    List.of("<gray>Every distinct rune, mutation, companion,", "<gray>bloodline, artefact and evolved technique", "<gray>counts once.")));
            List<Integer> cs = slots("categories", List.of(10, 11, 12, 14, 15, 16));
            int i = 0;
            for (var e : cats.entrySet()) {
                if (i >= cs.size()) break;
                String key = e.getKey().toLowerCase().replace(' ', '_');
                set(cs.get(i++), UiItems.of("ui.collection." + key, "<white><bold>" + e.getKey(),
                        List.of("<gray>" + e.getValue()[0] + "<dark_gray>/" + e.getValue()[1] + " <gray>collected",
                                UiItems.bar(e.getValue()[0] / (double) Math.max(1, e.getValue()[1]), 16, "#F2C14E", "#3A3A3A"))));
            }
            Set<Integer> claimed = plugin.profiles().state(id, CLAIMED);
            List<Integer> ms = slots("milestones", List.of(28, 29, 30, 31, 32, 33, 34));
            for (int k = 0; k < milestones.size() && k < ms.size(); k++) {
                Milestone m = milestones.get(k);
                boolean reached = score >= m.score(), got = claimed.contains(m.score());
                List<String> lore = new ArrayList<>();
                if (m.essence() > 0) lore.add("<gray>+" + Format.compact(m.essence()) + " Spirit Essence");
                if (m.runeRolls() > 0) lore.add("<gray>+" + Format.full(m.runeRolls()) + " rune rolls");
                if (m.credits() > 0) lore.add("<gray>+<#FFD54F>✦" + Format.full(m.credits()) + " Celestial Jade");
                if (m.stat() != null) lore.add("<gray>Permanent: <green>+" + Format.compact(m.bonus() * 100) + "% " + com.ascendinggens.ui.StatNames.of(m.stat()));
                lore.add("");
                lore.add(got ? "<green>✔ Claimed" : reached ? "<yellow>Click to claim" : "<red>Score " + m.score() + " needed");
                set(ms.get(k), UiItems.of(got ? "ui.collection.claimed" : reached ? "ui.collection.ready" : "ui.collection.locked",
                        (reached ? "<gold>" : "<gray>") + "<bold>Milestone " + m.score(), lore, reached && !got), e -> {
                    String r = claim(viewer, m);
                    if (r != null) { deny(); Text.send(plugin, viewer, "<red>" + r + "."); return; }
                    viewer.playSound(viewer.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8f, 1.3f);
                    redraw();
                });
            }
            set(slot("back", 36), UiItems.of("ui.common.back", "<gray>Back", List.of()), e -> { click(); com.ascendinggens.ui.Hub.open(plugin, viewer); });
            set(slot("close", 40), UiItems.of("ui.common.close", "<red>Close", List.of()), e -> viewer.closeInventory());
            PlayerData d = plugin.data().get(id);
            if (d != null) plugin.multipliers().invalidate(d);
        }
    }
}
