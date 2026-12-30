package com.example.bloodaddon.client.blood;

import com.example.bloodaddon.item.MopItem;
import com.simpleblood.api.BloodCleaning;

/** The mop takes blood off blocks. */
final class MopBlood {

    private MopBlood() {}

    private static final double RADIUS = 1.5;
    private static final int SECONDS_OF_WATER = 60;

    static void register() {
        MopItem.cleaner = (level, at) -> BloodCleaning.wash(level, at, RADIUS, SECONDS_OF_WATER);
    }
}
