package com.ascendinggens.present;

import net.kyori.adventure.text.Component;

/**
 * One title on screen. Built by {@link com.ascendinggens.storyui.StoryUi} for the usual moments; a system with its own
 * cinematic builds one directly.
 *
 * @param key       moments with the same key never queue twice: the newer one replaces the waiting one
 * @param sound     sound asset id played when it appears, or null
 * @param expiresMs dropped when it had to wait longer than this
 */
public record Moment(String key, Priority priority, Component title, Component subtitle,
                     int fadeInMs, int stayMs, int fadeOutMs, String sound, int expiresMs) {

    public static Moment of(String key, Priority priority, Component title, Component subtitle, String sound) {
        return new Moment(key, priority, title, subtitle, 250, 2200, 500, sound, 20_000);
    }

    public Moment times(int in, int stay, int out) {
        return new Moment(key, priority, title, subtitle, in, stay, out, sound, expiresMs);
    }

    public Moment expires(int ms) {
        return new Moment(key, priority, title, subtitle, fadeInMs, stayMs, fadeOutMs, sound, ms);
    }

    public int totalMs() { return fadeInMs + stayMs + fadeOutMs; }
}
