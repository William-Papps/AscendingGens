package com.ascendinggens.present;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides which moment one player sees now (pure logic, no Bukkit; time is passed in).
 * <ul>
 * <li>One moment at a time. A strictly higher priority cuts in at once, anything else waits.</li>
 * <li>Highest priority first, then oldest first. Same key: the newer replaces the waiting one.</li>
 * <li>A cinematic holds the stage ({@link #hold}): moments below its priority wait until it lets go, its own pass.</li>
 * <li>A moment that waited longer than its expiry is dropped, so nothing old pops up minutes later. Time spent behind a
 *     hold doesn't count.</li>
 * </ul>
 */
public final class StageQueue {

    static final int MAX_WAITING = 6;

    private static final class Waiting {
        final Moment m;
        long since;
        Waiting(Moment m, long since) { this.m = m; this.since = since; }
    }

    private final List<Waiting> waiting = new ArrayList<>();
    private Moment current;
    private long currentEnds;
    private String holder;
    private Priority holdPriority;
    private long holdEnds, lastPoll = Long.MIN_VALUE;

    public void offer(Moment m, long now) {
        waiting.removeIf(w -> w.m.key().equals(m.key()));
        waiting.add(new Waiting(m, now));
        if (waiting.size() > MAX_WAITING) {
            Waiting lowest = waiting.get(0);
            for (Waiting w : waiting) if (w.m.priority().compareTo(lowest.m.priority()) < 0) lowest = w;
            waiting.remove(lowest);
        }
    }

    /** The moment to show right now, or null when the screen stays as it is. Call every few ticks. */
    public Moment poll(long now) {
        if (current != null && now >= currentEnds) current = null;
        if (holder != null && now >= holdEnds) holder = null;
        if (holder != null && lastPoll != Long.MIN_VALUE) {
            for (Waiting w : waiting) if (w.m.priority().compareTo(holdPriority) < 0) w.since += now - lastPoll;
        }
        lastPoll = now;
        waiting.removeIf(w -> now - w.since > w.m.expiresMs());
        Waiting best = null;
        for (Waiting w : waiting) {
            if (holder != null && w.m.priority().compareTo(holdPriority) < 0) continue;
            if (best == null || w.m.priority().compareTo(best.m.priority()) > 0) best = w;
        }
        if (best == null) return null;
        if (current != null && best.m.priority().compareTo(current.priority()) <= 0) return null;
        waiting.remove(best);
        current = best.m;
        currentEnds = now + current.totalMs();
        return current;
    }

    /** A cinematic takes the stage for at most {@code maxMs}. False when a higher one already holds it. */
    public boolean hold(String owner, Priority p, long now, long maxMs) {
        if (holder != null && now < holdEnds && !holder.equals(owner) && holdPriority.compareTo(p) > 0) return false;
        holder = owner;
        holdPriority = p;
        holdEnds = now + maxMs;
        return true;
    }

    public void release(String owner) {
        if (owner.equals(holder)) holder = null;
    }

    public boolean held(long now) { return holder != null && now < holdEnds; }

    /** The priority of the cinematic on stage, or null. */
    public Priority holding(long now) { return held(now) ? holdPriority : null; }

    public boolean idle(long now) { return waiting.isEmpty() && !held(now) && (current == null || now >= currentEnds); }
}
