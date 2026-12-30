package com.simpleblood.screen;

import java.util.Random;

/** One splat on the screen: where it sits (0 to 1 across and down), its colour and how far it has dried. Plain Java. */
public final class ScreenSplat {

    private static final float FADE_FROM = 0.55f;
    private static final float DRIP_UNTIL = 0.5f;
    private static final float CLEAR_HALF_WIDTH = 0.2f, CLEAR_HALF_HEIGHT = 0.24f;

    public final SplatShape shape;
    public final float x, y;
    public final float scale;
    public final int rgb;
    private final int lifetime;
    private int age;

    private ScreenSplat(SplatShape shape, float x, float y, float scale, int rgb, int lifetime) {
        this.shape = shape;
        this.x = x;
        this.y = y;
        this.scale = scale;
        this.rgb = rgb;
        this.lifetime = Math.max(1, lifetime);
    }

    /** A splat anywhere but around the crosshair, so aiming stays possible. */
    public static ScreenSplat random(Random rng, float scale, int rgb, int lifetime) {
        float x, y;
        do {
            x = rng.nextFloat();
            y = rng.nextFloat();
        } while (coversCrosshair(x, y));
        return new ScreenSplat(SplatShape.of(rng.nextLong()), x, y, scale, rgb, lifetime);
    }

    static boolean coversCrosshair(float x, float y) {
        return Math.abs(x - 0.5f) < CLEAR_HALF_WIDTH && Math.abs(y - 0.5f) < CLEAR_HALF_HEIGHT;
    }

    /** Ages the splat, returns whether it is still there. */
    public boolean age(int ticks) {
        age += ticks;
        return age < lifetime;
    }

    public float opacity() {
        float t = age / (float) lifetime;
        return t <= FADE_FROM ? 1f : Math.max(0f, 1f - (t - FADE_FROM) / (1f - FADE_FROM));
    }

    public int dripLength(SplatShape.Drip drip) {
        float t = Math.min(1f, age / (lifetime * DRIP_UNTIL));
        return Math.round(drip.length() * (1f - (1f - t) * (1f - t)));
    }
}
