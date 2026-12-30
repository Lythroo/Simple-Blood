package com.simpleblood.held;

/** One face of a held item in the item's own model space, with the texels that are really drawn. */
final class HeldQuad {
    private static final int MAX_SIDE = 64;

    final float[] p;
    final int layer;
    final float nx, ny, nz;
    final int pw, ph;
    final boolean[] drawn;

    private HeldQuad(float[] p, int layer, float nx, float ny, float nz, int pw, int ph, boolean[] drawn) {
        this.p = p;
        this.layer = layer;
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.pw = pw;
        this.ph = ph;
        this.drawn = drawn;
    }

    /** Corners in {@code p} (x, y, z each); {@code u} and {@code v} run 0 to 1 over the sprite. Null for a face without area. */
    static HeldQuad of(float[] p, float[] u, float[] v, int layer, SpriteAlpha alpha) {
        float ax = p[3] - p[0], ay = p[4] - p[1], az = p[5] - p[2];
        float bx = p[9] - p[0], by = p[10] - p[1], bz = p[11] - p[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1.0e-9f) return null;
        int pw = side(u[1] - u[0], v[1] - v[0], alpha), ph = side(u[3] - u[0], v[3] - v[0], alpha);
        boolean[] drawn = new boolean[pw * ph];
        boolean any = false;
        for (int y = 0; y < ph; y++) {
            for (int x = 0; x < pw; x++) {
                float a = (x + 0.5f) / pw, b = (y + 0.5f) / ph;
                boolean on = alpha.drawnAt(u[0] + (u[1] - u[0]) * a + (u[3] - u[0]) * b, v[0] + (v[1] - v[0]) * a + (v[3] - v[0]) * b);
                drawn[y * pw + x] = on;
                any |= on;
            }
        }
        return any ? new HeldQuad(p, layer, nx / len, ny / len, nz / len, pw, ph, drawn) : null;
    }

    private static int side(float du, float dv, SpriteAlpha alpha) {
        float texels = Math.max(Math.abs(du) * alpha.width(), Math.abs(dv) * alpha.height());
        return Math.max(1, Math.min(MAX_SIDE, Math.round(texels)));
    }

    /** The middle of a texel, in model space. */
    float at(int axis, int x, int y) {
        float a = (x + 0.5f) / pw, b = (y + 0.5f) / ph;
        return p[axis] + (p[3 + axis] - p[axis]) * a + (p[9 + axis] - p[axis]) * b;
    }
}
