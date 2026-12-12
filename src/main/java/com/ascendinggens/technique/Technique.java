package com.ascendinggens.technique;

/**
 * A spiritual technique: the presentation and identity layer over one enchant's mechanic (the enchant keeps doing the
 * gameplay maths in RewardEngine; the technique gives it a name, a choreography and its visual assets).
 *
 * @param id            stable id (qi_gathering, dragons_descent ...); asset IDs are technique.&lt;id&gt;.*
 * @param name          display name
 * @param enchant       the enchant id whose procs trigger it (techniques.yml can rebind)
 * @param priority      when several techniques fire in one action, only the highest priority animates
 * @param cooldownTicks least ticks between two animations of this technique for one player
 */
public record Technique(String id, String name, String enchant, int priority, int cooldownTicks) {
    public Technique {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("technique without id");
        if (cooldownTicks < 0) cooldownTicks = 0;
    }

    public String iconAsset() { return "technique." + id + ".icon"; }
}
