package com.example.bloodaddon.client.blood;

/** All of this mod's support for Simple Blood. Only loaded when Simple Blood is installed. */
public final class BloodSupport {

    private BloodSupport() {}

    public static void register() {
        MopBlood.register();
        BossBlood.register();
        WeaponBlood.register();
    }
}
