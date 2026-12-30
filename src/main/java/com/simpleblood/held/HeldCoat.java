package com.simpleblood.held;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/** The blood on one item in the player's inventory. */
final class HeldCoat {
    private static final int MAX_SPOTS = 48;
    private static final int REPAINT_TICKS = 20;
    static final int NO_PAGE = -1;

    /** {@code most} is the share of the striking end that may be covered, from 0 to 1. */
    private record Splash(int spots, float most, int colour, int life) {}

    final Item item;
    int missingTicks;
    int lastDrawn = -1000;
    int page = NO_PAGE;
    HeldModel model;
    List<HeldPainter.Patch> patches = List.of();

    private final List<Spot> spots = new ArrayList<>();
    private final List<Splash> waiting = new ArrayList<>();
    private boolean dirty;
    private int paintedAt;

    HeldCoat(Item item) {
        this.item = item;
    }

    void splash(int count, float most, int colour, int life) {
        waiting.add(new Splash(count, most, colour, life));
    }

    boolean isEmpty() {
        return spots.isEmpty() && waiting.isEmpty();
    }

    /** The item is drawn with another model now; its spots stay where they are. */
    void model(HeldModel now) {
        model = now;
        patches = List.of();
        dirty = true;
    }

    /** Dries, washes and lands waiting blood. */
    void tick(int now, int wash, RandomSource rng) {
        for (Spot s : spots) s.born -= wash;
        dirty |= spots.removeIf(s -> s.age(now) >= 1f);
        if (model != null && !waiting.isEmpty()) {
            for (Splash splash : waiting) land(splash, now, rng);
            waiting.clear();
        }
    }

    private void land(Splash splash, int now, RandomSource rng) {
        for (int i = 0; i < splash.spots(); i++) {
            float[] at = model.pick(rng);
            if (at == null) return;
            float pixels = (0.6f + rng.nextFloat()) * (rng.nextFloat() < 0.25f ? 1.7f : 1f);
            spots.add(new Spot(at, pixels / 16f, splash.colour(), now, (int) (splash.life() * (0.85f + rng.nextFloat() * 0.3f))));
        }
        while (spots.size() > MAX_SPOTS || spots.size() > 1 && model.covered(spots, rng) > splash.most()) spots.remove(0);
        dirty = true;
    }

    void repaintSoon() {
        dirty = true;
    }

    void repaint(int now, float opacity) {
        if (model == null || !dirty && now - paintedAt < REPAINT_TICKS) return;
        dirty = false;
        paintedAt = now;
        HeldTexture texture = HeldTexture.get();
        patches = HeldPainter.paint(model, spots, now, opacity, texture.canvas());
        texture.upload(page);
        com.simpleblood.Tally.count("held.painted");
    }
}
