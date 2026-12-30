package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Internal: reads one JSON object and hands on only the settings that are there. A wrong value throws an
 * {@link IllegalArgumentException} that names the setting, for the pack's author.
 */
final class JsonFields {

    private final JsonObject json;
    private final Set<String> asked = new HashSet<>();

    JsonFields(JsonElement json) {
        if (!json.isJsonObject()) throw new IllegalArgumentException("expected { ... } but found " + json);
        this.json = json.getAsJsonObject();
    }

    void flag(String name, Consumer<Boolean> use) {
        JsonElement value = get(name);
        if (value == null) return;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) throw wrong(name, "true or false", value);
        use.accept(value.getAsBoolean());
    }

    void number(String name, Consumer<Float> use) {
        JsonElement value = get(name);
        if (value == null) return;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) throw wrong(name, "a number", value);
        use.accept(value.getAsFloat());
    }

    void text(String name, Consumer<String> use) {
        JsonElement value = get(name);
        if (value != null) use.accept(textOf(name, value));
    }

    void color(String name, Consumer<Integer> use) {
        JsonElement value = get(name);
        if (value == null) return;
        String hex = textOf(name, value);
        if (!hex.matches("#[0-9a-fA-F]{6}")) throw wrong(name, "a colour like \"#8CFF32\"", value);
        use.accept(Integer.parseInt(hex.substring(1), 16));
    }

    <E extends Enum<E>> void choice(String name, Class<E> type, Consumer<E> use) {
        JsonElement value = get(name);
        if (value != null) use.accept(choiceOf(name, type, value));
    }

    /** A list, or one value without the brackets. */
    void list(String name, Consumer<List<JsonElement>> use) {
        JsonElement value = get(name);
        if (value == null) return;
        List<JsonElement> all = new ArrayList<>();
        if (value.isJsonArray()) value.getAsJsonArray().forEach(all::add);
        else all.add(value);
        use.accept(all);
    }

    JsonElement required(String name) {
        JsonElement value = get(name);
        if (value == null) throw new IllegalArgumentException("\"" + name + "\" is missing");
        return value;
    }

    /** Settings nobody asked for: most likely typos. Names that start with _ are notes. */
    List<String> unknown() {
        return json.keySet().stream().filter(name -> !asked.contains(name) && !name.startsWith("_")).toList();
    }

    static String textOf(String name, JsonElement value) {
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) throw wrong(name, "text in quotes", value);
        return value.getAsString();
    }

    static <E extends Enum<E>> E choiceOf(String name, Class<E> type, JsonElement value) {
        String text = textOf(name, value);
        List<String> choices = new ArrayList<>();
        for (E choice : type.getEnumConstants()) {
            String key = choice.name().toLowerCase(Locale.ROOT);
            if (key.equals(text)) return choice;
            choices.add(key);
        }
        throw wrong(name, "one of " + String.join(", ", choices), value);
    }

    private JsonElement get(String name) {
        asked.add(name);
        JsonElement value = json.get(name);
        return value == null || value.isJsonNull() ? null : value;
    }

    private static IllegalArgumentException wrong(String name, String wanted, JsonElement found) {
        return new IllegalArgumentException("\"" + name + "\" must be " + wanted + ", not " + found);
    }
}
