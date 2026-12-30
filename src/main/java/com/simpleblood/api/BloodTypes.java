package com.simpleblood.api;

import com.simpleblood.SimpleBlood;
import com.simpleblood.addon.TypeNames;

import java.util.Set;

/** All blood types by name, so JSON files and other mods can use yours. */
public final class BloodTypes {

    private BloodTypes() {}

    /** Gives a type a name, such as {@code "yourmod:acid"}. A type already registered under it is replaced. */
    public static BloodType register(String name, BloodType type) {
        if (TypeNames.set(name, type) != null) SimpleBlood.LOGGER.info("Blood type {} was registered again and replaced", name);
        return type;
    }

    /** The type with this name, from code or a JSON file, or null. JSON files are read when the title screen shows. */
    public static BloodType get(String name) {
        return TypeNames.get(name);
    }

    /** The names there are right now. */
    public static Set<String> names() {
        return TypeNames.all();
    }
}
