package com.simpleblood;

import com.simpleblood.addon.MobRules;
import com.simpleblood.addon.RuleSet;
import com.simpleblood.particle.BloodParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.sounds.SoundEvents;

public class ClientBloodBurstTask {

    private static final int MIN_TICKS = 3;
    private static final int MAX_TICKS = 16;
    private static final float DAMAGE_CAP = 20.0f;

    private final ClientLevel world;
    private final LivingEntity entity;
    private final float damage;
    private final HitContext ctx;
    private final int durationTicks;
    private int ticksRemaining;
    private boolean soundPlayed;
    private final BloodColor.Color bloodColor;
    private final boolean entityIsUnderwater;

    public ClientBloodBurstTask(ClientLevel world, LivingEntity entity, float damage) {
        this(world, entity, HitContext.of(entity, damage, null, false, entity.getHealth() + damage));
    }

    private static final int BLAST_BURST_TICKS = 2;

    private float share = 1f;

    private RuleSet rules;

    /** Rules another mod made for this hit only, or null. */
    public ClientBloodBurstTask ruledBy(RuleSet rules) {
        this.rules = rules;
        return this;
    }

    public ClientBloodBurstTask scaled(float share) {
        this.share = share;
        return this;
    }

    public ClientBloodBurstTask(ClientLevel world, LivingEntity entity, HitContext ctx) {
        this.world = world;
        this.entity = entity;
        this.damage = ctx.damage;
        this.ctx = ctx;

        this.bloodColor = BloodColor.getBloodColor(entity);

        this.entityIsUnderwater = entity.isUnderWater() || entity.isInWater();

        SimpleBloodConfig config = SimpleBloodClient.getConfig();

        int calculatedTicks;
        if (damage < 3.0f) {
            calculatedTicks = 3 + (int)(damage * 0.5f);
        } else {
            float t = Math.min(damage / DAMAGE_CAP, 1.0f);
            calculatedTicks = MIN_TICKS + (int)((MAX_TICKS - MIN_TICKS) * t);
        }

        int ticks = Math.max(1, (int)(calculatedTicks * config.burstDurationMultiplier()));
        if (ctx.weapon == HitContext.Weapon.EXPLOSION) ticks = Math.min(ticks, BLAST_BURST_TICKS);
        if (SimpleBlood.bloodKindOf(entity).isSolid()) ticks = 1;
        this.durationTicks = ticks;
        this.ticksRemaining = durationTicks;
        this.soundPlayed = false;
    }

    private int shareOf(int total, int tick) {
        return (int) ((long) total * (tick + 1) / durationTicks - (long) total * tick / durationTicks);
    }

    public boolean tick() {
        if (ticksRemaining <= 0) return false;
        BloodParticle.carryMotionOf(entity);
        try {
            boolean[] goesOn = {false};
            MobRules.playing(entity, rules, () -> goesOn[0] = tickSpurt());
            return goesOn[0];
        } finally {
            BloodParticle.clearCarry();
            BloodParticle.setSpeedScale(1f);
        }
    }

