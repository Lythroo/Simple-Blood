package com.simpleblood.compat;

import com.simpleblood.EntityIds;
import com.simpleblood.SimpleBlood;
import com.simpleblood.geom.OrientedBox;
import com.simpleblood.mob.MobBlood;
import com.simpleblood.mob.RagdollBodies;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

public final class RealisticDeath {

    private RealisticDeath() {}

    public static final String MOD = "realisticdeath";

    private static final String CLIENT = "dev.realisticdeath.client.";

    private static boolean looked;
    private static List<?> bodies;
    private static Field owner, frames, bony;
    private static Method lerped, lightAt;
    private static Method collector, basePose;
    private static Field pieces, severed, pieceLimb, pieceSide;
    private static Method pieceEnds;
    private static boolean piecesReadable;

    private static final Map<Object, Integer> BODY_IDS = new java.util.WeakHashMap<>();
    private static final Map<Object, Integer> COAT_IDS = new java.util.WeakHashMap<>();
    private static int nextBodyId = 1;

    private static final float[] HEAD = {0, -4, 0, 4, 4, 4};
    private static final float[] TORSO = {0, 6, 0, 4, 6, 2};
    private static final float[] RIGHT_ARM = {-1, 4, 0, 2, 6, 2};
    private static final float[] LEFT_ARM = {1, 4, 0, 2, 6, 2};
    private static final float[] LEG = {0, 6, 0, 2, 6, 2};
    private static final float[] BONE_ARM = {0, 4, 0, 1, 6, 1};
    private static final float[] BONE_LEG = {0, 6, 0, 1, 6, 1};
    private static final float PIXEL = 1 / 16f;

    public static boolean available() {
        if (!looked) {
            looked = true;
            if (com.simpleblood.Platform.modIds().contains(MOD)) lookUp();
        }
        return bodies != null;
    }

    private static void lookUp() {
        try {
            ClassLoader cl = RealisticDeath.class.getClassLoader();
            Class<?> manager = Class.forName(CLIENT + "RagdollManager", false, cl);
            Class<?> ragdoll = Class.forName(CLIENT + "Ragdoll", false, cl);
            Class<?> gfx = Class.forName(CLIENT + "Gfx", false, cl);
            owner = open(ragdoll.getDeclaredField("owner"));
            frames = open(ragdoll.getDeclaredField("frames"));
            bony = open(ragdoll.getDeclaredField("bony"));
            if (!LivingEntity.class.isAssignableFrom(owner.getType()) || !Map.class.isAssignableFrom(frames.getType())
                    || bony.getType() != boolean.class) {
                throw new NoSuchFieldException("Ragdoll's fields have other types");
            }
            lerped = open(ragdoll.getDeclaredMethod("lerped", float.class));
            lightAt = open(ragdoll.getDeclaredMethod("light", lerped.getReturnType()));
            collector = open(gfx.getDeclaredMethod("collector"));
            basePose = open(gfx.getDeclaredMethod("basePose"));
            //? if >=1.21.11 {
            if (lightAt.getReturnType() != int.class || !net.minecraft.client.renderer.SubmitNodeCollector.class.isAssignableFrom(collector.getReturnType())
                    || basePose.getReturnType() != com.mojang.blaze3d.vertex.PoseStack.class) {
                throw new NoSuchMethodException("Ragdoll or Gfx methods have other types");
            }
            //?} else {
            /*if (true) throw new UnsupportedOperationException("made for Minecraft 26.3");
            *///?}
            if (!(open(manager.getDeclaredField("BODIES")).get(null) instanceof List<?> list)) throw new IllegalStateException("no body list");
            try {
                Class<?> piece = Class.forName(CLIENT + "SeveredLimb", false, cl);
                pieces = open(ragdoll.getDeclaredField("pieces"));
                severed = open(ragdoll.getDeclaredField("severed"));
                pieceLimb = open(piece.getDeclaredField("limb"));
                pieceSide = open(piece.getDeclaredField("side"));
                pieceEnds = open(piece.getDeclaredMethod("lerped", float.class));
                piecesReadable = severed.getType() == boolean[].class && pieceLimb.getType() == int.class
                        && pieceSide.getType() == org.joml.Vector3d.class && pieceEnds.getReturnType() == org.joml.Vector3d[].class;
            } catch (Throwable t) {
                piecesReadable = false;
            }
            bodies = list;
            SimpleBlood.LOGGER.info("Realistic Death found: its bodies bleed and keep the blood");
        } catch (Throwable t) {
            bodies = null;
            SimpleBlood.LOGGER.warn("Realistic Death found, but not a version Simple Blood knows; its bodies will not bleed ({})", t.toString());
        }
    }

    private static <T extends java.lang.reflect.AccessibleObject> T open(T member) {
        member.setAccessible(true);
        return member;
    }

