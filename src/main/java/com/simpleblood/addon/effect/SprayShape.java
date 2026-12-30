package com.simpleblood.addon.effect;

import com.simpleblood.api.Wound;

/** Internal: how wide and how fast a wound throws blood. The widths are shares of the speed. */
record SprayShape(double sideways, double upAndDown, double speed, float size, double count) {

    static SprayShape of(Wound wound) {
        return switch (wound) {
            case BLADE -> new SprayShape(0.75, 0.12, 0.40, 1f, 1);
            case AXE -> new SprayShape(0.40, 0.35, 0.36, 1.35f, 0.75);
            case MACE -> new SprayShape(1.00, 0.10, 0.46, 1f, 1.2);
            case ARROW -> new SprayShape(0.10, 0.10, 0.56, 1f, 0.8);
            case SPEAR -> new SprayShape(0.15, 0.20, 0.42, 1.2f, 1);
            case FIST, EXPLOSION, FALL -> new SprayShape(0.35, 0.30, 0.38, 1f, 1);
        };
    }
}
