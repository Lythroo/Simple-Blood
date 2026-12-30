package com.simpleblood.mixin;

import com.simpleblood.BloodEntityAccess;
import com.simpleblood.SimpleBlood;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.HitContext;
import com.simpleblood.ClientBloodBurstTask;
import com.simpleblood.addon.HitHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin implements BloodEntityAccess {

    @Unique
    private float simpleblood$lastHealth = Float.NaN;

    @Unique
    private float simpleblood$healthBeforeDrop = Float.NaN;

    @Unique
    private long simpleblood$lastDamageTime = 0L;

    @Unique
    private DamageSource simpleblood$recentSource = null;

    @Unique
    private int simpleblood$recentSourceTick = -1000;

    @Unique
    private int simpleblood$critTick = -1000;

    @Unique
    private HitContext simpleblood$lastContext = null;

    @Unique
    private int simpleblood$lastContextTick = -1000;

    @Unique
    private float simpleblood$pendingDamage = Float.NaN;

    @Unique
    private float simpleblood$pendingPrevious, simpleblood$pendingHealth;

    @Override
    public long simpleblood$getLastDamageTime() {
        return simpleblood$lastDamageTime;
    }

    @Override
    public void simpleblood$markCrit() {
        simpleblood$critTick = ((LivingEntity) (Object) this).tickCount;
    }

    @Override
    public boolean simpleblood$critRecently() {
        int age = ((LivingEntity) (Object) this).tickCount - simpleblood$critTick;
        return age >= 0 && age <= 3;
    }

    @Unique
    private net.minecraft.world.phys.Vec3 simpleblood$woundLocal = null;

    @Override
    public void simpleblood$setWound(net.minecraft.world.phys.Vec3 world) {
        LivingEntity self = (LivingEntity) (Object) this;
        com.simpleblood.mob.WoundAnchors.mark(self.getId(), world);
        if (world == null) {
            simpleblood$woundLocal = null;
            return;
        }
        net.minecraft.world.phys.Vec3 rel = world.subtract(self.position());
        simpleblood$woundLocal = rel.yRot((float) Math.toRadians(self.yBodyRot));
    }

    @Override
    public net.minecraft.world.phys.Vec3 simpleblood$wound() {
        LivingEntity self = (LivingEntity) (Object) this;
        if (simpleblood$woundLocal == null) return null;
        net.minecraft.world.phys.Vec3 onLimb = com.simpleblood.mob.WoundAnchors.at(self.getId());
        if (onLimb != null) return onLimb;
        return self.position().add(simpleblood$woundLocal.yRot((float) -Math.toRadians(self.yBodyRot)));
    }

    @Inject(method = "handleDamageEvent", at = @At("HEAD"))
    private void simpleblood$captureDamageSource(DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        simpleblood$recentSource = source;
        simpleblood$recentSourceTick = self.tickCount;
        if (!com.simpleblood.RenderThread.on() || !(self.level() instanceof ClientLevel)) return;
        try {
            if (!Float.isNaN(simpleblood$pendingDamage)) {
                simpleblood$flushPendingHit();
                return;
            }
            int sinceDrop = self.tickCount - simpleblood$lastDropTick;
            if (simpleblood$lastDropTick != NO_EVENT && sinceDrop >= 0 && sinceDrop <= HEALTH_WAIT_TICKS) return;
            if (com.simpleblood.PendingHits.awaitHealth(self)) {
                simpleblood$eventTick = self.tickCount;
                simpleblood$eventAbsorption = self.getAbsorptionAmount();
            }
        } catch (Throwable t) {
            com.simpleblood.Guard.fail(com.simpleblood.Guard.Part.HITS, "noticing a hit", t);
        }
    }

    @Unique
    private static final int HEALTH_WAIT_TICKS = 3;
    @Unique
    private static final float EVENT_ONLY_DAMAGE = 4f;
    @Unique
    private static final float ABSORBED_DAMAGE = 1f;
    @Unique
    private static final int NO_EVENT = Integer.MIN_VALUE;

    @Unique
    private int simpleblood$eventTick = NO_EVENT;

    @Unique
    private float simpleblood$eventAbsorption;

    @Unique
    private int simpleblood$lastDropTick = NO_EVENT;

    @Unique
    private boolean simpleblood$hurtSeen;

    @Unique
    private float simpleblood$lastAbsorption = Float.NaN;

    @Unique
    private int simpleblood$absorptionDropTick = NO_EVENT;

    @Override
    public boolean simpleblood$hurtSeen() {
        return simpleblood$hurtSeen;
    }

    @Override
    public boolean simpleblood$settleEventWithoutHealth() {
        if (simpleblood$eventTick == NO_EVENT) return true;
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.isRemoved() || !(self.level() instanceof ClientLevel clientWorld)) {
            simpleblood$eventTick = NO_EVENT;
            return true;
        }
        if (self.tickCount - simpleblood$eventTick <= HEALTH_WAIT_TICKS) return false;
        boolean absorbed = simpleblood$takenWhole();
        simpleblood$eventTick = NO_EVENT;
        float health = self.getHealth();
        DamageSource source = simpleblood$recentSource;
        if (health <= 0f || source == null || !SimpleBlood.shouldBleedFrom(self, source)) return true;
        com.simpleblood.Tally.count("hit.withoutHealth");
        if (absorbed) com.simpleblood.Tally.count("hit.absorbed");
        float damage = absorbed ? ABSORBED_DAMAGE : EVENT_ONLY_DAMAGE;
        simpleblood$recentSourceTick = self.tickCount;
        simpleblood$hit(clientWorld, self, damage, health + damage, health);
        return true;
    }

    @Unique
    private boolean simpleblood$takenWhole() {
        LivingEntity self = (LivingEntity) (Object) this;
        if (simpleblood$absorptionDropTick != NO_EVENT && simpleblood$absorptionDropTick >= simpleblood$eventTick - 1) return true;
        if (simpleblood$eventAbsorption > 0f || self.getAbsorptionAmount() > 0f) return true;
        //? if >=1.21.11 {
        return self.hasEffect(net.minecraft.world.effect.MobEffects.RESISTANCE) || self.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
        //?} else {
        /*return self.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE) || self.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION);
        *///?}
    }

    @Unique
    private void simpleblood$noteAbsorption(LivingEntity entity) {
        float absorption = entity.getAbsorptionAmount();
        if (!Float.isNaN(simpleblood$lastAbsorption) && absorption < simpleblood$lastAbsorption) {
            simpleblood$absorptionDropTick = entity.tickCount;
        }
        simpleblood$lastAbsorption = absorption;
    }

    @Override
    public void simpleblood$flushPendingHit() {
        if (Float.isNaN(simpleblood$pendingDamage)) return;
        float damage = simpleblood$pendingDamage, previous = simpleblood$pendingPrevious, health = simpleblood$pendingHealth;
        simpleblood$pendingDamage = Float.NaN;
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level() instanceof ClientLevel clientWorld) simpleblood$hit(clientWorld, entity, damage, previous, health);
    }

    @Inject(method = "onSyncedDataUpdated", at = @At("HEAD"))
    private void onTrackedDataSet(EntityDataAccessor<?> data, CallbackInfo ci) {
        if (!com.simpleblood.Guard.ok(com.simpleblood.Guard.Part.HITS)) return;
        if (!com.simpleblood.RenderThread.on()) {
            com.simpleblood.RenderThread.run(() -> onTrackedDataSet(data, ci));
            return;
        }
        try {
            simpleblood$onHealthChanged();
        } catch (Throwable t) {
            com.simpleblood.Guard.fail(com.simpleblood.Guard.Part.HITS, "noticing a hit", t);
        }
    }

    @Unique
    private void simpleblood$onHealthChanged() {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (!entity.level().isClientSide() || !(entity.level() instanceof ClientLevel clientWorld)) {
            return;
        }
        if (Minecraft.getInstance().isPaused()) {
            return;
        }
        simpleblood$noteAbsorption(entity);

        float currentHealth = entity.getHealth();
        float previous = simpleblood$lastHealth;

        if (Float.isNaN(previous) || currentHealth >= previous) {
            simpleblood$lastHealth = currentHealth;
            return;
        }

        float damage = previous - currentHealth;
        simpleblood$lastHealth = currentHealth;
        simpleblood$healthBeforeDrop = previous;
        simpleblood$eventTick = NO_EVENT;
        simpleblood$lastDropTick = entity.tickCount;

        if (entity.tickCount < 10 || currentHealth >= entity.getMaxHealth()) {
            return;
        }
        simpleblood$hurtSeen = true;

        if (currentHealth <= 0.0f && previous > 0.0f && SimpleBlood.shouldEntityBleed(entity)) {
            com.simpleblood.compat.PhysicsModRagdolls.entityDied(entity);
        }

        int age = entity.tickCount - simpleblood$recentSourceTick;
        if (simpleblood$recentSource == null || age < 0 || age > 2) {
            if (!Float.isNaN(simpleblood$pendingDamage)) {
                simpleblood$pendingDamage += damage;
                simpleblood$pendingHealth = currentHealth;
                return;
            }
            if (com.simpleblood.PendingHits.hold(entity)) {
                simpleblood$pendingDamage = damage;
                simpleblood$pendingPrevious = previous;
                simpleblood$pendingHealth = currentHealth;
                return;
            }
        }
        simpleblood$hit(clientWorld, entity, damage, previous, currentHealth);
    }

    @Unique
    private void simpleblood$hit(ClientLevel clientWorld, LivingEntity entity, float damage, float previous, float currentHealth) {
        int sourceAge = entity.tickCount - simpleblood$recentSourceTick;
        boolean freshSource = simpleblood$recentSource != null && sourceAge >= 0 && sourceAge <= 2;
        if (freshSource) {
            if (!SimpleBlood.shouldBleedFrom(entity, simpleblood$recentSource)) {
                return;
            }
            if (SimpleBlood.shouldEntityBleed(entity)) {
                com.simpleblood.surface.EnvironmentalStains.onDamage(clientWorld, entity, simpleblood$recentSource, damage);
            }
        } else if (SimpleBlood.isEnvironmentalNoBleed(entity)) {
            return;
        }
        DamageSource source = freshSource || (simpleblood$recentSource != null && sourceAge >= 0 && sourceAge <= 10)
                ? simpleblood$recentSource : null;

        boolean died = currentHealth <= 0.0f && previous > 0.0f;
        boolean playerDied = died && entity instanceof Player;
        long now = System.currentTimeMillis();
        if (!died && now - simpleblood$lastDamageTime < SimpleBloodClient.getConfig().damageCooldownMs()) {
            return;
        }
        long lastDamageBefore = simpleblood$lastDamageTime;
        simpleblood$lastDamageTime = now;

        var cfg = SimpleBloodClient.getConfig();
        if (!cfg.globalEnabled() || !cfg.hitBurstEnabled()) return;

        if (entity instanceof Player player) {
            if (!cfg.playerBleed()) return;
            if (player.isCreative() || player.isSpectator()) return;
        }

        if (SimpleBlood.shouldEntityBleed(entity)) {
            SimpleBlood.LOGGER.debug("Spawning blood burst for {} with damage {}",
                    entity.getType().getDescriptionId(), damage);
            HitContext met = HitContext.of(entity, damage, source, simpleblood$critRecently(), previous);
            simpleblood$lastContext = met;
            simpleblood$lastContextTick = entity.tickCount;
            HitHooks.Blow blow = HitHooks.beforeHit(met, source);
            if (blow == null) {
                simpleblood$lastDamageTime = lastDamageBefore;
            } else {
                simpleblood$lastContext = blow.hit();
                blow.play(() -> simpleblood$bleed(clientWorld, entity, blow, source, died));
            }
            if (playerDied && cfg.deathBurstEnabled()) HitHooks.die(clientWorld, simpleblood$lastContext, source);
        }
    }

    @Unique
    private void simpleblood$bleed(ClientLevel level, LivingEntity entity, HitHooks.Blow blow, DamageSource source, boolean died) {
        HitContext ctx = blow.hit();
        com.simpleblood.Tally.count("hit");
        com.simpleblood.Tally.count("hit." + ctx.weapon);
        if (ctx.smash) com.simpleblood.Tally.count("hit.smash");
        simpleblood$setWound(ctx.wound);
        if (died) com.simpleblood.compat.PhysicsModRagdolls.killedByShot(entity, ctx);
        else com.simpleblood.mob.BulletWounds.hit(entity, ctx);
        float through = com.simpleblood.ArmorSparks.hit(level, entity, ctx, source);
        if (through < 1f) com.simpleblood.Tally.count("armor.absorbed");
        SimpleBloodClient.addBurstTask(new ClientBloodBurstTask(level, entity, ctx).scaled(through).ruledBy(blow.rules()));
        if (!died && through >= 1f) com.simpleblood.Giblets.hit(level, entity, ctx);
        if (!(died && entity instanceof Player)) com.simpleblood.mob.MobBlood.hit(entity, ctx);
        com.simpleblood.Guard.run(com.simpleblood.Guard.Part.OVERLAY, "blood hitting your screen", () -> com.simpleblood.screen.ScreenBlood.hit(entity, ctx));
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void onDeath(DamageSource damageSource, CallbackInfo ci) {
        if (!com.simpleblood.Guard.ok(com.simpleblood.Guard.Part.HITS)) return;
        if (!com.simpleblood.RenderThread.on()) {
            com.simpleblood.RenderThread.run(() -> onDeath(damageSource, ci));
            return;
        }
        try {
            simpleblood$onDied(damageSource);
        } catch (Throwable t) {
            com.simpleblood.Guard.fail(com.simpleblood.Guard.Part.HITS, "noticing a death", t);
        }
    }

    @Unique
    private void simpleblood$onDied(DamageSource damageSource) {
        LivingEntity entity = (LivingEntity) (Object) this;

        if (!entity.level().isClientSide() || !(entity.level() instanceof ClientLevel clientWorld)) {
            return;
        }
        if (Minecraft.getInstance().isPaused()) {
            return;
        }

        simpleblood$flushPendingHit();

        int sourceAge = entity.tickCount - simpleblood$recentSourceTick;
        boolean freshSource = simpleblood$recentSource != null && sourceAge >= 0 && sourceAge <= 2;
        DamageSource cause = freshSource ? simpleblood$recentSource : damageSource;
        if (!SimpleBlood.shouldBleedFrom(entity, cause)) {
            return;
        }
        if (!freshSource && SimpleBlood.isEnvironmentalNoBleed(entity)) {
            return;
        }

        if (SimpleBlood.shouldEntityBleed(entity)) {
            com.simpleblood.compat.PhysicsModRagdolls.entityDied(entity);
        }

        var cfg = SimpleBloodClient.getConfig();
        if (!cfg.globalEnabled() || !cfg.deathBurstEnabled()) return;

        if (entity instanceof Player player) {
            if (!cfg.playerBleed()) return;
            if (player.isCreative() || player.isSpectator()) return;
        }

        if (SimpleBlood.shouldEntityBleed(entity)) {
            HitContext ctx = simpleblood$lastContext != null && entity.tickCount - simpleblood$lastContextTick <= 2
                    ? simpleblood$lastContext
                    : simpleblood$deathBlow(entity, cause);
            com.simpleblood.Tally.count("death");
            HitHooks.die(clientWorld, ctx, cause);
        }
    }

    @Unique
    private HitContext simpleblood$deathBlow(LivingEntity entity, DamageSource cause) {
        float before = Float.isNaN(simpleblood$healthBeforeDrop) ? entity.getMaxHealth() : simpleblood$healthBeforeDrop;
        return HitContext.of(entity, Math.max(1.0f, before), cause, simpleblood$critRecently(), before);
    }
}
