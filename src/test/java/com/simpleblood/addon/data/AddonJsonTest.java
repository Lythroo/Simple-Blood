package com.simpleblood.addon.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.simpleblood.BloodKind;
import com.simpleblood.addon.ItemRules;
import com.simpleblood.addon.Rule;
import com.simpleblood.api.BlockBlood;
import com.simpleblood.api.BloodRules;
import com.simpleblood.api.BloodType;
import com.simpleblood.api.Wound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The JSON files of mods and resource packs, right ones and wrong ones. */
class AddonJsonTest {

    private final List<String> notes = new ArrayList<>();

    @Test
    void readsABloodType() {
        BloodType acid = BloodTypeJson.read(json("{'kind': 'liquid', 'color': '#8CFF32', 'glows': true, 'lasts': 0.5, 'flow': 1.5}"), notes::add);
        assertEquals(BloodKind.LIQUID, acid.kind());
        assertEquals(0x8CFF32, acid.color());
        assertEquals(true, acid.glows());
        assertEquals(0.5f, acid.lasts());
        assertEquals(1.5f, acid.flow());
        assertTrue(notes.isEmpty());
    }

    @Test
    void readsOnePieceOrAList() {
        assertEquals(1, BloodTypeJson.read(json("{'kind': 'metal', 'pieces': 'a:gear'}"), notes::add).pieces().size());
        assertEquals(2, BloodTypeJson.read(json("{'kind': 'metal', 'pieces': ['a:gear', 'a:bolt']}"), notes::add).pieces().size());
    }

    @Test
    void aTypeNeedsAKind() {
        assertThrows(IllegalArgumentException.class, () -> BloodTypeJson.read(json("{'color': '#8CFF32'}"), notes::add));
    }

    @Test
    void readsMobRules() {
        BloodType acid = BloodType.of(BloodKind.LIQUID).color(0x8CFF32);
        BloodRules rules = MobRulesJson.read(json("{'type': 'a:acid', 'pool': false, 'hit_amount': 2}"), Map.of("a:acid", acid)::get, notes::add);
        assertEquals(0x8CFF32, rules.find(Rule.COLOR, null).of(null));
        assertEquals(false, rules.find(Rule.POOL, null));
        assertEquals(2f, rules.find(Rule.HIT_AMOUNT, null));
        assertNull(rules.find(Rule.DRIPS, null));
    }

    @Test
    void namesTheTypeThatIsMissing() {
        Exception e = assertThrows(IllegalArgumentException.class,
                () -> MobRulesJson.read(json("{'type': 'a:acid'}"), name -> null, notes::add));
        assertTrue(e.getMessage().contains("a:acid"));
    }

    @Test
    void aConditionHasToSayWhen() {
        assertThrows(IllegalArgumentException.class,
                () -> MobRulesJson.read(json("{'when': {'color': '#FFFFFF'}}"), name -> null, notes::add));
        MobRulesJson.read(json("{'when': {'baby': true, 'color': '#FFFFFF'}}"), name -> null, notes::add);
        assertTrue(notes.isEmpty());
    }

    @Test
    void notesTyposButNotComments() {
        MobRulesJson.read(json("{'_note': 'hello', 'colour': '#FFFFFF'}"), name -> null, notes::add);
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("colour"));
    }

    @Test
    void readsWeapons() {
        assertEquals(new WeaponJson(Wound.BLADE, 0xD8E6F0), WeaponJson.read(json("{'wound': 'blade', 'hard': '#D8E6F0'}"), notes::add));
        assertEquals(new WeaponJson(null, ItemRules.SOFT), WeaponJson.read(json("{'soft': true}"), notes::add));
        assertThrows(IllegalArgumentException.class, () -> WeaponJson.read(json("{'wound': 'fall'}"), notes::add));
    }

    @Test
    void aWrongEntryDoesNotTakeTheOthersWithIt() {
        Map<String, BlockBlood> read = new HashMap<>();
        PackFiles.readEntries(json("{'_note': 1, 'a:mat': 'soaks_up', 'a:bad': 'soaks', '#a:wet': 'washes_off'}"), "test",
                (value, note) -> JsonFields.choiceOf("blood", BlockBlood.class, value), read);
        assertEquals(Map.of("a:mat", BlockBlood.SOAKS_UP, "#a:wet", BlockBlood.WASHES_OFF), read);
    }

    @Test
    void refusesWrongValuesByName() {
        for (String wrong : List.of("{'color': 'green'}", "{'color': 5}", "{'pool': 'yes'}", "{'hit_amount': '2'}", "{'kind': 'goo'}", "[]")) {
            assertThrows(IllegalArgumentException.class, () -> MobRulesJson.read(json(wrong), name -> null, notes::add), wrong);
        }
    }

    private static JsonElement json(String text) {
        return JsonParser.parseString(text.replace('\'', '"'));
    }
}
