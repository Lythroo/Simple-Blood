package com.simpleblood.screen;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenSplatTest {

    @Test
    void shapesStayInTheirSquareAndDripFromTheBlob() {
        for (long seed = 0; seed < 500; seed++) {
            SplatShape shape = SplatShape.of(seed);
            assertFalse(shape.runs.isEmpty());
            for (SplatShape.Run run : shape.runs) {
                assertTrue(run.from() >= 0 && run.from() < run.to() && run.to() <= SplatShape.SIZE);
                assertTrue(run.row() >= 0 && run.row() < SplatShape.SIZE);
            }
            assertFalse(shape.drips.isEmpty());
            for (SplatShape.Drip drip : shape.drips) {
                assertTrue(shape.runs.stream().anyMatch(r -> r.row() == drip.row() - 1
                        && r.from() <= drip.column() && drip.column() < r.to()));
            }
        }
    }

    @Test
    void theCrosshairStaysClear() {
        Random rng = new Random(1);
        for (int i = 0; i < 500; i++) {
            ScreenSplat splat = ScreenSplat.random(rng, 1f, 0x660303, 100);
            assertFalse(ScreenSplat.coversCrosshair(splat.x, splat.y));
        }
    }

    @Test
    void driesThenGoes() {
        ScreenSplat splat = ScreenSplat.random(new Random(2), 1f, 0x660303, 100);
        SplatShape.Drip drip = splat.shape.drips.get(0);
        assertEquals(1f, splat.opacity(), 1e-6f);
        assertEquals(0, splat.dripLength(drip));
        assertTrue(splat.age(50));
        assertEquals(1f, splat.opacity(), 1e-6f);
        assertEquals(drip.length(), splat.dripLength(drip));
        assertTrue(splat.age(40));
        assertTrue(splat.opacity() > 0f && splat.opacity() < 0.5f);
        assertFalse(splat.age(10));
    }
}
