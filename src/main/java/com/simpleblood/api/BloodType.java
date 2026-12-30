package com.simpleblood.api;

import com.simpleblood.BloodKind;
import com.simpleblood.addon.MobColor;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

import java.util.List;

/**
 * Blood of your own, built on one of the nine built-in kinds. Acid that glows and runs far, tar that
 * never dries, gears that fly out of a machine.
 *
 * <pre>{@code
 * public static final BloodType ACID = BloodTypes.register("yourmod:acid",
 *         BloodType.of(BloodKind.LIQUID).color(0x8CFF32).glows(true).lasts(0.5f).flow(1.5f));
 *
 * MobBlood.register("yourmod:spitter", MobBlood.rules().type(ACID));
 * }</pre>
 *
 * <p>Set everything before you register or use it.
 */
public final class BloodType {

    private final BloodKind kind;
    private MobColor color;
    private Boolean glows;
    private List<Identifier> pieces = List.of();
    private SoundEvent hitSound, deathSound, landingSound;
    private float lasts = 1f, flow = 1f;

    private BloodType(BloodKind kind) {
        this.kind = kind;
    }

    /** Starts a type that behaves like {@code kind} wherever you change nothing. */
    public static BloodType of(BloodKind kind) {
        return new BloodType(kind);
    }

    /** Its colour, as {@code 0xRRGGBB}. Without one, it takes the colour the mob would have. */
    public BloodType color(int rgb) {
        this.color = MobColor.always(rgb & 0xFFFFFF);
        return this;
    }

    /** Whether it glows in the dark. */
    public BloodType glows(boolean glows) {
        this.glows = glows;
        return this;
    }

    /**
     * Your own textures for the pieces that fly out: the flakes, chips and splinters of {@code METAL},
     * {@code BONE} and {@code WOOD}, and the giblets of {@code LIQUID}. Each piece picks one. They are
     * drawn as painted, without the blood's colour. The other kinds keep their own look.
     *
     * <p>{@code yourmod:gear} is the file {@code assets/yourmod/textures/particle/gear.png}.
     */
    public BloodType pieces(Identifier... textures) {
        this.pieces = List.of(textures);
        return this;
    }

    /** Played when a mob that bleeds this is hit. */
    public BloodType hitSound(SoundEvent sound) {
        this.hitSound = sound;
        return this;
    }

    /** Played when a mob that bleeds this dies. Without one, the hit sound is played. */
    public BloodType deathSound(SoundEvent sound) {
        this.deathSound = sound;
        return this;
    }

    /** Played when a drop or a piece of it lands. */
    public BloodType landingSound(SoundEvent sound) {
        this.landingSound = sound;
        return this;
    }

    /** How long it stays on blocks, against the time the player set. 2 dries half as fast. */
    public BloodType lasts(float times) {
        this.lasts = Math.max(0.01f, times);
        return this;
    }

    /** How far it spreads and runs down walls. 0 stays where it lands, like tar. 2 runs twice as far. */
    public BloodType flow(float times) {
        this.flow = Math.max(0f, times);
        return this;
    }

    public BloodKind kind() {
        return kind;
    }

    /** The colour, or null if it takes the mob's. */
    public Integer color() {
        return color == null ? null : color.of(null);
    }

    /** Whether it glows, or null if the mob's own setting decides. */
    public Boolean glows() {
        return glows;
    }

    public List<Identifier> pieces() {
        return pieces;
    }

    public SoundEvent hitSound() {
        return hitSound;
    }

    public SoundEvent deathSound() {
        return deathSound;
    }

    public SoundEvent landingSound() {
        return landingSound;
    }

    public float lasts() {
        return lasts;
    }

    public float flow() {
        return flow;
    }

    /** Internal: the colour as a rule. */
    public MobColor mobColor() {
        return color;
    }
}
