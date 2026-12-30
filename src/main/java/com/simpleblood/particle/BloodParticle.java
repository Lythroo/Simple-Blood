package com.simpleblood.particle;

import com.simpleblood.BloodColor;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.BloodParticles;
import com.simpleblood.Guard;
import com.simpleblood.RenderThread;
import com.simpleblood.api.BloodType;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.world.phys.Vec3;
//? if >1.21.1 {
import net.minecraft.client.particle.SingleQuadParticle.Layer;
//?}
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

//? if <=1.21.1 {
/*public class BloodParticle extends net.minecraft.client.particle.TextureSheetParticle implements com.simpleblood.Blasts.Gusted {
*///?} else {
public class BloodParticle extends SingleQuadParticle implements com.simpleblood.Blasts.Gusted {
//?}

    private static final ThreadLocal<BloodColor.Color> currentBloodColor =
            ThreadLocal.withInitial(() -> new BloodColor.Color(0.55f, 0.03f, 0.03f));

    private static final ThreadLocal<Boolean> shouldTransformToFog =
            ThreadLocal.withInitial(() -> true);

    private static final ThreadLocal<Boolean> shouldDespawnInWater =
            ThreadLocal.withInitial(() -> false);

    private static final ThreadLocal<Float> entitySizeMultiplier =
            ThreadLocal.withInitial(() -> 1.0f);

    private static final ThreadLocal<com.simpleblood.BloodKind> currentKind =
            ThreadLocal.withInitial(() -> com.simpleblood.BloodKind.LIQUID);

    private static final ThreadLocal<Boolean> spawnGlows = ThreadLocal.withInitial(() -> false);

    public static void setGlowing(boolean glows) {
        spawnGlows.set(glows);
    }

    public static boolean currentGlows() {
        return spawnGlows.get();
    }

    /** One of the built-in kinds, without a type of its own. */
    public static void setCurrentKind(com.simpleblood.BloodKind kind) {
        setCurrentBlood(kind, null);
    }

    public static void setCurrentBlood(com.simpleblood.BloodKind kind, BloodType type) {
        currentKind.set(kind);
        spawnType.set(type);
    }

    /** What this mob bleeds: its kind, and its type if another mod gave it one. */
    public static void setBloodOf(net.minecraft.world.entity.LivingEntity entity) {
        setCurrentBlood(com.simpleblood.SimpleBlood.bloodKindOf(entity), com.simpleblood.addon.MobRules.typeOf(entity));
    }

    private static final ThreadLocal<BloodType> spawnType = new ThreadLocal<>();

    public static BloodType currentType() {
        return spawnType.get();
    }

    public static com.simpleblood.BloodKind currentBloodKind() {
        return currentKind.get();
    }

    public static void setCurrentBloodColor(BloodColor.Color color) {
        currentBloodColor.set(color);
    }

    protected static BloodColor.Color currentColor() {
        return currentBloodColor.get();
    }

    public static BloodColor.Color currentBloodColor() {
        return currentBloodColor.get();
    }

    public static float currentSizeMultiplier() {
        return entitySizeMultiplier.get();
    }

    public static boolean currentTransformsToFog() {
        return shouldTransformToFog.get();
    }

    public static void setShouldTransformToFog(boolean shouldTransform) {
        shouldTransformToFog.set(shouldTransform);
    }

    private static final ThreadLocal<Boolean> spawnPaintsSurfaces = ThreadLocal.withInitial(() -> true);

    public static boolean currentPaintsSurfaces() {
        return spawnPaintsSurfaces.get();
    }

    public static void setPaintsSurfaces(boolean paints) {
        spawnPaintsSurfaces.set(paints);
    }

    public static void resetSpawnState() {
        currentBloodColor.remove();
        shouldTransformToFog.remove();
        shouldDespawnInWater.remove();
        entitySizeMultiplier.remove();
        currentKind.remove();
        spawnType.remove();
        spawnGlows.remove();
        spawnPaintsSurfaces.remove();
        spawnExact.remove();
        spawnLifeScale.remove();
        clearCarry();
        spawnCarried.remove();
        spawnVanishes.remove();
        spawnLifeShare.remove();
        spawnPieceColour.remove();
        spawnThrown.remove();
        spawnSpeedScale.remove();
        spawnStreaks.remove();
        spawnThrowSpeed.remove();
        spawnThrowUp.remove();
        spawnBlown.remove();
    }

    public static void setCarried(int pixels) {
        spawnCarried.set(Math.max(0, pixels));
    }

    private static final ThreadLocal<Boolean> spawnVanishes = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Float> spawnLifeShare = ThreadLocal.withInitial(() -> 0f);

    private static final ThreadLocal<Boolean> spawnThrown = ThreadLocal.withInitial(() -> false);

    private static final ThreadLocal<Boolean> spawnStreaks = ThreadLocal.withInitial(() -> true);

    public static void setStreaks(boolean streaks) {
        spawnStreaks.set(streaks);
    }

    public static void setThrown(boolean thrown) {
        spawnThrown.set(thrown);
    }

    private static final ThreadLocal<Float> spawnSpeedScale = ThreadLocal.withInitial(() -> 1f);

    public static void setSpeedScale(float scale) {
        spawnSpeedScale.set(scale);
    }

    public static float speedScaleNow() {
        return spawnSpeedScale.get();
    }

    public static boolean spawnsThrown() {
        return spawnThrown.get();
    }

    private static final ThreadLocal<Float> spawnThrowSpeed = ThreadLocal.withInitial(() -> 1f);
    private static final ThreadLocal<Float> spawnThrowUp = ThreadLocal.withInitial(() -> 1f);

    private static final ThreadLocal<Boolean> spawnBlown = ThreadLocal.withInitial(() -> true);

    public static void setBlownByBlasts(boolean blown) {
        spawnBlown.set(blown);
    }

    private final boolean blown = spawnBlown.get();
    private long madeAt = Long.MIN_VALUE;
    private int lateTicks = -1;

    public static void setThrowOfMob(float speed, float up) {
        spawnThrowSpeed.set(speed);
        spawnThrowUp.set(up);
    }

