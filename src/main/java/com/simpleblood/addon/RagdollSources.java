package com.simpleblood.addon;

import com.simpleblood.api.structure.RagdollSource;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Internal: the ragdolls that other mods hand in, by the name they gave. */
public final class RagdollSources {

    private RagdollSources() {}

    private static final Map<String, RagdollSource> SOURCES = new ConcurrentHashMap<>();

    public static void put(String name, RagdollSource source) {
        SOURCES.put(name, source);
    }

    public static void remove(String name) {
        SOURCES.remove(name);
    }

    public static void remove(String name, RagdollSource source) {
        SOURCES.remove(name, source);
    }

    public static Map<String, RagdollSource> all() {
        return SOURCES;
    }
}
