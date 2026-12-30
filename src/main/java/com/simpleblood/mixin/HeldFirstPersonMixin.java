package com.simpleblood.mixin;

import com.simpleblood.held.HeldDraw;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The first-person hand draws what it holds. */
//? if <26.3 {
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
*///?}
public abstract class HeldFirstPersonMixin {
    //? if <=1.21.1 {
    /*@Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void simpleblood$holding(net.minecraft.client.player.AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                                     float swing, net.minecraft.world.item.ItemStack stack, float equip, com.mojang.blaze3d.vertex.PoseStack pose,
                                     net.minecraft.client.renderer.MultiBufferSource buffers, int light, CallbackInfo ci) {
        HeldDraw.holding(hand);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    *///?} elif <26.3 {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void simpleblood$holding(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) InteractionHand hand) {
        HeldDraw.holding(hand);
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    //?} else {
    /*@Inject(method = "submitArmWithItem", at = @At("HEAD"))
    private void simpleblood$holding(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) InteractionHand hand) {
        HeldDraw.holding(hand);
    }

    @Inject(method = "submitArmWithItem", at = @At("RETURN"))
    *///?}
    private void simpleblood$released(CallbackInfo ci) {
        HeldDraw.released();
    }
}
