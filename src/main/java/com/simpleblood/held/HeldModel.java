package com.simpleblood.held;

import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;

import java.util.List;

/** The model an item is drawn with right now: its faces, and where on them blood may land. */
final class HeldModel {
    private static final int SAMPLES = 128;

    final long signature;
    final List<HeldQuad> quads;
    private final float[] points;
    private final double[] upTo;

    HeldModel(long signature, List<HeldQuad> quads, List<Matrix4f> inHand) {
        this.signature = signature;
        this.quads = quads;
        int n = 0;
        for (HeldQuad q : quads) for (boolean on : q.drawn) if (on) n++;
        points = new float[n * 3];
        int[] layers = new int[n];
        int i = 0;
        for (HeldQuad q : quads) {
            for (int t = 0; t < q.drawn.length; t++) {
                if (!q.drawn[t]) continue;
                for (int axis = 0; axis < 3; axis++) points[i * 3 + axis] = q.at(axis, t % q.pw, t / q.pw);
                layers[i++] = q.layer;
            }
        }
        float[] weights = StrikingEnd.weights(points, layers, inHand);
        upTo = new double[n];
        double sum = 0;
        for (int k = 0; k < n; k++) upTo[k] = sum += weights[k];
    }

    /** The same faces give the same number; another model for the item (a drawn bow, a worn blade) gives another. */
    static long signatureOf(List<List<?>> layers) {
        long h = 17;
        for (List<?> quads : layers) {
            h = h * 31 + quads.size();
            for (Object q : quads) h = h * 31 + System.identityHashCode(q);
        }
        return h;
    }

    /** Roughly how much of the end that gets bloody is under these spots, from 0 to 1. */
    float covered(List<Spot> spots, RandomSource rng) {
        int under = 0;
        for (int i = 0; i < SAMPLES; i++) {
            float[] at = pick(rng);
            if (at == null) return 0;
            for (Spot s : spots) {
                float dx = at[0] - s.x, dy = at[1] - s.y, dz = at[2] - s.z;
                if (dx * dx + dy * dy + dz * dz < s.radius * s.radius) {
                    under++;
                    break;
                }
            }
        }
        return under / (float) SAMPLES;
    }

    /** A random spot for blood, or null when the item has none. */
    float[] pick(RandomSource rng) {
        if (upTo.length == 0 || upTo[upTo.length - 1] <= 0) return null;
        int at = java.util.Arrays.binarySearch(upTo, rng.nextDouble() * upTo[upTo.length - 1]);
        if (at < 0) at = -at - 1;
        at = Math.min(at, upTo.length - 1);
        return new float[]{points[at * 3], points[at * 3 + 1], points[at * 3 + 2]};
    }
}
