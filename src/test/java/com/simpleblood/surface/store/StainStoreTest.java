package com.simpleblood.surface.store;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StainStoreTest {

    @TempDir
    Path dir;

    @Test
    void replaceMergeAndDelete() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, -1);
        assertTrue(store.read(file).isEmpty());

        store.update(file, Map.of(1L, List.of(StainCodecTest.tile(10L, 1, 4, false))), Map.of());
        store.update(file, Map.of(2L, List.of(StainCodecTest.tile(20L, 1, 4, false))), Map.of());
        assertEquals(2, store.read(file).size());

        store.update(file, Map.of(), Map.of(1L, List.of(StainCodecTest.tile(10L, 1, 9, true), StainCodecTest.tile(11L, 1, 2, false))));
        List<SavedTile> one = store.read(file).get(1L);
        assertEquals(2, one.size());
        assertEquals(9, one.get(0).pixels().count());

        store.update(file, Map.of(1L, List.of()), Map.of());
        assertEquals(List.of(2L), List.copyOf(store.read(file).keySet()));
        store.update(file, Map.of(2L, List.of()), Map.of());
        assertFalse(Files.exists(file));
        assertEquals(List.of(), store.regions("world-a", "overworld"));
    }

    @Test
    void noTemporaryFileIsLeft() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 3, 4);
        store.update(file, Map.of(1L, List.of(StainCodecTest.tile(10L, 1, 4, false))), Map.of());
        try (var files = Files.list(file.getParent())) {
            assertEquals(List.of("r.3.4.bin"), files.map(p -> p.getFileName().toString()).toList());
        }
        List<int[]> regions = store.regions("world-a", "overworld");
        assertEquals(1, regions.size());
        assertEquals(3, regions.get(0)[0]);
        assertEquals(4, regions.get(0)[1]);
    }

    @Test
    void aBrokenFileIsMovedAsideNotLost() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, 0);
        Files.createDirectories(file.getParent());
        Files.write(file, new byte[] {'S', 'B', 'S', 'T', 0, 0, 0, 1, 9, 9, 9});
        Path aside = store.update(file, Map.of(5L, List.of(StainCodecTest.tile(1L, 1, 2, false))), Map.of());
        assertNotNull(aside);
        assertTrue(Files.exists(aside));
        assertEquals(List.of(5L), List.copyOf(store.read(file).keySet()));
        assertNull(store.update(file, Map.of(), Map.of()));
    }

    @Test
    void aNewerFormatFileIsNeverTouched() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, 0);
        Files.createDirectories(file.getParent());
        byte[] newer = {'S', 'B', 'S', 'T', 0, 0, 0, (byte) (StainCodec.VERSION + 1), 1, 2, 3, 4};
        Files.write(file, newer);
        Map<Long, List<SavedTile>> some = Map.of(5L, List.of(StainCodecTest.tile(1L, 1, 2, false)));
        assertThrows(StainCodec.UnsupportedStainVersionException.class, () -> store.update(file, some, Map.of()));
        assertThrows(StainCodec.UnsupportedStainVersionException.class, () -> store.update(file, Map.of(), some));
        assertThrows(StainCodec.UnsupportedStainVersionException.class, () -> store.update(file, Map.of(5L, List.of()), Map.of()));
        assertArrayEquals(newer, Files.readAllBytes(file));
        try (var files = Files.list(file.getParent())) {
            assertEquals(List.of("r.0.0.bin"), files.map(p -> p.getFileName().toString()).toList());
        }
    }

    @Test
    void keptFacesOutliveAReplace() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, 0);
        SavedTile away = StainCodecTest.tile(10L, 1, 4, false), gone = StainCodecTest.tile(11L, 1, 4, false);
        store.update(file, Map.of(1L, List.of(away, gone)), Map.of());
        String awayKey = StainStore.faceKey(away.where());

        SavedTile live = StainCodecTest.tile(12L, 1, 3, false);
        store.update(file, Map.of(1L, List.of(live)), Map.of(), Map.of(1L, java.util.Set.of(awayKey)));
        List<Long> faces = store.read(file).get(1L).stream().map(t -> t.where().pos()).sorted().toList();
        assertEquals(List.of(10L, 12L), faces);

        SavedTile newer = StainCodecTest.tile(10L, 1, 7, false);
        store.update(file, Map.of(1L, List.of(newer)), Map.of(), Map.of(1L, java.util.Set.of(awayKey)));
        List<SavedTile> now = store.read(file).get(1L);
        assertEquals(1, now.size());
        assertEquals(7, now.get(0).pixels().count());
    }

    @Test
    void aMergeJoinsTheFilesPixelsAroundTheLiveOnes() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, 0);
        SavedTile saved = StainCodecTest.tile(10L, 1, 6, false);
        store.update(file, Map.of(1L, List.of(saved)), Map.of());
        SavedTile fresh = StainCodecTest.tile(10L, 1, 2, true);
        store.update(file, Map.of(), Map.of(1L, List.of(fresh)));
        SavedTile now = store.read(file).get(1L).get(0);
        assertEquals(6, now.pixels().count());
        assertEquals(fresh.pixels().life()[0], now.pixels().life()[0]);
        assertEquals(saved.pixels().rgb()[5], now.pixels().rgb()[5]);
    }

    @Test
    void anotherPixelSizeOnTheSameFaceIsAnotherFace() throws IOException {
        StainStore store = new StainStore(dir);
        Path file = store.regionFile("world-a", "overworld", 0, 0);
        SavedTile sixteen = StainCodecTest.tile(10L, 1, 4, false);
        SavedTile.Where w = sixteen.where();
        SavedTile eight = new SavedTile(new SavedTile.Where(w.pos(), w.face(), w.box(), w.hitFace(), w.block(), w.cx(), w.cy(), w.cz(),
                w.ox(), w.oy(), w.oz(), w.w(), w.h(), 8, 8, w.shapes()), StainCodecTest.tile(10L, 1, 3, false).pixels());
        store.update(file, Map.of(1L, List.of(sixteen)), Map.of());
        store.update(file, Map.of(1L, List.of(eight)), Map.of(), Map.of(1L, java.util.Set.of(StainStore.faceKey(sixteen.where()))));
        List<SavedTile> both = store.read(file).get(1L);
        assertEquals(2, both.size());
        store.update(file, Map.of(), Map.of(1L, List.of(eight)));
        assertEquals(2, store.read(file).get(1L).size());
    }

    @Test
    void theChoiceForOtherPixelSizesIsKept() throws IOException {
        StainStore store = new StainStore(dir);
        assertEquals(StainStore.OtherSizes.KEEP, store.otherSizes());
        store.otherSizes(StainStore.OtherSizes.RESIZE);
        assertEquals(StainStore.OtherSizes.RESIZE, new StainStore(dir).otherSizes());
        Files.writeString(dir.resolve("other-pixel-sizes.txt"), "something else");
        assertEquals(StainStore.OtherSizes.KEEP, store.otherSizes());
    }

    @Test
    void wipeTakesTheWholeWorld() throws IOException {
        StainStore store = new StainStore(dir);
        store.update(store.regionFile("world-a", "overworld", 0, 0), Map.of(1L, List.of(StainCodecTest.tile(1L, 1, 2, false))), Map.of());
        store.update(store.regionFile("world-a", "the_nether", 0, 0), Map.of(1L, List.of(StainCodecTest.tile(1L, 1, 2, false))), Map.of());
        store.update(store.regionFile("world-b", "overworld", 0, 0), Map.of(1L, List.of(StainCodecTest.tile(1L, 1, 2, false))), Map.of());
        store.wipe("world-a");
        assertFalse(Files.exists(store.worldDir("world-a")));
        assertTrue(Files.exists(store.regionFile("world-b", "overworld", 0, 0)));
    }

    @Test
    void regionOfNegativeChunks() {
        assertEquals(0, StainStore.regionOf(31));
        assertEquals(1, StainStore.regionOf(32));
        assertEquals(-1, StainStore.regionOf(-1));
        assertEquals(-1, StainStore.regionOf(-32));
        assertEquals(-2, StainStore.regionOf(-33));
    }
}
