package com.simpleblood;

import com.simpleblood.BloodColor.Color;
import com.simpleblood.addon.DamageRules;
import com.simpleblood.addon.ItemRules;
import com.simpleblood.addon.MobColor;
import com.simpleblood.addon.MobRules;
import com.simpleblood.addon.RagdollSources;
import com.simpleblood.addon.Rule;
import com.simpleblood.addon.RuleSet;
import com.simpleblood.api.BloodEffects;
import com.simpleblood.api.BloodWeapons;
import com.simpleblood.api.Registration;
import com.simpleblood.surface.BloodSurfaces;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The first API of Simple Blood. It still works and passes everything on to the new one, so mods that
 * use it need no change. New code should use the {@code com.simpleblood.api} package, which can do more:
 *
 * <ul>
 *   <li>{@link com.simpleblood.api.MobBlood}: how mobs and players bleed</li>
 *   <li>{@link com.simpleblood.api.BloodEffects}: blood on demand</li>
 *   <li>{@link com.simpleblood.api.BloodWeapons}: weapons and armor</li>
 *   <li>{@link com.simpleblood.api.BloodCleaning}: taking blood away</li>
 *   <li>{@link com.simpleblood.api.structure.BloodStructures}: ragdolls and moving structures</li>
 * </ul>
 *
 * @deprecated use the classes above
 */
@Deprecated
public final class SimpleBloodAPI {

    private SimpleBloodAPI() {}

    /** entity id (e.g. {@code "mymod:custom_mob"}) → settings. */
    // Other mods register from their own init and we read from particle threads: concurrent maps.
    private static final Map<String, Registered> customBloodRegistry = new java.util.concurrent.ConcurrentHashMap<>();

    private record Registered(BloodSettings settings, Registration registration) {}

    private static final Map<ResourceKey<DamageType>, Registration> nonBleedingDamageTypes = new java.util.concurrent.ConcurrentHashMap<>();

    // ═══════════════════════════════════════════════════════════════════════
    // REGISTRATION
    // ═══════════════════════════════════════════════════════════════════════

    /** Register settings for an entity by its {@link EntityType} (recommended). */
    public static void registerEntityBlood(EntityType<?> entityType, BloodSettings settings) {
        registerEntityBlood(BuiltInRegistries.ENTITY_TYPE.getKey(entityType).toString(), settings);
    }

    /** Register settings for an entity by identifier. */
    public static void registerEntityBlood(Identifier entityId, BloodSettings settings) {
        registerEntityBlood(entityId.toString(), settings);
    }

    /** Register settings for an entity by string identifier, e.g. {@code "mymod:custom_mob"}. */
    public static void registerEntityBlood(String entityId, BloodSettings settings) {
        if (entityId == null || settings == null) return;
        Registered before = customBloodRegistry.put(entityId, new Registered(settings, MobRules.add(entityId, settings)));
        if (before != null) before.registration().remove();
        SimpleBlood.LOGGER.info("Registered custom blood settings for entity: {}", entityId);
    }

    /** @return settings for this entity id, or {@code null} if none are registered. */
    public static BloodSettings getEntityBloodSettings(String entityId) {
        Registered found = entityId == null ? null : customBloodRegistry.get(entityId);
        return found == null ? null : found.settings();
    }

