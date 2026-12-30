package com.simpleblood.mob;

import com.simpleblood.addon.MobRules;
import com.simpleblood.addon.Rule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simpleblood.BloodColor;
import com.simpleblood.BloodKind;
import com.simpleblood.BloodParticles;
import com.simpleblood.ClientBloodParticleSpawner;
import com.simpleblood.HitContext;
import com.simpleblood.SimpleBlood;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.SimpleBloodConfig;
import com.simpleblood.api.event.BloodEvents;
import com.simpleblood.api.event.LandOnBodyEvent;
import com.simpleblood.particle.BloodParticle;
import com.simpleblood.surface.BloodCanvasAtlas;
import com.simpleblood.surface.SurfaceRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class MobBlood {
    private MobBlood() {}

    private static final Map<Integer, MobCoat> COATS = new HashMap<>();
    static final boolean RAGDOLL_MODELS = com.simpleblood.Platform.modIds().contains("ragdollified")
            || com.simpleblood.Platform.modIds().contains("saros_ragdoll")
            || com.simpleblood.Platform.modIds().contains(com.simpleblood.compat.RealisticDeath.MOD);
    private static final RandomSource RNG = RandomSource.create();
    private static final int MAX_COATS = 96;
    private static int now;
    private static ClientLevel lastLevel;

    private static SimpleBloodConfig.MobCoatSettings settings() {
        return SimpleBloodClient.getConfig().mobCoat;
    }

    static MobCoat coatOf(int entityId) {
        return COATS.get(entityId);
    }

    static int now() {
        return now;
    }

    static final Object UNBOUND = new Object();

    private static Object liveKeyOf(MobCoat coat, Map<Long, Object> shapes, ModelFacesOfMob.Face face) {
        Object key = face.shape == 0 ? null : shapes.get(face.shape);
        if (key != null || face.form == 0 || face.key == null) return key;
        Object known = coat.bound.get(face.key);
        if (known != null) return known == UNBOUND ? null : known;
        Object found = byForm(coat, face, face.form);
        if (found == null && face.texForm != 0) found = byForm(coat, face, face.texForm);
        coat.bound.put(face.key, found == null ? UNBOUND : found);
        com.simpleblood.Tally.count(found == null ? "coat.ragdoll.unbound" : "coat.ragdoll.bound");
        return found;
    }

    private static Object byForm(MobCoat coat, ModelFacesOfMob.Face face, long form) {
        List<Object> candidates = (coat.forms.isEmpty() ? ModelShapes.formsOf(coat.type, coat.baby) : coat.forms).get(form);
        if (candidates == null || candidates.isEmpty()) return null;
        Object free = null;
        int left = 0;
        for (Object c : candidates) {
            if (coat.bound.containsValue(c)) continue;
            free = c;
            left++;
        }
        if (left <= 1) return free;
        if (coat.lastFaces == null) return null;
        double cx = 0, cy = 0, cz = 0;
        for (int k = 0; k < 4; k++) {
            cx += face.wx(k) / 4;
            cy += face.wy(k) / 4;
            cz += face.wz(k) / 4;
        }
        Object best = null;
        double bestD = Double.POSITIVE_INFINITY;
        for (ModelFacesOfMob.Face alive : coat.lastFaces) {
            if (alive.form != form && alive.texForm != form || coat.bound.containsValue(alive.key) || !candidates.contains(alive.key)) continue;
            double ax = 0, ay = 0, az = 0;
            for (int k = 0; k < 4; k++) {
                ax += alive.wx(k) / 4;
                ay += alive.wy(k) / 4;
                az += alive.wz(k) / 4;
            }
            double d = (ax - cx) * (ax - cx) + (ay - cy) * (ay - cy) + (az - cz) * (az - cz);
            if (d < bestD) {
                bestD = d;
                best = alive.key;
            }
        }
        return best;
    }

    private static Map<Long, Object> shapesOf(MobCoat coat) {
        return coat.shapes.isEmpty() ? ModelShapes.of(coat.type, coat.baby) : coat.shapes;
    }

    static void drawPosed(MobCoat coat, List<ModelFacesOfMob.Face> posed, float[] fade, PoseStack.Pose pose, VertexConsumer vc, Vec3 camera, int light) {
        coat.onRagdoll = now;
        com.simpleblood.Tally.count("coat.ragdoll");
        if (com.simpleblood.Tally.ON) {
            List<ModelFacesOfMob.Face> shown = shown(posed, fade);
            if (!shown.isEmpty()) coat.ragdollPieces.put(posed.get(0).key, shown);
        }
        RagdollSurfaces.publish(coat.entityId, posed, fade, now);
        List<Quad> quads = prepare(coat, posed, fade, camera, light);
        if (!quads.isEmpty()) draw(quads, pose, vc);
    }

    private static List<ModelFacesOfMob.Face> shown(List<ModelFacesOfMob.Face> posed, float[] fade) {
        if (fade == null) return posed;
        List<ModelFacesOfMob.Face> out = new ArrayList<>(posed.size());
        for (int i = 0; i < posed.size(); i++) if (fade[i] > 0f) out.add(posed.get(i));
        return out;
    }

    public static boolean has(int entityId) {
        return COATS.containsKey(entityId);
    }

    private static int nextDetachedId = 0x7F000000;

    public static int detachCoat(int entityId) {
        MobCoat coat = COATS.remove(entityId);
        if (coat == null) return -1;
        int id = nextDetachedId++;
        coat.entityId = id;
        COATS.put(id, coat);
        com.simpleblood.Tally.count("coat.detached");
        return id;
    }

    public static void hit(LivingEntity entity, HitContext ctx) {
        splat(entity, ctx, false);
    }

    public static void death(LivingEntity entity, HitContext ctx) {
        splat(entity, ctx, true);
        MobCoat coat = COATS.get(entity.getId());
        if (coat == null && catchesDrops() && com.simpleblood.compat.PhysicsModRagdolls.anyRagdollMod()
                && takesBlood(entity) && COATS.size() < MAX_COATS) {
            coat = new MobCoat(entity.getId(), colourOf(entity));
            coat.model(entity);
            coat.lastPos = entity.position();
            coat.lastSeen = now;
            coat.texture = textureOf(entity);
            COATS.put(entity.getId(), coat);
            com.simpleblood.Tally.count("coat.ragdoll.empty");
        }
        if (coat != null) coat.onRagdoll = now;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object textureOf(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getEntity(entityId) instanceof LivingEntity e ? textureOf(e) : null;
    }

    private static Object textureOf(LivingEntity e) {
        try {
            if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof net.minecraft.client.renderer.entity.LivingEntityRenderer r) {
                //? if >=1.21.11 {
                return r.getTextureLocation((net.minecraft.client.renderer.entity.state.LivingEntityRenderState) r.createRenderState(e, 1f));
                //?} else {
                /*return r.getTextureLocation(e);
                *///?}
            }
        } catch (Throwable t) {
        }
        return null;
    }

    private static void splat(LivingEntity e, HitContext ctx, boolean death) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || !cfg.mobCoat.enabled || !takesBlood(e)) return;
        if (SimpleBlood.bloodKindOf(e) != BloodKind.LIQUID || !SimpleBlood.shouldEntityTransformToStains(e)) return;
        MobCoat coat = COATS.get(e.getId());
        if (coat == null) {
            if (COATS.size() >= MAX_COATS) return;
            coat = new MobCoat(e.getId(), colourOf(e));
            coat.model(e);
            COATS.put(e.getId(), coat);
        } else {
            coat.colour = colourOf(e);
        }
        float amount = Math.max(0, cfg.mobCoat.amount) / 100f;
        if (amount <= 0) return;
        com.simpleblood.Tally.count("coat.splat");
        coat.lastPos = e.position();
        float damage = ctx != null ? ctx.damage : 4f;
        float size = Math.max(0.5f, Math.min(1.6f, 0.6f + damage / 10f)) * amount * (death ? 1.25f : 1f);
        int units = death || damage >= 8 ? 4 : damage >= 4 ? 3 : 2;
        HitContext.Weapon weapon = ctx != null && cfg.weaponFlavourEnabled() ? ctx.style : HitContext.Weapon.NONE;
        Vec3 base = e.position();
        Vec3 centre = base.add(0, e.getBbHeight() * 0.55, 0);
        if (ctx != null && ctx.direction != null && ctx.weapon == HitContext.Weapon.EXPLOSION) {
            for (int i = 0; i < 3; i++) {
                Vec3 dir = ctx.direction.add((RNG.nextDouble() - 0.5) * 0.7, (RNG.nextDouble() - 0.5) * 0.6,
                        (RNG.nextDouble() - 0.5) * 0.7).normalize();
                Vec3 at = centre.subtract(dir.scale(e.getBbWidth() * 0.5));
                coat.pending.add(new MobCoat.Splat(at.subtract(base), dir, HitContext.Weapon.NONE, size * 0.8f, units, now));
            }
            com.simpleblood.Tally.count("coat.blast");
        } else if (ctx != null && ctx.direction != null && weapon != HitContext.Weapon.EXPLOSION && weapon != HitContext.Weapon.FALL) {
            Vec3 at = ctx.wound != null ? ctx.wound : centre.subtract(ctx.direction.scale(e.getBbWidth() * 0.5));
            if (weapon == HitContext.Weapon.SPEAR && (damage >= 5 || ctx.crit || death)) {
                Vec3 exit = ctx.exitPoint();
                exit = new Vec3(exit.x, at.y, exit.z);
                coat.pending.add(new MobCoat.Splat(exit.subtract(base), ctx.direction.scale(-1), HitContext.Weapon.NONE,
                        size * 0.6f, units, now));
                com.simpleblood.Tally.count("coat.exit");
            }
            coat.pending.add(new MobCoat.Splat(at.subtract(base), ctx.direction, weapon, size, units, now));
        } else {
            for (int i = 0; i < 3; i++) {
                double a = RNG.nextDouble() * Math.PI * 2;
                Vec3 dir = new Vec3(Math.cos(a), -0.3 + RNG.nextDouble() * 0.4, Math.sin(a)).normalize();
                Vec3 at = centre.subtract(dir.scale(e.getBbWidth() * 0.5));
                coat.pending.add(new MobCoat.Splat(at.subtract(base), dir, HitContext.Weapon.NONE, size * 0.7f, units, now));
            }
        }
    }

    public static int coatPixels(int entityId) {
        MobCoat coat = COATS.get(entityId);
        if (coat == null) return 0;
        int n = 0;
        for (MobFace f : coat.faces.values()) n += f.count;
        return n;
    }

    public static List<String> describeCoat(int entityId) {
        MobCoat coat = COATS.get(entityId);
        List<String> out = new ArrayList<>();
        if (coat == null) return out;
        ClientLevel level = Minecraft.getInstance().level;
        Entity e = level == null ? null : level.getEntity(entityId);
        Vec3 feet = e == null ? Vec3.ZERO : e.position();
        for (Map.Entry<Object, MobFace> m : coat.faces.entrySet()) {
            if (m.getValue().count == 0) continue;
            ModelFacesOfMob.Face drawn = null;
            if (coat.lastFaces != null) for (ModelFacesOfMob.Face f : coat.lastFaces) if (f.key.equals(m.getKey())) { drawn = f; break; }
            if (drawn == null) {
                out.add(String.format(java.util.Locale.ROOT, "%3d px  not drawn  (%s)", m.getValue().count, m.getKey()));
                continue;
            }
            Vec3 c = drawn.at(0.5, 0.5);
            Vec3 g = new Vec3(drawn.wx(1) - drawn.wx(0), drawn.wy(1) - drawn.wy(0), drawn.wz(1) - drawn.wz(0))
                    .cross(new Vec3(drawn.wx(3) - drawn.wx(0), drawn.wy(3) - drawn.wy(0), drawn.wz(3) - drawn.wz(0))).normalize();
            out.add(String.format(java.util.Locale.ROOT, "%3d px  at (%+.2f %+.2f %+.2f)  facing (%+.2f %+.2f %+.2f)  wound (%+.2f %+.2f %+.2f)  %dx%d%s",
                    m.getValue().count, c.x - feet.x, c.y - feet.y, c.z - feet.z, drawn.wnx, drawn.wny, drawn.wnz,
                    g.x, g.y, g.z, drawn.pw, drawn.ph, ""));
            StringBuilder corners = new StringBuilder("        corners");
            for (int k = 0; k < 4; k++) {
                corners.append(String.format(java.util.Locale.ROOT, " (%+.3f %+.3f %+.3f | %.4f %.4f)",
                        drawn.wx(k) - feet.x, drawn.wy(k) - feet.y, drawn.wz(k) - feet.z, drawn.u[k], drawn.v[k]));
            }
            out.add(corners.toString());
        }
        return out;
    }

    public static int coatStrokes(int entityId) {
        MobCoat coat = COATS.get(entityId);
        return coat == null ? 0 : coat.strokes;
    }

    public static long seeThroughTexelsForTests(LivingEntity e) {
        Object texture = textureOf(e);
        if (texture == null) return -1;
        MobTextures.Alpha alpha = MobTextures.of(texture);
        if (alpha == null) return 0;
        long holes = 0;
        for (boolean drawn : alpha.opaque()) if (!drawn) holes++;
        return holes;
    }

    public static long[] auditRagdollCoatForTests(int entityId, double maxOff) {
        long[] r = new long[4];
        MobCoat coat = COATS.get(entityId);
        if (coat == null || coat.ragdollPieces.isEmpty()) return r;
        List<ModelFacesOfMob.Face> all = new ArrayList<>();
        for (List<ModelFacesOfMob.Face> piece : coat.ragdollPieces.values()) all.addAll(piece);
        Map<Object, ModelFacesOfMob.Face> byKey = new java.util.HashMap<>();
        for (ModelFacesOfMob.Face f : all) byKey.putIfAbsent(f.key, f);
        com.simpleblood.geom.QuadSurface drawn = RagdollSurfaces.surfaceOf(all, null);
        for (Map.Entry<Object, MobFace> e : coat.faces.entrySet()) {
            MobFace canvas = e.getValue();
            if (canvas.count == 0) continue;
            ModelFacesOfMob.Face f = byKey.get(e.getKey());
            for (int y = 0; y < canvas.ph; y++) {
                for (int x = 0; x < canvas.pw; x++) {
                    if (canvas.depthAt(x, y) <= 0) continue;
                    if (f == null) {
                        r[3]++;
                        continue;
                    }
                    r[0]++;
                    double fx = (x + 0.5) / canvas.pw, fy = (y + 0.5) / canvas.ph;
                    double[] ab = f.edgeWeights(fx, fy);
                    if (!f.drawnAt(ab[0], ab[1])) r[1]++;
                    Vec3 p = f.at(fx, fy);
                    if (drawn.distanceToDrawn(p.x, p.y, p.z, 16) > maxOff) r[2]++;
                }
            }
        }
        return r;
    }

    public static long[] ragdollCoverageForTests(int entityId) {
        long[] r = new long[4];
        MobCoat coat = COATS.get(entityId);
        if (coat == null) return r;
        Map<Object, ModelFacesOfMob.Face> byKey = new java.util.HashMap<>();
        for (List<ModelFacesOfMob.Face> piece : coat.ragdollPieces.values()) for (ModelFacesOfMob.Face f : piece) byKey.putIfAbsent(f.key, f);
        for (ModelFacesOfMob.Face f : byKey.values()) {
            MobFace canvas = coat.faces.get(f.key);
            boolean up = f.wny > 0.5f;
            for (int y = 0; y < f.ph; y++) {
                for (int x = 0; x < f.pw; x++) {
                    double[] ab = f.edgeWeights((x + 0.5) / f.pw, (y + 0.5) / f.ph);
                    if (!f.drawnAt(ab[0], ab[1])) continue;
                    boolean stained = canvas != null && canvas.pw == f.pw && canvas.ph == f.ph && canvas.depthAt(x, y) > 0;
                    r[2]++;
                    if (stained) r[3]++;
                    if (!up) continue;
                    r[0]++;
                    if (stained) r[1]++;
                }
            }
        }
        return r;
    }

    public static Vec3 drawnFacesCentreForTests(int entityId) {
        MobCoat coat = COATS.get(entityId);
        if (coat == null || coat.lastFaces == null || coat.lastFaces.isEmpty()) return null;
        double x = 0, y = 0, z = 0;
        for (ModelFacesOfMob.Face f : coat.lastFaces) {
            Vec3 c = f.at(0.5, 0.5);
            x += c.x;
            y += c.y;
            z += c.z;
        }
        int n = coat.lastFaces.size();
        return new Vec3(x / n, y / n, z / n);
    }

    public static Vec3 ragdollFacesCentreForTests(int entityId) {
        MobCoat coat = COATS.get(entityId);
        if (coat == null || coat.ragdollPieces.isEmpty()) return null;
        double x = 0, y = 0, z = 0;
        int n = 0;
        for (List<ModelFacesOfMob.Face> piece : coat.ragdollPieces.values()) {
            for (ModelFacesOfMob.Face f : piece) {
                Vec3 c = f.at(0.5, 0.5);
                x += c.x;
                y += c.y;
                z += c.z;
                n++;
            }
        }
        return n == 0 ? null : new Vec3(x / n, y / n, z / n);
    }

    public static int coatUnits(int entityId) {
        MobCoat coat = COATS.get(entityId);
        if (coat == null) return 0;
        int n = 0;
        for (MobFace f : coat.faces.values()) {
            for (int y = 0; y < f.ph; y++) for (int x = 0; x < f.pw; x++) n += f.depthAt(x, y);
        }
        return n;
    }

    public static int corpseCount() {
        return CORPSES.size();
    }

    public static boolean watching(int entityId) {
        return COATS.containsKey(entityId) || WoundAnchors.wants(entityId) || CORPSES.containsKey(entityId)
                || ModelShapes.wanted(entityId);
    }

    private static final class Corpse {
        int age;
        final int colour;
        Vec3 pos;
        float width, height;
        List<Vec3> low;
        List<Vec3> seeds;
        int bled;
        int goneFor;
        long ghostSeen = -1000;
        Vec3 lowCentre;
        Vec3 tickCentre;
        int stillTicks;

        Corpse(LivingEntity e, int colour) {
            this.colour = colour;
            this.pos = e.position();
            this.width = e.getBbWidth();
            this.height = e.getBbHeight();
        }
    }

    private static final int SETTLE_TICKS = 60;
    private static final int RAGDOLL_WAIT_TICKS = 10;
    private static final double GHOST_STILL = 0.02;
    private static final int GHOST_STILL_TICKS = 5;
    private static final int GHOST_GRACE = 2;
    private static final int MAX_BLEED_TICKS = 60;

    private static final Map<Integer, Corpse> CORPSES = new HashMap<>();
    private static final java.util.Set<Integer> BLED_OUT = new java.util.LinkedHashSet<>();
    private static final int MAX_BLED_OUT = 256;

    public static void corpse(LivingEntity e) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || !cfg.surfaces.enabled || !cfg.surfaces.corpsePools) return;
        if (SimpleBlood.bloodKindOf(e) != BloodKind.LIQUID || !SimpleBlood.shouldEntityTransformToStains(e)) return;
        if (!MobRules.find(e, Rule.POOL, true)) return;
        com.simpleblood.Tally.count("corpse.told");
        if (BLED_OUT.contains(e.getId())) return;
        if (CORPSES.size() < 64) CORPSES.putIfAbsent(e.getId(), new Corpse(e, colourOf(e)));
    }

    public static void ragdollTookOver(int entityId) {
        CORPSES.remove(entityId);
    }

    public static void poolNow(LivingEntity e) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || !cfg.surfaces.enabled || !cfg.surfaces.corpsePools) return;
        if (!(e.level() instanceof ClientLevel level)) return;
        Corpse c = new Corpse(e, colourOf(e));
        settle(level, c);
        for (int i = 0; i < 12; i++) {
            c.bled = i;
            bleed(level, c);
        }
    }

    private static void lieDown(int entityId, List<ModelFacesOfMob.Face> faces) {
        Corpse c = CORPSES.get(entityId);
        if (c == null || faces.isEmpty()) return;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        double floor;
        if (level.getEntity(entityId) instanceof LivingEntity body) {
            if (body.deathTime < 6) return;
            floor = body.getY();
        } else {
            c.ghostSeen = level.getGameTime();
            floor = c.pos.y;
        }
        Map<Long, Vec3> low = new HashMap<>();
        for (ModelFacesOfMob.Face f : faces) {
            for (int k = 0; k < 4; k++) {
                if (f.wy(k) > floor + 0.35) continue;
                long cell = ((long) Math.floor(f.wx(k) * 8) << 32) ^ ((long) Math.floor(f.wz(k) * 8) & 0xffffffffL);
                low.putIfAbsent(cell, new Vec3(f.wx(k), floor, f.wz(k)));
            }
        }
        if (low.isEmpty()) return;
        c.low = new ArrayList<>(low.values());
        double x = 0, z = 0;
        for (Vec3 p : c.low) {
            x += p.x;
            z += p.z;
        }
        c.lowCentre = new Vec3(x / c.low.size(), floor, z / c.low.size());
    }

    private static void tickCorpses(ClientLevel level) {
        forgetBledOut(level);
        if (CORPSES.isEmpty()) return;
        Iterator<Map.Entry<Integer, Corpse>> it = CORPSES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Corpse> entry = it.next();
            Corpse c = entry.getValue();
            if (!(level.getEntity(entry.getKey()) instanceof LivingEntity body) || body.isRemoved()) {
                if (c.seeds == null && c.goneFor++ < RAGDOLL_WAIT_TICKS && com.simpleblood.compat.PhysicsModRagdolls.enabled()) continue;
                if (c.seeds == null && (c.goneFor <= GHOST_GRACE || level.getGameTime() - c.ghostSeen <= 2)
                        && !ghostAtRest(c) && c.age++ <= SETTLE_TICKS) continue;
                if (c.seeds == null) {
                    settle(level, c);
                    for (int i = 0; i < 3; i++) bleed(level, c);
                }
                it.remove();
                continue;
            }
            if (!body.isDeadOrDying()) {
                it.remove();
                continue;
            }
            if (c.bled >= MAX_BLEED_TICKS) {
                it.remove();
                bledOut(entry.getKey());
                continue;
            }
            c.pos = body.position();
            c.age++;
            if (c.seeds == null) {
                if ((body.onGround() && body.deathTime >= 8) || c.age > SETTLE_TICKS) settle(level, c);
                continue;
            }
            bleed(level, c);
        }
    }

    private static void bledOut(int entityId) {
        if (BLED_OUT.size() >= MAX_BLED_OUT) {
            Iterator<Integer> oldest = BLED_OUT.iterator();
            oldest.next();
            oldest.remove();
        }
        BLED_OUT.add(entityId);
    }

    private static void forgetBledOut(ClientLevel level) {
        if (BLED_OUT.isEmpty()) return;
        Iterator<Integer> it = BLED_OUT.iterator();
        while (it.hasNext()) {
            if (!(level.getEntity(it.next()) instanceof LivingEntity body) || body.isRemoved() || !body.isDeadOrDying()) it.remove();
        }
    }

    private static boolean ghostAtRest(Corpse c) {
        c.stillTicks = c.lowCentre != null && c.tickCentre != null && c.lowCentre.distanceTo(c.tickCentre) < GHOST_STILL ? c.stillTicks + 1 : 0;
        c.tickCentre = c.lowCentre;
        return c.stillTicks >= GHOST_STILL_TICKS;
    }

    private static void settle(ClientLevel level, Corpse c) {
        com.simpleblood.Tally.count("corpse.settle");
        List<Vec3> points = c.low != null ? c.low : List.of();
        double cx = c.pos.x, cz = c.pos.z;
        if (!points.isEmpty()) {
            cx = 0;
            cz = 0;
            for (Vec3 p : points) { cx += p.x; cz += p.z; }
            cx /= points.size();
            cz /= points.size();
        }
        c.seeds = new ArrayList<>(List.of(new Vec3(cx, c.pos.y, cz)));
        pour(level, c.seeds.get(0), c.colour, 10);
    }

    private static void bleed(ClientLevel level, Corpse c) {
        com.simpleblood.Tally.count("corpse.bleed");
        float size = Math.max(0.6f, Math.min(1.8f, c.width * c.height));
        Vec3 middle = c.seeds.get(0);
        List<Vec3> points = c.low != null ? c.low : List.of();
        double reach = Math.min(1.15, 0.35 + c.bled * 0.08);
        double radius = 0.35 + c.width * 0.6;
        for (int k = 0; k < 3; k++) {
            Vec3 to;
            if (!points.isEmpty()) {
                to = points.get(RNG.nextInt(points.size()));
            } else {
                double a = RNG.nextDouble() * Math.PI * 2;
                to = middle.add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            }
            double f = reach * (0.75 + RNG.nextDouble() * 0.3);
            Vec3 at = new Vec3(middle.x + (to.x - middle.x) * f, middle.y, middle.z + (to.z - middle.z) * f);
            pour(level, at, c.colour, Math.round((6 + RNG.nextInt(5)) * size * 0.8f));
        }
        pour(level, middle, c.colour, 3);
        c.bled++;
    }

    private static void pour(ClientLevel level, Vec3 at, int colour, int pixels) {
        net.minecraft.core.BlockPos ground = net.minecraft.core.BlockPos.containing(at.x, at.y - 0.05, at.z);
        net.minecraft.world.phys.shapes.VoxelShape shape = com.simpleblood.BlockShapes.collision(level.getBlockState(ground), level, ground);
        com.simpleblood.surface.BloodSurfaces.Hit hit = !shape.isEmpty()
                ? new com.simpleblood.surface.BloodSurfaces.Hit(ground, net.minecraft.core.Direction.UP,
                        new Vec3(at.x, ground.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z))
                : com.simpleblood.surface.BloodSurfaces.trace(level, at.add(0, 0.4, 0), at.add(0, -0.8, 0));
        if (hit != null) com.simpleblood.surface.BloodSurfaces.deposit(level, hit, colour, Math.max(1, pixels), new Vec3(0, -1, 0));
    }

    public static void steppedIn(LivingEntity e, Vec3 foot, int colour, int units) {
        if (units <= 0 || !catchesDrops() || !takesBlood(e)) return;
        com.simpleblood.Tally.count("feet.stained");
        Vec3 centre = e.position();
        Vec3 out = new Vec3(foot.x - centre.x, 0, foot.z - centre.z);
        if (out.lengthSqr() < 1.0e-4) {
            double a = RNG.nextDouble() * Math.PI * 2;
            out = new Vec3(Math.cos(a), 0, Math.sin(a));
        }
        out = out.normalize();
        for (int i = 0; i < units; i++) {
            Vec3 side = new Vec3(-out.z, 0, out.x).scale((RNG.nextDouble() - 0.5) * 0.2);
            Vec3 at = foot.add(side).add(0, 0.04 + RNG.nextDouble() * Math.min(0.3, e.getBbHeight() * 0.15), 0);
            landedCarried(e, at, out.scale(-1), colour == 0 ? 0x010101 : colour, MobCoat.Splat.CARRIED_FILM);
        }
    }

    public static void landedCarried(LivingEntity e, Vec3 at, Vec3 dir, int landing, int carried) {
        if (carried == 0 || !catchesDrops() || !takesBlood(e)) return;
        LandOnBodyEvent event = new LandOnBodyEvent(e, at, landing);
        BloodEvents.LANDS_ON_BODY.post(event);
        if (event.isCancelled()) return;
        int colour = event.packedColor();
        com.simpleblood.Tally.count("coat.landed");
        MobCoat coat = COATS.get(e.getId());
        if (coat == null) {
            if (COATS.size() >= MAX_COATS) return;
            coat = new MobCoat(e.getId(), colourOf(e));
            coat.model(e);
            COATS.put(e.getId(), coat);
        }
        if (coat.pending.size() >= 48) return;
        Vec3 from = at.subtract(dir.scale(0.3)).subtract(e.position());
        coat.pending.add(new MobCoat.Splat(from, dir, HitContext.Weapon.NONE, 0f, 0, now, colour, true, carried));
    }

    private static boolean inWaterCauldron(ClientLevel level, Entity e) {
        return level.getBlockState(e.blockPosition()).is(net.minecraft.world.level.block.Blocks.WATER_CAULDRON);
    }

    /** Returns whether anybody there had blood on. */
    public static boolean washAround(ClientLevel level, Vec3 at, double radius, int ticks) {
        boolean found = false;
        for (MobCoat coat : COATS.values()) {
            Entity e = level.getEntity(coat.entityId);
            if (e != null && e.position().add(0, e.getBbHeight() * 0.5, 0).distanceToSqr(at) <= radius * radius) {
                com.simpleblood.Tally.count("coat.washed");
                coat.rinsed = Math.max(coat.rinsed, ticks);
                found = true;
            }
        }
        return found;
    }

    public static boolean hiddenByRagdoll(LivingEntity e) {
        return e.isDeadOrDying() && RagdollBodies.hasMob(e.getId());
    }

    private static boolean takesBlood(LivingEntity e) {
        if (e instanceof net.minecraft.world.entity.player.Player && !settings().players) return false;
        return MobRules.find(e, Rule.ON_BODY, true);
    }

    public static boolean catchesDrops() {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        return cfg != null && cfg.mobCoat.enabled && cfg.mobCoat.amount > 0;
    }

    public static void landed(LivingEntity e, Vec3 at, Vec3 dir, int landing, float size) {
        if (!catchesDrops() || !takesBlood(e)) return;
        LandOnBodyEvent event = new LandOnBodyEvent(e, at, landing);
        BloodEvents.LANDS_ON_BODY.post(event);
        if (event.isCancelled()) return;
        int colour = event.packedColor();
        com.simpleblood.Tally.count("coat.landed");
        MobCoat coat = COATS.get(e.getId());
        if (coat == null) {
            if (COATS.size() >= MAX_COATS) return;
            coat = new MobCoat(e.getId(), colourOf(e));
            coat.model(e);
            COATS.put(e.getId(), coat);
        }
        if (coat.pending.size() >= 48) return;
        float amount = settings().amount / 100f;
        Vec3 from = at.subtract(dir.scale(0.3)).subtract(e.position());
        coat.pending.add(new MobCoat.Splat(from, dir, HitContext.Weapon.NONE, size * amount, 2, now, colour, true));
    }

    public static void landedOnRagdoll(int entityId, Vec3 at, Vec3 dir, int colour, float size, int carried) {
        MobCoat coat = COATS.get(entityId);
        if (!catchesDrops() || coat == null || coat.pending.size() >= 48) return;
        Vec3 origin = originOf(coat);
        if (origin == null) return;
        com.simpleblood.Tally.count("coat.landed.ragdoll");
        Vec3 from = at.subtract(dir.scale(0.3)).subtract(origin);
        if (carried > 0) {
            coat.pending.add(new MobCoat.Splat(from, dir, HitContext.Weapon.NONE, 0f, 0, now, colour, true, carried));
            return;
        }
        float amount = settings().amount / 100f;
        coat.pending.add(new MobCoat.Splat(from, dir, HitContext.Weapon.NONE, size * amount, 2, now, colour, true));
    }

    private static Vec3 originOf(MobCoat coat) {
        ClientLevel level = Minecraft.getInstance().level;
        Entity e = level == null ? null : level.getEntity(coat.entityId);
        return e != null ? e.position() : coat.lastPos;
    }

    public static void shotIntoBody(int entityId, Vec3 at, Vec3 dir) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        MobCoat coat = COATS.get(entityId);
        if (cfg == null || !cfg.mobCoat.enabled || coat == null || coat.pending.size() >= 48) return;
        Vec3 origin = originOf(coat);
        if (origin == null) return;
        float amount = settings().amount / 100f;
        coat.pending.add(new MobCoat.Splat(at.subtract(dir.scale(0.3)).subtract(origin), dir, HitContext.Weapon.ARROW,
                0.7f * amount, 2, now));
        com.simpleblood.Tally.count("coat.shot");
    }

    public static boolean seep(LivingEntity e, int units) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || !cfg.mobCoat.enabled) return false;
        MobCoat coat = COATS.get(e.getId());
        if (coat == null || coat.woundFace == null) return false;
        coat.seep = Math.min(MobFace.MAX_DEPTH, coat.seep + units);
        return true;
    }

    private static int colourOf(LivingEntity e) {
        BloodColor.Color c = BloodColor.getBloodColor(e);
        int rgb = ((int) (c.red * 255) << 16) | ((int) (c.green * 255) << 8) | (int) (c.blue * 255);
        return SimpleBlood.bloodGlows(e) ? rgb | BloodColor.GLOW_BIT : rgb;
    }

    //? if >=1.21.11 {
    private static final class Frame {
        final int entityId;
        final Object state;
        final Vec3 camera;
        final int light;
        final List<ModelFacesOfMob.Face> faces = new ArrayList<>();
        final int[] cubes = new int[1];
        final boolean ragdollDeaths;

        Frame(int entityId, Object state, Vec3 camera, int light) {
            this.entityId = entityId;
            this.state = state;
            this.camera = camera;
            this.light = light;
            this.ragdollDeaths = com.simpleblood.compat.RagdollDeaths.isBody(entityId);
        }
    }

    private static Frame frame;

    public static void submit(int entityId, Object state, net.minecraft.client.model.geom.ModelPart root, PoseStack pose,
                              net.minecraft.client.renderer.SubmitNodeCollector collector, int light, Object texture) {
        frame = null;
        boolean coated = COATS.containsKey(entityId), shapesWanted = ModelShapes.wanted(entityId);
        if (!coated && !shapesWanted && !WoundAnchors.wants(entityId) && !CORPSES.containsKey(entityId)) return;
        if (com.simpleblood.compat.ShaderPacks.inShadowPass()) return;
        Frame f = new Frame(entityId, state, SurfaceRenderer.cameraPos(), light);
        if (!f.ragdollDeaths) com.simpleblood.compat.EmfPoses.pose(state, root);
        ModelFacesOfMob.collect(root, pose, f.camera, f.faces, f.cubes);
        textured(f.faces, 0, texture);
        WoundAnchors.posed(entityId, f.faces);
        lieDown(entityId, f.faces);
        if (shapesWanted) ModelShapes.note(entityId, f.faces);
        if (!coated) return;
        if (ModelFacesOfMob.shaped) COATS.get(entityId).noteShapes(f.faces);
        frame = f;
        collector.submitCustomGeometry(new PoseStack(),
                (net.minecraft.client.renderer.rendertype.RenderType) SurfaceRenderer.renderType(),
                (p, vc) -> com.simpleblood.Guard.run(com.simpleblood.Guard.Part.MOBS, "drawing blood on a mob",
                        () -> drawFrame(f, p, vc)));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void layerModel(net.minecraft.client.model.Model<?> model, Object state, PoseStack pose, Object texture) {
        Frame f = frame;
        if (f == null || f.state != state) return;
        ((net.minecraft.client.model.Model) model).setupAnim(state);
        if (f.ragdollDeaths) com.simpleblood.compat.RagdollDeaths.poseLayer(model, state, pose.last().pose());
        else com.simpleblood.compat.EmfPoses.pose(state, model.root());
        int from = f.faces.size();
        ModelFacesOfMob.collect(model.root(), pose, f.camera, f.faces, f.cubes);
        textured(f.faces, from, texture);
    }

    private static void textured(List<ModelFacesOfMob.Face> faces, int from, Object texture) {
        MobTextures.Alpha alpha = MobTextures.of(texture);
        for (int i = from; i < faces.size(); i++) {
            ModelFacesOfMob.Face f = faces.get(i);
            if (alpha != null) f.alpha = alpha;
            MobTextures.drawnWith(f.key, alpha);
        }
    }

    static void drawOnRagdoll(int entityId, List<ModelFacesOfMob.Face> drawn, PoseStack.Pose pose, VertexConsumer vc, int light) {
        MobCoat coat = COATS.get(entityId);
        if (coat == null) return;
        Map<Long, Object> shapes = shapesOf(coat);
        if (shapes.isEmpty() && !coat.onRagdollFaces) {
            coat.onRagdollFaces = true;
            if (coat.texture == null) coat.texture = textureOf(coat.entityId);
            com.simpleblood.Tally.count("coat.ragdoll.ownFaces");
        }
        MobTextures.Alpha ownAlpha = coat.onRagdollFaces ? MobTextures.of(coat.texture) : null;
        List<ModelFacesOfMob.Face> posed = new ArrayList<>(drawn.size());
        boolean textured = false;
        for (ModelFacesOfMob.Face face : drawn) {
            Object key = coat.onRagdollFaces ? face.key : liveKeyOf(coat, shapes, face);
            if (key == null) continue;
            face.key = key;
            face.alpha = coat.onRagdollFaces ? ownAlpha : MobTextures.ofPolygon(key);
            if (face.alpha != null) textured = true;
            posed.add(face);
        }
        if (textured) com.simpleblood.Tally.count("coat.ragdoll.textured");
        if (posed.isEmpty()) return;
        com.simpleblood.Tally.count("coat.ragdoll");
        coat.onRagdoll = now;
        if (com.simpleblood.Tally.ON) coat.ragdollPieces.put(posed.get(0).key, posed);
        RagdollSurfaces.publish(entityId, posed, null, now);
        List<Quad> quads = prepare(coat, posed, SurfaceRenderer.cameraPos(), light);
        if (!quads.isEmpty()) draw(quads, pose, vc);
    }

    private static void drawFrame(Frame f, PoseStack.Pose pose, VertexConsumer vc) {
        if (frame == f) frame = null;
        MobCoat coat = COATS.get(f.entityId);
        if (coat == null || f.faces.isEmpty()) return;
        coat.lastFaces = f.faces;
        if (f.ragdollDeaths) drawnAsRagdoll(coat, f.faces);
        else if (leftTheWorld(f.entityId)) coat.onRagdoll = now;
        List<Quad> quads = prepare(coat, f.faces, f.camera, f.light);
        if (!quads.isEmpty()) draw(quads, pose, vc);
    }
    //?}

    //? if <=1.21.1 {
    /*/^*
     * Draws the blood on a mob once it and its layers are drawn, over the faces caught on the
     * way (its own model, wool, a drowned's outer layer, clothes, armour): the blood goes on
     * the outermost one the blow meets.
     ^/
    public static void render(int entityId, boolean invisible, net.minecraft.client.renderer.MultiBufferSource buffers, int light) {
        Vec3 camera = SurfaceRenderer.cameraPos();
        // Drawn without the game's model parts (Epic Fight's animated meshes): no faces, so no
        // blood on the body (a known issue); its blood on the ground and on weapons is unchanged.
        List<ModelFacesOfMob.Face> posed = ModelFacesOfMob.collectCaught(camera);
        VoxelBodyCoats.maskLiving(entityId, posed); // PixelGore: no blood over voxels cut out of it
        if (!com.simpleblood.compat.ShaderPacks.inShadowPass()) {
            WoundAnchors.posed(entityId, posed);
            lieDown(entityId, posed);
            if (ModelShapes.wanted(entityId)) ModelShapes.note(entityId, posed);
        }
        MobCoat coat = COATS.get(entityId);
        if (coat == null || invisible || posed.isEmpty() || com.simpleblood.compat.ShaderPacks.inShadowPass()) return;
        if (ModelFacesOfMob.shaped) coat.noteShapes(posed); // a ragdoll mod's copy of the model finds the blood by them
        coat.lastFaces = posed;
        if (com.simpleblood.compat.RagdollDeaths.isBody(entityId)) drawnAsRagdoll(coat, posed);
        else if (leftTheWorld(entityId)) coat.onRagdoll = now;
        List<Quad> quads = prepare(coat, posed, camera, light);
        if (quads.isEmpty()) return;
        draw(quads, new PoseStack().last(), buffers.getBuffer((net.minecraft.client.renderer.RenderType) SurfaceRenderer.renderType()));
    }

    static void drawOnRagdoll(int entityId, List<ModelFacesOfMob.Face> drawn, PoseStack.Pose pose, VertexConsumer vc, int light) {
        MobCoat coat = COATS.get(entityId);
        Map<Long, Object> shapes = coat == null ? Map.of() : shapesOf(coat);
        if (shapes.isEmpty()) return;
        List<ModelFacesOfMob.Face> posed = new ArrayList<>(drawn.size());
        boolean textured = false;
        for (ModelFacesOfMob.Face face : drawn) {
            Object key = liveKeyOf(coat, shapes, face);
            if (key == null) continue;
            face.key = key;
            face.alpha = MobTextures.ofPolygon(key);
            if (face.alpha != null) textured = true;
            posed.add(face);
        }
        if (textured) com.simpleblood.Tally.count("coat.ragdoll.textured");
        if (posed.isEmpty()) return;
        com.simpleblood.Tally.count("coat.ragdoll");
        coat.onRagdoll = now;
        if (com.simpleblood.Tally.ON) coat.ragdollPieces.put(posed.get(0).key, posed);
        RagdollSurfaces.publish(entityId, posed, null, now);
        List<Quad> quads = prepare(coat, posed, SurfaceRenderer.cameraPos(), light);
        if (!quads.isEmpty()) draw(quads, pose, vc);
    }
    *///?}

    private static void drawnAsRagdoll(MobCoat coat, List<ModelFacesOfMob.Face> faces) {
        com.simpleblood.Tally.count("coat.ragdoll");
        coat.onRagdoll = now;
        if (com.simpleblood.Tally.ON) coat.ragdollPieces.put(faces.get(0).key, faces);
        RagdollSurfaces.publish(coat.entityId, faces, null, now);
    }

    private static boolean leftTheWorld(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.getEntity(entityId) == null;
    }

    record Quad(float[] p, float[] u, float[] v, int light, float nx, float ny, float nz, int alpha) {}

    private static List<Quad> prepare(MobCoat coat, List<ModelFacesOfMob.Face> posed, Vec3 camera, int light) {
        return prepare(coat, posed, null, camera, light);
    }

    private static List<Quad> prepare(MobCoat coat, List<ModelFacesOfMob.Face> posed, float[] fade, Vec3 camera, int light) {
        SimpleBloodConfig.MobCoatSettings s = settings();
        int lifetime = Math.max(1, s.lifetimeSeconds) * 20;
        coat.lastSeen = now;
        for (ModelFacesOfMob.Face f : posed) {
            MobFace canvas = coat.faces.get(f.key);
            if (canvas != null && canvas.gone != f.gone) canvas.cut(f.gone);
        }
        if (!coat.pending.isEmpty()) {
            ClientLevel level = Minecraft.getInstance().level;
            Entity e = level == null ? null : level.getEntity(coat.entityId);
            Vec3 origin = e != null ? e.position() : coat.lastPos;
            if (origin != null) {
                java.util.Iterator<MobCoat.Splat> it = coat.pending.iterator();
                while (it.hasNext()) {
                    MobCoat.Splat sp = it.next();
                    if (now - sp.made() > 40) {
                        it.remove();
                        continue;
                    }
                    MobCoat.Splat placed = new MobCoat.Splat(sp.at().add(origin), sp.dir(), sp.weapon(), sp.size(), sp.units(), sp.made(), sp.colour(), sp.drop(), sp.carried());
                    int before = coat.strokes;
                    coat.paint(placed, posed, now, lifetime, RNG);
                    if (coat.strokes != before) it.remove();
                }
            } else {
                coat.pending.clear();
            }
        }
        if (coat.lastSim != now) {
            coat.lastSim = now;
            coat.flow(posed, now, lifetime, RNG, s.runs, s.drips);
        }
        return quadsOf(coat, posed, fade, light, now);
    }

    static List<Quad> quadsOf(MobCoat coat, List<ModelFacesOfMob.Face> posed, int light, int stamp) {
        return quadsOf(coat, posed, null, light, stamp);
    }

    static List<Quad> quadsOf(MobCoat coat, List<ModelFacesOfMob.Face> posed, float[] fade, int light, int stamp) {
        List<Quad> quads = new ArrayList<>();
        float texel = BloodCanvasAtlas.texel();
        for (int fi = 0; fi < posed.size(); fi++) {
            ModelFacesOfMob.Face f = posed.get(fi);
            MobFace canvas = coat.faces.get(f.key);
            if (canvas == null) continue;
            canvas.lastSeen = stamp;
            if (canvas.count == 0 || canvas.slot < 0) continue;
            int alpha = fade == null ? 255 : Math.round(255 * Math.max(0f, Math.min(1f, fade[fi])));
            if (alpha <= 0) continue;
            double cx = f.p[0], cy = f.p[1], cz = f.p[2];
            float lift = 0.002f + (float) Math.sqrt(cx * cx + cy * cy + cz * cz) * 0.0001f;
            float[] p = new float[12];
            for (int k = 0; k < 4; k++) {
                p[k * 3] = f.p[k * 3] + f.nx * lift;
                p[k * 3 + 1] = f.p[k * 3 + 1] + f.ny * lift;
                p[k * 3 + 2] = f.p[k * 3 + 2] + f.nz * lift;
            }
            float u0 = BloodCanvasAtlas.u0(canvas.slot), v0 = BloodCanvasAtlas.v0(canvas.slot);
            float[] u = new float[4], v = new float[4];
            for (int k = 0; k < 4; k++) {
                u[k] = u0 + f.s[k] * canvas.pw * texel;
                v[k] = v0 + f.t[k] * canvas.ph * texel;
            }
            int lit = canvas.glow > 0 ? withBlockLight(light, canvas.glow) : light;
            quads.add(new Quad(p, u, v, lit, f.nx, f.ny, f.nz, alpha));
        }
        return quads;
    }

    static void draw(List<Quad> quads, PoseStack.Pose pose, VertexConsumer vc) {
        for (Quad q : quads) {
            for (int k = 0; k < 4; k++) {
                vertex(vc, pose, q.p()[k * 3], q.p()[k * 3 + 1], q.p()[k * 3 + 2], q.u()[k], q.v()[k], q.light(), q.nx(), q.ny(), q.nz(), q.alpha());
            }
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light, float nx, float ny, float nz, int alpha) {
        //? if 1.20.1 {
        /*vc.vertex(pose.pose(), x, y, z)
                .color(255, 255, 255, alpha)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light)
                .normal(pose.normal(), nx, ny, nz)
                .endVertex();
        *///?} else {
        vc.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, alpha)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
        //?}
    }

    private static int withBlockLight(int packed, int level) {
        int block = (packed >> 4) & 0xF, sky = (packed >> 20) & 0xF;
        return (Math.max(block, level) << 4) | (sky << 20);
    }

    public static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level != lastLevel) {
            clear();
            lastLevel = level;
        }
        //? if 1.20.1 {
        /*boolean still = mc.isPaused();
        *///?} else {
        boolean still = mc.isPaused() || level != null && !level.tickRateManager().runsNormally();
        //?}
        if (level != null && !still) tickCorpses(level);
        if (level != null) noteBodies(level);
        RigidCoats.tick();
        VoxelBodyCoats.tick(level);
        ModelFacesOfMob.shaped = RAGDOLL_MODELS;
        if (level == null || COATS.isEmpty()) return;
        BloodCanvasAtlas atlas = BloodCanvasAtlas.get();
        float opacity = SimpleBloodClient.getConfig().surfaces.opacity / 100f;
        if (!still) {
            now++;
            RagdollSurfaces.prune();
            if (!settings().enabled) {
                clearCoats();
                return;
            }
            boolean rainWashes = SimpleBloodClient.getConfig().surfaces.rainWashes;
            Iterator<MobCoat> it = COATS.values().iterator();
            while (it.hasNext()) {
                MobCoat coat = it.next();
                Entity e = level.getEntity(coat.entityId);
                boolean onRagdoll = now - coat.onRagdoll < 40;
                if ((e == null || e.isRemoved()) && !onRagdoll) {
                    coat.dispose(atlas);
                    it.remove();
                    continue;
                }
                if (e == null || e.isRemoved()) coat.wash = 0;
                else coat.wash = e.isUnderWater() ? 40 : e.isInWater() || inWaterCauldron(level, e) ? 12 : rainWashes && e.isInWaterOrRain() ? 3 : 0;
                if (coat.rinsed > 0) {
                    coat.rinsed--;
                    coat.wash = Math.max(coat.wash, 40);
                }
                coat.bleed(now, Math.max(1, settings().lifetimeSeconds) * 20, RNG);
                coat.age(now, atlas);
                fall(level, coat, e);
                if (coat.isEmpty() && now - coat.lastSeen > 100) {
                    coat.dispose(atlas);
                    it.remove();
                }
            }
        }
        for (MobCoat coat : COATS.values()) {
            for (MobFace f : coat.faces.values()) {
                if (f.dirty || f.slot < 0 || (now + f.hashCode()) % 20 == 0) f.refresh(atlas, now, opacity);
            }
        }
    }

    private static void fall(ClientLevel level, MobCoat coat, Entity e) {
        if (coat.drips.isEmpty()) return;
        try {
            if (e != null && !e.isRemoved()) BloodParticle.carryMotionOf(e);
            for (MobCoat.Drip d : coat.drips) {
                com.simpleblood.Tally.count("coat.drip");
                int c = d.colour();
                BloodParticle.setCurrentBloodColor(new BloodColor.Color(((c >> 16) & 0xFF) / 255f, ((c >> 8) & 0xFF) / 255f, (c & 0xFF) / 255f));
                BloodParticle.setCurrentKind(BloodKind.LIQUID);
                BloodParticle.setGlowing((c & BloodColor.GLOW_BIT) != 0);
                BloodParticle.setPaintsSurfaces(true);
                BloodParticle.setShouldTransformToFog(true);
                BloodParticle.setBallistic(true, 1.0f);
                BloodParticle.setCarried(1);
                ClientBloodParticleSpawner.emit(level, BloodParticles.BLOOD_DROP, d.at().x, d.at().y - 0.02, d.at().z, 0, -0.02, 0);
            }
        } finally {
            BloodParticle.resetSpawnState();
            coat.drips.clear();
        }
    }

    public record Body(LivingEntity entity, net.minecraft.world.phys.AABB box) {}

    private static volatile List<Body> bodies = List.of();
    private static volatile boolean bodiesWanted;

    public static List<Body> bodies() {
        bodiesWanted = true;
        return bodies;
    }

    private static void noteBodies(ClientLevel level) {
        Entity player = Minecraft.getInstance().player;
        if (!bodiesWanted || player == null || !catchesDrops()) {
            if (!bodies.isEmpty()) bodies = List.of();
            return;
        }
        List<Body> near = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (e instanceof LivingEntity living && !e.isRemoved() && e.distanceToSqr(player) < 64 * 64 && !hiddenByRagdoll(living)) {
                near.add(new Body(living, e.getBoundingBox()));
            }
        }
        bodies = near;
    }

    public static void clear() {
        bodies = List.of();
        RigidCoats.clear();
        VoxelBodyCoats.clear();
        WoundAnchors.clear();
        CORPSES.clear();
        clearCoats();
    }

    public static boolean hasCoat(int entityId) {
        MobCoat coat = COATS.get(entityId);
        return coat != null && !coat.isEmpty();
    }

    public static boolean clearCoatOf(int entityId) {
        MobCoat coat = COATS.remove(entityId);
        if (coat == null) return false;
        coat.dispose(BloodCanvasAtlas.exists() ? BloodCanvasAtlas.get() : null);
        return true;
    }

    public static void clearPlayerCoats() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) level.players().forEach(player -> clearCoatOf(player.getId()));
    }

    public static int clearCoatsAround(ClientLevel level, Vec3 at, double radius) {
        List<Integer> near = new ArrayList<>();
        for (MobCoat coat : COATS.values()) {
            Entity e = level.getEntity(coat.entityId);
            if (e != null && e.position().add(0, e.getBbHeight() * 0.5, 0).distanceToSqr(at) <= radius * radius) near.add(coat.entityId);
        }
        for (int id : near) clearCoatOf(id);
        return near.size();
    }

    private static void clearCoats() {
        if (COATS.isEmpty()) return;
        BloodCanvasAtlas atlas = BloodCanvasAtlas.exists() ? BloodCanvasAtlas.get() : null;
        for (MobCoat coat : COATS.values()) coat.dispose(atlas);
        COATS.clear();
        RagdollSurfaces.clear();
    }
}
