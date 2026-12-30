package com.simpleblood.held;

/** A spot of blood on an item, in the item's model space, so it stays put when the model's texture or face count changes. */
final class Spot {
    final float x, y, z, radius;
    final int colour;
    final int life;
    int born;

    Spot(float[] at, float radius, int colour, int born, int life) {
        this.x = at[0];
        this.y = at[1];
        this.z = at[2];
        this.radius = radius;
        this.colour = colour;
        this.born = born;
        this.life = life;
    }

    float age(int now) {
        return (now - born) / (float) Math.max(1, life);
    }
}
