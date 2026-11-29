package com.simpleblood.surface.store;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class StainStore {

    public static final int REGION_SHIFT = 5;
    private static final Pattern REGION_FILE = Pattern.compile("r\\.(-?\\d+)\\.(-?\\d+)\\.bin");

    private final Path root;

    public StainStore(Path root) {
        this.root = root;
    }

    public Path root() {
        return root;
    }

    public Path worldDir(String worldKey) {
        return root.resolve(worldKey);
    }

    public Path regionFile(String worldKey, String dimension, int regionX, int regionZ) {
        return worldDir(worldKey).resolve(dimension).resolve("r." + regionX + "." + regionZ + ".bin");
    }

    public List<int[]> regions(String worldKey, String dimension) throws IOException {
        Path dir = worldDir(worldKey).resolve(dimension);
        List<int[]> out = new ArrayList<>();
        if (!Files.isDirectory(dir)) return out;
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "r.*.bin")) {
            for (Path f : files) {
                Matcher m = REGION_FILE.matcher(f.getFileName().toString());
                if (m.matches()) out.add(new int[] {Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2))});
            }
        }
        return out;
    }

    public Map<Long, List<SavedTile>> read(Path file) throws IOException {
        try (InputStream in = new BufferedInputStream(Files.newInputStream(file), 16384)) {
            return StainCodec.decode(in);
        } catch (NoSuchFileException e) {
            return new LinkedHashMap<>();
        }
    }

    public Path update(Path file, Map<Long, List<SavedTile>> replace, Map<Long, List<SavedTile>> merge) throws IOException {
        return update(file, replace, merge, Map.of());
    }

    public Path update(Path file, Map<Long, List<SavedTile>> replace, Map<Long, List<SavedTile>> merge,
                       Map<Long, ? extends java.util.Set<String>> keep) throws IOException {
        Map<Long, List<SavedTile>> chunks;
        Path movedAside = null;
        try {
            chunks = new LinkedHashMap<>(read(file));
        } catch (StainCodec.UnsupportedStainVersionException e) {
            throw e;
        } catch (StainCodec.CorruptStainFileException e) {
            movedAside = file.resolveSibling(file.getFileName() + ".bad");
            Files.move(file, movedAside, StandardCopyOption.REPLACE_EXISTING);
            chunks = new LinkedHashMap<>();
        }
        for (Map.Entry<Long, List<SavedTile>> e : replace.entrySet()) {
            List<SavedTile> tiles = withKept(chunks.get(e.getKey()), e.getValue(), keep.get(e.getKey()));
            if (tiles.isEmpty()) chunks.remove(e.getKey());
            else chunks.put(e.getKey(), tiles);
        }
        for (Map.Entry<Long, List<SavedTile>> e : merge.entrySet()) {
            if (e.getValue().isEmpty()) continue;
            Map<String, SavedTile> byFace = new LinkedHashMap<>();
            for (SavedTile t : chunks.getOrDefault(e.getKey(), List.of())) byFace.put(faceKey(t), t);
            for (SavedTile t : e.getValue()) byFace.merge(faceKey(t), t, (old, live) -> joined(live, old));
            chunks.put(e.getKey(), List.copyOf(byFace.values()));
        }
        if (chunks.isEmpty()) {
            Files.deleteIfExists(file);
        } else {
            writeAtomically(file, StainCodec.encode(chunks));
        }
        return movedAside;
    }

    private static List<SavedTile> withKept(List<SavedTile> old, List<SavedTile> tiles, java.util.Set<String> keep) {
        if (old == null || keep == null || keep.isEmpty()) return tiles;
        Map<String, SavedTile> byFace = new LinkedHashMap<>();
        for (SavedTile t : old) if (keep.contains(faceKey(t))) byFace.put(faceKey(t), t);
        for (SavedTile t : tiles) byFace.put(faceKey(t), t);
        return byFace.size() == tiles.size() ? tiles : List.copyOf(byFace.values());
    }

    static SavedTile joined(SavedTile live, SavedTile old) {
        SavedTile.Pixels a = live.pixels(), b = old.pixels();
        int cells = live.where().pw() * live.where().ph();
        boolean[] taken = new boolean[cells];
        for (short i : a.index()) if (i >= 0 && i < cells) taken[i] = true;
        int extra = 0;
        for (short i : b.index()) if (i >= 0 && i < cells && !taken[i]) extra++;
        if (extra == 0) return live;
        int n = a.count() + extra;
        short[] index = java.util.Arrays.copyOf(a.index(), n);
        byte[] tone = java.util.Arrays.copyOf(a.tone(), n), depth = java.util.Arrays.copyOf(a.depth(), n);
        byte[] thin = java.util.Arrays.copyOf(a.thin(), n), flags = java.util.Arrays.copyOf(a.flags(), n);
        int[] rgb = java.util.Arrays.copyOf(a.rgb(), n), elapsed = java.util.Arrays.copyOf(a.elapsed(), n);
        int[] life = java.util.Arrays.copyOf(a.life(), n);
        int k = a.count();
        for (int j = 0; j < b.count(); j++) {
            int i = b.index()[j];
            if (i < 0 || i >= cells || taken[i]) continue;
            taken[i] = true;
            index[k] = b.index()[j];
            tone[k] = b.tone()[j];
            depth[k] = b.depth()[j];
            thin[k] = b.thin()[j];
            flags[k] = b.flags()[j];
            rgb[k] = b.rgb()[j];
            elapsed[k] = b.elapsed()[j];
            life[k] = b.life()[j];
            k++;
        }
        return new SavedTile(live.where(), new SavedTile.Pixels(index, tone, depth, thin, flags, rgb, elapsed, life));
    }

    private static String faceKey(SavedTile t) {
        return faceKey(t.where());
    }

    public static String faceKey(SavedTile.Where w) {
        return w.pos() + "/" + w.face() + "/" + w.box() + "/" + w.pw() + "x" + w.ph() + "/" + w.shapes();
    }

    public enum OtherSizes {
        RESIZE,
        KEEP
    }

    private static final String OTHER_SIZES_FILE = "other-pixel-sizes.txt";

    public OtherSizes otherSizes() {
        try {
            String s = Files.readString(root.resolve(OTHER_SIZES_FILE)).trim();
            return OtherSizes.valueOf(s.toUpperCase(java.util.Locale.ROOT));
        } catch (IOException | IllegalArgumentException e) {
            return OtherSizes.KEEP;
        }
    }

    public void otherSizes(OtherSizes choice) throws IOException {
        writeAtomically(root.resolve(OTHER_SIZES_FILE), choice.name().toLowerCase(java.util.Locale.ROOT).getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    public static void writeAtomically(Path file, byte[] bytes) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temp, bytes);
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public void wipe(String worldKey) throws IOException {
        Path dir = worldDir(worldKey);
        if (!Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            for (Path p : walk.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(p);
        }
    }

    public static int regionOf(int chunk) {
        return chunk >> REGION_SHIFT;
    }
}