    private static void disable(Throwable t) {
        if (bodies == null) return;
        bodies = null;
        //? if >=1.21.11 {
        com.simpleblood.mob.RagdollCoats.cancel();
        //?}
        SimpleBlood.LOGGER.warn("Realistic Death bodies not readable any more; they bleed no more ({})", t.toString());
    }

    //? if >=1.21.11 {
    public static void drawing(Object ragdoll) {
        if (!available()) return;
        try {
            if (!(owner.get(ragdoll) instanceof LivingEntity mob)) return;
            int coat = coatIdOf(ragdoll, mob);
            if (coat >= 0) com.simpleblood.mob.RagdollCoats.begin(coat);
        } catch (Throwable t) {
            disable(t);
        }
    }

    public static void drawn(Object ragdoll, float partialTick) {
        if (!com.simpleblood.mob.RagdollCoats.catching()) return;
        if (bodies == null) {
            com.simpleblood.mob.RagdollCoats.cancel();
            return;
        }
        try {
            int light = (Integer) lightAt.invoke(ragdoll, lerped.invoke(ragdoll, partialTick));
            com.simpleblood.mob.RagdollCoats.finishInto((net.minecraft.client.renderer.SubmitNodeCollector) collector.invoke(null),
                    (com.mojang.blaze3d.vertex.PoseStack) basePose.invoke(null), light);
        } catch (Throwable t) {
            disable(t);
        }
    }
    //?}

    private static int coatIdOf(Object ragdoll, LivingEntity mob) {
        int ownerId = EntityIds.of(mob);
        Integer coat = COAT_IDS.get(ragdoll);
        if (coat == null) {
            coat = ownerId;
            COAT_IDS.put(ragdoll, coat);
        }
        if (coat >= 0 && coat == ownerId) {
            ClientLevel level = net.minecraft.client.Minecraft.getInstance().level;
            Entity now = level == null ? null : level.getEntity(ownerId);
            if (now != null && now != mob && now instanceof LivingEntity living && !living.isDeadOrDying()) {
                coat = MobBlood.detachCoat(ownerId);
                COAT_IDS.put(ragdoll, coat);
            }
        }
        return coat;
    }

    private interface Visitor {
        void body(Object ragdoll, LivingEntity mob, OrientedBox[] boxes);
    }

    private static void forEachBody(ClientLevel level, Visitor visit) {
        if (level == null || !available()) return;
        try {
            for (Object r : bodies) {
                if (!(owner.get(r) instanceof LivingEntity mob) || mob.level() != level) continue;
                if (!(frames.get(r) instanceof Map<?, ?> drawn) || drawn.isEmpty()) continue;
                boolean bones = bony.getBoolean(r);
                List<OrientedBox> boxes = new java.util.ArrayList<>(drawn.size() + 2);
                for (Map.Entry<?, ?> e : drawn.entrySet()) {
                    float[] shape = shapeOf(String.valueOf(e.getKey()), bones);
                    if (shape != null && e.getValue() instanceof org.joml.Vector3d[] frame && frame.length == 4) add(boxes, boxOf(frame, shape));
                }
                if (piecesReadable) addUnframed(r, drawn, bones, boxes);
                if (!boxes.isEmpty()) visit.body(r, mob, boxes.toArray(new OrientedBox[0]));
            }
        } catch (Throwable t) {
            disable(t);
        }
    }

    static void bodies(ClientLevel level, List<RagdollBodies.Body> out) {
        forEachBody(level, (r, mob, boxes) -> {
            Integer coat = COAT_IDS.get(r);
            RagdollBodies.Body b = RagdollBodies.body(MOD, idOf(r), null, coat == null ? EntityIds.of(mob) : coat, boxes);
            if (b != null) out.add(b);
        });
    }

    static void collect(ClientLevel level, Map<OtherRagdolls.Key, OtherRagdolls.Body> out) {
        forEachBody(level, (r, mob, boxes) -> {
            Vec3[] at = null;
            try {
                if (lerped.invoke(r, 1f) instanceof org.joml.Vector3d[] p && p.length > 0) {
                    at = new Vec3[p.length];
                    for (int i = 0; i < p.length; i++) at[i] = p[i] == null ? null : new Vec3(p[i].x, p[i].y, p[i].z);
                }
            } catch (ReflectiveOperationException e) {
                at = null;
            }
            if (at == null) {
                at = new Vec3[boxes.length];
                for (int i = 0; i < boxes.length; i++) at[i] = boxes[i] == null ? null : new Vec3(boxes[i].cx, boxes[i].cy, boxes[i].cz);
            }
            out.put(new OtherRagdolls.Key(MOD, idOf(r)), new OtherRagdolls.Body(at, mob));
        });
    }

    private static void add(List<OrientedBox> boxes, OrientedBox box) {
        if (box != null) boxes.add(box);
    }

