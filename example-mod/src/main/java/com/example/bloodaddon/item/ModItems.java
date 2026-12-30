package com.example.bloodaddon.item;

import com.example.bloodaddon.BloodAddon;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

import java.util.function.Function;

public final class ModItems {

    private ModItems() {}

    public static final Item MOP = add("mop", MopItem::new, new Item.Properties().durability(200));
    public static final Item WAR_FAN = add("war_fan", Item::new, new Item.Properties().sword(ToolMaterial.IRON, 3f, -2.0f));

    /** Loads this class, which registers the items. */
    public static void register() {}

    private static Item add(String name, Function<Item.Properties, Item> maker, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BloodAddon.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, maker.apply(properties.setId(key)));
    }
}
