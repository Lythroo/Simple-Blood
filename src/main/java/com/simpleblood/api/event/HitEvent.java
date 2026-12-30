package com.simpleblood.api.event;

import com.simpleblood.api.BloodRules;
import com.simpleblood.api.MobBlood;
import com.simpleblood.api.Wound;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** A mob or player was hit and is about to bleed. */
public class HitEvent extends CancellableEvent {

    private final LivingEntity entity;
    private final DamageSource source;
    private final boolean critical;
    private float damage;
    private Vec3 direction, point;
    private Wound wound;
    private BloodRules rules;

    /** Internal. */
    public HitEvent(LivingEntity entity, DamageSource source, float damage, boolean critical, Wound wound, Vec3 direction, Vec3 point) {
        this.entity = entity;
        this.source = source;
        this.damage = damage;
        this.critical = critical;
        this.wound = wound;
        this.direction = direction;
        this.point = point;
    }

    public LivingEntity entity() {
        return entity;
    }

    /** What did the damage, or null if the game didn't say. */
    public DamageSource source() {
        return source;
    }

    public boolean critical() {
        return critical;
    }

    public float damage() {
        return damage;
    }

    /** Bleeds as if the hit had done this much damage. The mob's health stays as it is. */
    public void setDamage(float damage) {
        this.damage = Math.max(0f, damage);
    }

    public Wound wound() {
        return wound;
    }

    /** Another shape of wound. This wins over the wound the player picked for the weapon. */
    public void setWound(Wound wound) {
        this.wound = wound;
    }

    /** Where the hit was going, length 1, or null if it had no direction. */
    public Vec3 direction() {
        return direction;
    }

    /** For example the direction of a slash, so the blood follows it. Null for no direction. */
    public void setDirection(Vec3 direction) {
        this.direction = direction == null || direction.lengthSqr() < 1.0e-8 ? null : direction.normalize();
    }

    /** Where on the body it hit, or null if that isn't known. */
    public Vec3 point() {
        return point;
    }

    public void setPoint(Vec3 point) {
        this.point = point;
    }

    /** Rules for this one hit. They win over every other rule: {@code hit.rules().color(0x00FF00).hitAmount(2)}. */
    public BloodRules rules() {
        if (rules == null) rules = MobBlood.rules();
        return rules;
    }

    /** Internal: the rules, or null if no listener made any. */
    public BloodRules rulesOrNull() {
        return rules;
    }
}
