package com.simpleblood.held;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simpleblood.compat.ShaderPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Follows the game while it draws a held item and draws the item's blood on top. The hooks call, in
 * order: {@link #holding}, {@link #begin}, {@link #layer} for each layer of the model, {@link #end}, {@link #released}.
 */
public final class HeldDraw {
    private HeldDraw() {}

    private static HeldCoat coat;
    private static Matrix4f hand;
    private static final List<List<?>> QUADS = new ArrayList<>();
    private static final List<Matrix4f> POSES = new ArrayList<>();
    private static final List<Matrix3f> NORMALS = new ArrayList<>();

    /** The player's own hand is about to draw what it holds. */
    public static void holding(InteractionHand which) {
        LocalPlayer player = Minecraft.getInstance().player;
        coat = player == null || ShaderPacks.inShadowPass() ? null : HeldBlood.coatIn(player, which);
    }

    public static void holding(int entityId, HumanoidArm arm) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.getId() != entityId) return;
        holding(arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
    }

    public static void released() {
        coat = null;
        hand = null;
    }

    public static void begin(PoseStack pose) {
        if (coat == null) return;
        hand = new Matrix4f(pose.last().pose());
        QUADS.clear();
        POSES.clear();
        NORMALS.clear();
    }

    public static boolean reading() {
        return hand != null;
    }

    public static void layer(PoseStack pose, List<?> quads) {
        if (hand == null || quads.isEmpty()) return;
        QUADS.add(quads);
        POSES.add(new Matrix4f(pose.last().pose()));
        NORMALS.add(new Matrix3f(pose.last().normal()));
    }

    /** The item is drawn. Hands the blood to {@code draw}, which picks the moment to run it. */
    public static void end(int light, java.util.function.Consumer<BiConsumer<PoseStack.Pose, VertexConsumer>> draw) {
        if (hand == null) return;
        Matrix4f from = hand;
        hand = null;
        if (QUADS.isEmpty() || !HeldBlood.inView(coat)) return;
        long signature = HeldModel.signatureOf(QUADS);
        if (coat.model == null || coat.model.signature != signature) {
            Matrix4f toHand = from.invert();
            List<Matrix4f> inHand = new ArrayList<>();
            for (Matrix4f m : POSES) inHand.add(new Matrix4f(toHand).mul(m));
            coat.model(new HeldModel(signature, HeldFaces.read(QUADS), inHand));
            com.simpleblood.Tally.count("held.model");
        }
        if (coat.patches.isEmpty()) return;
        List<HeldPainter.Patch> patches = coat.patches;
        List<Matrix4f> poses = List.copyOf(POSES);
        List<Matrix3f> normals = List.copyOf(NORMALS);
        int page = coat.page;
        draw.accept((pose, buffer) -> draw(patches, poses, normals, page, light, pose, buffer));
        com.simpleblood.Tally.add("held.quads", patches.size());
    }

    private static void draw(List<HeldPainter.Patch> patches, List<Matrix4f> poses, List<Matrix3f> normals, int page, int light,
                             PoseStack.Pose pose, VertexConsumer buffer) {
        Vector3f at = new Vector3f(), n = new Vector3f();
        float texel = 1f / HeldTexture.SIZE;
        for (HeldPainter.Patch patch : patches) {
            HeldQuad q = patch.quad();
            if (q.layer >= poses.size()) continue;
            Matrix4f m = poses.get(q.layer);
            normals.get(q.layer).transform(n.set(q.nx, q.ny, q.nz)).normalize();
            float u0 = (HeldTexture.x(page) + patch.x()) * texel, v0 = (HeldTexture.y(page) + patch.y()) * texel;
            float u1 = u0 + q.pw * texel, v1 = v0 + q.ph * texel;
            for (int k = 0; k < 4; k++) {
                m.transformPosition(q.p[k * 3], q.p[k * 3 + 1], q.p[k * 3 + 2], at);
                at.fma(0.0008f + at.length() * 0.0003f, n);
                vertex(buffer, pose, at, k == 1 || k == 2 ? u1 : u0, k >= 2 ? v1 : v0, light, n);
            }
        }
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vector3f at, float u, float v, int light, Vector3f n) {
        //? if 1.20.1 {
        /*buffer.vertex(pose.pose(), at.x, at.y, at.z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), n.x, n.y, n.z).endVertex();
        *///?} else {
        buffer.addVertex(pose, at.x, at.y, at.z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
        //?}
    }

    //? if >=1.21.11 {
    public static void submit(net.minecraft.client.renderer.SubmitNodeCollector collector, int light) {
        end(light, draw -> collector.order(1).submitCustomGeometry(new PoseStack(),
                (net.minecraft.client.renderer.rendertype.RenderType) HeldTexture.renderType(), draw::accept));
    }
    //?} else {
    /*public static void render(net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        end(light, draw -> {
            // Item buffers are drawn last, so the item has to be on screen before its blood.
            if (buffers instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource own) {
                own.endBatch(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
                own.endBatch(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet());
                own.endBatch(net.minecraft.client.renderer.Sheets.translucentItemSheet());
            }
            draw.accept(new PoseStack().last(), buffers.getBuffer((net.minecraft.client.renderer.RenderType) HeldTexture.renderType()));
        });
    }

    /^* Every face of a baked model, in the order the game draws them. ^/
    public static List<?> facesOf(net.minecraft.client.resources.model.BakedModel model) {
        List<net.minecraft.client.renderer.block.model.BakedQuad> out = new ArrayList<>();
        net.minecraft.util.RandomSource rng = net.minecraft.util.RandomSource.create();
        for (net.minecraft.core.Direction side : net.minecraft.core.Direction.values()) {
            rng.setSeed(42L);
            out.addAll(model.getQuads(null, side, rng));
        }
        rng.setSeed(42L);
        out.addAll(model.getQuads(null, null, rng));
        return out;
    }
    *///?}
}
