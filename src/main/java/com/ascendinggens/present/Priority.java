package com.ascendinggens.present;

/**
 * Who may take the centre of the screen (titles) first, lowest to highest. A higher moment cuts in; an equal or lower one
 * waits its turn. docs/STORY_UI_STYLE.md section "Presentation priority" is the convention every system follows.
 */
public enum Priority {
    /** Small rewards and tips: dropped when they would have to wait long. */
    NOTE,
    /** One story line ("Something is waking."). */
    STORY,
    /** A system opened, a sect was joined, a week was won. */
    UNLOCK,
    /** A chapter or an arc was finished. */
    CHAPTER,
    /** A cultivation realm was reached. */
    BREAKTHROUGH,
    /** An arc boss: intro, phases, victory. */
    TRIAL,
    /** A Heavenly Tribulation: nothing else shows over it. */
    TRIBULATION
}
