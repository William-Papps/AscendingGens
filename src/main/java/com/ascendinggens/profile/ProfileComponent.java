package com.ascendinggens.profile;

import org.bukkit.configuration.ConfigurationSection;

/**
 * One system's typed per-player state inside the shared profile file (runes, dao, bloodlines ...).
 *
 * @param <S> the in-memory state type
 */
public interface ProfileComponent<S> {

    /** Section name in the profile file; never change it once players have data. */
    String key();

    /** A new player's state. */
    S fresh();

    /** Reads the state; {@code in} is null when the profile has no such section yet. Must tolerate missing keys. */
    S read(ConfigurationSection in);

    /** Writes the state into an empty section. */
    void write(S state, ConfigurationSection out);
}
