package com.simpleblood.api;

import com.simpleblood.addon.DamageRules;
import com.simpleblood.addon.MobRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;

/**
 * Decides how mobs and players bleed.
 *
 * <pre>{@code
 * MobBlood.register("yourmod:boss", MobBlood.rules()
 *         .color(0x660303)
 *         .when(mob -> isSecondPhase(mob), rules -> rules.color(0x101010).glows(true)));
 * }</pre>
 *
 * <p>Use {@code "minecraft:player"} for players. Several mods can register the same mob: the newest
 * rules win, and what they leave open is taken from the older ones, then from
 * JSON files, then from the player's settings.
 *
 * <p>Client side. Call it from your client initializer, or later. Any thread.
 */
public final class MobBlood {

    private MobBlood() {}

    /** Empty rules to fill in. */
    public static BloodRules rules() {
        return new BloodRules();
    }

    /** Sets the rules for one kind of mob, by id. The mob does not have to exist yet. */
    public static Registration register(String entityId, BloodRules rules) {
        return MobRules.add(entityId, rules);
    }

    /** Sets the rules for one kind of mob. */
    public static Registration register(EntityType<?> type, BloodRules rules) {
        return register(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), rules);
    }

    /**
     * Sets rules for every mob and player. Rules registered for one kind of mob win over these. Put
     * them in a {@link BloodRules#when} to pick out who they are for.
     */
    public static Registration registerForAll(BloodRules rules) {
        return MobRules.addForAll(rules);
    }

    /** Makes a damage type never draw blood from any mob, unless its {@link BloodRules#bleedsFrom} says so. */
    public static Registration noBloodFrom(ResourceKey<DamageType> damage) {
        return DamageRules.addBloodless(damage);
    }
}
