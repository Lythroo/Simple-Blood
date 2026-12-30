package com.simpleblood.addon;

import com.simpleblood.api.Registration;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/** Internal: damage types that other mods made bloodless for every mob. */
public final class DamageRules {

    private DamageRules() {}

    private static final Registrations<ResourceKey<DamageType>> BLOODLESS = new Registrations<>();

    public static Registration addBloodless(ResourceKey<DamageType> damage) {
        return BLOODLESS.add(damage);
    }

    public static boolean bloodless(Holder<DamageType> damage) {
        for (ResourceKey<DamageType> key : BLOODLESS) {
            if (damage.is(key)) return true;
        }
        return false;
    }
}
