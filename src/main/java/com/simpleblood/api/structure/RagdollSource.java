package com.simpleblood.api.structure;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;

import java.util.function.BiConsumer;

/**
 * Ragdolls of your mod, so they bleed: limbs drip, splash and stain where they land hard, and smear
 * the ground when they slide. Asked every client tick. Register it with {@link BloodStructures#registerRagdolls}.
 */
@FunctionalInterface
public interface RagdollSource {

    /**
     * Hand each ragdoll to {@code out}: an id that stays the same while it exists, and the world
     * position of each limb this tick (null for a missing limb). If the id is a living entity's, the
     * ragdoll bleeds that entity's blood. Otherwise it takes the blood of a mob that just died there.
     */
    void collect(ClientLevel level, BiConsumer<Integer, Vec3[]> out);
}
