package com.simpleblood.api;

import com.simpleblood.addon.ItemRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Tells Simple Blood what your weapons and armor are. Without this it guesses from item tags and names.
 *
 * <pre>{@code
 * BloodWeapons.wound("yourmod:war_fan", Wound.BLADE);
 * BloodWeapons.hard("yourmod:mithril_chestplate", 0xD8E6F0);
 * }</pre>
 *
 * <p>If the player picked another wound for an item in the settings, theirs is used. Client side.
 */
public final class BloodWeapons {

    private BloodWeapons() {}

    /** Which wound this item makes when a mob or player hits with it. */
    public static void wound(String itemId, Wound wound) {
        ItemRules.setWound(itemId, wound);
    }

    public static void wound(Item item, Wound wound) {
        wound(idOf(item), wound);
    }

    /**
     * Hard metal. Armor made of it takes blows: sparks, a clank, less blood, and shards in
     * {@code shardColor} ({@code 0xRRGGBB}). A weapon made of it strikes sparks off hard armor.
     */
    public static void hard(String itemId, int shardColor) {
        ItemRules.setHardness(itemId, shardColor & 0xFFFFFF);
    }

    public static void hard(Item item, int shardColor) {
        hard(idOf(item), shardColor);
    }

    /** Cloth, leather or wood, whatever its name sounds like: no sparks. */
    public static void soft(String itemId) {
        ItemRules.setHardness(itemId, ItemRules.SOFT);
    }

    public static void soft(Item item) {
        soft(idOf(item));
    }

    /** Takes back what was said about this item in code. */
    public static void forget(String itemId) {
        ItemRules.forget(itemId);
    }

    private static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
