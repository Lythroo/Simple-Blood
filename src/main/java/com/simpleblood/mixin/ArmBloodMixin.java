package com.simpleblood.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simpleblood.Guard;
import com.simpleblood.mob.ArmBlood;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The bare first-person arm is drawn. */
//? if <=1.21.1 {
/*@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
public abstract class ArmBloodMixin {
    @Inject(method = "renderHand", at = @At("RETURN"))
    private void simpleblood$arm(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light,
                                 net.minecraft.client.player.AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo ci) {
        //? if 1.20.1 {
        /^net.minecraft.resources.Identifier skin = player.getSkinTextureLocation();
        ^///?} else {
        net.minecraft.resources.Identifier skin = player.getSkin().texture();
        //?}
        Guard.run(Guard.Part.MOBS, "drawing blood on your arm", () -> ArmBlood.render(pose, buffers, light, skin, arm, sleeve));
    }
}
*///?} else {
@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
public abstract class ArmBloodMixin {
    //? if <26.4 {
    @Inject(method = "renderHand", at = @At("RETURN"))
    //?} else {
    /*@Inject(method = "submitHand", at = @At("RETURN"))
    *///?}
    private void simpleblood$arm(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light,
                                 net.minecraft.resources.Identifier skin, ModelPart arm, boolean sleeve, CallbackInfo ci) {
        Guard.run(Guard.Part.MOBS, "drawing blood on your arm", () -> ArmBlood.submit(pose, collector, light, skin, arm));
    }
}
//?}
