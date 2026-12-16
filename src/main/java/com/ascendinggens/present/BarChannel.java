package com.ascendinggens.present;

/**
 * The one story boss bar at the top of the screen. Each system sets its own channel; only the highest one with something to
 * say is drawn, the others come back by themselves when it is cleared.
 */
public enum BarChannel {
    /** The current Chronicle goal. Hidden while the new-player tutorial shows its own step. */
    OBJECTIVE,
    /** An arc boss. The prestige bar steps aside so this is the only bar of its size on screen. */
    TRIAL,
    /** A Heavenly Tribulation. */
    TRIBULATION;

    /** True when the prestige bar hides while this channel is on screen. */
    public boolean exclusive() { return this != OBJECTIVE; }
}