    public static float throwSpeedNow(boolean ofMob) {
        return SimpleBloodClient.getConfig().throwSpeedMultiplier() * (ofMob ? spawnThrowSpeed.get() : 1f);
    }

    public static float throwUpNow(boolean ofMob) {
        return SimpleBloodClient.getConfig().throwUpMultiplier() * (ofMob ? spawnThrowUp.get() : 1f);
    }

    public static double thrown(double v, boolean vertical, float speed, float up) {
        return vertical && v > 0 ? v * speed * up : v * speed;
    }

    private static final ThreadLocal<Integer> spawnPieceColour = ThreadLocal.withInitial(() -> -1);

    public static void setPieceColour(int rgb) {
        spawnPieceColour.set(rgb & 0xFFFFFF);
    }

    public static int currentPieceColour() {
        return spawnPieceColour.get();
    }

    public static void setVanishOnLanding(boolean vanish) {
        spawnVanishes.set(vanish);
    }

    public static void setLifeShare(float share) {
        spawnLifeShare.set(share);
    }

    public static void setShouldDespawnInWater(boolean shouldDespawn) {
        shouldDespawnInWater.set(shouldDespawn);
    }

    public static void setEntitySizeMultiplier(float multiplier) {
        entitySizeMultiplier.set(multiplier);
    }

    private static final java.util.concurrent.atomic.AtomicInteger alive = new java.util.concurrent.atomic.AtomicInteger();

    public static int aliveCount() { return alive.get(); }

    public static boolean underBudget() {
        com.simpleblood.SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        return cfg == null || alive.get() < cfg.particleBudget();
    }

    static ParticleCensus.Stamp countBirth(net.minecraft.client.particle.Particle particle) {
        alive.incrementAndGet();
        return ParticleCensus.join(particle);
    }
    static void countDeath() { alive.updateAndGet(n -> Math.max(0, n - 1)); }

    public static void resetBudget() {
        alive.set(0);
        ParticleCensus.clear();
    }

    private boolean counted;
    private ParticleCensus.Stamp census;

    private static final ThreadLocal<Integer> runoffDepth = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Integer> spawnCarried = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Double> spawnFloorY = ThreadLocal.withInitial(() -> Double.NaN);
    private static final ThreadLocal<Boolean> spawnExact = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Float> spawnLifeScale = ThreadLocal.withInitial(() -> 1.0f);
    private static final ThreadLocal<double[]> spawnCarry = ThreadLocal.withInitial(() -> new double[4]);
    private static final double MAX_CARRY = 1.5;

    public static void carryMotionOf(net.minecraft.world.entity.Entity e) {
        double[] c = spawnCarry.get();
        double vx = e.getX() - e.xo, vy = e.getY() - e.yo, vz = e.getZ() - e.zo;
        boolean sane = vx * vx + vy * vy + vz * vz <= MAX_CARRY * MAX_CARRY;
        c[0] = sane ? vx : 0;
        c[1] = sane ? vy : 0;
        c[2] = sane ? vz : 0;
        c[3] = sane ? 1 : 0;
    }

    private static final double[] NO_CARRY = new double[4];

    static double[] carriedMotion() {
        double[] c = spawnCarry.get();
        return c[3] != 0 ? c : NO_CARRY;
    }

    public static void clearCarry() {
        spawnCarry.get()[3] = 0;
    }

    public static void setBallistic(boolean exact, float lifeScale) {
        spawnExact.set(exact);
        spawnLifeScale.set(lifeScale);
    }

    public static boolean ballisticSpawn() { return spawnExact.get(); }

    static float nextLifeScale() { return spawnLifeScale.get(); }

    public static void spawnRunoff(ClientLevel level, double x, double y, double z, int colour) {
        spawnDroplet(level, x, y, z, colour, 0, Double.NaN);
    }

    public static void spawnDroplet(ClientLevel level, double x, double y, double z, int colour,
                                    int carried, double floorY) {
        spawnDroplet(level, x, y, z, colour, carried, floorY, 0.0, -0.02, 0.0);
    }

    public static void spawnFlung(ClientLevel level, double x, double y, double z, int colour, int carried,
                                  double vx, double vy, double vz) {
        if (!RenderThread.on()) {
            RenderThread.run(() -> spawnFlung(level, x, y, z, colour, carried, vx, vy, vz));
            return;
        }
        boolean prevExact = spawnExact.get();
        spawnExact.set(true);
        try {
            spawnDroplet(level, x, y, z, colour, carried, Double.NaN, vx, vy, vz);
        } finally {
            spawnExact.set(prevExact);
        }
    }

    public static void spawnMoving(ClientLevel level, double x, double y, double z, int colour, int carried, double floorY,
                                   double vx, double vy, double vz) {
        if (!RenderThread.on()) {
            RenderThread.run(() -> spawnMoving(level, x, y, z, colour, carried, floorY, vx, vy, vz));
            return;
        }
        boolean prevExact = spawnExact.get();
        spawnExact.set(true);
        try {
            Particle p = spawnDroplet(level, x, y, z, colour, carried, floorY, vx, vy, vz);
            if (p != null && com.simpleblood.Tally.ON && MOVING_FOR_TEST.size() < 256) {
                MOVING_FOR_TEST.add(new MovingDrop(p, level.getGameTime(), x, z, vx, vz));
            }
        } finally {
            spawnExact.set(prevExact);
        }
    }

    public record MovingDrop(Particle particle, long tick, double x, double z, double vx, double vz) {}

    public static final java.util.List<MovingDrop> MOVING_FOR_TEST = new java.util.ArrayList<>();

