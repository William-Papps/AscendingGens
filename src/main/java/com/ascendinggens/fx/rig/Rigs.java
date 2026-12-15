package com.ascendinggens.fx.rig;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** The rigs shipped in the jar ({@code vfx/rigs/<name>.json}, written by art/vfx/build.py), loaded once. */
public final class Rigs {
    private Rigs() {}

    private static final Map<String, Rig> CACHE = new ConcurrentHashMap<>();

    public static Rig get(String name) {
        return CACHE.computeIfAbsent(name, Rigs::load);
    }

    private static Rig load(String name) {
        String file = "vfx/rigs/" + name + ".json";
        try (InputStream in = Rigs.class.getClassLoader().getResourceAsStream(file)) {
            if (in == null) throw new IllegalArgumentException("no rig " + file);
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return Rig.parse(r);
            }
        } catch (IOException e) {
            throw new IllegalStateException("can't read rig " + file, e);
        }
    }
}
