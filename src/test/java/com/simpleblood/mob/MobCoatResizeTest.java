package com.simpleblood.mob;

//? if fabric {
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MobCoatResizeTest {
    private static final int NOW = 100, LIFETIME = 2_000, COLOUR = 0x8A0303;

    private static ModelFacesOfMob.Face face(Object key, int pw, int ph) {
        ModelFacesOfMob.Face f = new ModelFacesOfMob.Face(key, 0);
        f.pw = pw;
        f.ph = ph;
        return f;
    }

    @Test
    void sameSizeKeepsTheCanvas() {
        MobCoat coat = new MobCoat(1, COLOUR);
        Object key = new Object();
        MobFace first = coat.face(face(key, 4, 8));
        assertSame(first, coat.face(face(key, 4, 8)));
    }

    @Test
    void anotherSizeRemakesTheCanvasAndKeepsTheBlood() {
        MobCoat coat = new MobCoat(1, COLOUR);
        RandomSource rng = RandomSource.create(7);
        Object key = new Object();
        MobFace tall = coat.face(face(key, 5, 13));
        assertTrue(tall.add(0, 11, 3, COLOUR, NOW, LIFETIME, rng));

        MobFace wide = coat.face(face(key, 13, 5));
        assertEquals(13, wide.pw);
        assertEquals(5, wide.ph);
        assertTrue(wide.add(5, 4, 1, COLOUR, NOW, LIFETIME, rng));
        assertEquals(3, wide.depthAt(0, 4));
        assertSame(wide, coat.face(face(key, 13, 5)));
    }

    @Test
    void shrinkingKeepsBloodWithinTheCanvas() {
        MobCoat coat = new MobCoat(1, COLOUR);
        RandomSource rng = RandomSource.create(7);
        Object key = new Object();
        MobFace big = coat.face(face(key, 16, 16));
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) big.add(x, y, 1, COLOUR, NOW, LIFETIME, rng);
        MobFace small = coat.face(face(key, 2, 3));
        assertEquals(6, small.count);
    }
}
//?}
