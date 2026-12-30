package com.simpleblood.addon.effect;

import com.simpleblood.BloodParticles;
import com.simpleblood.ClientBloodParticleSpawner;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.particle.BloodParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Internal: blood flying from a point, without a mob. */
public final class Drops {

    private Drops() {}

    private static final int BURST = 28, SPRAY = 22, MOST = 250;
    private static final double START_SPREAD = 0.12;
    private static final double UNDER_WATER = 0.3;

    public static void burst(ClientLevel level, Vec3 at, Look look) {
        RandomSource rng = level.getRandom();
        look.bleed(() -> {
            for (int i = count(look, BURST); i > 0; i--) {
                double angle = rng.nextDouble() * Math.PI * 2, out = 0.05 + rng.nextDouble() * 0.2;
                Vec3 motion = new Vec3(Math.cos(angle) * out, rng.nextDouble() * 0.3, Math.sin(angle) * out);
                fly(level, at, motion.scale(look.speed()), i);
            }
        });
    }

    public static void spray(ClientLevel level, Vec3 at, Look look) {
        Vec3 ahead = look.direction();
        if (ahead == null) {
            burst(level, at, look);
            return;
        }
        RandomSource rng = level.getRandom();
        SprayShape shape = SprayShape.of(look.wound());
        Vec3 side = sideOf(ahead), up = side.cross(ahead);
        look.bleed(() -> {
            BloodParticle.setEntitySizeMultiplier(look.size() * shape.size());
            for (int i = count(look, SPRAY * shape.count()); i > 0; i--) {
                double speed = shape.speed() * (0.5 + rng.nextDouble() * 0.7);
                Vec3 motion = ahead.scale(speed)
                        .add(side.scale(around(rng) * shape.sideways() * speed))
                        .add(up.scale(around(rng) * shape.upAndDown() * speed))
                        .add(0, 0.05, 0);
                fly(level, at, motion.scale(look.speed()), i);
            }
        });
    }

    public static void drop(ClientLevel level, Vec3 at, Look look) {
        Vec3 motion = look.direction() == null ? Vec3.ZERO : look.direction().scale(0.25 * look.speed());
        look.bleed(() -> emit(level, BloodParticles.BLOOD_SPLASH, at, motion));
    }

    /** Level with the ground, unless {@code ahead} goes straight up or down. */
    private static Vec3 sideOf(Vec3 ahead) {
        Vec3 side = new Vec3(-ahead.z, 0, ahead.x);
        return side.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : side.normalize();
    }

    /** From -1 to 1. */
    private static double around(RandomSource rng) {
        return rng.nextDouble() * 2 - 1;
    }

    private static int count(Look look, double normal) {
        return (int) Math.min(MOST, Math.round(normal * look.amount() * SimpleBloodClient.getConfig().burstIntensityMultiplier()));
    }

    private static void fly(ClientLevel level, Vec3 at, Vec3 motion, int i) {
        RandomSource rng = level.getRandom();
        Vec3 from = at.add(around(rng) * START_SPREAD, around(rng) * START_SPREAD, around(rng) * START_SPREAD);
        emit(level, i % 3 == 0 ? BloodParticles.BLOOD_DRIP : BloodParticles.BLOOD_SPLASH, from, motion);
    }

    private static void emit(ClientLevel level, SimpleParticleType particle, Vec3 at, Vec3 motion) {
        boolean water = level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER);
        Vec3 v = water ? motion.scale(UNDER_WATER) : motion;
        ClientBloodParticleSpawner.emitThrown(level, particle, at.x, at.y, at.z, v.x, v.y, v.z);
    }
}
