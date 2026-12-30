package com.simpleblood.screen;

import com.simpleblood.BloodColor;
import com.simpleblood.BloodKind;
import com.simpleblood.HitContext;
import com.simpleblood.SimpleBlood;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.SimpleBloodConfig;
import com.simpleblood.Tally;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Blood on your own view in first person: which hits put it there, and how it dries. */
public final class ScreenBlood {

    private ScreenBlood() {}

    private static final int MAX_SPLATS = 14;
    private static final double CLOSE = 3.0;
    private static final double IN_VIEW = 0.5;
    private static final int UNDER_WATER_AGING = 8;

    private static final Random RNG = new Random();
    private static final List<ScreenSplat> SPLATS = new ArrayList<>();
    private static Object lastPlayer;

    public static void hit(LivingEntity entity, HitContext ctx) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        Minecraft mc = Minecraft.getInstance();
        if (cfg == null || !cfg.globalEnabled() || !cfg.screenBlood.enabled || mc.player == null || !firstPerson(mc)) return;
        if (SimpleBlood.bloodKindOf(entity) != BloodKind.LIQUID) return;
        boolean own = entity == mc.player;
        if (!own && !(cfg.screenBlood.closeHits && closeInView(mc.player, entity))) return;

        float amount = cfg.screenBlood.amount / 100f * cfg.masterAmount();
        float wanted = (own ? 1.5f + ctx.severity * 4f : 0.5f + ctx.severity * 1.5f) * amount;
        int count = (int) wanted + (RNG.nextFloat() < wanted - (int) wanted ? 1 : 0);
        for (int i = 0; i < count; i++) add(colourOf(entity), cfg.screenBlood, own ? 1f : 0.65f);
        if (count > 0) Tally.count(own ? "screen.own" : "screen.close");
    }

    /** Splats of another mod's making. The player's settings still decide whether and how much. */
    public static void splat(int rgb, int count) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        Minecraft mc = Minecraft.getInstance();
        if (!cfg.screenBlood.enabled || mc.player == null || !firstPerson(mc)) return;
        int wanted = Math.min(MAX_SPLATS, Math.round(count * cfg.screenBlood.amount / 100f * cfg.masterAmount()));
        for (int i = 0; i < wanted; i++) add(rgb, cfg.screenBlood, 1f);
    }

    private static void add(int colour, SimpleBloodConfig.ScreenBloodSettings settings, float size) {
        if (SPLATS.size() >= MAX_SPLATS) SPLATS.remove(0);
        float scale = size * (0.7f + RNG.nextFloat() * 0.6f);
        int lifetime = Math.round(settings.lifetimeSeconds * 20 * (0.8f + RNG.nextFloat() * 0.4f));
        SPLATS.add(ScreenSplat.random(RNG, scale, colour, lifetime));
    }

    private static int colourOf(LivingEntity entity) {
        BloodColor.Color c = BloodColor.getBloodColor(entity);
        return ((int) (c.red * 255) << 16) | ((int) (c.green * 255) << 8) | (int) (c.blue * 255);
    }

    private static boolean closeInView(LivingEntity viewer, LivingEntity entity) {
        Vec3 eye = viewer.getEyePosition();
        if (entity.getBoundingBox().distanceToSqr(eye) > CLOSE * CLOSE) return false;
        Vec3 to = entity.getBoundingBox().getCenter().subtract(eye);
        return to.lengthSqr() < 1.0e-4 || to.normalize().dot(viewer.getLookAngle()) > IN_VIEW;
    }

    static boolean firstPerson(Minecraft mc) {
        return mc.options.getCameraType().isFirstPerson();
    }

    public static void tick(Minecraft mc) {
        if (mc.player != lastPlayer) {
            lastPlayer = mc.player;
            clear();
        }
        if (SPLATS.isEmpty()) return;
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (!cfg.globalEnabled() || !cfg.screenBlood.enabled) {
            clear();
            return;
        }
        int ticks = mc.player != null && mc.player.isUnderWater() ? UNDER_WATER_AGING : 1;
        SPLATS.removeIf(splat -> !splat.age(ticks));
    }

    public static void clear() {
        SPLATS.clear();
    }

    static List<ScreenSplat> splats() {
        return SPLATS;
    }
}
