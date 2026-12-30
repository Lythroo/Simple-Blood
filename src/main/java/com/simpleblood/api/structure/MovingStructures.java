package com.simpleblood.api.structure;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Block structures of your mod that move as one body: ships, flying machines, platforms. Blood on
 * them rides along, runs the way gravity falls as they tilt, and keeps their speed when it drips off.
 *
 * <p>It is for structures whose blocks really are in the client's level, somewhere out of the way (a
 * "plot"), and are drawn where the structure is through a pose.
 *
 * <p>Simple Blood asks often, sometimes off the render thread. Answer quickly and thread-safely, and
 * return null or an empty list as soon as you can tell that a position has nothing to do with your
 * structures. If it throws, it is switched off with a line in the log.
 *
 * <p>Register it with {@link BloodStructures#registerMoving}.
 */
public interface MovingStructures {

    /**
     * The structures that a drop moving {@code from -> to} (world points, usually under a block
     * apart) may meet this tick. Include any that come within a block or two, since they may have
     * moved during the tick. Empty, never null, when there are none.
     */
    List<? extends StructurePose> crossing(ClientLevel level, Vec3 from, Vec3 to);

    /** The pose to draw the blood on plot block {@code plot} with this frame, or null if it isn't yours. Render thread. */
    StructurePose drawn(ClientLevel level, BlockPos plot, float partialTick);

    /** The pose this tick of the structure whose plot holds {@code plot}, or null if it isn't yours. */
    StructurePose logical(ClientLevel level, BlockPos plot);
}
