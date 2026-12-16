package com.ascendinggens.storyui;

import com.ascendinggens.present.BarView;
import org.bukkit.entity.Player;

import java.util.List;

/** Implemented by the Chronicle engine, read by the Chronicle screens. Register with {@code StoryUi.get().chronicle(source)}. */
public interface ChronicleSource {

    /**
     * @param key     stable id, e.g. "arc_1"
     * @param icon    asset id, e.g. "arc.shard"
     * @param number  1, 2, 3 ... (drawn as I, II, III)
     * @param name    "The Shard Wakes"
     * @param opensAt for a locked arc, what opens it in a few words ("Finish Arc I"); else ""
     * @param reward  what finishing the arc opens ("Sects"), or ""
     */
    record Arc(String key, String icon, int number, String name, Progress state, String opensAt, String reward,
               List<Chapter> chapters) {}

    /**
     * @param icon  asset id: "chapter.mine", "boss.stone_husk" ...
     * @param name  the goal in at most about 18 characters: "Mine blocks"
     * @param line  the story line of this chapter; shown once it is reached
     * @param boss  drawn with the boss frame
     */
    record Chapter(String key, String icon, String name, String line, Progress state, double done, double goal, boolean boss) {
        public BarView.Objective objective() { return new BarView.Objective(icon, name, done, goal); }
    }

    /** Every arc the player may know about, in order. Called when a screen opens and every second while it is open. */
    List<Arc> arcs(Player player);
}
