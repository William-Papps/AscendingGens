package com.ascendinggens.storyui;

import com.abyssalgens.AbyssalGens;
import com.abyssalgens.util.Text;
import com.ascendinggens.present.BarChannel;
import com.ascendinggens.present.BarView;
import com.ascendinggens.present.Moment;
import com.ascendinggens.present.Presentation;
import com.ascendinggens.present.Priority;
import com.ascendinggens.realm.Realm;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Everything the Chronicle, sect, trial and realm systems say to the player's screen. Engines call these methods and
 * implement {@link ChronicleSource} / {@link SectSource}; they never build titles, boss bars or menus themselves.
 * Main thread only. docs/STORY_UI_STYLE.md shows each one.
 */
public final class StoryUi {

    private static StoryUi instance;

    private final AbyssalGens plugin;
    private final Presentation stage;
    private ChronicleSource chronicle;
    private SectSource sects;

    public StoryUi(AbyssalGens plugin, Presentation stage) {
        this.plugin = plugin;
        this.stage = stage;
        instance = this;
    }

    public static StoryUi get() { return instance; }

    // ------------------------------------------------------------------ data

    /** The Chronicle engine registers itself here when it starts. */
    public void chronicle(ChronicleSource source) { this.chronicle = source; }

    /** The Sect War system registers itself here when it starts. */
    public void sects(SectSource source) { this.sects = source; }

    public ChronicleSource chronicle() { return chronicle; }

    public SectSource sects() { return sects; }

    // ------------------------------------------------------------------ screens

    /** The Chronicle (/story). */
    public void openChronicle(Player p) { }

    /** Choose or look at the sects (/sect). */
    public void openSects(Player p) { }

    /** This week's Sect War with the player's own contribution (/sect war). */
    public void openWar(Player p) { }

    // ------------------------------------------------------------------ Chronicle

    /** The current goal. Call it whenever the count changes. */
    public void objective(Player p, BarView.Objective view) { stage.bar(p, BarChannel.OBJECTIVE, view); }

    public void clearObjective(Player p) { stage.clearBar(p, BarChannel.OBJECTIVE); }

    /** One story line. {@code speaker} null for the narrator, else "Shen Yue". */
    public void line(Player p, String speaker, String text) {
        stage.show(p, Moment.of("line", Priority.STORY, Component.empty(),
                Text.parseFresh((speaker == null ? "" : "<#E3C26B>" + speaker + "  ") + "<#F4EBD9>" + Text.MM.escapeTags(text)), null));
    }

    /** A chapter was finished. {@code icon} is the chapter's asset id, {@code reward} a few words or null. */
    public void chapterComplete(Player p, String icon, String name, String reward) {
        stage.show(p, Moment.of("chapter", Priority.CHAPTER, Component.empty(),
                Text.parseFresh("<#7DF0C4>✔ <#F4EBD9>" + Text.MM.escapeTags(name) + (reward == null ? "" : "  <#E3C26B>" + Text.MM.escapeTags(reward))), "realm.stage"));
    }

    /** A whole arc was finished. */
    public void arcComplete(Player p, String icon, int number, String name) {
        stage.show(p, Moment.of("arc", Priority.CHAPTER, Text.parseFresh("<#E3C26B>" + Text.MM.escapeTags(name)),
                Text.parseFresh("<#F4EBD9>Arc complete"), "fx.gong").times(400, 3200, 800));
    }

    /** A system opened: "runes", "sects", "dao" ... (icon asset "unlock.&lt;system&gt;"). */
    public void unlock(Player p, String system, String name) {
        stage.show(p, Moment.of("unlock." + system, Priority.UNLOCK, Component.empty(),
                Text.parseFresh("<#7DF0C4>New  <#F4EBD9>" + Text.MM.escapeTags(name)), "technique.proc.medium"));
    }

    // ------------------------------------------------------------------ arc bosses

    /** The boss appears. {@code crest} "boss.stone_husk". */
    public void trialIntro(Player p, String crest, String name, String color, String line) {
        stage.show(p, Moment.of("trial.intro", Priority.TRIAL, Text.parseFresh("<" + color + ">" + Text.MM.escapeTags(name)),
                Text.parseFresh("<#F4EBD9>" + (line == null ? "" : Text.MM.escapeTags(line))), "fx.gong"));
    }

    /** The boss's health. Call it on every hit. */
    public void trial(Player p, BarView.Trial view) { stage.bar(p, BarChannel.TRIAL, view); }

    public void clearTrial(Player p) { stage.clearBar(p, BarChannel.TRIAL); }

    public void trialWon(Player p, String crest, String name, String color) {
        stage.show(p, Moment.of("trial.won", Priority.TRIAL, Text.parseFresh("<#E3C26B>Victory"),
                Text.parseFresh("<" + color + ">" + Text.MM.escapeTags(name) + " <#F4EBD9>defeated"), "reward.jackpot"));
    }

    // ------------------------------------------------------------------ sects

    public void sectJoined(Player p, String key, String name, String color) {
        stage.show(p, Moment.of("sect.joined", Priority.UNLOCK, Text.parseFresh("<" + color + ">" + Text.MM.escapeTags(name)),
                Text.parseFresh("<#F4EBD9>Your sect"), "fx.gong"));
    }

    /** A new week started. {@code place} is where the player's own sect finished, 0 without a sect. */
    public void weekWon(Player p, String key, String name, String color, int place) {
        stage.show(p, Moment.of("sect.week", Priority.UNLOCK, Text.parseFresh("<" + color + ">" + Text.MM.escapeTags(name)),
                Text.parseFresh("<#F4EBD9>won the week"), "fx.gong").times(400, 3200, 800));
    }

    // ------------------------------------------------------------------ realms

    /** A new realm was reached. */
    public void breakthrough(Player p, Realm realm) {
        stage.show(p, Moment.of("breakthrough", Priority.BREAKTHROUGH,
                Text.parseFresh("<" + realm.color() + "><bold>" + realm.name().toUpperCase(java.util.Locale.ROOT)),
                Text.parseFresh("<#F4EBD9>Breakthrough!" + (realm.unlocks().isBlank() ? "" : "  <#E3C26B>" + realm.unlocks())), null)
                .times(400, 3200, 900));
    }
}
