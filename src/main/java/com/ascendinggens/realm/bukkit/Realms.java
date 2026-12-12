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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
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
                breakthrough(player, entered.get(entered.size() - 1), entered.size(), ladder.at(after), true);
                // onboarding: introduce every system the new realm(s) opened
                for (Realm r : entered) for (String f : r.features()) {
                    String[] d = com.ascendinggens.ui.Hub.describe(f);
                    if (d == null) continue;
                    player.sendMessage(Text.parse("<gold>✦ New: <white><bold>" + d[0] + "</bold> <gray>- " + d[2]
                            + ". <yellow><click:run_command:/" + d[1] + ">[/" + d[1] + "]</click> <dark_gray>· all systems: /ascend"));
                }
            }
            case STAGE -> stageUp(player, ladder.at(after), auto);
            default -> { }
        }
    }

    private void stageUp(Player player, RealmLadder.Position p, boolean auto) {
        player.sendActionBar(Text.parse("<gray>Your cultivation deepens: <" + p.realm().color() + "><bold>" + p.label()));
        if (!auto) player.playSound(player.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 1.2f);
    }

    /**
     * The breakthrough into a new realm: title, sounds, announcement and the animation. {@code skipped} > 1 when a bulk
     * prestige passed several realms at once (only the highest gets the ceremony). {@code broadcast} false for
     * showroom previews.
     */
    public void breakthrough(Player player, Realm realm, int skipped, RealmLadder.Position at, boolean broadcast) {
        breakthrough(player, realm, skipped, at, broadcast, player.getLocation());
    }

    /** As above, with the animation played at {@code where} (the showroom stages it in front of the viewer). */
    public void breakthrough(Player player, Realm realm, int skipped, RealmLadder.Position at, boolean broadcast,
                             org.bukkit.Location where) {
        String c = realm.color();
        player.showTitle(Title.title(
                Text.parse("<" + c + "><bold>" + realm.name().toUpperCase(java.util.Locale.ROOT)),
                Text.parse("<gray>Breakthrough!" + (skipped > 1 ? " <dark_gray>(+" + (skipped - 1) + " realms passed)" : "")
                        + (realm.unlocks().isBlank() ? "" : " <dark_gray>· <white>" + realm.unlocks())),
                Title.Times.times(Duration.ofMillis(400), Duration.ofMillis(3200), Duration.ofMillis(900))));
        int idx = ladder.indexOf(realm.key());
        if (animation && plugin.fx() != null && plugin.tribulations() != null && plugin.tribulations().isTribulation(idx)) {
            plugin.tribulations().trial(player, realm, idx, where, !broadcast);       // AscendingGens: Heavenly Tribulation
        } else if (animation && plugin.fx() != null) {
            plugin.fx().play(BreakthroughFx.create(realm), player, where);
        } else {
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 0.8f);
        }
        Text.send(plugin, player, "<gray>You broke through to <" + c + "><bold>" + realm.name() + "</bold><gray>."
                + (realm.unlocks().isBlank() ? "" : " <gray>Unlocked: <white>" + realm.unlocks() + "<gray>.") + " <dark_gray>/realm");
        if (broadcast && announce) {
            Notify.broadcast(plugin, Toggle.PRESTIGE_BROADCASTS, Text.parse(plugin.getConfig().getString("prefix", "")
                            + "<white><player> <gray>broke through to <" + c + "><bold><realm></bold><gray>!",
                    Text.ph("player", player.getName()), Text.ph("realm", realm.name())));
        }
    }
}
