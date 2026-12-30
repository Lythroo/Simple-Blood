package com.simpleblood.api;

import com.simpleblood.mob.MobBlood;
import com.simpleblood.surface.StainReader;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Asks where blood is.
 *
 * <p>Client side, and only on the render thread (client ticks, item use on the client, rendering).
 * Anywhere else, or with a server level, the answer is "no blood". It sees the blood this player's
 * game has loaded, which can differ from what other players see.
 */
public final class BloodLookup {

    private BloodLookup() {}

    /** Whether any face of this block has blood on it. */
    public static boolean isBloody(Level level, BlockPos pos) {
        return !stains(level, pos).isEmpty();
    }

    /** Whether this mob or player has blood on its body. */
    public static boolean isBloody(LivingEntity entity) {
        return ClientCalls.ask(entity.level(), "BloodLookup.isBloody", client -> MobBlood.hasCoat(entity.getId()), false);
    }

    /** The blood on one block, one entry for each bloody face. Empty if there is none. */
    public static List<BloodStain> stains(Level level, BlockPos pos) {
        return ClientCalls.ask(level, "BloodLookup.stains(block)", client -> StainReader.on(pos), List.of());
    }

    /**
     * The blood on blocks whose centre is within {@code radius} blocks of {@code centre}. This goes
     * through all loaded blood, so don't call it every frame.
     */
    public static List<BloodStain> stains(Level level, Vec3 centre, double radius) {
        return ClientCalls.ask(level, "BloodLookup.stains(radius)", client -> StainReader.around(centre, radius), List.of());
    }
}
