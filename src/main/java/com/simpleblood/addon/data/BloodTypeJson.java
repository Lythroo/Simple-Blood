package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.simpleblood.BloodKind;
import com.simpleblood.Ids;
import com.simpleblood.api.BloodType;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Internal: an entry of {@code types.json}. */
final class BloodTypeJson {

    private BloodTypeJson() {}

    static BloodType read(JsonElement json, Notes notes) {
        JsonFields fields = new JsonFields(json);
        BloodType type = BloodType.of(JsonFields.choiceOf("kind", BloodKind.class, fields.required("kind")));
        fields.color("color", type::color);
        fields.flag("glows", type::glows);
        fields.number("lasts", type::lasts);
        fields.number("flow", type::flow);
        fields.list("pieces", all -> type.pieces(all.stream()
                .map(piece -> Ids.parse(JsonFields.textOf("pieces", piece))).toArray(Identifier[]::new)));
        fields.text("hit_sound", id -> type.hitSound(sound(id)));
        fields.text("death_sound", id -> type.deathSound(sound(id)));
        fields.text("landing_sound", id -> type.landingSound(sound(id)));
        notes.unknown(fields);
        return type;
    }

    /** Any sound of a {@code sounds.json}, registered in the game or not. */
    static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(Ids.parse(id));
    }
}
