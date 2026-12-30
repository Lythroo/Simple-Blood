package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.simpleblood.BloodKind;
import com.simpleblood.api.BloodRules;
import com.simpleblood.api.BloodType;
import com.simpleblood.api.MobBlood;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Internal: an entry of {@code mobs.json}. The settings are the ones of {@link BloodRules}, with underscores. */
final class MobRulesJson {

    private MobRulesJson() {}

    static BloodRules read(JsonElement json, Function<String, BloodType> types, Notes notes) {
        BloodRules rules = MobBlood.rules();
        fill(rules, new JsonFields(json), types, notes);
        return rules;
    }

    private static void fill(BloodRules rules, JsonFields fields, Function<String, BloodType> types, Notes notes) {
        fields.text("type", name -> {
            BloodType type = types.apply(name);
            if (type == null) throw new IllegalArgumentException("there is no blood type \"" + name + "\"");
            rules.type(type);
        });
        fields.choice("kind", BloodKind.class, rules::kind);
        fields.color("color", rgb -> rules.color((int) rgb));
        fields.flag("glows", rules::glows);

        fields.flag("bleeds", rules::bleeds);
        fields.flag("bleeds_without_air", rules::bleedsWithoutAir);
        fields.flag("drips", rules::drips);
        fields.flag("coughs", rules::coughs);

        fields.flag("stains", rules::stains);
        fields.flag("pool", rules::pool);
        fields.flag("footprints", rules::footprints);
        fields.flag("blood_on_body", rules::bloodOnBody);
        fields.flag("metal_body", rules::metalBody);
        fields.flag("giblets", rules::giblets);
        fields.color("giblet_color", rules::gibletColor);
        fields.flag("clouds_water", rules::cloudsWater);
        fields.flag("gone_in_water", rules::goneInWater);

        fields.number("drop_size", rules::dropSize);
        fields.number("hit_amount", rules::hitAmount);
        fields.number("drip_amount", rules::dripAmount);
        fields.number("throw_speed", rules::throwSpeed);
        fields.number("throw_up", rules::throwUp);
        fields.text("sound", id -> rules.sound(BloodTypeJson.sound(id)));
        fields.flag("sound_on", rules::soundOn);

        fields.list("when", all -> all.forEach(one -> addCondition(rules, new JsonFields(one), types, notes)));
        notes.unknown(fields);
    }

    /** The conditions stand beside the settings they switch on. All of them have to hold. */
    private static void addCondition(BloodRules rules, JsonFields fields, Function<String, BloodType> types, Notes notes) {
        List<Predicate<LivingEntity>> conditions = new ArrayList<>();
        fields.flag("baby", baby -> conditions.add(mob -> mob.isBaby() == baby));
        fields.number("health_below", share -> conditions.add(mob -> mob.getHealth() < share * mob.getMaxHealth()));
        if (conditions.isEmpty()) throw new IllegalArgumentException("\"when\" needs \"baby\" or \"health_below\"");
        Predicate<LivingEntity> all = conditions.stream().reduce(Predicate::and).get();
        rules.when(all, then -> fill(then, fields, types, notes));
    }
}
