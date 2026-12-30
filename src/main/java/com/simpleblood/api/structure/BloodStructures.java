package com.simpleblood.api.structure;

import com.simpleblood.addon.RagdollSources;
import com.simpleblood.api.Registration;
import com.simpleblood.surface.MovingBodies;

/** Lets blood follow your mod's ragdolls and moving block structures. Client side. */
public final class BloodStructures {

    private BloodStructures() {}

    /** Registers your ragdolls under a name such as your mod id. The same name replaces the old one. */
    public static Registration registerRagdolls(String name, RagdollSource source) {
        RagdollSources.put(name, source);
        return () -> RagdollSources.remove(name, source);
    }

    /** Registers your moving structures under a name such as your mod id. The same name replaces the old one. */
    public static Registration registerMoving(String name, MovingStructures source) {
        MovingBodies.register(name, source);
        return () -> MovingBodies.unregister(name, source);
    }
}
