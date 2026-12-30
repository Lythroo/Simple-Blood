package com.simpleblood;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class SimpleBloodClient {

    private static final List<ClientBloodBurstTask> activeBursts = new ArrayList<>();
    private static SimpleBloodConfig config;
    private static net.minecraft.client.multiplayer.ClientLevel lastLevel;

    private SimpleBloodClient() {}

    public static void load() {
        config = SimpleBloodConfig.load();
        SimpleBlood.LOGGER.info("Simple Blood config loaded - mod enabled: {}", config.globalEnabled());
    }

    public static SimpleBloodConfig getConfig() {
        SimpleBloodConfig preview = Capture.config();
        if (preview != null) return preview;
        SimpleBloodConfig cfg = config;
        if (cfg == null) {
            cfg = SimpleBloodConfig.defaults();
            config = cfg;
        }
        return cfg;
    }

    public static void setConfig(SimpleBloodConfig cfg) {
        config = cfg == null ? SimpleBloodConfig.defaults() : cfg;
    }

    public static void addBurstTask(ClientBloodBurstTask task) {
        if (task == null) return;
        RenderThread.run(() -> activeBursts.add(task));
    }

    public static void clientTick(Minecraft client) {
        Guard.tick(client);
        Guard.run(Guard.Part.HITS, "hits waiting for their damage event", PendingHits::flush);
        Guard.run(Guard.Part.HITS, "damage events waiting for their health", PendingHits::settleEvents);
        Guard.run(Guard.Part.PARTICLES, "putting back blood AsyncParticles dropped", () -> com.simpleblood.compat.AsyncParticlesTicks.tick(client));
        Guard.run(Guard.Part.OTHER, "the Blood button or /simpleblood", () -> com.simpleblood.gui.ConfigAccess.tick(client));
        Guard.run(Guard.Part.OTHER, "reading your blood colour from your skin", SkinColours::tickOwn);
        Guard.run(Guard.Part.OTHER, "telling of mods with known issues", () -> com.simpleblood.compat.KnownIssues.tick(client));
        Guard.run(Guard.Part.API, "reading other mods' JSON files", () -> com.simpleblood.addon.data.AddonFiles.tick(client));
        if (config != null) {
            if (Guard.ok(Guard.Part.SURFACES)) {
                Guard.run(Guard.Part.SURFACES, "blood on blocks moving and drying", () -> com.simpleblood.surface.BloodSurfaces.tick(client));
            } else if (com.simpleblood.surface.BloodSurfaces.tileCount() > 0) {
                Guard.run(Guard.Part.OTHER, "letting go of blood on blocks", com.simpleblood.surface.BloodSurfaces::unloadAll);
            }
        }
        if (config != null) {
            Guard.run(Guard.Part.MOBS, "blood on mobs drying", () -> com.simpleblood.mob.MobBlood.tick(client));
            Guard.run(Guard.Part.SURFACES, "water washing blood away", () -> Washing.tick(client));
        }
        if (client.level != lastLevel) {
            lastLevel = client.level;
            com.simpleblood.particle.BloodParticle.resetBudget();
            com.simpleblood.particle.DebrisPieceParticle.forgetLying();
            WeaponKinds.forget();
            com.simpleblood.addon.BlockRules.levelChanged();
            activeBursts.clear();
            PendingHits.clear();
            com.simpleblood.screen.ScreenBlood.clear();
            if (client.level != null) Guard.reset();
            if (client.level != null && config != null) Guard.run(Guard.Part.OTHER, "matching the mob table to this game", () -> MobTable.sync(config));
        }
        //? if 1.20.1 {
        /*if (config == null || client.level == null || client.isPaused()) {
        *///?} else {
        if (config == null || client.level == null || client.isPaused()
                || !client.level.tickRateManager().runsNormally()) {
        //?}
            return;
        }
        Guard.run(Guard.Part.PARTICLES, "counting blood particles", com.simpleblood.particle.ParticleCensus::tick);
        Guard.run(Guard.Part.OVERLAY, "blood on your screen drying", () -> com.simpleblood.screen.ScreenBlood.tick(client));
        Guard.run(Guard.Part.SURFACES, "footprints", () -> com.simpleblood.surface.Footprints.tick(client));
        Guard.run(Guard.Part.HITS, "an exploded creeper's blood", () -> CreeperBlast.tick(client.level));
        Guard.run(Guard.Part.HITS, "finding PixelGore corpses", () -> com.simpleblood.compat.PixelGore.tick(client.level));
        Guard.run(Guard.Part.HITS, "reading ragdoll bodies", () -> com.simpleblood.compat.RagdollBodyReader.tick(client.level));
        Guard.run(Guard.Part.HITS, "Physics Mod ragdolls bleeding", () -> com.simpleblood.compat.PhysicsModRagdolls.tick(client.level));
        Guard.run(Guard.Part.HITS, "shot mobs' wounds pumping", () -> com.simpleblood.mob.BulletWounds.tick(client.level));

        Iterator<ClientBloodBurstTask> it = activeBursts.iterator();
        while (it.hasNext()) {
            ClientBloodBurstTask task = it.next();
            if (!Guard.call(Guard.Part.HITS, "a hit burst playing", task::tick, false)) {
                it.remove();
            }
        }

        if (config.globalEnabled() && config.lowHealthEnabled()) {
            Guard.run(Guard.Part.HITS, "low health dripping", () -> dripLowHealth(client));
        }
        Guard.run(Guard.Part.HITS, "coughing up blood", () -> Coughing.tick(client));
    }

    private static void dripLowHealth(Minecraft client) {
        float threshold = config.lowHealthThreshold();
        long dripWindow = config.dripWindowMs();
        long nowMs = System.currentTimeMillis();
        for (Entity e : client.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity entity)) continue;
            if (entity.getHealth() > entity.getMaxHealth() * threshold) continue;
            Tally.count("wound.low");
            if (!(entity instanceof BloodEntityAccess access)
                    || nowMs - access.simpleblood$getLastDamageTime() > dripWindow) {
                continue;
            }

            if (entity instanceof Player player) {
                if (!config.playerBleed()) continue;
                if (player.isCreative() || player.isSpectator()) continue;
            }

            if (SimpleBlood.isEnvironmentalNoBleed(entity)) {
                continue;
            }

            if (SimpleBlood.shouldEntityDripAtLowHealth(entity)) {
                ClientBloodParticleSpawner.spawnBloodForLowHealth(client.level, entity, config);
            }
        }
    }
}
