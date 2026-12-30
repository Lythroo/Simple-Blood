package com.simpleblood.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The pixels of one splat on the screen: a ragged blob, loose drops around it and drips that run down. Plain Java. */
public final class SplatShape {

    public static final int SIZE = 24;

    /** A row of neighbouring pixels, {@code to} not included. The rim is drawn darker than the middle. */
    public record Run(int row, int from, int to, boolean rim) {}

    /** A drip under the blob: starts at {@code row} and grows to {@code length} pixels. */
    public record Drip(int column, int row, int length) {}

    public final List<Run> runs;
    public final List<Drip> drips;

    private SplatShape(List<Run> runs, List<Drip> drips) {
        this.runs = List.copyOf(runs);
        this.drips = List.copyOf(drips);
    }

    public static SplatShape of(long seed) {
        Random rng = new Random(seed);
        boolean[][] cells = new boolean[SIZE][SIZE];
        float radius = SIZE * (0.17f + rng.nextFloat() * 0.09f);
        blob(cells, rng, radius);
        List<Drip> drips = drips(cells, rng, radius);
        looseDrops(cells, rng, radius);
        return new SplatShape(runsOf(cells), drips);
    }

    private static void blob(boolean[][] cells, Random rng, float radius) {
        double phaseA = rng.nextDouble() * Math.PI * 2, phaseB = rng.nextDouble() * Math.PI * 2;
        int lobes = 3 + rng.nextInt(3);
        double middle = (SIZE - 1) / 2.0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double dx = x - middle, dy = y - middle;
                double angle = Math.atan2(dy, dx);
                double edge = radius * (1 + 0.22 * Math.sin(lobes * angle + phaseA) + 0.13 * Math.sin((lobes * 2 + 1) * angle + phaseB));
                if (dx * dx + dy * dy <= edge * edge) cells[y][x] = true;
            }
        }
    }

    private static void looseDrops(boolean[][] cells, Random rng, float radius) {
        double middle = (SIZE - 1) / 2.0;
        int count = 6 + rng.nextInt(6);
        for (int i = 0; i < count; i++) {
            double angle = rng.nextDouble() * Math.PI * 2;
            double away = radius * 1.3 + rng.nextDouble() * (middle - radius * 1.3);
            double size = 0.5 + rng.nextDouble() * 1.2;
            double cx = middle + Math.cos(angle) * away, cy = middle + Math.sin(angle) * away;
            for (int y = Math.max(0, (int) (cy - 2)); y < Math.min(SIZE, cy + 3); y++) {
                for (int x = Math.max(0, (int) (cx - 2)); x < Math.min(SIZE, cx + 3); x++) {
                    if ((x - cx) * (x - cx) + (y - cy) * (y - cy) <= size * size) cells[y][x] = true;
                }
            }
        }
    }

    private static List<Drip> drips(boolean[][] cells, Random rng, float radius) {
        List<Drip> out = new ArrayList<>();
        int count = 1 + rng.nextInt(3);
        for (int i = 0; i < count; i++) {
            int column = Math.round(SIZE / 2f + (rng.nextFloat() * 2 - 1) * radius * 0.8f);
            int bottom = -1;
            for (int y = 0; y < SIZE; y++) if (cells[y][column]) bottom = y;
            boolean taken = out.stream().anyMatch(d -> Math.abs(d.column() - column) < 2);
            if (bottom >= 0 && !taken) out.add(new Drip(column, bottom + 1, 4 + rng.nextInt(10)));
        }
        return out;
    }

    private static List<Run> runsOf(boolean[][] cells) {
        List<Run> out = new ArrayList<>();
        for (int y = 0; y < SIZE; y++) {
            int x = 0;
            while (x < SIZE) {
                if (!cells[y][x]) {
                    x++;
                    continue;
                }
                int from = x;
                boolean rim = rim(cells, x, y);
                while (x < SIZE && cells[y][x] && rim(cells, x, y) == rim) x++;
                out.add(new Run(y, from, x, rim));
            }
        }
        return out;
    }

    private static boolean rim(boolean[][] cells, int x, int y) {
        return !filled(cells, x - 1, y) || !filled(cells, x + 1, y) || !filled(cells, x, y - 1) || !filled(cells, x, y + 1);
    }

    private static boolean filled(boolean[][] cells, int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE && cells[y][x];
    }
}
