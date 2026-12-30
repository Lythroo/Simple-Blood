package com.simpleblood.held;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Reads the faces the game is about to draw for an item. The only file here that knows each version's quads. */
final class HeldFaces {
    private HeldFaces() {}

    static List<HeldQuad> read(List<List<?>> layers) {
        List<HeldQuad> out = new ArrayList<>();
        Map<TextureAtlasSprite, SpriteAlpha> alphas = new IdentityHashMap<>();
        for (int layer = 0; layer < layers.size(); layer++) {
            for (Object quad : layers.get(layer)) {
                HeldQuad q = read(quad, layer, alphas);
                if (q != null) out.add(q);
            }
        }
        return out;
    }

    private static HeldQuad read(Object quad, int layer, Map<TextureAtlasSprite, SpriteAlpha> alphas) {
        float[] p = new float[12], u = new float[4], v = new float[4];
        //? if <=1.21.1 {
        /*net.minecraft.client.renderer.block.model.BakedQuad q = (net.minecraft.client.renderer.block.model.BakedQuad) quad;
        TextureAtlasSprite sprite = q.getSprite();
        int[] data = q.getVertices();
        int stride = data.length / 4;
        for (int k = 0; k < 4; k++) {
            for (int axis = 0; axis < 3; axis++) p[k * 3 + axis] = Float.intBitsToFloat(data[k * stride + axis]);
            u[k] = Float.intBitsToFloat(data[k * stride + 4]);
            v[k] = Float.intBitsToFloat(data[k * stride + 5]);
        }
        *///?} else {
        //? if <26.1 {
        /*net.minecraft.client.renderer.block.model.BakedQuad q = (net.minecraft.client.renderer.block.model.BakedQuad) quad;
        TextureAtlasSprite sprite = q.sprite();
        *///?} else {
        net.minecraft.client.resources.model.geometry.BakedQuad q = (net.minecraft.client.resources.model.geometry.BakedQuad) quad;
        TextureAtlasSprite sprite = q.materialInfo().sprite();
        //?}
        for (int k = 0; k < 4; k++) {
            org.joml.Vector3fc at = q.position(k);
            p[k * 3] = at.x();
            p[k * 3 + 1] = at.y();
            p[k * 3 + 2] = at.z();
            u[k] = net.minecraft.client.model.geom.builders.UVPair.unpackU(q.packedUV(k));
            v[k] = net.minecraft.client.model.geom.builders.UVPair.unpackV(q.packedUV(k));
        }
        //?}
        float u0 = sprite.getU0(), v0 = sprite.getV0();
        float du = Math.max(1.0e-6f, sprite.getU1() - u0), dv = Math.max(1.0e-6f, sprite.getV1() - v0);
        for (int k = 0; k < 4; k++) {
            u[k] = (u[k] - u0) / du;
            v[k] = (v[k] - v0) / dv;
        }
        return HeldQuad.of(p, u, v, layer, alphas.computeIfAbsent(sprite, SpriteAlpha::of));
    }
}
