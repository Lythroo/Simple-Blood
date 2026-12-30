package com.simpleblood.api.event;

/**
 * Everything your mod can listen to.
 *
 * <pre>{@code
 * BloodEvents.BEFORE_HIT.register(hit -> {
 *     if (wearsCharm(hit.entity())) hit.cancel();
 * });
 * }</pre>
 *
 * <p>Client side, on the render thread. Events are only about blood that the player has switched on:
 * a mob that doesn't bleed causes none.
 */
public final class BloodEvents {

    private BloodEvents() {}

    /** A mob or player was hit and is about to bleed. Change how, or cancel it. */
    public static final BloodEvent<HitEvent> BEFORE_HIT = new BloodEvent<>("BEFORE_HIT");

    /** A mob or player died and is about to burst. Change how, or cancel it. */
    public static final BloodEvent<DeathEvent> BEFORE_DEATH = new BloodEvent<>("BEFORE_DEATH");

    /** Blood is about to land on a block. Change it, or cancel it. Comes often, so be quick. */
    public static final BloodEvent<LandEvent> LANDS = new BloodEvent<>("LANDS");

    /** A drop is about to land on a mob's or player's body. Change it, or cancel it. Comes often, so be quick. */
    public static final BloodEvent<LandOnBodyEvent> LANDS_ON_BODY = new BloodEvent<>("LANDS_ON_BODY");

    /** Water or a potion washed blood off blocks or bodies. */
    public static final BloodEvent<WashEvent> WASHED = new BloodEvent<>("WASHED");

    /** A mob or player put a foot in blood on the ground. Cancel it to keep the feet clean. */
    public static final BloodEvent<StepEvent> STEPPED_IN = new BloodEvent<>("STEPPED_IN");
}
