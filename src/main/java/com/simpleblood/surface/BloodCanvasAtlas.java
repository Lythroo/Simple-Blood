package com.simpleblood.surface;

import com.simpleblood.SimpleBlood;
import com.simpleblood.compat.IrisPbr;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
//? if <26.4 {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}
import net.minecraft.resources.Identifier;

import java.util.ArrayDeque;
import java.util.Deque;

public final class BloodCanvasAtlas {

    public static final Identifier ATLAS_ID = com.simpleblood.Ids.mod("surface_blood_atlas");

    public static final int TILE = 16;
    private static final int GUTTER = 1;
    private static final int SLOT = TILE + GUTTER * 2;
    public static final int SIZE = 1024;
    private static final int SLOTS_PER_ROW = SIZE / SLOT;
    public static final int CAPACITY = SLOTS_PER_ROW * SLOTS_PER_ROW;

    private static BloodCanvasAtlas instance;

    private final AtlasTexture texture;
    private final SpecularTexture specular;
    private final NativeImage clear = new NativeImage(TILE, TILE, true);
    private final Deque<Integer> freeSlots = new ArrayDeque<>();
    private int nextUnused = 0;

    private BloodCanvasAtlas() {
        this.texture = new AtlasTexture();
        //? if >=26.4 {
        /*        Minecraft.getInstance().getTextureManager().registerProvider(ATLAS_ID,
                new net.minecraft.client.renderer.texture.ExternalTextureProvider(texture, texture::dump));
        *///?} else {
        Minecraft.getInstance().getTextureManager().register(ATLAS_ID, texture);
        //?}
        SpecularTexture spec = IrisPbr.present() ? new SpecularTexture() : null;
        if (spec != null && !IrisPbr.registerSpecular(AtlasTexture.class, spec)) {
            spec.release();
            spec = null;
        }
        this.specular = spec;
        SimpleBlood.LOGGER.info("Surface blood atlas created ({}x{}, {} tile slots)", SIZE, SIZE, CAPACITY);
    }

    public static BloodCanvasAtlas get() {
        if (instance == null) {
            instance = new BloodCanvasAtlas();
        }
        return instance;
    }

    public static boolean exists() {
        return instance != null;
    }

    public boolean wantsSpecular() {
        return specular != null;
    }

    public int acquireSlot() {
        Integer reused = freeSlots.pollFirst();
        if (reused != null) return reused;
        if (nextUnused < CAPACITY) return nextUnused++;
        return -1;
    }

    public void releaseSlot(int slot) {
        if (slot < 0) return;
        write(texture, clear, slotX(slot), slotY(slot), TILE, TILE);
        if (specular != null) write(specular, clear, slotX(slot), slotY(slot), TILE, TILE);
        freeSlots.addLast(slot);
    }

    public void upload(int slot, NativeImage image, NativeImage spec) {
        write(texture, image, slotX(slot), slotY(slot), image.getWidth(), image.getHeight());
        if (specular != null && spec != null) {
            write(specular, spec, slotX(slot), slotY(slot), spec.getWidth(), spec.getHeight());
        }
    }

    private static int slotX(int slot) { return (slot % SLOTS_PER_ROW) * SLOT + GUTTER; }
    private static int slotY(int slot) { return (slot / SLOTS_PER_ROW) * SLOT + GUTTER; }

    public static float u0(int slot) { return slotX(slot) / (float) SIZE; }
    public static float v0(int slot) { return slotY(slot) / (float) SIZE; }
    public static float texel() { return 1.0f / SIZE; }

    //? if >=26.4 {
    /*private static void write(CanvasTexture target, NativeImage image, int x, int y, int w, int h) {
    *///?} else {
    private static void write(DynamicTexture target, NativeImage image, int x, int y, int w, int h) {
    //?}
        //? if <=1.21.1 {
        /*target.bind();
        image.upload(0, x, y, 0, 0, w, h, false, false);
        *///?} elif <26.2 {
        com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder()
                .writeToTexture(target.getTexture(), image, 0, 0, x, y, w, h, 0, 0);
        //?} elif <26.4 {
        /*com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder()
                .writeToTexture(target.getTexture(), image, 0, 0, x, y);
        *///?} else {
        /*        image.writeToGpuTexture(com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder(),
                target.getTexture(), 0, 0, x, y);
        *///?}
    }

    //? if <=1.21.1 {
    /*/^* The colour atlas. A class of its own: Iris looks up PBR loaders by exact texture class. ^/
    static final class AtlasTexture extends DynamicTexture {
        AtlasTexture() {
            super(SIZE, SIZE, true);
        }

        @Override
        public void reset(net.minecraft.client.renderer.texture.TextureManager manager,
                          net.minecraft.server.packs.resources.ResourceManager resources,
                          net.minecraft.resources.Identifier id, java.util.concurrent.Executor executor) {
            manager.register(id, this);
        }
    }

    /^*
     * The specular twin. Iris closes the textures its PBR loaders hand over on every shader
     * reload, which would free this one under the atlas, so {@code close()} is ignored; the
     * atlas lives as long as the game.
     ^/
    static final class SpecularTexture extends DynamicTexture {
        SpecularTexture() {
            super(SIZE, SIZE, true);
        }

        @Override
        public void close() {
        }

        void release() {
            super.close();
        }
    }
    *///?} elif <26.4 {
    static final class AtlasTexture extends DynamicTexture {
        AtlasTexture() {
            super(() -> "simpleblood surface atlas", SIZE, SIZE, true);
        }
    }

    static final class SpecularTexture extends DynamicTexture {
        SpecularTexture() {
            super(() -> "simpleblood surface specular", SIZE, SIZE, true);
        }

        @Override
        public void close() {
        }

        void release() {
            super.close();
        }
    }
    //?} else {
    /*/^*
     * A texture of the atlas's size that the mod fills itself. 26.4 dropped DynamicTexture: such
     * a texture is now a plain handle, registered through an ExternalTextureProvider, which the
     * texture manager never frees. Not closeable, so Iris (which closes the textures its PBR
     * loaders hand over on every shader reload) cannot free it either; see release().
     ^/
    abstract static class CanvasTexture implements net.minecraft.client.renderer.texture.TextureHandle {
        private final net.minecraft.client.renderer.texture.TextureResources resources;

        CanvasTexture(String label) {
            // Starts fully transparent, from a zeroed image, as the dynamic texture did.
            try (NativeImage blank = new NativeImage(SIZE, SIZE, true)) {
                this.resources = net.minecraft.client.renderer.texture.TextureResources.from2dImage(() -> label, blank);
            }
        }

        @Override
        public com.mojang.renderpearl.api.textures.GpuTextureView textureView() {
            return resources.textureView();
        }

        @Override
        public com.mojang.renderpearl.api.textures.GpuSampler sampler() {
            return resources.sampler();
        }

        com.mojang.renderpearl.api.textures.GpuTexture getTexture() {
            return resources.texture();
        }

        /^* For the game's texture dump (F3 + S). ^/
        void dump(Identifier id, java.nio.file.Path dir) {
            resources.dumpContents(id, dir);
        }

        void release() {
            resources.close();
        }
    }

    /^* The colour atlas. A class of its own: Iris looks up PBR loaders by exact texture class. ^/
    static final class AtlasTexture extends CanvasTexture {
        AtlasTexture() {
            super("simpleblood surface atlas");
        }
    }

    /^* The specular twin, owned by the atlas and alive as long as the game. ^/
    static final class SpecularTexture extends CanvasTexture {
        SpecularTexture() {
            super("simpleblood surface specular");
        }
    }
    *///?}
}
