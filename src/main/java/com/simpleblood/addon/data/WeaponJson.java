package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.simpleblood.addon.ItemRules;
import com.simpleblood.api.Wound;

/** Internal: an entry of {@code weapons.json}. Null where it leaves something open. */
record WeaponJson(Wound wound, Integer hardness) {

    static WeaponJson read(JsonElement json, Notes notes) {
        Wound[] wound = {null};
        Integer[] hardness = {null};
        JsonFields fields = new JsonFields(json);
        fields.choice("wound", Wound.class, picked -> wound[0] = ItemRules.forItems(picked));
        fields.color("hard", shards -> hardness[0] = shards);
        fields.flag("soft", soft -> {
            if (soft) hardness[0] = ItemRules.SOFT;
        });
        notes.unknown(fields);
        return new WeaponJson(wound[0], hardness[0]);
    }
}
