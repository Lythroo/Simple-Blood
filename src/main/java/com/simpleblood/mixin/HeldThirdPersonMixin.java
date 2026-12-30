package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simpleblood.held.HeldDraw;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A body draws what it holds, seen from outside. */
@Mixin(ItemInHandLayer.class)
public abstract class HeldThirdPersonMixin {
    //? if <=1.21.1 {
    /*@Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void simpleblood$holding(net.minecraft.world.entity.LivingEntity entity, ItemStack stack, net.minecraft.world.item.ItemDisplayContext context,
                                     HumanoidArm arm, PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, CallbackInfo ci) {
        HeldDraw.holding(entity.getId(), arm);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    *///?} else {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void simpleblood$holding(net.minecraft.client.renderer.entity.state.ArmedEntityRenderState state,
                                     net.minecraft.client.renderer.item.ItemStackRenderState item, ItemStack stack, HumanoidArm arm, PoseStack pose,
                                     net.minecraft.client.renderer.SubmitNodeCollector collector, int light, CallbackInfo ci) {
        HeldDraw.holding(((com.simpleblood.mob.MobRenderState) state).simpleblood$entityId(), arm);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    //?}
    private void simpleblood$released(CallbackInfo ci) {
        HeldDraw.released();
    }
}
