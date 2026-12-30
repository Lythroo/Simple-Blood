package com.simpleblood.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.surface.BloodCanvasAtlas;
import com.simpleblood.surface.SurfaceRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/** Blood on the player's bare arm in first person, painted on the arm's own model like blood on mobs. */
public final class ArmBlood {
    private ArmBlood() {}

    private static final int NOBODY = -1;
    private static final int PIXELS_PER_SPOT = 5;
    private static final double SLEEVE_REACH = 0.05;
    private static final RandomSource RNG = RandomSource.create();

    private record Splash(int spots, int colour, int life) {}

    private static MobCoat coat;
    private static final List<Splash> WAITING = new ArrayList<>();
    private static int now;

    public static void splash(int spots, int colour, int life) {
        if (WAITING.size() < 8) WAITING.add(new Splash(spots, colour, life));
    }

    public static boolean any() {
        return coat != null || !WAITING.isEmpty();
    }

    /** The quads of blood for an arm drawn with this pose; the sleeve may be a part of its own. */
    private static List<MobBlood.Quad> quads(PoseStack pose, Object texture, int light, ModelPart... parts) {
        List<ModelFacesOfMob.Face> faces = new ArrayList<>();
        MobTextures.Alpha alpha = MobTextures.of(texture);
        for (ModelPart part : parts) faces.addAll(ModelFacesOfMob.collectModel(part, pose));
        for (ModelFacesOfMob.Face f : faces) f.alpha = alpha;
        if (faces.isEmpty()) return List.of();
        if (coat == null) coat = new MobCoat(NOBODY, 0);
        PoseStack shoulder = new PoseStack();
        shoulder.last().pose().set(pose.last().pose());
        parts[0].translateAndRotate(shoulder);
        if (!WAITING.isEmpty()) {
            org.joml.Vector3f from = shoulder.last().pose().getTranslation(new org.joml.Vector3f());
            for (Splash s : WAITING) for (int i = 0; i < s.spots(); i++) land(faces, from, s);
            WAITING.clear();
        }
        return MobBlood.quadsOf(coat, faces, light, now);
    }

    private static void land(List<ModelFacesOfMob.Face> faces, org.joml.Vector3f shoulder, Splash s) {
        ModelFacesOfMob.Face hit = null;
        net.minecraft.world.phys.Vec3 at = null;
        double best = -1;
        // The best of a few tries lies towards the hand.
        for (int i = 0; i < 4; i++) {
            ModelFacesOfMob.Face f = faces.get(RNG.nextInt(faces.size()));
            net.minecraft.world.phys.Vec3 p = f.at(RNG.nextDouble(), RNG.nextDouble());
            double d = p.distanceToSqr(shoulder.x, shoulder.y, shoulder.z);
            if (d > best) {
                best = d;
                hit = f;
                at = p;
            }
        }
        // The skin and the sleeve over it take the same blood, so it shows with or without a sleeve there.
        for (ModelFacesOfMob.Face f : faces) {
            if (f.nx * hit.nx + f.ny * hit.ny + f.nz * hit.nz < 0.9f) continue;
            double[] on = f.locate(at.x, at.y, at.z);
            if (on == null || Math.abs(on[2]) > SLEEVE_REACH) continue;
            double a = Math.max(0, Math.min(1, on[0])), b = Math.max(0, Math.min(1, on[1]));
            stain(coat.face(f), f, a, b, s);
        }
    }

    private static void stain(MobFace canvas, ModelFacesOfMob.Face f, double a, double b, Splash s) {
        int x = Math.min(canvas.pw - 1, (int) (f.sAt(a, b) * canvas.pw)), y = Math.min(canvas.ph - 1, (int) (f.tAt(a, b) * canvas.ph));
        for (int i = 0; i < PIXELS_PER_SPOT; i++) {
            if (canvas.inside(x, y)) canvas.add(x, y, 1 + RNG.nextInt(3), s.colour(), now, s.life(), RNG);
            if (RNG.nextBoolean()) x += RNG.nextBoolean() ? 1 : -1;
            else y += RNG.nextBoolean() ? 1 : -1;
        }
    }

    public static void tick(int tick, int wash) {
        now = tick;
        if (coat == null) return;
        BloodCanvasAtlas atlas = BloodCanvasAtlas.get();
        coat.wash = wash;
        coat.age(now, atlas);
        float opacity = SimpleBloodClient.getConfig().surfaces.opacity / 100f;
        for (MobFace f : coat.faces.values()) if (f.dirty || f.slot < 0 || now % 20 == 0) f.refresh(atlas, now, opacity);
        if (coat.isEmpty()) coat = null;
    }

    public static void clear() {
        WAITING.clear();
        if (coat == null) return;
        coat.dispose(BloodCanvasAtlas.exists() ? BloodCanvasAtlas.get() : null);
        coat = null;
    }

    //? if >=1.21.11 {
    public static void submit(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, int light, Object texture, ModelPart arm) {
        if (!any()) return;
        List<MobBlood.Quad> quads = quads(pose, texture, light, arm);
        if (quads.isEmpty()) return;
        collector.order(1).submitCustomGeometry(new PoseStack(), (net.minecraft.client.renderer.rendertype.RenderType) SurfaceRenderer.renderType(),
                (p, buffer) -> MobBlood.draw(quads, p, buffer));
    }
    //?} else {
    /*public static void render(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, int light, Object texture, ModelPart arm, ModelPart sleeve) {
        if (!any()) return;
        List<MobBlood.Quad> quads = quads(pose, texture, light, arm, sleeve);
        if (quads.isEmpty()) return;
        VertexConsumer buffer = buffers.getBuffer((net.minecraft.client.renderer.RenderType) SurfaceRenderer.renderType());
        MobBlood.draw(quads, new PoseStack().last(), buffer);
    }
    *///?}
}
