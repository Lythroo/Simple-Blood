package com.simpleblood.particle;

import com.simpleblood.api.BloodType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

import java.util.List;

/** The textures another mod gave the pieces of its blood type, out of the particle atlas. */
final class PieceSprites {

    private PieceSprites() {}

    /** One of the type's own textures, or null if it has none. */
    static TextureAtlasSprite pick(BloodType type, RandomSource random) {
        List<Identifier> own = type == null ? List.of() : type.pieces();
        if (own.isEmpty()) return null;
        return Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas
                ? atlas.getSprite(own.get(random.nextInt(own.size()))) : null;
    }
}
