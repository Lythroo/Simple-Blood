package com.simpleblood.held;

import com.mojang.blaze3d.platform.NativeImage;
import com.simpleblood.mixin.SpriteContentsAccessor;
import com.simpleblood.surface.Pixels;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Which texels of a sprite are drawn. Read from the loaded texture, so a resource pack's own art counts. */
record SpriteAlpha(int width, int height, boolean[] opaque) {
    private static final int SEEN = 26;

    static SpriteAlpha of(TextureAtlasSprite sprite) {
        SpriteContents contents = sprite.contents();
        int w = Math.max(1, contents.width()), h = Math.max(1, contents.height());
        NativeImage image = ((SpriteContentsAccessor) contents).simpleblood$originalImage();
        if (image == null || image.getWidth() < w || image.getHeight() < h) return new SpriteAlpha(w, h, null);
        boolean[] opaque = new boolean[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) opaque[y * w + x] = Pixels.alpha(image, x, y) >= SEEN;
        return new SpriteAlpha(w, h, opaque);
    }

    boolean drawnAt(float u, float v) {
        if (opaque == null) return true;
        int x = Math.max(0, Math.min(width - 1, (int) Math.floor(u * width)));
        int y = Math.max(0, Math.min(height - 1, (int) Math.floor(v * height)));
        return opaque[y * width + x];
    }
}
