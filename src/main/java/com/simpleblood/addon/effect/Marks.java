package com.simpleblood.addon.effect;

import com.simpleblood.surface.BloodSurfaces;
import com.simpleblood.surface.Footprints;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Internal: blood put straight onto blocks, without flying there. */
public final class Marks {

    private Marks() {}

    private static final double REACH = 2.0;
    private static final int STAIN_PIXELS = 24, POOL_SPOTS = 30, MOST_SPOTS = 200, SPOT_PIXELS = 8;
    private static final Vec3 DOWN = new Vec3(0, -1, 0);

    /** A stain on the first block in the look's direction, or below. */
    public static void stain(ClientLevel level, Vec3 at, Look look) {
        Vec3 towards = look.direction() == null ? DOWN : look.direction();
        paint(level, at, towards, look, Math.round(STAIN_PIXELS * look.amount()));
    }

    public static void pool(ClientLevel level, Vec3 at, Look look) {
        RandomSource rng = level.getRandom();
        int spots = Math.min(MOST_SPOTS, Math.round(POOL_SPOTS * look.amount()));
        double radius = 0.35 * Math.sqrt(look.amount()) + 0.2;
        for (int i = 0; i < spots; i++) {
            double angle = rng.nextDouble() * Math.PI * 2, out = radius * Math.sqrt(rng.nextDouble());
            paint(level, at.add(Math.cos(angle) * out, 0, Math.sin(angle) * out), DOWN, look, SPOT_PIXELS);
        }
    }

    public static void footprint(ClientLevel level, Vec3 at, Look look) {
        Vec3 ahead = look.direction() == null ? new Vec3(0, 0, 1) : look.direction();
        if (look.paints()) Footprints.print(level, at, ahead, look.packedColor(), look.powder());
    }

    private static void paint(ClientLevel level, Vec3 at, Vec3 towards, Look look, int pixels) {
        if (!look.paints()) return;
        BloodSurfaces.Hit hit = BloodSurfaces.trace(level, at.subtract(towards.scale(0.05)), at.add(towards.scale(REACH)));
        if (hit != null) BloodSurfaces.depositOf(look.type(), level, hit, look.packedColor(), pixels, towards, look.powder(), 0f);
    }
}
