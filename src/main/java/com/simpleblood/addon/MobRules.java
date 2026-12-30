package com.simpleblood.addon;

import com.simpleblood.api.BloodType;
import com.simpleblood.api.Registration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Internal: every rule about mobs' blood that other mods set. Asked in this order: rules for the hit
 * being played, for that mob, for every mob, then JSON files. Null means the player's settings decide.
 */
public final class MobRules {

    private MobRules() {}

    private record Scope(int entityId, RuleSet rules) {}

    private static final Map<String, Registrations<RuleSet>> BY_MOB = new ConcurrentHashMap<>();
    private static final Registrations<RuleSet> FOR_ALL = new Registrations<>();
    private static volatile Map<String, RuleSet> fromFiles = Map.of();
    private static final ThreadLocal<Scope> PLAYING = new ThreadLocal<>();

    public static Registration add(String entityId, RuleSet rules) {
        return BY_MOB.computeIfAbsent(entityId, id -> new Registrations<>()).add(rules);
    }

    public static Registration addForAll(RuleSet rules) {
        return FOR_ALL.add(rules);
    }

    public static void setFromFiles(Map<String, RuleSet> rules) {
        fromFiles = Map.copyOf(rules);
    }

    /** Runs {@code code} with rules that count for this one mob, above all others. */
    public static void playing(LivingEntity entity, RuleSet rules, Runnable code) {
        if (rules == null) {
            code.run();
            return;
        }
        Scope before = PLAYING.get();
        PLAYING.set(new Scope(entity.getId(), rules));
        try {
            code.run();
        } finally {
            if (before == null) PLAYING.remove();
            else PLAYING.set(before);
        }
    }

    public static <T> T find(LivingEntity entity, Rule<T> rule) {
        Scope scope = PLAYING.get();
        if (scope != null && scope.entityId() == entity.getId()) {
            T value = scope.rules().find(rule, entity);
            if (value != null) return value;
        }
        if (BY_MOB.isEmpty() && FOR_ALL.isEmpty() && fromFiles.isEmpty()) return null;

        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        Registrations<RuleSet> own = BY_MOB.get(id);
        T value = own == null ? null : first(own, rule, entity);
        if (value == null) value = first(FOR_ALL, rule, entity);
        if (value != null) return value;
        RuleSet file = fromFiles.get(id);
        return file == null ? null : file.find(rule, entity);
    }

    public static <T> T find(LivingEntity entity, Rule<T> rule, T otherwise) {
        T value = find(entity, rule);
        return value == null ? otherwise : value;
    }

    /** The blood type this mob bleeds, or null for one of the built-in kinds. */
    public static BloodType typeOf(LivingEntity entity) {
        return find(entity, Rule.TYPE);
    }

    private static <T> T first(Registrations<RuleSet> all, Rule<T> rule, LivingEntity entity) {
        for (RuleSet rules : all) {
            T value = rules.find(rule, entity);
            if (value != null) return value;
        }
        return null;
    }
}
