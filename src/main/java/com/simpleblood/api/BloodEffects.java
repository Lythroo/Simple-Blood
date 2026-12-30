package com.simpleblood.api;

import com.simpleblood.ArmorSparks;
import com.simpleblood.Blasts;
import com.simpleblood.ClientBloodBurstTask;
import com.simpleblood.ClientBloodParticleSpawner;
import com.simpleblood.CreeperBlast;
import com.simpleblood.HitContext;
import com.simpleblood.SimpleBlood;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.addon.Wounds;
import com.simpleblood.mob.MobBlood;
import com.simpleblood.screen.ScreenBlood;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Makes blood whenever you want: on a mob, or anywhere in the world with {@link #at}.
 *
 * <p>Client side: only the player whose game runs the call sees it. With a server level nothing
 * happens. Call it from any thread. Off the render thread the work is done a moment later.
 */
public final class BloodEffects {

    private BloodEffects() {}

    /** Blood at a place, with no mob needed. */
    public static BloodEffect at(Level level, Vec3 pos) {
        return new BloodEffect(level, pos);
    }

    // On a mob

    /** Makes it bleed as if it was hit for {@code damage}. It isn't hurt. Returns whether it can bleed. */
    public static boolean hit(LivingEntity entity, float damage) {
        return hit(entity, damage, Wound.FIST, null);
    }

    /** The same, with the shape of the wound and where the hit was going. {@code direction} can be null. */
    public static boolean hit(LivingEntity entity, float damage, Wound wound, Vec3 direction) {
        if (damage <= 0 || !canBleed(entity) || entity.isDeadOrDying()) return false;
        ClientCalls.play(entity.level(), "BloodEffects.hit", client -> {
            HitContext plain = HitContext.of(entity, damage, null, false, entity.getHealth() + damage);
            Vec3 ahead = direction == null || direction.lengthSqr() < 1.0e-8 ? null : direction.normalize();
            HitContext hit = ahead == null && wound == Wound.FIST ? plain : plain.changed(damage, ahead, null, Wounds.weapon(wound));
            SimpleBloodClient.addBurstTask(new ClientBloodBurstTask(client, entity, hit));
        });
        return true;
    }

    /** Makes it burst as if it died. Returns whether it can bleed. */
    public static boolean death(LivingEntity entity) {
        if (!canBleed(entity)) return false;
        ClientCalls.play(entity.level(), "BloodEffects.death", client -> ClientBloodParticleSpawner.spawnBloodOnDeath(client, entity));
        return true;
    }

    /** A pool of its blood spreads under it. */
    public static void pool(LivingEntity entity) {
        ClientCalls.play(entity.level(), "BloodEffects.pool", client -> MobBlood.poolNow(entity));
    }

    /**
     * Blood lands on its body and stays there. {@code at} is a place on or near the body,
     * {@code direction} where the blood was going (null for down).
     */
    public static void stainBody(LivingEntity entity, Vec3 at, Vec3 direction, int rgb) {
        Vec3 ahead = direction == null || direction.lengthSqr() < 1.0e-8 ? new Vec3(0, -1, 0) : direction.normalize();
        int color = (rgb & 0xFFFFFF) == 0 ? 0x010101 : rgb & 0xFFFFFF;
        ClientCalls.play(entity.level(), "BloodEffects.stainBody", client -> MobBlood.landed(entity, at, ahead, color, 1.2f));
    }

    // In the world

    /**
     * Paints {@code pixels} of blood on the first block between two points. A drop leaves 1 to 3, a
     * splash 3 to 6. Returns whether it met a block that takes blood, or false off the render thread.
     */
    public static boolean paint(Level level, Vec3 from, Vec3 to, int rgb, int pixels) {
        return ClientCalls.count(level, "BloodEffects.paint", client -> {
            BloodSurfaces.Hit hit = BloodSurfaces.trace(client, from, to);
            boolean painted = hit != null && BloodSurfaces.deposit(client, hit, rgb & 0xFFFFFF, pixels, to.subtract(from)) != BloodSurfaces.NOTHING;
            return painted ? 1 : 0;
        }) > 0;
    }

    /** Sparks struck off metal, with a clank. {@code towards} is where they fly (null for up). */
    public static void sparks(Level level, Vec3 at, Vec3 towards) {
        ClientCalls.play(level, "BloodEffects.sparks", client -> ArmorSparks.strike(client, at, towards, false));
    }

    /**
     * Tells Simple Blood of an explosion that the client doesn't hear of by itself. Mobs it hurts in the
     * next few ticks throw their blood away from it. TNT has a radius of 4, a creeper 3.
     *
     * <p>Not needed for {@code Level.explode} on the server. Call it before the mobs' health drops.
     */
    public static void explosion(Level level, Vec3 centre, float radius) {
        if (!(radius > 0)) return;
        ClientCalls.play(level, "BloodEffects.explosion", client -> {
            Blasts.heard(client, centre, radius);
            CreeperBlast.heard(client, centre, radius);
        });
    }

    /**
     * Splats on this player's own view. Nothing if they switched blood on the screen off, or aren't in
     * first person.
     */
    public static void screen(Level level, int rgb, int splats) {
        ClientCalls.play(level, "BloodEffects.screen", client -> ScreenBlood.splat(rgb & 0xFFFFFF, splats));
    }

    private static boolean canBleed(LivingEntity entity) {
        return entity != null && entity.level() instanceof ClientLevel
                && SimpleBloodClient.getConfig().globalEnabled() && SimpleBlood.shouldEntityBleed(entity);
    }
}
