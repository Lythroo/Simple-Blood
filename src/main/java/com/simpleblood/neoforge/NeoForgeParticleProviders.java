//? if neoforge && >1.20.1 && <26.4 {
/*package com.simpleblood.neoforge;

import com.simpleblood.BloodKind;
import com.simpleblood.BloodParticles;
import com.simpleblood.particle.ArmorSparkParticle;
import com.simpleblood.particle.BloodDropParticle;
import com.simpleblood.particle.BloodFogParticle;
import com.simpleblood.particle.BloodMistParticle;
import com.simpleblood.particle.BloodParticle;
import com.simpleblood.particle.BloodSprayParticle;
import com.simpleblood.particle.BloodStreakParticle;
import com.simpleblood.particle.DebrisPieceParticle;
import com.simpleblood.particle.EmberParticle;
import com.simpleblood.particle.PuffParticle;
import com.simpleblood.particle.SparkParticle;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/^* Ties each of the mod's particle types to its sprites and factory. ^/
final class NeoForgeParticleProviders {
    private NeoForgeParticleProviders() {}

    static void register(IEventBus modBus) {
        modBus.addListener(NeoForgeParticleProviders::onRegisterParticleProviders);
    }

    private static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        // Bind the direct SimpleParticleType handles now that the registry is frozen.
        BloodParticles.bind();
        event.registerSpriteSet(BloodParticles.BLOOD_DRIP, BloodParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BLOOD_SPLASH, sprites -> new BloodParticle.Factory(sprites, true));
        event.registerSpriteSet(BloodParticles.BLOOD_DROP, BloodDropParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BLOOD_STREAK, BloodStreakParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BLOOD_SPRAY, BloodSprayParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BLOOD_FOG, BloodFogParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BONE_CHIP, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.BONE));
        event.registerSpriteSet(BloodParticles.METAL_FLAKE, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.METAL));
        event.registerSpriteSet(BloodParticles.WOOD_SPLINTER, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.WOOD));
        event.registerSpriteSet(BloodParticles.GIBLET, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.LIQUID));
        event.registerSpriteSet(BloodParticles.BONE_DUST, sprites -> new PuffParticle.Factory(sprites, false));
        event.registerSpriteSet(BloodParticles.WIND_PUFF, sprites -> new PuffParticle.Factory(sprites, true));
        event.registerSpriteSet(BloodParticles.SPIRIT_SPARK, SparkParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.EMBER, EmberParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.ARMOR_SPARK, ArmorSparkParticle.Factory::new);
        event.registerSpriteSet(BloodParticles.BLOOD_MIST, BloodMistParticle.Factory::new);
    }
}
*///?}

//? if neoforge && >=26.4 {
/*package com.simpleblood.neoforge;

import com.simpleblood.BloodKind;
import com.simpleblood.BloodParticles;
import com.simpleblood.SimpleBlood;
import com.simpleblood.particle.ArmorSparkParticle;
import com.simpleblood.particle.BloodDropParticle;
import com.simpleblood.particle.BloodFogParticle;
import com.simpleblood.particle.BloodMistParticle;
import com.simpleblood.particle.BloodParticle;
import com.simpleblood.particle.BloodSprayParticle;
import com.simpleblood.particle.BloodStreakParticle;
import com.simpleblood.particle.DebrisPieceParticle;
import com.simpleblood.particle.EmberParticle;
import com.simpleblood.particle.PuffParticle;
import com.simpleblood.particle.SparkParticle;
import net.minecraft.client.core.registries.ClientRegistries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

/^*
 * Ties each of the mod's particle types to its sprites and factory. 26.4 keeps particle
 * providers in a client registry of their own, filled through a deferred register (the
 * RegisterParticleProvidersEvent is gone).
 ^/
final class NeoForgeParticleProviders {
    private NeoForgeParticleProviders() {}

    static void register(IEventBus modBus) {
        DependentDeferredRegister.ParticleProviders providers = DependentDeferredRegister.createParticleProviders(SimpleBlood.MOD_ID);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_DRIP_H, BloodParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_SPLASH_H, sprites -> new BloodParticle.Factory(sprites, true));
        providers.registerSpriteRegistration(BloodParticles.BLOOD_DROP_H, BloodDropParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_STREAK_H, BloodStreakParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_SPRAY_H, BloodSprayParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_FOG_H, BloodFogParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BONE_CHIP_H, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.BONE));
        providers.registerSpriteRegistration(BloodParticles.METAL_FLAKE_H, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.METAL));
        providers.registerSpriteRegistration(BloodParticles.WOOD_SPLINTER_H, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.WOOD));
        providers.registerSpriteRegistration(BloodParticles.GIBLET_H, sprites -> new DebrisPieceParticle.Factory(sprites, BloodKind.LIQUID));
        providers.registerSpriteRegistration(BloodParticles.BONE_DUST_H, sprites -> new PuffParticle.Factory(sprites, false));
        providers.registerSpriteRegistration(BloodParticles.WIND_PUFF_H, sprites -> new PuffParticle.Factory(sprites, true));
        providers.registerSpriteRegistration(BloodParticles.SPIRIT_SPARK_H, SparkParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.EMBER_H, EmberParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.ARMOR_SPARK_H, ArmorSparkParticle.Factory::new);
        providers.registerSpriteRegistration(BloodParticles.BLOOD_MIST_H, BloodMistParticle.Factory::new);
        providers.register(modBus);
        // Client registries fill after the common ones: the particle types exist by then.
        modBus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(ClientRegistries.PARTICLE_PROVIDER)) BloodParticles.bind();
        });
    }
}
*///?}
