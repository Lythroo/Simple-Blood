//? if fabric {
package com.simpleblood.fabric;

import com.simpleblood.BloodClearing;
import com.simpleblood.gui.ConfigAccess;
import com.simpleblood.surface.BloodSurfaces;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

final class FabricConfigAccessHook {
    private FabricConfigAccessHook() {}

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> ConfigAccess.screenInitialised(screen));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
                LiteralArgumentBuilder.<FabricClientCommandSource>literal("simpleblood")
                        .executes(ctx -> { ConfigAccess.requestOpen(); return 1; })
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("clear").executes(ctx -> {
                            com.simpleblood.Guard.run(com.simpleblood.Guard.Part.OTHER, "clearing blood on blocks", BloodSurfaces::clear);
                            ctx.getSource().sendFeedback(Component.translatable("simpleblood.command.cleared"));
                            return 1;
                        })
                                .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("look").executes(ctx -> {
                                    ctx.getSource().sendFeedback(BloodClearing.clearLooking(Minecraft.getInstance()));
                                    return 1;
                                }))
                                .then(RequiredArgumentBuilder.<FabricClientCommandSource, Double>argument("radius",
                                        DoubleArgumentType.doubleArg(BloodClearing.MIN_RADIUS, BloodClearing.MAX_RADIUS)).executes(ctx -> {
                                    ctx.getSource().sendFeedback(BloodClearing.clearAround(Minecraft.getInstance(),
                                            DoubleArgumentType.getDouble(ctx, "radius")));
                                    return 1;
                                })))
                        .then(LiteralArgumentBuilder.<FabricClientCommandSource>literal("reset").executes(ctx -> {
                            com.simpleblood.Guard.reset();
                            ctx.getSource().sendFeedback(Component.translatable("simpleblood.command.reset"));
                            return 1;
                        }))));
    }
}
//?}
