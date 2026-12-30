package com.simpleblood.api.event;

import com.simpleblood.api.Wound;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A mob or player died and is about to burst. It carries the hit that killed it. Cancel it for a clean death. */
public final class DeathEvent extends HitEvent {

    /** Internal. */
    public DeathEvent(LivingEntity entity, DamageSource source, float damage, boolean critical, Wound wound, Vec3 direction, Vec3 point) {
        super(entity, source, damage, critical, wound, direction, point);
    }
}
