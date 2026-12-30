package com.simpleblood.surface;

import com.simpleblood.api.BloodStain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Describes the blood on blocks to other mods, without handing out the canvases themselves. */
public final class StainReader {

    private StainReader() {}

    public static List<BloodStain> on(BlockPos pos) {
        return describe(BloodSurfaces.tilesOn(pos));
    }

    public static List<BloodStain> around(Vec3 centre, double radius) {
        return describe(BloodSurfaces.tilesAround(centre, radius));
    }

    private static List<BloodStain> describe(List<CanvasTile> tiles) {
        int now = BloodSurfaces.now();
        return tiles.stream().filter(tile -> !tile.isEmpty()).map(tile -> describe(tile, now)).toList();
    }

    private static BloodStain describe(CanvasTile tile, int now) {
        return new BloodStain(tile.pos.immutable(), tile.face, (float) tile.paintedArea(),
                tile.averageColour(), tile.freshness(now), tile.wetCount(now) > 0);
    }
}
