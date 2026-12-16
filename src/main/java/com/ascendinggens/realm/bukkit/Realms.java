package com.ascendinggens.realm.bukkit;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.config.ConfigFile;
import com.abyssalgens.data.PlayerData;
import com.abyssalgens.data.Toggle;
import com.abyssalgens.util.Format;
import com.abyssalgens.util.Notify;
import com.abyssalgens.util.Text;
import com.ascendinggens.realm.Realm;
import com.ascendinggens.realm.RealmConfig;
import com.ascendinggens.realm.RealmLadder;
import com.ascendinggens.storyui.StoryUi;
import com.ascendinggens.tribulation.Ceremonies;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Cultivation realms on top of prestige (realms.yml). Answers "where is this player on the ladder" for the sidebar,
 * chat, boss bar and menu, and runs the ceremony when a prestige crosses a stage or a realm (a Breakthrough).
 */
public final class Realms {

    private final AbyssalGens plugin;
    private RealmLadder ladder;
    private boolean announce = true, animation = true;

    public Realms(AbyssalGens plugin) {
        this.plugin = plugin;
    }

    public void load() {
        YamlConfiguration y = new ConfigFile(plugin, "realms.yml").loadVersioned();
        try {
            ladder = RealmConfig.parse(y);
        } catch (RuntimeException e) {
            plugin.getLogger().severe("realms.yml is invalid (" + e.getMessage() + "); using the built-in realms.");
            try (var in = plugin.getResource("realms.yml")) {
                ladder = RealmConfig.parse(YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8)));
            } catch (Exception again) {
                throw new IllegalStateException("built-in realms.yml is broken", again);
            }
        }
        announce = y.getBoolean("announce", true);
        animation = y.getBoolean("animation", true);
        plugin.getLogger().info("realms.yml: " + ladder.size() + " cultivation realms.");
    }

    public RealmLadder ladder() { return ladder; }

    /** realms.yml `animation`: false = no breakthrough ceremonies for anyone. */
    public boolean animation() { return animation; }

    public RealmLadder.Position of(PlayerData data) { return ladder.at(data.prestige()); }

    /** True when the player's realm has unlocked a feature (realms.yml `features`). Unknown features are open. */
    public boolean unlocked(PlayerData data, String feature) {
        int need = ladder.unlockIndex(feature);
        return need < 0 || (data != null && of(data).realmIndex() >= need);
    }

    /** The realm that unlocks a feature, or null. */
    public Realm unlockRealm(String feature) {
        int i = ladder.unlockIndex(feature);
        return i < 0 ? null : ladder.realm(i);
    }

    /** "<red>Spiritual Runes open at Qi Awakening (Prestige 10)." */
    public String lockedMessage(String feature, String what) {
        Realm r = unlockRealm(feature);
        return r == null ? "<red>" + what + " is not available." : "<red>" + what + " opens at <" + r.color() + ">" + r.name()
                + " <gray>(Prestige " + Format.full(r.prestige()) + ")<red>.";
    }

    // ------------------------------------------------------------------ text

    /** "<#7DF0C4>Qi Awakening III" (MiniMessage), for the sidebar and boss bar. */
    public String shortTag(RealmLadder.Position p) {
        return "<" + p.realm().color() + ">" + p.shortLabel();
    }

    /** The chat tag: the realm in its colour, hover for the full name, stage and prestige. */
    public Component chatTag(PlayerData data) {
        RealmLadder.Position p = of(data);
        return Text.parse("<" + p.realm().color() + ">[" + p.realm().shortName() + "]").hoverEvent(HoverEvent.showText(
                Text.parse("<" + p.realm().color() + "><bold>" + p.realm().name() + "</bold>\n<gray>Stage: <white>" + p.stageName()
                        + "\n<gray>Prestige: <white>" + Format.full(data.prestige()) + "\n<dark_gray>/realm")));
    }

    // ------------------------------------------------------------------ ceremonies

    /** Called after a player's prestige changed (normal, bulk, auto or admin). */
    public void onPrestige(Player player, long before, long after, boolean auto) {
        if (ladder == null || player == null || !player.isOnline()) return;
        switch (ladder.change(before, after)) {
            case REALM -> {
                List<Realm> entered = ladder.realmsEntered(before, after);
                breakthrough(player, entered.get(entered.size() - 1), entered.size(), () -> introduce(player, entered));
            }
            case STAGE -> stageUp(player, ladder.at(after), auto);
            default -> { if (!auto) small(player, ladder.at(after), false); }
        }
    }

    /** True while a breakthrough has the player's screen, or when this prestige starts one: it shows its own title. */
    public boolean ceremony(Player player, long before, long after) {
        if (ladder == null || plugin.tribulations() == null) return false;
        Ceremonies c = plugin.tribulations().ceremonies();
        return c.active(player) || (animation && c.wanted(player) && ladder.change(before, after) == RealmLadder.Change.REALM);
    }

    /** Onboarding: every system the new realm(s) opened. */
    private static void introduce(Player player, List<Realm> entered) {
        for (Realm r : entered) for (String f : r.features()) {
            String[] d = com.ascendinggens.ui.Hub.describe(f);
            if (d == null) continue;
            player.sendMessage(Text.parse("<gold>✦ New: <white><bold>" + d[0] + "</bold> <gray>- " + d[2]
                    + ". <yellow><click:run_command:/" + d[1] + ">[/" + d[1] + "]</click> <dark_gray>· all systems: /ascend"));
        }
    }

    private void small(Player player, RealmLadder.Position p, boolean stage) {
        if (animation && plugin.tribulations() != null) plugin.tribulations().ceremonies().small(player, p.realm(), stage);
    }

    private void stageUp(Player player, RealmLadder.Position p, boolean auto) {
        player.sendActionBar(Text.parse("<gray>Your cultivation deepens: <" + p.realm().color() + "><bold>" + p.label()));
        if (!auto) com.ascendinggens.assets.Assets.get().play(player, "realm.stage", 0.9f, 1.0f);
        if (!auto) small(player, p, true);
    }

    /**
     * The breakthrough into a new realm. The ceremony plays first; the title, the chat line, what it opened and the
     * announcement come at its reveal (at once when the player turned ceremonies off). {@code skipped} > 1 when a bulk
     * prestige passed several realms at once (only the highest gets the ceremony).
     */
    private void breakthrough(Player player, Realm realm, int skipped, Runnable after) {
        Runnable reveal = () -> {
            announce(player, realm, skipped);
            after.run();
        };
        if (plugin.tribulations() == null) reveal.run();
        else plugin.tribulations().breakthrough(player, realm, ladder.indexOf(realm.key()), reveal);
    }

    private void announce(Player player, Realm realm, int skipped) {
        String c = realm.color();
        if (StoryUi.get() != null) StoryUi.get().breakthrough(player, realm);
        Text.send(plugin, player, "<gray>You broke through to <" + c + "><bold>" + realm.name() + "</bold><gray>."
                + (skipped > 1 ? " <dark_gray>(+" + (skipped - 1) + " realm" + (skipped == 2 ? "" : "s") + " passed)" : "")
                + (realm.unlocks().isBlank() ? "" : " <gray>Unlocked: <white>" + realm.unlocks() + "<gray>.") + " <dark_gray>/realm");
        if (announce) {
            Notify.broadcast(plugin, Toggle.PRESTIGE_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<white><player> <gray>broke through to <" + c + "><bold><realm></bold><gray>!",
                    Text.ph("player", player.getName()), Text.ph("realm", realm.name())));
        }
    }
}
