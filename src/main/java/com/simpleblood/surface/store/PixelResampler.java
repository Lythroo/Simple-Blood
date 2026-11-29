package com.simpleblood.surface.store;

import java.util.Arrays;

public final class PixelResampler {

    private PixelResampler() {}

    @FunctionalInterface
    public interface ColourMix {
        int mix(int a, int b, float shareOfB);
    }

    private static final double PAINTED_SHARE = 0.5;
    private static final double SAME_SHARE = 1e-9;
    private static final int MAX_DEPTH = 6;

    public static SavedTile.Pixels resample(SavedTile.Pixels p, int fromW, int fromH, int toW, int toH, ColourMix mix) {
        if (fromW < 1 || fromH < 1 || toW < 1 || toH < 1) throw new IllegalArgumentException("grid " + fromW + "x" + fromH + " to " + toW + "x" + toH);
        if (fromW == toW && fromH == toH) return p;
        int[] at = new int[fromW * fromH];
        Arrays.fill(at, -1);
        for (int k = 0; k < p.count(); k++) {
            int i = p.index()[k];
            if (i >= 0 && i < at.length) at[i] = k;
        }
        int cells = toW * toH;
        short[] index = new short[cells];
        byte[] tone = new byte[cells], depth = new byte[cells], thin = new byte[cells], flags = new byte[cells];
        int[] rgb = new int[cells], elapsed = new int[cells], life = new int[cells];
        int n = 0;
        double sx = (double) fromW / toW, sy = (double) fromH / toH;
        for (int ty = 0; ty < toH; ty++) {
            double y0 = ty * sy, y1 = (ty + 1) * sy;
            for (int tx = 0; tx < toW; tx++) {
                double x0 = tx * sx, x1 = (tx + 1) * sx;
                double covered = 0, units = 0, depthSum = 0, ageSum = 0, bestShare = 0;
                int best = -1, colour = 0;
                for (int y = (int) Math.floor(y0); y < Math.min(fromH, (int) Math.ceil(y1)); y++) {
                    double oy = Math.min(y1, y + 1) - Math.max(y0, y);
                    if (oy <= 0) continue;
                    for (int x = (int) Math.floor(x0); x < Math.min(fromW, (int) Math.ceil(x1)); x++) {
                        double ox = Math.min(x1, x + 1) - Math.max(x0, x);
                        int k = ox <= 0 ? -1 : at[y * fromW + x];
                        if (k < 0) continue;
                        double share = ox * oy;
                        covered += share;
                        depthSum += share * p.depth()[k];
                        ageSum += share * p.elapsed()[k];
                        double brought = share * p.depth()[k];
                        colour = units == 0 ? p.rgb()[k] : colour == p.rgb()[k] ? colour
                                : mix.mix(colour, p.rgb()[k], (float) (brought / (units + brought)));
                        units += brought;
                        if (share > bestShare || (share == bestShare && p.depth()[k] > p.depth()[best])) {
                            bestShare = share;
                            best = k;
                        }
                    }
                }
                double half = PAINTED_SHARE * sx * sy;
                if (best < 0 || covered < half - SAME_SHARE) continue;
                if (covered <= half + SAME_SHARE && ((tx + ty) & 1) != 0) continue;
                index[n] = (short) (ty * toW + tx);
                tone[n] = p.tone()[best];
                depth[n] = (byte) Math.max(1, Math.min(MAX_DEPTH, Math.round(depthSum / covered)));
                thin[n] = p.thin()[best];
                flags[n] = p.flags()[best];
                rgb[n] = colour;
                elapsed[n] = (int) Math.min(Integer.MAX_VALUE, Math.round(ageSum / covered));
                life[n] = p.life()[best];
                n++;
            }
        }
        return new SavedTile.Pixels(Arrays.copyOf(index, n), Arrays.copyOf(tone, n), Arrays.copyOf(depth, n),
                Arrays.copyOf(thin, n), Arrays.copyOf(flags, n), Arrays.copyOf(rgb, n), Arrays.copyOf(elapsed, n),
                Arrays.copyOf(life, n));
    }
}