    private static final int[][] LIMB_POINTS = {{0, 5}, {1, 6}, {2, 7}, {3, 8}};
    private static final String[] LIMB_PARTS = {"LEFT_ARM", "RIGHT_ARM", "LEFT_LEG", "RIGHT_LEG"};
    private static final double LIMB_HALF = 2 * PIXEL;

    private static void addUnframed(Object r, Map<?, ?> drawn, boolean bones, List<OrientedBox> boxes) throws ReflectiveOperationException {
        if (pieces.get(r) instanceof List<?> cut) {
            for (Object piece : cut) {
                int limb = pieceLimb.getInt(piece);
                if (!(pieceEnds.invoke(piece, 1f) instanceof org.joml.Vector3d[] ends) || ends.length < 2) continue;
                org.joml.Vector3d side = (org.joml.Vector3d) pieceSide.get(piece);
                org.joml.Vector3d up = limb == 4 ? new org.joml.Vector3d(ends[1]).sub(ends[0]) : new org.joml.Vector3d(ends[0]).sub(ends[1]);
                if (up.lengthSquared() < 1.0e-12) continue;
                up.normalize();
                org.joml.Vector3d left = perpendicular(side, up);
                org.joml.Vector3d[] frame = {ends[0], left, up, new org.joml.Vector3d(left).cross(up)};
                float[] shape = shapeOf(limb == 4 ? "HEAD" : limb >= 0 && limb < 4 ? LIMB_PARTS[limb] : "", bones);
                if (shape != null) add(boxes, boxOf(frame, shape));
            }
        }
        if (!(severed.get(r) instanceof boolean[] off)) return;
        org.joml.Vector3d[] points = null;
        for (int l = 0; l < LIMB_PARTS.length && l < off.length; l++) {
            if (off[l] || containsPart(drawn, LIMB_PARTS[l])) continue;
            if (points == null) {
                if (!(lerped.invoke(r, 1f) instanceof org.joml.Vector3d[] p) || p.length < 9) return;
                points = p;
            }
            add(boxes, segment(points[LIMB_POINTS[l][0]], points[LIMB_POINTS[l][1]]));
        }
    }

    private static boolean containsPart(Map<?, ?> drawn, String part) {
        for (Object k : drawn.keySet()) if (part.equals(String.valueOf(k))) return true;
        return false;
    }

    private static org.joml.Vector3d perpendicular(org.joml.Vector3d ref, org.joml.Vector3d axis) {
        org.joml.Vector3d v = new org.joml.Vector3d(ref).fma(-ref.dot(axis), axis);
        if (v.lengthSquared() < 0.04) v.set(1, 0, 0).fma(-axis.x, axis);
        return v.normalize();
    }

    private static OrientedBox segment(org.joml.Vector3d a, org.joml.Vector3d b) {
        org.joml.Vector3d up = new org.joml.Vector3d(b).sub(a);
        double length = up.length();
        if (length < 1.0e-6) return null;
        up.div(length);
        org.joml.Vector3d x = perpendicular(new org.joml.Vector3d(1, 0, 0), up);
        org.joml.Vector3d z = new org.joml.Vector3d(x).cross(up);
        org.joml.Quaterniond q = new org.joml.Matrix3d(x, up, z).getNormalizedRotation(new org.joml.Quaterniond());
        try {
            return new OrientedBox((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2, q.x, q.y, q.z, q.w,
                    LIMB_HALF, length / 2 + LIMB_HALF, LIMB_HALF);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static int idOf(Object ragdoll) {
        return BODY_IDS.computeIfAbsent(ragdoll, r -> nextBodyId++);
    }

    private static float[] shapeOf(String part, boolean bones) {
        return switch (part) {
            case "HEAD" -> HEAD;
            case "BODY" -> TORSO;
            case "RIGHT_ARM" -> bones ? BONE_ARM : RIGHT_ARM;
            case "LEFT_ARM" -> bones ? BONE_ARM : LEFT_ARM;
            case "RIGHT_LEG", "LEFT_LEG" -> bones ? BONE_LEG : LEG;
            default -> null;
        };
    }

    private static OrientedBox boxOf(org.joml.Vector3d[] frame, float[] s) {
        org.joml.Vector3d o = frame[0], x = frame[1], up = frame[2], z = frame[3];
        double mx = s[0] * PIXEL, my = s[1] * PIXEL, mz = s[2] * PIXEL;
        double cx = o.x + x.x * mx - up.x * my - z.x * mz;
        double cy = o.y + x.y * mx - up.y * my - z.y * mz;
        double cz = o.z + x.z * mx - up.z * my - z.z * mz;
        org.joml.Quaterniond q = new org.joml.Matrix3d(x, up, z).getNormalizedRotation(new org.joml.Quaterniond());
        try {
            return new OrientedBox(cx, cy, cz, q.x, q.y, q.z, q.w, s[3] * PIXEL, s[4] * PIXEL, s[5] * PIXEL);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
