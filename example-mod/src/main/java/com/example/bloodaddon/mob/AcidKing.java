package com.example.bloodaddon.mob;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;

/** A boss with two phases. Below half health it is angry. */
public final class AcidKing extends Zombie {

    public AcidKing(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createKingAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.SCALE, 1.5);
    }

    /** Health is known on the client too, so this works on both sides. */
    public boolean isAngry() {
        return getHealth() < getMaxHealth() / 2;
    }
}