    /** @return settings for this entity instance, or {@code null} if none are registered. */
    public static BloodSettings getEntityBloodSettings(LivingEntity entity) {
        return getEntityBloodSettings(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
    }

    /** @return {@code true} if custom settings exist for this entity id. */
    public static boolean hasCustomSettings(String entityId) {
        return entityId != null && customBloodRegistry.containsKey(entityId);
    }

    /** Remove the settings registered for an entity id. */
    public static void unregisterEntityBlood(String entityId) {
        if (entityId == null) return;
        Registered gone = customBloodRegistry.remove(entityId);
        if (gone != null) gone.registration().remove();
        SimpleBlood.LOGGER.info("Unregistered custom blood settings for entity: {}", entityId);
    }

    /** Remove all registered settings (mostly for testing / reload). */
    public static void clearAllRegistrations() {
        for (String entityId : Set.copyOf(customBloodRegistry.keySet())) unregisterEntityBlood(entityId);
        SimpleBlood.LOGGER.info("Cleared all custom blood registrations");
    }

    /** @return an unmodifiable view of every registered entity id. */
    public static Set<String> getRegisteredEntities() {
        return Collections.unmodifiableSet(customBloodRegistry.keySet());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // GLOBAL DAMAGE-TYPE SUPPRESSION
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Mark a damage type so it never produces blood for any entity (e.g. fire, magic).
     * The built-in drown / suffocation / dry-out types are always suppressed on top of
     * whatever you add here (unless an entity opts in via {@code setBleedWhenAsphyxiating}
     * or a {@code bleedPredicate}).
     */
    public static void addNonBleedingDamageType(ResourceKey<DamageType> type) {
        if (type != null) nonBleedingDamageTypes.computeIfAbsent(type, DamageRules::addBloodless);
    }

    /** Stop suppressing blood for a damage type previously added via {@link #addNonBleedingDamageType}. */
    public static void removeNonBleedingDamageType(ResourceKey<DamageType> type) {
        Registration added = type == null ? null : nonBleedingDamageTypes.remove(type);
        if (added != null) added.remove();
    }

    /** @return {@code true} if this damage type is a developer-registered non-bleeding one. */
    public static boolean isNonBleedingDamageType(net.minecraft.core.Holder<DamageType> type) {
        return DamageRules.bloodless(type);
    }

    /** @return {@code true} if this source matches a developer-registered non-bleeding damage type. */
    public static boolean isNonBleedingDamageType(DamageSource source) {
        return DamageRules.bloodless(source.typeHolder());
    }

    // ═══════════════════════════════════════════════════════════════════════
    // EFFECTS ON DEMAND (client side; call on the render thread)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Plays a hit burst on an entity as if it had just taken {@code damage}: same colour,
     * kind, size and puddles as a real hit, without the entity being hurt. Does nothing on
     * the server, for a dead entity, or when the mod is disabled.
     *
     * @return whether a burst was started
     */
    public static boolean spawnHit(LivingEntity entity, float damage) {
        return BloodEffects.hit(entity, damage);
    }

    /** Plays the death burst on an entity (client side). Returns whether it did. Any thread. */
    public static boolean spawnDeath(LivingEntity entity) {
        return BloodEffects.death(entity);
    }

    /**
     * Paints blood on the first block face met along the line {@code from -> to}, the way a
     * landing drop would (it then spreads, runs down sides and dries like any puddle).
     * {@code pixels} is roughly how many canvas pixels to lay down (a drop leaves 1-3, a
     * splash 3-6, at 16 px per block edge). Respects the "Puddles" settings. Client side.
     *
     * @return whether anything was painted
     */
    public static boolean paint(Level level, Vec3 from, Vec3 to, int rgb, int pixels) {
        return BloodEffects.paint(level, from, to, rgb, pixels);
    }

    /**
     * 1.2.0: sparks struck off metal at {@code at}, flying towards {@code towards} (a direction;
     * null = up), with the metal clank. Respects the player's Armor settings. Client side.
     */
    public static void spawnSparks(Level level, Vec3 at, Vec3 towards) {
        BloodEffects.sparks(level, at, towards);
    }

    /**
     * 1.2.0: blood landing on a mob's body at {@code at} (world position on or near it),
     * travelling along {@code direction}, in colour {@code rgb}: it stays on the body like a
     * drop thrown onto it ("Blood on mobs" must be on). Client side.
     */
    public static void stainBody(LivingEntity entity, Vec3 at, Vec3 direction, int rgb) {
        BloodEffects.stainBody(entity, at, direction, rgb);
    }

    /**
     * 1.2.0: a pool of the mob's blood spreading on the ground under it, as under a body that
     * has just died ("Pool under the body" must be on). Client side.
     */
    public static void spawnPool(LivingEntity entity) {
        BloodEffects.pool(entity);
    }

    /** Removes all blood from blocks, the saved blood of this world too (what {@code /simpleblood clear} does). Any thread. */
    public static void clearSurfaceBlood() {
        Guard.run(Guard.Part.API, "clearSurfaceBlood", BloodSurfaces::clear);
    }

    /** How many block faces currently hold blood. */
    public static int surfaceBloodCount() {
        return BloodSurfaces.tileCount();
    }

    /**
     * 1.3.0: an explosion went off at {@code centre} with power {@code radius} (TNT is 4, a
     * creeper 3), for a blast of your own that the client never hears about from the server.
     * Mobs it hurts in the next few ticks throw their blood away from it (harder the nearer
     * they stood) and get blood on the side that faced it, and a creeper lit or about to blow
     * right at {@code centre} that is gone from the level within a few ticks (the server
     * removed it: it blew up) bursts in its own blood.
     *
     * <p>Not needed for vanilla-style explosions ({@code Level.explode} on the server, which
     * sends the explode packet): Simple Blood sees those itself. Call it on the client before
     * the hurt mobs' health drops arrive, or in the same tick. Does nothing on a server level
     * or when Simple Blood is switched off. Any thread (the work is done on the render thread).
     */
    public static void spawnExplosion(Level level, Vec3 centre, float radius) {
        BloodEffects.explosion(level, centre, radius);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // ARMOUR AND WEAPONS (1.2.0)
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * An item that is hard metal: armour of it takes blows (sparks, shards in {@code flakeRgb},
     * a clank, less blood), and a weapon of it strikes sparks off hard armour. Simple Blood
     * guesses from item ids ("iron", "steel", "plate"...); this overrides the guess.
     */
    public static void registerHardItem(String itemId, int flakeRgb) {
        BloodWeapons.hard(itemId, flakeRgb);
    }

    /** An item that is soft (cloth, leather, wood), whatever its id sounds like. */
    public static void registerSoftItem(String itemId) {
        BloodWeapons.soft(itemId);
    }

    /** Back to Simple Blood's own guess for this item. */
    public static void unregisterItem(String itemId) {
        ItemRules.forgetHardness(itemId);
    }

    /** Internal: a registered item's shard colour, -1 if registered soft, null if not registered. */
    public static Integer itemHardness(String itemId) {
        return ItemRules.hardness(itemId);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // RAGDOLLS (1.2.0)
    // ═══════════════════════════════════════════════════════════════════════

    /** See {@link com.simpleblood.api.structure.RagdollSource}. */
    @FunctionalInterface
    public interface RagdollSource extends com.simpleblood.api.structure.RagdollSource {}

    /** Registers (or replaces) a ragdoll source under a name of your choice, e.g. your mod id. */
    public static void registerRagdollSource(String name, RagdollSource source) {
        RagdollSources.put(name, source);
    }

    public static void unregisterRagdollSource(String name) {
        RagdollSources.remove(name);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // MOVING BLOCK STRUCTURES (1.3.0)
    // ═══════════════════════════════════════════════════════════════════════

    /** See {@link com.simpleblood.api.structure.MovingStructures}. */
    public interface MovingStructures extends com.simpleblood.api.structure.MovingStructures {

        /** See {@link com.simpleblood.api.structure.StructurePose}. */
        interface Pose extends com.simpleblood.api.structure.StructurePose {}

        @Override
        java.util.List<? extends Pose> crossing(ClientLevel level, Vec3 from, Vec3 to);

        @Override
        Pose drawn(ClientLevel level, net.minecraft.core.BlockPos plot, float partialTick);

        @Override
        Pose logical(ClientLevel level, net.minecraft.core.BlockPos plot);
    }

    /**
     * 1.3.0: registers (or replaces) a source of moving block structures under a name of your
     * choice, e.g. your mod id. See {@link MovingStructures}. Client side.
     */
    public static void registerMovingStructures(String name, MovingStructures source) {
        if (name == null || source == null) return;
        com.simpleblood.surface.MovingBodies.register(name, source);
        SimpleBlood.LOGGER.info("Registered moving block structures: {}", name);
    }

    /** 1.3.0: removes the source registered under {@code name}. */
    public static void unregisterMovingStructures(String name) {
        if (name != null) com.simpleblood.surface.MovingBodies.unregister(name);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // RESOLVED PER-MOB VALUES (1.2.0)
    // ═══════════════════════════════════════════════════════════════════════

    /** Whether this mob's body is metal (sparks and a clank when struck by metal). */
    public static boolean hasMetalBody(LivingEntity entity) {
        return SimpleBlood.hasMetalBody(entity);
    }

    /** Whether blood may stay on this mob's body. */
    public static boolean takesBloodOnBody(LivingEntity entity) {
        return MobRules.find(entity, Rule.ON_BODY, true);
    }

    /** Whether a pool spreads under this mob's body when it dies. */
    public static boolean leavesPool(LivingEntity entity) {
        return MobRules.find(entity, Rule.POOL, true);
    }

    /** Whether giblets may fly off this mob. */
    public static boolean throwsGiblets(LivingEntity entity) {
        return MobRules.find(entity, Rule.GIBLETS, true);
    }

    /** The giblet colour another mod gave this mob ({@code 0xRRGGBB}), or null to work it out. */
    public static Integer gibletColour(LivingEntity entity) {
        return MobRules.find(entity, Rule.GIBLET_COLOR);
    }

    // ═══════════════════════════════════════════════════════════════════════
    // SETTINGS
    // ═══════════════════════════════════════════════════════════════════════

    /**
     * Per-entity blood settings. Every option is nullable: leave it unset to inherit
     * the config/default value. Build with the fluent {@code setX(...)} methods.
     */
    public static final class BloodSettings extends RuleSet {
        private Integer colorRGB = null;
        private Function<LivingEntity, Integer> colorProvider = null;

        public BloodSettings() {
            answer(Rule.BLEEDS, true);
            answer(Rule.DRIPS, true);
            answer(Rule.STAINS, true);
        }

        private void colorChanged() {
            Function<LivingEntity, Integer> provider = colorProvider;
            Integer fixed = colorRGB;
            if (provider == null) {
                answer(Rule.COLOR, fixed == null ? null : MobColor.always(fixed & 0xFFFFFF));
                return;
            }
            answer(Rule.COLOR, new MobColor(provider, entity -> {
                Integer dynamic = provider.apply(entity);
                return dynamic != null ? dynamic : fixed;
            }));
        }

        /**
         * 1.2.0: a body of metal. Metal weapons and arrows strike sparks off it, with a clank.
         * Default: on for {@link BloodKind#METAL} mobs (iron golems), off for the rest.
         */
        public BloodSettings setMetalBody(boolean metal) {
            answer(Rule.METAL_BODY, metal);
            return this;
        }

        /**
         * 1.2.0: whether blood stays on this mob's body ("Blood on mobs": its own wounds, and
         * blood thrown onto it). Turn it off for mobs whose model it would look wrong on.
         * Default: on (when the player has Blood on mobs on).
         */
        public BloodSettings setBloodOnBody(boolean onBody) {
            answer(Rule.ON_BODY, onBody);
            return this;
        }

        /** 1.2.0: whether a pool spreads under the body when it dies. Default: on for mobs that stain. */
        public BloodSettings setLeavesPool(boolean pool) {
            answer(Rule.POOL, pool);
            return this;
        }

        /** 1.2.0: whether chunks of meat fly off it (when the player has giblets on). Default: on for {@code LIQUID} blood. */
        public BloodSettings setGiblets(boolean giblets) {
            answer(Rule.GIBLETS, giblets);
            return this;
        }

        public Boolean getMetalBody() { return own(Rule.METAL_BODY); }
        public Boolean getBloodOnBody() { return own(Rule.ON_BODY); }
        public Boolean getLeavesPool() { return own(Rule.POOL); }
        public Boolean getGiblets() { return own(Rule.GIBLETS); }

        /**
         * 1.3.0: the colour of the chunks that fly off it, as {@code 0xRRGGBB}. Default: worked
         * out (raw meat for red blood, otherwise the colour of the mob's own texture). A
         * player's own pick for the mob still wins.
         */
        public BloodSettings setGibletColor(int rgb) {
            answer(Rule.GIBLET_COLOR, rgb & 0xFFFFFF);
            return this;
        }

        public Integer getGibletColor() { return own(Rule.GIBLET_COLOR); }

        // ── Colour ────────────────────────────────────────────────────────
        /** Static blood colour as {@code 0xRRGGBB}. */
        public BloodSettings setColor(int rgb) {
            this.colorRGB = rgb;
            colorChanged();
            return this;
        }

        /** Static blood colour from separate 0–255 components. */
        public BloodSettings setColor(int red, int green, int blue) {
            this.colorRGB = (red << 16) | (green << 8) | blue;
            colorChanged();
            return this;
        }

        /**
         * Dynamic blood colour, resolved per entity instance at spawn time
         * ({@code 0xRRGGBB}). Takes priority over {@link #setColor(int)}. Return
         * {@code null} from the function to fall back to the static colour/config.
         */
        public BloodSettings setColorProvider(Function<LivingEntity, Integer> provider) {
            this.colorProvider = provider;
            colorChanged();
            return this;
        }

        // ── Core behaviour ────────────────────────────────────────────────
        /** Whether this entity bleeds at all. */
        public BloodSettings setCanBleed(boolean canBleed) {
            answer(Rule.BLEEDS, canBleed);
            return this;
        }

        /** Whether this entity drips blood while wounded (false for constructs/undead). */
        public BloodSettings setCanDripAtLowHealth(boolean canDrip) {
            answer(Rule.DRIPS, canDrip);
            return this;
        }

        /** Whether particles leave stains on the ground and fog clouds in water. */
        /**
         * Whether the entity's blood sticks to blocks (puddles, runs down walls, stains on
         * plants and dripstone) and clouds up in water. {@code false} keeps it as flying
         * drops that fade where they land.
         */
        public BloodSettings setTransformToStains(boolean transform) {
            answer(Rule.STAINS, transform);
            return this;
        }

        // ── Water / environment ───────────────────────────────────────────
        /**
         * Force whether particles turn into fog clouds underwater. If unset this is
         * derived from {@code transformToStains} and {@code canDripAtLowHealth}.
         */
        public BloodSettings setCreatesFogUnderwater(boolean createsFog) {
            answer(Rule.CLOUDS_WATER, createsFog);
            return this;
        }

        /**
         * Whether this entity's particles should vanish on contact with water (like a
         * snow golem's snow melting) instead of drifting/staining.
         */
        public BloodSettings setParticlesDespawnInWater(boolean despawn) {
            answer(Rule.GONE_IN_WATER, despawn);
            return this;
        }

        /**
         * Whether this entity still bleeds from suffocation / drowning / drying out.
         * Simple Blood suppresses those by default (fish out of water, a mob buried in
         * sand, ...); set {@code true} to opt this entity back in.
         */
        public BloodSettings setBleedWhenAsphyxiating(boolean bleed) {
            answer(Rule.BLEEDS_WITHOUT_AIR, bleed);
            return this;
        }

        // ── Intensity / size / sound ──────────────────────────────────────
        /** Scale this entity's particle size (1.0 = default). */
        public BloodSettings setParticleSizeMultiplier(float multiplier) {
            answer(Rule.DROP_SIZE, multiplier);
            return this;
        }

        /** Scale the number of particles in hit and death bursts (1.0 = default). */
        public BloodSettings setBurstIntensityMultiplier(float multiplier) {
            answer(Rule.HIT_AMOUNT, multiplier);
            return this;
        }

        /** Scale the number of low-health drip particles (1.0 = default). */
        public BloodSettings setDripIntensityMultiplier(float multiplier) {
            answer(Rule.DRIP_AMOUNT, multiplier);
            return this;
        }

        /**
         * 1.3.0: how hard this mob's hit and death drops are thrown, on top of the player's
         * Drops > Speed setting (1.0 = default, 2.0 twice as fast, 0.5 half as fast). A big
         * beast can fling its blood far, a small one barely. Clamped to 0..10.
         */
        public BloodSettings setThrowSpeedMultiplier(float multiplier) {
            answer(Rule.THROW_SPEED, multiplier);
            return this;
        }

        /**
         * 1.3.0: how high this mob's hit and death drops are thrown, on top of the player's
         * Drops > Upward setting (1.0 = default; only the rising part of a throw is scaled, as
         * with the setting). Clamped to 0..10.
         */
        public BloodSettings setThrowUpMultiplier(float multiplier) {
            answer(Rule.THROW_UP, multiplier);
            return this;
        }

        /** Use a custom sound for this entity's blood instead of the default drip. */
        public BloodSettings setBloodSound(SoundEvent sound) {
            answer(Rule.SOUND, sound);
            return this;
        }

        /** Enable/disable blood sounds specifically for this entity. */
        public BloodSettings setSoundEnabled(boolean enabled) {
            answer(Rule.SOUND_ON, enabled);
            return this;
        }

        // ── Advanced ──────────────────────────────────────────────────────
        /**
         * Full control over whether a given hit bleeds. Receives the entity and the
         * {@link DamageSource}; return {@code true} to bleed. When set, this overrides
         * the default asphyxiation/damage-type suppression for this entity.
         */
        public BloodSettings setBleedPredicate(BiPredicate<LivingEntity, DamageSource> predicate) {
            answer(Rule.BLEEDS_FROM, predicate);
            return this;
        }

        // ── Getters ───────────────────────────────────────────────────────
        /** @return the static colour as a {@link Color}, or {@code null} if unset. */
        public Color getColor() {
            return colorRGB == null ? null : new Color(colorRGB);
        }

        /**
         * Resolve the effective colour for a specific entity: the dynamic provider if
         * present (and non-null), otherwise the static colour. {@code null} = unset.
         */
        public Integer resolveColorRGB(LivingEntity entity) {
            MobColor color = own(Rule.COLOR);
            Integer rgb = color == null ? null : color.of(entity);
            if (rgb != null) return rgb;
            return colorRGB;
        }

        public Integer getColorRGB() { return colorRGB; }
        public Function<LivingEntity, Integer> getColorProvider() { return colorProvider; }
        public Boolean getCanBleed() { return own(Rule.BLEEDS); }
        public Boolean getCanDripAtLowHealth() { return own(Rule.DRIPS); }
        public Boolean getTransformToStains() { return own(Rule.STAINS); }

        /**
         * What comes out: liquid blood, solid debris, glowing embers or snow powder. Decides
         * puddles (liquid and powder only), water fog (liquid), sweeps and craters (liquid),
         * fizzling in water (embers). Unset: the config's per-mob kind, else liquid.
         */
        public BloodSettings setBloodKind(BloodKind kind) {
            answer(Rule.KIND, kind);
            return this;
        }

        /**
         * Whether this entity's feet pick up fresh blood and leave a trail of prints. Unset:
         * yes, whenever the "Footprints" setting is on. Set {@code false} for things that
         * hover, roll or have no feet to speak of.
         */
        public BloodSettings setLeavesFootprints(boolean leaves) {
            answer(Rule.FOOTPRINTS, leaves);
            return this;
        }

        /**
         * 1.0.2: whether the blood glows in the dark: drops, clouds in water and fresh puddles
         * are drawn at full brightness, and puddles lose the glow as they dry. Default: no
         * (the glow squid's does).
         */
        public BloodSettings setGlows(boolean glows) {
            answer(Rule.GLOWS, glows);
            return this;
        }

        public BloodKind getBloodKind() { return own(Rule.KIND); }
        public Boolean getGlows() { return own(Rule.GLOWS); }
        public Boolean getLeavesFootprints() { return own(Rule.FOOTPRINTS); }
        public Boolean getCreatesFogUnderwater() { return own(Rule.CLOUDS_WATER); }
        public Boolean getParticlesDespawnInWater() { return own(Rule.GONE_IN_WATER); }
        public Boolean getBleedWhenAsphyxiating() { return own(Rule.BLEEDS_WITHOUT_AIR); }
        public Float getParticleSizeMultiplier() { return own(Rule.DROP_SIZE); }
        public Float getBurstIntensityMultiplier() { return own(Rule.HIT_AMOUNT); }
        public Float getDripIntensityMultiplier() { return own(Rule.DRIP_AMOUNT); }
        /** 1.3.0: see {@link #setThrowSpeedMultiplier}; null when unset. */
        public Float getThrowSpeedMultiplier() { return own(Rule.THROW_SPEED); }
        /** 1.3.0: see {@link #setThrowUpMultiplier}; null when unset. */
        public Float getThrowUpMultiplier() { return own(Rule.THROW_UP); }
        public SoundEvent getBloodSound() { return own(Rule.SOUND); }
        public Boolean getSoundEnabled() { return own(Rule.SOUND_ON); }
        public BiPredicate<LivingEntity, DamageSource> getBleedPredicate() { return own(Rule.BLEEDS_FROM); }
    }
}
