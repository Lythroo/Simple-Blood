package com.example.bloodaddon.client.blood;

import com.example.bloodaddon.mob.AcidKing;
import com.simpleblood.BloodKind;
import com.simpleblood.api.BloodEffects;
import com.simpleblood.api.BloodType;
import com.simpleblood.api.BloodTypes;
import com.simpleblood.api.MobBlood;
import com.simpleblood.api.event.BloodEvents;
import com.simpleblood.api.event.DeathEvent;
import net.minecraft.world.phys.Vec3;

/** The Acid King bleeds acid. When he is angry it glows, and he bursts into a pool of it when he dies. */
final class BossBlood {

    private BossBlood() {}

    private static final BloodType ACID = BloodTypes.register("bloodaddon:acid",
            BloodType.of(BloodKind.LIQUID).color(0x8CFF32).lasts(0.5f).flow(1.5f));

    static void register() {
        MobBlood.register("bloodaddon:acid_king", MobBlood.rules()
                .type(ACID)
                .when(mob -> mob instanceof AcidKing king && king.isAngry(),
                        angry -> angry.color(0xD8FF3C).glows(true).hitAmount(1.5f)));

        BloodEvents.BEFORE_DEATH.register(death -> {
            if (death.entity() instanceof AcidKing) burst(death);
        });
    }

    /** On top of his normal death. */
    private static void burst(DeathEvent death) {
        Vec3 chest = death.entity().position().add(0, 1.5, 0);
        BloodEffects.at(death.entity().level(), chest).bloodOf(death.entity()).amount(3).speed(1.5f).burst();
        BloodEffects.at(death.entity().level(), chest).bloodOf(death.entity()).amount(4).pool();
    }
}