    private boolean tickSpurt() {

        net.minecraft.client.Minecraft client = net.minecraft.client.Minecraft.getInstance();
        if (client.isPaused()) {
            return true;
        }

        if (entity.isDeadOrDying() || entity.isRemoved()) return false;

        BloodParticle.setCurrentBloodColor(bloodColor);

        BloodParticle.setEntitySizeMultiplier(SimpleBlood.getParticleSizeMultiplier(entity));
        BloodParticle.setThrowOfMob(SimpleBlood.getThrowSpeedMultiplier(entity), SimpleBlood.getThrowUpMultiplier(entity));
        BloodParticle.setBloodOf(entity);
        BloodParticle.setStreaks(SimpleBlood.hasFleshBlood(entity));
        BloodParticle.setGlowing(SimpleBlood.bloodGlows(entity));
        BloodParticle.setPaintsSurfaces(SimpleBlood.shouldEntityTransformToStains(entity));

        BloodParticle.setShouldTransformToFog(shouldEntityCreateFog());

        BloodParticle.setShouldDespawnInWater(shouldParticlesDespawnInWater());

        if (!soundPlayed) {
            BloodSounds.hit(world, entity, Math.min(0.4f + damage * 0.02f, 1.0f), false, entityIsUnderwater);
            soundPlayed = true;
        }

        double bbMinX = entity.getX() - entity.getBbWidth() * 0.5;
        double bbMinY = entity.getY();
        double bbMinZ = entity.getZ() - entity.getBbWidth() * 0.5;
        double bbW    = entity.getBbWidth();
        double bbH    = entity.getBbHeight();

        net.minecraft.world.phys.Vec3 wound = entity instanceof BloodEntityAccess a ? a.simpleblood$wound() : null;
        if (ctx.wound == null) wound = null;
        double patch = 0.06 + bbW * 0.12;

        SimpleBloodConfig config = SimpleBloodClient.getConfig();
        float spreadMult = config.burstSpreadMultiplier();
        float intensityMult = config.burstIntensityMultiplier();

        intensityMult *= SimpleBlood.getBurstIntensityMultiplier(entity);
        intensityMult *= share;
        if (ctx.weapon == HitContext.Weapon.EXPLOSION) intensityMult *= HitContext.BLAST_BLOOD;

        float spreadFactor = Math.min(damage / 10.0f, 2.0f) * spreadMult;

        int totalDrips  = (int)(Math.min(1 + (int)(damage * 1.2f), 15) * intensityMult);
        int totalSplash = (int)(Math.min(1 + (int)(damage * 1.8f), 23) * intensityMult);

        int tick = durationTicks - ticksRemaining;
        int dripsThisTick  = shareOf(totalDrips, tick);
        int splashThisTick = shareOf(totalSplash, tick);

        float velocityAdjust = entityIsUnderwater ? 0.3f : 1.0f;
        BloodParticle.setSpeedScale(spreadMult * velocityAdjust);

        Capture.part = Capture.Part.DRIPS;
        for (int i = 0; i < dripsThisTick; i++) {
            double spawnX, spawnY, spawnZ;
            if (wound != null) {
                spawnX = wound.x + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
                spawnY = wound.y + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
                spawnZ = wound.z + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
            } else {
                spawnX = bbMinX + world.getRandom().nextDouble() * bbW;
                spawnY = bbMinY + world.getRandom().nextDouble() * bbH;
                spawnZ = bbMinZ + world.getRandom().nextDouble() * bbW;
            }

            double velX = (world.getRandom().nextDouble() - 0.5) * 0.2 * spreadFactor;
            double velY = (-1.2 - world.getRandom().nextDouble() * 0.8 * spreadFactor) * velocityAdjust;
            double velZ = (world.getRandom().nextDouble() - 0.5) * 0.2 * spreadFactor;

            ClientBloodParticleSpawner.emitThrown(world, BloodParticles.BLOOD_DRIP, spawnX, spawnY, spawnZ, velX, velY, velZ);
        }

        if (ctx.weapon == HitContext.Weapon.EXPLOSION || ctx.weapon == HitContext.Weapon.FALL) {
            BloodSpray.radialBurst(world, ctx, splashThisTick, velocityAdjust);
            splashThisTick = 0;
        } else if (BloodSpray.isDirectional(ctx)) {
            int directional = Math.round(splashThisTick * config.directionalShare());
            BloodSpray.share = share;
            try {
                BloodSpray.exitSpray(world, ctx, directional, velocityAdjust, ticksRemaining == durationTicks);
                if (config.entrySpatterEnabled() && ticksRemaining == durationTicks) {
                    BloodSpray.entrySpatter(world, ctx, Math.round((2 + (int) (ctx.severity * 3)) * share), velocityAdjust);
                }
            } finally {
                BloodSpray.share = 1f;
            }
            splashThisTick -= directional;
        }

        Capture.part = Capture.Part.SPLASH;
        for (int i = 0; i < splashThisTick; i++) {
            double spawnX, spawnY, spawnZ;
            if (wound != null) {
                spawnX = wound.x + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
                spawnY = wound.y + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
                spawnZ = wound.z + (world.getRandom().nextDouble() - 0.5) * 2 * patch;
            } else {
                spawnX = bbMinX + world.getRandom().nextDouble() * bbW;
                spawnY = bbMinY + world.getRandom().nextDouble() * bbH;
                spawnZ = bbMinZ + world.getRandom().nextDouble() * bbW;
            }

            double angle = world.getRandom().nextDouble() * Math.PI * 2;
            double speed = (0.1 + world.getRandom().nextDouble() * 0.15) * spreadFactor;

            double velX = Math.cos(angle) * speed * 0.5;
            double velY = ((-0.8 - world.getRandom().nextDouble() * 0.6) * spreadFactor) * velocityAdjust;
            double velZ = Math.sin(angle) * speed * 0.5;

            ClientBloodParticleSpawner.emitThrown(world, BloodParticles.BLOOD_SPLASH, spawnX, spawnY, spawnZ, velX, velY, velZ);
        }

        ticksRemaining--;
        return ticksRemaining > 0;
    }

    private boolean shouldEntityCreateFog() {
        return SimpleBlood.createsFogUnderwater(entity);
    }

    private boolean shouldParticlesDespawnInWater() {
        return SimpleBlood.particlesDespawnInWater(entity);
    }

    private boolean isPositionInWater(double x, double y, double z) {
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(x, y, z);
        net.minecraft.world.level.block.state.BlockState state = world.getBlockState(pos);

        if (state.is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }

        double fracX = x - pos.getX();
        double fracY = y - pos.getY();
        double fracZ = z - pos.getZ();

        if (fracX < 0.2 && world.getBlockState(pos.west()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }
        if (fracX > 0.8 && world.getBlockState(pos.east()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }
        if (fracY < 0.2 && world.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }
        if (fracY > 0.8 && world.getBlockState(pos.above()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }
        if (fracZ < 0.2 && world.getBlockState(pos.north()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }
        if (fracZ > 0.8 && world.getBlockState(pos.south()).is(net.minecraft.world.level.block.Blocks.WATER)) {
            return true;
        }

        return false;
    }
}
