package com.ascendinggens.cultivation;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.gameplay.Multipliers;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Cultivation realms on top of the Ascension (prestige) count: display, the realm reward bonus (one ADDITIVE
 * modifier group "realm"), feature unlock checks and breakthrough moments. Config: realms.yml.
 */
public final class Realms {

    private final AbyssalGens plugin;
    private RealmLadder ladder;
    private boolean announce;
    private boolean effect;

    public Realms(AbyssalGens plugin) {
        this.plugin = plugin;
        reload();
        // One "Realm" multiplier on every reward except Credits (shown in /multi as "Realm").
        plugin.multipliers().register(new Multipliers.Source() {
            @Override public String name() { return "Realm"; }
            @Override public double get(PlayerData data, com.abyssalgens.currency.Reward reward) {
                if (reward == com.abyssalgens.currency.Reward.CREDITS) return 1;
                return 1 + ladder.bonus(data.prestige());
            }
        });
    }

    public void reload() {
        YamlConfiguration yaml = new ConfigFile(plugin, "realms.yml").loadVersioned();
        List<RealmLadder.Realm> list = new ArrayList<>();
        ConfigurationSection sec = yaml.getConfigurationSection("realms");
        if (sec != null) {
            for (String id : sec.getKeys(false)) {
                ConfigurationSection r = sec.getConfigurationSection(id);
                if (r == null) continue;
                list.add(new RealmLadder.Realm(id, r.getString("name", id), r.getString("color", "#FFFFFF"),
                        r.getLong("threshold"), r.getInt("layers", 9), r.getDouble("bonus", 0),
                        r.getStringList("unlocks"), r.getString("blurb", "")));
            }
        }
        list.sort((a, b) -> Long.compare(a.threshold(), b.threshold()));
        ladder = new RealmLadder(list, yaml.getDouble("final-layer-growth", 1.5));
        announce = yaml.getBoolean("breakthrough.announce", true);
        effect = yaml.getBoolean("breakthrough.effect", true);
    }

    public RealmLadder ladder() { return ladder; }

    public RealmLadder.Position position(PlayerData data) {
        return ladder.position(data.prestige());
    }

    /** True if the player's realm has unlocked a feature (features no realm lists are always unlocked). */
    public boolean unlocked(PlayerData data, String feature) {
        return ladder.unlocked(feature, data.prestige());
    }

    /** "Qi Awakening III" in the realm's colour, as MiniMessage. */
    public String label(PlayerData data) {
        RealmLadder.Position p = position(data);
        return "<" + p.realm().color() + ">" + p.realm().name() + " " + RealmLadder.roman(p.layer());
    }

    /** Called by Leveling after every (bulk) Ascension. */
    public void ascended(Player player, PlayerData data, int from, int to, boolean auto) {
        RealmLadder.Position before = ladder.position(from);
        RealmLadder.Position after = ladder.position(to);
        if (after.realmIndex() > before.realmIndex()) {
            breakthrough(player, data, after);
        } else if (after.layer() > before.layer() && !auto) {
            Text.send(plugin, player, "<gray>Your cultivation deepens: <realm>",
                    Text.ph("realm", Text.parse(label(data))));
        }
    }

    private void breakthrough(Player player, PlayerData data, RealmLadder.Position pos) {
        RealmLadder.Realm realm = pos.realm();
        boolean seen = data.realmSeen() >= pos.realmIndex();
        if (!seen) data.realmSeen(pos.realmIndex());
        String color = realm.color();
        player.showTitle(Title.title(
                Text.parse("<gradient:" + color + ":#E8C15A><bold>" + realm.name().toUpperCase(java.util.Locale.ROOT)),
                Text.parse("<#F5F0E1>Breakthrough!"),
                Title.Times.times(Duration.ofMillis(seen ? 200 : 600), Duration.ofMillis(seen ? 1800 : 3500), Duration.ofMillis(800))));
        player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
        Text.send(plugin, player, "<dark_gray>✦ <gradient:" + color + ":#E8C15A><bold><name></bold></gradient> <dark_gray>✦\n<#F5F0E1><blurb>",
                Text.ph("name", realm.name()), Text.ph("blurb", realm.blurb()));
        if (realm.bonus() > 0) {
            Text.send(plugin, player, "<gray>Realm reward: <#E8C15A>+<pct>% <gray>to all rewards <dark_gray>(x<total> from realms)",
                    Text.ph("pct", Format.compact(realm.bonus() * 100)),
                    Text.ph("total", Format.compact(1 + ladder.bonus(data.prestige()))));
        }
        for (String f : realm.unlocks()) {
            Text.send(plugin, player, "<gray>Unlocked: <#7FE0B0><feature><soon>", Text.ph("feature", FeatureNames.name(f)),
                    Text.ph("soon", FeatureNames.implemented(f) ? "" : " <dark_gray>(coming soon)"));
        }
        if (announce) {
            Notify.broadcast(plugin, Toggle.PRESTIGE_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<#F5F0E1><player> <gray>broke through to <gradient:" + color + ":#E8C15A><bold><realm></bold></gradient><gray>!",
                    Text.ph("player", player.getName()), Text.ph("realm", realm.name())));
        }
        if (effect && plugin.fx() != null) {
            plugin.fx().play(BreakthroughFx.create(parse(color), seen), player, player.getLocation());
        }
        plugin.multipliers().invalidate(data);
    }

    static Color parse(String hex) {
        try {
            return Color.fromRGB(Integer.parseInt(hex.replace("#", ""), 16));
        } catch (RuntimeException e) {
            return Color.WHITE;
        }
    }
}
