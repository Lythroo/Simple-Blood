package com.simpleblood.held;

import com.simpleblood.BloodColor;
import com.simpleblood.BloodKind;
import com.simpleblood.HitContext;
import com.simpleblood.SimpleBlood;
import com.simpleblood.SimpleBloodClient;
import com.simpleblood.SimpleBloodConfig;
import com.simpleblood.mob.ArmBlood;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Blood on the items the player hits with: when it lands, which item it belongs to, and how it dries. */
public final class HeldBlood {
    private HeldBlood() {}

    private static final int OFFHAND_SLOT = 40;
    private static final float MOST_COVERED = 0.45f;
    private static final int LOST_TICKS = 40;
    private static final int SAME_BLOW_TICKS = 5;
    private static final int PAGE_REST_TICKS = 10;
    private static final RandomSource RNG = RandomSource.create();

    private static final Map<Integer, HeldCoat> COATS = new HashMap<>();
    private static final HeldCoat[] PAGES = new HeldCoat[HeldTexture.PAGES];
    private static ClientLevel lastLevel;
    private static int now;
    private static int lastVictim = -1, lastBlow = -1000;

    private static SimpleBloodConfig.HeldSettings settings() {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        return cfg == null ? null : cfg.held;
    }

    public static void hit(LivingEntity victim, HitContext ctx) {
        SimpleBloodConfig.HeldSettings s = settings();
        LocalPlayer player = Minecraft.getInstance().player;
        if (s == null || !s.enabled || s.amount <= 0 || player == null || ctx == null || !HitContext.ownBlow(victim.getId())) return;
        if (victim.getId() == lastVictim && now - lastBlow < SAME_BLOW_TICKS) return;
        if (SimpleBlood.bloodKindOf(victim) != BloodKind.LIQUID) return;
        lastVictim = victim.getId();
        lastBlow = now;
        float amount = s.amount / 100f;
        int spots = Math.max(1, Math.round((1.5f + Math.min(5, ctx.damage * 0.35f)) * amount));
        int life = Math.max(1, s.lifetimeSeconds) * 20;
        int colour = colourOf(victim);
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            ArmBlood.splash(spots, colour, life);
            return;
        }
        int slot = selected(player.getInventory());
        HeldCoat coat = COATS.get(slot);
        if (coat == null || coat.item != held.getItem()) {
            drop(slot);
            coat = new HeldCoat(held.getItem());
            COATS.put(slot, coat);
        }
        coat.splash(spots, Math.min(1f, MOST_COVERED * amount), colour, life);
        com.simpleblood.Tally.count("held.hit");
    }

    private static int colourOf(LivingEntity e) {
        BloodColor.Color c = BloodColor.getBloodColor(e);
        return ((int) (c.red * 255) << 16) | ((int) (c.green * 255) << 8) | (int) (c.blue * 255);
    }

    private static int selected(Inventory inventory) {
        //? if <=1.21.1 {
        /*return inventory.selected;
        *///?} else {
        return inventory.getSelectedSlot();
        //?}
    }

    static HeldCoat coatIn(LocalPlayer player, InteractionHand hand) {
        if (COATS.isEmpty()) return null;
        boolean main = hand == InteractionHand.MAIN_HAND;
        HeldCoat coat = COATS.get(main ? selected(player.getInventory()) : OFFHAND_SLOT);
        ItemStack held = main ? player.getMainHandItem() : player.getOffhandItem();
        return coat != null && held.is(coat.item) ? coat : null;
    }

    /** Notes that the item is in view; false while every page of the texture is taken by others. */
    static boolean inView(HeldCoat coat) {
        coat.lastDrawn = now;
        if (coat.page != HeldCoat.NO_PAGE) return true;
        for (int i = 0; i < PAGES.length; i++) {
            HeldCoat other = PAGES[i];
            if (other != null && now - other.lastDrawn < PAGE_REST_TICKS) continue;
            if (other != null) {
                other.page = HeldCoat.NO_PAGE;
                other.patches = List.of();
            }
            PAGES[i] = coat;
            coat.page = i;
            coat.repaintSoon();
            return true;
        }
        return false;
    }

    public static void tick(Minecraft mc) {
        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            clear();
        }
        SimpleBloodConfig.HeldSettings s = settings();
        if (mc.level == null || mc.player == null || s == null || mc.isPaused()) return;
        now++;
        if (!s.enabled) {
            clear();
            return;
        }
        int wash = washOf(mc.player);
        ArmBlood.tick(now, wash);
        if (COATS.isEmpty()) return;
        follow(mc.player);
        float opacity = SimpleBloodClient.getConfig().surfaces.opacity / 100f;
        for (Map.Entry<Integer, HeldCoat> e : new ArrayList<>(COATS.entrySet())) {
            HeldCoat coat = e.getValue();
            coat.tick(now, wash, RNG);
            if (coat.isEmpty()) drop(e.getKey());
            else if (coat.page != HeldCoat.NO_PAGE && now - coat.lastDrawn < PAGE_REST_TICKS) coat.repaint(now, opacity);
        }
    }

    private static int washOf(LocalPlayer player) {
        if (player.isUnderWater()) return 40;
        if (player.isInWater()) return 12;
        return SimpleBloodClient.getConfig().surfaces.rainWashes && player.isInWaterOrRain() ? 3 : 0;
    }

    /** Keeps blood with its item when the item moves to another slot. */
    private static void follow(LocalPlayer player) {
        Inventory inventory = player.getInventory();
        List<Integer> moved = new ArrayList<>(0);
        for (Map.Entry<Integer, HeldCoat> e : COATS.entrySet()) {
            HeldCoat coat = e.getValue();
            if (inventory.getItem(e.getKey()).is(coat.item)) coat.missingTicks = 0;
            else moved.add(e.getKey());
        }
        for (int slot : moved) {
            HeldCoat coat = COATS.get(slot);
            int to = slotOf(inventory, coat);
            if (to >= 0) {
                COATS.remove(slot);
                coat.missingTicks = 0;
                COATS.put(to, coat);
            } else if (++coat.missingTicks > LOST_TICKS && !player.containerMenu.getCarried().is(coat.item)) {
                drop(slot);
            }
        }
    }

    private static int slotOf(Inventory inventory, HeldCoat coat) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!COATS.containsKey(i) && inventory.getItem(i).is(coat.item)) return i;
        }
        return -1;
    }

    private static void drop(int slot) {
        HeldCoat coat = COATS.remove(slot);
        if (coat != null && coat.page != HeldCoat.NO_PAGE) PAGES[coat.page] = null;
    }

    public static void clear() {
        COATS.clear();
        java.util.Arrays.fill(PAGES, null);
        ArmBlood.clear();
    }
}
