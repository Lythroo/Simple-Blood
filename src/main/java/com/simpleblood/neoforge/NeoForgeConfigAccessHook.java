//? if neoforge && >1.20.1 {
/*package com.simpleblood.neoforge;

import com.simpleblood.gui.ConfigAccess;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

final class NeoForgeConfigAccessHook {
    private NeoForgeConfigAccessHook() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> ConfigAccess.screenInitialised(e.getScreen()));
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(
                Commands.literal("simpleblood")
                        .executes(ctx -> { ConfigAccess.requestOpen(); return 1; })
                        .then(Commands.literal("clear").executes(ctx -> {
                            com.simpleblood.Guard.run(com.simpleblood.Guard.Part.OTHER, "clearing blood on blocks", BloodSurfaces::clear);
                            ctx.getSource().sendSuccess(() -> Component.translatable("simpleblood.command.cleared"), false);
                            return 1;
                        })
                                .then(Commands.literal("look").executes(ctx -> {
                                    Component said = com.simpleblood.BloodClearing.clearLooking(net.minecraft.client.Minecraft.getInstance());
                                    ctx.getSource().sendSuccess(() -> said, false);
                                    return 1;
                                }))
                                .then(Commands.argument("radius", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(
                                        com.simpleblood.BloodClearing.MIN_RADIUS, com.simpleblood.BloodClearing.MAX_RADIUS)).executes(ctx -> {
                                    Component said = com.simpleblood.BloodClearing.clearAround(net.minecraft.client.Minecraft.getInstance(),
                                            com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "radius"));
                                    ctx.getSource().sendSuccess(() -> said, false);
                                    return 1;
                                })))
                        .then(Commands.literal("reset").executes(ctx -> {
                            com.simpleblood.Guard.reset();
                            ctx.getSource().sendSuccess(() -> Component.translatable("simpleblood.command.reset"), false);
                            return 1;
                        }))));
    }
}
*///?}

//? if neoforge && 1.20.1 {
/*package com.simpleblood.neoforge;

import com.simpleblood.gui.ConfigAccess;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;

final class NeoForgeConfigAccessHook {
    private NeoForgeConfigAccessHook() {}

    static void register() {
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> ConfigAccess.screenInitialised(e.getScreen()));
        MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(
                Commands.literal("simpleblood")
                        .executes(ctx -> { ConfigAccess.requestOpen(); return 1; })
                        .then(Commands.literal("clear").executes(ctx -> {
                            com.simpleblood.Guard.run(com.simpleblood.Guard.Part.OTHER, "clearing blood on blocks", BloodSurfaces::clear);
                            ctx.getSource().sendSuccess(() -> Component.translatable("simpleblood.command.cleared"), false);
                            return 1;
                        })
                                .then(Commands.literal("look").executes(ctx -> {
                                    Component said = com.simpleblood.BloodClearing.clearLooking(net.minecraft.client.Minecraft.getInstance());
                                    ctx.getSource().sendSuccess(() -> said, false);
                                    return 1;
                                }))
                                .then(Commands.argument("radius", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(
                                        com.simpleblood.BloodClearing.MIN_RADIUS, com.simpleblood.BloodClearing.MAX_RADIUS)).executes(ctx -> {
                                    Component said = com.simpleblood.BloodClearing.clearAround(net.minecraft.client.Minecraft.getInstance(),
                                            com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "radius"));
                                    ctx.getSource().sendSuccess(() -> said, false);
                                    return 1;
                                })))
                        .then(Commands.literal("reset").executes(ctx -> {
                            com.simpleblood.Guard.reset();
                            ctx.getSource().sendSuccess(() -> Component.translatable("simpleblood.command.reset"), false);
                            return 1;
                        }))));
    }
}
*///?}
