package com.simpleblood.api;

import com.simpleblood.Washing;
import com.simpleblood.mob.MobBlood;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Takes blood away: off one block, around a point, or off a mob.
 *
 * <p>{@code clear} removes it at once. {@code wash} and {@code dry} make it fade faster, the way
 * water and time do.
 *
 * <p>Client side: only the player whose game runs the call sees the change. With a server level,
 * or a client level the player has left, nothing happens, so the call is safe in code that runs on
 * both sides, such as {@code Item.useOn}. Call it from any thread. Off the render thread the work
 * is done a moment later, and the methods that count return 0.
 */
public final class BloodCleaning {

    private BloodCleaning() {}

    private static final int TICKS_PER_SECOND = 20;
    private static final int SPLASH_POTION_SECONDS = 60;

    /** Removes the blood on one block. Returns how many of its faces had blood. */
    public static int clear(Level level, BlockPos pos) {
        return ClientCalls.count(level, "BloodCleaning.clear(block)", client -> BloodSurfaces.clearBlock(pos));
    }

    /**
     * Removes the blood on blocks whose centre is within {@code radius} blocks of {@code centre}.
     * Mobs keep theirs. Returns how many block faces had blood.
     */
    public static int clear(Level level, Vec3 centre, double radius) {
        return ClientCalls.count(level, "BloodCleaning.clear(radius)", client -> BloodSurfaces.clearAround(centre, radius));
    }

    /** Removes the blood on a mob's or player's body. Returns 1 if there was any, else 0. */
    public static int clear(LivingEntity entity) {
        return ClientCalls.count(entity.level(), "BloodCleaning.clear(entity)", client -> MobBlood.clearCoatOf(entity.getId()) ? 1 : 0);
    }

    /** Like {@link #clear(Level, Vec3, double)}, for the bodies of mobs and players. Returns how many had blood. */
    public static int clearBodies(Level level, Vec3 centre, double radius) {
        return ClientCalls.count(level, "BloodCleaning.clearBodies", client -> MobBlood.clearCoatsAround(client, centre, radius));
    }

    /** Washes blocks, bodies and wet feet around {@code centre}, as strongly as a splash potion. */
    public static void wash(Level level, Vec3 centre, double radius) {
        wash(level, centre, radius, SPLASH_POTION_SECONDS);
    }

    /**
     * Washes blocks, bodies and wet feet around {@code centre}. Blood on blocks jumps
     * {@code seconds} ahead in its life, so call it again and again for a slow scrub. Blood set to
     * stay forever starts to fade too.
     */
    public static void wash(Level level, Vec3 centre, double radius, int seconds) {
        if (seconds <= 0) return;
        ClientCalls.run(level, "BloodCleaning.wash", client ->
                Washing.wash(client, centre, radius, seconds * TICKS_PER_SECOND, seconds));
    }

    /**
     * Dries the blood on blocks around {@code centre}, as if {@code seconds} had passed. Blood set
     * to stay forever dries, but does not go away.
     */
    public static void dry(Level level, Vec3 centre, double radius, int seconds) {
        if (seconds <= 0) return;
        ClientCalls.run(level, "BloodCleaning.dry", client -> BloodSurfaces.dryAround(centre, radius, seconds * TICKS_PER_SECOND));
    }
}
