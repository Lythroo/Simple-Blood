package com.simpleblood.screen;

import com.simpleblood.Guard;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.gui.Gfx;
import net.minecraft.client.Minecraft;

/** Draws the splats of {@link ScreenBlood} as square pixels, under the hotbar and hearts where the loader allows it. */
public final class ScreenBloodRenderer {

    private ScreenBloodRenderer() {}

    private static final float PIXELS_DOWN_SCREEN = 110f;
    private static final float RIM_SHADE = 0.72f;

    //? if <26.1 {
    /*public static void draw(net.minecraft.client.gui.GuiGraphics graphics) {
    *///?} else {
    public static void draw(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
    //?}
        if (ScreenBlood.splats().isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (!ScreenBlood.firstPerson(mc)) return;
        Guard.run(Guard.Part.OVERLAY, "drawing blood on your screen", () -> drawAll(new Gfx(graphics, mc.font)));
    }

    private static void drawAll(Gfx g) {
        float opacity = SimpleBloodClient.getConfig().screenBlood.opacity / 100f;
        for (ScreenSplat splat : ScreenBlood.splats()) drawSplat(g, splat, opacity);
    }

    private static void drawSplat(Gfx g, ScreenSplat splat, float opacity) {
        int alpha = Math.round(255 * opacity * splat.opacity());
        if (alpha <= 0) return;
        int pixel = Math.max(1, Math.round(g.height() / PIXELS_DOWN_SCREEN * splat.scale));
        int left = Math.round(splat.x * g.width()) - SplatShape.SIZE * pixel / 2;
        int top = Math.round(splat.y * g.height()) - SplatShape.SIZE * pixel / 2;
        int middle = Gfx.argb(alpha, splat.rgb), rim = Gfx.argb(alpha, Gfx.scale(splat.rgb, RIM_SHADE));
        for (SplatShape.Run run : splat.shape.runs) {
            g.fill(left + run.from() * pixel, top + run.row() * pixel, left + run.to() * pixel, top + (run.row() + 1) * pixel,
                    run.rim() ? rim : middle);
        }
        for (SplatShape.Drip drip : splat.shape.drips) {
            int x = left + drip.column() * pixel, y = top + drip.row() * pixel;
            g.fill(x, y, x + pixel, y + splat.dripLength(drip) * pixel, rim);
        }
    }
}
