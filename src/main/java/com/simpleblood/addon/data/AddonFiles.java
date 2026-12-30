package com.simpleblood.addon.data;

import com.simpleblood.addon.BlockRules;
import com.simpleblood.addon.ItemRules;
import com.simpleblood.addon.MobRules;
import com.simpleblood.addon.TypeNames;
import com.simpleblood.api.BlockBlood;
import com.simpleblood.api.BloodTypes;
import com.simpleblood.api.Wound;
import com.simpleblood.gui.Screens;
import net.minecraft.client.Minecraft;

import java.util.HashMap;
import java.util.Map;

/** Internal: the JSON files of mods and resource packs. Read when the game starts and after every resource reload. */
public final class AddonFiles {

    private AddonFiles() {}

    private static boolean outdated = true;

    public static void tick(Minecraft client) {
        if (Screens.overlayShown(client)) {
            outdated = true;
        } else if (outdated) {
            outdated = false;
            readAll(new PackFiles(client.getResourceManager()));
        }
    }

    private static void readAll(PackFiles files) {
        TypeNames.setFromFiles(files.read("types", BloodTypeJson::read)); // before the mobs, which use them
        MobRules.setFromFiles(files.read("mobs", (json, notes) -> MobRulesJson.read(json, BloodTypes::get, notes)));
        ItemRules.setFromFiles(items(files.read("weapons", WeaponJson::read)));
        BlockRules.setFromFiles(files.read("blocks", (json, notes) -> JsonFields.choiceOf("blood", BlockBlood.class, json)));
    }

    private static ItemRules.Files items(Map<String, WeaponJson> read) {
        Map<String, Wound> wounds = new HashMap<>();
        Map<String, Integer> hardness = new HashMap<>();
        read.forEach((id, item) -> {
            if (item.wound() != null) wounds.put(id, item.wound());
            if (item.hardness() != null) hardness.put(id, item.hardness());
        });
        return new ItemRules.Files(wounds, hardness);
    }
}
