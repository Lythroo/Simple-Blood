//? if >=1.21.11 {
package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simpleblood.held.HeldDraw;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One layer of an item, once it is placed: its faces are the resource pack's own. */
@Mixin(targets = "net.minecraft.client.renderer.item.ItemStackRenderState$LayerRenderState")
public abstract class HeldLayerMixin {
    //? if <26.1 {
    /*@Shadow @Final
    private java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads;
    *///?} elif <26.3 {
    @Shadow @Final
    private java.util.List<net.minecraft.client.resources.model.geometry.BakedQuad> quads;
    //?} else {
    /*@Shadow
    private net.minecraft.client.resources.model.geometry.ItemQuads quads;
    *///?}

    @Shadow
    private SpecialModelRenderer<Object> specialRenderer;

    @Inject(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;popPose()V"))
    private void simpleblood$layer(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
        if (!HeldDraw.reading() || specialRenderer != null) return;
        //? if <26.3 {
        HeldDraw.layer(pose, java.util.List.copyOf(quads));
        //?} else {
        /*HeldDraw.layer(pose, quads.all());
        *///?}
    }
}
//?}
