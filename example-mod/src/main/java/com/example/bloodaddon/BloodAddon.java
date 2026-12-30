package com.example.bloodaddon;

import com.example.bloodaddon.item.ModItems;
import com.example.bloodaddon.mob.ModMobs;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

/** Runs on the client and the server, so nothing here touches Simple Blood. */
public final class BloodAddon implements ModInitializer {

    public static final String ID = "bloodaddon";

    @Override
    public void onInitialize() {
        ModItems.register();
        ModMobs.register();
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ID, path);
    }
}
