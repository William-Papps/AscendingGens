package com.ascendinggens.brand;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

/**
 * The plugin was called AbyssalGens before the AscendingGens rebrand, so a server that upgrades still has its player
 * data, islands and configs in {@code plugins/AbyssalGens}. On the first start under the new name that folder is moved
 * to {@code plugins/AscendingGens}. Nothing happens when the new folder already exists (never merges, never overwrites).
 */
public final class LegacyDataFolder {

    public static final String LEGACY_NAME = "AbyssalGens";

    private LegacyDataFolder() {}

    /** @return true if the legacy folder was moved into place */
    public static boolean migrate(File dataFolder, Logger log) {
        File legacy = new File(dataFolder.getParentFile(), LEGACY_NAME);
        if (dataFolder.exists() || !legacy.isDirectory()) return false;
        try {
            Files.move(legacy.toPath(), dataFolder.toPath(), StandardCopyOption.ATOMIC_MOVE);
            log.info("Moved the old data folder " + legacy + " to " + dataFolder + " (AscendingGens rebrand).");
            return true;
        } catch (IOException e) {
            log.severe("Could not move " + legacy + " to " + dataFolder + ": " + e.getMessage()
                    + ". Move it by hand while the server is stopped, or the plugin starts with empty data.");
            return false;
        }
    }
}