    private static Particle spawnDroplet(ClientLevel level, double x, double y, double z, int colour,
                                         int carried, double floorY, double vx, double vy, double vz) {
        if (!RenderThread.on()) {
            RenderThread.run(() -> spawnDroplet(level, x, y, z, colour, carried, floorY, vx, vy, vz));
            return null;
        }
        int depth = runoffDepth.get();
        if (depth >= 2) return null;
        BlockPos at = BlockPos.containing(x, y, z);
        if (level.getBlockState(at).isCollisionShapeFullBlock(level, at)) return null;
        com.simpleblood.SimpleBloodConfig budgetCfg = SimpleBloodClient.getConfig();
        if (budgetCfg != null && alive.get() > budgetCfg.particleBudget() * 5 / 4) return null;
        BloodColor.Color prev = currentBloodColor.get();
        boolean prevFog = shouldTransformToFog.get();
        boolean prevMelt = shouldDespawnInWater.get();
        float prevSize = entitySizeMultiplier.get();
        currentBloodColor.set(new BloodColor.Color(
                ((colour >> 16) & 0xFF) / 255f, ((colour >> 8) & 0xFF) / 255f, (colour & 0xFF) / 255f));
        shouldTransformToFog.set(true);
        shouldDespawnInWater.set(false);
        entitySizeMultiplier.set(1.0f);
        com.simpleblood.BloodKind prevKind = currentKind.get();
        BloodType prevType = spawnType.get();
        setCurrentBlood(com.simpleblood.BloodKind.LIQUID, BloodSurfaces.paintingType());
        boolean prevGlow = spawnGlows.get();
        spawnGlows.set((colour & BloodColor.GLOW_BIT) != 0);
        boolean prevPaint = spawnPaintsSurfaces.get();
        spawnPaintsSurfaces.set(true);
        runoffDepth.set(depth + 1);
        spawnCarried.set(carried);
        spawnFloorY.set(floorY);
        try {
            return Minecraft.getInstance().particleEngine.createParticle(BloodParticles.BLOOD_DROP,
                    x, y, z, vx, vy, vz);
        } finally {
            runoffDepth.set(depth);
            spawnCarried.set(0);
            spawnFloorY.set(Double.NaN);
            setCurrentBlood(prevKind, prevType);
            spawnGlows.set(prevGlow);
            spawnPaintsSurfaces.set(prevPaint);
            currentBloodColor.set(prev);
            shouldTransformToFog.set(prevFog);
            shouldDespawnInWater.set(prevMelt);
            entitySizeMultiplier.set(prevSize);
        }
    }

    private static final float BASE_GRAVITY   = 0.04f;
    private static final float BASE_DRAG      = 0.98f;
    private static final int   BASE_LIFE = 40;
    private static final int   JITTER    = 10;

    private static final float MIN_SCALE = 0.08f;
    private static final float MAX_SCALE = 0.16f;

    private boolean isOnGround = false;
    private boolean ghost;
    private int soakFrom = -1;
    private boolean stopped;
    private static final int SOAK_TICKS = 6;
    boolean splash;
    private final boolean mayPaint;
    private final boolean vanishes;
    private final float lifeShare;
    protected float landingScale = 1f;
    private boolean stainBySize;
    protected final com.simpleblood.BloodKind kind;
    private final BloodType type;
    protected final boolean glows;
    private final int chainDepth;
    private final int clearsAtBirth = com.simpleblood.surface.BloodSurfaces.clears();
    private final int carriedPixels;
    private final double floorY;
    private final float baseRed, baseGreen, baseBlue;
    private final boolean canTransformToFog;
    private final boolean shouldMeltInWater;
    private float targetScale;
    private Vec3 born;
    private SpriteSet flight;
    private FlightSprites flightSet = BloodSprayParticle.FLIGHT;
    private final int[] shown = {-1, -1};
    private float drawScale = 1f;
    private static final float FLIGHT_DRAW_SCALE = 0.5f;

    protected BloodParticle(ClientLevel world,
                            double x, double y, double z,
                            double velX, double velY, double velZ,
                            TextureAtlasSprite sprite,
                            float sizeMultiplier,
                            float red, float green, float blue) {
        //? if <=1.21.1 {
        /*super(world, x, y, z, velX, velY, velZ);
        this.setSprite(sprite);
        *///?} else {
        super(world, x, y, z, velX, velY, velZ, sprite);
        //?}
        com.simpleblood.Tally.count("particle.blood");

        this.census = countBirth(this);
        this.counted = true;
        this.madeAt = world.getGameTime();
        this.friction = 1.0f;
        if (spawnExact.get()) {
            this.xd = velX;
            this.yd = velY;
            this.zd = velZ;
        } else {
            float scale = spawnSpeedScale.get();
            this.xd *= scale;
            this.yd *= scale;
            this.zd *= scale;
        }
        throwHarder();
        double[] carry = spawnCarry.get();
        if (carry[3] != 0) {
            this.xd += carry[0];
            this.yd += carry[1];
            this.zd += carry[2];
            com.simpleblood.Tally.count("particle.carried");
        }

        float lifetimeMultiplier = SimpleBloodClient.getConfig().particleLifetimeMultiplier();

        int baseLifetime = BASE_LIFE + (int)(world.getRandom().nextFloat() * JITTER * 2) - JITTER;
        this.lifetime = (int)(baseLifetime * lifetimeMultiplier * spawnLifeScale.get());

        this.baseRed = red;
        this.baseGreen = green;
        this.baseBlue = blue;

        this.canTransformToFog = shouldTransformToFog.get();

        this.shouldMeltInWater = shouldDespawnInWater.get();
        this.kind = currentKind.get();
        this.type = spawnType.get();
        this.glows = spawnGlows.get();
        this.mayPaint = spawnPaintsSurfaces.get();
        this.vanishes = spawnVanishes.get();
        this.lifeShare = spawnLifeShare.get();
        this.chainDepth = runoffDepth.get();
        this.carriedPixels = spawnCarried.get();
        this.floorY = spawnFloorY.get();

        this.setColor(red, green, blue);

        this.alpha = solid ? 1f : 0.95f;

        float baseScale = MIN_SCALE + world.getRandom().nextFloat() * (MAX_SCALE - MIN_SCALE);
        this.quadSize = baseScale * sizeMultiplier * entitySizeMultiplier.get();
        this.targetScale = this.quadSize;

        BlockPos spawnPos = BlockPos.containing(x, y, z);
        BlockState spawnState = world.getBlockState(spawnPos);
        if (spawnState.is(Blocks.WATER) && canTransformToFog && SimpleBloodClient.getConfig().underwaterFogEnabled()) {
            spawnFogParticle();
            this.lifetime = 0;
        } else if (spawnState.is(Blocks.WATER) && shouldMeltInWater) {
            this.lifetime = 0;
        }
    }

