package com.simpleblood;

import com.simpleblood.addon.MobRules;
import com.simpleblood.addon.Rule;
import com.simpleblood.addon.effect.Look;
import com.simpleblood.particle.BloodParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public final class Giblets {
    private Giblets() {}

    private static final float PER_DAMAGE = 0.06f;
    private static final int MAX_ON_HIT = 3;
    private static final int MAX_ON_DEATH = 10;
    private static final double FAN = Math.toRadians(170);

    public static void hit(ClientLevel level, LivingEntity entity, HitContext ctx) {
        if (!wanted(entity)) return;
        float expected = ctx.damage * PER_DAMAGE * amount();
        com.simpleblood.Tally.count("giblets.hit");
        throwSome(level, entity, ctx, Math.min(MAX_ON_HIT, roll(level.getRandom(), expected)));
    }

    public static void death(ClientLevel level, LivingEntity entity, HitContext ctx) {
        if (!wanted(entity)) return;
        float expected = (2f + entity.getBbWidth() * 3f) * (ctx != null && ctx.overkill ? 1.5f : 1f) * amount();
        com.simpleblood.Tally.count("giblets.death");
        throwSome(level, entity, ctx, Math.min(MAX_ON_DEATH, roll(level.getRandom(), expected)));
    }

    private static boolean wanted(LivingEntity entity) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        return cfg != null && cfg.gore.giblets && SimpleBlood.bloodKindOf(entity) == BloodKind.LIQUID
                && MobRules.find(entity, Rule.GIBLETS, true) && !GibletColours.OFF.equals(SimpleBlood.gibletsOf(entity));
    }

    private static float amount() {
        return Math.max(0, SimpleBloodClient.getConfig().gore.gibletAmount) / 100f;
    }

    private static int roll(RandomSource rng, float expected) {
        int n = (int) expected;
        return n + (rng.nextFloat() < expected - n ? 1 : 0);
    }

    /** Giblets from a point, for other mods. They fly out to all sides, or the way {@code look} points. */
    public static void at(ClientLevel level, Vec3 from, Look look, int count) {
        if (!SimpleBloodClient.getConfig().gore.giblets) return;
        look.bleed(() -> {
            BloodParticle.setCurrentBlood(BloodKind.LIQUID, look.type());
            BloodParticle.setPieceColour(GibletColours.forBlood(look.color()));
            boolean underwater = level.getFluidState(BlockPos.containing(from)).is(FluidTags.WATER);
            scatter(level, from, look.direction(), 0.1, underwater, count);
        });
    }

    private static void throwSome(ClientLevel level, LivingEntity entity, HitContext ctx, int count) {
        if (count <= 0) return;
        BloodColor.Color blood = BloodColor.getBloodColor(entity);
        BloodParticle.setCurrentBloodColor(blood);
        BloodParticle.setPieceColour(GibletColours.of(entity, blood.toRgb()));
        BloodParticle.setCurrentBlood(BloodKind.LIQUID, MobRules.typeOf(entity));
        BloodParticle.setGlowing(SimpleBlood.bloodGlows(entity));
        BloodParticle.setPaintsSurfaces(SimpleBlood.shouldEntityTransformToStains(entity));
        BloodParticle.setEntitySizeMultiplier(SimpleBlood.getParticleSizeMultiplier(entity));
        BloodParticle.setBallistic(true, 1.0f);
        try {
            boolean underwater = entity.isInWater();
            Vec3 from = ctx != null && ctx.wound != null ? ctx.wound : entity.position().add(0, entity.getBbHeight() * 0.6, 0);
            Vec3 along = BloodSpray.isDirectional(ctx) ? ctx.direction.scale(-1) : null;
            double spread = 0.1 + entity.getBbWidth() * 0.15;
            scatter(level, from, along, spread, underwater, count);
        } finally {
            BloodParticle.resetSpawnState();
        }
    }

    private static void scatter(ClientLevel level, Vec3 from, Vec3 along, double spread, boolean underwater, int count) {
        RandomSource rng = level.getRandom();
        double towards = along != null ? Math.atan2(along.z, along.x) : 0;
        for (int i = 0; i < count; i++) {
            double a = along != null ? towards + (rng.nextDouble() - 0.5) * FAN : rng.nextDouble() * Math.PI * 2;
            double out = 0.06 + rng.nextDouble() * 0.1;
            double vx = Math.cos(a) * out, vz = Math.sin(a) * out;
            double vy = 0.12 + rng.nextDouble() * 0.12;
            if (underwater) {
                vx *= 0.3;
                vy *= 0.3;
                vz *= 0.3;
            }
            ClientBloodParticleSpawner.create(BloodParticles.GIBLET,
                    from.x + (rng.nextDouble() - 0.5) * spread, from.y + (rng.nextDouble() - 0.5) * spread,
                    from.z + (rng.nextDouble() - 0.5) * spread, vx, vy, vz);
        }
    }
}
