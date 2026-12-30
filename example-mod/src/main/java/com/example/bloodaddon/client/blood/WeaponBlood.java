package com.example.bloodaddon.client.blood;

import com.example.bloodaddon.item.ModItems;
import com.simpleblood.api.BloodWeapons;
import com.simpleblood.api.Wound;
import com.simpleblood.api.event.BloodEvents;
import com.simpleblood.api.event.HitEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The war fan cuts like a blade, and its critical hits throw the blood straight up. */
final class WeaponBlood {

    private WeaponBlood() {}

    private static final Vec3 UP = new Vec3(0, 1, 0);

    static void register() {
        BloodWeapons.wound(ModItems.WAR_FAN, Wound.BLADE);
        BloodWeapons.hard(ModItems.WAR_FAN, 0xD8D8D8);

        BloodEvents.BEFORE_HIT.register(hit -> {
            if (hit.critical() && heldFan(hit)) hit.setDirection(UP);
        });
    }

    private static boolean heldFan(HitEvent hit) {
        return hit.source() != null && hit.source().getEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().is(ModItems.WAR_FAN);
    }
}
