package com.simpleblood.api.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A mob or player put a foot in blood on the ground. */
public final class StepEvent extends CancellableEvent {

    private final LivingEntity entity;
    private final Vec3 foot;
    private final int color;

    /** Internal. */
    public StepEvent(LivingEntity entity, Vec3 foot, int color) {
        this.entity = entity;
        this.foot = foot;
        this.color = color;
    }

    public LivingEntity entity() {
        return entity;
    }

    /** Where the foot came down. */
    public Vec3 foot() {
        return foot;
    }

    /** The colour of the blood, as {@code 0xRRGGBB}. */
    public int color() {
        return color;
    }
}
