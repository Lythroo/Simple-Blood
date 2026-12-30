package com.simpleblood;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class SimpleBloodConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = getConfigPath();

    public GeneralSettings general = new GeneralSettings();
    public PlayerSettings player = new PlayerSettings();
    public ParticleSettings particles = new ParticleSettings();
    public SurfaceSettings surfaces = new SurfaceSettings();
    public HitBurstSettings hitBurst = new HitBurstSettings();
    public DeathBurstSettings deathBurst = new DeathBurstSettings();
    public LowHealthSettings lowHealth = new LowHealthSettings();
    public CoughSettings cough = new CoughSettings();
    public AudioSettings audio = new AudioSettings();
    public UnderwaterSettings underwater = new UnderwaterSettings();
    public KindSettings kinds = new KindSettings();
    public PhysicsModSettings physicsMod = new PhysicsModSettings();
    public GoreSettings gore = new GoreSettings();
    public CombatSettings combat = new CombatSettings();
    public MobCoatSettings mobCoat = new MobCoatSettings();
    public ScreenBloodSettings screenBlood = new ScreenBloodSettings();
    public DirectionalSettings directional = new DirectionalSettings();
    public VanillaEntities vanillaEntities = new VanillaEntities();
    public ModdedEntities moddedEntities = new ModdedEntities();

    private static Path getConfigPath() {
        try {
            //? if fabric {
            Path configDir = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();
            //?} elif 1.20.1 {
            /*Path configDir = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();
            *///?} else {
            /*Path configDir = net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();
            *///?}
            Path path = configDir.resolve("simpleblood.json");
            Path legacy = configDir.resolve("bloodmod.json");
            if (!Files.exists(path) && Files.exists(legacy)) {
                try {
                    Files.move(legacy, path);
                    SimpleBlood.LOGGER.info("Moved config {} to {}", legacy.getFileName(), path.getFileName());
                } catch (Exception e) {
                    SimpleBlood.LOGGER.warn("Could not move the old config {}; starting from defaults", legacy, e);
                }
            }
            return path;
        } catch (Exception e) {
            SimpleBlood.LOGGER.error("Failed to get config path", e);
            return null;
        }
    }

    public static void save(SimpleBloodConfig config) {
        if (CONFIG_PATH == null) {
            SimpleBlood.LOGGER.error("Config path is null, cannot save");
            return;
        }

        try {
            String json = GSON.toJson(config);
            java.nio.file.Path tmp = CONFIG_PATH.resolveSibling(CONFIG_PATH.getFileName() + ".tmp");
            Files.writeString(tmp, json);
            try {
                Files.move(tmp, CONFIG_PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, CONFIG_PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            SimpleBlood.LOGGER.info("Config saved to {}", CONFIG_PATH);
        } catch (IOException e) {
            SimpleBlood.LOGGER.error("Failed to save config", e);
        }
    }

    public static void saveOnDisk(java.util.function.Consumer<SimpleBloodConfig> change) {
        SimpleBloodConfig onDisk = load();
        change.accept(onDisk);
        save(onDisk);
    }

    public static SimpleBloodConfig load() {
        if (CONFIG_PATH == null || !Files.exists(CONFIG_PATH)) {
            SimpleBlood.LOGGER.info("Config file not found, using defaults");
            return defaults();
        }

        try {
            String json = Files.readString(CONFIG_PATH);
            SimpleBloodConfig config = GSON.fromJson(json, SimpleBloodConfig.class);
            if (config == null) throw new IllegalStateException("empty config file");
            config.fillGaps();
            config.vanillaEntities.ensureDefaults();
            SimpleBlood.LOGGER.info("Config loaded from {}", CONFIG_PATH);
            return config;
        } catch (Exception e) {
            java.nio.file.Path broken = CONFIG_PATH.resolveSibling(CONFIG_PATH.getFileName() + ".broken");
            try {
                Files.copy(CONFIG_PATH, broken, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                SimpleBlood.LOGGER.error("Failed to load config, using defaults; the unreadable file was kept as {}", broken, e);
            } catch (IOException copyFailed) {
                SimpleBlood.LOGGER.error("Failed to load config, using defaults", e);
            }
            return defaults();
        }
    }

    public static SimpleBloodConfig defaults() {
        SimpleBloodConfig config = new SimpleBloodConfig();
        config.vanillaEntities.initializeDefaults();
        return config;
    }

    public void fillGaps() {
        if (general == null) general = new GeneralSettings();
        if (player == null) player = new PlayerSettings();
        if (particles == null) particles = new ParticleSettings();
        if (surfaces == null) surfaces = new SurfaceSettings();
        if (hitBurst == null) hitBurst = new HitBurstSettings();
        if (deathBurst == null) deathBurst = new DeathBurstSettings();
        if (lowHealth == null) lowHealth = new LowHealthSettings();
        if (cough == null) cough = new CoughSettings();
        if (audio == null) audio = new AudioSettings();
        if (!audio.landingSounds) {
            audio.landingVolume = 0;
            audio.pieceVolume = 0;
            audio.ledgeDripVolume = 0;
            audio.waterVolume = 0;
            audio.landingSounds = true;
        }
        if (!audio.footstepSounds) {
            audio.footstepVolume = 0;
            audio.footstepSounds = true;
        }
        if (underwater == null) underwater = new UnderwaterSettings();
        if (kinds == null) kinds = new KindSettings();
        if (physicsMod == null) physicsMod = new PhysicsModSettings();
        if (gore == null) gore = new GoreSettings();
        if (combat == null) combat = new CombatSettings();
        if (mobCoat == null) mobCoat = new MobCoatSettings();
        if (screenBlood == null) screenBlood = new ScreenBloodSettings();
        if (directional == null) directional = new DirectionalSettings();
        if (vanillaEntities == null) vanillaEntities = new VanillaEntities();
        if (moddedEntities == null) moddedEntities = new ModdedEntities();
        if (vanillaEntities.entities == null) vanillaEntities.entities = new HashMap<>();
        if (moddedEntities.customEntities == null) moddedEntities.customEntities = new HashMap<>();
    }

    public boolean globalEnabled() { return general.modEnabled; }
    public float masterAmount() { return Math.max(0f, general.bloodAmount / 100.0f); }
    public int particleBudget() { return Math.max(50, general.particleBudget); }
    public float surfaceAmount() { return (surfaces.amount / 100.0f) * masterAmount(); }
    public boolean playerBleed() { return player.playerBleed; }
    public int clientPlayerBloodColor() { return player.clientPlayerBloodColor; }
    public int otherPlayersBloodColor() { return player.otherPlayersBloodColor; }

    public boolean hitBurstEnabled() { return particles.hitBurst; }
    public boolean deathBurstEnabled() { return particles.deathBurst; }
    public boolean lowHealthEnabled() { return particles.lowHealthDrip; }

    public float particleSizeMultiplier() { return particles.getParticleSizeMultiplier() * chunkyDropScale(); }
    public float pieceSizeMultiplier() { return particles.particleSize / (float) ParticleSettings.DEFAULT_SIZE; }
    public float chunkyDropScale() { return surfaces.enabled && surfaces.resolution == 8 ? 1.75f : 1f; }
    public float chunkyStreakScale() { return surfaces.enabled && surfaces.resolution == 8 ? 1.3f : 1f; }
    public float particleLifetimeMultiplier() { return particles.getParticleLifetimeMultiplier(); }
    public float particleGravityMultiplier() { return particles.getParticleGravityMultiplier(); }
    public float particleDragMultiplier() { return particles.getParticleDragMultiplier(); }
    public float throwSpeedMultiplier() { return particles.throwSpeed / 100.0f; }
    public float throwUpMultiplier() { return particles.throwUp / 100.0f; }
    public float referenceDropSize() { return 0.12f * ParticleSettings.DEFAULT_SIZE / 100.0f * chunkyDropScale(); }

    public float burstIntensityMultiplier() { return hitBurst.getBurstIntensityMultiplier() * masterAmount(); }
    public float burstDurationMultiplier() { return hitBurst.getBurstDurationMultiplier(); }
    public float burstSpreadMultiplier() { return hitBurst.getBurstSpreadMultiplier(); }
    public long damageCooldownMs() { return hitBurst.getDamageCooldownMs(); }

    public float deathIntensityMultiplier() { return deathBurst.getDeathIntensityMultiplier() * masterAmount(); }
    public float deathSpreadMultiplier() { return deathBurst.getDeathSpreadMultiplier(); }

    public float lowHealthThreshold() { return lowHealth.getThresholdAsFloat(); }
    public float dripFrequencyMultiplier() { return lowHealth.getDripFrequencyMultiplier(); }
    public float dripIntensityMultiplier() { return lowHealth.getDripIntensityMultiplier() * masterAmount(); }
    public long dripWindowMs() { return lowHealth.getDripWindowMs(); }

    public boolean soundEnabled() { return audio.soundEnabled; }
    public float soundVolumeMultiplier() { return audio.getSoundVolumeMultiplier(); }
    public float soundPitchMultiplier() { return audio.getSoundPitchMultiplier(); }

    public boolean underwaterFogEnabled() { return underwater.transformToFog; }

    public boolean directionalEnabled() { return directional.enabled; }
    public float directionalShare() { return directional.share / 100.0f; }
    public boolean weaponFlavourEnabled() { return directional.weaponFlavour; }
    public boolean entrySpatterEnabled() { return directional.entrySpatter; }
    public float fogLifetimeMultiplier() { return underwater.getFogLifetimeMultiplier(); }
    public float fogOpacityMultiplier() { return underwater.getFogOpacityMultiplier(); }
    public float fogSizeMultiplier() { return underwater.getFogSizeMultiplier(); }

    public boolean bloodStainsEnabled() { return surfaces.enabled; }

    public boolean doesEntityBleed(String entityType) {
        return vanillaEntities.doesEntityBleed(entityType);
    }

    public boolean shouldEntityDripAtLowHealth(String entityType) {
        return vanillaEntities.shouldEntityDripAtLowHealth(entityType);
    }

    public static class GeneralSettings {
        public boolean modEnabled = true;
        public int bloodAmount = 100;
        public int particleBudget = 1500;
        public boolean menuButton = true;
        public boolean menuAnimations = true;
        public boolean sliderSounds = true;
        public boolean livePreviews = true;
        public boolean physicsModRagdolls = true;
        public java.util.List<String> noBleedDamageTypes = new java.util.ArrayList<>();
        public java.util.List<String> bleedDamageTypes = new java.util.ArrayList<>();
    }

    public static class PlayerSettings {
        public boolean playerBleed = true;
        public int clientPlayerBloodColor = 0x660303;
        public int otherPlayersBloodColor = 0x660303;
        public boolean colourFromSkins = true;
        public int skinColourAdopted = -1;
        public String clientPlayerBloodKind = "liquid";
        public boolean clientPlayerBloodGlows = false;
        public String skinKindAdopted = "";

        public BloodColor.Color getClientPlayerColor() {
            float r = ((clientPlayerBloodColor >> 16) & 0xFF) / 255.0f;
            float g = ((clientPlayerBloodColor >> 8) & 0xFF) / 255.0f;
            float b = (clientPlayerBloodColor & 0xFF) / 255.0f;
            return new BloodColor.Color(r, g, b);
        }

        public BloodColor.Color getOtherPlayersColor() {
            float r = ((otherPlayersBloodColor >> 16) & 0xFF) / 255.0f;
            float g = ((otherPlayersBloodColor >> 8) & 0xFF) / 255.0f;
            float b = (otherPlayersBloodColor & 0xFF) / 255.0f;
            return new BloodColor.Color(r, g, b);
        }
    }

    public static class ParticleSettings {
        public boolean hitBurst = true;
        public boolean deathBurst = true;
        public boolean lowHealthDrip = true;
        public static final int DEFAULT_SIZE = 210;
        public int particleSize = DEFAULT_SIZE;
        public int particleLifetime = 100;
        public int particleGravity = 100;
        public int particleDrag = 100;
        public int throwSpeed = 100;
        public int throwUp = 100;

        public float getParticleSizeMultiplier() {
            return particleSize / 100.0f;
        }

        public float getParticleLifetimeMultiplier() {
            return particleLifetime / 100.0f;
        }

        public float getParticleGravityMultiplier() {
            return particleGravity / 100.0f;
        }

        public float getParticleDragMultiplier() {
            return particleDrag / 100.0f;
        }
    }

    public static class SurfaceSettings {
        public boolean enabled = true;
        public int resolution = 16;
        public String highlightMode = "block";
        public int amount = 100;
        public int opacity = 92;
        public static final int LIFETIME_MAX_SECONDS = 600;
        public static final int LIFETIME_FOREVER = LIFETIME_MAX_SECONDS + 5;
        public int lifetimeSeconds = 60;
        public boolean foreverFresh = false;
        public int maxTiles = 2048;
        public int renderDistance = 48;
        public boolean rainWashes = true;
        public boolean heatDries = true;
        public boolean wallsAndCeilings = true;
        public boolean detailedShapes = true;
        public boolean skipSwayingBlocks = true;
        public boolean footprints = true;
        public int footprintSteps = 6;
        public boolean mixing = true;
        public int marbling = 60;
        public boolean wading = true;
        public int wadeSplash = 100;
        public boolean wakes = true;
        public int trample = 100;
        public boolean viewBobSteps = true;
        public boolean corpsePools = true;

        public boolean lastsForever() {
            return lifetimeSeconds >= LIFETIME_FOREVER;
        }

        public int dryingSeconds() {
            return Math.min(lifetimeSeconds, LIFETIME_MAX_SECONDS);
        }
    }

    public static class HitBurstSettings {
        public int burstIntensity = 100;
        public int burstDuration = 100;
        public int burstSpread = 100;
        public int damageCooldown = 100;

        public float getBurstIntensityMultiplier() {
            return burstIntensity / 100.0f;
        }

        public float getBurstDurationMultiplier() {
            return burstDuration / 100.0f;
        }

        public float getBurstSpreadMultiplier() {
            return burstSpread / 100.0f;
        }

        public long getDamageCooldownMs() {
            return damageCooldown;
        }
    }

    public static class DeathBurstSettings {
        public int deathIntensity = 100;
        public int deathSpread = 100;

        public float getDeathIntensityMultiplier() {
            return deathIntensity / 100.0f;
        }

        public float getDeathSpreadMultiplier() {
            return deathSpread / 100.0f;
        }
    }

    public static class LowHealthSettings {
        public int threshold = 50;
        public int dripFrequency = 100;
        public int dripIntensity = 100;
        public int dripDurationSeconds = 15;

        public long getDripWindowMs() {
            return dripDurationSeconds * 1000L;
        }

        public float getThresholdAsFloat() {
            return threshold / 100.0f;
        }

        public float getDripFrequencyMultiplier() {
            return dripFrequency / 100.0f;
        }

        public float getDripIntensityMultiplier() {
            return dripIntensity / 100.0f;
        }
    }

    public static class CoughSettings {
        public boolean enabled = false;
        public int threshold = 30;
        public int frequency = 100;
        public int amount = 100;
        public int fitLength = 2;
        public boolean otherPlayers = true;
    }

    public static class AudioSettings {
        public boolean soundEnabled = true;
        public int soundVolume = 100;
        public int soundPitch = 100;
        public boolean landingSounds = true;
        public boolean footstepSounds = true;
        public int hitVolume = 100;
        public int landingVolume = 100;
        public int ledgeDripVolume = 100;
        public int woundDripVolume = 100;
        public int slapVolume = 100;
        public int waterVolume = 100;
        public int heatVolume = 100;
        public int pieceVolume = 100;
        public int footstepVolume = 100;
        public int armorVolume = 100;
        public int tearVolume = 100;
        public int coughVolume = 100;
        public java.util.List<String> muted = new java.util.ArrayList<>();

        public boolean muted(String sound) {
            return muted != null && muted.contains(sound);
        }

        public float getSoundVolumeMultiplier() {
            return soundVolume / 100.0f;
        }

        public float getSoundPitchMultiplier() {
            return soundPitch / 100.0f;
        }
    }

    public static class DirectionalSettings {
        public boolean enabled = true;
        public int share = 65;
        public boolean weaponFlavour = true;
        public String swordWound = "blade", axeWound = "axe", maceWound = "mace", arrowWound = "arrow", fistWound = "other";
        public String spearWound = "spear";
        public java.util.Map<String, String> itemWounds = new java.util.HashMap<>();
        public boolean entrySpatter = true;
    }

    public static class UnderwaterSettings {
        public boolean transformToFog = true;
        public int fogLifetime = 100;
        public int fogOpacity = 100;
        public int fogSize = 100;
        public int shaderCloudOpacity = 100;

        public float getFogLifetimeMultiplier() {
            return fogLifetime / 100.0f;
        }

        public float getFogOpacityMultiplier() {
            return fogOpacity / 100.0f;
        }

        public float getFogSizeMultiplier() {
            return fogSize / 100.0f;
        }
    }

    public static class KindSettings {
        public int boneAmount = 100;
        public int boneDustOpacity = 100;
        public int metalAmount = 100;
        public boolean metalGlint = true;
        public int woodAmount = 100;
        public int resinShare = 35;
        public int emberAmount = 100;
        public boolean emberSmoke = true;
        public int sparkAmount = 100;
        public int windAmount = 100;
        public int windOpacity = 100;
        public int pieceLifetime = 100;
        public boolean glow = true;
        public int glowCloudOpacity = 100;

        public float amount(BloodKind kind) {
            int pct = switch (kind) {
                case BONE, DEBRIS -> boneAmount;
                case METAL -> metalAmount;
                case WOOD -> woodAmount;
                case EMBER -> emberAmount;
                case SPIRIT -> sparkAmount;
                case WIND -> windAmount;
                default -> 100;
            };
            return Math.max(0, pct) / 100.0f;
        }

        public float pieceLifetimeMultiplier() {
            return Math.max(10, pieceLifetime) / 100.0f;
        }
    }

    public static class MobCoatSettings {
        public boolean enabled = false;
        public boolean players = true;
        public int amount = 100;
        public int lifetimeSeconds = 45;
        public boolean runs = true;
        public boolean drips = true;
    }

    public static class ScreenBloodSettings {
        public boolean enabled = false;
        public boolean closeHits = true;
        public int amount = 100;
        public int opacity = 80;
        public int lifetimeSeconds = 6;
    }

    public static class GoreSettings {
        public boolean giblets = false;
        public int gibletAmount = 100;
        public boolean gibletTrails = true;
    }

    public static class CombatSettings {
        public boolean armorSparks = true;
        public boolean armorShards = true;
        public boolean armorClank = true;
        public int armorBleed = 50;
    }

    public static class PhysicsModSettings {
        public int bleedSeconds = 8;
        public int drips = 100;
        public int splashes = 100;
        public int spurts = 100;
        public int bloodSupply = 100;
        public boolean stains = true;
        public int stainSize = 100;
        public int wholeRagdollStains = 35;
        public boolean smears = true;
        public int smearAmount = 100;
        public boolean pieces = true;
    }

    public static class VanillaEntities {
        public Map<String, EntitySettings> entities = new HashMap<>();

        public static final int CURRENT_VERSION = 5;
        public int version = 0;

        public void initializeDefaults() {
            version = CURRENT_VERSION;
            BloodKind L = BloodKind.LIQUID, D = BloodKind.DEBRIS, E = BloodKind.EMBER, P = BloodKind.POWDER,
                    B = BloodKind.BONE, M = BloodKind.METAL, W = BloodKind.WOOD, S = BloodKind.SPIRIT,
                    G = BloodKind.WIND;

            int RED         = 0x7A0F0F;
            int DARK_RED    = 0x4A1414;
            int PIG_RED     = 0x8A1A1A;
            int BONE        = 0xC9C2A8;
            int SOOT_BONE   = 0x3D3A3A;
            int DRIED_DUST  = 0xA08C6E;
            int NIGHT_BLUE  = 0x2A3660;
            int SCULK       = 0x0F4B58;
            int DRAGON      = 0x7A22A6;
            int END_PURPLE  = 0x5E1C82;
            int SHULKER     = 0x8A3AA0;
            int WITHER      = 0x1E1626;
            int FLAME       = 0xF5A623;
            int LAVA        = 0xD3540A;
            int SULFUR      = 0xD8D98A;
            int GHAST       = 0xC9C9D9;
            int HAPPY_PINK  = 0xF2BFD9;
            int STRIDER     = 0xC93A1A;
            int IRON        = 0xC9C7C1;
            int COPPER      = 0xB87333;
            int SNOW        = 0xEDF4FA;
            int SLIME       = 0x7FCF4E;
            int CREEPER     = 0x2F6B1E;
            int HEMOLYMPH   = 0x3B7A2A;
            int BUG_GRAY    = 0x8F8F80;
            int RESIN       = 0xD98B34;
            int GUST        = 0xC8ECF2;
            int ALLAY       = 0x2CBFF0;
            int SPIRIT      = 0x9FB6DC;
            int HONEY       = 0xC9961A;
            int INK         = 0x101828;
            int GLOW_INK    = 0x2FAF9E;
            int GUARDIAN    = 0x2E7F86;
            int NAUTILUS    = 0x1E3F7A;

            entities.put("zombie", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("zombie_villager", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("husk", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("drowned", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("zombie_horse", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("zombified_piglin", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("zoglin", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("giant", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("camel_husk", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("zombie_nautilus", new EntitySettings(true, true, true, DARK_RED, L));
            entities.put("phantom", new EntitySettings(true, true, true, NIGHT_BLUE, L));
            entities.put("skeleton", new EntitySettings(true, false, false, BONE, B));
            entities.put("stray", new EntitySettings(true, false, false, BONE, B));
            entities.put("bogged", new EntitySettings(true, false, false, BONE, B));
            entities.put("skeleton_horse", new EntitySettings(true, false, false, BONE, B));
            entities.put("wither_skeleton", new EntitySettings(true, false, false, SOOT_BONE, B));
            entities.put("parched", new EntitySettings(true, false, false, DRIED_DUST, B));

            entities.put("warden", new EntitySettings(true, true, true, SCULK, L));
            entities.put("ender_dragon", new EntitySettings(true, true, true, DRAGON, L));
            entities.put("wither", new EntitySettings(true, false, false, WITHER, B));

            entities.put("blaze", new EntitySettings(true, false, false, FLAME, E));
            entities.put("magma_cube", new EntitySettings(true, false, false, LAVA, E));
            entities.put("sulfur_cube", new EntitySettings(true, false, true, SULFUR, L));
            entities.put("ghast", new EntitySettings(true, true, true, GHAST, L));
            entities.put("happy_ghast", new EntitySettings(true, true, true, HAPPY_PINK, L));
            entities.put("strider", new EntitySettings(true, true, true, STRIDER, L));
            entities.put("hoglin", new EntitySettings(true, true, true, PIG_RED, L));
            entities.put("piglin", new EntitySettings(true, true, true, PIG_RED, L));
            entities.put("piglin_brute", new EntitySettings(true, true, true, PIG_RED, L));

            entities.put("enderman", new EntitySettings(true, true, true, END_PURPLE, L));
            entities.put("endermite", new EntitySettings(true, true, true, END_PURPLE, L));
            entities.put("shulker", new EntitySettings(true, true, true, SHULKER, L));

            entities.put("iron_golem", new EntitySettings(true, false, false, IRON, M));
            entities.put("copper_golem", new EntitySettings(true, false, false, COPPER, M));
            entities.put("snow_golem", new EntitySettings(true, false, true, SNOW, P));
            entities.put("creaking", new EntitySettings(true, false, true, RESIN, W));
            entities.put("creaking_transient", new EntitySettings(true, false, true, RESIN, W));
            entities.put("breeze", new EntitySettings(true, false, false, GUST, G));
            entities.put("allay", new EntitySettings(true, false, false, ALLAY, S));
            entities.put("vex", new EntitySettings(true, false, false, SPIRIT, S));
            entities.put("slime", new EntitySettings(true, false, true, SLIME, L));
            entities.put("creeper", new EntitySettings(true, true, true, CREEPER, L));
            entities.put("silverfish", new EntitySettings(true, true, true, BUG_GRAY, L));

            for (String s : new String[]{"cow", "mooshroom", "chicken", "pig", "sheep", "horse", "donkey", "mule",
                    "llama", "trader_llama", "camel", "rabbit", "killer_bunny", "turtle", "armadillo", "sniffer",
                    "wolf", "cat", "ocelot", "fox", "parrot", "bat", "panda", "polar_bear", "goat",
                    "dolphin", "cod", "salmon", "tropical_fish", "pufferfish", "axolotl", "tadpole", "frog"}) {
                entities.put(s, new EntitySettings(true, true, true, RED, L));
            }

            entities.put("squid", new EntitySettings(true, true, true, INK, L));
            entities.put("glow_squid", new EntitySettings(true, true, true, GLOW_INK, L));
            entities.put("guardian", new EntitySettings(true, true, true, GUARDIAN, L));
            entities.put("elder_guardian", new EntitySettings(true, true, true, GUARDIAN, L));
            entities.put("nautilus", new EntitySettings(true, true, true, NAUTILUS, L));

            entities.put("bee", new EntitySettings(true, true, true, HONEY, L));
            entities.put("spider", new EntitySettings(true, true, true, HEMOLYMPH, L));
            entities.put("cave_spider", new EntitySettings(true, true, true, HEMOLYMPH, L));

            for (String s : new String[]{"villager", "wandering_trader", "witch", "evoker", "vindicator", "pillager",
                    "ravager", "illusioner"}) {
                entities.put(s, new EntitySettings(true, true, true, RED, L));
            }

            entities.get("glow_squid").glows = true;

            entities.put("armor_stand", new EntitySettings(false, false, false, RED));
            entities.put("mannequin", new EntitySettings(false, false, false, RED));
        }

        public void ensureDefaults() {
            if (version < 2) {
                entities.clear();
                initializeDefaults();
                return;
            }
            VanillaEntities defaults = new VanillaEntities();
            defaults.initializeDefaults();

            if (version < 3) {
                refreshIfUntouched(defaults, "sulfur_cube", 0xE0D040);
                refreshIfUntouched(defaults, "allay", 0x9FB6DC);
                refreshIfUntouched(defaults, "iron_golem", 0x8C8C8C);
                version = 3;
            }
            if (version < 4) {
                for (String id : new String[]{"skeleton", "stray", "bogged", "skeleton_horse", "wither_skeleton",
                        "parched", "wither", "iron_golem", "copper_golem", "creaking", "creaking_transient",
                        "breeze", "allay", "vex"}) {
                    EntitySettings current = entities.get(id);
                    if (current != null && current.getKind() == BloodKind.DEBRIS) {
                        EntitySettings fresh = defaults.entities.get(id);
                        current.kind = fresh.kind;
                        current.transformToStains = fresh.transformToStains;
                    }
                }
                version = 4;
            }
            if (version < 5) {
                EntitySettings glowSquid = entities.get("glow_squid");
                if (glowSquid != null) glowSquid.glows = true;
                version = 5;
            }

            for (Map.Entry<String, EntitySettings> entry : defaults.entities.entrySet()) {
                entities.putIfAbsent(entry.getKey(), entry.getValue());
            }
        }

        private void refreshIfUntouched(VanillaEntities defaults, String entityType, int oldColour) {
            EntitySettings current = entities.get(entityType);
            if (current != null && current.bloodColor == oldColour) {
                entities.put(entityType, defaults.entities.get(entityType));
            }
        }

        public EntitySettings getSettings(String entityType) {
            return entities.get(entityType);
        }

        /** Mobs without blood by default, so "off" says nothing about what the player wants. */
        private static final java.util.Set<String> OFF_BY_DEFAULT = java.util.Set.of("armor_stand", "mannequin");

        public boolean switchedOff(String entityType) {
            return !OFF_BY_DEFAULT.contains(entityType) && !doesEntityBleed(entityType);
        }

        public boolean doesEntityBleed(String entityType) {
            EntitySettings settings = entities.get(entityType);
            return settings == null || settings.enabled;
        }

        public boolean shouldEntityDripAtLowHealth(String entityType) {
            EntitySettings settings = entities.get(entityType);
            if (settings == null) return true;
            return settings.enabled && settings.canDripAtLowHealth;
        }

        public static class EntitySettings {
            public boolean enabled = true;
            public boolean canDripAtLowHealth = true;
            public boolean transformToStains = true;
            public int bloodColor = 0x660303;
            public String kind = "liquid";
            public boolean glows = false;
            public String armor = "auto";
            public String giblets = "auto";

            public EntitySettings() {
            }

            public EntitySettings(boolean enabled, boolean canDripAtLowHealth, boolean transformToStains, int bloodColor) {
                this(enabled, canDripAtLowHealth, transformToStains, bloodColor, BloodKind.LIQUID);
            }

            public EntitySettings(boolean enabled, boolean canDripAtLowHealth, boolean transformToStains, int bloodColor, BloodKind kind) {
                this.enabled = enabled;
                this.canDripAtLowHealth = canDripAtLowHealth;
                this.transformToStains = transformToStains;
                this.bloodColor = bloodColor;
                this.kind = kind.key();
            }

            public BloodKind getKind() {
                return BloodKind.parse(kind);
            }

            public BloodColor.Color toColor() {
                float r = ((bloodColor >> 16) & 0xFF) / 255.0f;
                float g = ((bloodColor >> 8) & 0xFF) / 255.0f;
                float b = (bloodColor & 0xFF) / 255.0f;

                return new BloodColor.Color(r, g, b);
            }
        }
    }

    public static class ModdedEntities {
        public Map<String, ModdedEntitySettings> customEntities = new HashMap<>();

        public ModdedEntitySettings getSettings(String entityId) {
            return customEntities.get(entityId);
        }

        private transient Map<String, ModdedEntitySettings> guessed;

        public ModdedEntitySettings effective(String entityId) {
            ModdedEntitySettings set = customEntities.get(entityId);
            if (set != null || entityId.startsWith("minecraft:")) return set;
            if (guessed == null) guessed = new HashMap<>();
            return guessed.computeIfAbsent(entityId, id -> {
                net.minecraft.resources.Identifier parsed = net.minecraft.resources.Identifier.tryParse(id);
                return parsed == null ? null : com.simpleblood.MobTable.guess(parsed);
            });
        }

        public boolean switchedOff(String entityId) {
            ModdedEntitySettings set = customEntities.get(entityId);
            return set != null && !set.enabled;
        }

        public boolean isGuess(String entityId) {
            return !customEntities.containsKey(entityId);
        }

        public ModdedEntitySettings editable(String entityId) {
            ModdedEntitySettings set = customEntities.get(entityId);
            if (set != null) return set;
            ModdedEntitySettings from = effective(entityId);
            ModdedEntitySettings copy = from == null ? new ModdedEntitySettings() : new ModdedEntitySettings(from.enabled, from.canDripAtLowHealth, from.transformToStains, from.bloodColor);
            if (from != null) {
                copy.kind = from.kind;
                copy.glows = from.glows;
                copy.armor = from.armor;
            }
            customEntities.put(entityId, copy);
            return copy;
        }

        public boolean hasCustomSettings(String entityId) {
            return customEntities.containsKey(entityId);
        }

        public void putSettings(String entityId, ModdedEntitySettings settings) {
            customEntities.put(entityId, settings);
        }

        public static class ModdedEntitySettings {
            public boolean enabled = true;
            public boolean canDripAtLowHealth = true;
            public boolean transformToStains = true;
            public int bloodColor = 0x660303;
            public String kind = "liquid";
            public boolean glows = false;
            public String armor = "auto";
            public String giblets = "auto";

            public BloodKind getKind() {
                return BloodKind.parse(kind);
            }

            public ModdedEntitySettings() {
            }

            public ModdedEntitySettings(boolean enabled, boolean canDripAtLowHealth, boolean transformToStains, int bloodColor) {
                this.enabled = enabled;
                this.canDripAtLowHealth = canDripAtLowHealth;
                this.transformToStains = transformToStains;
                this.bloodColor = bloodColor;
            }

            public BloodColor.Color toColor() {
                float r = ((bloodColor >> 16) & 0xFF) / 255.0f;
                float g = ((bloodColor >> 8) & 0xFF) / 255.0f;
                float b = (bloodColor & 0xFF) / 255.0f;

                return new BloodColor.Color(r, g, b);
            }
        }
    }
}
