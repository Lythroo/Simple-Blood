package com.simpleblood.api.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A drop is about to land on a mob's or player's body. */
public final class LandOnBodyEvent extends ColoredEvent {

    private final LivingEntity entity;
    private final Vec3 point;

    /** Internal. */
    public LandOnBodyEvent(LivingEntity entity, Vec3 point, int color) {
        super(color);
        this.entity = entity;
        this.point = point;
    }

    /** Who it lands on. */
    public LivingEntity entity() {
        return entity;
    }

    public Vec3 point() {
        return point;
    }
}
