package com.simpleblood.held;

import com.mojang.blaze3d.platform.NativeImage;
import com.simpleblood.surface.Pixels;

import java.util.ArrayList;
import java.util.List;

/** Paints an item's blood spots onto its faces: one small patch of texture for each face that has any. */
final class HeldPainter {
    private static final float CELL = 0.5f / 16f;
    private static final float WOBBLE = 1.25f;

    /** Where a face's blood lies in the item's part of the texture. */
    record Patch(HeldQuad quad, int x, int y) {}

    private HeldPainter() {}

    static List<Patch> paint(HeldModel model, List<Spot> spots, int now, float opacity, NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) Pixels.setAbgr(image, x, y, 0);
        List<Patch> patches = new ArrayList<>();
        int atX = 0, atY = 0, rowHeight = 0;
        for (HeldQuad q : model.quads) {
            List<Spot> near = near(q, spots);
            if (near.isEmpty()) continue;
            int[] pixels = pixels(q, near, now, opacity);
            if (pixels == null) continue;
            if (atX + q.pw > image.getWidth()) {
                atX = 0;
                atY += rowHeight + 1;
                rowHeight = 0;
            }
            if (atY + q.ph > image.getHeight()) {
                com.simpleblood.Tally.count("held.full");
                break;
            }
            for (int i = 0; i < pixels.length; i++) Pixels.setAbgr(image, atX + i % q.pw, atY + i / q.pw, pixels[i]);
            patches.add(new Patch(q, atX, atY));
            atX += q.pw + 1;
            rowHeight = Math.max(rowHeight, q.ph);
        }
        return patches;
    }

    private static List<Spot> near(HeldQuad q, List<Spot> spots) {
        List<Spot> out = new ArrayList<>(0);
        for (Spot s : spots) {
            boolean apart = false;
            float reach = s.radius * WOBBLE + CELL;
            for (int axis = 0; axis < 3 && !apart; axis++) {
                float lo = Math.min(Math.min(q.p[axis], q.p[3 + axis]), Math.min(q.p[6 + axis], q.p[9 + axis]));
                float hi = Math.max(Math.max(q.p[axis], q.p[3 + axis]), Math.max(q.p[6 + axis], q.p[9 + axis]));
                float at = axis == 0 ? s.x : axis == 1 ? s.y : s.z;
                apart = at < lo - reach || at > hi + reach;
            }
            if (!apart) out.add(s);
        }
        return out;
    }

    private static int[] pixels(HeldQuad q, List<Spot> near, int now, float opacity) {
        int[] out = null;
        for (int i = 0; i < q.drawn.length; i++) {
            if (!q.drawn[i]) continue;
            int px = i % q.pw, py = i / q.pw;
            float x = cell(q.at(0, px, py)), y = cell(q.at(1, px, py)), z = cell(q.at(2, px, py));
            float ragged = noise(x, y, z);
            Spot top = null;
            float topDepth = 0;
            for (Spot s : near) {
                float dx = x - s.x, dy = y - s.y, dz = z - s.z;
                float edge = s.radius * (WOBBLE - 0.5f + 0.5f * ragged);
                float d2 = dx * dx + dy * dy + dz * dz;
                if (d2 >= edge * edge) continue;
                float depth = 1 - (float) Math.sqrt(d2) / edge;
                if (top == null || s.born > top.born || s.born == top.born && depth > topDepth) {
                    top = s;
                    topDepth = depth;
                }
            }
            if (top == null) continue;
            if (out == null) out = new int[q.drawn.length];
            out[i] = colour(top, topDepth, ragged, now, opacity);
        }
        return out;
    }

    private static int colour(Spot s, float depth, float ragged, int now, float opacity) {
        float age = s.age(now);
        float dry = Math.max(0f, Math.min(1f, (age - 0.35f) / 0.35f));
        float tone = (0.86f + 0.28f * ragged) * (1f - 0.16f * dry) * (1f - 0.08f * depth);
        float alpha = opacity * (0.7f + 0.3f * Math.min(1f, depth * 2));
        if (age > 0.75f) alpha *= 1f - Math.min(1f, (age - 0.75f) / 0.25f);
        return Pixels.packAbgr(byteOf(((s.colour >> 16) & 0xFF) * tone), byteOf(((s.colour >> 8) & 0xFF) * tone),
                byteOf((s.colour & 0xFF) * tone), byteOf(alpha * 255));
    }

    private static float cell(float v) {
        return ((float) Math.floor(v / CELL + 1.0e-3f) + 0.5f) * CELL;
    }

    private static float noise(float x, float y, float z) {
        double n = Math.sin(x * 206.4 + y * 1251.2 + z * 603.2) * 43758.5453;
        return (float) (n - Math.floor(n));
    }

    private static int byteOf(float v) {
        return Math.max(0, Math.min(255, (int) v));
    }
}
