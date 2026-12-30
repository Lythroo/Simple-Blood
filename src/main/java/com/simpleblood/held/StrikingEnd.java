package com.simpleblood.held;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/** Finds the end of an item that hits: the part farthest from the hand, in the pose the model gives itself. */
final class StrikingEnd {
    private static final float FAR = 0.9f;
    private static final float CLEAN_GRIP = 0.25f;
    private static final double TOWARDS_TIP = 1.3;

    private StrikingEnd() {}

    /** For every point (x, y, z each), how likely blood lands there: 0 at the grip, 1 at the striking end. */
    static float[] weights(float[] points, int[] layers, List<Matrix4f> inHand) {
        int n = points.length / 3;
        Vector3f[] held = new Vector3f[n];
        float far = 0;
        for (int i = 0; i < n; i++) {
            held[i] = inHand.get(layers[i]).transformPosition(points[i * 3], points[i * 3 + 1], points[i * 3 + 2], new Vector3f());
            far = Math.max(far, held[i].length());
        }
        Vector3f tip = new Vector3f();
        for (Vector3f h : held) if (h.length() >= far * FAR) tip.add(h);
        float[] out = new float[n];
        if (tip.lengthSquared() < 1.0e-12f) {
            java.util.Arrays.fill(out, 1f);
            return out;
        }
        tip.normalize();
        float reach = 1.0e-6f;
        for (Vector3f h : held) reach = Math.max(reach, h.dot(tip));
        for (int i = 0; i < n; i++) {
            float along = (held[i].dot(tip) / reach - CLEAN_GRIP) / (1 - CLEAN_GRIP);
            out[i] = (float) Math.pow(Math.max(0f, Math.min(1f, along)), TOWARDS_TIP);
        }
        return out;
    }
}
