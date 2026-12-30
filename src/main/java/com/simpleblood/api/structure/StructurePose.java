package com.simpleblood.api.structure;

import net.minecraft.world.phys.Vec3;

/**
 * Where a moving structure stands: from its plot to the world and back. A point of the plot (a block
 * of the structure where it is stored) is drawn in the world at {@link #toWorld}. A direction turns
 * with {@link #turn}.
 */
public interface StructurePose {

    /** Where the structure holds a plot point in the world now. */
    Vec3 toWorld(Vec3 plot);

    /** A world point into the plot. */
    Vec3 toPlot(Vec3 world);

    /** A direction, its length kept, turned the way the structure is turned. */
    Vec3 turn(Vec3 direction);

    /**
     * A world point into the plot as the structure stood a tick ago, so a falling ship meets a
     * falling drop. By default the structure counts as still.
     */
    default Vec3 lastToPlot(Vec3 world) {
        return toPlot(world);
    }

    /**
     * Where a plot point was in the world a tick ago. With {@link #toWorld} this gives its speed,
     * which blood that lets go of the structure keeps. By default the structure counts as still.
     */
    default Vec3 lastToWorld(Vec3 plot) {
        return toWorld(plot);
    }
}
