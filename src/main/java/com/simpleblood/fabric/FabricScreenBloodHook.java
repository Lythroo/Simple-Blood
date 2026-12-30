//? if fabric && <=1.21.1 {
/*package com.simpleblood.fabric;

import com.simpleblood.screen.ScreenBloodRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

final class FabricScreenBloodHook {
    private FabricScreenBloodHook() {}

    static void register() {
        HudRenderCallback.EVENT.register((graphics, delta) -> ScreenBloodRenderer.draw(graphics));
    }
}
*///?}

//? if fabric && >=1.21.11 {
package com.simpleblood.fabric;

import com.simpleblood.Ids;
import com.simpleblood.screen.ScreenBloodRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;

final class FabricScreenBloodHook {
    private FabricScreenBloodHook() {}

    static void register() {
        //? if <26.4 {
        HudElementRegistry.addFirst(Ids.mod("screen_blood"), (graphics, delta) -> ScreenBloodRenderer.draw(graphics));
        //?} else {
        /*HudElementRegistry.addFirst(Ids.mod("screen_blood"), ScreenBloodRenderer::draw);
        *///?}
    }
}
//?}
