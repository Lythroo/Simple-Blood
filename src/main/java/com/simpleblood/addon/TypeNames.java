package com.simpleblood.addon;

import com.simpleblood.api.BloodType;

import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/** Internal: blood types by name. Code wins over JSON files. */
public final class TypeNames {

    private TypeNames() {}

    private static final Map<String, BloodType> SET = new ConcurrentHashMap<>();
    private static volatile Map<String, BloodType> files = Map.of();

    /** Returns the type that had this name before, or null. */
    public static BloodType set(String name, BloodType type) {
        return SET.put(name, type);
    }

    public static void setFromFiles(Map<String, BloodType> read) {
        files = Map.copyOf(read);
    }

    public static BloodType get(String name) {
        BloodType type = SET.get(name);
        return type != null ? type : files.get(name);
    }

    public static Set<String> all() {
        Set<String> names = new TreeSet<>(files.keySet());
        names.addAll(SET.keySet());
        return names;
    }
}
