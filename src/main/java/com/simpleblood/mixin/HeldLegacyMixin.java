//? if <=1.21.1 {
/*package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simpleblood.Guard;
import com.simpleblood.held.HeldDraw;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* An item is drawn: reads its faces once it is placed, and draws its blood after it. ^/
@Mixin(ItemRenderer.class)
public abstract class HeldLegacyMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void simpleblood$begin(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers,
                                   int light, int overlay, BakedModel model, CallbackInfo ci) {
        HeldDraw.begin(pose);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", shift = At.Shift.AFTER))
    private void simpleblood$placed(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers,
                                    int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (HeldDraw.reading() && !model.isCustomRenderer()) HeldDraw.layer(pose, HeldDraw.facesOf(model));
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void simpleblood$end(ItemStack stack, ItemDisplayContext context, boolean left, PoseStack pose, MultiBufferSource buffers,
                                 int light, int overlay, BakedModel model, CallbackInfo ci) {
        if (HeldDraw.reading()) Guard.run(Guard.Part.MOBS, "drawing blood on a held item", () -> HeldDraw.render(buffers, light));
    }
}
*///?}
