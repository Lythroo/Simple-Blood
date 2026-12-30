package com.simpleblood.addon.data;

import java.util.List;

/** Internal: takes what is odd about an entry but doesn't stop it from being used. */
@FunctionalInterface
interface Notes {

    void add(String note);

    default void unknown(JsonFields fields) {
        List<String> names = fields.unknown();
        if (!names.isEmpty()) add("doesn't know " + String.join(", ", names));
    }
}
