package com.ascendinggens.storyui;

import org.bukkit.entity.Player;

import java.util.List;
import java.util.UUID;

/** Implemented by the Sect War system, read by the sect screens. Register with {@code StoryUi.get().sects(source)}. */
public interface SectSource {

    /**
     * @param key     "dragon", "phoenix" or "tiger": picks the art ("sect.dragon.emblem" ...)
     * @param color   "#RRGGBB"
     * @param place   1, 2 or 3 this week
     * @param buff    what it does in two words: "Spirit Stones"
     * @param bonus   how much right now: "+30%"
     * @param score   this week's sect score (its counted members only)
     */
    record Sect(String key, String name, String color, int place, String buff, String bonus, double score, int members) {}

    /** One of the members whose points count. */
    record Member(UUID id, String name, double points) {}

    /**
     * The player's own part.
     *
     * @param sect        key, or null without a sect
     * @param points      this week
     * @param rank        place inside the sect, 0 = none yet
     * @param counted     how many members count towards the score (10)
     * @param toCount     points still missing to be one of them; 0 when the player counts
     * @param weekEndsMs  epoch millis of the end of the week
     */
    record Me(String sect, double points, int rank, int counted, double toCount, long weekEndsMs) {}

    /** Whether sects are open for this player, and if not what opens them ("Finish Arc I"); null when open. */
    String locked(Player player);

    List<Sect> sects(Player player);

    Me me(Player player);

    /** The counted members of a sect, best first (at most ten). */
    List<Member> top(String sect);

    /** Why the player can't join it now, in a few words ("Switch in 5h"); null when a click would join. */
    String blocked(Player player, String sect);

    /** Joins or switches. The screen has already checked {@link #blocked}. True when it happened. */
    boolean join(Player player, String sect);
}
