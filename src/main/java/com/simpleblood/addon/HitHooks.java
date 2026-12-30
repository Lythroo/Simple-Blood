package com.simpleblood.addon;

import com.simpleblood.ClientBloodParticleSpawner;
import com.simpleblood.HitContext;
import com.simpleblood.api.event.BloodEvents;
import com.simpleblood.api.event.DeathEvent;
import com.simpleblood.api.event.HitEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.damagesource.DamageSource;

/** Internal: asks other mods about a hit or death before it bleeds. */
public final class HitHooks {

    private HitHooks() {}

    /** A hit as it goes ahead, with the rules a listener made for it (null for none). */
    public record Blow(HitContext hit, RuleSet rules) {

        /** Runs what makes this hit bleed, with its rules in force. */
        public void play(Runnable code) {
            MobRules.playing(hit.entity, rules, code);
        }
    }

    /** The hit as other mods want it, or null if one cancelled it. */
    public static Blow beforeHit(HitContext hit, DamageSource source) {
        if (!BloodEvents.BEFORE_HIT.wanted()) return new Blow(hit, null);
        HitEvent event = new HitEvent(hit.entity, source, hit.damage, hit.crit, Wounds.wound(hit.style), hit.direction, hit.wound);
        BloodEvents.BEFORE_HIT.post(event);
        return after(event, hit);
    }

    /** The deadly hit as other mods want it, or null if one cancelled the burst. */
    public static Blow beforeDeath(HitContext hit, DamageSource source) {
        if (!BloodEvents.BEFORE_DEATH.wanted()) return new Blow(hit, null);
        DeathEvent event = new DeathEvent(hit.entity, source, hit.damage, hit.crit, Wounds.wound(hit.style), hit.direction, hit.wound);
        BloodEvents.BEFORE_DEATH.post(event);
        return after(event, hit);
    }

    /** Bursts a mob that just died, unless another mod cancels it. */
    public static void die(ClientLevel level, HitContext hit, DamageSource source) {
        Blow blow = beforeDeath(hit, source);
        if (blow == null) return;
        HitContext last = blow.hit();
        blow.play(() -> ClientBloodParticleSpawner.spawnBloodOnDeath(level, last.entity, last));
    }

    private static Blow after(HitEvent event, HitContext hit) {
        if (event.isCancelled()) return null;
        boolean sameWound = event.wound() == Wounds.wound(hit.style);
        boolean same = sameWound && event.damage() == hit.damage && event.direction() == hit.direction && event.point() == hit.wound;
        HitContext changed = same ? hit
                : hit.changed(event.damage(), event.direction(), event.point(), sameWound ? null : Wounds.weapon(event.wound()));
        return new Blow(changed, event.rulesOrNull());
    }
}
