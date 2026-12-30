package com.simpleblood.api;

import com.simpleblood.BloodColor;
import com.simpleblood.BloodKind;
import com.simpleblood.Coughing;
import com.simpleblood.Giblets;
import com.simpleblood.SimpleBlood;
import com.simpleblood.addon.effect.Drops;
import com.simpleblood.addon.effect.Look;
import com.simpleblood.addon.effect.Marks;
import com.simpleblood.addon.MobRules;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Consumer;

/**
 * Blood at a place, with no mob needed. Start with {@link BloodEffects#at}, say what the blood is
 * like, then play it. You can play the same one several times.
 *
 * <pre>{@code
 * BloodEffects.at(level, pos).color(0x8CFF32).direction(look).wound(Wound.BLADE).amount(2).spray();
 * }</pre>
 *
 * <p>The player's settings still count: how much blood hits make, the particle limit, and everything
 * that is switched off.
 */
public final class BloodEffect {

    private static final int DEFAULT_COLOR = 0x660303;
    private static final float MOST = 10f;

    private final Level level;
    private final Vec3 at;
    private BloodKind kind = BloodKind.LIQUID;
    private BloodType type;
    private int color = DEFAULT_COLOR;
    private boolean glows, stains = true;
    private float size = 1f, amount = 1f, speed = 1f;
    private Vec3 direction;
    private Wound wound = Wound.FIST;

    BloodEffect(Level level, Vec3 at) {
        this.level = level;
        this.at = at;
    }

    // What it is like

    /** The blood this mob or player bleeds right now: its kind, type, colour, glow, drop size and stains. */
    public BloodEffect bloodOf(LivingEntity entity) {
        kind = SimpleBlood.bloodKindOf(entity);
        type = MobRules.typeOf(entity);
        color = BloodColor.getBloodColor(entity).toRgb();
        glows = SimpleBlood.bloodGlows(entity);
        stains = SimpleBlood.shouldEntityTransformToStains(entity);
        size = SimpleBlood.getParticleSizeMultiplier(entity);
        return this;
    }

    /** A blood type of your own, with its colour and glow. */
    public BloodEffect type(BloodType type) {
        this.type = type;
        this.kind = type.kind();
        if (type.color() != null) color = type.color();
        if (type.glows() != null) glows = type.glows();
        return this;
    }

    public BloodEffect kind(BloodKind kind) {
        this.kind = kind;
        this.type = null;
        return this;
    }

    /** As {@code 0xRRGGBB}. */
    public BloodEffect color(int rgb) {
        color = rgb & 0xFFFFFF;
        return this;
    }

    public BloodEffect glows(boolean glows) {
        this.glows = glows;
        return this;
    }

    /** Whether the drops leave stains where they land. */
    public BloodEffect stains(boolean stains) {
        this.stains = stains;
        return this;
    }

    /** The size of the drops. 1 is normal. */
    public BloodEffect size(float times) {
        size = limit(times);
        return this;
    }

    /** How much blood. 1 is normal, 10 the most. */
    public BloodEffect amount(float times) {
        amount = limit(times);
        return this;
    }

    /** How fast it flies. 1 is normal. */
    public BloodEffect speed(float times) {
        speed = limit(times);
        return this;
    }

    /** Where it flies, or where the toes of a footprint point. */
    public BloodEffect direction(Vec3 direction) {
        this.direction = direction == null || direction.lengthSqr() < 1.0e-8 ? null : direction.normalize();
        return this;
    }

    /** The shape of {@link #spray}: a wide sweep, a thin jet and so on. */
    public BloodEffect wound(Wound wound) {
        this.wound = wound;
        return this;
    }

    // What to play

    /** Drops fly out to all sides. */
    public void burst() {
        play("burst", client -> Drops.burst(client, at, look()));
    }

    /** Drops fly in the direction you gave, in the shape of the wound. */
    public void spray() {
        play("spray", client -> Drops.spray(client, at, look()));
    }

    /** One drop. It falls, or flies in the direction you gave. */
    public void drop() {
        play("drop", client -> Drops.drop(client, at, look()));
    }

    /** Pieces of flesh, or of your blood type's own textures. Nothing if the player switched giblets off. */
    public void giblets(int count) {
        play("giblets", client -> Giblets.at(client, at, look(), Math.min(count, 32)));
    }

    /** A stain on the first block within 2 blocks, in the direction you gave or below. */
    public void stain() {
        play("stain", client -> Marks.stain(client, at, look()));
    }

    /** A pool on the ground below. */
    public void pool() {
        play("pool", client -> Marks.pool(client, at, look()));
    }

    /** The print of one foot on the ground here. */
    public void footprint() {
        play("footprint", client -> Marks.footprint(client, at, look()));
    }

    /** Coughed up blood, with its sound. The place is the mouth. */
    public void cough() {
        play("cough", client -> Coughing.at(client, at, look(), Math.max(1, Math.round(5 * amount))));
    }

    /** A cloud of blood under water. Nothing in the air. */
    public void cloud() {
        play("cloud", client -> BloodSurfaces.cloudAt(client, at, look().packedColor(), Math.max(1, Math.round(3 * amount))));
    }

    private void play(String name, Consumer<ClientLevel> effect) {
        ClientCalls.play(level, "BloodEffect." + name, effect);
    }

    private Look look() {
        return new Look(kind, type, color, glows, stains, size, amount, speed, direction, wound);
    }

    private static float limit(float times) {
        return Float.isNaN(times) ? 1f : Math.max(0f, Math.min(MOST, times));
    }
}
