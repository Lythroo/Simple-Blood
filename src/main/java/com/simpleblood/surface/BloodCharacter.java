package com.simpleblood.surface;

import com.simpleblood.api.BloodType;

/** How blood behaves once it is on a block: how long it stays and how far it runs. */
record BloodCharacter(BloodType type, float lasts, float flow) {

    static final BloodCharacter NORMAL = new BloodCharacter(null, 1f, 1f);

    private static final int LONGEST_TICKS = 1 << 28;

    static BloodCharacter of(BloodType type) {
        return type == null ? NORMAL : new BloodCharacter(type, type.lasts(), type.flow());
    }

    int lasting(int ticks) {
        return lasts == 1f ? ticks : Math.max(1, (int) Math.min(LONGEST_TICKS, ticks * (double) lasts));
    }

    /** How deep a puddle has to be before it spreads: thick blood piles up first. */
    int spreadsFrom(int normalDepth) {
        return flow == 1f ? normalDepth : Math.max(2, Math.round(normalDepth / Math.max(0.01f, flow)));
    }

    int reach(int pixels) {
        return Math.round(pixels * flow);
    }

    boolean staysPut() {
        return flow <= 0f;
    }
}