    private volatile boolean ticked;

    @Override
    public void remove() {
        if (!ticked && !this.removed && com.simpleblood.compat.AsyncParticlesTicks.evictingSpawns()
                && com.simpleblood.compat.AsyncParticlesTicks.hold(this::putBack)) {
            return;
        }
        if (counted) {
            counted = false;
            countDeath();
        }
        super.remove();
    }

    private boolean isInWater() {
        BlockPos currentPos = BlockPos.containing(x, y, z);
        BlockState currentState = level.getBlockState(currentPos);
        if (currentState.is(Blocks.WATER)) {
            return true;
        }

        BlockPos nextPos = BlockPos.containing(x + xd, y + yd, z + zd);
        if (!nextPos.equals(currentPos)) {
            BlockState nextState = level.getBlockState(nextPos);
            if (nextState.is(Blocks.WATER)) {
                return true;
            }
        }

        int blockX = currentPos.getX();
        int blockY = currentPos.getY();
        int blockZ = currentPos.getZ();

        double fracX = x - blockX;
        double fracZ = z - blockZ;

        if (fracX < 0.1) {
            if (level.getBlockState(new BlockPos(blockX - 1, blockY, blockZ)).is(Blocks.WATER)) {
                return true;
            }
        } else if (fracX > 0.9) {
            if (level.getBlockState(new BlockPos(blockX + 1, blockY, blockZ)).is(Blocks.WATER)) {
                return true;
            }
        }

        if (fracZ < 0.1) {
            if (level.getBlockState(new BlockPos(blockX, blockY, blockZ - 1)).is(Blocks.WATER)) {
                return true;
            }
        } else if (fracZ > 0.9) {
            if (level.getBlockState(new BlockPos(blockX, blockY, blockZ + 1)).is(Blocks.WATER)) {
                return true;
            }
        }

        return false;
    }

