package com.simpleblood.held;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if <26.4 {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}
import net.minecraft.resources.Identifier;

/** One texture with a page for each bloody item that is in view. */
final class HeldTexture {
    static final Identifier ID = com.simpleblood.Ids.mod("held_blood");
    static final int PAGE = 256;
    private static final int PAGES_PER_ROW = 2;
    static final int PAGES = PAGES_PER_ROW * PAGES_PER_ROW;
    static final int SIZE = PAGE * PAGES_PER_ROW;

    private static HeldTexture instance;

    private final NativeImage canvas = new NativeImage(PAGE, PAGE, true);
    //? if <26.4 {
    private final DynamicTexture texture;
    //?} else {
    /*private final net.minecraft.client.renderer.texture.TextureResources texture;
    *///?}

    private HeldTexture() {
        //? if <=1.21.1 {
        /*texture = new DynamicTexture(SIZE, SIZE, true);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
        *///?} elif <26.4 {
        texture = new DynamicTexture(() -> "simpleblood held items", SIZE, SIZE, true);
        Minecraft.getInstance().getTextureManager().register(ID, texture);
        //?} else {
        /*try (NativeImage blank = new NativeImage(SIZE, SIZE, true)) {
            texture = net.minecraft.client.renderer.texture.TextureResources.from2dImage(() -> "simpleblood held items", blank);
        }
        Minecraft.getInstance().getTextureManager().registerProvider(ID,
                new net.minecraft.client.renderer.texture.ExternalTextureProvider(new Handle(texture), texture::dumpContents));
        *///?}
    }

    //? if >=26.4 {
    /*private record Handle(net.minecraft.client.renderer.texture.TextureResources resources)
            implements net.minecraft.client.renderer.texture.TextureHandle {
        @Override
        public com.mojang.renderpearl.api.textures.GpuTextureView textureView() {
            return resources.textureView();
        }

        @Override
        public com.mojang.renderpearl.api.textures.GpuSampler sampler() {
            return resources.sampler();
        }
    }
    *///?}

    static HeldTexture get() {
        if (instance == null) instance = new HeldTexture();
        return instance;
    }

    /** The page being painted; {@link #upload} copies it into the texture. */
    NativeImage canvas() {
        return canvas;
    }

    static int x(int page) {
        return page % PAGES_PER_ROW * PAGE;
    }

    static int y(int page) {
        return page / PAGES_PER_ROW * PAGE;
    }

    void upload(int page) {
        //? if <=1.21.1 {
        /*texture.bind();
        canvas.upload(0, x(page), y(page), 0, 0, PAGE, PAGE, false, false);
        *///?} elif <26.2 {
        com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder()
                .writeToTexture(texture.getTexture(), canvas, 0, 0, x(page), y(page), PAGE, PAGE, 0, 0);
        //?} elif <26.4 {
        /*com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder()
                .writeToTexture(texture.getTexture(), canvas, 0, 0, x(page), y(page));
        *///?} else {
        /*canvas.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(),
                texture.texture(), 0, 0, x(page), y(page));
        *///?}
    }

    static Object renderType() {
        //? if <=1.21.1 {
        /*return net.minecraft.client.renderer.RenderType.entityTranslucent(ID);
        *///?} else {
        return net.minecraft.client.renderer.rendertype.RenderTypes.entityTranslucent(ID);
        //?}
    }
}
