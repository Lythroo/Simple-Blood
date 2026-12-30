//? if neoforge && 1.20.1 {
/*package com.simpleblood.neoforge;

import com.simpleblood.screen.ScreenBloodRenderer;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.IEventBus;

final class NeoForgeScreenBloodHook {
    private NeoForgeScreenBloodHook() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerBelowAll("screen_blood",
                (gui, graphics, partialTick, width, height) -> ScreenBloodRenderer.draw(graphics)));
    }
}
*///?}

//? if neoforge && >1.20.1 && <26.4 {
/*package com.simpleblood.neoforge;

import com.simpleblood.Ids;
import com.simpleblood.screen.ScreenBloodRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

final class NeoForgeScreenBloodHook {
    private NeoForgeScreenBloodHook() {}

    static void register(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelowAll(Ids.mod("screen_blood"),
                (graphics, delta) -> ScreenBloodRenderer.draw(graphics)));
    }
}
*///?}

//? if neoforge && >=26.4 {
/*package com.simpleblood.neoforge;

import com.simpleblood.Ids;
import com.simpleblood.screen.ScreenBloodRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

final class NeoForgeScreenBloodHook {
    private NeoForgeScreenBloodHook() {}

    static void register(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelowAll(Ids.mod("screen_blood"), ScreenBloodRenderer::draw));
    }
}
*///?}
