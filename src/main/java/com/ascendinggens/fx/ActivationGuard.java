package com.ascendinggens.fx;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Stops techniques, artefacts and companions from triggering each other forever.
 * <ul>
 *   <li>A trigger made while another is being handled is a <i>nested</i> trigger. Nesting deeper than
 *       {@code maxDepth} is refused.</li>
 *   <li>The same trigger id can never appear twice in one chain (Soul Echo can't echo Soul Echo; Mirror of Souls
 *       duplicating a technique that would trigger the Mirror again is refused).</li>
 *   <li>Each (player, trigger) pair has a minimum gap in ticks, so many simultaneous procs in one tick collapse
 *       into one.</li>
 * </ul>
 * Main thread only.
 * <pre>
 * try (ActivationGuard.Token t = guard.enter(player, "soul_echo", now)) {
 *     if (t == null) return; // refused
 *     ...
 * }
 * </pre>
 */
public final class ActivationGuard {

    private final int maxDepth;
    private final int minGapTicks;
    private final Map<UUID, Deque<String>> chains = new HashMap<>();
    private final Map<String, Long> lastFired = new HashMap<>();
    private long refused;

    public ActivationGuard(int maxDepth, int minGapTicks) {
        this.maxDepth = Math.max(1, maxDepth);
        this.minGapTicks = Math.max(0, minGapTicks);
    }

    /** Returns a token to close when the trigger has been handled, or null if it is refused. */
    public Token enter(UUID player, String triggerId, long nowTick) {
        Deque<String> chain = chains.computeIfAbsent(player, k -> new ArrayDeque<>());
        String gapKey = player + ":" + triggerId;
        Long last = lastFired.get(gapKey);
        boolean tooSoon = chain.isEmpty() && last != null && nowTick - last < minGapTicks && nowTick >= last;
        if (chain.size() >= maxDepth || chain.contains(triggerId) || tooSoon) {
            refused++;
            if (chain.isEmpty()) chains.remove(player);
            return null;
        }
        chain.push(triggerId);
        if (chain.size() == 1) lastFired.put(gapKey, nowTick);
        return new Token(player, chain);
    }

    /** How deep the current chain is for a player (0 = not inside a trigger). */
    public int depth(UUID player) {
        Deque<String> c = chains.get(player);
        return c == null ? 0 : c.size();
    }

    public long refused() { return refused; }

    /** Forget a player (on quit). */
    public void forget(UUID player) {
        chains.remove(player);
        String prefix = player + ":";
        lastFired.keySet().removeIf(k -> k.startsWith(prefix));
    }

    public final class Token implements AutoCloseable {
        private final UUID player;
        private final Deque<String> chain;
        private boolean closed;

        private Token(UUID player, Deque<String> chain) {
            this.player = player;
            this.chain = chain;
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            chain.pop();
            if (chain.isEmpty()) chains.remove(player);
        }
    }
}
