package com.simpleblood.api.event;

import com.simpleblood.BloodColor;

/** An event about blood that already has a colour. */
public abstract class ColoredEvent extends CancellableEvent {

    private int color;

    ColoredEvent(int color) {
        this.color = color;
    }

    /** The colour, as {@code 0xRRGGBB}. */
    public final int color() {
        return color & 0xFFFFFF;
    }

    public final void setColor(int rgb) {
        color = (color & BloodColor.GLOW_BIT) | (rgb & 0xFFFFFF);
    }

    public final boolean glows() {
        return (color & BloodColor.GLOW_BIT) != 0;
    }

    public final void setGlows(boolean glows) {
        color = glows ? color | BloodColor.GLOW_BIT : color & 0xFFFFFF;
    }

    /** Internal: the colour with its glow. */
    public final int packedColor() {
        return color;
    }
}
