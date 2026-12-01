//? if >=1.21.11 {
package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simpleblood.compat.RealisticDeath;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Pseudo
@Mixin(targets = "dev.realisticdeath.client.Ragdoll", remap = false)
public abstract class RealisticDeathRagdollMixin {
    @Inject(method = "render", at = @At("HEAD"), require = 0, remap = false)
    private void simpleblood$begin(PoseStack pose, VertexConsumer buffer, @Coerce Object model, Vec3 camera, float partialTick,
                                   boolean hideHead, float[] tint, List<?> arrowPoses, CallbackInfo ci) {
        if (arrowPoses != null) RealisticDeath.drawing(this);
    }

    @Inject(method = "render", at = @At("RETURN"), require = 0, remap = false)
    private void simpleblood$finish(PoseStack pose, VertexConsumer buffer, @Coerce Object model, Vec3 camera, float partialTick,
                                    boolean hideHead, float[] tint, List<?> arrowPoses, CallbackInfo ci) {
        if (arrowPoses != null) RealisticDeath.drawn(this, partialTick);
    }
}
//?}
