package com.simpleblood.api;

import com.simpleblood.BloodKind;
import com.simpleblood.addon.MobColor;
import com.simpleblood.addon.Rule;
import com.simpleblood.addon.RuleSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * How a mob bleeds. Set only what you care about: everything else stays as the player has it in
 * Simple Blood's settings. Start with {@link MobBlood#rules()}.
 *
 * <pre>{@code
 * MobBlood.rules()
 *         .color(0x660303)
 *         .when(LivingEntity::isBaby, baby -> baby.hitAmount(0.5f).pool(false));
 * }</pre>
 */
public final class BloodRules extends RuleSet {

    BloodRules() {}

    // What comes out

    /** The colour, as {@code 0xRRGGBB}. */
    public BloodRules color(int rgb) {
        answer(Rule.COLOR, MobColor.always(rgb & 0xFFFFFF));
        return this;
    }

    /** A colour worked out for each mob, each time it bleeds. For example the tint of a slime. */
    public BloodRules color(ToIntFunction<LivingEntity> color) {
        answer(Rule.COLOR, new MobColor(color, color::applyAsInt));
        return this;
    }

    /** What the blood is made of: liquid, bone, metal, embers and so on. */
    public BloodRules kind(BloodKind kind) {
        answer(Rule.KIND, kind);
        return this;
    }

    /** A blood type of your own. {@link #color}, {@link #kind}, {@link #glows} and {@link #sound} still win over it. */
    public BloodRules type(BloodType type) {
        answer(Rule.TYPE, type);
        return this;
    }

    /** Whether it glows in the dark. Never if the player switched glowing blood off. */
    public BloodRules glows(boolean glows) {
        answer(Rule.GLOWS, glows);
        return this;
    }

    // When it bleeds

    /** Whether it bleeds at all. Can't switch on a mob that the player switched off. */
    public BloodRules bleeds(boolean bleeds) {
        answer(Rule.BLEEDS, bleeds);
        return this;
    }

    /** Which damage draws blood. Damage types on the player's own "no blood" list never do. */
    public BloodRules bleedsFrom(BiPredicate<LivingEntity, DamageSource> test) {
        answer(Rule.BLEEDS_FROM, test);
        return this;
    }

    /** Whether drowning, suffocating and drying out draw blood. */
    public BloodRules bleedsWithoutAir(boolean bleeds) {
        answer(Rule.BLEEDS_WITHOUT_AIR, bleeds);
        return this;
    }

    /** Whether it drips when it is low on health. */
    public BloodRules drips(boolean drips) {
        answer(Rule.DRIPS, drips);
        return this;
    }

    /** Players only: whether they cough up blood when they are low on health. */
    public BloodRules coughs(boolean coughs) {
        answer(Rule.COUGHS, coughs);
        return this;
    }

    // What it leaves

    /** Whether its blood stains blocks. */
    public BloodRules stains(boolean stains) {
        answer(Rule.STAINS, stains);
        return this;
    }

    /** Whether a pool spreads under its body when it dies. */
    public BloodRules pool(boolean pool) {
        answer(Rule.POOL, pool);
        return this;
    }

    /** Whether it leaves bloody footprints. */
    public BloodRules footprints(boolean footprints) {
        answer(Rule.FOOTPRINTS, footprints);
        return this;
    }

    /** Whether blood stays on its body. */
    public BloodRules bloodOnBody(boolean stays) {
        answer(Rule.ON_BODY, stays);
        return this;
    }

    /** Whether its body is metal: metal weapons strike sparks off it. */
    public BloodRules metalBody(boolean metal) {
        answer(Rule.METAL_BODY, metal);
        return this;
    }

    /** Whether giblets can fly off it. Never if the player switched them off. */
    public BloodRules giblets(boolean giblets) {
        answer(Rule.GIBLETS, giblets);
        return this;
    }

    /** The colour of its giblets, as {@code 0xRRGGBB}. */
    public BloodRules gibletColor(int rgb) {
        answer(Rule.GIBLET_COLOR, rgb & 0xFFFFFF);
        return this;
    }

    /** Whether its blood turns into a cloud under water. */
    public BloodRules cloudsWater(boolean clouds) {
        answer(Rule.CLOUDS_WATER, clouds);
        return this;
    }

    /** Whether its blood is gone as soon as it touches water, like snow or embers. */
    public BloodRules goneInWater(boolean gone) {
        answer(Rule.GONE_IN_WATER, gone);
        return this;
    }

    // How much, how far, how loud. All multiply the player's own settings, so 1 changes nothing.

    /** The size of the drops. */
    public BloodRules dropSize(float times) {
        answer(Rule.DROP_SIZE, times);
        return this;
    }

    /** How much blood hits and its death throw. */
    public BloodRules hitAmount(float times) {
        answer(Rule.HIT_AMOUNT, times);
        return this;
    }

    /** How much it drips when it is low on health. */
    public BloodRules dripAmount(float times) {
        answer(Rule.DRIP_AMOUNT, times);
        return this;
    }

    /** How hard hits throw its blood. From 0 to 10. */
    public BloodRules throwSpeed(float times) {
        answer(Rule.THROW_SPEED, times);
        return this;
    }

    /** How high hits throw its blood. From 0 to 10. */
    public BloodRules throwUp(float times) {
        answer(Rule.THROW_UP, times);
        return this;
    }

    /** Played when it is hit, in place of Simple Blood's own sounds. */
    public BloodRules sound(SoundEvent sound) {
        answer(Rule.SOUND, sound);
        return this;
    }

    /** Whether hits on it make a blood sound at all. */
    public BloodRules soundOn(boolean on) {
        answer(Rule.SOUND_ON, on);
        return this;
    }

    // Conditions

    /**
     * Rules that only count while {@code condition} holds for that one mob: its age, its variant, its
     * boss phase. They win over the rules around them. If two conditions hold, the one added last wins.
     *
     * <p>The condition is asked often, sometimes off the render thread, so only read simple values.
     */
    public BloodRules when(Predicate<LivingEntity> condition, Consumer<BloodRules> rules) {
        BloodRules then = new BloodRules();
        rules.accept(then);
        answerWhile(condition, then);
        return this;
    }
}
