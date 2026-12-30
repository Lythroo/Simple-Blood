package com.example.bloodaddon.mob;

import com.example.bloodaddon.BloodAddon;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModMobs {

    private ModMobs() {}

    private static final ResourceKey<EntityType<?>> ACID_KING_KEY = ResourceKey.create(Registries.ENTITY_TYPE, BloodAddon.id("acid_king"));

    public static final EntityType<AcidKing> ACID_KING = Registry.register(BuiltInRegistries.ENTITY_TYPE, ACID_KING_KEY,
            EntityType.Builder.of(AcidKing::new, MobCategory.MONSTER).sized(0.6f, 1.95f).build(ACID_KING_KEY));

    public static void register() {
        FabricDefaultAttributeRegistry.register(ACID_KING, AcidKing.createKingAttributes());
    }
}
