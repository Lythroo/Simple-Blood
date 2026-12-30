package com.example.bloodaddon.client;

import com.example.bloodaddon.client.blood.BloodSupport;
import com.example.bloodaddon.mob.ModMobs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.ZombieRenderer;

public final class BloodAddonClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModMobs.ACID_KING, ZombieRenderer::new);

        // Everything that uses Simple Blood stays behind this check, in classes of its own.
        // So the mod also runs without Simple Blood.
        if (FabricLoader.getInstance().isModLoaded("simpleblood")) BloodSupport.register();
    }
}