    private void putBack() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == this.level) mc.particleEngine.add(this);
    }

    @Override
    public void tick() {
        ticked = true;
        census.ticked();
        if (!Guard.ok(Guard.Part.PARTICLES)) {
            this.remove();
            return;
        }
        try {
            tickBlood();
        } catch (Throwable t) {
            Guard.fail(Guard.Part.PARTICLES, "a blood drop moving", t);
            this.remove();
        }
    }

    private boolean landsOnBody(double fromX, double fromY, double fromZ) {
        if (!Double.isFinite(x + y + z + fromX + fromY + fromZ)) return true;
        Vec3 from = new Vec3(fromX, fromY, fromZ), to = new Vec3(x, y, z);
        if (from.distanceToSqr(to) > 16 * 16) return false;
        if (landsOnRagdoll(fromX, fromY, fromZ)) return true;
        net.minecraft.world.phys.AABB path = new net.minecraft.world.phys.AABB(from, to).inflate(0.05);
        if (com.simpleblood.RenderThread.on()) {
            for (net.minecraft.world.entity.LivingEntity e : level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, path)) {
                if (com.simpleblood.mob.MobBlood.hiddenByRagdoll(e)) continue;
                if (stains(e, e.getBoundingBox(), from, to)) return true;
            }
            return false;
        }
        for (com.simpleblood.mob.MobBlood.Body b : com.simpleblood.mob.MobBlood.bodies()) {
            if (b.box().intersects(path) && stains(b.entity(), b.box(), from, to)) return true;
        }
        return false;
    }

    private boolean landsOnRagdoll(double fromX, double fromY, double fromZ) {
        if (born == null) return false;
        com.simpleblood.mob.RagdollBodies.Hit hit = com.simpleblood.mob.RagdollBodies.dropHit(fromX, fromY, fromZ, x, y, z,
                born.x, born.y, born.z, age < com.simpleblood.mob.RagdollBodies.BORN_GRACE_TICKS);
        if (hit == null) return false;
        com.simpleblood.Tally.count("ragdoll.drop.hit");
        int mobId = hit.body().mobId();
        if (mobId < 0) return true;
        Vec3 d = new Vec3(x - fromX, y - fromY, z - fromZ);
        Vec3 dir = d.lengthSqr() < 1.0e-8 ? new Vec3(0, -1, 0) : d.normalize();
        int colour = dropColour();
        float size = splash ? 1.2f : 0.8f;
        Vec3 point = hit.at();
        int carried = carriedPixels;
        com.simpleblood.RenderThread.run(() -> com.simpleblood.mob.MobBlood.landedOnRagdoll(mobId, point, dir, colour, size, carried));
        return true;
    }

    private int dropColour() {
        int rgb = ((int) (baseRed * 255) << 16) | ((int) (baseGreen * 255) << 8) | (int) (baseBlue * 255);
        if (rgb == 0) rgb = 0x010101;
        if (glows) rgb |= com.simpleblood.BloodColor.GLOW_BIT;
        return rgb;
    }

    private boolean stains(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.phys.AABB box, Vec3 from, Vec3 to) {
        if (box.inflate(0.3).contains(born)) return false;
        java.util.Optional<Vec3> at = box.clip(from, to);
        if (at.isEmpty() && !box.contains(to)) return false;
        Vec3 d = to.subtract(from);
        Vec3 dir = d.lengthSqr() < 1.0e-8 ? new Vec3(0, -1, 0) : d.normalize();
        int colour = dropColour();
        Vec3 point = at.orElse(to);
        float size = splash ? 1.2f : 0.8f;
        int carried = carriedPixels;
        if (carried > 0) com.simpleblood.RenderThread.run(() -> com.simpleblood.mob.MobBlood.landedCarried(e, point, dir, colour, carried));
        else com.simpleblood.RenderThread.run(() -> com.simpleblood.mob.MobBlood.landed(e, point, dir, colour, size));
        return true;
    }

    @Override
    public void blow(double dx, double dy, double dz) {
        xd += dx;
        yd += dy;
        zd += dz;
    }

    protected void throwHarder() {
        if (!spawnThrown.get()) return;
        float speed = throwSpeedNow(true), up = throwUpNow(true);
        this.xd = thrown(xd, false, speed, up);
        this.yd = thrown(yd, true, speed, up);
        this.zd = thrown(zd, false, speed, up);
    }

    void showFlight(SpriteSet sprites) {
        showFlight(sprites, BloodSprayParticle.FLIGHT);
    }

    void showFlight(SpriteSet sprites, FlightSprites set) {
        if (spawnStreaks.get()) {
            this.flight = sprites;
            this.flightSet = set;
        }
        setSprite(sprites.get(0, set.sprites() - 1));
    }

    private float stainScale() {
        float ratio = quadSize / SimpleBloodClient.getConfig().referenceDropSize();
        return Math.max(0.3f, Math.min(4f, ratio * ratio));
    }

    @Override
    public float getQuadSize(float partialTick) {
        float size = super.getQuadSize(partialTick) * drawScale;
        return solid ? size * fade : size;
    }

    private void alignToFlight(Camera camera) {
        double vx = xd, vy = yd, vz = zd;
        double speed2 = vx * vx + vy * vy + vz * vz;
        if (speed2 < 1.0e-7) return;
        //? if <=1.21.1 {
        /*org.joml.Vector3f up = camera.getUpVector();
        org.joml.Vector3f left = camera.getLeftVector();
        *///?} else {
        org.joml.Vector3fc up = camera.upVector();
        org.joml.Vector3fc left = camera.leftVector();
        //?}
        double sy = vx * up.x() + vy * up.y() + vz * up.z();
        double sx = -(vx * left.x() + vy * left.y() + vz * left.z());
        this.setSprite(flight.get(flightSet.pick(sx, sy, Math.sqrt(speed2), shown), flightSet.sprites() - 1));
    }

    //? if <=1.21.1 {
    /*@Override
    public void render(com.mojang.blaze3d.vertex.VertexConsumer buffer, Camera camera, float partialTick) {
        if (flight != null) alignToFlight(camera);
        super.render(buffer, camera, partialTick);
    }
    *///?} elif <26.1 {
    /*@Override
    public void extract(net.minecraft.client.renderer.state.QuadParticleRenderState state, Camera camera, float partialTick) {
        if (flight != null) alignToFlight(camera);
        super.extract(state, camera, partialTick);
    }
    *///?} else {
    @Override
    public void extract(net.minecraft.client.renderer.state.level.QuadParticleRenderState state, Camera camera, float partialTick) {
        if (flight != null) alignToFlight(camera);
        super.extract(state, camera, partialTick);
    }
    //?}

    private void tickBlood() {
        if (born == null) born = new Vec3(x, y, z);
        if (!shouldMeltInWater) {
            boolean inWater = isInWater();

            if (inWater && canTransformToFog && SimpleBloodClient.getConfig().underwaterFogEnabled()) {
                if (age > 0 && chainDepth == 0) com.simpleblood.BloodSounds.intoWater(level, new Vec3(x, y, z));
                spawnFogParticle();
                this.remove();
                return;
            }
        }

        if (kind == com.simpleblood.BloodKind.LIQUID && mayPaint && !vanishes && SimpleBloodClient.getConfig().surfaces.enabled
                && com.simpleblood.surface.BloodSurfaces.inCauldronWater(level, x, y, z)) {
            Vec3 at = new Vec3(x, y, z);
            if (age > 0 && chainDepth == 0) com.simpleblood.BloodSounds.intoWater(level, at);
            int rgb = (Math.round(baseRed * 255) << 16) | (Math.round(baseGreen * 255) << 8) | Math.round(baseBlue * 255);
            com.simpleblood.surface.BloodSurfaces.intoCauldron(level, at, rgb);
            this.remove();
            return;
        }

        if (kind == com.simpleblood.BloodKind.LIQUID && SimpleBloodClient.getConfig().surfaces.heatDries
                && level.getFluidState(net.minecraft.core.BlockPos.containing(x, y, z)).is(net.minecraft.tags.FluidTags.LAVA)) {
            com.simpleblood.Tally.count("heat.lava");
            Vec3 at = new Vec3(x, y, z);
            com.simpleblood.BloodSounds.sizzle(level, at);
            RenderThread.run(() -> level.addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, at.x, at.y + 0.1, at.z, 0, 0.03, 0));
            this.remove();
            return;
        }

        if (shouldMeltInWater && isInWater()) {
            if (kind == com.simpleblood.BloodKind.EMBER) com.simpleblood.BloodSounds.fizzle(level, new Vec3(x, y, z));
            this.remove();
            return;
        }

        double prevX = x, prevY = y, prevZ = z;
        double wantX = xd, wantY = yd, wantZ = zd;

        if (age == 0 && !ghost && insideCollision(x, y, z)) ghost = true;

        if (ghost) {
            this.xo = x; this.yo = y; this.zo = z;
            if (this.age++ >= this.lifetime) { this.remove(); return; }
            this.setPos(x + xd, y + yd, z + zd);
            boolean paints = SimpleBloodClient.getConfig().surfaces.enabled && kind.paintsSurfaces() && mayPaint;
            if (paints && depositOnSurface(prevX, prevY, prevZ, wantX, wantY, wantZ, false)) {
                this.remove();
                return;
            }
            if (!insideCollision(x, y, z)) ghost = false;
        } else {
            super.tick();
        }
        if (this.removed) return;

        if (!Double.isNaN(floorY) && y < floorY) {
            this.remove();
            return;
        }

        if (chainDepth == 0 && kind.paintsSurfaces() && mayPaint && com.simpleblood.mob.MobBlood.catchesDrops()
                && landsOnBody(prevX, prevY, prevZ)) {
            this.remove();
            return;
        }

        float gravityMult = SimpleBloodClient.getConfig().particleGravityMultiplier();
        float dragMult = SimpleBloodClient.getConfig().particleDragMultiplier();

        yd -= BASE_GRAVITY * gravityMult;
        if (blown) {
            if (lateTicks < 0) lateTicks = madeAt == Long.MIN_VALUE ? 0 : (int) Math.max(0, Math.min(40, level.getGameTime() - madeAt - 1));
            com.simpleblood.Blasts.gust(level, x, y, z, this, lateTicks);
        }

        float dragMultiplier = Math.max(0f, 1f - (1f - BASE_DRAG) * dragMult);

        if (isInWater() && (!canTransformToFog || !SimpleBloodClient.getConfig().underwaterFogEnabled())) {
            dragMultiplier = 0.70f;
        }

        xd *= dragMultiplier;
        yd *= dragMultiplier;
        zd *= dragMultiplier;

        boolean blocked = Math.abs((x - prevX) - wantX) > 1.0e-6
                || Math.abs((y - prevY) - wantY) > 1.0e-6
                || Math.abs((z - prevZ) - wantZ) > 1.0e-6;

        if (!blocked && !isOnGround && kind.paintsSurfaces() && mayPaint && !vanishes && SimpleBloodClient.getConfig().surfaces.enabled) {
            BlockPos here = BlockPos.containing(x, y, z);
            BlockState hereState = level.getBlockState(here);
            boolean thin = false;
            if (hereState.isAir()) {
                BlockState below = level.getBlockState(here.below());
                thin = BloodSurfaces.isHandDrawn(below) || BloodSurfaces.hasTiltedFaces(below)
                        || BloodSurfaces.isHandDrawn(level.getBlockState(here.above()));
            } else if (BloodSurfaces.isHandDrawn(hereState) || BloodSurfaces.hasTiltedFaces(hereState)) {
                thin = true;
            } else if (com.simpleblood.BlockShapes.collision(hereState, level, here).isEmpty()) {
                thin = BloodSurfaces.isCrossModel(hereState) && !BloodSurfaces.sways(hereState);
            }
            if (!thin && BloodSurfaces.movingBodiesCross(level, new Vec3(prevX, prevY, prevZ), new Vec3(x, y, z))) {
                thin = true;
            }
            if (thin && depositOnSurface(prevX, prevY, prevZ, wantX, wantY, wantZ, false)) {
                this.remove();
                return;
            }
        }

        if (blocked && vanishes) {
            this.remove();
            return;
        }
        if (blocked && !isOnGround) {
            boolean paints = SimpleBloodClient.getConfig().surfaces.enabled && kind.paintsSurfaces() && mayPaint;

            if (paints && depositOnSurface(prevX, prevY, prevZ, wantX, wantY, wantZ, true)) {
                this.remove();
                return;
            }
            if (paints && phantomContact(prevX, prevY, prevZ, wantX, wantY, wantZ)) {
                ghost = true;
                stopped = false;
                xd = wantX; yd = wantY; zd = wantZ;
                this.setPos(prevX + wantX, prevY + wantY, prevZ + wantZ);
                return;
            }
            if (onGround) {
                isOnGround = true;
                xd = 0;
                yd = 0;
                zd = 0;
                if (paints && soakFrom < 0) soakFrom = age;
            }
        }

        if (isOnGround && age % 10 == 0) {
            BlockPos posBelow = BlockPos.containing(x, y - 0.1, z);
            boolean hasBlockBelow = !level.getBlockState(posBelow).isAir();

            if (!hasBlockBelow) {
                isOnGround = false;
                stopped = false;
                yd = -0.1;
            }
        }

        if (isOnGround && this.quadSize < targetScale) {
            this.quadSize += (targetScale - this.quadSize) * 0.15f;
        }

        if (soakFrom >= 0) {
            float left = 1.0f - (age - soakFrom) / (float) SOAK_TICKS;
            if (left <= 0f) {
                this.remove();
                return;
            }
            fade = Math.min(fade, left);
            if (!solid) this.alpha = Math.min(this.alpha, 0.95f * left);
            return;
        }

        float lifeFraction = 1.0f - (float) age / lifetime;
        if (lifeFraction < 0.25f) {
            fade = lifeFraction / 0.25f;
            if (!solid) this.alpha = 0.95f * fade;
        }
    }

    private boolean phantomContact(double fromX, double fromY, double fromZ, double wantX, double wantY, double wantZ) {
        double len = Math.sqrt(wantX * wantX + wantY * wantY + wantZ * wantZ);
        if (len > 1.0e-6) {
            double s = (len + 0.03) / len;
            double cx = fromX + wantX * s, cy = fromY + wantY * s, cz = fromZ + wantZ * s;
            for (net.minecraft.world.phys.AABB b : solidBoxes(BlockPos.containing(cx, cy, cz))) {
                if (b.inflate(0.002).contains(cx, cy, cz)) return !BloodSurfaces.visibleSolidAt(level, cx, cy, cz);
            }
        }
        Vec3 p = contactPoint();
        return p != null && !BloodSurfaces.visibleSolidAt(level, p.x, p.y, p.z);
    }

    private BloodSurfaces.Hit traceToContact() {
        Vec3 end = contactPoint();
        if (end == null) return null;
        Vec3 centre = new Vec3(x, y, z);
        Vec3 toEnd = end.subtract(centre);
        if (toEnd.lengthSqr() < 1.0e-8) return BloodSurfaces.trace(level, centre.add(0, 0.1, 0), centre.add(0, -0.1, 0));
        Vec3 dir = toEnd.normalize();
        return BloodSurfaces.trace(level, end.subtract(dir.scale(0.15)), end.add(dir.scale(0.02)));
    }

    private Vec3 contactPoint() {
        net.minecraft.world.phys.AABB box = getBoundingBox().inflate(0.05);
        Vec3 centre = new Vec3(x, y, z);
        Vec3 best = null, bestMid = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(
                net.minecraft.util.Mth.floor(box.minX), net.minecraft.util.Mth.floor(box.minY), net.minecraft.util.Mth.floor(box.minZ),
                net.minecraft.util.Mth.floor(box.maxX), net.minecraft.util.Mth.floor(box.maxY), net.minecraft.util.Mth.floor(box.maxZ))) {
            for (net.minecraft.world.phys.AABB w : solidBoxes(pos)) {
                if (!w.intersects(box)) continue;
                Vec3 q = new Vec3(Math.max(w.minX, Math.min(w.maxX, x)),
                        Math.max(w.minY, Math.min(w.maxY, y)),
                        Math.max(w.minZ, Math.min(w.maxZ, z)));
                double d = q.distanceToSqr(centre);
                if (d < bestDist) { bestDist = d; best = q; bestMid = w.getCenter(); }
            }
        }
        if (best == null) return null;
        if (bestDist < 1.0e-8) return centre;
        Vec3 inward = bestMid.subtract(best);
        return inward.lengthSqr() < 1.0e-8 ? best : best.add(inward.normalize().scale(0.02));
    }

    private boolean insideCollision(double px, double py, double pz) {
        for (net.minecraft.world.phys.AABB b : solidBoxes(BlockPos.containing(px, py, pz))) {
            if (b.inflate(0.002).contains(px, py, pz)) return true;
        }
        return false;
    }

    private java.util.List<net.minecraft.world.phys.AABB> solidBoxes(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || BloodSurfaces.sways(state)) return java.util.List.of();
        net.minecraft.world.phys.shapes.VoxelShape collision = com.simpleblood.BlockShapes.collision(state, level, pos);
        if (collision.isEmpty()) return java.util.List.of();
        net.minecraft.world.phys.shapes.VoxelShape drawn = com.simpleblood.BlockShapes.outline(state, level, pos);
        double top = drawn.isEmpty() ? Double.MAX_VALUE : drawn.max(net.minecraft.core.Direction.Axis.Y);
        java.util.List<net.minecraft.world.phys.AABB> out = new java.util.ArrayList<>();
        for (net.minecraft.world.phys.AABB b : collision.toAabbs()) {
            if (b.minY >= top) continue;
            out.add(new net.minecraft.world.phys.AABB(
                    b.minX + pos.getX(), b.minY + pos.getY(), b.minZ + pos.getZ(),
                    b.maxX + pos.getX(), Math.min(b.maxY, top) + pos.getY(), b.maxZ + pos.getZ()));
        }
        return out;
    }

    @Override
    public void move(double dx, double dy, double dz) {
        if (stopped) return;
        double ox = dx, oy = dy, oz = dz;
        if (this.hasPhysics && (dx != 0 || dy != 0 || dz != 0) && dx * dx + dy * dy + dz * dz < 10000.0) {
            net.minecraft.world.phys.AABB box = getBoundingBox();
            net.minecraft.world.phys.AABB swept = box.expandTowards(dx, dy, dz).inflate(1.0e-7);
            java.util.List<net.minecraft.world.phys.AABB> solids = new java.util.ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(
                    net.minecraft.util.Mth.floor(swept.minX), net.minecraft.util.Mth.floor(swept.minY) - 1, net.minecraft.util.Mth.floor(swept.minZ),
                    net.minecraft.util.Mth.floor(swept.maxX), net.minecraft.util.Mth.floor(swept.maxY), net.minecraft.util.Mth.floor(swept.maxZ))) {
                for (net.minecraft.world.phys.AABB b : solidBoxes(pos)) {
                    if (b.intersects(swept)) solids.add(b);
                }
            }
            dy = clip(solids, box, 1, dy);
            box = box.move(0, dy, 0);
            if (Math.abs(dx) < Math.abs(dz)) {
                dz = clip(solids, box, 2, dz);
                box = box.move(0, 0, dz);
                dx = clip(solids, box, 0, dx);
            } else {
                dx = clip(solids, box, 0, dx);
                box = box.move(dx, 0, 0);
                dz = clip(solids, box, 2, dz);
            }
        }
        if (dx != 0 || dy != 0 || dz != 0) {
            setBoundingBox(getBoundingBox().move(dx, dy, dz));
            setLocationFromBoundingbox();
        }
        if (Math.abs(oy) >= 1.0e-5 && Math.abs(dy) < 1.0e-5) stopped = true;
        this.onGround = oy != dy && oy < 0;
        if (ox != dx) this.xd = 0;
        if (oz != dz) this.zd = 0;
    }

    private static double clip(java.util.List<net.minecraft.world.phys.AABB> solids, net.minecraft.world.phys.AABB box, int axis, double d) {
        if (d == 0) return 0;
        final double eps = 1.0e-7;
        for (net.minecraft.world.phys.AABB s : solids) {
            boolean overlapX = s.maxX > box.minX + eps && s.minX < box.maxX - eps;
            boolean overlapY = s.maxY > box.minY + eps && s.minY < box.maxY - eps;
            boolean overlapZ = s.maxZ > box.minZ + eps && s.minZ < box.maxZ - eps;
            switch (axis) {
                case 0 -> {
                    if (!overlapY || !overlapZ) continue;
                    if (d > 0 && s.minX >= box.maxX - eps) d = Math.min(d, s.minX - box.maxX);
                    else if (d < 0 && s.maxX <= box.minX + eps) d = Math.max(d, s.maxX - box.minX);
                }
                case 1 -> {
                    if (!overlapX || !overlapZ) continue;
                    if (d > 0 && s.minY >= box.maxY - eps) d = Math.min(d, s.minY - box.maxY);
                    else if (d < 0 && s.maxY <= box.minY + eps) d = Math.max(d, s.maxY - box.minY);
                }
                default -> {
                    if (!overlapX || !overlapY) continue;
                    if (d > 0 && s.minZ >= box.maxZ - eps) d = Math.min(d, s.minZ - box.maxZ);
                    else if (d < 0 && s.maxZ <= box.minZ + eps) d = Math.max(d, s.maxZ - box.minZ);
                }
            }
        }
        return d > 0 ? Math.max(0, d) : Math.min(0, d);
    }

    private void spawnFogParticle() {
        double px = x, py = y, pz = z, vx = xd, vy = yd, vz = zd;
        RenderThread.run(() -> {
            com.simpleblood.particle.BloodFogParticle.setCurrentBloodColor(
                    new BloodColor.Color(baseRed, baseGreen, baseBlue)
            );
            com.simpleblood.particle.BloodFogParticle.setGlowing(glows);

            com.simpleblood.ClientBloodParticleSpawner.mergedFog(px, py, pz, vx, vy, vz);
        });
    }

    private boolean depositOnSurface(double fromX, double fromY, double fromZ,
                                     double wantX, double wantY, double wantZ, boolean touching) {
        if (clearsAtBirth != com.simpleblood.surface.BloodSurfaces.clears()) return true;
        Vec3 from = new Vec3(fromX, fromY, fromZ);
        Vec3 dir = new Vec3(wantX, wantY, wantZ);
        double len = dir.length();
        if (len < 1.0e-6) {
            dir = new Vec3(0, -1, 0);
            len = 1;
        }
        Vec3 to = from.add(dir.scale((len + this.bbWidth + 0.05) / len));

        BloodSurfaces.Hit hit = BloodSurfaces.traceMove(level, from, to);
        if (hit == null && onGround) {
            hit = BloodSurfaces.trace(level, new Vec3(x, y + 0.05, z), new Vec3(x, y - 0.2, z));
        }
        if (hit == null && touching) hit = traceToContact();
        if (hit == null) {
            com.simpleblood.Tally.count(RenderThread.on() ? "drop.miss" : "drop.miss.async");
            return false;
        }

        int colour = ((int) (baseRed * 255) << 16) | ((int) (baseGreen * 255) << 8) | (int) (baseBlue * 255);
        if (glows) colour |= BloodColor.GLOW_BIT;
        float amount = SimpleBloodClient.getConfig().surfaceAmount();
        int pixels;
        if (carriedPixels > 0) {
            pixels = carriedPixels;
        } else {
            float base = stainBySize ? 1.5f + random.nextFloat() * 1.4f : 1 + random.nextInt(2) + (quadSize > 0.22f ? 1 : 0);
            if (splash) base += 2 + random.nextInt(2);
            if (stainBySize) base *= stainScale();
            if (kind == com.simpleblood.BloodKind.POWDER) base = 1 + random.nextInt(2);
            int res = SimpleBloodClient.getConfig().surfaces.resolution;
            float areaScale = res >= 16 ? 3.0f : 1.0f;
            pixels = Math.max(amount > 0 ? 1 : 0, Math.round(base * amount * areaScale * landingScale));
            if (chainDepth > 0) pixels = Math.max(1, pixels - chainDepth);
        }

        Vec3 travel = new Vec3(wantX, wantY, wantZ);
        boolean powder = kind == com.simpleblood.BloodKind.POWDER;
        BloodSurfaces.Hit landed = hit;
        if (!RenderThread.on()) {
            com.simpleblood.Tally.count("drop.later");
            BloodSurfaces.depositLater(type, level, landed, colour, pixels, travel, powder, lifeShare, result -> landedSound(landed, result));
            return true;
        }
        int result = BloodSurfaces.depositOf(type, level, hit, colour, pixels, travel, powder, lifeShare);
        landedSound(hit, result);
        return result != BloodSurfaces.NOTHING;
    }

    private void landedSound(BloodSurfaces.Hit hit, int result) {
        if (result == BloodSurfaces.NOTHING) return;
        boolean intoPuddle = result == BloodSurfaces.INTO_PUDDLE;
        if (chainDepth == 0) com.simpleblood.BloodSounds.landed(level, hit.point(), intoPuddle, splash, kind, type);
        else com.simpleblood.BloodSounds.drip(level, hit.point(), intoPuddle);
    }

    //? if <26.1 {
    /*@Override
    protected int getLightColor(float partialTick) {
        return kind == com.simpleblood.BloodKind.EMBER || glows ? 0xF000F0 : super.getLightColor(partialTick);
    }
    *///?} else {
    @Override
    protected int getLightCoords(float partialTick) {
        return kind == com.simpleblood.BloodKind.EMBER || glows ? 0xF000F0 : super.getLightCoords(partialTick);
    }
    //?}

    private final boolean solid = com.simpleblood.compat.ShaderPacks.inUse();
    private float fade = 1f;

    //? if <=1.21.1 {
    /*@Override
    public net.minecraft.client.particle.ParticleRenderType getRenderType() {
        return solid ? net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_OPAQUE
                : net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
    *///?} else {
    @Override
    protected Layer getLayer() {
        return solid ? Layer.OPAQUE : Layer.TRANSLUCENT;
    }
    //?}

    public static class Factory implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet spriteProvider;
        private final boolean splash;

        public Factory(SpriteSet spriteProvider) {
            this(spriteProvider, false);
        }

        public Factory(SpriteSet spriteProvider, boolean splash) {
            this.spriteProvider = spriteProvider;
            this.splash = splash;
        }

        @Override
        //? if <=1.21.1 {
        /*public Particle createParticle(SimpleParticleType type, ClientLevel world,
                                       double x, double y, double z,
                                       double velX, double velY, double velZ) {
        *///?} else {
        public Particle createParticle(SimpleParticleType type, ClientLevel world,
                                       double x, double y, double z,
                                       double velX, double velY, double velZ,
                                       RandomSource random) {
        //?}
            if (!Guard.ok(Guard.Part.PARTICLES)) return null;
            try {
                float sizeMultiplier = SimpleBloodClient.getConfig().particleSizeMultiplier();
                BloodColor.Color color = currentBloodColor.get();

                //? if <=1.21.1 {
                /*TextureAtlasSprite sprite = this.spriteProvider.get(world.getRandom());
                *///?} else {
                TextureAtlasSprite sprite = this.spriteProvider.get(random);
                //?}
                BloodParticle particle = new BloodParticle(world, x, y, z, velX, velY, velZ, sprite, sizeMultiplier,
                        color.red, color.green, color.blue);
                particle.splash = splash;
                particle.showFlight(spriteProvider);
                particle.drawScale = FLIGHT_DRAW_SCALE;
                particle.stainBySize = true;
                return particle;
            } catch (Throwable t) {
                Guard.fail(Guard.Part.PARTICLES, "creating a blood drop", t);
                return null;
            }
        }
    }
}
