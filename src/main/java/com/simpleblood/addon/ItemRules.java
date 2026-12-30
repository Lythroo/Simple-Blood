package com.simpleblood.addon;

import com.simpleblood.WeaponKinds;
import com.simpleblood.api.Wound;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Internal: what other mods said about items. Code wins over JSON files. */
public final class ItemRules {

    private ItemRules() {}

    /** A hard item's shard colour. {@link #SOFT} for one that is soft. */
    public static final int SOFT = -1;

    /** What JSON files said: each map by item id. */
    public record Files(Map<String, Wound> wounds, Map<String, Integer> hardness) {
        public static final Files NONE = new Files(Map.of(), Map.of());
    }

    private static final Map<String, Wound> WOUNDS = new ConcurrentHashMap<>();
    private static final Map<String, Integer> HARDNESS = new ConcurrentHashMap<>();
    private static volatile Files files = Files.NONE;

    public static void setWound(String itemId, Wound wound) {
        WOUNDS.put(itemId, forItems(wound));
        WeaponKinds.forget();
    }

    /** Passes {@code wound} on if an item can make it. */
    public static Wound forItems(Wound wound) {
        if (wound == Wound.EXPLOSION || wound == Wound.FALL) throw new IllegalArgumentException("an item can't make the wound " + wound);
        return wound;
    }

    public static void setHardness(String itemId, int shardColor) {
        HARDNESS.put(itemId, shardColor);
    }

    public static void forget(String itemId) {
        WOUNDS.remove(itemId);
        HARDNESS.remove(itemId);
        WeaponKinds.forget();
    }

    public static void forgetHardness(String itemId) {
        HARDNESS.remove(itemId);
    }

    public static void setFromFiles(Files read) {
        files = read;
        WeaponKinds.forget();
    }

    /** The wound this item makes, or null if nobody said. */
    public static Wound wound(String itemId) {
        Wound wound = WOUNDS.get(itemId);
        return wound != null ? wound : files.wounds().get(itemId);
    }

    /** The colour of the shards struck off this item, {@link #SOFT}, or null if nobody said. */
    public static Integer hardness(String itemId) {
        Integer own = HARDNESS.get(itemId);
        return own != null ? own : files.hardness().get(itemId);
    }
}
