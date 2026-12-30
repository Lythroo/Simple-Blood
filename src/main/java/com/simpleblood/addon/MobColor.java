package com.simpleblood.addon;

import net.minecraft.world.entity.LivingEntity;

import java.util.function.Function;

/** Internal: a colour another mod works out for each mob. {@code writer} is their code, to name it if it fails. */
public record MobColor(Object writer, Function<LivingEntity, Integer> color) {

    public static MobColor always(int rgb) {
        return new MobColor(MobColor.class, entity -> rgb);
    }

    /** The colour as 0xRRGGBB, or null if the mod has none for this mob. */
    public Integer of(LivingEntity entity) {
        return AddonCode.call(writer, "a blood colour", () -> color.apply(entity), null);
    }
}
