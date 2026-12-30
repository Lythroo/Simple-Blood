package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.simpleblood.Ids;
import com.simpleblood.SimpleBlood;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Internal: reads {@code assets/<any mod>/simpleblood/<name>.json} from every mod and resource pack. Where
 * two have the same entry, the pack higher up in the player's list wins. A bad entry is named in the log
 * and left out, the others still count.
 */
record PackFiles(ResourceManager packs) {

    interface EntryReader<T> {
        T read(JsonElement json, Notes notes);
    }

    <T> Map<String, T> read(String name, EntryReader<T> reader) {
        Map<String, T> all = new HashMap<>();
        for (String namespace : new TreeSet<>(packs.getNamespaces())) {
            for (Resource file : packs.getResourceStack(Ids.of(namespace, "simpleblood/" + name + ".json"))) {
                String where = namespace + "/simpleblood/" + name + ".json in " + file.sourcePackId();
                try (Reader text = file.openAsReader()) {
                    readEntries(JsonParser.parseReader(text), where, reader, all);
                } catch (Exception e) {
                    SimpleBlood.LOGGER.warn("Can't read {}: {}", where, e.getMessage());
                }
            }
        }
        return all;
    }

    static <T> void readEntries(JsonElement file, String where, EntryReader<T> reader, Map<String, T> into) {
        for (Map.Entry<String, JsonElement> entry : file.getAsJsonObject().entrySet()) {
            String id = entry.getKey();
            if (id.startsWith("_")) continue;
            try {
                into.put(id, reader.read(entry.getValue(),
                        note -> SimpleBlood.LOGGER.warn("{}, \"{}\": Simple Blood {}", where, id, note)));
            } catch (RuntimeException e) {
                SimpleBlood.LOGGER.warn("{}, \"{}\" was left out: {}", where, id, e.getMessage());
            }
        }
    }
}
