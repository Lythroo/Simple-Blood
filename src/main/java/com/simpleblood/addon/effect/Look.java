package com.simpleblood.addon.effect;

import com.simpleblood.BloodColor;
import com.simpleblood.BloodKind;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.api.BloodType;
import com.simpleblood.api.Wound;
import com.simpleblood.particle.BloodParticle;
import net.minecraft.world.phys.Vec3;

/** Internal: everything another mod said about an effect before playing it. {@code direction} has length 1, or is null. */
public record Look(BloodKind kind, BloodType type, int color, boolean glows, boolean stains,
                   float size, float amount, float speed, Vec3 direction, Wound wound) {

    /** Runs {@code code} so that every particle it makes is this blood. */
    public void bleed(Runnable code) {
        BloodParticle.resetSpawnState();
        try {
            BloodParticle.setCurrentBloodColor(new BloodColor.Color(color));
            BloodParticle.setCurrentBlood(kind, type);
            BloodParticle.setStreaks(kind == BloodKind.LIQUID);
            BloodParticle.setGlowing(shines());
            BloodParticle.setPaintsSurfaces(stains);
            BloodParticle.setEntitySizeMultiplier(size);
            BloodParticle.setShouldTransformToFog(kind == BloodKind.LIQUID);
            BloodParticle.setShouldDespawnInWater(kind == BloodKind.POWDER || kind == BloodKind.EMBER);
            BloodParticle.setBallistic(true, 1f);
            code.run();
        } finally {
            BloodParticle.resetSpawnState();
        }
    }

    /** The colour for painting, with its glow. Never plain 0, which stands for "no colour". */
    public int packedColor() {
        int rgb = color == 0 ? 0x010101 : color;
        return shines() ? rgb | BloodColor.GLOW_BIT : rgb;
    }

    private boolean shines() {
        return glows && SimpleBloodClient.getConfig().kinds.glow;
    }

    boolean paints() {
        return stains && kind.paintsSurfaces();
    }

    boolean powder() {
        return kind == BloodKind.POWDER;
    }
}
