package com.simpleblood.addon;

import com.simpleblood.BloodKind;
import com.simpleblood.api.BloodType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiPredicate;
import java.util.function.Function;

/** Internal: one thing about a mob's blood that another mod can decide. A blood type answers for the rules it covers. */
public final class Rule<T> {

    public static final Rule<BloodType> TYPE = new Rule<>(null);
    public static final Rule<BloodKind> KIND = new Rule<>(BloodType::kind);
    public static final Rule<MobColor> COLOR = new Rule<>(BloodType::mobColor);
    public static final Rule<Boolean> GLOWS = new Rule<>(BloodType::glows);

    public static final Rule<Boolean> BLEEDS = new Rule<>(null);
    public static final Rule<BiPredicate<LivingEntity, DamageSource>> BLEEDS_FROM = new Rule<>(null);
    public static final Rule<Boolean> BLEEDS_WITHOUT_AIR = new Rule<>(null);
    public static final Rule<Boolean> DRIPS = new Rule<>(null);
    public static final Rule<Boolean> COUGHS = new Rule<>(null);
    public static final Rule<Boolean> STAINS = new Rule<>(null);
    public static final Rule<Boolean> POOL = new Rule<>(null);
    public static final Rule<Boolean> FOOTPRINTS = new Rule<>(null);
    public static final Rule<Boolean> ON_BODY = new Rule<>(null);
    public static final Rule<Boolean> METAL_BODY = new Rule<>(null);
    public static final Rule<Boolean> GIBLETS = new Rule<>(null);
    public static final Rule<Integer> GIBLET_COLOR = new Rule<>(null);
    public static final Rule<Boolean> CLOUDS_WATER = new Rule<>(null);
    public static final Rule<Boolean> GONE_IN_WATER = new Rule<>(null);

    public static final Rule<Float> DROP_SIZE = new Rule<>(null);
    public static final Rule<Float> HIT_AMOUNT = new Rule<>(null);
    public static final Rule<Float> DRIP_AMOUNT = new Rule<>(null);
    public static final Rule<Float> THROW_SPEED = new Rule<>(null);
    public static final Rule<Float> THROW_UP = new Rule<>(null);
    public static final Rule<SoundEvent> SOUND = new Rule<>(BloodType::hitSound);
    public static final Rule<Boolean> SOUND_ON = new Rule<>(null);

    final Function<BloodType, T> fromType;

    private Rule(Function<BloodType, T> fromType) {
        this.fromType = fromType;
    }
}
