//? if >=1.21.11 {
package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simpleblood.Guard;
import com.simpleblood.held.HeldDraw;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A whole item is drawn: reads it from its first layer to its last. */
@Mixin(ItemStackRenderState.class)
public abstract class HeldModelMixin {
    @Inject(method = "submit", at = @At("HEAD"))
    private void simpleblood$begin(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
        HeldDraw.begin(pose);
    }

    @Inject(method = "submit", at = @At("RETURN"))
    private void simpleblood$end(PoseStack pose, SubmitNodeCollector collector, int light, int overlay, int outline, CallbackInfo ci) {
        if (HeldDraw.reading()) Guard.run(Guard.Part.MOBS, "drawing blood on a held item", () -> HeldDraw.submit(collector, light));
    }
}
//?}
