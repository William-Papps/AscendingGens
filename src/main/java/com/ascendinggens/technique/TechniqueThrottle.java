package com.ascendinggens.technique;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Decides which technique animation (if any) plays for one action. Pure logic, unit tested.
 *
 * <ul>
 *   <li>One animation per action: the highest-priority technique among those that fired (ties: the bigger proc).</li>
 *   <li>A technique still cooling down for this player is skipped (the next candidate may play instead).</li>
 *   <li>A player can't start a new animation within {@code playerGapTicks} of the last one (spam guard for fast
 *   mining and AFK-speed actions); an ultimate ({@code priority >= ultimatePriority}) ignores the gap.</li>
 * </ul>
 * Gameplay never depends on this: rewards are paid whether or not an animation plays.
 */
public final class TechniqueThrottle {

    /** A technique that fired in this action, with the size of its proc (units / multiplier). */
    public record Trigger(Technique technique, double magnitude) {}

    private final int playerGapTicks;
    private final int ultimatePriority;
    private final Map<UUID, Long> lastAny = new HashMap<>();
    private final Map<UUID, Map<String, Long>> nextAllowed = new HashMap<>();

    public TechniqueThrottle(int playerGapTicks, int ultimatePriority) {
        this.playerGapTicks = Math.max(0, playerGapTicks);
        this.ultimatePriority = ultimatePriority;
    }

    /** Picks and books the trigger to animate, or null. */
    public Trigger choose(UUID player, List<Trigger> fired, long nowTick) {
        if (fired == null || fired.isEmpty()) return null;
        Map<String, Long> next = nextAllowed.computeIfAbsent(player, k -> new HashMap<>());
        Long last = lastAny.get(player);
        Trigger best = null;
        for (Trigger t : fired) {
            Technique tech = t.technique();
            if (next.getOrDefault(tech.id(), Long.MIN_VALUE) > nowTick) continue;
            boolean ultimate = tech.priority() >= ultimatePriority;
            if (!ultimate && last != null && nowTick - last < playerGapTicks) continue;
            if (best == null || tech.priority() > best.technique().priority()
                    || (tech.priority() == best.technique().priority() && t.magnitude() > best.magnitude())) best = t;
        }
        if (best != null) {
            next.put(best.technique().id(), nowTick + best.technique().cooldownTicks());
            lastAny.put(player, nowTick);
        }
        return best;
    }

    public void forget(UUID player) {
        lastAny.remove(player);
        nextAllowed.remove(player);
    }
}
