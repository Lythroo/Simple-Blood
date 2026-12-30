package com.simpleblood.addon;

import com.simpleblood.BloodKind;
import com.simpleblood.api.BloodRules;
import com.simpleblood.api.BloodType;
import com.simpleblood.api.MobBlood;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Which answer counts when a mod gave several. No mob is needed: these conditions never look at it. */
class RuleSetTest {

    private static final BloodType ACID = BloodType.of(BloodKind.LIQUID).color(0x8CFF32).glows(true);

    @Test
    void whatWasNeverSetStaysOpen() {
        assertNull(MobBlood.rules().color(0x112233).find(Rule.DRIPS, null));
    }

    @Test
    void aTypeAnswersForItsColourAndKind() {
        BloodRules rules = MobBlood.rules().type(ACID);
        assertEquals(0x8CFF32, colorOf(rules));
        assertEquals(BloodKind.LIQUID, rules.find(Rule.KIND, null));
        assertEquals(true, rules.find(Rule.GLOWS, null));
        assertNull(rules.find(Rule.SOUND, null));
    }

    @Test
    void anOwnColourWinsOverTheTypesWhicheverCameFirst() {
        assertEquals(0x112233, colorOf(MobBlood.rules().type(ACID).color(0x112233)));
        assertEquals(0x112233, colorOf(MobBlood.rules().color(0x112233).type(ACID)));
    }

    @Test
    void aConditionWinsOnlyWhileItHolds() {
        boolean[] angry = {false};
        BloodRules rules = MobBlood.rules().color(0x111111).pool(true).when(mob -> angry[0], then -> then.color(0x222222));
        assertEquals(0x111111, colorOf(rules));
        angry[0] = true;
        assertEquals(0x222222, colorOf(rules));
        assertEquals(true, rules.find(Rule.POOL, null));
    }

    @Test
    void theConditionAddedLastWins() {
        BloodRules rules = MobBlood.rules()
                .when(mob -> true, then -> then.color(0x111111))
                .when(mob -> true, then -> then.color(0x222222));
        assertEquals(0x222222, colorOf(rules));
    }

    @Test
    void aConditionThatThrowsIsLeftOutForGood() {
        int[] asked = {0};
        BloodRules rules = MobBlood.rules().color(0x111111).when(mob -> {
            asked[0]++;
            throw new IllegalStateException("broken on purpose");
        }, then -> then.color(0x222222));
        assertEquals(0x111111, colorOf(rules));
        assertEquals(0x111111, colorOf(rules));
        assertEquals(1, asked[0]);
    }

    private static int colorOf(BloodRules rules) {
        return rules.find(Rule.COLOR, null).of(null);
    }
}
