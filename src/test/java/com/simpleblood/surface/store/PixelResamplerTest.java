package com.simpleblood.surface.store;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PixelResamplerTest {

    private static final PixelResampler.ColourMix MIX = (a, b, share) -> (a & 0xFF0000) | (b & 0x00FF00);

    private static SavedTile.Pixels square(int grid, int side, int rgb, int life, int depth) {
        int n = side * side;
        short[] index = new short[n];
        byte[] tone = new byte[n], depths = new byte[n], thin = new byte[n], flags = new byte[n];
        int[] rgbs = new int[n], elapsed = new int[n], lives = new int[n];
        for (int y = 0, k = 0; y < side; y++) {
            for (int x = 0; x < side; x++, k++) {
                index[k] = (short) (y * grid + x);
                tone[k] = 2;
                depths[k] = (byte) depth;
                rgbs[k] = rgb;
                elapsed[k] = 100;
                lives[k] = life;
            }
        }
        return new SavedTile.Pixels(index, tone, depths, thin, flags, rgbs, elapsed, lives);
    }

    @Test
    void theSameGridIsLeftAsItIs() {
        SavedTile.Pixels p = square(16, 4, 0x8A0707, 1200, 3);
        assertSame(p, PixelResampler.resample(p, 16, 16, 16, 16, MIX));
    }

    @Test
    void growingCopiesEveryPixelOntoTheFourItCovers() {
        SavedTile.Pixels p = square(8, 3, 0x8A0707, 1200 | SavedTile.Pixels.FOREVER_BIT, 5);
        SavedTile.Pixels q = PixelResampler.resample(p, 8, 8, 16, 16, MIX);
        assertEquals(36, q.count());
        for (int k = 0; k < q.count(); k++) {
            int x = q.index()[k] % 16, y = q.index()[k] / 16;
            assertTrue(x < 6 && y < 6, "inside the old stain");
            assertEquals(5, q.depth()[k]);
            assertEquals(0x8A0707, q.rgb()[k]);
            assertEquals(100, q.elapsed()[k]);
            assertEquals(1200 | SavedTile.Pixels.FOREVER_BIT, q.life()[k]);
        }
    }

    @Test
    void shrinkingKeepsTheAreaAndMixesTheColours() {
        SavedTile.Pixels p = square(16, 6, 0x8A0707, 1200, 4);
        SavedTile.Pixels q = PixelResampler.resample(p, 16, 16, 8, 8, MIX);
        assertEquals(9, q.count());

        SavedTile.Pixels two = new SavedTile.Pixels(new short[] {0, 1}, new byte[] {2, 2}, new byte[] {3, 3}, new byte[2], new byte[2],
                new int[] {0xAA0000, 0x00BB00}, new int[] {10, 30}, new int[] {500, 500});
        SavedTile.Pixels one = PixelResampler.resample(two, 16, 16, 8, 8, MIX);
        assertEquals(1, one.count());
        assertEquals(0xAABB00, one.rgb()[0]);
        assertEquals(20, one.elapsed()[0]);
        assertEquals(3, one.depth()[0]);
    }

    @Test
    void aStripeOverHalfOfEachNewPixelKeepsItsArea() {
        SavedTile.Pixels row = new SavedTile.Pixels(new short[16], new byte[16], new byte[16], new byte[16], new byte[16],
                new int[16], new int[16], new int[16]);
        for (int i = 0; i < 16; i++) {
            row.index()[i] = (short) i;
            row.tone()[i] = 2;
            row.depth()[i] = 1;
            row.rgb()[i] = 0x8A0707;
            row.life()[i] = 600;
        }
        SavedTile.Pixels q = PixelResampler.resample(row, 16, 16, 8, 8, MIX);
        assertEquals(4, q.count());
    }

    @Test
    void aSpeckSmallerThanHalfANewPixelIsLetGo() {
        SavedTile.Pixels speck = new SavedTile.Pixels(new short[] {0}, new byte[] {2}, new byte[] {1}, new byte[1], new byte[1],
                new int[] {0x8A0707}, new int[] {0}, new int[] {600});
        assertEquals(0, PixelResampler.resample(speck, 16, 16, 8, 8, MIX).count());
    }

    @Test
    void oddGridsCoverTheWholeFace() {
        SavedTile.Pixels full = square(5, 5, 0x8A0707, 1200, 2);
        SavedTile.Pixels q = PixelResampler.resample(full, 5, 5, 2, 2, MIX);
        assertEquals(4, q.count());
        SavedTile.Pixels back = PixelResampler.resample(q, 2, 2, 5, 5, MIX);
        assertEquals(25, back.count());
    }
}
