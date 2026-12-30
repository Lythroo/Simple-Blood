package com.simpleblood;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class HitContext {

    public enum Weapon { NONE, BLADE, AXE, MACE, ARROW, SPEAR, EXPLOSION, FALL, OTHER }

    public final LivingEntity entity;
    public final float damage;
    public final float severity;
    public final Vec3 direction;
    public final Vec3 sourcePos;
    public final boolean crit;
    public final Weapon weapon;
    public final Weapon style;
    public final boolean overkill;
    private static final float OVERKILL_SHARE = 0.5f;
    public final float charge;
    public final Vec3 wound;
    public final boolean smash;
    private static final float SMASH_DAMAGE = 11.0f;
    public final float blast;
    public static final float BLAST_BLOOD = 1.5f;
    private static final double BLAST_CENTRE = 0.3;

    private static int lastChargeTarget = -1;
    private static float lastCharge = 1.0f;
    private static Vec3 lastHitPoint = null;
    private static boolean lastSmash = false;
    private static long lastChargeMs = 0;

    public static void rememberLocalCharge(int targetId, float charge) {
        rememberLocalCharge(targetId, charge, null, false);
    }

    public static void rememberLocalCharge(int targetId, float charge, Vec3 hitPoint, boolean smash) {
        lastChargeTarget = targetId;
        lastCharge = charge;
        lastHitPoint = hitPoint;
        lastSmash = smash;
        lastChargeMs = System.currentTimeMillis();
    }

    private HitContext(LivingEntity entity, float damage, float severity, Vec3 direction, Vec3 sourcePos,
                       boolean crit, Weapon weapon, String item, boolean overkill, float charge, Vec3 wound, boolean smash,
                       float blast) {
        this(entity, damage, severity, direction, sourcePos, crit, weapon, styleOf(weapon, item), overkill, charge, wound, smash, blast);
    }

    private HitContext(LivingEntity entity, float damage, float severity, Vec3 direction, Vec3 sourcePos,
                       boolean crit, Weapon weapon, Weapon style, boolean overkill, float charge, Vec3 wound, boolean smash,
                       float blast) {
        this.entity = entity;
        this.damage = damage;
        this.severity = severity;
        this.direction = direction;
        this.sourcePos = sourcePos;
        this.crit = crit;
        this.weapon = weapon;
        this.style = style;
        this.overkill = overkill;
        this.charge = charge;
        this.wound = wound;
        this.smash = smash;
        this.blast = blast;
    }

    /** The same hit as another mod wants it. {@code newWeapon} is null to keep the weapon. */
    public HitContext changed(float damage, Vec3 direction, Vec3 wound, Weapon newWeapon) {
        Weapon weapon = newWeapon == null ? this.weapon : newWeapon;
        return new HitContext(entity, damage, severity(entity, damage, crit), direction, sourcePos, crit, weapon,
                newWeapon == null ? style : newWeapon, overkill, charge, wound, smash && weapon == Weapon.MACE, blast);
    }

    private static float severity(LivingEntity entity, float damage, boolean crit) {
        float max = Math.max(1.0f, entity.getMaxHealth());
        float severity = Math.min(1.0f, 0.6f * Math.min(1.0f, damage / 20.0f) + 0.4f * Math.min(1.0f, damage / max));
        return crit ? Math.min(1.0f, severity * 1.3f) : severity;
    }

    public static HitContext of(LivingEntity entity, float damage, DamageSource source, boolean crit, float healthBefore) {
        float max = Math.max(1.0f, entity.getMaxHealth());
        float severity = severity(entity, damage, crit);

        Weapon weapon = weaponOf(source);
        Vec3 sourcePos = null;
        Vec3 direction = null;
        Vec3 center = entity.position().add(0, entity.getBbHeight() * 0.5, 0);

        if (source != null) {
            sourcePos = source.getSourcePosition();
            if (sourcePos == null && source.getDirectEntity() != null) {
                sourcePos = source.getDirectEntity().position();
            }
            if (sourcePos != null) {
                Vec3 d = center.subtract(sourcePos);
                d = new Vec3(d.x, d.y * 0.35, d.z);
                if (d.lengthSqr() > 0.01) direction = d.normalize();
            }
        }
        Vec3 flight = shotFlight(source);
        if (flight != null) direction = flight;
        if (direction == null && entity.hurtTime > 0 && entity instanceof Player) {
            double angle = Math.toRadians(entity.getYRot() + entity.getHurtDir());
            Vec3 towardAttacker = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            if (towardAttacker.lengthSqr() > 0.5) direction = towardAttacker.scale(-1).normalize();
        }
        float blast = 0f;
        if (weapon == Weapon.EXPLOSION) {
            Blasts.Blast seen = Blasts.nearest(entity.level(), center);
            Vec3 from = seen != null ? seen.centre() : sourcePos;
            direction = null;
            if (from != null) {
                Vec3 away = center.subtract(from);
                double distance = away.length();
                direction = distance > BLAST_CENTRE ? away.scale(1 / distance) : new Vec3(0, 1, 0);
                sourcePos = from;
                blast = Blasts.push(distance, seen != null ? seen.radius() : Blasts.TYPICAL_RADIUS);
            }
        } else if (weapon == Weapon.FALL) {
            direction = null;
        }
        boolean killed = healthBefore > 0 && damage >= healthBefore;
        boolean overkill = killed && damage >= max * OVERKILL_SHARE;

        float charge = 1.0f;
        Vec3 wound = null;
        boolean smash = false;
        Entity attacker = source != null ? source.getEntity() : null;
        Entity direct = source != null ? source.getDirectEntity() : null;
        boolean ownSwing = attacker instanceof Player p && p.isLocalPlayer() && direct == attacker;
        if (ownSwing && lastChargeTarget == entity.getId() && System.currentTimeMillis() - lastChargeMs <= 400) {
            charge = Math.max(0.0f, Math.min(1.0f, lastCharge));
            if (lastHitPoint != null) wound = clampToBody(entity, lastHitPoint);
            smash = weapon == Weapon.MACE && lastSmash;
        } else if (weapon == Weapon.MACE && !ownSwing) {
            smash = damage >= SMASH_DAMAGE
                    || killed && attacker instanceof LivingEntity la && !la.onGround() && !la.isFallFlying();
        }
        if (wound == null && weapon != Weapon.EXPLOSION && weapon != Weapon.FALL) {
            if (direct != null && direct != attacker) {
                wound = clampToBody(entity, direct.position());
            } else if (direction != null) {
                double hitY = center.y;
                if (attacker instanceof LivingEntity la) hitY = la.getEyeY() - 0.25;
                else if (sourcePos != null) hitY = sourcePos.y;
                Vec3 near = center.subtract(direction.scale(entity.getBbWidth() * 0.5));
                wound = clampToBody(entity, new Vec3(near.x, hitY, near.z));
            }
        }
        boolean fromAbove = source != null && (source.is(DamageTypes.FALLING_ANVIL) || source.is(DamageTypes.FALLING_STALACTITE));
        boolean fromBelow = source != null && source.is(DamageTypes.STALAGMITE);
        if (fromAbove || fromBelow) {
            weapon = Weapon.MACE;
            direction = new Vec3(0, fromAbove ? -1 : 1, 0);
            sourcePos = entity.position().add(0, fromAbove ? entity.getBbHeight() + 1 : -1, 0);
            wound = clampToBody(entity, entity.position().add(0, fromAbove ? entity.getBbHeight() : 0, 0));
            smash = damage >= healthBefore;
        }
        return new HitContext(entity, damage, severity, direction, sourcePos, crit, weapon, heldItem(source), overkill, charge, wound, smash, blast);
    }

    private static String heldItem(DamageSource source) {
        if (source == null || !(source.getEntity() instanceof LivingEntity living) || source.getDirectEntity() != living) return null;
        ItemStack held = living.getMainHandItem();
        return held.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
    }

    static Weapon styleOf(Weapon weapon, String item) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || cfg.directional == null) return weapon;
        if (item != null && cfg.directional.itemWounds != null) {
            String own = cfg.directional.itemWounds.get(item);
            if (own != null) for (Weapon w : WOUNDS) if (w.name().equalsIgnoreCase(own)) return w;
        }
        return styleOf(weapon);
    }

    public static HitContext replay(LivingEntity entity, float damage, Vec3 direction, Weapon weapon, boolean crit,
                                    float charge, Vec3 wound, boolean smash) {
        return replay(entity, damage, direction, weapon, null, crit, charge, wound, smash);
    }

    public static HitContext replay(LivingEntity entity, float damage, Vec3 direction, Weapon weapon, String item, boolean crit,
                                    float charge, Vec3 wound, boolean smash) {
        float severity = severity(entity, damage, crit);
        Vec3 from = entity.position().add(0, entity.getBbHeight() * 0.5, 0).subtract(direction.scale(2));
        return new HitContext(entity, damage, severity, direction, from, crit, weapon, item, false, charge, wound, smash, 0f);
    }

    public static HitContext selfBlast(LivingEntity entity) {
        float health = Math.max(1.0f, entity.getHealth());
        Vec3 middle = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        return new HitContext(entity, health, 1.0f, null, middle, false, Weapon.EXPLOSION, (String) null, true, 1.0f, null, false, 1.0f);
    }

    static Weapon styleOf(Weapon weapon) {
        SimpleBloodConfig cfg = SimpleBloodClient.getConfig();
        if (cfg == null || cfg.directional == null) return weapon;
        String picked = switch (weapon) {
            case BLADE -> cfg.directional.swordWound;
            case AXE -> cfg.directional.axeWound;
            case MACE -> cfg.directional.maceWound;
            case ARROW -> cfg.directional.arrowWound;
            case SPEAR -> cfg.directional.spearWound;
            case OTHER, NONE -> cfg.directional.fistWound;
            default -> null;
        };
        if (picked == null) return weapon;
        for (Weapon w : WOUNDS) if (w.name().equalsIgnoreCase(picked)) return w;
        return weapon;
    }

    public static final Weapon[] WOUNDS = {Weapon.BLADE, Weapon.AXE, Weapon.MACE, Weapon.ARROW, Weapon.SPEAR, Weapon.OTHER};

    private static Vec3 clampToBody(LivingEntity entity, Vec3 p) {
        double hw = entity.getBbWidth() * 0.5, h = entity.getBbHeight();
        double cx = entity.getX(), cz = entity.getZ(), y0 = entity.getY();
        double inset = Math.min(0.06, hw * 0.3);
        double x = Math.max(cx - hw + inset, Math.min(cx + hw - inset, p.x));
        double z = Math.max(cz - hw + inset, Math.min(cz + hw - inset, p.z));
        double y = Math.max(y0 + h * 0.12, Math.min(y0 + h * 0.92, p.y));
        return new Vec3(x, y, z);
    }

    private static Weapon weaponOf(DamageSource source) {
        if (source == null) return Weapon.NONE;
        if (source.is(DamageTypes.FALL)) return Weapon.FALL;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return Weapon.EXPLOSION;
        //? if >=1.21.11 {
        if (source.is(DamageTypes.SPEAR)) return Weapon.SPEAR;
        //?}
        if (source.is(DamageTypeTags.IS_PROJECTILE)) return Weapon.ARROW;
        if (source.getDirectEntity() instanceof Projectile && source.getDirectEntity() != source.getEntity()) {
            return Weapon.ARROW;
        }

        Entity attacker = source.getEntity();
        if (attacker instanceof LivingEntity living) {
            ItemStack held = living.getMainHandItem();
            if (!held.isEmpty()) return WeaponKinds.of(held.getItem()).weapon() == Weapon.ARROW ? Weapon.OTHER : WeaponKinds.of(held.getItem()).weapon();
            return Weapon.OTHER;
        }
        return Weapon.OTHER;
    }

    private static final double SHOT_MIN_SPEED = 0.05;

    private static Vec3 shotFlight(DamageSource source) {
        if (source == null || !(source.getDirectEntity() instanceof Projectile shot) || shot == source.getEntity()) return null;
        Vec3 v = shot.getDeltaMovement();
        return v.lengthSqr() > SHOT_MIN_SPEED * SHOT_MIN_SPEED ? v.normalize() : null;
    }

    public Vec3 entryPoint() {
        return boundaryPoint(-1);
    }

    public Vec3 exitPoint() {
        return boundaryPoint(1);
    }

    private Vec3 boundaryPoint(int sign) {
        Vec3 center = entity.position().add(0, entity.getBbHeight() * 0.5, 0);
        if (direction == null) return center;
        double hw = entity.getBbWidth() * 0.5, hh = entity.getBbHeight() * 0.5;
        double t = Double.MAX_VALUE;
        if (Math.abs(direction.x) > 1e-6) t = Math.min(t, hw / Math.abs(direction.x));
        if (Math.abs(direction.y) > 1e-6) t = Math.min(t, hh / Math.abs(direction.y));
        if (Math.abs(direction.z) > 1e-6) t = Math.min(t, hw / Math.abs(direction.z));
        if (t == Double.MAX_VALUE) return center;
        return center.add(direction.scale(sign * t));
    }
}
