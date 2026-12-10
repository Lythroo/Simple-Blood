//? if >=26.1 && <26.2 {
package com.simpleblood.particle;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;

final class CloudPipeline {
    private CloudPipeline() {}

    private static RenderPipeline pipeline;

    static RenderPipeline get() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(com.simpleblood.Ids.mod("pipeline/underwater"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withShaderDefine("PER_FACE_LIGHTING")
                    .withSampler("Sampler1")
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
                    .build();
        }
        return pipeline;
    }
}
//?}

//? if >=26.2 && <26.3 {
/*package com.simpleblood.particle;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;

/^*
 * The game pipeline for see-through entities ({@code RenderPipelines.ENTITY_TRANSLUCENT}) rebuilt
 * for {@link UnderwaterParticles}: the same, except that it writes no depth.
 ^/
final class CloudPipeline {
    private CloudPipeline() {}

    private static RenderPipeline pipeline;

    static RenderPipeline get() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(com.simpleblood.Ids.mod("pipeline/underwater"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withShaderDefine("PER_FACE_LIGHTING")
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
                    .build();
        }
        return pipeline;
    }
}
*///?}

//? if >=26.3 && <26.4 {
/*package com.simpleblood.particle;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;

/^*
 * The game pipeline for see-through entities ({@code RenderPipelines.ENTITY_TRANSLUCENT}) rebuilt
 * for {@link UnderwaterParticles}: the same, except that it writes no depth.
 ^/
final class CloudPipeline {
    private CloudPipeline() {}

    private static RenderPipeline pipeline;

    static RenderPipeline get() {
        if (pipeline == null) {
            pipeline = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(com.simpleblood.Ids.mod("pipeline/underwater"))
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withShaderDefine("PER_FACE_LIGHTING")
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
                    .build();
        }
        return pipeline;
    }
}
*///?}

//? if >=26.4 {
/*package com.simpleblood.particle;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;

/^*
 * The game pipeline for see-through entities ({@code EntityRenderPipelineVariant.TRANSLUCENT})
 * rebuilt for {@link UnderwaterParticles}: the same, except that it writes no depth. 26.4 builds
 * entity pipelines from variants, so this is a variant of its own. With improved transparency
 * the game's own OIT stages draw it, as they did before 26.4.
 ^/
final class CloudPipeline {
    private CloudPipeline() {}

    private static final EntityRenderPipelineVariant UNDERWATER = new EntityRenderPipelineVariant(
            "simpleblood_underwater",
            new ColorTargetState(BlendFunction.TRANSLUCENT),
            // Written depth would cut the water surface out wherever it lies behind a cloud.
            new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false),
            EntityRenderPipelineVariant.Lighting.PER_FACE,
            false, // OIT: the game's own stages, see get(OitStage)
            true,
            true,
            false,
            false, false, false, false, false);

    /^* The plain pipeline (no improved transparency). ^/
    static RenderPipeline get() {
        return RenderPipelines.entity(new RenderPipelines.EntityParameters(UNDERWATER, null));
    }

    /^* The pipeline for an OIT stage, or the plain one for a null stage. ^/
    static RenderPipeline get(OitStage stage) {
        if (stage == null) return get();
        return RenderPipelines.entity(new RenderPipelines.EntityParameters(EntityRenderPipelineVariant.TRANSLUCENT, stage));
    }
}
*///?}
