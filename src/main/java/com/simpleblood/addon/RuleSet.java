package com.simpleblood.addon;

import com.simpleblood.api.BloodType;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/** Internal: the answers another mod gave for a mob, and those that only count while a condition holds. */
public abstract class RuleSet {

    private record Conditional(Predicate<LivingEntity> condition, RuleSet rules) {}

    private final Map<Rule<?>, Object> answers = new ConcurrentHashMap<>();
    private final List<Conditional> conditionals = new CopyOnWriteArrayList<>();

    protected final <T> void answer(Rule<T> rule, T value) {
        if (value == null) answers.remove(rule);
        else answers.put(rule, value);
    }

    protected final void answerWhile(Predicate<LivingEntity> condition, RuleSet rules) {
        conditionals.add(0, new Conditional(condition, rules));
    }

    /** The answer for this mob right now, or null if this mod left it open. The condition added last wins. */
    public final <T> T find(Rule<T> rule, LivingEntity entity) {
        for (Conditional c : conditionals) {
            if (!AddonCode.call(c.condition, "a condition for blood", () -> c.condition.test(entity), false)) continue;
            T value = c.rules.find(rule, entity);
            if (value != null) return value;
        }
        return own(rule);
    }

    /** The answer without any condition, or null. */
    @SuppressWarnings("unchecked")
    public final <T> T own(Rule<T> rule) {
        T value = (T) answers.get(rule);
        if (value != null || rule.fromType == null) return value;
        BloodType type = (BloodType) answers.get(Rule.TYPE);
        return type == null ? null : rule.fromType.apply(type);
    }
}
