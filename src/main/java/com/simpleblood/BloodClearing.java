package com.simpleblood;

import com.simpleblood.mob.MobBlood;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class BloodClearing {
    private BloodClearing() {}

    private static final double LOOK_REACH = 32.0;
    public static final double MIN_RADIUS = 1.0, MAX_RADIUS = 64.0;

    public static Component clearLooking(Minecraft mc) {
        if (mc.player == null || mc.level == null) return Component.translatable("simpleblood.command.cleared.miss");
        if (mc.hitResult instanceof EntityHitResult hit) {
            Entity e = hit.getEntity();
            return MobBlood.clearCoatOf(e.getId())
                    ? Component.translatable("simpleblood.command.cleared.mob", e.getDisplayName())
                    : Component.translatable("simpleblood.command.cleared.nothing");
        }
        HitResult far = mc.player.pick(LOOK_REACH, 1.0f, false);
        if (!(far instanceof BlockHitResult block) || far.getType() != HitResult.Type.BLOCK) {
            return Component.translatable("simpleblood.command.cleared.miss");
        }
        return BloodSurfaces.clearBlock(block.getBlockPos()) > 0
                ? Component.translatable("simpleblood.command.cleared.block")
                : Component.translatable("simpleblood.command.cleared.nothing");
    }

    public static Component clearAround(Minecraft mc, double radius) {
        if (mc.player == null || mc.level == null) return Component.translatable("simpleblood.command.cleared.nothing");
        Vec3 at = mc.player.position();
        int faces = BloodSurfaces.clearAround(at, radius);
        int bodies = MobBlood.clearCoatsAround(mc.level, at, radius);
        if (faces == 0 && bodies == 0) return Component.translatable("simpleblood.command.cleared.nothing");
        return Component.translatable("simpleblood.command.cleared.around", faces, bodies,
                String.format(java.util.Locale.ROOT, "%.0f", radius));
    }
}
